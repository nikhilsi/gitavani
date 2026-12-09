#!/bin/bash
# Runs the Android UI tests (app/src/androidTest) on the emulator scripts/emulator.sh started, never on a phone
# plugged in over USB. Usage:
#   scripts/emulator.sh start gv-api37-pixel8a
#   scripts/android-ui-tests.sh            all tests
#   scripts/android-ui-tests.sh SearchTest one class
# It judges the run by the result file, not Gradle's exit code: on Dec 8, 2026 AGP 9.5.3's test engine said
# BUILD SUCCESSFUL when it couldn't install the app and ran nothing. It removes the debug app first for the same
# reason (INSTALL_FAILED_ALREADY_EXISTS). Exits 1 unless at least one test ran and none failed.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
export ANDROID_HOME="$SDK"
export ANDROID_SERIAL=emulator-5580
export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home}"
ADB=("$SDK/platform-tools/adb" -s "$ANDROID_SERIAL")
RESULTS="$ROOT/android/GitaVani/app/build/outputs/androidTest-results/connected/debug"

if [[ "$("${ADB[@]}" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" != "1" ]]; then
  echo "no booted emulator at $ANDROID_SERIAL; run scripts/emulator.sh start <avd> first"
  exit 1
fi
"${ADB[@]}" uninstall com.nikhilsi.gitavani.debug >/dev/null 2>&1 || true
"${ADB[@]}" uninstall com.nikhilsi.gitavani.debug.test >/dev/null 2>&1 || true
rm -rf "${RESULTS:?}"

filter=()
[[ -n "${1:-}" ]] && filter=("-Pandroid.testInstrumentationRunnerArguments.class=com.nikhilsi.gitavani.$1")
log="${TMPDIR:-/tmp}/gitavani-ui-tests.log"
(cd "$ROOT/android/GitaVani" && ./gradlew connectedDebugAndroidTest ${filter[@]+"${filter[@]}"} --console=plain > "$log" 2>&1) || true

python3 -I - "$RESULTS" "$log" <<'EOF'
import sys, glob, xml.etree.ElementTree as ET
files = glob.glob(sys.argv[1] + "/*.xml")
if not files:
    print("no test results; see " + sys.argv[2])
    sys.exit(1)
ran = failed = 0
for f in files:
    root = ET.parse(f).getroot()
    print(root.get("name") or f.split("/")[-1])
    for case in root.iter("testcase"):
        ran += 1
        problem = case.find("failure") if case.find("failure") is not None else case.find("error")
        name = case.get("classname").split(".")[-1] + "." + case.get("name")
        if problem is not None:
            failed += 1
            print("  FAIL " + name + ": " + (problem.text or "").strip().splitlines()[0][:300])
        else:
            print("  ok   " + name)
print("%d ran, %d failed" % (ran, failed))
sys.exit(1 if ran == 0 or failed else 0)
EOF
