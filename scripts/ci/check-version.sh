#!/usr/bin/env bash
# Release version discipline: tag must be vX.Y.Z[-pre], base must equal versionName,
# versionCode must equal MAJOR*10000+MINOR*100+PATCH, and must not decrease vs earlier tags.
# Usage: check-version.sh v1.2.3
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
TAG="${1:?usage: check-version.sh <tag>}"
fail() { echo "VERSION GATE FAIL: $*" >&2; exit 1; }

[[ "$TAG" =~ ^v([0-9]+)\.([0-9]+)\.([0-9]+)(-[0-9A-Za-z.-]+)?$ ]] || fail "tag '$TAG' is not vMAJOR.MINOR.PATCH[-pre]"
BASE="${TAG#v}"
BASE="${BASE%%-*}"
MAJOR="${BASH_REMATCH[1]}"; MINOR="${BASH_REMATCH[2]}"; PATCH="${BASH_REMATCH[3]}"
EXPECTED_CODE=$((MAJOR * 10000 + MINOR * 100 + PATCH))

GRADLE="android/app/build.gradle.kts"
NAME=$(grep -E '^[[:space:]]*versionName = "' "$GRADLE" | head -1 | sed -E 's/.*"([^"]+)".*/\1/')
CODE=$(grep -E '^[[:space:]]*versionCode = [0-9]+' "$GRADLE" | head -1 | sed -E 's/[^0-9]//g')
[ -n "$NAME" ] || fail "versionName missing in $GRADLE"
[ -n "$CODE" ] || fail "versionCode missing in $GRADLE"
[ "$NAME" = "$BASE" ] || fail "tag base $BASE != versionName $NAME (bump app version before tagging)"
[ "$CODE" = "$EXPECTED_CODE" ] || fail "versionCode $CODE != expected $EXPECTED_CODE for $BASE"

# Monotonicity against earlier v* tags on this commit history.
NOW_FINAL=1; [[ "$TAG" == *-* ]] && NOW_FINAL=0
while IFS= read -r other; do
  [ -z "$other" ] && continue
  [ "$other" = "$TAG" ] && continue
  if [[ "$other" =~ ^v([0-9]+)\.([0-9]+)\.([0-9]+)(-[0-9A-Za-z.-]+)?$ ]]; then
    om="${BASH_REMATCH[1]}"; on="${BASH_REMATCH[2]}"; op="${BASH_REMATCH[3]}"
    ocode=$((om * 10000 + on * 100 + op))
    if [ "$ocode" -gt "$EXPECTED_CODE" ]; then
      fail "previous tag $other has higher versionCode $ocode than $EXPECTED_CODE"
    fi
    if [ "$ocode" -eq "$EXPECTED_CODE" ]; then
      OTHER_FINAL=0
      [[ "$other" == *-* ]] || OTHER_FINAL=1
      if [ "$OTHER_FINAL" -eq 1 ] || [ "$NOW_FINAL" -eq 0 ]; then
        fail "tag $TAG reuses versionCode $CODE from $other without a higher version"
      fi
    fi
  fi
done < <(git tag --list 'v*')

echo "version-ok: $TAG -> versionName=$NAME versionCode=$CODE"
