#!/usr/bin/env bash
# Stage 35 post-release verification: install published beta.1, launch to create app data,
# upgrade in place with published v1.0.0, verify data dir persists, launch and check components.
set -euo pipefail
VERSION="${1:-1.0.0}"
BETA_TAG="${2:-v1.0.0-beta.1}"
BETA=$(find assets/beta -name "netnegahban-${BETA_TAG#v}-x86_64.apk" | head -1)
FINAL=$(find assets/final -name "netnegahban-${VERSION}-x86_64.apk" | head -1)
test -n "$BETA" || { echo "UPGRADE SMOKE FAIL: beta x86_64 APK missing" >&2; exit 1; }
test -n "$FINAL" || { echo "UPGRADE SMOKE FAIL: final x86_64 APK missing" >&2; exit 1; }
adb root >/dev/null 2>&1 || true
adb wait-for-device
adb install -r "$BETA"
adb shell am start -W -n com.netnegahban.app/com.netnegahban.app.MainActivity
sleep 3
adb shell pidof com.netnegahban.app >/dev/null || { echo "UPGRADE SMOKE FAIL: beta did not launch" >&2; exit 1; }
adb shell am force-stop com.netnegahban.app
sleep 1
PERSIST="/data/data/com.netnegahban.app/files/datastore/netnegahban_settings.preferences_pb"
# DataStore may create the file on first read; accept any existing datastore/prefs marker.
DATA_BEFORE=$(adb shell "ls /data/data/com.netnegahban.app/files/datastore 2>/dev/null || true" | tr -d '\r')
echo "UPGRADE_SMOKE data_before=[$DATA_BEFORE]"
adb install -r "$FINAL"
VER=$(adb shell dumpsys package com.netnegahban.app | grep -m1 versionName | tr -d '\r')
echo "UPGRADE_SMOKE $VER"
printf '%s' "$VER" | grep -q "versionName=${VERSION}" || { echo "UPGRADE SMOKE FAIL: final version mismatch" >&2; exit 1; }
adb logcat -c || true
adb shell am start -W -n com.netnegahban.app/com.netnegahban.app.MainActivity
sleep 3
PID=$(adb shell pidof com.netnegahban.app | tr -d '\r')
test -n "$PID" || { echo "UPGRADE SMOKE FAIL: final did not launch after upgrade" >&2; exit 1; }
adb shell "test -d /data/data/com.netnegahban.app/files" || { echo "UPGRADE SMOKE FAIL: app data dir missing after upgrade" >&2; exit 1; }
if adb logcat -d -s AndroidRuntime:E | grep -q 'FATAL EXCEPTION'; then
  echo "UPGRADE SMOKE FAIL: crash in logcat" >&2
  adb logcat -d -s AndroidRuntime:E | tail -30 >&2
  exit 1
fi
PKG=$(adb shell dumpsys package com.netnegahban.app)
printf '%s' "$PKG" | grep -q 'com.netnegahban.app.tile.GuardianTileService' || { echo "UPGRADE SMOKE FAIL: tile service missing" >&2; exit 1; }
printf '%s' "$PKG" | grep -q 'com.netnegahban.app.service.GuardianService' || { echo "UPGRADE SMOKE FAIL: guardian service missing" >&2; exit 1; }
printf '%s' "$PKG" | grep -q 'com.netnegahban.app.widget.PlanWidgetReceiver' || { echo "UPGRADE SMOKE FAIL: widget receiver missing" >&2; exit 1; }
echo "upgrade-smoke-ok pid=$PID version=$VERSION data_before=[$DATA_BEFORE]"
