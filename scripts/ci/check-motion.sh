#!/usr/bin/env bash
# Motion token gate: feature UI code must use NnMotion tokens, never raw durations/springs.
set -euo pipefail
ROOT="${1:-$(cd "$(dirname "$0")/../.." && pwd)}"
SRC="$ROOT/android/app/src/main/java/com/netnegahban/app/ui"
[ -d "$SRC" ] || { echo "motion-ok: no ui yet"; exit 0; }
matches=$(grep -rnE --include='*.kt' 'tween\([[:space:]]*[1-9][0-9]*|spring\([[:space:]]*(dampingRatio|stiffness)[[:space:]]*=[[:space:]]*[0-9]' "$SRC" 2>/dev/null || true)
if [ -n "$matches" ]; then
  echo "$matches" >&2
  echo "MOTION GATE FAIL: raw animation duration/spring literal in feature UI (use NnMotion.*; tween(0) only for reduced-motion instant)" >&2
  exit 1
fi
echo "motion-ok"
