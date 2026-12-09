#!/bin/bash
# Starts and stops one Android emulator for GitaVani's tests, with a PID file and a log, so none is left
# running by accident. Usage:
#   scripts/emulator.sh start <avd> [--window]   boots it (no window by default) and waits until Android is up
#   scripts/emulator.sh stop                     stops the one this script started
#   scripts/emulator.sh status
# AVDs on this Mac (Dec 2026): gv-api37-pixel8a (Android 17, Google Play), gv-api26-pixel2 (Android 8).
set -euo pipefail

SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
EMULATOR="$SDK/emulator/emulator"
ADB="$SDK/platform-tools/adb -e"   # -e: the emulator only, never a connected phone
STATE_DIR="${TMPDIR:-/tmp}/gitavani-emulator"
PID_FILE="$STATE_DIR/emulator.pid"
LOG_FILE="$STATE_DIR/emulator.log"
mkdir -p "$STATE_DIR"

running_pid() {
  [[ -f "$PID_FILE" ]] || return 1
  local pid; pid=$(cat "$PID_FILE")
  kill -0 "$pid" 2>/dev/null && echo "$pid"
}

case "${1:-}" in
  start)
    avd="${2:?usage: emulator.sh start <avd> [--window]}"
    if pid=$(running_pid); then echo "already running (pid $pid); stop it first"; exit 1; fi
    window_flag="-no-window"
    [[ "${3:-}" == "--window" ]] && window_flag=""
    # shellcheck disable=SC2086
    nohup "$EMULATOR" -avd "$avd" $window_flag -no-snapshot-save -no-boot-anim > "$LOG_FILE" 2>&1 &
    echo $! > "$PID_FILE"
    echo "started $avd (pid $(cat "$PID_FILE")), log $LOG_FILE"
    $ADB wait-for-device
    for _ in $(seq 1 180); do
      [[ "$($ADB shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]] && { echo "booted"; exit 0; }
      sleep 2
    done
    echo "did not finish booting in 6 minutes; see $LOG_FILE"; exit 1
    ;;
  stop)
    if pid=$(running_pid); then
      $ADB emu kill >/dev/null 2>&1 || true
      for _ in $(seq 1 30); do kill -0 "$pid" 2>/dev/null || break; sleep 1; done
      kill -0 "$pid" 2>/dev/null && kill "$pid"
      echo "stopped (pid $pid)"
    else
      echo "not running"
    fi
    rm -f "$PID_FILE"
    ;;
  status)
    if pid=$(running_pid); then echo "running (pid $pid)"; $ADB devices; else echo "not running"; fi
    ;;
  *)
    echo "usage: emulator.sh start <avd> [--window] | stop | status"; exit 2
    ;;
esac
