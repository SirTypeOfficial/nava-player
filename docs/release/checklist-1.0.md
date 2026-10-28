# 1.0 release checklist

Status of every 1.0.0 gate in `docs/ROADMAP.md`. A release candidate is tagged only when every row is **Done**. Update this file in the same PR that changes a row.

Last updated: 2026-10-28 (rules and release docs).

## Automated (run on every PR)

Operator gate, from the repository root:

```
.\gradlew.bat testAndroidHostTest testDebugUnitTest :android:app:testFossDebugUnitTest :android:app:testGmsDebugUnitTest :android:app:assembleFossDebug :android:app:assembleGmsDebug :android:app:lintFossDebug :android:player:lintDebug :android:telegram:lintDebug :android:app:verifyFossGoogleFree --console=plain
```

| 1.0 gate | Check | Status |
|---|---|---|
| Every user-visible string in English and Persian | `StringParityTest` | Done |
| WCAG AA contrast for built-in themes | `ContrastTest` (light, dark, AMOLED, presets, default accent) | Done; dynamic color and artwork tints are outside the test |
| No secrets, keystores, `local.properties` or `.so` in the repository | `RepositoryHygieneTest` (git-tracked files) | Done |
| `foss` is Google-free | `:android:app:verifyFossGoogleFree` (in `check`) and `FossManifestTest` | Done |
| Store listing text in English and Persian | `StoreMetadataTest` over `fastlane/metadata/android/` | Done (text only) |
| Lint has no errors in app, player and Telegram modules | `lintFossDebug`, `:android:player:lintDebug`, `:android:telegram:lintDebug` | Done |

## Needs a device or the owner

| 1.0 gate | How to check | Status |
|---|---|---|
| Cold start under 1.5 s on a mid-range arm64 device (release build) | Macrobenchmark in `:android:baselineprofile`; see `docs/performance/baseline-profile.md`. Generate the device baseline profile first. | Open: needs a device |
| 10k-track first scan under 60 s, incremental under 3 s | Timed scan on the same device class with a 10k-track library | Open: needs a device |
| No ANR and no StrictMode violation on main paths | Debug build logs StrictMode (`NavaApplication`); walk launch, permission, scan, play, pause, seek, queue, settings and read logcat | Open: needs a device |
| Crash-free sessions at least 99.5% on `gms` | Opt-in Crashlytics data after a beta | Open: needs a beta with users |
| Every control has a TalkBack label | Code audit done (`docs/accessibility.md`); device pass with TalkBack and font scale 200% | Open: device pass |
| RTL / Persian device pass | Persian locale walk-through on a device | Open: device pass |
| Signed Android App Bundle for Play App Signing | `bundleGmsRelease -Pnava.allAbis` with the upload key outside the repository (`docs/RELEASING.md`) | Open: build when the owner asks |
| Privacy policy published and linked from the store listing | `docs/PRIVACY.md` is shown in Settings > About; publish the URL and add it to the Play listing | Open: store listing |
| Store listing assets | Icon 512, feature graphic 1024x500, phone screenshots in English and Persian (`docs/release/store-listing.md`) | Open: assets |
| F-Droid | Draft recipe in `docs/release/fdroid.md`; TDLib must build from source | Open: not submitted |
| Music already downloaded by Telegram is linked and played locally, once | Device that already has downloads from official Telegram or a listed fork (Web build, Plus, Telegram X, Nekogram). One library entry. Spec: `docs/specs/telegram-downloads-reuse.md` | Open: needs a device |
| Release build contains the build-time Telegram keys | Release assembled with `~/.nava-keys/telegram.properties` present. Values are not printed. The credential step is skipped; the screen stays an advanced override | Open: owner build |
| Signed with the upload key | `apksigner verify --print-certs` on the release APK or AAB matches the certificate of `~/.nava-keys/nava-release.jks`. The same key signs every update. Losing it blocks updates | Open: when the owner cuts a release |

## Not 1.0 gates, still open

- 0.7.0: dark-first layout and bold type; device-generated baseline profile.
- Telegram end-to-end on a real account (needs the owner's `api_id` / `api_hash` at runtime).