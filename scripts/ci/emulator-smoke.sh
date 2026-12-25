#!/usr/bin/env bash
# Instrumented smoke on emulator (stage 30): install debug + androidTest APKs, run suite, print
# NN_PERF proxy log lines. Runs inside ReactiveCircus/android-emulator-runner script step.
set -euo pipefail
WEAK="${1:-false}"
APP=$(find test-apks -name 'app-x86_64-debug.apk' | head -1)
TEST=$(find test-apks -name '*androidTest*.apk' | head -1)
if [ -z "$APP" ] || [ -z "$TEST" ]; then
  echo "EMULATOR SMOKE FAIL: missing APKs (APP=$APP TEST=$TEST)" >&2
  find test-apks -name '*.apk' >&2 || true
  exit 1
fi
adb install -r "$APP"
adb install -r "$TEST"
adb logcat -c || true
set +e
OUT=$(timeout 300 adb shell am instrument -w -e weakProfile "$WEAK" \
  com.netnegahban.app.debug.test/androidx.test.runner.AndroidJUnitRunner 2>&1)
CODE=$?
set -e
printf '%s\n' "$OUT"
if [ "$CODE" -ne 0 ] || ! printf '%s\n' "$OUT" | grep -qE '^OK \([0-9]+ tests?\)'; then
  echo "EMULATOR SMOKE FAIL: instrumentation did not report OK" >&2
  adb logcat -d -s NN_PERF:I || true
  exit 1
fi
adb logcat -d -s NN_PERF:I || true
