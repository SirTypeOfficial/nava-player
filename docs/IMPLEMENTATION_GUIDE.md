# Implementation guide

This is the backlog for Phase 0 and Phase 1. Later phases are specified in the other docs and are not tickets here. Do not start a Phase 2 feature while a Phase 1 ticket is open.

Read [`../AGENTS.md`](../AGENTS.md), [`HANDBOOK.md`](HANDBOOK.md), and the docs named in the ticket before writing code. If a ticket and a spec disagree, fix the spec in the same change and say so in the pull request.

Each ticket is one Cursor session, one branch, one pull request. Use Grok models only. Do not spawn computer-use, browser-testing, or explore subagents.

## Definition of done

- Acceptance criteria checked.
- Tests named in the ticket exist and pass.
- `commonMain` import rules in [`architecture/dependencies.md`](architecture/dependencies.md) hold.
- No secrets, no GramMusic branding, SPDX header on new Kotlin files.
- The PR describes how to run the tests.

Commands, once the wrapper exists:

```text
./gradlew :module:testDebugUnitTest
./gradlew lint detekt test assembleFossDebug
```

On Windows the wrapper is `gradlew.bat`.

## Windows 11 development PC

The owner’s machine is the one described in [`PLAN.md`](PLAN.md) sections 8 and 9. Agents do not run these steps. They assume the human has done them. Do not move or delete Docker, WSL, or the SDK from a cloud agent.

Drive C is almost full because Docker’s disk image is about 51 GB. The recommended default is to **move** that disk to `D:\Docker` (Docker Desktop, Settings, Resources, Advanced, Disk image location), which keeps images. Pruning is the other option and destroys unused images and volumes. The owner chooses. This guide does not treat prune as the default.

Target folders:

```text
D:\Android\Sdk
D:\Android\.android
D:\Android\.android\avd
D:\Android\.gradle
D:\Android\Studio-system
D:\Dev\nava-player
```

User environment variables:

| Name | Value |
|---|---|
| `ANDROID_HOME` | `D:\Android\Sdk` |
| `ANDROID_SDK_ROOT` | `D:\Android\Sdk` |
| `ANDROID_USER_HOME` | `D:\Android\.android` |
| `ANDROID_AVD_HOME` | `D:\Android\.android\avd` |
| `GRADLE_USER_HOME` | `D:\Android\.gradle` |

`JAVA_HOME` can stay on the Android Studio JBR 21. Add to the user Path: `%ANDROID_HOME%\platform-tools`, `%ANDROID_HOME%\emulator`, and `%JAVA_HOME%\bin`.

Move the existing SDK and `.gradle` from `%LOCALAPPDATA%\Android\Sdk` and `%USERPROFILE%\.gradle` with `robocopy /E /MOVE` after Android Studio is closed. Install platform `android-36` if it is missing. Do not install the NDK for Phase 0. TDLib is built in CI.

Android Studio custom properties:

```text
idea.system.path=D:/Android/Studio-system
idea.log.path=D:/Android/Studio-system/log
```

SDK location in the IDE is `D:\Android\Sdk`. Gradle JDK is 21.

`gradle.properties` in the project, added by P0-02:

```text
org.gradle.jvmargs=-Xmx6g -XX:+UseParallelGC
org.gradle.caching=true
org.gradle.configuration-cache=true
android.useAndroidX=true
kotlin.code.style=official
```

Check after setup: `java -version`, `adb version`, and that `ANDROID_HOME` and `GRADLE_USER_HOME` point at `D:`.

Real-device login and listening stay on the human checklist at the end of this file. The POCO is the intended device. Agents do not claim they played audio on it.

## Version pins

P0-02 picks versions from the compatibility matrix on the day it runs and writes them into `gradle/libs.versions.toml`. Starting points that are already true of the machine, not guesses about AGP:

- JDK 21
- Gradle wrapper 9.2.0 is present in the owner’s Gradle cache, so try it first if the chosen AGP supports it
- `minSdk` 26, `compileSdk` 36, `targetSdk` 36
- Kotlin is whatever that AGP release requires
- Compose Multiplatform, Room KMP, Media3, Koin, Ktor, and Coil 3 are the current stable lines that match that Kotlin

Do not invent a version in a later ticket. Bump only in a dedicated chore PR.

## Phase 0 — skeleton

Goal: a module graph that compiles for Android, an iOS target that type-checks in CI, a schema, and pure types. No playback UI yet.

### P0-01 Repository hygiene

Depends on: nothing.

