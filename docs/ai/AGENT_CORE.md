<!-- SPDX-License-Identifier: GPL-3.0-or-later -->
# Nava agent core rules (shared by Cline, OpenCode, Kilo, Crush, Aider)

This is the ONE shared rule file for every coding CLI. Each tool's own config loads it:
OpenCode `opencode.json`, Kilo `kilo.jsonc`, Cline `.clinerules/`, Crush `.crush.json`, Aider `.aider.conf.yml`.
Tool-specific notes live in `docs/ai/tools/<tool>.md`. Standing project rules: `AGENTS.md` (wins on conflict).

Also read `docs/PROJECT_MEMORY.md` first (vision, requirements, decision log, known issues, how work is dispatched). Append new dated decisions to its log. OpenCode, Kilo, Crush, and Aider auto-load that file through their project config. OpenClaw and Hermes pointers: `docs/ai/tools/openclaw.md` and `docs/ai/tools/hermes.md`.

Future work follows only the owner's stated requests. Do not start unrequested or unusual work.

## 0. What Nava is
GPL-3.0-or-later Android music player (Kotlin, Compose Material 3, Room KMP, Media3, Koin, Coil 3, DataStore).
Plays on-device music plus Telegram music ALREADY on the phone (read-only, never download, no streaming).
Package root `io.github.sirtypeofficial.nava`. Flavors `gms` and `foss`. minSdk 26. English + Persian (RTL).
Owner loves the current design: NEVER redesign UI. Change visuals only when the task says so.

## 1. Project map (module -> what lives there -> key files)
| Module | Role | Key classes |
|---|---|---|
| `:shared:model` | pure models, dispatchers, text normalizing | `Models`, `NavaDispatchers`, `DisplayMetadataNormalizer`, `TextFold` |
| `:shared:database` | Room KMP DB (schema version 9, schemas in `shared/database/schemas`) | `NavaDatabase`, `Entities`, `LibraryDao`, `PinnedFolderDao`, `PlaylistDao` |
| `:shared:settings` | DataStore settings, lyrics, ReplayGain, crossfade, swipe | `SettingsRepository`, `LibraryAudioSettings`, `Crossfade`, `RowSwipe`, `LyricsSource` |
| `:shared:library` | repositories, Home shelves, paging, Telegram matching | `LibraryRepository`, `HomeRepository`, `HomeShelves`, `PinnedFolders`, `LibraryCursorPagingSource`, `TelegramLocalMatcher`, `HiddenIndex` |
| `:shared:player:api` | queue, resume, next-up logic | `Queue`, `QueueAdvance`, `QueueBuilder`, `QueueContext`, `Resume` |
| `:shared:local` | scan policy and Telegram path knowledge | `ScanPolicy`, `MusicSource`, `ShizukuSource`, `TelegramDownloadLocations`, `ExternalAudioIndex` |
| `:shared:telegram:api` | TDLib-facing interfaces (sign-in disabled in 0.8.1) | `TelegramClient`, `AuthReducer` |
| `:shared:ui:designsystem` | theme tokens | `NavaTheme`, `NavaTokens`, `ThemeResolver` |
| `:android:local` | MediaStore / SAF / Shizuku scanning | `MediaStoreMusicSource`, `SafAudioSource`, `ExternalLibraryIndexer`, `ShizukuAudioProvider`, `ShizukuFileAccess`, `ShizukuTelegramSource`, `TelegramDataWalk`, `ObserverDebounce` |
| `:android:player` | Media3 service and playback | `NavaPlaybackService`, `AndroidPlayerController`, `MediaControllerPlayerClient`, `PlaybackResume`, `EqualizerEffect`, `LoudnessAudioProcessor`, `NavaDataSource` |
| `:android:telegram` | TDLib client (official TDLib only) | `TdlibTelegramClient` |
| `:android:app` | Compose UI, ViewModels, DI, widget | `ui/home/HomeScreen`, `ui/library/LibraryScreen`, `FolderBrowseScreen`, `ui/search/SearchScreen`+`SearchViewModel`, `ui/player/PlayerScreens`+`NowPlayingViewModel`, `ui/settings/SettingsScreen`+`SettingsViewModel`+`SettingsSourcesScreen`, `QueueSheet`, `NavaApplication` |

