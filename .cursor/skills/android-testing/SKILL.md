---
name: android-testing
description: Nava testing strategy - commonTest/JUnit unit tests, Turbine for Flows, coroutine test dispatchers, Robolectric JVM UI tests, Roborazzi screenshot tests (themes, RTL, font scale), Media3 test utils, and coverage gates. Use when writing or fixing tests, adding a feature (tests are part of done), or verifying UI without a device.
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
  inspired-by: android/skills testing-setup (Apache-2.0), skydoves/android-testing-skills (Apache-2.0), chrisbanes/skills compose-ui-testing-patterns (Apache-2.0)
---

# Testing (verify by tests, not by looking)

## Pyramid
1. `commonTest` (kotlin.test + kotlinx-coroutines-test + Turbine): domain algorithms (dedup, normalization, queue builder, sorting, search ranking), use cases, ViewModels with fakes. Fastest; most tests live here.
2. Android JVM tests (`src/androidUnitTest` or `test/`) with Robolectric 4.17+: Room DAOs, DataStore, Media3 `TestExoPlayerBuilder`, Compose UI tests via `createComposeRule()`.
3. Roborazzi screenshot tests (JVM, Robolectric native graphics `@GraphicsMode(NATIVE)`): every screen x {light, dark, AMOLED} x {en, fa(RTL)} x fontScale {1, 2}.
4. Instrumented tests only for things JVM cannot cover (MediaStore scan, real service binding) - run on Gradle Managed Devices in CI, not by an agent driving an emulator.

## Rules
- Fakes over mocks (`FakeTrackRepository`, `FakeTdClient`, `FakePlayerController`); MockK only for final 3rd-party classes.
- Coroutines: `runTest { }` + inject `StandardTestDispatcher(testScheduler)`; `Dispatchers.setMain` via a `MainDispatcherRule`.
- Flows: `flow.test { assertEquals(x, awaitItem()); cancelAndIgnoreRemainingEvents() }`.
- Compose: find by `testTag` or semantics, not by text in a specific language. Tags in `object TestTags`.
- Screenshots: record with `./gradlew recordRoborazziDebug`, verify in CI with `verifyRoborazziDebug`; review diffs as images in the PR - do not open a browser.
- One behaviour per test, name `` `hides duplicates when toggle on`() ``.
- Bug fix = failing test first, then fix.

## Commands (use the narrowest)
- Single class: `./gradlew :shared:domain:jvmTest --tests "*DuplicateDetectorTest"` / `:app-android:testDebugUnitTest --tests "..."`.
- Module: `./gradlew :shared:data:allTests`.
- Merge gate (all modules, both debug flavors, lint on app, player, and telegram, `verifyFossGoogleFree`): the command in `AGENTS.md` section 9. Names such as `:app-android` and `:shared:domain` are aliases; use `docs/SKILLS.md`. On Windows run `.\gradlew.bat` as one command with `--console=plain`.
- Read the failing test's XML under `build/test-results`. Do not dump the full Gradle log into context.

## Done definition for a task
New/changed logic has tests; affected module tests green; screenshots updated if UI changed (commit the new PNGs under `src/test/snapshots`).

Deep reference (load only if needed): `android skills add testing-setup` (official), skydoves/android-testing-skills topic skills.
