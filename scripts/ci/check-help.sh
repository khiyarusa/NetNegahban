#!/usr/bin/env bash
# Stage 33 help content completeness + creator credit placement gate.
set -euo pipefail
ROOT="${1:-$(cd "$(dirname "$0")/../.." && pwd)}"
cd "$ROOT"
python3 - "$ROOT" <<'PY'
import json, sys
from pathlib import Path
root = Path(sys.argv[1])
raw = root / "android/app/src/main/res/raw"
locales = ["fa", "en", "ru"]
loaded = {}
for loc in locales:
    p = raw / f"help_{loc}.json"
    if not p.exists():
        print(f"HELP GATE FAIL: missing {p}", file=sys.stderr); sys.exit(1)
    loaded[loc] = json.loads(p.read_text())
base = loaded["fa"]
base_cat = [c["id"] for c in base["categories"]]
base_art = [a["id"] for a in base["articles"]]
if len(base_art) < 20:
    print(f"HELP GATE FAIL: too few articles ({len(base_art)})", file=sys.stderr); sys.exit(1)
for loc in locales:
    data = loaded[loc]
    cats = [c["id"] for c in data["categories"]]
    arts = [a["id"] for a in data["articles"]]
    if cats != base_cat:
        print(f"HELP GATE FAIL: category ids differ in {loc}", file=sys.stderr); sys.exit(1)
    if arts != base_art:
        print(f"HELP GATE FAIL: article ids differ in {loc}", file=sys.stderr); sys.exit(1)
    cat_ids = set(cats)
    art_ids = set(arts)
    for c in data["categories"]:
        if len(str(c.get("title", "")).strip()) < 4:
            print(f"HELP GATE FAIL: category title too short in {loc}: {c}", file=sys.stderr); sys.exit(1)
    for a in data["articles"]:
        for key in ("title", "summary"):
            if not str(a.get(key, "")).strip():
                print(f"HELP GATE FAIL: {loc} {a.get('id')} missing {key}", file=sys.stderr); sys.exit(1)
        if a.get("categoryId") not in cat_ids:
            print(f"HELP GATE FAIL: {loc} {a['id']} unknown category", file=sys.stderr); sys.exit(1)
        if not isinstance(a.get("body"), list) or len(a["body"]) < 2 or any(not str(x).strip() for x in a["body"]):
            print(f"HELP GATE FAIL: {loc} {a['id']} body too short/empty", file=sys.stderr); sys.exit(1)
        for rel in a.get("related", []):
            if rel not in art_ids:
                print(f"HELP GATE FAIL: {loc} {a['id']} related target missing: {rel}", file=sys.stderr); sys.exit(1)

# Creator credit: exactly one res string key per locale, zero occurrences in Java/Kotlin sources.
credit = "Amin · Telegram @mozrd"
for rel in ["values/strings.xml", "values-fa/strings.xml", "values-en/strings.xml", "values-ru/strings.xml"]:
    p = root / "android/app/src/main/res" / rel
    text = p.read_text()
    count = text.count(credit)
    if count != 1:
        print(f"HELP GATE FAIL: credit must appear once in {rel}, found {count}", file=sys.stderr); sys.exit(1)
    if 'name="about_credit"' not in text:
        print(f"HELP GATE FAIL: credit must be the about_credit string in {rel}", file=sys.stderr); sys.exit(1)
import subprocess
src = root / "android/app/src/main/java"
hits = subprocess.run(["grep", "-rn", credit, str(src)], capture_output=True, text=True).stdout.strip()
if hits:
    print(f"HELP GATE FAIL: creator credit must not be hardcoded in sources:\n{hits}", file=sys.stderr); sys.exit(1)
about = (src / "com/netnegahban/app/ui/about/AboutScreen.kt").read_text()
if "stringResource(R.string.about_credit)" not in about:
    print("HELP GATE FAIL: AboutScreen must render R.string.about_credit", file=sys.stderr); sys.exit(1)
# Credit must be the last text element before closing the scroll column (no other UI after it).
idx_credit = about.find("R.string.about_credit")
tail = about[idx_credit:]
if "NnSecondaryButton" in tail or "NnPrimaryButton" in tail or "Icon(" in tail:
    print("HELP GATE FAIL: credit must be the final element of About", file=sys.stderr); sys.exit(1)
print(f"help-ok: {len(base_art)} articles x {len(locales)} locales, {len(base_cat)} categories, credit discreet in About only")
PY
