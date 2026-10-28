---
name: tdlib-android-integration
description: Integrating official TDLib (tdlib/td) into Nava - building the JNI library, client lifecycle, auth flow, audio search/indexing, file download/streaming, reuse of music already downloaded by Telegram apps, build-time keys from ~/.nava-keys/telegram.properties, inline music bots, and Telegram API terms. Use for any code under telegram modules, TDLib build scripts, login screens, or when handling api_id/api_hash.
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
  inspired-by: tdlib/td example/android and docs (BSL-1.0), grammusic-ios (GPL-2.0-or-later, read for behaviour only)
---

# TDLib integration (official only)

## Hard rules
- Use ONLY official TDLib built from https://github.com/tdlib/td (pin a commit; record it in `docs/TDLIB_VERSION.md`). No third-party prebuilt AARs, no MTProto re-implementations, no third-party Telegram SDKs, no web scraping of Telegram, no userbot automation beyond what the user triggers. Respect TDLib's cache: do not delete or rewrite it to force a re-download.
- `api_id` / `api_hash` belong to the owner (my.telegram.org). Build-time values come only from `~/.nava-keys/telegram.properties` (`TELEGRAM_API_ID`, `TELEGRAM_API_HASH`) into `BuildConfig` for debug and release. Path override: `-Pnava.telegramProperties` or `NAVA_TELEGRAM_PROPERTIES`. Without the file the build still succeeds and the runtime credential screen asks; that screen is an advanced override. Never hardcode, log, print, commit, or paste the values. Release builds do not read `local.properties` or the environment for these keys. See `docs/architecture/security.md`.
- Music the official Telegram apps and forks already saved on this device is played from that file. Do not call `downloadFile` when the matcher has linked a local copy. Skill `telegram-downloads-reuse`. Spec: `docs/specs/telegram-downloads-reuse.md`.
- Telegram API Terms: the app must not be named/branded "Telegram", must show it is an unofficial client, must not spam or bulk-collect user data. Session data stays on device.
- TDLib is BSL-1.0 (compatible with GPL-3.0); keep its license text in `third_party/tdlib/LICENSE_1_0.txt` and in the in-app licenses screen.

## Build (Windows dev PC)
- TDLib's Android build (`example/android/`: `check-environment.sh`, `fetch-sdk.sh`, `build-openssl.sh`, `build-tdlib.sh`) is bash-based → run in WSL2 or in GitHub Actions (ubuntu). Prefer CI: a workflow builds `libtdjni.so` for `arm64-v8a`, `armeabi-v7a`, `x86_64` + generated `TdApi.java`/`Client.java`, uploads as an artifact; devs download it into `shared/source-telegram/src/androidMain/jniLibs` + `java`. Cache by TDLib commit hash.
- Before installing NDK/CMake/WSL, check what exists (`sdkmanager --list_installed`, `wsl -l -v`). Put build dirs on drive D.
- Never commit built `.so` files or generated `TdApi.java`. Keep native libraries in the local artifacts directory (`NAVA_TDLIB_DIR`). Do not attach them to a GitHub Release. Annotated tags only (`AGENTS.md`).

## Client lifecycle
- One `TdClient` singleton (Koin `single`) wrapping `Client.create(updateHandler, exceptionHandler, exceptionHandler)`.
- Convert callbacks to coroutines: `suspend fun <T : TdApi.Object> send(fn: TdApi.Function<T>): T` using `suspendCancellableCoroutine`; map `TdApi.Error` to a domain `TelegramError` (code, message). Updates → `MutableSharedFlow<TdApi.Update>(extraBufferCapacity = 256)`.
- Never block TDLib's callback thread; hop to an injected dispatcher.
- `setTdlibParameters`: `databaseDirectory`/`filesDirectory` under app files dir (`noBackupFilesDir` for DB), `useFileDatabase=true`, `useChatInfoDatabase=true`, `useMessageDatabase=true`, `systemLanguageCode` from locale, `deviceModel`, `applicationVersion` from BuildConfig, `databaseEncryptionKey` = random 32 bytes stored via Android Keystore-wrapped key.
- `SetLogVerbosityLevel(1)` in release; never ship verbose logs (they contain message text).

## Auth state machine
Observe `updateAuthorizationState`: `WaitTdlibParameters` → `WaitPhoneNumber` → `WaitCode` → (`WaitPassword`) → `Ready`; also `WaitOtherDeviceConfirmation` (QR login), `LoggingOut`, `Closed`. Model it as a sealed `AuthState` in domain; the login UI is a pure function of it. Support QR login (`requestQrCodeAuthentication`) as first option.

## Music features
- Library index: for chosen chats/channels, `searchChatMessages(chatId, query="", filter=SearchMessagesFilterAudio, fromMessageId, limit=100)` paging; global with `searchMessages(..., filter=SearchMessagesFilterAudio)`. Also include documents with audio MIME. Map `MessageAudio.audio` (duration, title, performer, fileName, mimeType, albumCoverThumbnail, audio.id) → domain `Track` and upsert into Room. Incremental sync via `updateNewMessage`/`updateDeleteMessages`.
- Downloads: `downloadFile(fileId, priority 1..32, offset, limit, synchronous=false)`; observe `updateFile`. Streaming → see `media3-playback-service` (TdlibDataSource). Offline = completed download + Room flag; `cancelDownloadFile`/`deleteFile` to free space.
- Inline bots: `getInlineQueryResults(botUserId, chatId, userLocation=null, query, offset)`; results of type `InlineQueryResultAudio`/`Document` → preview + "save to Saved Messages" via `sendInlineQueryResultMessage` ONLY on explicit user tap.
- Respect flood limits: handle error 429 `FLOOD_WAIT_x` with backoff; throttle indexing (<= 1 request / 300 ms per chat).

## Testing
- Domain mapping and state machine in `commonTest`/JVM tests with a fake `TdClient` emitting canned `TdApi` objects. No real network in unit tests. Real-account smoke test only manually by the owner with his test account.
- Download reuse: keep the matcher tests in skill `telegram-downloads-reuse`. A linked local file must not call `downloadFile`.
