#!/usr/bin/env bash
# Stage 34 store listing asset gate: dimensions, locale completeness and honest copy checks.
set -euo pipefail
ROOT="${1:-$(cd "$(dirname "$0")/../.." && pwd)}"
cd "$ROOT"
python3 - "$ROOT" <<'PY'
import re, sys
from pathlib import Path
from PIL import Image
root = Path(sys.argv[1])
store = root / "store"
fail = lambda m: (print(f"STORE GATE FAIL: {m}", file=sys.stderr), sys.exit(1))
icon = store / "icon_512.png"
if not icon.exists(): fail("missing store/icon_512.png")
with Image.open(icon) as im:
    if im.format != "PNG" or im.size != (512, 512): fail(f"icon must be 512x512 PNG, got {im.format} {im.size}")
fg = store / "feature_graphic_1024x500.png"
if not fg.exists(): fail("missing store/feature_graphic_1024x500.png")
with Image.open(fg) as im:
    if im.format != "PNG" or im.size != (1024, 500): fail(f"feature graphic must be 1024x500 PNG, got {im.format} {im.size}")
for lang, minimum in (("fa", 6), ("en", 4)):
    d = store / "screenshots" / lang
    shots = sorted(d.glob("*.png")) if d.exists() else []
    if len(shots) < minimum: fail(f"need >= {minimum} {lang} screenshots, found {len(shots)}")
    for s in shots:
        with Image.open(s) as im:
            if im.format != "PNG" or im.size != (1080, 1920):
                fail(f"screenshot {s} must be 1080x1920 PNG, got {im.format} {im.size}")
# Listings: fa primary + en + ru complete, honest copy (no hype/forbidden claims).
required = {
    "listing_fa.md": ["## توضیح کوتاه", "## توضیح کامل", "## دسته‌بندی و کلیدواژه‌ها"],
    "listing_en.md": ["## Short description", "## Full description", "## Category and keywords"],
    "listing_ru.md": ["## Краткое описание", "## Полное описание", "## Категория и ключевые слова"],
}
banned = re.compile(r'\b(fastest|booster|boost your|circumvent|bypass censorship|vpn tunnel|fake gps|best vpn)\b', re.I)
for name, headers in required.items():
    p = store / name
    if not p.exists(): fail(f"missing store/{name}")
    text = p.read_text()
    for h in headers:
        if h not in text: fail(f"{name} missing heading {h}")
    if len(text) < 700: fail(f"{name} too shallow")
    if banned.search(text): fail(f"{name} contains exaggerated/forbidden claim")
ds = store / "data_safety.md"
if not ds.exists() or len(ds.read_text()) < 500: fail("missing/shallow store/data_safety.md")
txt = ds.read_text().lower()
for phrase in ("no data collected", "no data shared", "network use disclosure", "permissions"):
    if phrase not in txt: fail(f"data_safety.md missing '{phrase}'")
print("store-assets-ok: icon, feature graphic, screenshots, listings fa/en/ru, data safety")
PY
