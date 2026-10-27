---
name: android-performance
description: Runtime performance for Nava - cold start, Baseline/Startup Profiles, Macrobenchmark, R8 full mode, large lazy lists (10k+ tracks), artwork loading, background indexing with WorkManager, battery and memory. Use when adding startup work, list screens, image loading, indexing jobs, or investigating jank, ANR or slowness.
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
  inspired-by: android/skills r8-analyzer, jetpack-compose-performance, anr-audit-and-fix (Apache-2.0), skydoves/compose-performance-skills generating-baseline-profiles (Apache-2.0)
---

# Android performance

## Budgets (measure, don't guess)
- Cold start to first library frame: < 500 ms on a mid-range device (Macrobenchmark `StartupTimingMetric`, median of 10).
- Library scroll with 10k tracks: 0 janky frames > 5% (FrameTimingMetric).
- APK (arm64, release): < 25 MB excluding TDLib .so; use ABI splits / App Bundle.

## Startup
- `Application.onCreate` does only: Koin start (lazy modules), crash/log init. TDLib client creation, MediaStore scan and DB warmup are lazy or on a background dispatcher after first frame.
- Use `androidx.startup` only for truly required initializers; no network on main.
- SplashScreen API holds only until theme + first `UiState` are ready.

## Baseline & Startup Profiles
- Module `:baselineprofile` (`androidx.baselineprofile` plugin 1.5.x + benchmark-macro 1.5.x). Generator journey: launch → library scroll → open album → start playback → open full player.
- `./gradlew :app-android:generateReleaseBaselineProfile` on a Gradle Managed Device (`pixel6Api34`, `systemImageSource = "aosp"`), commit `baseline-prof.txt`. Enable `dexLayoutOptimization` for startup profile.
- Re-generate when main journeys change; CI verifies the profile file exists.

## R8 / release
- `isMinifyEnabled = true`, `isShrinkResources = true`, R8 full mode (default in AGP 8+). Keep rules ONLY for TDLib JNI (`-keep class org.drinkless.tdlib.** { *; }`) and reflection users. Audit with vendor skill `r8-analyzer`.
- Test release builds (`benchmark` buildType signed with debug key) - Compose is much slower in debug.

## Lists and images
- `LazyColumn` with `key`, `contentType`; item composables take primitives/stable models; no sorting/filtering in composition (do it in the ViewModel/DAO).
- Paging 3 (KMP `paging-common`) for > 2k rows, or Room `LIMIT/OFFSET` windows; FTS for search.
- Coil 3: fixed `size()`, memory + disk cache, Telegram thumbnails decoded at thumbnail size; full art only in player.
- Fast scroller with alphabet index (Persian + Latin sections).

## Background work
- Telegram indexing & local scan: WorkManager `CoroutineWorker`, constraints (battery not low; unmetered for bulk downloads), chunked transactions (500 rows), progress via `setProgress`.
- Never block the main thread with Room/TDLib/file IO (StrictMode on in debug).
- ANR hygiene: no `runBlocking` in UI or BroadcastReceivers; service callbacks return fast.

## Measuring
Macrobenchmark + Perfetto traces (`./gradlew :benchmark:connectedBenchmarkAndroidTest`) run by CI/owner on a device; agents read the JSON results, not screenshots.
