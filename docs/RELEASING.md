# Releasing Nava

This document covers signing, building, and versioning. It contains no secrets.

## Signing

Nava uses **Play App Signing**. The key in this repo's release config is the **upload key**. Google holds the app signing key that devices see. The app signing key never leaves Google. Every update is signed with this same upload key. Losing it blocks updates. Do not rotate it as part of a normal release. Skill `release-build`. There is no public GitHub Release; ship an annotated tag only.

| Item | Value |
|---|---|
| Upload keystore | `~/.nava-keys/nava-release.jks` (outside the repo) |
| Properties | `~/.nava-keys/keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) |
| Algorithm | RSA 4096, SHA-256 with RSA |
| Validity | 30 years or more |
| Backup | an offline copy outside the repo and outside cloud sync (the maintainer keeps one on a second drive). Keep another copy on removable media. |

Gradle reads the signing config only from outside the repository, in this order:

1. Gradle property `nava.signingProperties=<path to keystore.properties>`
2. Environment variable `NAVA_SIGNING_PROPERTIES=<path>`
3. `~/.nava-keys/keystore.properties`

If none exists, release builds are left unsigned and the build still succeeds. Never commit `*.jks`, `*.keystore`, `keystore.properties`, `local.properties`, or `google-services.json`. `.gitignore` covers all of them.

Print the upload certificate fingerprint without revealing the password. `keytool` prompts for the password:

```
keytool -list -v -keystore ~/.nava-keys/nava-release.jks -alias <alias>
```

## Flavors

| Flavor | Store | Contents |
|---|---|---|
| `foss` | F-Droid, GitHub, sideload | No Google services, no Firebase, no proprietary blobs |
| `gms` | Google Play and other stores | Same app plus Firebase Crashlytics, opt-in only. No Analytics. |

## Firebase Crashlytics (gms only)

Firebase project: `nava-music-player` ("Nava Player"). `google-services.json` is **never committed**. It stays on the release machine (`~/.nava-keys/google-services.json`, with an offline backup next to the upload key backup).

The convention plugin `build-logic/src/main/kotlin/nava.android.firebase.gradle.kts` wires it at configuration time:

1. It looks for the file at the Gradle property `nava.googleServices=<path>`, then the environment variable `NAVA_GOOGLE_SERVICES=<path>`, then `~/.nava-keys/google-services.json`.
2. When found, it copies the file into `android/app/src/gms/google-services.json`, which is gitignored. The copy is skipped if the contents already match.
3. Only when that file exists does it apply `com.google.gms.google-services` and `com.google.firebase.crashlytics`. Foss variants are set to `MissingGoogleServicesStrategy.IGNORE`, so they never need the file.
4. It sets `BuildConfig.FIREBASE_CONFIGURED`: `false` for `foss` always, and `true` for `gms` only when the file was present.

Without the file (CI, F-Droid, contributors), every variant still builds. The `gms` app then runs with a no-op reporter and hides the Privacy switch. Pass `-Pnava.firebase=false` to skip Firebase wiring entirely.

Mapping-file upload needs network access to Google, so it is off by default. Enable it for store builds with `-Pnava.crashlyticsMappingUpload`. Otherwise, upload `mapping.txt` manually in the Firebase console so stack traces from R8 builds are readable.

**Consent.** Crashlytics collection is **off by default**:

- The `gms` manifest sets `firebase_crashlytics_collection_enabled=false`, so nothing is collected before the user decides.
- The user opts in under **Settings > Privacy > Send crash reports**. The choice is stored in DataStore (`crash_reports_enabled`, default `false`) and applied at startup with `setCrashlyticsCollectionEnabled`.
- Turning it off also deletes unsent reports.
- Analytics is not included, and the manifest deactivates analytics collection and advertising-ID collection.

**Non-fatal errors.** Scan, player and Telegram (TDLib) errors are recorded through the `CrashReporter` interface only when the user has opted in. Reports carry the error type, the stack trace and an area key. They never include messages, file paths, titles, phone numbers or chat ids. The `foss` flavor binds `NoopCrashReporter`.

## Builds

```
# Play Store / other stores (AAB, all ABIs, Crashlytics mapping upload)
./gradlew :android:app:bundleGmsRelease -Pnava.allAbis -Pnava.crashlyticsMappingUpload

