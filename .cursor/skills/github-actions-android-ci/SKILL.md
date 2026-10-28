---
name: github-actions-android-ci
description: GitHub Actions CI for Nava (private repo, limited free minutes) - PR checks (lint, detekt/ktlint, unit + Roborazzi tests), debug APK artifact, TDLib native build job, release signing with secrets, caching and minute-saving. Use when creating or editing .github/workflows, when CI fails, or when producing an APK for the owner.
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
  inspired-by: android/skills (Apache-2.0), gradle/actions docs (MIT), openai/skills gh-fix-ci (Apache-2.0)
---

# GitHub Actions CI

Private repo → every minute counts. ubuntu-latest only (Windows/macOS runners cost 2x/10x). Pin actions by major version at least (checkout@v7, setup-java@v6, gradle/actions/setup-gradle@v6, upload-artifact@v7); prefer commit SHAs for third-party actions.

## Workflows
1. `ci.yml` (pull_request + push to main):
```yaml
concurrency: { group: ci-${{ github.ref }}, cancel-in-progress: true }
on:
  pull_request: { paths-ignore: ['docs/**', '**.md'] }
  push: { branches: [master], paths-ignore: ['docs/**', '**.md'] }
permissions: { contents: read }
jobs:
  check:
    runs-on: ubuntu-latest
    timeout-minutes: 30
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-java@v6
        with: { distribution: temurin, java-version: 21 }
      - uses: gradle/actions/setup-gradle@v6
        with: { cache-read-only: ${{ github.ref != 'refs/heads/master' }} }
      - run: ./gradlew --configuration-cache --no-daemon testAndroidHostTest testDebugUnitTest :android:app:testFossDebugUnitTest :android:app:testGmsDebugUnitTest :android:app:assembleFossDebug :android:app:assembleGmsDebug :android:app:lintFossDebug :android:player:lintDebug :android:telegram:lintDebug :android:app:verifyFossGoogleFree --console=plain
      - uses: actions/upload-artifact@v7
        if: always()
        with: { name: reports, path: '**/build/reports/**', retention-days: 5 }
      - uses: actions/upload-artifact@v7
        with: { name: nava-debug-apk, path: android/app/build/outputs/apk/**/debug/*.apk, retention-days: 7 }
```
2. `tdlib.yml` (workflow_dispatch + when `docs/TDLIB_VERSION.md` changes): checkout tdlib/td at pinned commit, build via `example/android` scripts with NDK, cache by commit (`actions/cache@v6` key `tdlib-<commit>-<ndk>`), upload `tdlib-android` artifact (jniLibs + Java sources). Never commit binaries.
3. `release.yml` (annotated tag `v*`, manual approval via `environment: release`): signing material comes from `~/.nava-keys` on the maintainer machine. A maintainer-approved CI job may decode a keystore secret into `$RUNNER_TEMP` only. Upload the APK or AAB as a workflow artifact. Do not publish a GitHub Release. Play upload only after the owner's explicit approval. Annotated tags only (`AGENTS.md` section 8).

## Secrets
- Do not write `api_id` or `api_hash` into `local.properties`. Build keys come only from `~/.nava-keys/telegram.properties` on a maintainer machine (skill `android-security-secrets`). CI unit tests use fakes and never see a real hash. Never echo secrets. Never pass signing or Telegram secrets to `pull_request` from forks.
- The merge gate is the Gradle command in `AGENTS.md` section 9 (unit tests, foss and gms debug, lint on app, player, and telegram, `verifyFossGoogleFree`). `assembleDebug` alone is not that gate. This repo's default branch is `master`. Agents do not push.
- `permissions:` least privilege per job.

## Fixing CI cheaply
- `gh run list -L 5`, then `gh run view <id> --log-failed | tail -n 80` - read only the failing step, not the full log.
- Reproduce locally with the exact single Gradle task that failed.
- Flaky screenshot diff → inspect the diff PNG artifact; re-record only if the change is intended.

## Getting an APK to the owner
Download the `nava-debug-apk` artifact into a folder on `D:\Dev\` and hand over the file path. Sending it anywhere needs the owner's approval. There is no public GitHub Release.
