#!/usr/bin/env bash
# Changelog completeness gate for a release tag (fa + en + known limitations + no hype).
# Usage: check-changelog.sh [tag]; with no tag checks the 1.0.0 entry exists.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
TAG="${1:-v1.0.0}"
VERSION="${TAG#v}"
FILE="CHANGELOG.md"
[ -s "$FILE" ] || { echo "CHANGELOG GATE FAIL: missing $FILE" >&2; exit 1; }
python3 - "$FILE" "$VERSION" <<'PY'
import re, sys
from pathlib import Path
text = Path(sys.argv[1]).read_text()
version = sys.argv[2]
pattern = re.compile(rf'^## {re.escape(version)}(?:\s+—.*)?$', re.M)
m = pattern.search(text)
if not m:
    print(f"CHANGELOG GATE FAIL: no entry for {version}", file=sys.stderr); sys.exit(1)
start = m.end()
nxt = re.search(r'^## ', text[start:], re.M)
section = text[start:start + nxt.start()] if nxt else text[start:]
for needed in ("### فارسی", "### English"):
    if needed not in section:
        print(f"CHANGELOG GATE FAIL: {version} missing {needed}", file=sys.stderr); sys.exit(1)
lower = section.lower()
if not ("شناخته" in section or "known limitation" in lower):
    print(f"CHANGELOG GATE FAIL: {version} missing honest known-limitations section", file=sys.stderr); sys.exit(1)
if len(section.strip()) < 250:
    print(f"CHANGELOG GATE FAIL: {version} entry too shallow", file=sys.stderr); sys.exit(1)
banned = re.compile(r'\b(fastest|booster|boost your internet|circumvent|bypass censorship|vpn tunnel)\b', re.I)
if banned.search(section):
    print(f"CHANGELOG GATE FAIL: marketing/forbidden claim in {version}", file=sys.stderr); sys.exit(1)
print(f"changelog-ok: {version}")
PY
