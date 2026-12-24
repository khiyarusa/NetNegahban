#!/usr/bin/env bash
# Enforce package boundaries inside the single Android module (ADR 0001).
# Features never import each other; UI never calls FFI directly except core.ffi facade.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
SRC="$ROOT/android/app/src/main/java/com/netnegahban/app"
[ -d "$SRC" ] || { echo "architecture-ok: no android sources yet"; exit 0; }

fail() { echo "ARCH GATE FAIL: $*" >&2; exit 1; }

# 1. No UI file may import uniffi.* directly (only core/ffi is allowed to know generated types).
if grep -rn --include='*.kt' '^import uniffi\.' "$SRC/ui" 2>/dev/null; then
  fail "UI imports generated UniFFI types directly; go through core/ffi/CoreFacade.kt"
fi

# 2. Feature packages must not import another feature package.
for d in "$SRC"/ui/*/; do
  [ -d "$d" ] || continue
  feature=$(basename "$d")
  case "$feature" in theme|components|i18n|permissions|connection) continue ;; esac
  for other in "$SRC"/ui/*/; do
    other_name=$(basename "$other")
    [ "$other_name" = "$feature" ] && continue
    case "$other_name" in theme|components|screens|i18n|permissions|connection) continue ;; esac
    if grep -rn --include='*.kt' "import com\.netnegahban\.app\.ui\.${other_name}\." "$d" 2>/dev/null; then
      fail "feature ui/$feature imports ui/$other_name (features must not depend sideways)"
    fi
  done
done

# 3. No analytics/tracking SDK imports anywhere.
if grep -rniE --include='*.kt' --include='*.kts' 'firebase|crashlytics|mixpanel|amplitude|adjust|appsflyer|sentry' "$ROOT/android" 2>/dev/null | grep -v '// '; then
  fail "banned analytics/tracking SDK reference found in android/"
fi

echo "architecture-ok"
