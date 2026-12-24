#!/usr/bin/env bash
# Workflow hygiene gate: every job has timeout-minutes and explicit permissions,
# actions are version-pinned (no @main/@master), and actionlint passes if installed.
set -euo pipefail
ROOT="${1:-$(cd "$(dirname "$0")/../.." && pwd)}"
cd "$ROOT"

fail() { echo "WORKFLOW GATE FAIL: $*" >&2; exit 1; }

shopt -s nullglob
files=(.github/workflows/*.yml .github/workflows/*.yaml)
[ "${#files[@]}" -gt 0 ] || fail "no workflow files found"

for f in "${files[@]}"; do
  grep -q '^permissions:' "$f" || fail "$f missing top-level permissions"
  # Extract jobs block (from 'jobs:' to next top-level key) for hygiene checks
  jobs_block=$(awk '/^jobs:/{injobs=1; next} injobs && /^[A-Za-z]/{exit} injobs{print}' "$f")
  printf '%s\n' "$jobs_block" | grep -qE 'timeout-minutes:' || fail "$f has no job timeouts"
  # Every job block must contain timeout-minutes
  while IFS= read -r job; do
    name="${job%%:*}"
    name="${name#  }"
    awk -v job="$name" '
      $0 ~ "^  " job ":$" {injob=1; next}
      injob && /^  [A-Za-z0-9_-]+:$/ {exit}
      injob && /timeout-minutes:/ {found=1}
      END {exit(found?0:1)}
    ' <(printf '%s\n' "$jobs_block") || fail "$f job '$name' missing timeout-minutes"
  done < <(printf '%s\n' "$jobs_block" | grep -E '^  [A-Za-z0-9_-]+:$' || true)

  # Pin actions: reject @main/@master
  if grep -nE 'uses:\s*[^#]+@(main|master)\b' "$f"; then
    fail "$f uses an unpinned action branch (fix: pin version or SHA)"
  fi
done

if command -v actionlint >/dev/null 2>&1; then
  actionlint -color || fail "actionlint reported workflow errors"
else
  echo "workflow-gate: actionlint not installed locally; YAML hygiene checks passed"
fi

echo "workflows-ok"
