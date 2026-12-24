#!/usr/bin/env bash
# i18n gate: fa/en/ru string key sets must be identical (no missing/extra translations)
# and Compose main sources must not hardcode user-visible strings.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
RES="$ROOT/android/app/src/main/res"
if [ ! -d "$RES" ]; then echo "i18n-ok: no Android resources yet"; exit 0; fi
fail() { echo "I18N GATE FAIL: $*" >&2; exit 1; }

keys() {
  grep -oE '<string name="[^"]+"' "$1" | sed -E 's/.*name="([^"]+)"/\1/' | sort -u
}

FA="$RES/values/strings.xml"
EN="$RES/values-en/strings.xml"
RU="$RES/values-ru/strings.xml"
FA_LOCALE="$RES/values-fa/strings.xml"
for f in "$FA" "$EN" "$RU"; do
  [ -s "$f" ] || fail "missing locale strings: $f"
done

kf=$(keys "$FA"); ke=$(keys "$EN"); kr=$(keys "$RU")
if [ "$kf" != "$ke" ]; then
  echo "Missing/extra in values-en (vs fa):" >&2
  diff <(echo "$kf") <(echo "$ke") >&2 || true
  fail "values-en key set differs from Persian source"
fi
if [ "$kf" != "$kr" ]; then
  echo "Missing/extra in values-ru (vs fa):" >&2
  diff <(echo "$kf") <(echo "$kr") >&2 || true
  fail "values-ru key set differs from Persian source"
fi
if [ -s "$FA_LOCALE" ]; then
  kfa=$(keys "$FA_LOCALE")
  if [ "$kf" != "$kfa" ]; then
    echo "Missing/extra in values-fa (vs default Persian values):" >&2
    diff <(echo "$kf") <(echo "$kfa") >&2 || true
    fail "values-fa key set differs from default Persian source"
  fi
fi
n=$(echo "$kf" | wc -l | tr -d ' ')
echo "i18n keys per locale: $n"

# No hardcoded user-visible text in Compose main sources (tests/previews excluded).
SRC="$ROOT/android/app/src/main/java"
if [ -d "$SRC" ]; then
  bad=$(grep -rnE --include='*.kt' 'Text\(\s*"[^"]+"|contentDescription\s*=\s*"[^"]+"|label\s*=\s*\{\s*Text\(\s*"' "$SRC" || true)
  if [ -n "$bad" ]; then
    echo "$bad" >&2
    fail "hardcoded composable string (use stringResource; add fa/en/ru keys)"
  fi
fi
echo "i18n-ok"
