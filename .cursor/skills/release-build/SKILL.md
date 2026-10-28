---
name: release-build
description: Signed Nava release from master - version bump, the merge quality gate, assembleGmsRelease with the upload key in ~/.nava-keys, arm64 by default, native library check, SHA-256, and an annotated tag with no GitHub Release. Use when cutting a release APK or AAB, bumping versionCode, or tagging.
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
---

# Release build

Standing rules: `AGENTS.md` sections 2, 6, 8, and 9. Signing and versioning detail: `docs/RELEASING.md`. Do not print keystore passwords, `api_hash`, or the contents of any file under `~/.nava-keys/`.

There is no public GitHub Release. The release artifact is a signed APK or AAB plus an annotated tag. Push the tag only when the owner asks.

## Before the release tasks

1. On `master` (or the release branch the owner named): bump `versionName` (SemVer) and `versionCode` (plus one, never down) in the app module. Mirror the scheme in `docs/RELEASING.md`.
2. Move the `CHANGELOG.md` `[Unreleased]` notes into a `## [X.Y.Z] - YYYY-MM-DD` section. Leave a fresh `[Unreleased]` heading. Update `docs/PROGRESS.md` and `docs/ROADMAP.md` in the same change.
3. Confirm the key files exist without printing them: `Test-Path ~/.nava-keys/keystore.properties` and `Test-Path ~/.nava-keys/telegram.properties`. The upload key is `~/.nava-keys/nava-release.jks`. Every update uses that same key. Losing it blocks updates. Gradle reads signing from `-Pnava.signingProperties`, else `NAVA_SIGNING_PROPERTIES`, else `~/.nava-keys/keystore.properties`. Telegram build keys come only from `telegram.properties` into `BuildConfig`. A release that should skip the credential screen needs that file present.
4. Run the merge gate from `AGENTS.md` section 9 and read `build/test-results` XML. Lint on app, player, and telegram must be 0 errors. `verifyFossGoogleFree` must pass.

On Windows each Gradle invocation is one command: `.\gradlew.bat <tasks> --console=plain`.

## Build

Sideload and test APKs are arm64-v8a by default. Do not pass `-Pnava.allAbis` for those.

```text
.\gradlew.bat :android:app:assembleGmsRelease --console=plain
```

Play App Bundle (all ABIs TDLib was built for, mapping upload only when the owner wants it):

```text
.\gradlew.bat :android:app:bundleGmsRelease -Pnava.allAbis -Pnava.crashlyticsMappingUpload --console=plain
```

FOSS, when that artifact is part of the same release:

```text
.\gradlew.bat :android:app:assembleFossRelease --console=plain
```

`gms` still ships Crashlytics off until the user opts in. `foss` must stay free of Firebase, Play, and ML Kit.

## Check the APK

Native library (a stub-only build is not a Telegram-capable release):

```text
jar tf android\app\build\outputs\apk\gms\release\app-gms-release.apk
```

Expect `lib/arm64-v8a/libtdjni.so`. With `-Pnava.allAbis`, also expect each ABI that was built.

File digest (the APK bytes, not a password):

```text
Get-FileHash -Algorithm SHA256 android\app\build\outputs\apk\gms\release\app-gms-release.apk
```

Signer is the upload key. `apksigner verify --print-certs` on that APK must match the certificate of `~/.nava-keys/nava-release.jks`. Do not print the store password. `keytool` prompts for it.

## Tag

Annotated tag only, after the owner agrees the bits are the release:

```text
git tag -a vX.Y.Z -m "vX.Y.Z"
```

Do not run `gh release create`. Do not `git push` unless the owner asks. Do not force-push. Do not `gh pr merge --delete-branch`.
