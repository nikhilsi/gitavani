#!/bin/bash
# The Android screenshot sweep (docs/android-1.2-spec.md 12.4) on the emulator scripts/emulator.sh started: every main
# screen in the 4 themes at each font scale. Usage:
#   scripts/android-sweep.sh <folder> [scales, default 1.0,1.3,2.0]
# The images land in <folder>, one per screen, named <scale>-<theme>-<screen>.png, with contact sheets per scale.
# It keeps the app installed after the run so the images can be pulled, then removes it.
set -euo pipefail

OUT="${1:?usage: android-sweep.sh <folder> [scales]}"
SCALES="${2:-1.0,1.3,2.0}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
export ANDROID_HOME="$SDK"
export ANDROID_SERIAL=emulator-5580
export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home}"
ADB=("$SDK/platform-tools/adb" -s "$ANDROID_SERIAL")
APP=com.nikhilsi.gitavani.debug

if [[ "$("${ADB[@]}" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" != "1" ]]; then
  echo "no booted emulator at $ANDROID_SERIAL; run scripts/emulator.sh start <avd> first"
  exit 1
fi
"${ADB[@]}" uninstall "$APP" >/dev/null 2>&1 || true
"${ADB[@]}" uninstall "$APP.test" >/dev/null 2>&1 || true
log="${TMPDIR:-/tmp}/gitavani-sweep.log"
(cd "$ROOT/android/GitaVani" && ./gradlew connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.nikhilsi.gitavani.SweepTest \
  -Pandroid.testInstrumentationRunnerArguments.sweep=true \
  "-Pandroid.testInstrumentationRunnerArguments.scales=$SCALES" \
  -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true \
  --console=plain > "$log" 2>&1) || true

mkdir -p "$OUT"
"${ADB[@]}" pull "/sdcard/Android/data/$APP/files/sweep/." "$OUT" > /dev/null
"${ADB[@]}" uninstall "$APP" >/dev/null 2>&1 || true
"${ADB[@]}" uninstall "$APP.test" >/dev/null 2>&1 || true
count=$(ls "$OUT"/*.png 2>/dev/null | wc -l | tr -d ' ')
if [[ "$count" == "0" ]]; then echo "no screenshots; see $log"; exit 1; fi
for scale in ${SCALES//,/ }; do
  magick montage "$OUT"/"$scale"-*.png -tile 9x -geometry 270x+6+6 -label '%t' "$OUT/sheet-$scale.png" 2>/dev/null || true
done
echo "$count screenshots in $OUT"
