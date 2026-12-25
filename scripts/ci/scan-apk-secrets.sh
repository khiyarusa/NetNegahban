#!/usr/bin/env bash
# Stage 29 APK secret scan: fail if any release APK bundles keystores/private keys or
# token-shaped secrets in packaged dex/assets.
set -euo pipefail
DIR="${1:-apks}"
[ -d "$DIR" ] || { echo "APK SECRET SCAN FAIL: directory not found: $DIR" >&2; exit 1; }
fail() { echo "APK SECRET SCAN FAIL: $*" >&2; exit 1; }
mapfile -t APKS < <(find "$DIR" -name '*.apk' ! -name '*androidTest*' | sort)
[ "${#APKS[@]}" -gt 0 ] || fail "no release APK found in $DIR"

for apk in "${APKS[@]}"; do
  listing=$(unzip -l "$apk")
  if printf '%s\n' "$listing" | grep -qiE '\.(jks|keystore|p12|pfx|pem|key)$|(^|/)\.env$'; then
    fail "secret-like file bundled in $apk"
  fi
  if unzip -p "$apk" 'classes*.dex' 'assets/*' 2>/dev/null \
      | grep -aqE 'ghp_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,}|AKIA[0-9A-Z]{16}|AIza[0-9A-Za-z_-]{35}|-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----'; then
    fail "token/private-key pattern found inside $apk"
  fi
done
echo "apk-secret-scan-ok (${#APKS[@]} APKs)"
