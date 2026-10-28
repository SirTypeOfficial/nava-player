# Store listing

Listing text for F-Droid and other stores. This is not a published listing. Graphics are still missing.

## Where the text lives

Fastlane / F-Droid (triple-t) layout, at the repository root:

```text
fastlane/metadata/android/en-US/
  title.txt
  short_description.txt
  full_description.txt
  changelogs/<versionCode>.txt
fastlane/metadata/android/fa-IR/
  (the same files, in Persian)
```

`versionCode` is the literal in `android/app/build.gradle.kts`. It is 5, and `versionName` is 0.5.0, so the changelog file is `changelogs/5.txt`. That file summarizes the 0.5.0 changelog entry. Both locales must keep the same set of files.

Plain text. No HTML.

| File | Limit (Unicode code points) |
|---|---|
| `title.txt` | 30 |
| `short_description.txt` | 80 |
| `full_description.txt` | 4000 |
| `changelogs/<versionCode>.txt` | 500 |

`StoreMetadataTest` checks both locales, these limits, a non-blank body, a changelog for the current `versionCode`, and that nothing under `fastlane/` contains GramMusic.

## How F-Droid picks this up

F-Droid reads the triple-t / fastlane tree from the source commit at `fastlane/metadata/android/<locale>/`. `title.txt`, `short_description.txt`, and `full_description.txt` become the listing. `changelogs/<versionCode>.txt` is the text for that version code. The same pass collects `images/` when those files exist. The draft recipe in [fdroid.md](fdroid.md) does not copy this text into the yml, so these files stay the source. Nothing has been submitted to fdroiddata.

## Missing assets

No `images/` directory yet. Do not add a README there.

| Asset | Size | Path |
|---|---|---|
| Icon | 512×512 | `fastlane/metadata/android/<locale>/images/icon.png` |
| Feature graphic | 1024×500 | `fastlane/metadata/android/<locale>/images/featureGraphic.png` |
| Phone screenshots (English) | phone | `fastlane/metadata/android/en-US/images/phoneScreenshots/` |
| Phone screenshots (Persian) | phone | `fastlane/metadata/android/fa-IR/images/phoneScreenshots/` |

## Privacy policy

The store listing uses the same URL as the app:

`https://github.com/SirTypeOfficial/nava-player/blob/master/docs/PRIVACY.md`

That string is `PrivacyPolicy.URL` in `android/app/src/main/kotlin/io/github/sirtypeofficial/nava/ui/settings/PrivacyPolicy.kt`.
