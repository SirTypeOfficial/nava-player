# Progress

Handoff log for coding sessions. Append one block when a ticket finishes or stops. Keep each block to 15 lines or fewer. Do not rewrite older blocks.

## Template

```text
### YYYY-MM-DD — P0-00 short title
- Status: done | blocked
- Files:
- Tests:
- Next:
- Open:
```

## Log

### 2026-10-27 — M0: P0-01, P0-02, P0-03, P0-06, P0-07, P0-08 skeleton
- Status: done (branch feat/m0-skeleton)
- Versions: Gradle 9.8.2, AGP 9.4.1, Kotlin 2.4.21, Compose Multiplatform 1.12.2, activity-compose 1.13.0, compileSdk 37 (android-37.0), targetSdk 36, minSdk 26. Compose 1.12 requires compileSdk 37 and AGP 9.1+, and AGP 9.4 requires Gradle 9.6+, so the guide's 9.2.0 wrapper start point was bumped.
- Modules: shared model, database, settings, dedup, library, player:api, local, telegram:api, ui:designsystem; android player, local, app. Extra convention: nava.android.library.
- Tests: `:android:app:testFossDebugUnitTest` (credential parser 3, foss manifest 2), `:shared:model:testAndroidHostTest` (CopyId 3, TextFold 6). All pass.
- Build: `:android:app:assembleFossDebug` and `assembleGmsDebug` green on Windows 11, JDK 21.
- Deferred: iOS targets (P0-04), detekt/ktlint (P0-05). Theme shell uses Compose Material until M3 moves it to Material 3.
- Next: M1 local playback (P0-09, P1-07, P1-14, P1-15, P1-17 subset).

### 2026-10-27 — M1a: P0-09, P0-11, P1-07, P1-14, P1-15 data and playback layer
- Status: done (branch feat/m1-local-playback)
- Versions: Room 2.8.5, KSP 2.3.12, sqlite-bundled 2.7.1, Koin 4.2.2, coroutines 1.11.0, Media3 1.11.1, Robolectric 4.17 (tests on SDK 35).
- Files: `:shared:database` schema v1; `:shared:library` LibraryRepository + Koin graph; `:android:local` MediaStore scanner; `:shared:player:api` QueueManager/SkipBudget (ALG-05); `:android:player` NavaPlaybackService + AndroidPlayerController.
- Tests: NavaDatabaseTest 1, KoinGraphTest 1, LocalScanRepositoryTest 1, MediaStoreMusicSourceTest 1, ObserverDebounceTest 1, QueueManagerTest 17, PlayerControllerTest 4. All pass.
- Open: `local_audio` is indexed on `size_bytes` only (`fast_hash` lives on `track_copy`). Gapless preload not wired. FTS is P0-10.
- Next: M1b library, mini player, Now Playing and queue UI.

### 2026-10-27 — M1b local music UI (P1-01, P1-12, P1-17 subset)
- Status: done (branch feat/m1-local-playback, released as v0.1.0)
- Versions: Compose Material 3 via the CMP `compose.material3` accessor (plugin-aligned, not a catalog pin). Navigation 2.9.1, lifecycle 2.9.2, androidx material-icons-extended 1.7.8 (no CMP 1.12.2 artifact exists), coroutines-android 1.11.0.
- Files: `NavaTheme` light/dark Ink scheme; `:android:app` permission gate, library tabs, album/artist detail, mini player, Now Playing, queue sheet; en + fa strings.
- Tests: `LibraryViewModelTest` (list + play index, permission scan), `NowPlayingViewModelTest` (metadata, previous/shuffle/jump/move, position clock). Command: `.\gradlew.bat :android:app:assembleFossDebug :android:app:testFossDebugUnitTest --console=plain`.
- Open: album art stays a placeholder (`LibraryRow` has no art URI). Search/Settings are placeholders. Queue edit is move up/down. Previous-at-4s already lives in `AndroidPlayerController` (restart window is 3s). Theme presets, Vazirmatn, and Persian digits stay for the theme/i18n tickets.
- Build: `:android:app:assembleFossDebug` and `:android:app:testFossDebugUnitTest` green (JDK 21, Windows 11). Merged manifest has NavaPlaybackService with foregroundServiceType=mediaPlayback. Not yet tested on a device.
- Next: M2 duplicate detection, or Coil album art and FTS search (P0-10).

### 2026-10-27 — M2 album art, folded search, L1–L3 hide
- Status: implemented on `feat/m2-library-polish-dedup`. Gradle was blocked by the shell hook and was not retried, so this session did not compile or run tests.
- Versions: Coil 3.6.3 (`io.coil-kt.coil3:coil-compose`), DataStore Preferences core 1.3.0. Search is indexed LIKE on folded title/artist/album (prefix before infix). Room FTS4 was not used.
- Schema: Room version 2, `Migration1To2` adds the folded columns and `local_audio.media_store_album_id`. `schemas/.../2.json` is written by the Room compiler on the next database build.
- Files: `:shared:dedup` engine and xxHash64; `:shared:settings` hide-duplicates DataStore; `:shared:library` search plus post-scan rebuild; `:android:app` `AlbumArt`, Search, Settings; `:android:local` MediaStore album id. en + fa strings.
- Tests added: `DuplicateDetectionTest`, `SettingsRepositoryTest`, `SearchRepositoryTest` (Arabic kaf/yeh, case, prefix rank, hide), `SearchViewModelTest` (200 ms debounce and play), library hide filter.
- Open: MediaStore scan does not hash file bytes, so `fast_hash` stays null and L2 does not run until a hasher exists. `fastHash(0, empty, empty)` includes the 8-byte size; the empty xxHash64 vector is tested on the helper. L4/L5 are out of scope. Not run on a device.
- Next: `.\gradlew.bat :android:app:assembleFossDebug :shared:dedup:testAndroidHostTest :shared:settings:testAndroidHostTest :shared:library:testAndroidHostTest :android:local:testDebugUnitTest :android:app:testFossDebugUnitTest --console=plain`
- M2 operator build: assembleFossDebug, assembleFossRelease and all unit tests green (80 tests). Operator fixed a nullable smart-cast in LibraryRepository, Coil 3 painter.state as StateFlow in AlbumArt, and a dedup test whose default titles formed an L3 edge. L2 needs a scanner-side hasher (fast_hash still null for local files).

### 2026-10-27 — M3 theme engine
- Status: implemented on `feat/m3-themes`. Gradle was not run (shell blocked); operator builds.
- Versions: androidx.palette:palette 1.0.0. Accent schemes are a local tonal mix. Dynamic color uses Material 3 `dynamicLightColorScheme` / `dynamicDarkColorScheme` on API 31+.
- Presets: Ink (default), Ocean, Forest, Sunset, Rose, Lavender. AMOLED blacks background, surface, and surfaceContainer* only in dark mode. Light ignores AMOLED.
- Files: `:shared:ui:designsystem` ThemeSettings/buildColorScheme/NavaTheme locals; `:shared:settings` DataStore themeMode, amoled, themeSource, remembered preset id, artworkColors; `:android:app` MainActivity, Settings appearance, Now Playing Palette accent; `:android:local` 64 KiB head/tail fast hash via ContentResolver (a failed read leaves it null).
- Tests added, not executed: `ColorSchemeTest`, `SettingsRepositoryTest.themeDefaultsAndRoundTrip`, `SettingsViewModelTest`.
- Open: Firuze from design-system.md is not in the picker. No WCAG contrast test and no S19 preview strip. Gapless skipped. Not run on a device.
- Next: `.\gradlew.bat :shared:ui:designsystem:testAndroidHostTest :shared:settings:testAndroidHostTest :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.settings.SettingsViewModelTest :android:local:testDebugUnitTest --tests io.github.sirtypeofficial.nava.local.platform.MediaStoreMusicSourceTest :android:app:assembleFossDebug --console=plain`
- M3 operator build: 87 unit tests pass (0 failures); assembleFossDebug and assembleFossRelease (R8, arm64-v8a, v2-signed, 4.0 MB) succeed; no new R8 keep rules needed.

### 2026-10-27 — P1/P2 first-launch ANR and incremental scan
- Status: implemented on `fix/startup-anr-scan`. Gradle was not run (operator builds).
- Cause: `LibraryViewModel` called `scanner.scan` on Main; `MediaStoreMusicSource.sync` walked the cursor and read 128 KiB per file on that same thread.
- Fix: injected IO dispatcher; Mutex coalesces a second sync into one follow-up; reuse `fastHash` when size and mtime match (null hash is retried); API 30+ generation skip unless `UserRefresh`, stored in existing `library_meta`; metadata batches of 500, then hash batches of 100, dedup once; `ScanProgress` bar on the library screen; StrictMode `penaltyLog` when debuggable; observer registration is posted to IO.
- Tests added, not executed: `MediaStoreMusicSourceTest` (unchanged size/mtime, changed mtime, serialized syncs), `LocalScanRepositoryTest.storedHashIsKeptUntilTheFileChanges`.
- Open: not run on a device. No Room migration (generation already lives in `library_meta`). Debug StrictMode will also log the existing Room open on the main thread in `onCreate`.
### 2026-10-27 — gms1 Crashlytics consent plumbing
- Status: implemented on `feat/gms-crashlytics`. Gradle was not run (task forbade it); operator builds.
- Files: `:shared:model` `CrashReporter`, `ErrorArea`, `NoopCrashReporter`; foss factory is always noop; gms factory wraps Crashlytics only when `BuildConfig.FIREBASE_CONFIGURED` and `FirebaseApp` is present. `:shared:settings` `crash_reports_enabled` defaults false. `NavaApplication` registers the reporter in Koin and collects the flag on `Dispatchers.Default`. Settings shows Privacy only when `isAvailable`. en + fa strings. No Analytics.
- Tests added, not executed: `SettingsRepositoryTest.crashReportsDefaultOffAndRoundTrip`, `SettingsViewModelTest.crash reports toggle updates state`.
- Open: operator Gradle wiring (BOM 35.1.0, `FIREBASE_CONFIGURED`, gms Crashlytics deps). SDK may collect before `onCreate` unless the gms manifest sets `firebase_crashlytics_collection_enabled` to false. Not run on a device.
- Next: `.\gradlew.bat :shared:settings:testAndroidHostTest --tests io.github.sirtypeofficial.nava.settings.SettingsRepositoryTest :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.settings.SettingsViewModelTest :android:app:assembleFossDebug :android:app:assembleGmsDebug --console=plain`

### 2026-10-27 — gms2 non-fatal reporting hooks
- Status: implemented on `feat/gms-crashlytics`. Gradle was not run (task forbade it); operator builds.
- Files: `SanitizedError` + `CrashReporter.reportSanitized` (androidMain; drops message, cause, and `CancellationException`, copies stack). `MediaStoreMusicSource` reports a failed sync and one `scan: hashed=N failedHashes=M ms=T` breadcrumb. `NavaPlaybackService.onPlayerError` reports `ErrorArea.Player` plus `errorCodeName`. `LibraryViewModel.refresh` reports `ErrorArea.Scan` via Koin `getOrNull` or `NoopCrashReporter`.
- Tests added, not executed: `ReportSanitizedTest.stripsMessageAndCauseAndSkipsCancellation`, `MediaStoreMusicSourceTest.failedSyncReportsSanitizedError`.
- Open: not run on a device. Scan failures swallowed inside `sync` are not reported again by the ViewModel.
- Next: `.\gradlew.bat :shared:model:testAndroidHostTest --tests io.github.sirtypeofficial.nava.model.ReportSanitizedTest :android:local:testDebugUnitTest --tests io.github.sirtypeofficial.nava.local.platform.MediaStoreMusicSourceTest.failedSyncReportsSanitizedError --console=plain`

### 2026-10-28 — p4a queue context, next up, resume
- Status: done on `feat/queue-context`. Operator build: all host/unit tests green (115), foss and gms debug assemble.
- Queue: `QueueContext`, `NextUpRule` (default same list), `QueueBuilder`, natural file-name order. Taps on Songs, album, artist, and search build the queue and `setQueue` on one ExoPlayer playlist. Play next inserts after the current item; add to queue uses the existing user-zone index (`addMediaItem`). Snackbar en/fa.
- Sort: Songs list Title, Artist, Album, Date added, Duration, File name, asc/desc, DataStore. Settings > Playback radio list for the next-up rule.
- Resume: `ResumeCodec` caps 5,000 ids; `ResumeThrottle` is 5s plus pause/stop. File is `noBackupFilesDir/playback-resume.txt`, written on `Dispatchers.IO`. Cold start restores paused.
- Gapless: one ExoPlayer playlist via `setMediaItems`. No `ConcatenatingMediaSource`. Media3 gapless is the default. Crossfade is next and is not implemented.
- Tests added and passing: `QueueBuilderTest`, `ResumeTest`, `SettingsRepositoryTest.nextUpAndSongSortRoundTrip`, `LibraryViewModelTest.sorts by file name and queues the same album`, `SettingsViewModelTest.next up rule updates state`, `PlayerControllerTest` play-next insert and paused restore.
- Open: no folder or playlist screen yet, so those taps are not wired. `QueueContext.Folder` stores only `FolderIds.hash`. Search query is not written to the resume file. Not run on a device.
- Next: `.\gradlew.bat :shared:player:api:testAndroidHostTest --tests io.github.sirtypeofficial.nava.player.QueueBuilderTest --tests io.github.sirtypeofficial.nava.player.ResumeTest :shared:settings:testAndroidHostTest --tests io.github.sirtypeofficial.nava.settings.SettingsRepositoryTest.nextUpAndSongSortRoundTrip :android:player:testDebugUnitTest --tests io.github.sirtypeofficial.nava.player.platform.PlayerControllerTest :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.library.LibraryViewModelTest --tests io.github.sirtypeofficial.nava.ui.settings.SettingsViewModelTest --console=plain`

### 2026-10-28 — docs1 roadmap and feature specs
- Status: done on docs/roadmap-1.0. Docs only.
- Files: docs/ROADMAP.md; docs/features/ (queue-context, playlists, smart-playlists, now-playing-ui, settings, telegram, crash-reporting); docs/PLAN.md (two decision notes); docs/PROGRESS.md
- Tests: none
- Next: 0.4.0 TDLib Java/JNI (native build already running)
- Open: specs live in docs/features/ (there is no docs/tickets/). HANDBOOK section 9, ADR-0002 and TDLIB_VERSION.md still describe td_json; they get updated with the TDLib Java/JNI integration. README has no roadmap link yet.

### 2026-10-28 — p5a playlists data layer
- Status: implemented on `feat/playlists-data`. Gradle was not run (task forbade it); operator builds.
- Schema: Room version 3. `Migration2To3` drops the unused v2 `playlist`, `playlist_item`, and `play_stats` placeholders and creates `playlist`, `playlist_entry` (cascade delete, unique playlist+cluster), `favorite` (`local`|`telegram`), `play_stats`, `play_history`. `exportSchema` stays on; commit `schemas/.../3.json` from the compiler.
- Files: `:shared:database` entities, `PlaylistDao`, migration; `:shared:library` playlist, favorites, play stats, `SmartPlaylists`, `M3uCodec`, Koin; `:shared:player:api` `PlayCountTracker` + `PlayStatsRecorder`; `:android:player` service bridge; `:android:app` binds the recorder. No new Gradle dependency.
- Tests added, not executed: `NavaDatabaseTest.migrationFromVersion2KeepsLibraryRows`, `PlaylistRepositoryTest`, `FavoritesRepositoryTest`, `PlayCountTest`, `M3uImportExportTest`, `SmartPlaylistQueryTest`. `KoinGraphTest` resolves the new graph.
- Open: UI strings and screens are p5b. `clearTelegram()` removes telegram favorite rows only; a telegram cluster leaves smart lists when its copies are deleted. Not run on a device.
- Next: p5b playlist UI. `.\gradlew.bat :shared:database:testAndroidHostTest --tests io.github.sirtypeofficial.nava.database.NavaDatabaseTest :shared:library:testAndroidHostTest --tests io.github.sirtypeofficial.nava.library.PlaylistRepositoryTest --tests io.github.sirtypeofficial.nava.library.FavoritesRepositoryTest --tests io.github.sirtypeofficial.nava.library.M3uImportExportTest --tests io.github.sirtypeofficial.nava.library.SmartPlaylistQueryTest --tests io.github.sirtypeofficial.nava.library.KoinGraphTest :shared:player:api:testAndroidHostTest --tests io.github.sirtypeofficial.nava.player.PlayCountTest :android:app:assembleFossDebug --console=plain`
- Operator build (2026-10-28): all host and unit tests green (131), foss and gms debug assemble. Room generated schemas/3.json. The migration test reads the migrated file database; host file-backed writes are not supported, so writes stay covered by the in-memory repository tests.

