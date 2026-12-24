#!/usr/bin/env bash
# Build Android app on CI: generate UniFFI Kotlin bindings from host cdylib, cross-compile
# native libs per ABI, then lint, unit/screenshot tests, debug + unsigned release APKs.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT/core"

echo "::group::Host FFI library + Kotlin bindings"
cargo build -p nn-ffi --locked
rm -rf "$ROOT/android/app/build/generated/uniffi"
mkdir -p "$ROOT/android/app/build/generated/uniffi"
cargo run -p nn-ffi --features cli --bin uniffi-bindgen -- generate \
  --library target/debug/libnetnegahban_core.so \
  --language kotlin --out-dir "$ROOT/android/app/build/generated/uniffi"
test -s "$ROOT/android/app/build/generated/uniffi/uniffi/netnegahban_core/netnegahban_core.kt"
echo "::endgroup::"

echo "::group::Cross-compile native library per ABI"
rm -rf "$ROOT/android/app/src/main/jniLibs"
cargo ndk \
  -t arm64-v8a -t armeabi-v7a -t x86_64 \
  -o "$ROOT/android/app/src/main/jniLibs" \
  build -p nn-ffi --release --locked
find "$ROOT/android/app/src/main/jniLibs" -name 'libnetnegahban_core.so' -exec ls -lh {} \;
echo "::endgroup::"

cd "$ROOT/android"
./gradlew --no-daemon --stacktrace \
  lintDebug \
  testDebugUnitTest \
  assembleDebug \
  assembleDebugAndroidTest \
  assembleRelease

echo "Android build + tests complete"
find app/build/outputs/apk -name '*.apk' -exec ls -lh {} \;
