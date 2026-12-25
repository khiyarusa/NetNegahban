#!/usr/bin/env bash
# Generate SHA256SUMS over all release assets and verify them in-job.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT/release-assets"
shopt -s nullglob
files=(*.apk *.aab SBOM-*.txt RELEASE_NOTES.md SIGNING.txt)
[ "${#files[@]}" -gt 0 ] || { echo "CHECKSUM FAIL: no release assets" >&2; exit 1; }
sha256sum "${files[@]}" > SHA256SUMS.txt
sha256sum -c SHA256SUMS.txt
echo "checksums-ok: ${#files[@]} files verified"