### 2026-10-28 — p5b playlists UI
- Status: implemented on `feat/playlists-ui`. Gradle was not run (task forbade it); operator builds.
- Files: Playlists library tab, detail, create/rename/delete dialogs, add-to-playlist sheet, favorite on the song menu and Now Playing, M3U import/export via the system picker. ViewModels: `PlaylistListViewModel`, `PlaylistDetailViewModel`, `SongActionsViewModel`. Strings in `values` and `values-fa`. Schema unchanged.
- Tests added, not executed: `PlaylistListViewModelTest`, `PlaylistDetailViewModelTest`, `SongActionsViewModelTest`, `NowPlayingViewModelTest.heart toggles the playing copy`.
- Open: reorder is move up/down, not drag. Smart lists refresh when the screen resumes. Queue rows have no song menu. Not run on a device.
- Operator: `.\gradlew.bat :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.playlist.PlaylistListViewModelTest --tests io.github.sirtypeofficial.nava.ui.playlist.PlaylistDetailViewModelTest --tests io.github.sirtypeofficial.nava.ui.playlist.SongActionsViewModelTest --tests io.github.sirtypeofficial.nava.ui.player.NowPlayingViewModelTest :android:app:assembleFossDebug --console=plain`

### 2026-10-28 — m4b TDLib Java/JNI client and login
- Status: implemented on feat/m4-telegram. Gradle was not run (task forbade it); operator builds.
- Wiring: `:android:telegram` uses `nava.tdlibDir`, else `NAVA_TDLIB_DIR`, else `<repo>/../nava-artifacts/tdlib`. `TdApi.java` present: Java/JNI + `src/tdlib/kotlin`, `TDLIB_AVAILABLE=true`. Absent: `src/notdlib/kotlin` stub, `TDLIB_AVAILABLE=false`. foss and gms both depend on it.
- Client: `TelegramClient` in `:shared:telegram:api`. `TdlibTelegramClient` maps auth, stores api_id/api_hash with AES-256-GCM (AndroidKeyStore, file under `noBackupFilesDir/secure`). Login UI is Settings > Telegram, en + fa. R8 keeps `org.drinkless.tdlib.**`.
- Tests added, not executed: `AuthReducerTest`, `CredentialPrefillTest`, `CredentialPayloadTest`, `TelegramLoginViewModelTest`.
- Open: no favorites/telegram cleanup hook, so logout does not wipe library rows yet. `chats()` returns at most 100. Current artifact is arm64-v8a only (`SHA256SUMS`). AndroidKeyStore is not covered by JVM tests. Not run on a device.
- Next: m4c chat picker, audio listing, TdlibDataSource, library merge + L1 dedup.
- Operator: `.\gradlew.bat :shared:telegram:api:testAndroidHostTest :android:telegram:testDebugUnitTest :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.telegram.TelegramLoginViewModelTest :android:app:assembleFossDebug --console=plain`
- Operator build (2026-10-28): full host + unit suite green, foss and gms debug assemble with TDLib (Java/JNI mode); stub mode compiles with `-Pnava.tdlibDir` pointing nowhere. Fixed a missing `callbackFlow`/`awaitClose` import and a flaky login test (the view model now takes an injectable IO dispatcher).

### 2026-10-28 — m4c Telegram library, dedup and stream
- Status: implemented on `feat/telegram-library`. Gradle was not run (task forbade it); operator builds.
- Sources: Settings > Telegram, when signed in, lists chats with toggles. Selection and the newest message id per chat live in DataStore (`telegram_music_chats`, `telegram_sync_cursors`). No Room migration.
- Sync: `TelegramLibrarySync` pages `audioMessages`, upserts `source=telegram` rows, drops unchecked chats, then rebuilds dedup. L1 is the file unique id. A telegram copy also joins a local copy when size, duration and title match; local wins playback (`priorityRank` 1 vs 0).
- Playback: `nava-tg://file/<fileId>` via `TdlibDataSource` (priority 32, 8s range timeout). Local URIs stay on `ResolvingDataSource` / `DefaultDataSource`. Logout or Closed after Ready removes telegram rows, telegram favorites and sync state.
- Tests added, not executed: `TelegramLibrarySyncTest`, `TelegramLogoutCleanupTest`, `DuplicateDetectionTest` size/title merge, `TelegramRangeTest`, `SettingsRepositoryTest.telegramChatsAndCursorsRoundTrip`, `TelegramSourcesViewModelTest`, `TelegramFileUriTest`.
- Open: `chats()` is still capped at 100, so a selected chat outside that page cannot be toggled off from the list. A Closed auth state before the first Ready does not wipe. The data source waits on file length; a sparse TDLib file can look ready early. Not run on a device. No new R8 keep rules.
- Next: `.\gradlew.bat :shared:telegram:api:testAndroidHostTest --tests io.github.sirtypeofficial.nava.telegram.TelegramRangeTest :shared:settings:testAndroidHostTest --tests io.github.sirtypeofficial.nava.settings.SettingsRepositoryTest.telegramChatsAndCursorsRoundTrip :shared:dedup:testAndroidHostTest --tests io.github.sirtypeofficial.nava.dedup.DuplicateDetectionTest :shared:library:testAndroidHostTest --tests io.github.sirtypeofficial.nava.library.TelegramLibrarySyncTest --tests io.github.sirtypeofficial.nava.library.TelegramLogoutCleanupTest :android:player:testDebugUnitTest --tests io.github.sirtypeofficial.nava.player.platform.TelegramFileUriTest :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.telegram.TelegramSourcesViewModelTest :android:app:assembleFossDebug --console=plain`

### 2026-10-28 — p6a premium playback UI
- Status: implemented on `feat/premium-player-ui`. Gradle was not run (task forbade it); operator builds.
- Files: Now Playing gradient, scale, seek, haptics; mini player tint, progress, swipe, shared artwork; `ReorderableLazyList`; queue swipe and song menu; playlist drag reorder; `StatusMessage` on library, album, artist, and playlist screens. No new dependency (Palette was already on the app).
- Tests added, not executed: `ReorderMathTest`, `ArtworkAccentTest`, `NowPlayingViewModelTest` play-next/add, `PlaylistDetailViewModelTest.drag move persists positions`, `LibraryViewModelTest.a failed scan shows an error`.
- Open: not run on a device. Drag does not auto-scroll a long list. Home, paging, and the baseline profile in now-playing-ui.md are still open. Artwork accent cache is in memory only.
- Operator: `.\gradlew.bat :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.components.ReorderMathTest --tests io.github.sirtypeofficial.nava.ui.player.ArtworkAccentTest --tests io.github.sirtypeofficial.nava.ui.player.NowPlayingViewModelTest --tests io.github.sirtypeofficial.nava.ui.playlist.PlaylistDetailViewModelTest --tests io.github.sirtypeofficial.nava.ui.library.LibraryViewModelTest :android:app:assembleFossDebug --console=plain`
### 2026-10-28 — m4d Telegram streaming and sync robustness
- Status: implemented on `fix/telegram-robustness` and verified by the operator: full Gradle suite green after rebasing on #14 (both flavours assemble, stub-mode compile passes). The cleanup tests now wait for Room IO in real time.
- Prefix: readiness uses `downloadOffset` + `downloadedPrefixSize` (and `downloadedPrefixSize(fileId, offset)`). A seek outside the prefix calls `downloadFile` again. Timeout is `TdlibDataSource`'s `TelegramByteRead` (default 8s) and becomes a Media3 `DataSourceException`. Close cancels the wait and the active download. On-disk length is not used. Priority is not lowered for files that are no longer playing.
- Chats: `loadChats` on main and archive until 404, then `getChats` up to 10,000, deduped, off the main thread. Sources screen filters by title and shows loading or error with retry (en + fa).
- Session: DataStore `telegram_had_session`. Closed, WaitPhone, LoggingOut, or missing credentials wipe Telegram tracks, favorites, and cursors when the flag is set. Fresh install does not. Sync: flood-wait backoff, cursor kept on transient failure, parallel cap 2. Audio-mime documents join the audio page; forwarded audio stays MessageAudio.
- Tests added: `TelegramRangeTest` (sparse prefix, seek, timeout, close), `TelegramPagingTest`, `TelegramLibrarySyncTest` flood/resume/cap, `TelegramLogoutCleanupTest` pre-login and fresh install, `SettingsRepositoryTest` session flag, `TelegramSourcesViewModelTest` filter and retry.
- Open: chat snapshot is capped at 10,000 ids per list. Not run on a device. No new R8 keep rules.
- Next: `.\gradlew.bat :shared:telegram:api:testAndroidHostTest --tests io.github.sirtypeofficial.nava.telegram.TelegramRangeTest --tests io.github.sirtypeofficial.nava.telegram.TelegramPagingTest :shared:settings:testAndroidHostTest --tests io.github.sirtypeofficial.nava.settings.SettingsRepositoryTest.telegramChatsAndCursorsRoundTrip :shared:library:testAndroidHostTest --tests io.github.sirtypeofficial.nava.library.TelegramLibrarySyncTest --tests io.github.sirtypeofficial.nava.library.TelegramLogoutCleanupTest :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.telegram.TelegramSourcesViewModelTest :android:app:assembleFossDebug --console=plain`

### 2026-10-28 — p8 settings surface, startup database, reorder auto-scroll
- Status: implemented on `feat/settings-p8` and verified by the operator after rebasing on #15: full Gradle suite green (194 tests), both flavours assemble, stub-mode compile passes.
- Files: `DatabaseStartup` opens Room on the injected IO dispatcher; Activity waits before the first screen. Settings DataStore keys for audio, folders, minimum duration, pause-on-unplug, and search history. Settings screen sections in en + fa. Playback service applies speed, pitch, skip silence, ReplayGain volume, and session equalizer. Scanner uses the pure folder and duration filter and rescans when they change. `ReorderableLazyList` auto-scrolls in the edge zone.
- Tests added, not executed: `DatabaseStartupTest`, `SettingsRepositoryTest.audioLibraryAndHistoryRoundTrip`, `LibraryAudioSettingsTest`, `AudioEffectBindingTest`, `SettingsViewModelTest.speed replay gain and library scan update state`, `ReorderMathTest.edge scroll speeds up deeper in the zone`.
- Open: ReplayGain tags are not read from files, so live gain stays at unity until a tag exists. Equalizer presets appear after playback starts. Pause-on-unplug is applied when the playback service is created, not mid-session. Not run on a device.
- Next: `.\gradlew.bat :shared:database:testAndroidHostTest --tests io.github.sirtypeofficial.nava.database.DatabaseStartupTest :shared:settings:testAndroidHostTest --tests io.github.sirtypeofficial.nava.settings.SettingsRepositoryTest --tests io.github.sirtypeofficial.nava.settings.LibraryAudioSettingsTest :android:player:testDebugUnitTest --tests io.github.sirtypeofficial.nava.player.platform.AudioEffectBindingTest :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.settings.SettingsViewModelTest --tests io.github.sirtypeofficial.nava.ui.components.ReorderMathTest :android:app:assembleFossDebug --console=plain`

### 2026-10-28 — p10 Paging 3 library lists
- Status: implemented on `feat/paging3`. Gradle was not run (task forbade it); operator builds.
- Versions: androidx.paging 3.3.6 (`paging-common`, `paging-compose`, `paging-testing`). `room-paging` was not added: source filter, duplicate hiding, and sort stay on the existing in-memory cursor, which Room's `PagingSource` cannot express.
- Files: version catalog; `:shared:library` `LibraryCursorPagingSource`, `pagedSongs` / `pagedAlbums` / `pagedArtists`, `songIds`; `:android:app` library tabs use `LazyPagingItems` (placeholders off, prefetch 20) with `StatusMessage` for load and append; play all and shuffle call `songIds`. Search and playlist detail are unchanged.
- Tests added, not executed: `LibraryPagingTest` (refresh, append, end, invalidation, error, filter, order, ids, refresh after scan). `LibraryViewModelTest` adapted to paging snapshots, play by id, and play all / shuffle.
- Open: a refresh still snapshots the filtered query in memory (no SQL `LIMIT`). Search stays capped at 100. Chat audio is not paged. Not run on a device.
- Operator: `.\gradlew.bat :shared:library:testAndroidHostTest --tests io.github.sirtypeofficial.nava.library.LibraryPagingTest :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.library.LibraryViewModelTest :android:app:assembleFossDebug --console=plain`

### 2026-10-28 — p9 crossfade and ReplayGain tags
- Status: implemented on `feat/crossfade-replaygain` and verified by the operator after rebasing on #17: full Gradle suite green, both flavours assemble, stub-mode compile passes. Operator fix: a head fade only follows a tail fade (previous album tracked), and the crossfade slider rounding compiles.
- Files: Room schema v4 (`Migration3To4` adds nullable gain/peak columns and `replay_gain_seen`). Local scan reads the first 256 KiB for ReplayGain. Unchanged files stay skipped; the first scan after this update reads tags once. Playback volume uses track/album gain, preamp, and clipping prevention. Crossfade is an equal-power ramp on the one ExoPlayer (off keeps gapless). Same album title skips the fade. Pause-on-unplug calls `setHandleAudioBecomingNoisy` on each change. Equalizer presets come from session 0, then DataStore.
- Tests added, not executed: `ReplayGainScanTest`, `CrossfadeTest`, `SettingsRepositoryTest` crossfade and catalog, `LibraryAudioSettingsTest` catalog fallback, `NavaDatabaseTest.replayGainColumnsRoundTrip` plus v2 migration nulls, `LocalScanRepositoryTest.replayGainRoundTripsOnTheCopy`, `MediaStoreMusicSourceTest.unchangedFileKeepsReplayGainAndAChangedFileClearsIt`, `AudioEffectBindingTest.crossfadeOffKeepsReplayGainAndADifferentAlbumFadesTheHead`, `SettingsViewModelTest` crossfade clamp.
- Open: not run on a device. Overlapping two decoders is not implemented. Tags after 256 KiB are missed until the file changes. Loudness normalization without a tag is still later. Commit `shared/database/schemas/.../4.json` from the Room compiler. No new R8 keep rules.
- Operator: `.\gradlew.bat :shared:database:testAndroidHostTest --tests io.github.sirtypeofficial.nava.database.NavaDatabaseTest :shared:settings:testAndroidHostTest --tests io.github.sirtypeofficial.nava.settings.ReplayGainScanTest --tests io.github.sirtypeofficial.nava.settings.CrossfadeTest --tests io.github.sirtypeofficial.nava.settings.SettingsRepositoryTest --tests io.github.sirtypeofficial.nava.settings.LibraryAudioSettingsTest :shared:library:testAndroidHostTest --tests io.github.sirtypeofficial.nava.library.LocalScanRepositoryTest :android:local:testDebugUnitTest --tests io.github.sirtypeofficial.nava.local.platform.MediaStoreMusicSourceTest :android:player:testDebugUnitTest --tests io.github.sirtypeofficial.nava.player.platform.AudioEffectBindingTest :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.settings.SettingsViewModelTest :android:app:assembleFossDebug --console=plain`