Add `.gitignore` for `local.properties`, `*.jks`, `*.keystore`, `google-services.json`, `secrets.properties`, `.env`, `.env.*`, `.gradle/`, `build/`, `**/tdlib/`, `captures/`. Add `local.properties.example` with empty `telegram.apiId=` and `telegram.apiHash=`. Add `.editorconfig` for Kotlin (4 spaces, final newline). Add a spotless or ktlint header rule that expects the SPDX lines from the handbook. Do not add a real hash.

Acceptance: `git status` does not show ignored build output after a later build. The example file has no digits that look like a real api id.

Tests: a small test is not required. The PR shows `git check-ignore -v local.properties`.

### P0-02 Build logic and version catalog

Depends on: P0-01.

Create the Gradle wrapper at 9.2.0 or the nearest AGP-compatible version, `settings.gradle.kts`, `gradle/libs.versions.toml`, and `build-logic` convention plugins `nava.kmp.library`, `nava.android.app`, and `nava.compose`. Include `gradle.properties` as above. Record the chosen AGP, Kotlin, and Compose versions in the PR.

Acceptance: `./gradlew help` works on JDK 21. No library version literals outside the catalog.

Tests: none beyond the help task.

### P0-03 Shared module graph

Depends on: P0-02.

Create the modules listed in [`architecture/overview.md`](architecture/overview.md) as empty libraries with the right package names and `androidTarget`. Do not create Wear, Auto, or `:ios:app`. Each module has a single public `ModuleInfo.version` constant so the compile is not empty of sources.

Acceptance: `:android:app` depends on the graph and `assembleFossDebug` produces an APK that shows a blank theme window. `gms` compiles with the same code.

Tests: `assembleFossDebug` and `assembleGmsDebug`.

### P0-04 iOS targets and macOS CI

Depends on: P0-03.

Add `iosArm64` and `iosSimulatorArm64` to shared modules. Stubs that need Android return a documented error only in `androidMain`. Add a GitHub Actions job on `macos-latest` that compiles the iOS targets and does not try to launch a simulator.

Acceptance: the workflow file exists. A Linux agent does not fail the PR because macOS has not run yet; the job is required before merge once the owner enables it.

Tests: the compile task name is in the workflow.

### P0-05 detekt and ktlint

Depends on: P0-03.

Wire both through the convention plugin. Baseline may be empty. Fail the build on new findings.

Acceptance: a deliberate unused import fails detekt locally, then is removed before the PR.

Tests: `detekt` and `ktlintCheck` in CI.

### P0-06 App shell, flavors, backup rules

Depends on: P0-03.

`MainActivity` hosts a `Text("Nava")`. Flavors `foss` and `gms` per ADR-0006. `minSdk` 26. Manifest permissions only those in [`architecture/security.md`](architecture/security.md). Add `dataExtractionRules` that exclude `tdlib` and `secure`, or set `allowBackup` false if exclusion cannot be expressed. Application id `io.github.sirtypeofficial.nava`.

Acceptance: the debug manifest merged for `foss` has no Firebase. Backup rules are present.

Tests: a manifest unit test or a documented `aapt dump` check in the PR.

### P0-07 Debug credential prefill

Depends on: P0-06.

Read `local.properties` and the two environment variables into `BuildConfig` for debug only. Release `BuildConfig` is `0` and `""`. Missing file means placeholders.

Acceptance: a unit test of the parser maps empty, placeholder, and a sample value. The sample value is obviously fake (`1` / `aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa`) and is not a credential the owner uses.

Tests: that parser test.

### P0-08 Domain types and TextFold

Depends on: P0-03.

Add the model types from [`architecture/modules.md`](architecture/modules.md) that have no I/O, plus `TextFold` and the tests in [`algorithms/search-ranking.md`](algorithms/search-ranking.md) rows 1 through 5 and 11.

Acceptance: ids format as specified. Fold tests pass.

Tests: `commonTest` for fold and for `CopyId` formatting helpers.

### P0-09 Room schema v1

Depends on: P0-08.

Entities, DAOs, and the database from [`architecture/persistence.md`](architecture/persistence.md) v1 only. Seed the favorites playlist. No lyrics table.

Acceptance: an in-memory database inserts one telegram copy and one local copy and reads them back. Cascade delete removes the child row.

Tests: that DAO test on the bundled driver.

### P0-10 FTS spike

Depends on: P0-09.

Prove or disprove FTS on `BundledSQLiteDriver` as ADR-0003 requires. Update the ADR status note in the PR description. Implement the winning search table only.

