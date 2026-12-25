#!/usr/bin/env bash
# Package release APKs/AAB with clear names, signing label and rendered release notes.
# Usage: package-release.sh <tag> <owner|debug>
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
TAG="${1:?usage: package-release.sh <tag> <owner|debug>}"
MODE="${2:-debug}"
VERSION="${TAG#v}"
OUT="$ROOT/release-assets"
rm -rf "$OUT"
mkdir -p "$OUT"

APK_DIR="android/app/build/outputs/apk/release"
BUNDLE_DIR="android/app/build/outputs/bundle/release"
[ -d "$APK_DIR" ] || { echo "PACKAGE FAIL: release APK dir missing" >&2; exit 1; }

copy_apk() {
  local pattern="$1" dest="$2"
  local src
  src=$(find "$APK_DIR" -maxdepth 1 -name "$pattern" | head -1)
  if [ -z "$src" ]; then
    echo "PACKAGE FAIL: no APK matching $pattern in $APK_DIR" >&2
    find "$APK_DIR" -maxdepth 1 -name '*.apk' >&2 || true
    exit 1
  fi
  cp "$src" "$OUT/$dest"
}

copy_apk 'app-arm64-v8a-release*.apk' "netnegahban-${VERSION}-arm64-v8a.apk"
copy_apk 'app-armeabi-v7a-release*.apk' "netnegahban-${VERSION}-armeabi-v7a.apk"
copy_apk 'app-x86_64-release*.apk' "netnegahban-${VERSION}-x86_64.apk"
copy_apk 'app-universal-release*.apk' "netnegahban-${VERSION}-universal.apk"
AAB=$(find "$BUNDLE_DIR" -maxdepth 1 -name '*.aab' | head -1)
[ -n "$AAB" ] || { echo "PACKAGE FAIL: AAB missing in $BUNDLE_DIR" >&2; exit 1; }
cp "$AAB" "$OUT/netnegahban-${VERSION}.aab"

# Signing state must be truthful: verify APK Signature Scheme with apksigner (v2/v3 signatures
# live in the APK signing block, not META-INF, so unzip cannot detect them).
APKSIGNER="${APKSIGNER:-$(command -v apksigner || true)}"
if [ -z "$APKSIGNER" ]; then
  APKSIGNER=$(find "${ANDROID_SDK_ROOT:-${ANDROID_HOME:-/usr/local/lib/android/sdk}}/build-tools" -name apksigner -type f 2>/dev/null | sort -V | tail -1)
fi
[ -n "$APKSIGNER" ] && [ -x "$APKSIGNER" ] || { echo "PACKAGE FAIL: apksigner not found" >&2; exit 1; }
for apk in "$OUT"/*.apk; do
  if ! "$APKSIGNER" verify "$apk" >/dev/null 2>&1; then
    echo "PACKAGE FAIL: $apk failed apksigner verification (unsigned or corrupt)" >&2
    exit 1
  fi
done

if [ "$MODE" = "owner" ]; then
  SIGN_LABEL="owner-signed (Amin release key via GitHub Secrets)"
else
  SIGN_LABEL="debug-signed — NOT owner-signed; installable after allowing install from browser/files"
fi
cat > "$OUT/SIGNING.txt" <<EOF
tag=$TAG
version=$VERSION
signing=$SIGN_LABEL
commit=${GITHUB_SHA:-local}
EOF

# Render Persian-first release notes from CHANGELOG section + install guidance.
python3 - "$ROOT/CHANGELOG.md" "$VERSION" "$TAG" "$SIGN_LABEL" "$OUT/RELEASE_NOTES.md" <<'PY'
import re, sys
from pathlib import Path
changelog, version, tag, signing, dest = sys.argv[1:6]
text = Path(changelog).read_text()
m = re.search(rf'^## {re.escape(version)}(?:\s+—.*)?$', text, re.M)
section = ""
if m:
    rest = text[m.end():]
    nxt = re.search(r'^## ', rest, re.M)
    section = (rest[:nxt.start()] if nxt else rest).strip()
notes = f"""# نگهبان اینترنت {tag}

{section}

## نصب / Install

- بیشتر گوشی‌ها: `netnegahban-{version}-arm64-v8a.apk`
- گوشی‌های قدیمی ۳۲بیتی: `netnegahban-{version}-armeabi-v7a.apk`
- شبیه‌ساز یا دستگاه‌های کم‌یاب: `netnegahban-{version}-x86_64.apk`
- فایل همه‌منظوره (بزرگ‌تر): `netnegahban-{version}-universal.apk`
- فروشگاه‌ها: `netnegahban-{version}.aab`
- وضعیت امضا / Signing: {signing}
- تأیید فایل: `sha256sum -c SHA256SUMS.txt` سپس مقایسه مقدار چاپ‌شده.
- حداقل اندروید: ۷٫۰ (API 24). بعد از نصب اجازه «نصب از مرورگر/فایل‌ها» را در صورت نیاز فعال کنید.

## Technical

- Tag: {tag}
- Commit: {__import__('os').environ.get('GITHUB_SHA', 'local')}
- Rust core version: 0.1.0, FFI schema: 1
- Checksums: SHA256SUMS.txt (verified in-job after generation)
- SBOM: SBOM-rust.txt, SBOM-gradle.txt
"""
Path(dest).write_text(notes)
PY
echo "package-ok: $(ls -1 "$OUT" | tr '\n' ' ')"