### 2026-10-28 — p11 sleep timer
- Status: implemented on `feat/sleep-timer` and verified by the operator: full Gradle suite green (218 tests), both flavours assemble, stub-mode compile passes. Operator fix: SleepTimerTest expected Hold 1 ms before a fading deadline; it now checks Hold outside the window and Fade inside it.
- Files: `:shared:player:api` `SleepTimer` (clock, fade, commands, session snapshot); `:shared:settings` last minutes, end-of-track, and fade; `:android:player` service tick, volume compose, session commands and extras; `:android:app` Now Playing sheet and countdown chip. en + fa.
- Tests added, not executed: `SleepTimerTest`, `SettingsRepositoryTest.sleepTimerPreferenceRoundTrip`, `NowPlayingViewModelTest.sleep timer starts extends and cancels`, `PlayerControllerTest.endOfTrackSleepPausesInsteadOfRepeating`, `AudioEffectBindingTest` sleep fade multiplies ReplayGain.
- Open: not run on a device. End of queue from ALG-06 is not in this ticket. A repeat-one track that reaches the natural end in the same moment the service already consumed the timer can still loop.
- Operator: `.\gradlew.bat :shared:player:api:testAndroidHostTest --tests io.github.sirtypeofficial.nava.player.SleepTimerTest :shared:settings:testAndroidHostTest --tests io.github.sirtypeofficial.nava.settings.SettingsRepositoryTest.sleepTimerPreferenceRoundTrip :android:player:testDebugUnitTest --tests io.github.sirtypeofficial.nava.player.platform.PlayerControllerTest --tests io.github.sirtypeofficial.nava.player.platform.AudioEffectBindingTest :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.player.NowPlayingViewModelTest :android:app:assembleFossDebug --console=plain`

### 2026-10-28 — p12 Home screen and search paging
- Status: implemented on `feat/home-screen` and verified by the operator after rebasing onto the sleep timer: full Gradle suite green (229 tests), both flavours assemble, stub-mode compile passes. Operator fix: a cross-module smart cast on `playlistId` in HomeCards.
- Files: `:shared:library` `HomeShelves` / `HomeRepository` (Koin); `:android:app` Home tab (first destination), shelves, greeting, empty scan/Telegram; search songs paged via `libraryListPagingSource` with the SQL `LIMIT 100` removed. en + fa. `docs/features/home.md`.
- Tests added, not executed: `HomeShelvesTest`, `HomeRepositoryTest`, `SearchRepositoryTest.searchPagesPastTheOldCapAndKeepsRankOrder`, `HomeViewModelTest`, `SearchViewModelTest` (paging snapshot).
- Open: genre is not a Room column, so mixes add same-album tracks only until a genre exists on the snapshot. Home artwork keys are stable; they are not shared-element transitions yet. Baseline profile is still later. Not run on a device.
- Operator: `.\gradlew.bat :shared:library:testAndroidHostTest --tests io.github.sirtypeofficial.nava.library.HomeShelvesTest --tests io.github.sirtypeofficial.nava.library.HomeRepositoryTest --tests io.github.sirtypeofficial.nava.library.SearchRepositoryTest --tests io.github.sirtypeofficial.nava.library.KoinGraphTest :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.home.HomeViewModelTest --tests io.github.sirtypeofficial.nava.ui.search.SearchViewModelTest :android:app:assembleFossDebug --console=plain`

### 2026-10-28 — p13 baseline profile and startup
- Status: verified by the operator. Unit tests and both debug flavours pass; `:android:baselineprofile` compiles for foss and gms (non-minified release). Google Maven artifacts came from a local mirror via an init script; nothing in the repo depends on it.
- Versions: profileinstaller 1.4.1, androidx.baselineprofile 1.5.0 (AGP 9), benchmark-macro-junit4 1.5.0. `automaticGenerationDuringBuild` is false, so assemble and unit tests do not need a device.
- Files: `:android:baselineprofile` generator plus startup benchmark; app consumer plugin; `src/main/baseline-prof.txt` seed; ProfileInstaller on both flavours. Library append rows gained `contentType`. Mini player exposes `nava-mini-player` for UiAutomator. Home and library item rows already had `key` and `contentType`.
- Startup: equalizer DataStore read and the resume file stay off the main thread. Room warmup was already `DatabaseStartup` on IO. MediaController connect stays asynchronous.
- Tests: instrumentation only (`BaselineProfileGenerator`, `StartupBenchmarks`). No new unit test.
- Open: profile not generated on a device. Seed is what release builds ship until `src/fossRelease/generated/baselineProfiles/` is committed. Not run on a device.
- Operator: `.\gradlew.bat :android:app:assembleFossDebug :android:app:assembleGmsDebug :android:app:testFossDebugUnitTest :android:baselineprofile:assembleFossNonMinifiedRelease --console=plain`
### 2026-10-28 — p14 Now Playing home-screen widget
- Status: verified by the operator. 236 unit tests pass, both debug flavours assemble, `lintFossDebug` has no errors.
- Versions: Glance 1.2.0 (`glance-appwidget`, `glance-material3`) on both flavors. AndroidX only, so `foss` does not pull Play services.
- Files: version catalog and app dependencies; receiver, widget info, preview and loading layouts, transport and note icons; en + fa strings; `widgetModule` in `NavaApplication`; `MainActivity` and `NavaApp` open Now Playing from `EXTRA_OPEN_NOW_PLAYING`. Glance uses Compose `DpSize`, `GlanceTheme`, `provideContent`, and `updateAppWidgetState` with `PreferencesGlanceStateDefinition`. The app now depends on `media3-session` (widget transport `MediaController`) and `datastore-preferences-core` directly. `docs/features/widget.md`.
- Tests: `WidgetStateTest` (push throttling, sample size). The 2000 px case now expects 8, matching the halving rule.
- Open: not run on a device. An armed widget tap before the database is ready waits until the first screen, then opens Now Playing.
- Operator: `.\gradlew.bat :android:player:testDebugUnitTest --tests io.github.sirtypeofficial.nava.player.platform.WidgetStateTest :android:app:assembleFossDebug --console=plain`
### 2026-10-28 — p15 offline lyrics
- Status: verified by the operator. 246 unit tests pass, both debug flavours assemble, `lintFossDebug` has no errors. Operator fixes: `animateColorAsState` import, a vararg ID3 test helper, and the LRU test expectation.
- Files: `:shared:settings` LRC parser and tag text; `:android:local` sidecar plus 256 KiB head; `:android:app` Now Playing sheet and memory cache. No Room change. en + fa. `docs/features/lyrics.md`.
- Tests: `LyricsParseTest`, `LyricsTagTest`, `LocalLyricsReaderTest`, `LyricsCacheTest`, `NowPlayingViewModelTest` lyrics cases.
- Open: Telegram has no lyrics. No online lookup. Tags past 256 KiB, ID3v2.2, and ID3 unsync are missed. SYLT is used only for millisecond stamps. MP4 freeform atoms are not read. A sidecar that scoped storage hides falls back to embedded tags. Not run on a device.
- Operator: `.\gradlew.bat :shared:settings:testAndroidHostTest --tests io.github.sirtypeofficial.nava.settings.LyricsParseTest --tests io.github.sirtypeofficial.nava.settings.LyricsTagTest :android:local:testDebugUnitTest --tests io.github.sirtypeofficial.nava.local.platform.LocalLyricsReaderTest :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.player.NowPlayingViewModelTest --tests io.github.sirtypeofficial.nava.ui.player.LyricsCacheTest :android:app:assembleFossDebug --console=plain`

### 2026-10-28 — p16 Android Auto browse tree
- Status: verified by the operator. 260 unit tests pass, both debug flavours assemble, `lintFossDebug` has no errors. Operator fixes: `notifySearchResultChanged` takes params, `SessionError` needs a message, and `FossManifestTest` ignores the `com.google.android.gms.car.application` meta-data key (a manifest string, not Play services).
- Versions: Media3 1.11.1 (already pinned). `kotlinx-coroutines-guava` 1.11.0, the same coroutines pin.
- Files: `:android:player` `MediaLibrarySession`, browse id codec, tree, repository loader, callback, automotive XML, and both browse intent filters. Sleep-timer commands stay on the app's own controller. `foss` adds no Play services library. `docs/features/android-auto.md`.
- Tests: `BrowseMediaIdTest`, `BrowseTreeTest`, `BrowseActionsTest`, `BrowseAccessTest`.
- Open: not run on a device or the Desktop Head Unit. SAF copies have no playback URI. Auto most-played is all-time (limit 100); the phone Home shelf prefers 30 days and shows 12. The browser allowlist is package name plus system and bluetooth uid, not a signature check. `:android:player:lintDebug` findings were fixed in p19. `RepositoryBrowseLoader` has no Room test.
- Operator: `.\gradlew.bat :android:player:testDebugUnitTest --tests io.github.sirtypeofficial.nava.player.platform.BrowseMediaIdTest --tests io.github.sirtypeofficial.nava.player.platform.BrowseTreeTest --tests io.github.sirtypeofficial.nava.player.platform.BrowseActionsTest --tests io.github.sirtypeofficial.nava.player.platform.BrowseAccessTest :android:app:assembleFossDebug :android:app:assembleGmsDebug --console=plain`

### 2026-10-28 — p18 release readiness checks
- Status: verified. Full suite green (264 tests, 0 failures); assembleFossDebug and assembleGmsDebug pass; lintFossDebug has 0 errors.
- Tests added and passing: StringParityTest, ContrastTest, RepositoryHygieneTest, PrivacyPolicyTest.
- Contrast: dark accent primary is mixed 45% toward white so onPrimary text clears WCAG AA. Other built-in pairs were already above the limits.
- Privacy: docs/PRIVACY.md, Settings > About dialog, and one policy URL constant. TalkBack notes are in docs/accessibility.md.
- Open: device TalkBack, font scale, dynamic color and artwork contrast, store listing. RepositoryHygieneTest checks git-tracked files (falls back to a tree walk without git) for local.properties, keystores, google-services.json, .so files, TdApi.java and a hardcoded api_hash.
- Next: Sleep timer persistence and playlist detail paging (p17).

### 2026-10-28 — p17 sleep timer persistence and playlist paging
- Status: verified. Full suite green (269 tests, 0 failures); both flavours assemble; lintFossDebug has 0 errors. Adds `androidx.room:room-paging` 2.8.5. Operator fixes: `PagingData.map` import in the repository and view model; playlist view model tests drain the scheduler after cancelling the scope so cached paging jobs do not touch `Dispatchers.Main` after reset.
- Sleep: `noBackupFilesDir/sleep-timer.txt` stores the armed deadline, mode, fade, and end-of-track media id. A future duration timer is re-armed (fade still the last 30 s). An expired deadline is cleared and playback is not started. End of track is restored only when the current item matches. Cleared on cancel, fire, and stop.
- Playlists: Room `PagingSource` ordered by position. Play, shuffle, and play-from-row query every id. Drag reorder loads the full list only while Reorder is on. Smart lists page in memory because the row is a preferred copy chosen in Kotlin, not one SQL query.
- Tests added and passing: `SleepTimerTest` persist and restore, `NavaDatabaseTest.playlistEntriesPageInPositionOrder`, `PlaylistRepositoryTest.pagesTracksInPositionOrder`, `PlaylistDetailViewModelTest` play-all uses every id.
- Open: not run on a device. Smart lists still build the full row set before paging. Chat audio is still not paged.

### 2026-10-28 — p19 player and telegram lint
- Status: verified. Full suite green (269 tests, 0 failures); both flavours assemble; `lintFossDebug`, `:android:player:lintDebug` and `:android:telegram:lintDebug` all report 0 errors.
- Player: Media3 `UnstableApi` uses are opted in per file with `@file:androidx.annotation.OptIn` (lint does not honour Kotlin `@OptIn` on Java markers). Sleep session commands return `SessionError` codes instead of deprecated `SessionResult.RESULT_ERROR_*`. The pre-API 33 widget refresh receiver keeps the no-flag overload with a scoped suppression; the broadcast is package-scoped.
- Gate: the operator suite now also runs `:android:player:lintDebug` and `:android:telegram:lintDebug`.
- Open: 30 lint warnings in app and 1 in player (not errors).
### 2026-10-28 — p20 store metadata and foss guard
- Status: verified. Full suite green (271 tests, 0 failures); both flavours assemble; app, player and telegram lint report 0 errors. `verifyFossGoogleFree` passes on foss and fails as expected when pointed at the gms classpath (firebase-bom). Operator fix: the classpath is looked up lazily (`provider { configurations.getByName(...) }`) because AGP creates variant configurations after the build script runs.
- Files: `fastlane/metadata/android/en-US` and `fa-IR` (title, short, full, `changelogs/5.txt`); `docs/release/store-listing.md`; `docs/release/fdroid.md`; `android/app/build.gradle.kts` (`verifyFossGoogleFree`, `check` depends on it); `StoreMetadataTest.kt`; `CHANGELOG.md`; `docs/ROADMAP.md`
- Tests added: `StoreMetadataTest` (same files in both locales, Unicode code-point limits, changelog for `versionCode` from `android/app/build.gradle.kts`, no GramMusic under `fastlane/`). Not run.
- Open: icon 512, feature graphic 1024x500, phone screenshots in English and Persian. F-Droid recipe is a draft and is not submitted. `verifyFossGoogleFree` was not executed.
- Operator: `.\gradlew.bat :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.StoreMetadataTest :android:app:verifyFossGoogleFree --console=plain`


### 2026-10-28 — p21 loudness for untagged tracks
- Status: verified. Full suite green (281 tests, 0 failures); both flavours assemble; app, player and telegram lint report 0 errors; `verifyFossGoogleFree` passes. Operator fix: the processor is installed through `DefaultRenderersFactory.buildAudioSink` (`DefaultAudioSink.Builder.setAudioProcessors`), because Media3 1.11 has no `buildAudioProcessors` hook.
- Files: `LoudnessMeter` and `LoudnessStore` in `:shared:player:api` (BS.1770 K-weighting, 400 ms blocks, −70 LUFS and −10 LU gates). `FileLoudnessStore` writes `noBackupFilesDir/loudness.txt` (cap 5000, corrupt lines skipped). `LoudnessAudioProcessor` on the player. Untagged gain is −18 LUFS minus the stored reading, clamped to −12..+6 dB, then preamp and clipping; no boost above 0 dB when clipping prevention is on. Tagged tracks unchanged. First play is unity. Settings switch under ReplayGain, default on, disabled while ReplayGain is off. en + fa.
- Tests added: `LoudnessMeterTest` (48 kHz ITU coefficients; 997 Hz stereo at −20 dBFS peak is about −20.0 LUFS, not −23, because the channel sum and the −0.691 offset cancel the sine crest factor), `LoudnessStoreTest`, `LoudnessGainTest`, `SettingsRepositoryTest` round-trip, `AudioEffectBindingTest.untaggedMeasurementLowersVolumeAndATagWins`.
- Open: not run on a device. Player volume still cannot exceed 1, so a positive loudness gain is audible only when preamp is negative. A track shorter than 400 ms is not stored.

### 2026-10-28 — p24 dark-first bold UI
- Status: implemented, Gradle not run
- Files: Nava preset + typography (`ThemeSettings`, `PresetSchemes`, `NavaTheme`); `Skeleton`, `DetailChrome`, `Motion`; Home, mini player, Now Playing, album/artist/playlist detail, library and search loading; default preset id `nava` in settings
- Tests: `ContrastTest.navaDarkMeetsWcagAa`, `ColorSchemeTest.navaDarkUsesNearBlackLayers`, `AccentContrastTest`, `SkeletonMotionTest`. Greeting stays in `HomeShelvesTest`.
- Open: operator build/lint. Device pass for 120 fps scroll, RTL, and shared-element artwork. Baseline profile generation still open, so 0.7.0 stays In progress.
- Operator: `.\gradlew.bat :shared:ui:designsystem:testAndroidHostTest :shared:settings:testAndroidHostTest :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.designsystem.ContrastTest --tests io.github.sirtypeofficial.nava.designsystem.ColorSchemeTest --tests io.github.sirtypeofficial.nava.designsystem.AccentContrastTest --tests io.github.sirtypeofficial.nava.settings.SettingsRepositoryTest --tests io.github.sirtypeofficial.nava.ui.components.SkeletonMotionTest --console=plain`

### 2026-10-28 — 1.0 checklist
- Status: docs only. `docs/release/checklist-1.0.md` lists every 1.0 gate with its check and status. ROADMAP marks 0.8.0 done on master and 0.9.0 in progress.
- Open: every remaining gate needs a device, the owner, or store assets (see the checklist).