Acceptance: a query for a folded token returns the copy id, or the ADR records the LIKE fallback and the LIKE test passes.

Tests: the spike test stays in the suite. It is not deleted after the decision.

### P0-11 Koin smoke

Depends on: P0-09.

Add the modules from [`architecture/di.md`](architecture/di.md) with fakes where Android is required. `checkModules()` passes for the definitions that do not need a device. `NavaDispatchers` is bound.

Acceptance: the smoke test fails if `LibraryRepository` is removed.

Tests: `KoinGraphTest`.

### P0-12 TL codegen

Depends on: P0-08.

A generator reads `td_api.tl` from the commit in [`TDLIB_VERSION.md`](TDLIB_VERSION.md) (vendor the slice of the TL file the generator needs, or download it in the generator task and cache it). Generate Kotlin for the MVP methods listed in [`architecture/modules.md`](architecture/modules.md). Check generated sources in. The generator has no network at app runtime. If the commit cell is still `PLACEHOLDER`, this ticket stops after the generator can accept a SHA. It does not download a guessed tag.

Acceptance: generated types cover auth states and `searchChatMessages`. A test decodes a fixture JSON update into `AuthState`.

Tests: that decode test.

### P0-13 TdTransport and the JSON loop

Depends on: P0-12.

`TdTransport` expect/actual. Android actual calls JNI when the `.so` is present and a fake transport in tests. The client loop matches `@extra`, updates `StateFlow`, and never logs the raw JSON in release. Redaction test: a payload containing `api_hash` is stripped before a test logger.

Acceptance: a fake transport that replies with `authorizationStateWaitPhoneNumber` moves the client to `WaitPhone`.

Tests: the loop test on the JVM using the fake transport. No `.so` required.

### P0-14 Auth reducer

Depends on: P0-13.

Map the error table in [`user-flows/telegram-setup.md`](user-flows/telegram-setup.md) to `NavaError`. `waitRegistration` does not call a register API.

Acceptance: table test for each error row.

Tests: `AuthErrorMappingTest`.

### P0-15 Mock client and demo sentinel

Depends on: P0-14.

`MockTelegramClient` returns the six CC0 descriptions (tones are fine if the binary clips are awkward; they must be playable by ExoPlayer later, so generate short WAV files in the test resources and ship them under `assets/demo`, CC0, credited in NOTICE). Two share a `remoteUniqueId`. Phone `+15550100` selects demo.

Acceptance: mock tests do not open a socket. A test binds a `ServerSocket` on a random port only to prove the mock never connects; simpler: the mock class has no Ktor dependency.

Tests: auth happy path and the duplicate pair.

### P0-16 CI

Depends on: P0-05, P0-06, P0-09.

GitHub Actions on Linux: ktlint, detekt, unit tests, `assembleFossDebug`. A separate workflow file `tdlib.yml` with `workflow_dispatch` documents the Docker build of the commit in [`TDLIB_VERSION.md`](TDLIB_VERSION.md) with OpenSSL 3 for `arm64-v8a` and `x86_64` and uploads the `.so` artifacts. The workflow does not run on every PR, and it does not run while the commit is `PLACEHOLDER`.

Acceptance: the Linux workflow is green. The TDLib workflow is valid YAML and pinned to the commit. It does not print secrets.

Tests: CI itself.

## Phase 1 — MVP

Goal: the flows marked MVP, on the `foss` debug APK, with the pure engines tested and the UI wired to fakes in unit tests.

### P1-01 Navigation shell

Depends on: P0-06, P0-11.

`Route`, `NavHost`, bottom bar, mini-player slot hidden when the queue is empty. Start destination is Welcome until onboarding is completed, then Library. Back behavior matches [`screens/navigation.md`](screens/navigation.md).

Acceptance: a navigation test reaches Library from Welcome via the demo path using fakes, and Back on Library does not show Welcome.

Tests: Compose navigation test.

### P1-02 Onboarding screens S01–S03

Depends on: P1-01.

Layouts and strings from the screen specs and [`ui/localization-rtl.md`](ui/localization-rtl.md). Permission launchers are Android actuals. "Not now" sets the flags.

Acceptance: both choices on S03 navigate as UF-01. Demo sets `onboarding.completed`.

Tests: ViewModel tests for the flags. A Compose test for Continue and Not now.

### P1-03 SecureStore

Depends on: P0-07.

Android Keystore-backed `SecureStore` per [`architecture/security.md`](architecture/security.md). On the JVM unit test, use a fake. Credential screen S04 writes the fake in the unit test and the real store on device.

