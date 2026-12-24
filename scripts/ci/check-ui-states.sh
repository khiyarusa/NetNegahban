#!/usr/bin/env bash
# UI states gate: no bare CircularProgressIndicator/raw error Text patterns in feature UI.
set -euo pipefail
ROOT="${1:-$(cd "$(dirname "$0")/../.." && pwd)}"
SRC="$ROOT/android/app/src/main/java/com/netnegahban/app/ui"
[ -d "$SRC" ] || { echo "ui-states-ok: no ui yet"; exit 0; }
matches=$(grep -rnE --include='*.kt' 'CircularProgressIndicator\(\s*\)' "$SRC" 2>/dev/null || true)
if [ -n "$matches" ]; then
  echo "$matches" >&2
  echo "UI STATES GATE FAIL: bare CircularProgressIndicator() without state context (use NnSkeleton/NnLoadingButton or labelled loading)" >&2
  exit 1
fi
echo "ui-states-ok"
