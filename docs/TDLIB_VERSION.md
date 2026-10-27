# TDLib pin

This file is the pin. `docs/PLAN.md` still mentions GramMusic's TDLib 1.8.64 (`e0943d06`). That is the version the iOS app was read against. It is not the commit Nava builds.

| Field | Value |
|---|---|
| Version | 1.8.69 |
| Commit | `0e88653dcbf4e44c73cb655a05b58cd749a91169` |
| Source | https://github.com/tdlib/td |
| OpenSSL | 3.x (Apache-2.0) |
| ABIs | `arm64-v8a`, `x86_64` |
| Kotlin API | `td_json` plus generated Kotlin (`docs/adr/0002-tdlib-packaging.md`) |
| Artifact | `libtdjson.so` from CI. Do not commit it. |

The commit is tdlib/td `0e88653dcbf4e44c73cb655a05b58cd749a91169` ("Update version to 1.8.69.", 2026-10-20). It was verified on 2026-10-27: `CMakeLists.txt` at that commit declares `project(TDLib VERSION 1.8.69 ...)` and its parent `adfdfb71` still declares 1.8.68. Do not clone, configure, or cache TDLib against any other SHA.

The Java `TdApi` / `libtdjni.so` path described in skill `tdlib-android-integration` is the fallback in ADR-0002, not the current pin.

## How to update

1. Open the tdlib/td release or tag for the version you want. Copy the full commit SHA. Do not shorten it.
2. Replace the Version and Commit rows in the table above. Leave one current pin. Mention the previous pin in the pull request, not as a second row.
3. Skim the upstream changelog for `setTdlibParameters`, `downloadFile`, `searchChatMessages`, and authorization states. Note any break in the PR.
4. Point the CI cache key and the codegen input at the new SHA (`docs/IMPLEMENTATION_GUIDE.md` tickets P0-12 and P0-16).
5. Regenerate the Kotlin TL types from that commit's `td_api.tl` and re-run the auth mapping tests and the fake-transport test.
6. Do not commit `.so` files, TDLib's source tree, or a session database.
7. If the SHA is still unknown, stop. A version number without a commit is not buildable.
