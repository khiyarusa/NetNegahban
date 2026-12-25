#!/usr/bin/env bash
# Generate simple SBOM listings for Rust and Gradle runtime dependencies.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
OUT="release-assets"
mkdir -p "$OUT"
TAG="${1:-dev}"
{
  echo "# NetNegahban Rust dependency tree (cargo tree --locked), tag $TAG"
  cargo tree --locked --manifest-path core/Cargo.toml
} > "$OUT/SBOM-rust.txt"
(cd android && ./gradlew --no-daemon :app:dependencies --configuration releaseRuntimeClasspath) > "$OUT/SBOM-gradle.txt"
test -s "$OUT/SBOM-rust.txt" && test -s "$OUT/SBOM-gradle.txt"
echo "sbom-ok"