# FOSS AAB or APK
./gradlew :android:app:bundleFossRelease -Pnava.allAbis
./gradlew :android:app:assembleFossRelease            # arm64-v8a only, for sideload tests
```

App bundles must include every ABI that TDLib is built for. Pass `-Pnava.allAbis` so the arm64-only default for sideloaded APKs is lifted. Play then serves per-ABI splits.

## TDLib

Release and debug builds that should sign in to Telegram need the native library. Set `NAVA_TDLIB_DIR` (or `-Pnava.tdlibDir`) to the directory produced by `tools/build-tdlib-android.sh`. The default lookup is `<repo>/../nava-artifacts/tdlib`. See [TDLIB_VERSION.md](TDLIB_VERSION.md).

Without that directory the app still builds. `TDLIB_AVAILABLE` is false and Settings shows that Telegram support is not included in this build. F-Droid and CI use that stub unless the recipe builds TDLib first.

TDLib is Boost-licensed and built with OpenSSL (Apache-2.0). It belongs in the `foss` flavor as well as `gms`. Do not commit `libtdjni.so`, `TdApi.java`, or `Client.java`.

Before shipping a release APK or AAB, confirm the native library is inside it:

```text
jar tf android/app/build/outputs/apk/foss/release/app-foss-release.apk | findstr libtdjni
```

Expect `lib/arm64-v8a/libtdjni.so` (and `lib/x86_64/libtdjni.so` when that ABI was built and `-Pnava.allAbis` was set). A release build that only has the stub must not be published as a Telegram-capable build.

## Versioning

- `versionName` follows SemVer `MAJOR.MINOR.PATCH`. 0.x versions are pre-1.0 milestones.
- `versionCode` increases by one for every build uploaded to any store and never goes down. Mirror each tag: v0.3.0 is code 3. From 1.0 on, use `MAJOR*10000 + MINOR*100 + PATCH`.
- Every release gets an annotated git tag `vX.Y.Z` and a `CHANGELOG.md` section (Keep a Changelog).
- Store listings are not published until the 1.0 "sellable" criteria in `docs/ROADMAP.md` are met.

## F-Droid (foss)

- F-Droid builds from source and signs with its own key unless reproducible builds are set up. To keep our signature, the `foss` build must be reproducible. That means a pinned toolchain, no timestamps in resources, and TDLib built from the pinned commit with `tools/build-tdlib-android.sh`.
- The `foss` flavor must not pull in Google Play Services, Firebase, or other non-free dependencies. `FossManifestTest` checks the manifest.
- TDLib native libraries are built from source (see `docs/TDLIB_VERSION.md`). F-Droid's recipe must call the same script rather than download prebuilt `.so` files.
- Telegram `api_id` and `api_hash` come from `~/.nava-keys/telegram.properties` (`TELEGRAM_API_ID`, `TELEGRAM_API_HASH`; override the path with `-Pnava.telegramProperties=<path>` or `NAVA_TELEGRAM_PROPERTIES`). The file is outside the repository and is never committed or printed. Without it the build still succeeds and the user enters keys at runtime. F-Droid builds do not have the file.

## Checklist

1. Make sure `CHANGELOG.md`, `docs/PROGRESS.md`, and the `versionCode`/`versionName` bump are on the release branch.
2. Run all unit tests and `assembleFossRelease`. Smoke-test on a device: first launch, permission, scan, playback, and Telegram login.
3. Build `bundleGmsRelease -Pnava.allAbis -Pnava.crashlyticsMappingUpload` (with `google-services.json` in place) and `bundleFossRelease -Pnava.allAbis`.
4. Verify signatures with `apksigner verify --print-certs` or `jarsigner -verify` for AABs.
5. Merge the PR, then tag `vX.Y.Z` (annotated) and push the tag.
