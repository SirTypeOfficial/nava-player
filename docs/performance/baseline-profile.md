# Baseline profile

Release builds install a baseline profile on first run through `androidx.profileinstaller` 1.4.1 (both `foss` and `gms`). The profile rules live in the APK. Android 7 through 13 compile them locally; newer releases still use the shipped profile when Play has not delivered one.

Versions: Baseline Profile Gradle plugin `androidx.baselineprofile` 1.5.0 (AGP 9 support landed in 1.5.0-alpha01), Macrobenchmark `androidx.benchmark:benchmark-macro-junit4` 1.5.0. The generator module is `:android:baselineprofile`. It targets `:android:app` and uses the same `distribution` flavors.

`automaticGenerationDuringBuild` is false and `saveInSrc` is true. `assembleFossDebug`, `assembleGmsDebug`, and unit tests do not start a device and do not run the generator. The plugin adds `nonMinifiedRelease` (profile generation, R8 off so names stay stable) and `benchmarkRelease` (startup measurement, R8 on, debug signing). Those variants build only when their tasks run.

## What is committed

- `android/app/src/main/baseline-prof.txt` is a hand-written seed (Application, Activity, Home, Library songs, folder browse, Now Playing, Koin modules). It is in every release until a generated file is added. The operator regenerates it on an emulator with the tasks below; do not replace the seed with an empty file.
- A device run writes `android/app/src/<variant>/generated/baselineProfiles/` (`baseline-prof.txt` and `startup-prof.txt`). Commit those files. Variant names are `fossRelease` and `gmsRelease`. The seed stays; AGP merges it with the generated rules.
- Do not commit device output from `build/`.

The generator sets `includeInStartupProfile = true`, so the startup profile (dex layout for cold start) is produced with the baseline profile.

## Generate on a device or emulator

API 28 or newer. One device connected (`adb devices`). The UI labels are matched in English and Persian. Granting notification or media permission is not required; an empty library still completes.

```text
.\gradlew.bat :android:app:generateFossReleaseBaselineProfile --console=plain
```

The same journey for the `gms` flavor:

```text
.\gradlew.bat :android:app:generateGmsReleaseBaselineProfile --console=plain
```

The journey is cold start, wait for Home, scroll the shelves, open Library and the Songs tab and scroll, open Search, and open Now Playing only when the mini player is on screen.

## Startup benchmark

Compares `CompilationMode.None` with `CompilationMode.Partial` that requires the baseline profile (`StartupTimingMetric`, cold start, 5 iterations). The `benchmarkRelease` APK includes the seed, so `BaselineProfileMode.Require` can pass before a generated profile exists.

```text
.\gradlew.bat :android:baselineprofile:connectedFossBenchmarkReleaseAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.sirtypeofficial.nava.baselineprofile.StartupBenchmarks --console=plain
```

Results are printed by the benchmark and written under that module's `build/outputs`. A locked physical device is the number to compare. Emulators and unlocked phones are allowed (`androidx.benchmark.suppressErrors=EMULATOR,UNLOCKED`) so generation is not blocked; do not treat those runs as the 1.0 budget.

## Compile check without a device

```text
.\gradlew.bat :android:app:assembleFossDebug :android:app:assembleGmsDebug :android:app:testFossDebugUnitTest :android:baselineprofile:assembleFossNonMinifiedRelease --console=plain
```