### 2026-10-28 — p23 build-time Telegram keys
- Status: done (branch feat/build-time-telegram-keys)
- Files: `android/app/build.gradle.kts` (`telegramBuildProperties()`), `CredentialPrefill` (build keys, `hasBuildKeys`), `TelegramLoginViewModel`/`TelegramLoginScreen` (auto-submit once, override note), en/fa strings, security/telegram/RELEASING docs.
- Rule: keys live only in `~/.nava-keys/telegram.properties`; release never reads env or local.properties; values never printed or committed.
- Tests: `CredentialPrefillTest` (+1), `TelegramLoginViewModelTest` (+3).

### 2026-10-28 — p25 rules, skills, docs
- Status: done (docs only, branch docs/rules-skills-consolidation). No Gradle. No Kotlin, Gradle, or resource edits.
- Files: `AGENTS.md` (standing rules); `.cursor/rules/00-nava-core.mdc` plus scoped rules; non-vendor skills including `telegram-downloads-reuse` and `release-build`; `docs/SKILLS.md`; `docs/ROADMAP.md`; `docs/release/checklist-1.0.md`; `docs/RELEASING.md`; `README.md`; `CHANGELOG.md`.
- Open: `docs/specs/telegram-downloads-reuse.md` is linked and not written in this change. Downloads-reuse is not implemented. 0.6.0 test APK from master is planned, not built here.
### 2026-10-28 — p22 reuse Telegram downloads
- Status: implemented, Gradle not run
- Files: `TelegramDownloadLocations`, `TelegramLocalMatcher`, Room v5 `local_copy_id` (`Migration4To5`), sync link + download skip, MediaStore keeps Telegram-folder audio when `IS_MUSIC` is 0, playback uses the linked file then TDLib's completed path, Settings hint, en + fa badge. Spec: `docs/specs/telegram-downloads-reuse.md`.
- Tests added: `TelegramDownloadLocationsTest`, `TelegramLocalMatcherTest`, `TelegramLibrarySyncTest.linkedTelegramDownloadSchedulesNoDownloadAndShowsOneRow`, `NavaDatabaseTest.localCopyLinkRoundTripsAndSizeQueryUsesTheIndexedColumn`, `DuplicateDetectionTest.linkedLocalCopyIsOneClusterAndPrefersTheLocalFile`, `MediaStoreMusicSourceTest.telegramFolderAudioIsIncludedWhenIsMusicIsZero`, `TelegramFileUriTest.linkedLocalFileWinsAndAMissingFileFallsThrough`
- Open: no onboarding screen exists, so the hint is only in Settings > Library. The first `:shared:database` compile writes `schemas/.../5.json`; commit that file. SAF grants the tree and adds the folder to included folders; there is no document walker yet. MediaStore still indexes audio under `Android/media`.
- Operator: `.\gradlew.bat :shared:local:testAndroidHostTest :shared:library:testAndroidHostTest :shared:database:testAndroidHostTest :shared:dedup:testAndroidHostTest :android:local:testDebugUnitTest :android:player:testDebugUnitTest --console=plain`

### 2026-10-28 — 0.6.0 test build
- Status: done (branch chore/release-0.6.0, tag v0.6.0, no GitHub Release)
- versionCode 6 / 0.6.0. CHANGELOG [0.6.0]; fastlane changelogs/6.txt (en-US, fa-IR).
- Test APK: gms release, signed with the upload key, real TDLib, arm64-v8a.

### 2026-10-28 — 0.6.1 test build
- Status: done (branch chore/release-0.6.1, tag v0.6.1, no GitHub Release)
- versionCode 7 / 0.6.1. Only change: release build reads `~/.nava-keys/telegram.properties`, so sign-in starts at the phone number. CHANGELOG [0.6.1]; fastlane changelogs/7.txt (en-US, fa-IR).
- Test APKs: gms release, upload key, real TDLib. arm64-v8a for phones; universal build (`-Pnava.allAbis=true` with an arm64-v8a + x86_64 TDLib dir via `-Pnava.tdlibDir`) for emulator testing.

### 2026-10-28 — p26 settings redesign
- Status: implemented, Gradle not run
- Files: `SettingsScreen.kt`, `SettingsRows.kt`, `SettingsFoldersScreen.kt`, `SettingsPanels.kt`, `SettingsViewModel.kt`, `FolderRules.kt`, `NavaApp.kt`, `PresetSchemes.kt`, `ArtworkAccent.kt`, `PlayerScreens.kt`, switch colors in sleep timer and Telegram sources, en + fa strings, `docs/features/settings.md`, `docs/ui/components.md`, `docs/ui/design-system.md`, `CHANGELOG.md`
- Tests: `FolderRulesTest` (path shortening, include/exclude cycle, filter, merge); `SettingsViewModelTest.folder inclusion replaces the other list and rescans`; `ColorSchemeTest.navaDarkUsesNearBlackLayers` asserts secondary container equals primary
- Open: operator must run unit tests, lint, and assemble. The 0.6.0 settings code had no progress widget under the title; the new root draws none. Scan progress is an indeterminate bar on Library & folders and Music folders only while scanning.
- Operator: `.\gradlew.bat :android:app:testFossDebugUnitTest --tests "io.github.sirtypeofficial.nava.ui.settings.*" :shared:ui:designsystem:testAndroidHostTest --tests "io.github.sirtypeofficial.nava.designsystem.ColorSchemeTest" --console=plain`
### 2026-10-28 — p27 home and search polish
- Status: implemented, Gradle not run
- Files: Home jump-back grid (`HomeJumpLayout`, `HomeCards`); song artwork loader (`SongArtwork`, `AlbumArt`/`TrackRow`, playlist and library rows, MediaStore id on library and playlist queries); Search empty state (recent searches capped at 10, browse tiles, folder list); en + fa strings
- Tests: `HomeJumpLayoutTest`, `SearchBrowseTest`, `LibraryAudioSettingsTest` (cap, dedup, remove), `SettingsRepositoryTest.removeSearch`
- Open: operator build, lint, and device check. Genres tile stays hidden because genre is not stored. Coil fetcher API was written against Coil 3.6.3 without a compile in this session.
- Operator: `.\gradlew.bat :shared:settings:testAndroidHostTest --tests io.github.sirtypeofficial.nava.settings.LibraryAudioSettingsTest --tests io.github.sirtypeofficial.nava.settings.SettingsRepositoryTest :shared:library:testAndroidHostTest :shared:database:testAndroidHostTest :android:app:testFossDebugUnitTest --tests io.github.sirtypeofficial.nava.ui.home.HomeJumpLayoutTest --tests io.github.sirtypeofficial.nava.ui.search.SearchBrowseTest --tests io.github.sirtypeofficial.nava.ui.search.SearchViewModelTest :android:app:lintFossDebug --console=plain`

### 2026-10-28 — p28 smoke-test fixes
- Status: implemented, Gradle not run
- Files: Telegram sign-in skips the API form when the build has keys (`TelegramLoginViewModel`, `TelegramLoginScreen`, `NavaApp` route `settings/telegram/keys`); local-local dedup (`DuplicateDetection`, library album/artist counts, album/artist detail, Home hide flag); playback metadata on every `MediaItem` (`PlaybackMetadata`, player controller, browse/Auto resolve, queue restore); TDLib starts once and only with a session or first use (`TdlibTelegramClient`, `TdLibNative`, `NavaApplication`); default theme Dark (`ThemeSettings`, `SettingsRepository`, `MainActivity`, `ArtworkAccent`); short settings strings (en + fa). Docs: `CHANGELOG.md`, `docs/telegram.md`, `docs/features/telegram.md`.
- Tests: `TelegramLoginViewModelTest` (built-in initial step is phone, override still opens credentials); `DuplicateDetectionTest` local copies and file-name titles; `LocalScanRepositoryTest.hideDuplicatesKeepsOneLocalCopyWhenTagsOrFileNamesDiffer`; `PlaybackMetadataTest`; `PlayerControllerTest.playCopiesMetadataOntoTheQueueItem`; `SettingsRepositoryTest` / `SettingsViewModelTest` default Dark, stored System kept. Player unit tests use the existing Robolectric catalog entry.
- Open: operator must run unit tests, lint, and assemble. Gradle was not run this session. No pinned version was changed.

### 2026-10-29 — p29 home dedupe and library folders
- Status: implemented, Gradle not run
- Files: `HomeDedupe.kt`, `HomeShelves.kt`, `HomeRepository.kt`; `FolderSort` and `SongSortField.Folder` in settings; `LibraryFolders.kt`, `LibraryScreen.kt`, `LibraryViewModel.kt`, `FolderBrowseScreen.kt`, `LibraryRow.folder`; en + fa strings; `docs/features/home.md`, `docs/features/library.md`, `CHANGELOG.md`
- Tests: `HomeDedupeTest` (repeated id, cluster copy, play-count sum, limit refill, order); `HomeShelvesTest.shelvesKeepOneCopyAndSumPlayCounts`; `LibraryFoldersTest` (counts, covers, exclude rules, sorts, natural file name, group headers); `LibraryViewModelTest` folders tab and sort persistence; `SettingsRepositoryTest` folder-sort round trip
- Open: operator must run unit tests, lint, and assemble. No database migration. The collage uses distinct album ids, then one embedded cover, then the placeholder.

### 2026-10-29 — p30 hidden items and Telegram section
- Status: implemented, Gradle not run
- Files: Room `hidden_items` and `Migration5To6` (schema 5 to 6); hide filter in `LibraryRepository`, Home, smart playlists, playlist queues, Android Auto; Settings hidden list; Library hide actions; Telegram folder groups and Songs chip; `TelegramDownloadGate` so `downloadFile` runs only when the file is not on disk. Docs: `CHANGELOG.md`, `docs/features/library.md`, `docs/telegram.md`, `docs/architecture/persistence.md`, `docs/ROADMAP.md`
- Tests: `NavaDatabaseTest.migrationFromVersion5AddsHiddenItemsAndKeepsRows`; `HiddenLibraryTest`; `TelegramMusicGroupsTest`; `HiddenItemsViewModelTest`; `TelegramDownloadGateTest`
- Open: operator must run unit tests, lint, and assemble. The first `:shared:database` compile writes `schemas/.../6.json`; commit that file. Gradle was not run. A playlist still shows a hidden song and skips it when building the queue. Album, artist, and search rows do not yet have their own Hide action; hiding from Songs or a folder removes them from those lists.

