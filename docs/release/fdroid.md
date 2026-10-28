# F-Droid recipe (draft)

**Draft. Not submitted to fdroiddata. Not a published listing.**

Package id: `io.github.sirtypeofficial.nava`. The file in fdroiddata would be named `io.github.sirtypeofficial.nava.yml`. Listing text stays in `fastlane/metadata/android/` ([store-listing.md](store-listing.md)). Do not copy it into this yml.

The Gradle build is the repository root (`settings.gradle.kts` and `gradlew`). Do not set `subdir` to `android/app`. `gradle: foss` is `assembleFossRelease`. Current `versionCode` is 5 and `versionName` is 0.5.0. The `commit:` line stays unpinned until a tag is chosen.

`.so` files are not in git. TDLib 1.8.69 (`0e88653dcbf4e44c73cb655a05b58cd749a91169`, see `docs/TDLIB_VERSION.md`) has to be compiled during the build. Declare that checkout as an srclib and build it in `prebuild` with `tools/build-tdlib-android.sh`, then pass the output as `-Pnava.tdlibDir`. The script's own pin is that same commit. It expects NDK `23.2.8568313` and OpenSSL 3.3.2. Those prebuild lines have not been run on an F-Droid image.

Without `nava.tdlibDir` the app still compiles and Telegram is a stub (`TDLIB_AVAILABLE=false`). That stub must not be published as a Telegram-capable build.

```yaml
Categories:
  - Multimedia
License: GPL-3.0-or-later
SourceCode: https://github.com/SirTypeOfficial/nava-player
IssueTracker: https://github.com/SirTypeOfficial/nava-player/issues
RepoType: git
Repo: https://github.com/SirTypeOfficial/nava-player.git

Builds:
  - versionName: '0.5.0'
    versionCode: 5
    commit: UNPINNED
    gradle:
      - foss
    output: android/app/build/outputs/apk/foss/release/app-foss-release.apk
    srclibs:
      - tdlib@0e88653dcbf4e44c73cb655a05b58cd749a91169
    prebuild:
      # Draft only. Build official TDLib from source. Do not download or commit .so files.
      # tools/build-tdlib-android.sh <work-dir> <out-dir>
      # out-dir must then be nava.tdlibDir (gradleprops below).
      - bash tools/build-tdlib-android.sh $$tdlib$$ /tmp/nava-tdlib-out
    gradleprops:
      - nava.tdlibDir=/tmp/nava-tdlib-out

AutoUpdateMode: None
UpdateCheckMode: None
```

The matching srclib entry in fdroiddata (not in this repo) would point `Repo` at `https://github.com/tdlib/td`. The `@` revision on the Builds `srclibs` line is the pin.

`verifyFossGoogleFree` (see `android/app/build.gradle.kts`) fails the build if the foss release runtime classpath resolves Firebase, Play services, Play, or ML Kit. It is not a substitute for F-Droid's own scanner.
