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
  push: { branches: [main], paths-ignore: ['docs/**', '**.md'] }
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
        with: { cache-read-only: ${{ github.ref != 'refs/heads/main' }} }
      - run: ./gradlew --configuration-cache --no-daemon lint testDebugUnitTest allTests verifyRoborazziDebug assembleDebug
      - uses: actions/upload-artifact@v7
        if: always()
        with: { name: reports, path: '**/build/reports/**', retention-days: 5 }
      - uses: actions/upload-artifact@v7
        with: { name: nava-debug-apk, path: app-android/build/outputs/apk/debug/*.apk, retention-days: 7 }
```
2. `tdlib.yml` (workflow_dispatch + when `docs/TDLIB_VERSION.md` changes): checkout tdlib/td at pinned commit, build via `example/android` scripts with NDK, cache by commit (`actions/cache@v6` key `tdlib-<commit>-<ndk>`), upload `tdlib-android` artifact (jniLibs + Java sources). Never commit binaries.
3. `release.yml` (tag `v*`, manual approval via `environment: release`): decode keystore from `secrets.NAVA_KEYSTORE_B64` to `$RUNNER_TEMP`, sign, upload APK/AAB as artifact. Publishing to GitHub Releases / Play only after owner's explicit approval.

## Secrets
- `TELEGRAM_API_ID`, `TELEGRAM_API_HASH`, `NAVA_KEYSTORE_B64`, `NAVA_KEYSTORE_PASSWORD`, `NAVA_KEY_ALIAS`, `NAVA_KEY_PASSWORD` - created by the owner in repo Settings → Secrets. Workflows write them into `local.properties` at runtime; never `echo` them; never pass to `pull_request` from forks.
- `permissions:` least privilege per job.

## Fixing CI cheaply
- `gh run list -L 5`, then `gh run view <id> --log-failed | tail -n 80` - read only the failing step, not the full log.
- Reproduce locally with the exact single Gradle task that failed.
- Flaky screenshot diff → inspect the diff PNG artifact; re-record only if the change is intended.

## Getting an APK to the owner
Download the `nava-debug-apk` artifact (`gh run download <id> -n nava-debug-apk -D D:\dev\out`) and hand over the file path; sending it anywhere needs the owner's approval.