Acceptance: round-trip put/get/delete. Release build does not read BuildConfig credentials (unit test the selector function).

Tests: `CredentialSelectorTest` and a Robolectric round-trip if Keystore is available; otherwise the fake plus a manual checklist item.

### P1-04 Auth screens S04–S07 and S23

Depends on: P1-02, P1-03, P0-15.

Wire the screens to `TelegramClient`. QR encoder is a local library with an MIT, BSD, or Apache-2.0 license, recorded in the PR. No network QR.

Acceptance: mock phone, code, password, and QR states match UF-03. Flood wait disables the button. Registration error has no sign-up field.

Tests: ViewModel tests for each error row using the mock.

### P1-05 Import chats

Depends on: P1-04, P0-09.

S08 and `setImportedChats`. Scan uses `searchChatAudio` pages of 100 under `supervisorScope`. One failure does not cancel the other chats.

Acceptance: unchecking a chat removes its copies on the next sync. Skip writes an empty set.

Tests: repository test with the mock client and an in-memory database.

### P1-06 Ingest metadata

Depends on: P1-05, P0-08.

Implement ALG-02 and call it from ingest.

Acceptance: the algorithm’s test table passes, including rows 6, 7, and 10.

Tests: `TelegramMetadataTest`.

### P1-07 Local MediaStore

Depends on: P0-09.

`:android:local` scans `IS_MUSIC`, respects `minDurationMs`, debounces the observer by 2 seconds, stores the generation.

Acceptance: a Robolectric provider with two rows inserts two copies and a second sync does not duplicate them. A short file under 30 seconds is skipped.

Tests: that scanner test.

### P1-08 SAF and TagReader

Depends on: P1-07.

Persistable tree permission, walk, remove root revokes and deletes those copies. `TagReader` uses `MediaMetadataRetriever` only.

Acceptance: ADR-0010. A fixture file inserted through the scanner path produces title and duration.

Tests: walker test on a temporary folder. Retriever test on a tiny generated WAV if the retriever returns empty for WAV, accept duration from the scanner and title from the file name, and document that in the test.

### P1-09 Library merge

Depends on: P1-06, P1-08.

Implement ALG-03.

Acceptance: the merge test table passes. Re-ingest does not duplicate `CopyId`s.

Tests: `LibraryMergeTest`.

### P1-10 Duplicate engine

Depends on: P0-08.

Implement ALG-01, including xxHash64 and the test table.

Acceptance: hide, pin, forbidden pair, and the empty-hash vector pass. L4 is absent.

Tests: `DuplicateEngineTest`.

### P1-11 Wire dedup into the repository

Depends on: P1-09, P1-10.

After sync, `rebuild` runs on `Default` and clusters are persisted. `songs()` honors `HideMode`.

Acceptance: two imports of the same `remoteUniqueId` return one row when hide is on and two when it is off.

Tests: repository test.

### P1-12 Library UI

Depends on: P1-11, P1-01.

S09, S10, S11, S12, S25. Paging limit 100. Source chips persist. Pull to refresh calls `syncAll`.

Acceptance: screen specs’ actions. Empty states use UF-14 copy.

Tests: ViewModel test for the filter. Compose test that a row click emits the expected `PlayRequest`. Robolectric, not a browser.

### P1-13 Search

Depends on: P1-12, P0-10.

S13 uses ALG-09 on the FTS or LIKE candidate list, then `applyHide` if the toggle is on.

Acceptance: "daft lucky" style AND test passes on the rank function. The screen debounces 300 ms.

Tests: rank tests for the rest of the ALG-09 table. ViewModel debounce test with a virtual clock.

### P1-14 Queue manager

Depends on: P0-08.

Implement ALG-05 and `SkipBudget`.

Acceptance: the queue test table passes, including the seeded shuffle.

Tests: `QueueManagerTest`.

### P1-15 Player service for local files

Depends on: P1-14, P0-06.

`NavaPlaybackService` plays a local `CopyId` through ExoPlayer. `PlayerController` is the API. Notification has previous, play/pause, next. Audio focus and headset unplug follow UF-07.

Acceptance: a Robolectric or instrumentation test prepares a WAV from assets and reaches `isPlaying` with a fake audio renderer if the full decoder is unavailable. Where Robolectric cannot render audio, test the controller’s state machine with a fake player and keep one instrumentation test source-compatible. Do not skip the fake-player test.

Tests: `PlayerControllerTest` with a fake ExoPlayer wrapper.

### P1-16 TdlibDataSource

