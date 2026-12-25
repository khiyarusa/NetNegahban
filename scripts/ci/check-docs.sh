#!/usr/bin/env bash
# Docs completeness gate: mandatory documents/stages/skills exist and are not stubs.
# Usage: check-docs.sh [repo-root]
set -euo pipefail
ROOT="${1:-$(cd "$(dirname "$0")/../.." && pwd)}"
cd "$ROOT"

fail() { echo "DOCS GATE FAIL: $*" >&2; exit 1; }
ok() { echo "docs-ok: $*"; }

# 1. Mandatory root documents
for f in README.md AGENTS.md PROGRESS.md CHANGELOG.md prompts/master-prompt.md; do
  [ -s "$f" ] || fail "missing or empty: $f (fix: restore the document)"
done

# 2. Core docs 00-14
for n in $(seq -w 0 14); do
  f="docs/$n-"*.md
  # shellcheck disable=SC2086
  set -- $f
  [ -e "$1" ] || fail "missing docs/$n-*.md (fix: restore document $n)"
  [ -s "$1" ] || fail "empty document: $1"
  lines=$(wc -l < "$1")
  [ "$lines" -ge 40 ] || fail "$1 too shallow ($lines lines < 40) (fix: do not stub docs)"
done

# 3. All 40 stage specs, minimum content
count=$(find docs/stages -maxdepth 1 -name 'stage-*.md' | wc -l | tr -d ' ')
[ "$count" -eq 40 ] || fail "expected 40 stage files, found $count (fix: restore docs/stages/stage-00..39.md)"
for i in $(seq -w 0 39); do
  f="docs/stages/stage-$i.md"
  [ -s "$f" ] || fail "missing stage spec: $f"
  lines=$(wc -l < "$f")
  [ "$lines" -ge 60 ] || fail "$f too shallow ($lines lines < 60) (fix: restore full stage brief)"
done

# 4. Skills (18 minimum, non-stub)
scount=$(find skills -mindepth 2 -maxdepth 2 -name SKILL.md | wc -l | tr -d ' ')
[ "$scount" -ge 18 ] || fail "expected >= 18 skills, found $scount"
for f in skills/*/SKILL.md; do
  lines=$(wc -l < "$f")
  [ "$lines" -ge 40 ] || fail "$f too shallow ($lines lines < 40)"
done

# 5. Product invariants
grep -q "Amin · Telegram @mozrd" README.md || fail "README missing creator credit rule"
grep -q "Amin · Telegram @mozrd" AGENTS.md || fail "AGENTS missing creator credit rule"
grep -qi "Rust" docs/11-rust-max-speed-and-tools.md || fail "docs/11 must state Rust core rules"
grep -qi "Persian" AGENTS.md || fail "AGENTS must state Persian-first law"
grep -qi "مرسی" /dev/null 2>/dev/null || true

# 6. PROGRESS table has all 40 rows
for i in $(seq -w 0 39); do
  grep -q "^| $i " PROGRESS.md || fail "PROGRESS.md missing evidence row for stage $i (fix: keep table frozen, one row per stage)"
done

total=$(find . -path ./.git -prune -o -name '*.md' -print0 | xargs -0 wc -l | tail -1 | awk '{print $1}')
[ "$total" -ge 8000 ] || fail "documentation set too shallow: $total lines < 8000"
ok "docs/stages/skills complete; total markdown lines: $total"
