#!/usr/bin/env bash
# Install exact published release x86_64 APK on emulator and smoke-launch home (stage 31).
set -euo pipefail
EXPECTED_VERSION="${EXPECTED_VERSION:-1.0.0}"
APK=$(find release-assets -name 'netnegahban-*-x86_64.apk' | head -1)
test -n "$APK" || { echo "RELEASE SMOKE FAIL: x86_64 release APK missing" >&2; exit 1; }
unzip -l "$APK" | grep -q 'lib/x86_64/libnetnegahban_core.so' || { echo "RELEASE SMOKE FAIL: native core missing" >&2; exit 1; }
unzip -l "$APK" | grep -q 'baseline.prof' || { echo "RELEASE SMOKE FAIL: baseline profile missing" >&2; exit 1; }
adb install -r "$APK"
adb shell am force-stop com.netnegahban.app || true
adb logcat -c || true
START_OUT=$(adb shell am start -W -n com.netnegahban.app/com.netnegahban.app.MainActivity)
echo "$START_OUT"
LAUNCH_MS=$(printf '%s\n' "$START_OUT" | awk '/TotalTime:/ {print $2}' | tr -d '\r')
sleep 3
PID=$(adb shell pidof com.netnegahban.app | tr -d '\r')
test -n "$PID" || { echo "RELEASE SMOKE FAIL: app process not running after launch" >&2; exit 1; }
adb shell dumpsys package com.netnegahban.app | grep -E 'versionName|versionCode' | head -2 | tee /tmp/version.txt
grep -q "versionName=${EXPECTED_VERSION}" /tmp/version.txt || { echo "RELEASE SMOKE FAIL: version mismatch (expected ${EXPECTED_VERSION})" >&2; exit 1; }
adb shell dumpsys activity activities | grep -m1 -E 'topResumedActivity|mResumedActivity|ResumedActivity' | tee /tmp/resumed.txt
grep -q 'com.netnegahban.app' /tmp/resumed.txt || { echo "RELEASE SMOKE FAIL: MainActivity not resumed" >&2; exit 1; }
MEM_OUT=$(adb shell dumpsys meminfo com.netnegahban.app | grep -E 'TOTAL PSS|TOTAL:' | head -2 | tr -d '\r')
echo "RELEASE_PERF launch_total_ms=${LAUNCH_MS:-unknown} version=$EXPECTED_VERSION"
echo "RELEASE_PERF meminfo: $MEM_OUT"
echo "release-smoke-ok pid=$PID version=$EXPECTED_VERSION"