Sources: `<module>/src/commonMain|androidMain/kotlin/...` (shared), `android/<m>/src/main/kotlin/...`.
Tests: shared `src/commonTest`, android `src/test` (JUnit4 + Robolectric + Compose UI test). Strings: `android/app/src/main/res/values` and `values-fa`.
Search with `git grep -n "<Symbol>"` before reading (ripgrep is NOT installed on the build PC). Read only what you need.

## 2. Build and test (Windows, PowerShell 5, repo root)
- One Gradle build at a time. Use `;` not `&&`. Files are UTF-8 without BOM.
- Narrow test first: `.\gradlew.bat :android:app:testGmsDebugUnitTest --tests "*Name*" --console=plain`
  (shared modules: `.\gradlew.bat :shared:library:testAndroidHostTest --console=plain`; android libs: `:android:local:testDebugUnitTest`).
- Compile check: `.\gradlew.bat :android:app:compileGmsDebugKotlin --console=plain`
- Full gate (must pass before you say done): `.\gradlew.bat check --console=plain` then `.\gradlew.bat :android:app:assembleGmsDebug --console=plain`. For agents this IS the gate; the long task list in AGENTS.md section 9 is the manual release gate.
- Env on this PC: ANDROID_HOME=D:\Dev\Android\Sdk, GRADLE_USER_HOME=D:\Dev\.gradle. Never put caches/SDK on C.

## 3. Code conventions
- SPDX header on every new source file: `// SPDX-License-Identifier: GPL-3.0-or-later` and `// Copyright (C) 2026 Nava contributors`. Never remove headers or the grammusic-ios / @Haskeptic credit.
- Official Kotlin style, 4 spaces, explicit return types on public functions. `internal` ONLY for code used inside the same module; anything used by another module or by another module's tests (for example `:android:app` tests using a `:shared:*` class) is public. (0.8.2: an `internal fun` in `:shared:settings` broke `:android:app` tests three rounds in a row.)
- Coroutines: injected dispatchers (`NavaDispatchers`), structured concurrency; no `GlobalScope`, no `runBlocking` outside tests, no raw `Thread`.
- NO DB/IO/tag/cover work on the main thread. Use `withContext(dispatchers.io)` / Flow `flowOn`.
- ViewModels expose immutable `UiState` via `StateFlow`; one-off events as a sealed interface.
- Koin for DI: add bindings in the module's existing `*Module.kt`; do not invent a new DI style.
- Room: any schema change needs a version bump, an explicit `Migration`, an exported schema and a migration test.
- Media3: keep player calls on the player's application thread; never block it with DB or file reads.
- Compose: reuse existing components in `ui/components` and `NavaTheme` tokens; no hard-coded strings, colors or dp; use start/end (RTL); TalkBack labels; touch targets >= 48dp.
- Every user-visible string in English (`values`) AND Persian (`values-fa`); `StringParityTest` must pass.
- `commonMain` never imports `android.*`, `androidx.media3.*`, `org.drinkless.tdlib.*`.
- No new third-party dependencies unless the task says so. Versions only via `gradle/libs.versions.toml`.
- Every behaviour change ships with a test in the same change.

## 3a. API changes that must not break other code
- A new member of an existing interface gets a default body (`get() = flowOf(emptyList())`, `{}`), because fakes and
  anonymous objects in tests implement the interface too. Find implementors first: `git grep -n ": <Interface>"` and `git grep -n "object : <Interface>"`.
- A new parameter of an existing `@Composable` or public function gets a default value and goes LAST, so existing
  callers and Compose tests keep compiling. Find callers: `git grep -n "<FunctionName>("`.
- Never call `GlobalContext.get()`/`koin.get()` from a new composable; take the value as a parameter from the route.

