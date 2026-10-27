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
