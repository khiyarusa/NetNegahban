#!/usr/bin/env bash
# Size-budget reader/gate. Usage: size-budget.sh <apk-or-aab> [label]
# Stage 00: reporting-only (no APK exists yet). Stage 02+: enforces BASE_APK_MAX_MB.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
# shellcheck source=scripts/ci/budgets.env
source "$ROOT/scripts/ci/budgets.env"

if [ "$#" -eq 0 ]; then
  echo "size-budget: budgets loaded (BASE_APK_MAX_MB=$BASE_APK_MAX_MB, AAB target ${AAB_DOWNLOAD_TARGET_MB}MB)"
  echo "size-budget: reporting-only until stage 02 produces an APK"
  exit 0
fi

ART="$1"
[ -f "$ART" ] || { echo "SIZE GATE FAIL: artifact not found: $ART" >&2; exit 1; }
BYTES=$(stat -c %s "$ART")
MB=$(awk -v b="$BYTES" 'BEGIN {printf "%.2f", b/1048576}')
echo "size-budget: $ART = ${MB} MB (budget ${BASE_APK_MAX_MB} MB)"
case "$ART" in
  *.apk)
    if awk -v mb="$MB" -v max="$BASE_APK_MAX_MB" 'BEGIN {exit !(mb > max)}'; then
      echo "SIZE GATE FAIL: $ART ${MB}MB exceeds BASE_APK_MAX_MB=${BASE_APK_MAX_MB}MB" >&2
      exit 1
    fi
    ;;
esac
echo "size-ok"
