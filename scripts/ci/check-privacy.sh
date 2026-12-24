#!/usr/bin/env bash
# Privacy gates: banned tracking/ad SDKs, endpoint allowlist, cleartext disabled, log hygiene.
# Usage: check-privacy.sh [repo-root]
set -euo pipefail
ROOT="${1:-$(cd "$(dirname "$0")/../.." && pwd)}"
cd "$ROOT"
fail() { echo "PRIVACY GATE FAIL: $*" >&2; exit 1; }

# 1. Banned analytics/ads/tracking SDKs in Android and Rust dependencies.
SDK_PATTERN='com\.google\.firebase|firebase-(analytics|crashlytics)|io\.mixpanel|com\.amplitude|com\.adjust\.sdk|com\.appsflyer|io\.sentry|com\.facebook\.android|play-services-ads|admob|com\.onesignal|appcenter|bugsnag|datadog|braze|kochava'
if [ -d android ]; then
  if matches=$(grep -rInE --exclude-dir=build --exclude-dir=.gradle --exclude=check-privacy.sh "$SDK_PATTERN" android 2>/dev/null || true); then
    [ -n "$matches" ] && { echo "$matches" >&2; fail "banned tracking/ad SDK reference"; }
  fi
fi
if [ -d core ]; then
  if matches=$(grep -rInE --exclude-dir=target --exclude=check-privacy.sh 'name = "(sentry|mixpanel|amplitude|firebase|admob|onesignal)"' core/Cargo.toml core/Cargo.lock core/crates 2>/dev/null || true); then
    [ -n "$matches" ] && { echo "$matches" >&2; fail "banned tracking crate/endpoint"; }
  fi
fi

# 2. Endpoint allowlist: only bundled test endpoints may appear as URLs in production code.
ALLOWED_URLS="https://speed.cloudflare.com"
if [ -d android/app/src/main/java ] || [ -d core/crates ]; then
  urls=$(grep -rhoE --include='*.kt' --include='*.java' --include='*.rs' 'https?://[^"'\''[:space:])>]+' \
    android/app/src/main/java core/crates 2>/dev/null | sort -u || true)
  while IFS= read -r url; do
    [ -z "$url" ] && continue
    allowed=0
    for a in $ALLOWED_URLS; do
      [ "$url" = "$a" ] && allowed=1
    done
    if [ "$allowed" -ne 1 ]; then
      fail "unexpected endpoint URL in production code: $url (add to allowlist only after review)"
    fi
    case "$url" in http://*) fail "cleartext URL in production code: $url" ;; esac
  done <<< "$urls"
fi

# 3. Cleartext traffic disabled by manifest + network security config.
if [ -d android/app/src/main ]; then
  manifest="android/app/src/main/AndroidManifest.xml"
  if grep -qE 'usesCleartextTraffic="true"' "$manifest" 2>/dev/null; then
    fail "usesCleartextTraffic=true in manifest"
  fi
  cfg="android/app/src/main/res/xml/network_security_config.xml"
  [ -s "$cfg" ] || fail "missing network_security_config.xml"
  grep -q 'cleartextTrafficPermitted="false"' "$cfg" || fail "network security config must disable cleartext"
  grep -q 'android:networkSecurityConfig="@xml/network_security_config"' "$manifest" || fail "manifest missing networkSecurityConfig"
fi

# 4. Log hygiene: no raw logging of identifiers in production code.
if [ -d android/app/src/main/java ]; then
  if matches=$(grep -rInE --include='*.kt' --include='*.java' 'Log\.(d|v|i|w|e|wtf)\(|println\(|printStackTrace\(|System\.out\.print' android/app/src/main/java 2>/dev/null || true); then
    [ -n "$matches" ] && { echo "$matches" >&2; fail "production Android log statement found (use local crash records, never raw logs)"; }
  fi
fi
if [ -d core/crates ]; then
  if matches=$(grep -rInE --include='*.rs' 'println!|eprintln!|dbg!|print!\(|eprint!\(' core/crates/*/src 2>/dev/null || true); then
    [ -n "$matches" ] && { echo "$matches" >&2; fail "production Rust print/debug statement found"; }
  fi
fi
echo "privacy-ok"
