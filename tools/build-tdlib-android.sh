#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Nava contributors
#
# Reproducible TDLib build for Nava (Java/JNI interface: TdApi + Client).
# Wraps the official tdlib/td example/android scripts at the commit pinned
# in docs/TDLIB_VERSION.md. Run on Linux or WSL (Ubuntu 24.04 tested).
#
# Usage: tools/build-tdlib-android.sh [WORK_DIR] [OUT_DIR]
# Env:   ABIS (default "arm64-v8a"), API (default 26), JOBS (default 6),
#        OPENSSL_VERSION (default openssl-3.3.2, Apache-2.0)
# Needs: git, make, g++, gperf, php-cli, perl, JDK (jar, javadoc), unzip, wget.
set -euo pipefail

TD_COMMIT=0e88653dcbf4e44c73cb655a05b58cd749a91169
TD_VERSION=1.8.69
WORK=${1:-/mnt/d/Dev/tdlib-build}
OUT=${2:-/mnt/d/Dev/nava-artifacts/tdlib}
ABIS=${ABIS:-arm64-v8a}
API=${API:-26}
OPENSSL_VERSION=${OPENSSL_VERSION:-openssl-3.3.2}
NDK_VERSION=23.2.8568313
export CMAKE_BUILD_PARALLEL_LEVEL=${JOBS:-6}

# The official scripts call `wget -q` once per download. On flaky links, put a shim first on
# PATH that retries and resumes.
SHIM=$(mktemp -d)
# Files already present in $DL_CACHE (same basename) are copied instead of downloaded, and curl
# is tried when wget gives up.
export DL_CACHE=${DL_CACHE:-$WORK/dl}
cat > "$SHIM/wget" <<'SH'
#!/bin/sh
for a in "$@"; do case "$a" in http*) url="$a";; esac; done
name=$(basename "${url:-x}")
if [ -n "${url:-}" ] && [ -s "$DL_CACHE/$name" ]; then cp "$DL_CACHE/$name" . && exit 0; fi
/usr/bin/wget --tries=10 --waitretry=5 --retry-connrefused --read-timeout=60 -c "$@" && exit 0
[ -n "${url:-}" ] && curl -fL --retry 10 --retry-all-errors -C - -o "$name" "$url"
SH
chmod +x "$SHIM/wget"
export PATH="$SHIM:$PATH"

log() { printf '[%s] %s\n' "$(date '+%F %T')" "$*"; }

mkdir -p "$WORK"
cd "$WORK"
if [ ! -d td/.git ]; then
  log "Fetching tdlib/td at $TD_COMMIT"
  git init -q td
  git -C td remote add origin https://github.com/tdlib/td.git
fi
if [ "$(git -C td rev-parse HEAD 2>/dev/null || true)" != "$TD_COMMIT" ]; then
  git -C td fetch -q --depth 1 origin "$TD_COMMIT"
  git -C td checkout -q --detach FETCH_HEAD
fi
test "$(git -C td rev-parse HEAD)" = "$TD_COMMIT"
grep -q "VERSION $TD_VERSION" td/CMakeLists.txt
log "td at $(git -C td rev-parse HEAD) ($TD_VERSION)"

cd td/example/android
if [ ! -d SDK ]; then
  log "fetch-sdk.sh (Android cmdline tools, NDK $NDK_VERSION, CMake 3.22.1)"
  ./fetch-sdk.sh
fi
FIRST_ABI=${ABIS%% *}
if [ ! -f "third-party/openssl/$FIRST_ABI/lib/libcrypto.a" ]; then
  # build-openssl.sh refuses to run over a partial install left by an interrupted run.
  for attempt in 1 2 3; do
    rm -rf third-party/openssl
    log "build-openssl.sh $OPENSSL_VERSION (static), attempt $attempt"
    if ./build-openssl.sh '' '' '' "$OPENSSL_VERSION"; then break; fi
    [ "$attempt" = 3 ] && { log "OpenSSL build failed"; exit 1; }
    sleep 20
  done
fi
log "build-tdlib.sh Java API=$API ABIS=$ABIS"
./build-tdlib.sh '' '' '' c++_static Java "$API" "$ABIS"

log "Copying outputs to $OUT"
STRIP=SDK/ndk/$NDK_VERSION/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip
mkdir -p "$OUT"
rm -rf "$OUT/java" "$OUT/jniLibs"
cp -r tdlib/java "$OUT/java"
for ABI in $ABIS; do
  mkdir -p "$OUT/jniLibs/$ABI"
  "$STRIP" --strip-unneeded tdlib/libs/"$ABI"/libtdjni.so -o "$OUT/jniLibs/$ABI/libtdjni.so"
done
cp tdlib/tdlib.zip "$OUT/tdlib.zip"
cat > "$OUT/BUILD-INFO.txt" <<INFO
tdlib_version=$TD_VERSION
tdlib_commit=$TD_COMMIT
interface=Java (org.drinkless.tdlib.TdApi + Client, libtdjni.so)
abis=$ABIS
android_api=$API
ndk=$NDK_VERSION
stl=c++_static
openssl=$OPENSSL_VERSION (static)
built=$(date -u '+%FT%TZ')
INFO
( cd "$OUT" && find jniLibs -name '*.so' -exec sha256sum {} \; ) | tee "$OUT/SHA256SUMS"
log "Done."
