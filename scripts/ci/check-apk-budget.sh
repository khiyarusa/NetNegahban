#!/usr/bin/env bash
# Stage 28 APK composition + budget gate. Usage: check-apk-budget.sh <apk-dir>
# Enforces docs/06 §2.4: base APK <15MB, per-ABI Rust .so caps, DEX <=4MB, fonts <=600KB,
# and verifies the startup baseline profile is packaged in the release APK.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
# shellcheck source=scripts/ci/budgets.env
source "$ROOT/scripts/ci/budgets.env"
DIR="${1:-apks}"
[ -d "$DIR" ] || { echo "APK BUDGET FAIL: directory not found: $DIR" >&2; exit 1; }

rm -f apk-composition.txt
report() { echo "$*" | tee -a apk-composition.txt; }
fail() { echo "APK BUDGET FAIL: $*" >&2; exit 1; }

kb_to_bytes() { awk -v kb="$1" 'BEGIN {printf "%.0f", kb*1024}'; }
check_kb_budget() {
  local bytes="$1" max_kb="$2" label="$3"
  local max_bytes; max_bytes=$(kb_to_bytes "$max_kb")
  local kb; kb=$(awk -v b="$bytes" 'BEGIN {printf "%.1f", b/1024}')
  report "$label = ${kb} KB (budget ${max_kb} KB)"
  if awk -v b="$bytes" -v max="$max_bytes" 'BEGIN {exit !(b > max)}'; then
    fail "$label ${kb}KB exceeds ${max_kb}KB"
  fi
}

ARM64=$(find "$DIR" -name '*arm64-v8a*release*.apk' | head -1)
[ -n "$ARM64" ] || ARM64=$(find "$DIR" -name 'netnegahban-*-arm64-v8a.apk' | head -1)
[ -n "$ARM64" ] || fail "arm64 release APK missing"
report "arm64 APK size = $(awk -v b="$(stat -c %s "$ARM64")" 'BEGIN {printf "%.2f", b/1048576}') MB (budget ${BASE_APK_MAX_MB} MB)"
awk -v mb="$(awk -v b="$(stat -c %s "$ARM64")" 'BEGIN {printf "%.4f", b/1048576}')" -v max="$BASE_APK_MAX_MB" 'BEGIN {exit !(mb > max)}' \
  && fail "arm64 APK exceeds ${BASE_APK_MAX_MB}MB"

unzip -l "$ARM64" > /tmp/apk-list-arm64.txt
SO=$(awk '/lib\/arm64-v8a\/libnetnegahban_core\.so/ {print $1}' /tmp/apk-list-arm64.txt | head -1)
[ -n "$SO" ] || fail "arm64 Rust .so missing from APK"
check_kb_budget "$SO" "$RUST_SO_ARM64_MAX_KB" "rust-so arm64"

DEX_BYTES=$(awk '/\.dex$/ {s+=$1} END {printf "%.0f", s}' /tmp/apk-list-arm64.txt)
report "dex total = $(awk -v b="$DEX_BYTES" 'BEGIN {printf "%.2f", b/1048576}') MB (budget ${DEX_MAX_MB} MB)"
awk -v mb="$(awk -v b="$DEX_BYTES" 'BEGIN {printf "%.4f", b/1048576}')" -v max="$DEX_MAX_MB" 'BEGIN {exit !(mb <= max)}' \
  || fail "DEX total exceeds ${DEX_MAX_MB}MB"

FONT_BYTES=$(awk '/\.(ttf|otf)$/ {s+=$1} END {printf "%.0f", s+0}' /tmp/apk-list-arm64.txt)
check_kb_budget "$FONT_BYTES" "$FONTS_MAX_KB" "fonts total"

if ! grep -q 'baseline\.prof' /tmp/apk-list-arm64.txt; then
  fail "baseline profile (baseline.prof) missing from release APK"
fi
report "baseline profile present in release APK"

for entry in "armeabi-v7a:$RUST_SO_ARMV7_MAX_KB" "x86_64:$RUST_SO_X86_64_MAX_KB"; do
  abi="${entry%%:*}"; max="${entry##*:}"
  APK=$(find "$DIR" -name "*${abi}*release*.apk" | head -1)
  [ -n "$APK" ] || APK=$(find "$DIR" -name "netnegahban-*-${abi}.apk" | head -1)
  [ -n "$APK" ] || continue
  unzip -l "$APK" > /tmp/apk-list-$abi.txt
  SO=$(awk -v pat="lib/${abi}/libnetnegahban_core\\.so" '$0 ~ pat {print $1}' /tmp/apk-list-$abi.txt | head -1)
  if [ -n "$SO" ]; then
    check_kb_budget "$SO" "$max" "rust-so $abi"
  fi
done
report "apk-budget-ok"
