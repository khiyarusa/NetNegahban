#!/usr/bin/env bash
# Stage 30 flaky-test quarantine gate. A quarantined test needs an issue link, reason and
# expiry date; expired entries fail CI. Empty list is the required steady state.
set -euo pipefail
ROOT="${1:-$(cd "$(dirname "$0")/../.." && pwd)}"
python3 - "$ROOT/scripts/ci/quarantine.json" <<'PY'
import json, sys, datetime
from pathlib import Path
path = Path(sys.argv[1])
if not path.exists():
    print("QUARANTINE GATE FAIL: missing scripts/ci/quarantine.json", file=sys.stderr); sys.exit(1)
try:
    data = json.loads(path.read_text())
except Exception as exc:
    print(f"QUARANTINE GATE FAIL: invalid JSON: {exc}", file=sys.stderr); sys.exit(1)
if not isinstance(data, list):
    print("QUARANTINE GATE FAIL: must be a JSON list", file=sys.stderr); sys.exit(1)
today = datetime.date.today()
for item in data:
    for key in ("test", "issue", "reason", "expires"):
        if not str(item.get(key, "")).strip():
            print(f"QUARANTINE GATE FAIL: missing {key}: {item}", file=sys.stderr); sys.exit(1)
    try:
        expires = datetime.date.fromisoformat(item["expires"])
    except Exception:
        print(f"QUARANTINE GATE FAIL: invalid expiry: {item}", file=sys.stderr); sys.exit(1)
    if expires < today:
        print(f"QUARANTINE GATE FAIL: expired quarantine for {item['test']} ({expires})", file=sys.stderr); sys.exit(1)
print(f"quarantine-ok ({len(data)} entries)")
PY
