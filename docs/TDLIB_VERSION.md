# TDLib pin

Android uses the official Java/JNI interface. `docs/PLAN.md` still mentions GramMusic's TDLib 1.8.64 (`e0943d06`) as the version the iOS app was read against. That commit is not what Nava builds.

| Field | Value |
|---|---|
| Version | 1.8.69 |
| Commit | `0e88653dcbf4e44c73cb655a05b58cd749a91169` |
| Source | https://github.com/tdlib/td |
| OpenSSL | 3.3.2 (Apache-2.0), static |
| Interface | Java/JNI: `org.drinkless.tdlib.Client` and `org.drinkless.tdlib.TdApi`, native `libtdjni.so` |
| ABIs | `arm64-v8a` in the current artifact. `x86_64` is produced when `ABIS` includes it. |
| Kotlin API | `:shared:telegram:api` plus `:android:telegram` (`TdlibTelegramClient`). `td_json` and generated Kotlin remain the recorded later iOS option ([ADR-0002](adr/0002-tdlib-packaging.md)). |
| Artifact | Outside the repo. Do not commit `.so`, `TdApi.java`, or `Client.java`. |

The commit is tdlib/td `0e88653dcbf4e44c73cb655a05b58cd749a91169` ("Update version to 1.8.69.", 2026-10-20). It was verified on 2026-10-27: `CMakeLists.txt` at that commit declares `project(TDLib VERSION 1.8.69 ...)` and its parent `adfdfb71` still declares 1.8.68. Do not clone, configure, or cache TDLib against any other SHA.

## Build

On Linux or WSL, from the repo:

```bash
tools/build-tdlib-android.sh [WORK_DIR] [OUT_DIR]
```

Defaults: work dir `/mnt/d/Dev/tdlib-build`, output `/mnt/d/Dev/nava-artifacts/tdlib`, `ABIS=arm64-v8a`, `API=26`, OpenSSL `openssl-3.3.2`, NDK `23.2.8568313`. The script checks out the pinned commit and runs upstream `build-openssl.sh` and `build-tdlib.sh` with the Java interface. It writes `java/org/drinkless/tdlib/{Client.java,TdApi.java}`, `jniLibs/<abi>/libtdjni.so`, `BUILD-INFO.txt`, and `SHA256SUMS`.

`:android:telegram` looks for that directory in order:

1. Gradle property `nava.tdlibDir`
2. Environment variable `NAVA_TDLIB_DIR`
3. `<repo>/../nava-artifacts/tdlib`

If `java/org/drinkless/tdlib/TdApi.java` is present, the module copies that Java tree into the build directory and compiles it as generated sources (so Android lint does not parse `TdApi.java`), packages `jniLibs`, and compiles `src/tdlib/kotlin` with `BuildConfig.TDLIB_AVAILABLE=true`. Otherwise it compiles `src/notdlib/kotlin` (Telegram reports unavailable) and `TDLIB_AVAILABLE=false`, so a clean checkout still builds. Configuration logs `Nava TDLib: Java/JNI mode` or `Nava TDLib: stub mode` and does not print the directory.

The 2026-10-27 arm64 build recorded in `SHA256SUMS` (not in git):

```text
94b889b7892982d5cf187424d22ed1427e0be8cec3a93dcc823d4da4e42cc722  jniLibs/arm64-v8a/libtdjni.so
```

`BUILD-INFO.txt` from that run: version 1.8.69, the commit above, Java interface, ABI `arm64-v8a`, API 26, NDK 23.2.8568313, `c++_static`, OpenSSL 3.3.2 static.

## How to update

1. Open the tdlib/td release or tag for the version you want. Copy the full commit SHA. Do not shorten it.
2. Replace the Version and Commit rows in the table above and the `TD_COMMIT` / `TD_VERSION` lines in `tools/build-tdlib-android.sh`. Leave one current pin. Mention the previous pin in the pull request, not as a second row.
3. Skim the upstream changelog for `setTdlibParameters`, `downloadFile`, `searchChatMessages`, and authorization states. Note any break in the PR.
4. Rebuild with `tools/build-tdlib-android.sh` and point `NAVA_TDLIB_DIR` at the new output. Record the new `SHA256SUMS` line here.
5. Re-run the auth reducer tests and the login ViewModel tests.
6. Do not commit `.so` files, TDLib's source tree, `TdApi.java`, or a session database.
7. If the SHA is still unknown, stop. A version number without a commit is not buildable.