## 3b. Song metadata is hostile input
- Title/artist/album/genre/file names can contain U+0000 (ID3 v2.4 multi-value separator), control and bidi characters,
  invalid UTF-16, 10k-char strings, `<unknown>`, markup and ad spam. Covers can be corrupt or 6000x6000.
- Ingestion: text goes through `MetadataSanitizer.text()` (`:shared:model`) before it is stored; year/track/duration through
  `MetadataSanitizer.year/trackNumber/durationMs`. File locators (paths, URIs) are never altered.
- Display: through `DisplayMetadataNormalizer.clean()` and, in Compose, `isolate()`. `UNKNOWN_CREDIT_BUCKET` is an internal
  sentinel: never show it, never put it in UI models or semantics. Never build strings with U+0000.
- A U+0000 in the accessibility tree crashes uiautomator ("Illegal character (U+0)"), which blinds every UI test.
- Bitmaps from tags: decode with a sample size and a pixel budget; catch `OutOfMemoryError` and return no artwork.
- Tests for metadata code use the hostile corpus (`kit-0.8.3/fixtures/hostile`, see its MANIFEST.tsv) or equivalent strings.

## 3c. Tests are the specification
- When a task lists pre-written tests, they are already committed. Make them pass by changing production code only.
- NEVER edit, delete, rename, `@Ignore` or weaken an existing test unless the task lists that file under CHANGE.
  The operator gate fails the change automatically (TEST GUARD). If a test seems wrong, report `TEST DISAGREEMENT`.

## 4. Weak-model protocol (MANDATORY, in this order)
1. RESTATE: Task (1 sentence), Done when (2-4 checks), Out of scope.
2. LOCATE: `git grep -n` first, then write `READ: ...` and `CHANGE: ...`. CHANGE must be <= 3 files.
   More than 3 files or crossing UI+DB+player layers -> STOP and write a handoff brief instead.
3. PLAN: max 5 bullets, each = file + function + exact change.
4. EDIT: smallest diff. Keep names and formatting. Never rewrite a whole file to change a few lines.
   Never delete code you do not understand. No TODO/placeholder implementations. Do not invent APIs or Gradle plugins: grep for them.
   Write each function once. If your output starts repeating the same lines, stop and report.
5. VERIFY: run the task's VERIFY command (the same subset the operator gate runs), then the full gate (section 2) if asked. Paste the real last lines of output.
   On failure: read the FIRST error, fix, re-run. Max 3 attempts, then report honestly.
6. REPORT:
   ```
   Changed: <files>
   Why: <1-2 lines>
   Verified: <command> -> <result line>
   Risks / not done: <list or "none">
   ```
NEVER say "done", "fixed" or "should work" without the command output that proves it.

## 5. Forbidden actions
- Never print, read aloud, log or commit secrets: keystores (`*.jks`, `*.keystore`), `keystore.properties`, `local.properties`, `google-services.json`, `telegram.properties`, api_id/api_hash values, `.env`, API keys, `~/.nava-keys/`. `RepositoryHygieneTest` must stay green.
- Never delete files outside your own diff; never `git clean`, `git reset --hard`, force-push or rewrite history.
- Never push, merge, tag, release or open PRs (the operator script does it). Commit locally only if the task says so.
- Never touch branch `feat/m4-telegram`. Never change repo visibility.
- No UI redesign. No GramMusic name/brand anywhere. Do not copy Octave assets/code/text.
- No system changes: no registry, PATH, execution policy, Defender/firewall, admin elevation, or `curl ... | sh` style scripts.
- Do not kill processes you did not start (Gradle daemons, emulator, other agents).
- Telegram: official TDLib only; Telegram files are read-only; never download or re-download music. Sign-in stays commented out/hidden.
- Never use Claude models or `auto`/`fusion`/`free-router`/`kilo-auto` routers. **Nava: no Cursor models/cloud agents; free models via FreeLLMAPI only (confirmed by owner Nov 23, 2026).** Do not use Cursor, cursor-agent, Cursor models, or cloud agents for this repo, including for heavy or architecture work. See `docs/PROJECT_MEMORY.md` §11.