Depends on: P1-15, P0-13.

URI `nava://tg/{accountId}/{copyId}`. Read TDLib’s growing file. Timeout 8 seconds. MP4 tail fallback per ADR-0005. This ticket may use a fake file that grows.

Acceptance: a test reader serves bytes, the data source returns them, a stall past 8 seconds yields `SourceTimeout`.

Tests: `TdlibDataSourceTest` on the JVM by extracting the wait logic if ExoPlayer’s data source needs Android. The wait helper is commonMain.

### P1-17 Playback UI

Depends on: P1-15, P1-12.

Mini player, S14, S15. No lyrics button, no sleep button.

Acceptance: screen specs. Previous at 4 seconds seeks to 0 (ViewModel or controller test).

Tests: Compose test for the mini player toggle. Queue sheet move calls `move`.

### P1-18 Favorites

Depends on: P1-12.

Heart and S17.

Acceptance: hearting a clustered row fills every member. Logout of telegram removes only telegram favorites. The repository test performs the wipe function on the database without UI.

Tests: `FavoritesTest`.

### P1-19 Resume

Depends on: P1-15, P1-14.

Persist the snapshot, debounce 500 ms, restore paused.

Acceptance: ALG-05 resume rows, including the near-the-end advance.

Tests: a store round-trip through Room.

### P1-20 Gapless toggle

Depends on: P1-15.

When gapless is on, the service asks the player to set the next item. The unit test uses the fake player and asserts `setNext` was called with the next copy id. Repeat One does not set a different next item.

Tests: that assertion.

### P1-21 Hide toggle and version sheet

Depends on: P1-11, P1-12.

Banner, switch, badge, S24.

Acceptance: UF-10 MVP rows. The sheet calls `setManualPreferred` and does not call `play`.

Tests: ViewModel test.

### P1-22 Theme

Depends on: P1-01.

Tokens, three presets, mode, dynamic color hook, S19, contrast tests.

Acceptance: [`ui/design-system.md`](ui/design-system.md) contrast table passes. Below API 31 the switch is not composed (test with a `sdk` parameter on the screen state).

Tests: `ContrastTest`. Compose test for AMOLED forcing surface to black.

### P1-23 Persian and RTL

Depends on: P1-12, P1-22.

Move every hard-coded string from the Phase 1 screens into the catalog. Add `values-fa`. Language setting.

Acceptance: no `Text("...")` in feature modules except previews. A search of the source is the review check.

Tests: Roborazzi or Compose test that S09 in RTL places the overflow at the end edge. If Roborazzi is too heavy for this ticket, a semantics test that the locale is `fa` when the setting says Persian, and P1-24 takes the screenshots.

### P1-24 Screenshots, cache screen, logout

Depends on: P1-17, P1-21, P1-23.

S20 cache summary. S21 and S22. Logout order in a `LogoutUseCase` that is unit-tested with fakes: client logout, directory delete, row delete, cluster rebuild. Roborazzi shots of S09 and S14 in light, dark, LTR, and RTL.

Acceptance: UF-03 wipe steps are a numbered test. About shows the credit sentence. Clear cache calls `evict` with budget 0 and the protected set. Scheduler tests are P1-25, not this ticket.

Tests: `LogoutUseCaseTest` and `CacheLedgerTest`.

### P1-25 Download scheduler tests

Depends on: P0-08.

Can be done any time after P0-08 and should land before P1-16. Implement ALG-04 and its table. Playback wiring calls `setPlaybackPlan`.

Acceptance: lane test 1 and backoff test pass.

Tests: `DownloadSchedulerTest`.

If P1-16 merges first, this ticket is still required before the phase is declared done.

## Not in these tickets

Do not add, even behind a button: custom playlists, lyrics screen, sleep timer, equalizer, widgets, Android Auto, Cast, Firebase, inline bots, tag editing, Chromaprint, voice notes, multi-account UI, share card, Home, genres, folder browser beyond the SAF list, AI playlists.

The SAF list on S21 is in P1-24. A folder tree browser is not.

## Human checklist after Phase 1

The owner, on the POCO, with a real `api_id` that never enters git:

- Sign in with phone and, if the account has it, 2FA.
- Import a chat with more than a few songs, including an Opus or FLAC file.
- Play it with the screen off and from the lock screen.
- Add a local copy of the same recording and turn on hide duplicates.
- Switch the language to Persian and open Library, Search, and Now Playing.
- Log out and confirm the local songs remain and the Telegram rows are gone.

Agents do not check these boxes.