### 2026-10-29 — Release 0.7.0 (versionCode 8)
- Status: done (branch release/0.7.0)
- Scope: settings redesign (#38), Home and Search polish (#39), 0.6.1 smoke-test fixes (#40), Library Folders tab, Folder sort and duplicate-free Home shelves (#41), hidden items and Telegram section (#42).
- Files: android/app/build.gradle.kts (0.7.0 / 8), CHANGELOG.md, fastlane changelogs/8.txt (en-US, fa-IR).
- Tests: full gate green (unit tests, lint, verifyFossGoogleFree).
- Next: 0.8.0 player redesign.

### 2026-10-29 - p31 0.7.x polish
- Status: implemented, Gradle not run
- Files: `SettingsRepository` (absent `hide_duplicates` reads true; stored false/true kept; no migration flag because the old default was never written); `SettingSwitch` row `toggleable`; Songs `LazyListState` + `LaunchedEffect` skip first; `HiddenItemsScreen` route `settings/hidden`; Music folders row above the folder list; Library Folders overflow. Docs: `CHANGELOG.md`, `docs/features/library.md`, `docs/features/telegram.md`
- Tests: `SettingsRepositoryTest.hideDuplicatesAbsentIsOnAndExplicitValuesStay`; `SettingSwitchTest` (row click toggles, disabled does not); `LibrarySongsScrollTest` (sort/filter resets index to 0, first pass keeps the index); `HiddenItemsViewModelTest` count text, labels, route `settings/hidden`. App module has no Compose UI test dependency, so the row and list checks are unit tests of the shared behavior.
- Open: operator must run unit tests, lint, and assemble. Gradle was not run. No new dependencies. No visual redesign.

### 2026-10-29 - p32 design tokens and floating shell
- Status: implemented, Gradle not run
- Files: `NavaTokens` (radii, 4–32 spacing, glass alpha, elevation, type); `ShellChrome` pill (Home, Library, Folders) plus a round Search button; Settings gear on Home and Library; Folders is its own screen; mini player glass fill from artwork (`ArtworkAccentCache`, `miniPlayerFill`) with RTL swipe and spring snap-back. `palette-ktx` was not added: `androidx.palette:palette` 1.0.0 is already on the app. Compose UI test artifacts are `androidx.compose.ui:ui-test-junit4` and `ui-test-manifest` 1.12.0-beta01, the androidx.compose.ui version Compose Multiplatform 1.12.2 already selects.
- Tests: `ArtworkAccentTest` (palette order, tint fallback, cache key); `MiniPlayerSkipTest` (threshold, RTL); `ShellDestinationTest` (destinations, search, blur API 31); `ShellChromeTest` (3 tabs and Search).
- Open: operator must run unit tests, lint, and assemble. Gradle was not run. Backdrop blur is the glass fill on API 31; the platform does not sample the pixels behind the pill without another dependency.

### 2026-11-17 — lint skips generated TdApi.java
- Status: implemented, lint not run in this session
- Files: `build-logic` `nava.android.tdlib.gradle.kts`, `SyncTdlibJavaSources.kt`; `docs/TDLIB_VERSION.md`; `CHANGELOG.md`
- Tests: `:android:telegram:lintDebug` not run here
- Open: operator must run lint. TDLib Java is copied under `build/` and compiled as generated sources (`checkGeneratedSources` is false). The artifact directory is an input, not a task output.
- Operator: `.\gradlew.bat :android:telegram:lintDebug --console=plain`

### 2026-11-17 — p31 Product spec and design tokens
- Status: implemented, Gradle not run
- Files: `docs/PRODUCT_SPEC.fa.md`; `docs/ROADMAP.md`; `README.md`; `NavaStyle.kt`, `ThemeSettings`, `NavaTheme`; `GlassSurface`, `ShellChrome`, mini player; `docs/ui/design-system.md`, `docs/ui/components.md`, `docs/features/now-playing-ui.md`, `docs/features/settings.md`; `CHANGELOG.md`
- Tests: `NavaStyleTest` (defaults, scale and intensity clamp, scrim below API 31); `ShellChromeTest` (Home, Library, Folders, Search labels)
- Open: operator runs `.\gradlew.bat check` and `.\gradlew.bat :android:app:assembleGmsDebug`. DataStore keys for the new theme fields are left for p40. No new strings.

### 2026-11-17 — p42 local scan on Android 13+ and manual rescan
- Root cause: Home never asked for audio on first launch, and a grant made in system Settings did not start a scan. The MediaStore query dropped null and zero durations, dropped public-folder audio that was not flagged as music, and skipped a later scan after an empty one had stored its generation. “&lt;unknown&gt;” was stored and shown as the artist or album.
- Status: implemented. Gradle was not run in this session.
- Files: `MediaStoreMusicSource`, `ScanPolicy`, `LibraryAccess`, `MusicAccessScreen`, Home and Library screens, Settings scan report, credit mapping, en + fa strings.
- Tests: `ScanPolicyTest`, `MediaStoreMusicSourceTest`, `MediaCreditTest`, `AudioAccessTest`, `HomeViewModelTest`, `LibraryViewModelTest`, `ScanReportViewModelTest`. Not run here.
- Open: duration is probed only when the store left it empty; a large library pays that cost on the IO dispatcher. Onboarding is remembered for the process, so a denial shows again after the process dies. Rows already stored as “&lt;unknown&gt;” display correctly and are rewritten on the next scan.
- Operator: `.\gradlew.bat testAndroidHostTest testDebugUnitTest :android:app:testFossDebugUnitTest :android:app:testGmsDebugUnitTest :android:app:assembleFossDebug :android:app:assembleGmsDebug :android:app:lintFossDebug :android:player:lintDebug :android:telegram:lintDebug :android:app:verifyFossGoogleFree --console=plain`

### 2026-11-17 — p42 scan report encode does not compile
- Root cause: `ScanReport.encode` is an extension in `io.github.sirtypeofficial.nava.local`. `MediaStoreMusicSource` imported the type and not the extension, so `:android:local:compileDebugKotlin` failed with unresolved `encode` when writing `LAST_SCAN_REPORT`.
- Status: fixed in source. Compile was not re-run here (the shell hook blocked Gradle).
- Files: `android/local/.../MediaStoreMusicSource.kt`
- Tests: `ScanPolicyTest` already round-trips `encode` / `decodeScanReport`.
- Open: operator re-runs `:android:local:compileDebugKotlin`, then the full gate. No user-facing change.
- Operator: `.\gradlew.bat check` then `.\gradlew.bat :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p42 gate: rescan delegate and MediaStore scan tests
- Root cause: `LibrarySettingsPage` stored the rescan count in `var found by remember { mutableStateOf<Int?>(null) }` without importing `setValue`, so both app flavors failed to compile. `observeSongs` orders by title, so the Telegram-folder test expected insertion order (`Saved`, `Clip`) and failed the equality check. Robolectric's media provider rejects `image/jpeg` inserted into the audio collection (`Invalid mimeType`), which aborted the null-duration test before the scan. Non-audio MIME rejection stays in `ScanPolicyTest`. `ObserverDebounceTest` called experimental coroutine test APIs without opt-in.
- Status: fixed in source. The failing Gradle task was not re-run here when the shell hook blocked it.
- Files: `SettingsScreen.kt`; `MediaStoreMusicSourceTest.kt`; `ObserverDebounceTest.kt`
- Tests: `MediaStoreMusicSourceTest` looks songs up by title. The JPEG insert is gone because that collection cannot store it. `ScanPolicyTest` still covers `isScannableAudio`.
- Open: operator re-runs the gate. No user-facing change.
- Operator: `.\gradlew.bat :android:local:testDebugUnitTest --tests "io.github.sirtypeofficial.nava.local.platform.MediaStoreMusicSourceTest" --console=plain` then `.\gradlew.bat check` and `.\gradlew.bat :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p42 NewApi on MediaStore volume names
- Root cause: `MediaStore.getExternalVolumeNames` is API 29. The call sat in an if-expression whose condition was a local copy of `SDK_INT` (`api >= R`). Lint's NewApi check does not treat that copy as a version guard, so the call was checked against minSdk 26 and `:android:local:lintDebug` failed. Runtime was already API 30+; `volumesToQuery` still ignores reported names below 30.
- Status: fixed in source. `:android:local:lintDebug` was blocked by the shell hook, so it was not re-run here.
- Files: `android/local/.../MediaStoreMusicSource.kt` (`externalVolumeNames` uses a direct `SDK_INT` check, same shape as `generation()`).
- Tests: no new unit test; the failure is lint, not scan behavior. `ScanPolicyTest` still covers `volumesToQuery`.
- Open: operator re-runs the gate. No user-facing change.
- Operator: `.\gradlew.bat :android:local:lintDebug --console=plain`

### 2026-11-17 — Vendored Superpowers process skills
- Status: done.
- Files: .cursor/skills/vendor/superpowers/{systematic-debugging,test-driven-development,verification-before-completion,writing-plans}, NOTICE.md, LICENSE (MIT); docs/SKILLS.md.
- Why: owner rule — systematic root-cause debugging and TDD for the real-device bugs and all later work.
- Tests: none (docs only); gate: check.

### 2026-11-17 — p45 compile: findStartDestination and saveState
- Root cause: Navigation 2.9 (KMP) moved `findStartDestination` from a top-level `androidx.navigation` function onto `NavGraph.Companion`. The old import did not resolve, so `popUpTo` never bound `PopUpToBuilder` and `saveState` was resolved on `NavOptionsBuilder`, where that property is private. Popping to the start destination’s route uses `popUpTo(String)`, which takes `PopUpToBuilder`.
- Status: fixed in source. `:android:app:compileFossDebugKotlin` was not re-run here (the shell hook blocked Gradle).
- Files: `android/app/src/main/kotlin/io/github/sirtypeofficial/nava/ui/shell/ShellNavigation.kt`
- Tests: existing `ShellBackStackTest` (reselect, restore, back). No new behavior.
- Open: operator still runs the full gate.
- Operator: `.\gradlew.bat :android:app:compileFossDebugKotlin --console=plain`

### 2026-11-17 — p45 tab reselect and recent search
- Root cause: `openTab` always navigated with `restoreState`. Reselect saved the tab’s nested screens and restored them, so the tab never returned to its root. The pill also treated every album route as Library, even when that album was opened from Home. Recent search called `rememberSearch` from the debounced query collector, so each keystroke (`A`, `AL`, `ALZ`) was stored.
- Status: implemented. Gradle was not run in this session (operator runs the gate).
- Files: `ShellNavigation`, `NavaApp`, Home/Library/Folders/Search lists, `SearchViewModel`, `LibraryAudioSettings`, `SettingsRepository`, `CHANGELOG.md`, `docs/screens/navigation.md`, `docs/features/search.md`, `docs/features/home.md`. Test dependency `navigation-testing` (same Navigation 2.9.1).
- Tests: `ShellBackStackTest`, `ShellDestinationTest` stack owner, `SearchViewModelTest` submit, `SearchFieldTest`, `LibraryAudioSettingsTest` prefix and diacritics, `SettingsRepositoryTest.searchPrefixChainIsClearedOnce`. Not run here.
- Open: keyboard show depends on the IME accepting `keyboardController.show()` after focus. Prefix cleanup runs once; a later short query is kept beside a longer one.
- Operator: `.\gradlew.bat check` then `.\gradlew.bat :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p45 gate: empty tab save and search debounce test
- Root cause: Leaving Home with `popUpTo(start) { saveState = true }` while nothing sits above Home stores a null saved stack. The following `popBackStack()` from Home removes Home and still returns false, so back no longer stops on Home. `switchingTabsRestoresEachStack` expected a scroll when reselect popped to the root; scroll is only when that root is already showing (`reselectPopsToRootAndRootRequestsScroll`). `SearchViewModelTest` called `advanceUntilIdle()` between keystrokes, so the 200 ms debounce ran for `A` and `AL` and the final-query assertion failed. History was already saved only on submit or play.
- Status: fixed in source. Gradle was not run here (shell hook blocked the test command).
- Files: `ShellNavigation.kt`, `ShellBackStackTest.kt`, `SearchViewModelTest.kt`, `docs/screens/navigation.md`
- Tests: `ShellBackStackTest`, `SearchViewModelTest.keystrokes are not recent searches until submit or a result`
- Open: operator must re-run the gate. Keyboard show on Search still depends on the IME.
- Operator: `.\gradlew.bat :android:app:testFossDebugUnitTest --tests "io.github.sirtypeofficial.nava.ui.shell.ShellBackStackTest" --tests "io.github.sirtypeofficial.nava.ui.search.SearchViewModelTest" --console=plain`

### 2026-11-17 — p45 gate: back from Home removed Home
- Root cause: `popUpTo(start) { saveState = true }` with nothing above Home stores a null stack for the start destination (`backStackMap[id] = savedState.firstOrNull()?.id`). The next `popBackStack()` removes Home and returns false, so `ShellBackStackTest` line 85 no longer sees `home`. Turning `saveState` off still called `popUpTo` on that empty stack. Switches now pop only screens above Home (`saveState = false`) and keep each tab's routes on Home's saved state.
- Status: fixed in source. Gradle was blocked by the shell hook, so the test was not re-run here.
- Files: `ShellNavigation.kt`, `ShellBackStackTest.kt` (ViewModelStore so the saved state exists), `docs/screens/navigation.md`, `CHANGELOG.md`
- Tests: `ShellBackStackTest.backPopsInsideTheTabThenHomeThenStops`
- Open: operator re-runs the gate.
- Operator: `.\gradlew.bat :android:app:testFossDebugUnitTest --tests "io.github.sirtypeofficial.nava.ui.shell.ShellBackStackTest" --console=plain`

### 2026-11-17 — p43 show Telegram downloads without signing in
- Root cause: `MediaStoreMusicSource` only reads MediaStore. Telegram writes `.nomedia` under Music/Telegram, Download/Telegram, and Telegram, so those files never become MediaStore rows. The old grant only added a folder to the include list and still filtered MediaStore. There was no document walk, so extension-less files and skipped folders stayed invisible. `Android/data/org.telegram.messenger` is app-private on Android 11+ and is not grantable on 13+, which is why about 30 GB stays invisible until Shizuku (p48). `NavaApplication` started TDLib only with credentials or a prior session, but the library still depended on MediaStore, so a later sync could call `downloadFile` because `TelegramLocalMatcher` never saw the files.
- Status: implemented in source. Gradle was not run (operator runs the gate). Room schema export `7.json` is written by the compiler on that build and should be committed if it appears.
- Files: `ExternalAudioIndex`, `AudioMagic`, `CreditGroups`, `TelegramFileTitle`, `ExternalAudioSource`, `SafAudioSource`, `ExternalLibraryIndexer`, Room `source_id` migration 6→7, Settings Sources, Home card, library unknown filter. English and Persian.
- Tests: `AudioMagicTest`, `TelegramFileTitleTest`, `CreditGroupsTest`, `ExternalAudioIndexTest`, `ExternalLibraryIndexTest`, `ExternalLibraryIndexerTest`, plus link/dedup cases in `TelegramLibrarySyncTest` and `DuplicateDetectionTest`.
- Open: embedded artwork bytes are not stored (year and track number are). Android/data stays for p48. Exclude of a parent folder still hides Music/Telegram.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`


- Operator note (2026-11-17): root cause of the last red test — it called NavController.popBackStack() at the Home root, which empties the graph; on a device NavHost's back handler is disabled there and the Activity finishes. The test now models system back (pop only when previousBackStackEntry != null). The manual tab-state rewrite was reverted to the standard saveState/restoreState version.

### 2026-11-17 — p45 gate: RestrictedApi on the shell back stack
- Root cause: Tab ownership and the empty-save check read `NavController.currentBackStack`. Navigation 2.9 marks that StateFlow `@RestrictTo(LIBRARY_GROUP)`. App code is `nava.android`, so `:android:app:lintFossDebug` reports RestrictedApi at `NavaApp` and `selectShellDestination`. The public `visibleEntries` flow lists only the resumed destination (plus floating windows), so an album opened from Home would look like Library. Per-tab save and reselect stay on the real back stack; the two reads are suppressed.
- Status: fixed. `:android:app:lintFossDebug` and `gradlew.bat check` passed.
- Files: `ShellNavigation.kt`, `NavaApp.kt` (`shellRoutes`).
- Tests: existing `ShellBackStackTest` and `ShellDestinationTest`. No behavior change.
- Open: none for this lint error.
- Operator: `.\gradlew.bat :android:app:lintFossDebug --console=plain` then `.\gradlew.bat check --console=plain`

### 2026-11-17 — p43 gate: Persian comma artist split
- Root cause: `splitArtistCredit` required whitespace on both sides of every collaboration mark, including the Persian comma. Persian writes that comma against the previous word (`آدا، بابک`), so the pattern never matched and the whole string stayed the primary artist. `CreditGroupsTest` line 25 expected `آدا`.
- Status: fixed in source. Gradle did not run: the shell hook returned invalid JSON and blocked the command.
- Files: `CreditGroups.kt`, `CreditGroupsTest.kt`, `CHANGELOG.md`, `docs/features/library.md`
- Tests: `CreditGroupsTest.splitsCollaborationsAndPersianLettersShareAGroupKey` (comma with a following space, and with no space).
- Open: none for this split.
- Operator: `.\gradlew.bat :shared:local:allTests --console=plain` then `.\gradlew.bat check --console=plain`

### 2026-11-17 — p43 gate: primaryArtist smart cast and indexExternal default
- Root cause: `OrganisedTrack.primaryArtist` is a public property of `shared:local`. `LibraryRepository.primaryEntity` lives in `shared:library` and used it after a null check. Kotlin will not smart-cast a public property declared in another module, so `compileAndroidMain` failed at the `displayName = primaryArtist` use. The next failure was the no-op default for `MediaStoreMusicSource.indexExternal`: the type takes one argument (the progress callback), but the lambda was `{ _, _ -> }`, which is two parameters.
- Status: fixed. `:shared:library:compileAndroidMain` and `.\gradlew.bat check` passed (exit 0, lint included).
- Files: `LibraryRepository.kt`, `MediaStoreMusicSource.kt`
- Tests: existing library and local scan tests. Both failures were compiler checks.
- Open: none for these two casts.
- Operator: `.\gradlew.bat check --console=plain`

### 2026-11-17 — p48 gate: ShizukuProvider missing from the app classpath
- Root cause: the app manifest registers `rikka.shizuku.ShizukuProvider`. That class is in `dev.rikka.shizuku:provider`. The artifact was only an `implementation` dependency of `:android:local`, so it was not on `:android:app`'s compile classpath. `:android:app:lintFossDebug` reported MissingClass. The class is present in provider 13.1.5.
- Status: fixed. `.\gradlew.bat check` passed (exit 0), including `:android:app:lintFossDebug`.
- Files: `android/app/build.gradle.kts`
- Tests: no new unit test. The provider class is a library type named from the manifest.
- Open: none for this lint error.
- Operator: `.\gradlew.bat :android:app:lintFossDebug --console=plain` then `.\gradlew.bat check --console=plain`

### 2026-11-17 — p48 gate: companion inside ShizukuAudioGate
- Root cause: `ShizukuAudioGate` is a standalone `object`. Kotlin allows `companion object` only inside a class or interface, so `:android:local:compileDebugKotlin` failed at the nested companion that held `SHIZUKU_PACKAGE` and `PERMISSION_REQUEST`. Those constants belong on the object itself.
- Status: fixed. `:android:local:compileDebugKotlin` and `.\gradlew.bat check` passed. Behavior is unchanged.
- Files: `android/local/.../platform/ShizukuAudioGate.kt`
- Tests: existing `ShizukuAudioTest` (gate ready/reset and opener). No new behavior.
- Open: none for this compile error.
- Operator: `.\gradlew.bat :android:local:compileDebugKotlin --console=plain` then `.\gradlew.bat check --console=plain`

### 2026-11-17 — p48 index Telegram app downloads via Shizuku
- Root cause: official Telegram keeps downloads in `Android/data/org.telegram.messenger/files/Telegram` (also `.web` and `.beta`). That tree is app-private on Android 11+, and SAF cannot grant it on Android 13+. MediaStore and the p43 document walk never see it, so music already on the device stayed invisible. The shell user, reached through Shizuku, can read it. Nava had only a placeholder card.
- Status: implemented in source. Gradle was not run (operator runs the gate).
- Files: Shizuku user service and path whitelist, `ShizukuTelegramSource`, read-only `ShizukuAudioProvider`, Sources card, queue skip, version catalog, NOTICE. English and Persian.
- Tests: `ShizukuSourceTest` (whitelist, symlinks, traversal, other packages, paging, availability), `ShizukuAudioTest` (opener, sniffer, dead binder), `SourcesShizukuCardTest`, `PlayerControllerTest` skip.
- Open: a device with Shizuku running still has to confirm playback of a real `Android/data` file. The user service is kept by name in ProGuard; a release build should be checked once.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p44 document filter keeps a stated non-audio type out
- Root cause: `isTelegramAudioFile` treated any file name with an audio extension as audio. `mergeTelegramAudioPage` therefore imported `image/jpeg` and `application/pdf` documents whose names were `song.mp3` (the paging-test default, and a real misnamed file). Those rows sat inside the audio id window, so `audioPageKeepsDocumentsInTheWindow` and `emptyAudioPageStillImportsAudioDocuments` failed. A missing type or `application/octet-stream` plus an audio extension is still audio.
- Status: fixed on `fix/telegram-chat-audio`. `:shared:telegram:api:allTests` and `.\gradlew.bat check --console=plain` passed.
- Files: `TelegramModels.kt` (`isTelegramAudioFile`), `TelegramPagingTest.kt`, `docs/features/telegram.md`, `CHANGELOG.md`.
- Tests: `:shared:telegram:api:allTests` (pass), `.\gradlew.bat check --console=plain` (pass, 1m 26s).
- Open: not run on a device.
- Operator: `.\gradlew.bat check --console=plain`

### 2026-11-17 — p44 selected chats and channels show their songs
- Root cause: `searchChatMessages` ran without `getChat` / `openChat`, so TDLib answers 400 "Chat not found" until that chat is in memory. `importChatResilient` treated every error except flood-wait and network as a finished sync, and a later empty page still saved the cursor, so older songs were never requested again. Documents were kept only for `audio/*`, so a file named `.mp3` with a generic MIME was dropped. Forum topics were never searched when the unscoped search was empty. `telegram_chat` titles were never inserted, and a song was grouped under its chat only when that title was non-empty, so imported rows fell through to a download folder or "other" and the selected chat looked empty. A completed TDLib path was not stored, so playback could start a download for a file already on disk.
- Status: implemented on `fix/telegram-chat-audio`. Gradle was not run (operator runs the gate).
- Files: `TelegramLibrarySync`, `TdlibTelegramClient`, `TdlibMapping`, `TelegramMusicGroups`, source-list UI, `telegram_chat` upsert. English and Persian sync strings.
- Tests: `errorMidwayDoesNotAdvanceTheCursor`, `unknownErrorDoesNotMarkTheChatDone`, `stopsWhenTheReportedTotalIsReached`, `completedTdlibFileIsStoredAndNotScheduled`, `documentWithAnAudioExtensionIsKeptWhenTheMimeIsGeneric`, `chatIdGroupsASongWhenTheTitleWasNeverSaved`, `selectedChatShowsSyncErrorThenSyncedCount`.
- Open: not run on a device. A forum with more than 100 topics only searches the first page of topics. Streaming stays out of scope.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p46 faster cold start and smoother lists
- Root cause: `PlaybackResume` was a Koin `createdAtStart` singleton, so `startKoin` on the main thread opened Room (`getDatabasePath` via `LibraryDao`) and touched `noBackupFilesDir`. `settingsModule` resolved `filesDir` in the factory, and `MainActivity` got that factory on the main thread. `DatabaseStartup.warmUp` ran at the end of `Application.onCreate`, so TDLib `ensureStarted` and the playback index loaded before the first frame. `HomeViewModel` / `LibraryViewModel` started `SyncReason.ColdStart` during the first composition. Folder totals ran on `viewModelScope` (main) over every song (`SharingStarted.Eagerly`). Song paging still windows an in-memory snapshot because sort and filters are applied in memory. List row clocks were formatted on every composition. The accent request decoded album art without a size cap. Release already had R8 minify, resource shrinking, and full mode (AGP 8+ default, no opt-out) and ProfileInstaller, but ProGuard did not keep `org.drinkless.tdlib.**`, and the baseline seed omitted Now Playing.
- Before: main-thread Room and settings I/O during process start; scan and TDLib overlap the first frame; folder grouping can jank on a large library. After: `startKoin` does not open the database; the settings file is produced off the caller thread; resume, TDLib, and the cold scan start after the first drawn frame (a playback-service process can still resume); folders are paged off the main thread; debug logcat tag `NavaPerf` prints `time-to-first-frame` and `time-to-library-ready`. Expect `am start -W` TotalTime to drop. Song scroll still pays for one in-memory snapshot per paging generation (open).
- Status: implemented on `perf/startup-scroll`. Gradle was not run (operator runs the gate).
- Files: `NavaApplication`, `PlayerModule` / `PlayerStartup`, `SettingsModule.android`, `MusicSourceScanner`, `LibraryViewModel` folder paging, `Rows` / `ArtworkAccent` / lyrics keys, `baseline-prof.txt`, `proguard-rules.pro`, `NavaPerf`.
- Tests: `StartupGraphTest`, `ColdStartScanTest`, `NavaPerfTest`, `FormatClockTest`, `HomeViewModelTest` ready-once, `LibraryViewModelTest` folder dispatcher.
- Open: song/album/artist paging still materializes the filtered snapshot before the first page. Baseline profile is still a hand-written seed until the operator runs `generateFossReleaseBaselineProfile` on an emulator. Measure on the POCO with `am start -W` and `adb logcat -s NavaPerf`.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p46 gate: folder paging type mismatch
- Root cause: `LibraryRoute` collects `viewModel.folders` as `LazyPagingItems<LibraryFolder>` and `FolderList` already takes that type, but `LibraryScreen` and `LibraryColumn` still declared `List<LibraryFolder>`. The page was passed where a list was required, and the list was passed where a page was required, so both debug flavors failed to compile.
- Status: fixed on `perf/startup-scroll`.
- Files: `LibraryScreen.kt`.
- Tests: `LibraryFoldersPagingTest.foldersTabShowsAPagedFolder`.
- Open: none for this compile break.
- Operator: `.\gradlew.bat check --console=plain`

### 2026-11-17 — p32 adaptive cover-art theming
- Status: implemented on `feat/adaptive-theming`. Gradle was not run (operator runs the gate).
- Files: `ArtworkPalette`, `headerContrast`, detail and Now Playing backdrops, Appearance blur slider and Reduce motion, DataStore keys `artwork_blur` and `reduce_motion`. English and Persian.
- Tests: `ArtworkAccentTest` palette order and cache hit, `ContrastTest.artworkHeaderPairsMeetAa`, `SettingsRepositoryTest.artworkBlurAndReduceMotionRoundTrip`, `SettingsViewModelTest` theme setters, `NavaStyleTest` blur radius below API 31.
- Open: not run on a device. Below API 31 the backdrop is a scrim only. Nested Now Playing theme still does not copy corner scale or glass intensity.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p33 full-screen Now Playing sheet and synced lyrics
- Status: implemented on `feat/now-playing-sheet`. Gradle was not run (operator runs the gate).
- Files: `PlayerScreens` sheet layout, `LyricsSheet` Apple-style lines, `NavaApp` overlay, `PlayerSheetLogic`, `PlayerIntents`, library album and artist ids on the playing row. English and Persian.
- Tests: `PlayerSheetLogicTest` (artwork swipe including RTL, follow pause, menu, share, output action), `LyricsParseTest.currentLineIndexBeforeFirstAndAfterLast`, `NowPlayingSheetTest` (mini player opens the sheet, back closes it, three bottom buttons, font scale 2), `NowPlayingViewModelTest` album and artist ids.
- Open: not run on a device. Go to folder is only the `PlayerMenuAction.GoToFolder` hook for p38. Online lyrics stay in p33b. Below API 31 lyric blur is omitted.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p33 gate: sheet composition and back test
- Root cause: `NavaApp` had one extra closing brace, so both debug flavors failed with "Expecting a top level declaration" at line 527. `NowPlayingSheetTest` then called `activity` on `ComposeContentTestRule`, which does not expose it, and the title assertion required an exact string while the title is wrapped in bidi isolates.
- Status: fixed on `feat/now-playing-sheet`. `.\gradlew.bat check --console=plain` passed.
- Files: `NavaApp.kt`, `NowPlayingSheetTest.kt`.
- Tests: `NowPlayingSheetTest` (sheet opens from the mini player, back closes it, font scale 2 keeps the title and controls).
- Open: not run on a device. Same p33 follow-ups as above.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p33b optional LRCLIB lyrics
- Status: implemented on `feat/lyrics-online-lrclib`. Gradle was not run (operator runs the gate).
- Files: DataStore `lyrics_source` (default offline), `LrcLibGateway` and `loadTrackLyrics`, `LrcLibHttp` (HttpURLConnection, 8s), `FileLyricsCache`, Playback lyrics source, lyrics credit and Instrumental. English and Persian. Privacy text updated.
- Tests: `LrcLibParseTest`, `LyricsLookupTest`, `SettingsRepositoryTest.lyricsSourceDefaultsOfflineAndRoundTrips`, `FileLyricsCacheTest`, `NowPlayingViewModelTest` offline-only and online apply.
- Open: not run on a device. A 404 search picks the closest duration within 3 seconds. A network failure is not cached, so the next open tries again. No new dependency.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p34 queue redesign
- Status: implemented on `feat/queue-redesign`. Gradle was not run (operator runs the gate).
- Files: `QueueAdvance` (autoplay off, stop-at-end once, clear, save order, gapless successor), `QueueManager`, DataStore `autoplay` (default on), `AndroidPlayerController.setNext`, queue pills and Continuing from Save/Clear. English and Persian.
- Tests: `QueueAdvanceTest`, `QueueManagerTest` autoplay, stop-at-end, clear, save order, `SettingsRepositoryTest.autoplayDefaultsOnAndRoundTrips`, `PlayerControllerTest.gaplessSetNextRespectsAutoplayAndStopAtEnd`, `QueuePillsTest` four pills on/off.
- Open: not run on a device. Jump to now playing stays on p38. Autoplay on does not yet append a resolved next-up id; `FillNextUp` / `GaplessSuccessor.NextUp` is the hook and `setNext` stays empty until that id exists. Stop-at-end is not restored after process death.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p34 gate: player test clash and pill state labels
- Status: fixed on `feat/queue-redesign`.
- Root cause: `FakePlayerClient.next` and `setNext` share one JVM setter. `state_on` / `state_off` collide with Compose UI, so qualifier `en` loads the `en-rXC` pseudolocale.
- Files: `PlayerControllerTest` (`nextItem`), strings renamed to `a11y_state_on` / `a11y_state_off` (English and Persian) and call sites.
- Tests: `:android:player:compileDebugUnitTestKotlin`, then `.\gradlew.bat check --console=plain`.
- Open: not run on a device. Same p34 follow-ups as above.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p35 library home and glass sort
- Status: implemented on `feat/library-home-redesign`. `.\gradlew.bat check --console=plain` passed on 2026-11-17.
- Files: Library home (Liked Songs tile, icon list, pinned-folders slot), glass sort menu on Songs and Folders, `SongSortField.PlayCount` and `LastPlayed` from `play_stats` on the cluster. English and Persian.
- Tests: `LibrarySongSortTest`, `LibraryViewModelTest` icon-list counts, `LibraryHomeTest` (scrolls the lazy list until each row is composed), `LibrarySortMenuTest`, `SettingsRepositoryTest.nextUpAndSongSortRoundTrip`.
- Open: not run on a device. Pinned folders stay an empty slot for p39. Albums and artists still have no sort. Home shelves are unchanged.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p36 track context bottom sheet
- Status: implemented on `feat/track-context-sheet`. `.\gradlew.bat check --console=plain` passed on 2026-11-17.
- Files: `TrackContextSheet` replaces song overflow menus on songs, album, artist, playlist, folder, chat, search, Home long-press, and the queue. Hide returns the stored key so Undo can restore it. Share uses a content URI or FileProvider. English and Persian.
- Tests: `TrackContextActionsTest` (local, Telegram downloaded, Telegram remote, queue), `TrackHideViewModelTest` (hide then undo), `TrackContextSheetTest` (long-press opens the sheet and each action is labelled).
- Open: not run on a device. Go to folder stays hidden until p38. Home and playlist rows do not carry a file path, so Share on a Home card can no-op, and a Telegram playlist row is treated as remote. Below API 31 the header blur is a scrim.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p37 row swipe actions and card settings
- Status: implemented on `feat/swipe-actions-settings-cards`. Gradle was not run (operator runs the gate).
- Files: `RowSwipe` in `:shared:settings` (DataStore, defaults end=Like and start=Add to queue); song-row swipe on library, album, artist, playlist, folder, chat, and search; Settings cards, search index, segmented ReplayGain, crossfade, lyrics, and minimum duration. English and Persian.
- Tests: `RowSwipeTest` (RTL mirror, threshold, reorder/queue off), `SettingsRepositoryTest` swipe round-trip, `SettingsViewModelTest.swipe actions round trip`, `SettingsSearchIndexTest` (English, Persian, folded ي/ی), `SettingsCardsTest` (card button semantics and search field).
- Open: not run on a device. Home shelf cards stay taps because a sideways swipe would fight the shelf. Queue rows keep swipe-to-remove.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p37 gate: settings card button role
- Status: fixed on `feat/swipe-actions-settings-cards`. `.\gradlew.bat check --console=plain` passed on 2026-11-17 (foss and gms unit tests, lint).
- Files: `SettingsSectionCard` sets `Role.Button`. Material3 `Surface(onClick)` exposes a click and does not set that role.
- Tests: `SettingsCardsTest.sectionCardIsAButtonWithItsTitle`.
- Open: not run on a device.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p38 Go to folder and Jump to now playing
- Status: implemented on `feat/go-to-folder-jump-now-playing`. Gradle was not run (operator runs the gate).
- Files: `FolderJump` (argument encoding, blocked folder, jump visibility, copy index), Go to folder from the track sheet and Now Playing, highlight on the folder or Telegram chat, Jump to now playing on Songs, album, playlist, folder, Telegram chat, and the queue. English and Persian.
- Tests: `FolderJumpTest` (sort indexes, visibility, Persian path round-trip), `JumpToNowPlayingTest` (button label), `PlayerSheetLogicTest` folder menu row.
- Open: not run on a device. Paging lists scroll by resolving the copy index, then `scrollToItem`; a song past the loaded page waits for the next page. Album and playlist indexes include the header row.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p39 Pinned folders and home-screen shortcuts
- Status: implemented on `feat/pinned-folders-shortcuts`. Gradle was not run (operator runs the gate).
- Files: Room `pinned_folders` (schema 8, `Migration7To8`), pin repository, Library and Home strips, folder and Telegram group pin menus, playlist add-to-home, explicit `nava://` shortcuts (no exported view filter), up to four dynamic shortcuts. English and Persian.
- Tests: `NavaDatabaseTest.migrationToVersion8KeepsRowsAndAddsPinnedFolders`, `PinnedFolderRepositoryTest`, `PlaybackLinkTest`, `DynamicShortcutTest`, `HomeShelvesTest.pinnedFoldersAreFirstAndOmittedWhenEmpty`.
- Open: not run on a device. Room may rewrite `schemas/.../8.json` identity hash on the next compile. A launcher that cannot pin shows the snackbar; dismissing the system dialog does not. A pin whose folder is later hidden stays in the database and is omitted from Library and Home. `singleTop` sends a second launcher open to `onNewIntent`, which already handles the now-playing extra.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p40 Theme settings section
- Status: implemented on `feat/theme-section`. Gradle was not run (operator runs the gate).
- Files: `resolveTheme` and `widgetPalette` in `:shared:ui:designsystem`; DataStore `corner_scale` and `glass_intensity`; Settings Theme page (preview, System / Light / Dark / Black, palettes, accent names, device colors, artwork strength, corner, glass); `NavaTheme` and the Glance widget read that resolution. English and Persian.
- Tests: `ThemeResolverTest` (mode, dynamic availability, preset fallback, widget colors); `ContrastTest` covers AMOLED for every preset and every accent; `SettingsRepositoryTest.themeCornerGlassAndAmoledRoundTrip`; `SettingsViewModelTest` corner, glass, and Black; `ThemeSwatchTest` (swatch name and number, preview, device colors hidden).
- Open: glass blur is not drawn on the widget; the widget uses the theme colors and corner radius. A System theme that already had the black-background flag still turns black when the device is dark, and the mode control still shows System. Not run on a device.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p40b Telegram login with a QR code
- Status: implemented on `feat/telegram-qr-login`. `.\gradlew.bat check --console=plain` passed after the TDLib QR request used a positional argument and the screen test scrolled the phone action and error line into view.
- Files: auth state `WaitOtherDevice`, `requestQrCodeAuthentication` on the TDLib client, phone-step QR action, on-device QR image (ZXing), English and Persian strings.
- Tests: `AuthReducerTest` (QR link, refresh, password or ready, phone again, expiry, log line without the token), `TelegramLoginViewModelTest`, `TelegramLoginScreenTest`, `LoginQrTest`.
- Open: not run on a device. The QR is drawn off the main thread; a scanner check needs a signed-in Telegram client. `docs/PRODUCT_SPEC.fa.md` §5.2 already described this flow.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — p41 Release 0.8.0
- Status: release notes cut on `chore/release-0.8.0`. Gradle was not run (operator runs the gate). No tag and no GitHub Release.
- Files: `android/app/build.gradle.kts` (0.8.0 / 9); `CHANGELOG.md` (`[Unreleased]` emptied into `[0.8.0] - 2026-11-17`); `fastlane/metadata/android/{en-US,fa-IR}/changelogs/9.txt`; `docs/ROADMAP.md` (0.8.0 Done, 0.9.0 Next); `docs/PROGRESS.md`.
- Tests: none added. `StoreMetadataTest` reads `versionCode` and requires `changelogs/9.txt` in both locales, at most 500 code points, and no GramMusic under `fastlane/`. Not run here.
- Open: operator tags `v0.8.0` after merge. Same upload key in `~/.nava-keys/`. Do not publish a GitHub Release.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — q1 Settings Sources back crash and segmented labels
- Root cause: `SettingsDestination` screens called `NavController.getBackStackEntry("settings")` while composing, and `openSettings()` called `popBackStack("settings")` whenever the current route started with `settings/`. Both APIs throw `IllegalArgumentException` ("No destination with route settings is on the NavController's back stack. The current destination is route=settings/sources") when Sources is opened from Home, or after the settings entry is gone. The toolbar back itself was a plain `popBackStack()` and did not throw. The process death that followed drops the in-memory library until the next scan and can drop a DataStore write that had not reached disk. No handler clears the database or settings on this exception.
- Status: implemented on `fix/settings-sources-crash`. Gradle was not run (operator runs the gate).
- Files: `SettingsNavigation.kt`, `SafeNavigation.kt`, `ShellNavigation.kt` (skip `popBackStack(route)` / `popUpTo` when that route is not on the stack), `NavaApp.kt`, `SettingsRows.kt` (`SingleLineSegmentRow`), theme mode / corner / reduce-motion rows, `docs/features/settings.md`, `docs/ui/components.md`.
- Audit: throwing calls were `getBackStackEntry("settings")`, `openSettings()` `popBackStack("settings")`, and `selectShellDestination` `popBackStack(route)` plus `popUpTo(startRoute)`. Other `popBackStack()` calls pass no route. Sources back pops to Settings when that route is on the stack, and pops only Sources otherwise. Playback and the other settings pages still pop one screen.
- Tests: `SettingsNavigationTest`; `SettingsBackStackTest` (Sources from Settings, Sources without Settings, Playback, gear, missing-route pop); `SettingSegmentsTest` ("Add to queue" and "افزودن به صف" stay one line at 360 dp, click selects). Not run here.
- Open: not run on a device. Library emptiness after the old crash is the process restart, not a wipe.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — q1 segment test compile
- Root cause: `SettingSegmentsTest` read `DpRect.height` and `DpRect.width`, which are extensions in `androidx.compose.ui.unit`. `height` was not imported, and `import androidx.compose.foundation.layout.width` bound `width` to `Modifier.width`, so both unit-test compiles failed. After that, Robolectric rejected qualifier `w360dp-h800dp-en` (locale must come first), and its legacy paint measures about one pixel per glyph, so the single-line width check could not pass.
- Status: done on `fix/settings-sources-crash`. `.\gradlew.bat check --console=plain` succeeded.
- Files: `SettingSegmentsTest.kt` (extension imports, `en-w360dp-h800dp`, `@GraphicsMode(NATIVE)`).
- Tests: `SettingSegmentsTest` (English and Persian one-line bounds, click selects).
- Open: not run on a device.

### 2026-11-17 — q4 index local Telegram music and stop miscategorizing folders
- Root cause (0 songs): Shizuku reported Connected as soon as the binder and permission were up, but the walk only opened `/storage/emulated/{0,10,11,95,999}/Android/data/{messenger,web,beta}/files/Telegram`. On Android 11–14, including HyperOS, official Telegram stores downloaded audio under `Android/media/<package>/Telegram/` (Telegram Audio, Documents, Music). That tree was not a root and `isAllowedTelegramDataPath` rejected it, so the list was empty. Cache, Telegram X (`org.thunderdog.challegram`), and SD-card volumes were also outside the roots. `classify()` returned null for every `Android/data` path, so a file found there was not a Telegram row. MediaStore still sees `Android/media` only when the platform indexed it; `.nomedia` or a scanner that skips another app’s media dir leaves that query empty.
- Root cause (wrong chats): `telegramGroups` ran on every library row. `chatNameFromFolder` turned the parent of any song into a chat, so `Music/Amir Tataloo`, `Music/CD 1`, and `Music/files` showed up as Telegram. The path classifier was not consulted.
- Status: implemented on `fix/telegram-local-files`. Gradle was not run (operator runs the gate).
- Files: `TelegramDownloadLocations.kt`, `TelegramAudioListing.kt`, `ShizukuSource.kt`, `TelegramDataWalk.kt`, `TelegramDataUserService.java` (service version 2), `TelegramMusicGroups.kt`, `DuplicateDetection.kt`, `ExternalLibraryIndexer.kt`, `SettingsSourcesScreen.kt`, `TelegramSectionScreen.kt`, en/fa strings, `docs/features/telegram.md`.
- Tests: path positives (media, data, cache, web, challegram, SD, Music/Telegram, Download/Telegram Desktop) and negatives (Amir Tataloo, CD 1, files, WhatsApp, DCIM); extension and extension-less sniff; nested listing; empty and unreadable trees; permission is not Connected; dedupe prefers the Telegram row; Telegram groups exclude Music folders. Not run here.
- Open: not run on a device. Old pins of `folder-chat:` or `chat:` ids no longer match. A scan walks once per refresh; later pages reuse that walk. `Android/data` still needs Shizuku or an existing folder grant. No all-files permission.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — q4 test compile for the Telegram file gate
- Root cause: `TelegramDownloadLocationsTest` passed the path first. `kotlin.test` takes the message last, so `assertEquals` bound to the `Double` tolerance overload and the file did not compile. `ShizukuAudioTest` treated `org.telegram.plus` as a foreign package; `isAllowedTelegramDataPath` accepts Plus, so the opener ran `error("opened")` and threw `IllegalStateException`. `SourcesShizukuCardTest` imported `assertDoesNotExist` as a top-level function. In Compose UI 1.12 it is a method on `SemanticsNodeInteraction`.
- Status: done on `fix/telegram-local-files`. `.\gradlew.bat check --console=plain` passed.
- Files: `TelegramDownloadLocationsTest.kt`, `ShizukuAudioTest.kt`, `SourcesShizukuCardTest.kt`.
- Tests: `TelegramDownloadLocationsTest`, `ShizukuAudioTest.openerRejectsTraversalSymlinksOtherPackagesAndADeadBinder`, then `check` (unit tests and lint).
- Open: not run on a device.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — q2 progressive scan and first-launch music permission
- Root cause: `scanBody` held every Room write until the MediaStore cursor, a `MediaMetadataRetriever` open for each 0 duration, and a ReplayGain read had all finished. Library stayed on the full-screen skeleton (`loading && !scanning`) for that whole pass. A file whose hash stayed null made `skipGenerationMatch` refuse the next cold start, so an 8,643-song library scanned again and did not finish. Clear data does not revoke an OS grant, so the prompt appears only when `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` is actually missing; after the user answers, later launches show the banner.
- Before: first row visible only after the full tag pass (owner: never finished, 8,643 songs). After: first page is 150 rows before any tag IO. Host wall clock is the `progressive-scan firstPageMs=… totalMs=… rows=5000` line from `ProgressiveInsertTimingTest`. Not measured in this session. Device cold start: not measured.
- Status: implemented on `perf/progressive-scan`. Gradle was not run (operator runs the gate).
- Files: `ScanPolicy.kt`, `MediaStoreMusicSource.kt`, `LibraryRepository.kt`, `LibraryDao.kt`, `NavaApp.kt`, `HomeScreen.kt`, `LibraryHome.kt`, `LibraryScreen.kt`, `tools/gen-perf-fixture.py`, `docs/features/library.md`.
- Tests: `ProgressiveScanTest` (first page, cancel, fingerprint, observer cap); `ProgressiveInsertTimingTest` (5,000 rows); `MusicAccessGateTest`; `MediaStoreMusicSourceTest` first page, cancel, observer upsert. Not run here.
- Open: copy the host timing line into this block after the gate. No device smoke. WorkManager was not added; the next launch resumes from the fingerprint. No `MANAGE_EXTERNAL_STORAGE`.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — q2 scan cancellation test compile
- Root cause: `cancelKeepsTheCommittedPageAndALaterScanFinishes` called `coroutineContext.cancel()` without `kotlinx.coroutines.cancel`, so `:android:local:compileDebugUnitTestKotlin` failed. That call also cancels the `runBlocking` job. `runCatching` swallows the first `CancellationException`, then `observeSongs().first()` throws `JobCancellationException` because the test job stays cancelled.
- Status: done on `perf/progressive-scan`. `.\gradlew.bat check --console=plain` passed (BUILD SUCCESSFUL in 1m 29s, lint included).
- Files: `MediaStoreMusicSourceTest.kt` (child `scanJob`; the first sync runs in `withContext(scanJob)`).
- Tests: `MediaStoreMusicSourceTest.cancelKeepsTheCommittedPageAndALaterScanFinishes`, then `check`.
- Open: device cold start is still not measured. The host timing line is still not copied into the q2 block above.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — q3 display cleanup of junk titles and artists
- Status: implemented on `feat/metadata-cleanup`. Gradle was not run (operator runs the gate).
- Files: `DisplayMetadataNormalizer.kt`, library/home/telegram/playlist/dedup presentation, playback notification metadata, `docs/features/library.md`, `docs/features/search.md`.
- Tests: `DisplayMetadataNormalizerTest` (the four promo examples, Persian, ZWNJ, Artist - Title fallback, feat/&/comma splits); `SearchRepositoryTest.junkTagsStayStoredButDisplayAndSearchUseTheSong`; `DuplicateDetectionTest.promoJunkUsesTheSameDuplicateKey`; `PlaybackMetadataTest.promoTitleFallsBackToTheFileAndTheArtistIsCleaned`. Not run here.
- Open: search reads the cleaned text, so a site name should already miss. Not run on a device. Audio files are not modified.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — q5 hide Telegram sign-in
- Status: implemented on `chore/telegram-signin-disabled`. Gradle was not run (operator runs the gate).
- Files: `TelegramSignIn.kt` (`ENABLE_TELEGRAM_SIGN_IN = false`), Settings card and search, Home “Open Telegram”, search browse route, `TelegramRoute` parked screen, TDLib `ensureStarted` and logout cleanup. Login, QR, API key, and chat-selection code is still in the repo.
- Tests: `TelegramSignInGateTest`, `TelegramSignInHiddenTest`, `TelegramSignInHiddenFaTest`. Existing login screen and ViewModel tests stay so the parked code still compiles. Not run here.
- Open: not run on a device. A restored `settings/telegram` route shows the parked message and a Back button, not a login form.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — q5 gate: sign-in hidden tests do not compile
- Root cause: Compose UI Test 1.12 moved `assertExists` and `assertDoesNotExist` onto `SemanticsNodeInteraction`. `TelegramSignInHiddenTest` imported them as top-level functions in `androidx.compose.ui.test`, so `:android:app:compileFossDebugUnitTestKotlin` and `:android:app:compileGmsDebugUnitTestKotlin` failed with unresolved references. Call sites already match the member API used by the other Compose tests.
- Status: fixed. `.\gradlew.bat check --console=plain` passed (foss and gms unit tests, lint).
- Files: `TelegramSignInHiddenTest.kt`
- Tests: `TelegramSignInHiddenTest`, `TelegramSignInHiddenFaTest` compile and run inside `check`.
- Open: not run on a device. No user-facing change.
- Operator: `.\gradlew.bat check --console=plain`

### 2026-11-17 — q6 gate: override defaults do not compile
- Root cause: Kotlin forbids default arguments on an overriding function. `PlayerController.restorePaused` and `PlayerClient.setQueue` already declare the defaults (`shuffle = false`, `repeat = Off`, `startPositionMs = 0`). `AndroidPlayerController`, `MediaControllerPlayerClient`, and the test `FakePlayerClient` repeated those defaults, so `:android:player:compileDebugKotlin` failed.
- Status: fixed. Defaults stay on the interfaces; overrides list the parameters only. `.\gradlew.bat check --console=plain` passed (foss and gms unit tests, lint).
- Files: `AndroidPlayerController.kt`, `MediaControllerPlayerClient.kt`, `PlayerControllerTest.kt`.
- Tests: no new tests. Existing player and app unit tests ran inside `check`.
- Open: not run on a device. No user-facing change.
- Operator: `.\gradlew.bat check --console=plain`

### 2026-11-17 — q6 queue swipe, like animation, lyrics overlap, resume
- Status: implemented on `fix/ui-polish`. Gradle was not run (operator runs the gate).
- Root cause: Queue `SwipeToDismissBox` always painted the red Remove layer behind a transparent row, so the label covered the title at rest. Song-row Like used `fillMaxSize` for the pink reveal, so the heart grew to the list viewport and a cancelled pointer left the offset in place. Lyrics were drawn on top of Now Playing with no background, so "No lyrics found" sat on the song title. Resume prepared the playlist at 0 and then seeked; ExoPlayer dropped that seek. Pause also saved `state.positionMs`, which stays at the last listener update (often 0), and the service never flushed the file in `onTaskRemoved` or `onDestroy`. Shuffle and repeat were not in the snapshot.
- Files: `QueueSheet.kt`, `SongSwipe.kt`, `LyricsSheet.kt`, `PlayerScreens.kt`, `Resume.kt`, `PlaybackResume.kt`, `AndroidPlayerController.kt`, `MediaControllerPlayerClient.kt`, `NavaPlaybackService.kt`, `LocalContentUri.kt`.
- Tests: `QueueSwipeTest`, `SongSwipeSettleTest`, `NowPlayingSheetTest` empty-lyrics bounds (EN, no art, FA), `ResumeTest` v1/v2, `PlayerControllerTest` restore position, missing file, flush. Not run here.
- Open: not run on a device. Operator smoke on nava34 still needs screenshots of the queue at rest, a like swipe, and empty lyrics.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-17 — q7 Home and Library shelves, folder cards, blank Home
- Status: implemented on `feat/pinned-folders-folders-redesign`. Gradle was not run (operator runs the gate).
- Root cause: switching back to Home called `navigate("home")` with `popUpTo` on the route string and `restoreState = true`. Home is the graph start, so that restore applied an empty Compose back stack. The route stayed `home` and the screen drew nothing. Returning to a Home that has no saved nested screen now pops to the start destination id and keeps the tab that was left.
- Files: `ShellNavigation.kt`, `HomeShelves.kt`, `HomeRepository.kt`, `HomeScreen.kt`, `HomeCards.kt`, `LibraryHome.kt`, `FolderBrowseScreen.kt`, `PinnedFolderCards.kt`, strings, `docs/features/home.md`, `docs/features/library.md`.
- Tests: `HomeShelvesTest`, `HomeShelfVisibilityTest`, `ShellBackStackTest.homeContentReturnsAfterLibraryAndFolders`, `LibraryHomeTest`, `LibraryFoldersTest.sameNameFoldersKeepDistinctParents`. Not run here.
- Open: not run on a device. Search still focuses the field and shows the keyboard from the round button.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-18 — q7 gate: Home shelf order, brace, and shell routes
- Root cause: `HomeShelfBlock` had one extra `}` after the LazyRow, so the next `}` was illegal at the top level. `selectShellDestination` declared `routes` twice. `ordersLimitsAndHidesEmptyShelves` still expected Most played before Recently added; `buildHome` already uses the approved order. `HomeShelfVisibilityTest` imported the removed top-level `assertDoesNotExist`. Shelf titles that go through `isolate()` are not an exact `onNodeWithText` match, and a folder row's parent line is only on the unmerged semantics tree. The empty-home sign-in test still looked for the old empty copy; the screen now shows the onboarding card.
- Status: fixed. `.\gradlew.bat check --console=plain` passed (foss and gms unit tests, lint).
- Files: `HomeCards.kt`, `ShellNavigation.kt`, `HomeShelvesTest.kt`, `HomeShelfVisibilityTest.kt`, `TelegramSignInHiddenTest.kt`, `values/strings.xml`, `values-fa/strings.xml`.
- Tests: `HomeShelvesTest`, `HomeShelfVisibilityTest`, `TelegramSignInHiddenTest`, `TelegramSignInHiddenFaTest`. Full `check` after the fix.
- Open: not run on a device.
- Operator: `.\gradlew.bat check --console=plain`

### 2026-11-17 — q8 Release 0.8.1
- Status: release notes cut on `chore/release-0.8.1`. Gradle was not run (operator runs the gate). No tag and no GitHub Release.
- Files: `android/app/build.gradle.kts` (0.8.1 / 10); `CHANGELOG.md` (`[Unreleased]` moved into `[0.8.1] - 2026-11-17`); `fastlane/metadata/android/{en-US,fa-IR}/changelogs/10.txt`; `docs/ROADMAP.md` (0.8.1 Done, 0.9.0 still Next); `docs/PROGRESS.md`.
- q2 performance (from the progressive-scan block; no newer measurement): Before, the first row appeared only after the full tag pass (owner: never finished, 8,643 songs). After, the first page is 150 rows before any tag IO. The host line `progressive-scan firstPageMs=… totalMs=… rows=5000` from `ProgressiveInsertTimingTest` was not copied into that block. Device cold start is still not measured.
- Tests: none added. `StoreMetadataTest` reads `versionCode` and requires `changelogs/10.txt` in both locales, at most 500 code points, and no GramMusic under `fastlane/`. Not run here.
- Open: operator tags `v0.8.1` after merge. Same upload key in `~/.nava-keys/`. Do not publish a GitHub Release.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-18 — q9 smoke fixes
- Status: gate green on `fix/smoke-081-locate`. `.\gradlew.bat check --console=plain` passed (foss and gms unit tests, lint). versionName 0.8.1 and versionCode 10 are unchanged.
- Root cause (Go to folder): the folder opened on the right copy id, and Ambient’s three rows were already on screen. The highlight was a 1.5s primary fade (`nowPlayingHighlight` animated alpha to 0 and `rememberHeldHighlight` then cleared the id). The row never set `semantics { selected = true }`, so the UI dump stayed `selected=false` and the row matched its neighbours.
- Root cause (selected neighbour): the playing row set `selected = true`, but a neighbour left the property off. Compose treats a missing `Selected` as “not a selectable”, so `assertIsNotSelected` failed on “10 Theta” even though the row was not the current song. Every track row now sets `selected` to the boolean it was given.
- Root cause (Jump to now playing): the button was `align(BottomEnd)` with no end padding, so its bounds ended on the screen edge (`[880,1801][1080,1927]`). The index itself was the sorted-list index of 2 Eta (the post-tap dump still shows that row’s 0:43 duration, with the title clipped above the list). `animateScrollToItem` ran before the row had a measured height, and any overlap counted as visible, so the button hid while the title stayed off screen. Album and playlist jumps already add the header item; that offset now goes through `songIndexWithHeaders`.
- Root cause (jump inset test): LTR bounds already sat inside the host. The RTL check called `setContent` a second time on the same `ComponentActivity`. Compose 1.12 throws `IllegalStateException` (“has already set content”), so RTL never measured. Both directions now share one composition and the direction is switched before the second measure.
- Root cause (A3 play during scan): no scan guard blocks playback. Home and Library rows stay clickable, and `playTrack` builds the queue from the songs already on the shelf. The smoke tap hit the greeting, so this was not shown on device. A unit test now plays while `ScanProgress.Scanning` is set.
- Files: `FolderJump.kt`, `JumpToNowPlaying.kt`, `Rows.kt`, `LibraryScreen.kt`, `FolderBrowseScreen.kt`, `TelegramSectionScreen.kt`, `DetailScreens.kt`, `PlaylistDetailScreen.kt`, `QueueSheet.kt`, tests, `CHANGELOG.md`, `docs/features/library.md`, `docs/features/queue-context.md`.
- Tests: `FolderJumpTest` (sorted/filtered index plus headers, clipped row), `JumpToNowPlayingTest` (selected row, button inset in LTR and RTL), `HomeViewModelTest` (play while scanning). `JumpToNowPlayingTest` and `check` passed on 2026-11-18.
- Open: not run on a device. Paging drops pages outside a 240-row window (`enablePlaceholders = false`); a jump whose song is not in that window still depends on scrolling pages in. Confirm on the 0.8.1 emulator that 2 Eta is `selected=true` and fully visible after Go to folder and Jump.
- Operator: `.\gradlew.bat check :android:app:assembleGmsDebug --console=plain`

### 2026-11-18 — q10 smoke fixes round 2
- Status: done on `fix/smoke-081-round2`. `.\gradlew.bat check --console=plain` passed on 2026-11-18 (BUILD SUCCESSFUL in 3m 52s). versionName 0.8.1 and versionCode 10 are unchanged.
- Root cause (Go to folder selected): the green wash was already on 2 Eta. The row set `semantics { selected = true }` with `Role.Button`. Compose 1.12 writes `AccessibilityNodeInfo.isSelected` only when the role is Tab; every other role is mapped to `isChecked`. UiAutomator therefore kept `selected="false"` on the row and its ancestors. The only `selected="true"` node in the dump was the Folders tab, which already uses `Role.Tab`. The highlighted song row now uses `Role.Tab` and `mergeDescendants`, and sets `selected` from the copy id on every recomposition.
- Root cause (queue Save, Clear, Continuing from): the controls were real, not missing. They were drawn on the first context row inside the lazy list, or after a list capped at 480dp when every upcoming row was user-queued. On the smoke queue that put them below the sheet. They now sit in one row under the pills, above the list.
- Root cause (Hidden items): hide wrote the song into `hidden_items` and the snackbar only appeared after that write. Music folders read a `stateIn(WhileSubscribed, emptyList())` that stayed empty until a collector started, and the Room flow was not re-read on that open. The screen now subscribes eagerly and re-reads the table on every hide and unhide. Unhide deletes that row, so the song is included in the library lists again.
- Files: `Rows.kt`, `QueueSheet.kt`, `HiddenItemsViewModel.kt`, `LibraryRepository.kt`, tests, `CHANGELOG.md`, `docs/features/library.md`, `docs/features/queue-context.md`.
- Tests: `JumpToNowPlayingTest.highlightedSongRowIsSelected` (role Tab), `QueueSheetHeaderTest`, `HiddenItemsViewModelTest.hiddenSongIsListedAsSoonAsTheScreenExistsThenUnhideRestoresIt`, `HiddenItemsScreenTest`, `HiddenLibraryTest` (unhide restores the song). Focused tests passed. Full `check` passed on 2026-11-18.
- Open: not run on a device. Confirm the 0.8.1 emulator dump shows `selected="true"` on 2 Eta, and that Save, Clear, and Continuing from are on the queue sheet without scrolling.
- Operator: `.\gradlew.bat check --console=plain`

### 2026-11-26 — Release 0.8.5
- Status: versionName 0.8.5, versionCode 14 on `rel/0.8.5`. Signing and publishing stay with the operator. Not the published Latest until that release exists.
- Files: `android/app/build.gradle.kts`; `CHANGELOG.md` (`[0.8.5] - 2026-11-26`); `fastlane/metadata/android/{en-US,fa-IR}/changelogs/14.txt`; `docs/ROADMAP.md`; `docs/PROJECT_MEMORY.md`; `TdlibNativeLoad.kt` and `TdlibTelegramClient` (missing `libtdjni` leaves Telegram unavailable).
- ABI: `-Pnava.abiSplits=true` builds arm64-v8a, armeabi-v7a, x86_64, x86, and a universal APK for each flavor. Every split keeps versionCode 14. `libtdjni.so` exists only under `jniLibs/arm64-v8a`. Telegram features need the arm64-v8a or universal build. Other ABI APKs still play local music.
- Tests: `TdlibNativeLoadTest` (5 tests, 0 failures). `.\gradlew.bat check --no-daemon --console=plain` passed on 2026-11-26 (BUILD SUCCESSFUL in 3m 50s; today's test-results XML is 1108 tests, 0 failures, 0 skipped). `assembleGmsDebug` passed in 1m 13s (`app-gms-debug.apk`, versionCode 14). `assembleFossDebug -Pnava.abiSplits=true` passed in 1m 11s and wrote `nava-foss-{arm64-v8a,armeabi-v7a,x86_64,x86,universal}-debug.apk`, each versionCode 14. `libtdjni.so` is only in the arm64-v8a slice and in the universal APK under `lib/arm64-v8a`.

### 2026-11-26 — 0.9.0 T11 search overlay
- Status: done on `rel/0.9.0`.
- Behavior: the Search control opens a field over the current screen. The screen stays composed. Back, the scrim, a tab change, and Now Playing close the overlay and leave that screen's scroll. History suggestions (at most 8) show while the query is empty. Typing shows songs, albums, and artists on an opaque panel. Enter still stores the query. Playing a result records Recently picked and keeps the overlay. An album or artist result closes it and opens that page. The `search` route opens the overlay over Home and does not stay on the back stack. Liquid Glass may blur the screen underneath on API 31+; other styles use a plain scrim. Debug builds log `NavaSearch` query time. No Room migration.
- Files: `SearchScreen.kt`, `SearchViewModel.kt`, `NavaApp.kt`, `ShellDestinations.kt`, `ShellNavigation.kt`, `ShellScroll.kt`, shell and search tests, `LibrarySearchIndexTest.kt`, `docs/PROJECT_MEMORY.md`.
- Tests: `SearchOverlayTest`, `SearchFieldTest` (focus, reduced motion, play does not close), `RecentlyPickedTest` (no visible history title), `ShellDestinationTest`, `ShellBackStackTest`, `LibrarySearchIndexTest.fiveThousandSongQueryMedianStaysUnderFiftyMilliseconds`. `SearchViewModelTest` was not edited.
- Open: not run on a device. T8 did not have a folders section, so the overlay does not add one.

### 2026-11-26 — 0.9.0 T9 cleanup and performance
- Status: done on `rel/0.9.0`. Cold start and scroll jank are for the operator; this run measured APK size only.
- Behavior: 19 unused strings removed in English and Persian. List covers no longer use a subcomposition. Decode size follows the view and stops at 512 px. The debug log file is not read on the main thread during `Application.onCreate`. R8 keep rules were already limited to TDLib JNI and the Shizuku binder names. No library dependency was unused.
- Files: `strings.xml`, `values-fa/strings.xml`, `SongArtwork.kt`, `Rows.kt`, `DebugLog.kt`, `NavaApplication.kt`, `SortListRoutes.kt`, `docs/perf-0.9.0.md`.
- Tests: `ArtworkDecodeTest`, `DebugLogStartupTest`. Existing `ArtworkBudgetTest`, `DebugLogTest`, and `StringParityTest` stay as they were.
- Open: emulator cold start and scroll jank. Universal gms release APK: 30,163,621 bytes before this task, 30,157,009 after. See `docs/perf-0.9.0.md`.

### 2026-11-26 — 0.9.0 T8 search overlay
- Status: done on `rel/0.9.0`.
- Behavior: Search is a focused field. Browse tiles and picked songs are not shown. Enter stores the query; suggestions are that history, with remove and clear. Results wait 200 ms and run off the main thread. The folded index is built once per library change. Playing a result still records Recently picked for the Library row.
- Files: `SearchScreen.kt`, `SearchViewModel.kt`, `LibrarySearchIndex.kt`, `LibraryRepository.kt`, `LibraryDao.kt` (`searchGeneration`). Deleted `SearchBrowse.kt`.
- Tests: `LibrarySearchIndexTest`, `SearchRepositoryTest.foldedIndexIsBuiltOnceUntilTheLibraryChanges`, `SearchQueryHistoryTest`, `RecentlyPickedTest` (suggestions, not picks), `SearchViewModelTest` (unchanged).
- Open: not run on a device. No Room migration.

### 2026-11-26 — 0.9.0 T7 Home rewrite
- Status: done on `rel/0.9.0`.
- Behavior: Home uses one top bar and density-scaled rows. Continue listening is hidden while audio is playing and when the last song is gone. Its cover uses the track id, then the album id. Pinned folders and Recently played are compact rows. Other shelves use the smaller card token. Shelf titles use the compact title style.
- Files: `HomeMetrics.kt`, `HomeScreen.kt`, `HomeCards.kt`, `HomeContinue.kt`, `HomeViewModel.kt`, `HomeShelves.kt`, `PinnedFolderCards.kt`, tests, `CHANGELOG.md`, `docs/design/DESIGN_SYSTEM.md`, `docs/features/home.md`.
- Tests: `HomeContinueTest`, `HomeShelfVisibilityTest` (playing, missing song, real art, compact recently played), `HomeViewModelTest.playback flag follows the player`, `HomeShelvesTest` (cover ids, no continue when nothing was played), `NavaTokenTest.homeRowDensityScalesAndKeepsTheTouchFloor`.
- Open: not run on a device.

### 2026-11-26 — 0.9.0 T6 sort sheet
- Status: done on `rel/0.9.0`.
- Behavior: opaque sort sheet on songs, albums, artists, folders, folder songs, album tracks, artist tracks, the playlist list, each user playlist, and each automatic playlist. Nine fields. Ascending and Descending are words. Each list stores its own sort. Songs keep the existing song-sort keys. A list with no stored sort keeps its previous order.
- Files: `ListSort.kt`, `SortSheet.kt`, `SettingsRepository.kt` (`list_sorts`), library and playlist screens. Deleted `GlassSortMenu.kt`.
- Tests: `ListSortTest`, `SettingsRepositoryTest.listSortIsStoredPerKeyAndSongsShareTheSongSort`, `LibrarySortMenuTest`, `SortListRoutesTest`.
- Open: not run on a device.

### 2026-11-26 — 0.9.0 T3 artist name parsing
- Status: done on `rel/0.9.0`. Credits are parsed when artists, artist detail, and song credits are read. No Room migration.
- Files: `ArtistNameParser.kt`, `ArtistDirectory.kt`, `LibraryRepository.kt`, `HomeRepository.kt`, `ArtistNameParserTest.kt`, `ArtistGroupingTest.kt`, `CHANGELOG.md`, `docs/ROADMAP.md`, `docs/PROJECT_MEMORY.md`.
- Behavior: leading track numbers and site tags drop; `feat.` / `ft.` / `&` / comma / spaced `x` / Persian `و` split; the same folded name is one artist id. `AC/DC` is not split. `Simon & Garfunkel` stays one artist.
- Tests: `ArtistNameParserTest`, `ArtistGroupingTest`. Existing library and gms unit tests were not weakened.
- Open: already-split external rows that were stored as two people before this change stay two people until those files are scanned again.

### 2026-11-26 — Release 0.9.0
- Status: versionName 0.9.0, versionCode 15 on `rel/0.9.0`. Signing and publishing stay with the operator. `smoke-090.ps1` was not run.
- Files: `android/app/build.gradle.kts`; `CHANGELOG.md` (`[0.9.0] - 2026-11-26`); `fastlane/metadata/android/{en-US,fa-IR}/changelogs/15.txt`; `docs/ROADMAP.md`; `docs/PROJECT_MEMORY.md`; `docs/perf-0.9.0.md`. The checklist scripts are `D:\Dev\nava-work\cursor-090\smoke-090.ps1` and `ui90.ps1`, outside this repo.
- Tests: `.\gradlew.bat check --no-daemon --console=plain` passed on 2026-11-26 (BUILD SUCCESSFUL in 4m 15s). Result XML: gms 329, foss 329, Android host 428, other debug unit 128; 0 failures, 0 errors, 0 skipped. `assembleGmsDebug` passed in 1m (`app-gms-debug.apk`, versionCode 15). `assembleFossDebug -Pnava.abiSplits=true` passed in 1m 13s and wrote `nava-foss-{arm64-v8a,armeabi-v7a,x86_64,x86,universal}-debug.apk`, each versionCode 15.
- Open: emulator smoke, cold start, and scroll jank. The operator runs `smoke-090.ps1`.

