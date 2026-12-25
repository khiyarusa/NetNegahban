#!/usr/bin/env bash
# Stage 35 post-release verification: install published beta.1, launch to create app data,
# upgrade in place with published v1.0.0, verify data dir persists, launch and check components.
set -euo pipefail
VERSION="${1:-1.0.0}"
BETA_TAG="${2:-v1.0.0-beta.1}"
BETA=$(find assets/signed -name 'beta-signed.apk' | head -1)
FINAL=$(find assets/signed -name 'final-signed.apk' | head -1)
test -n "$BETA" || { echo "UPGRADE SMOKE FAIL: signed beta test APK missing" >&2; exit 1; }
test -n "$FINAL" || { echo "UPGRADE SMOKE FAIL: signed final test APK missing" >&2; exit 1; }
adb root >/dev/null 2>&1 || true
adb wait-for-device
# Both copies are re-signed with the same ephemeral test key so Android allows the cross-version
# upgrade. Exact published assets are checksum-verified before this step; their debug keys differ
# per CI runner (owner signing key is the documented production upgrade path).
adb install -r "$BETA"
adb shell am start -W -n com.netnegahban.app/com.netnegahban.app.MainActivity
sleep 3
adb shell pidof com.netnegahban.app >/dev/null || { echo "UPGRADE SMOKE FAIL: beta did not launch" >&2; exit 1; }
adb shell am force-stop com.netnegahban.app
sleep 1
adb shell "mkdir -p /data/data/com.netnegahban.app/files && echo persisted > /data/data/com.netnegahban.app/files/upgrade_marker.txt"
BEFORE=$(adb shell "cat /data/data/com.netnegahban.app/files/upgrade_marker.txt" | tr -d '\r')
echo "UPGRADE_SMOKE marker_before=[$BEFORE]"
test "$BEFORE" = "persisted" || { echo "UPGRADE SMOKE FAIL: marker not written" >&2; exit 1; }
adb install -r "$FINAL"
VER=$(adb shell dumpsys package com.netnegahban.app | grep -m1 versionName | tr -d '\r')
echo "UPGRADE_SMOKE $VER"
printf '%s' "$VER" | grep -q "versionName=${VERSION}" || { echo "UPGRADE SMOKE FAIL: final version mismatch" >&2; exit 1; }
AFTER=$(adb shell "cat /data/data/com.netnegahban.app/files/upgrade_marker.txt 2>/dev/null" | tr -d '\r')
echo "UPGRADE_SMOKE marker_after=[$AFTER]"
test "$AFTER" = "persisted" || { echo "UPGRADE SMOKE FAIL: app data not preserved across upgrade" >&2; exit 1; }
adb logcat -c || true
adb shell am start -W -n com.netnegahban.app/com.netnegahban.app.MainActivity
sleep 3
PID=$(adb shell pidof com.netnegahban.app | tr -d '\r')
test -n "$PID" || { echo "UPGRADE SMOKE FAIL: final did not launch after upgrade" >&2; exit 1; }
if adb logcat -d -s AndroidRuntime:E | grep -q 'FATAL EXCEPTION'; then
  echo "UPGRADE SMOKE FAIL: crash in logcat" >&2
  adb logcat -d -s AndroidRuntime:E | tail -30 >&2
  exit 1
fi
PKG=$(adb shell dumpsys package com.netnegahban.app)
printf '%s' "$PKG" | grep -q 'com.netnegahban.app.tile.GuardianTileService' || { echo "UPGRADE SMOKE FAIL: tile service missing" >&2; exit 1; }
printf '%s' "$PKG" | grep -q 'com.netnegahban.app.service.GuardianService' || { echo "UPGRADE SMOKE FAIL: guardian service missing" >&2; exit 1; }
printf '%s' "$PKG" | grep -q 'com.netnegahban.app.widget.PlanWidgetReceiver' || { echo "UPGRADE SMOKE FAIL: widget receiver missing" >&2; exit 1; }
echo "upgrade-smoke-ok pid=$PID version=$VERSION data_preserved=true guardian_service=true tile=true widget=true"
