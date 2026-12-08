# Roadmap to 1.0

Versioned milestones for Nava (`io.github.sirtypeofficial.nava`). Status is **Done**, **In progress**, **Next**, or **Later**.

`docs/PLAN.md` section 10 remains the original phase sketch. This file is the version plan. SemVer and store rules are in `docs/RELEASING.md`.

Feature specs for work that is not finished live in `docs/features/`. There is no `docs/tickets/` folder. Older contracts in `docs/user-flows/`, `docs/screens/`, and `docs/algorithms/` stay in force where a spec does not say otherwise.

## Status

| Version | Milestone | Status |
|---|---|---|
| 0.1.0 | Foundation | Done |
| 0.2.0 | Library polish and dedup | Done |
| 0.3.0 | Themes | Done |
| 0.3.x | Startup, scan, Crashlytics, releasing | Done (shipped in 0.4.0) |
| 0.4.0 | Telegram (official TDLib, Java/JNI) | Done |
| 0.5.0 | Queue and playback | Done |
| 0.6.0 | Playlists | Done (shipped in 0.4.0). Test APK planned from master |
| 0.7.0 | Premium UI | Done |
| 0.8.0 | Octave-style redesign, folders & themes | Done |
| 0.8.1 | Library scan, Telegram files, Home and polish | Done |
| 0.8.5 | Folders, playback sync, Next up, debug log | Done |
| 0.9.0 | Design system and hardening | Done |
| 1.0.0 | Sellable | Later |

## 0.1.0 — Foundation — Done

Released 2026-10-27.

- Room schema v1, library repository, Koin graph, MediaStore scanner, runtime audio permission.
- Queue (shuffle, repeat off/all/one, move, remove, jump) and a Media3 playback service with a media notification.
- Material 3 Ink light and dark theme. Library (Songs, Albums, Artists), album and artist screens, mini player, Now Playing, queue sheet.
- English and Persian (RTL). `foss` and `gms` flavors, minSdk 26, backup rules that exclude TDLib and secure storage.
- Debug-only Telegram credential prefill. Release builds carry no credentials.
- Module graph: shared model, database, settings, dedup, library, player API, local, telegram API, design system; android player, local, and app.
- TDLib pin recorded as 1.8.69.

## 0.2.0 — Library polish and dedup — Done

Released 2026-10-27.

- Album art from MediaStore (Coil 3) with a placeholder.
- Search over songs, albums, and artists, including Persian/Arabic folding. Prefix matches rank first.
- Duplicate levels L1–L3 and a preferred copy per group. Persisted Hide duplicates switch.
- Release build: R8, arm64-v8a by default, signing key outside the repository.
- Database schema v2 with a migration that keeps existing data.

## 0.3.0 — Themes — Done

Released 2026-10-27.

- Light, dark, and system modes, AMOLED pure black, preset palettes, and an accent picker. Applied immediately and stored in DataStore.
- Material You dynamic color on Android 12 and later.
- Optional Now Playing colors from album art.
- Appearance section in Settings, in English and Persian.
- Local scans compute the fast content hash so level 2 duplicate detection runs for local files.

## 0.3.x — Done

Shipped as part of the 0.4.0 tag.

- Startup ANR fix: MediaStore scan and hashing run off the main thread. Overlapping scans are serialized into one follow-up.
- Incremental scan: unchanged files keep their hash. On Android 11+ an unchanged MediaStore generation skips the scan. Metadata batches of 500, hash batches of 100, dedup once at the end. Library progress line (`Scanning x / y`), English and Persian. StrictMode logging in debuggable builds.
- Opt-in Crashlytics on `gms` only. Off by default. `foss` has no Firebase. See `docs/features/crash-reporting.md` and `docs/RELEASING.md`.
- Sanitized non-fatal reports for scan and playback (type and stack only).
- `docs/RELEASING.md`: upload key, signing lookup, Firebase setup, bundles, versioning.

## 0.4.0 — Telegram — Done

Official TDLib **1.8.69** through the Java/JNI API (`org.drinkless.tdlib.TdApi`, `libtdjni.so`). Released 2026-10-28 (tag only, no binaries published). Native build: arm64-v8a, reproducible with `tools/build-tdlib-android.sh`. Spec: `docs/features/telegram.md`.

- `api_id` and `api_hash` entered at runtime and stored encrypted. They are never committed.
- On master in `[Unreleased]`: build-time keys from `~/.nava-keys/telegram.properties` (`TELEGRAM_API_ID`, `TELEGRAM_API_HASH`) go into `BuildConfig` for debug and release. Sign-in starts at the phone number. The credential screen stays as an advanced override. Without the file the build still succeeds. Release builds do not read `local.properties` or the environment for these keys. See `docs/architecture/security.md`.
- Phone, code, and 2FA login.
- Chat and channel picker. Audio message listing.
- `TdlibDataSource` streaming via `downloadFile` with priority and offset.
- Library merge with local tracks. L1 dedup by Telegram file unique id.
- Core rule: reuse music the official Telegram apps already saved. Do not download a track again when a local copy exists. Match on size and name (or size, duration, and title), play the local file, and label it Telegram (downloaded). Spec: `docs/specs/telegram-downloads-reuse.md`.

The `td_json` plus generated-Kotlin path stays in ADR-0002 as history and as the recorded option for a later iOS client. It is not the Android 0.4 implementation. `docs/PLAN.md` section 2 has the decision note.

## 0.5.0 — Queue and playback — Done

Released 2026-10-28.

The 0.1.0 queue (play, shuffle, repeat, move, remove, jump) is Done. Queue context, the playlists data layer and the playlists UI shipped in the 0.4.0 tag. Spec: `docs/features/queue-context.md`.

- Done: next-up rules (same list, same album, same folder, file name, whole library).
- Done: play next and add to queue.
- Done: songs sort options.
- Done: resume the last queue, restored paused.
- Done: gapless playback (one Media3 playlist). Crossfade off leaves that playlist as it is.
- Done: crossfade off, or 1–12 seconds (default off). Equal-power volume ramp on the one player. The same album title skips the fade.
- Done: ReplayGain from local tags (`REPLAYGAIN_TRACK_GAIN`, `REPLAYGAIN_ALBUM_GAIN`, and peaks). Loudness for a file with no tag is measured on the first play (BS.1770) and applied from `loudness.txt` on the next play.
- Done: sleep timer in the playback service. Presets 5/10/15/30/45/60/90, a custom minute count, or the end of the current track. Optional fade over the last 30 seconds. Extend by 5 minutes or cancel. Spec: `docs/features/sleep-timer.md`.
- Now Playing home-screen widget (Glance 1.2.0): title, artist, artwork, previous, play/pause, and next. A tap opens Now Playing. Starts at 2×1 and resizes horizontally or vertically. Spec: `docs/features/widget.md`.
- Done: offline lyrics on Now Playing. A sidecar `.lrc` or `.LRC` file with the same name, or embedded ID3 USLT/SYLT, Vorbis `LYRICS` / `UNSYNCEDLYRICS`, and MP4 `©lyr`, read when the listener opens lyrics. Optional LRCLIB lookup is p33b. Spec: `docs/features/lyrics.md`.
- Android Auto browse tree: Home (recently played, most played, recently added), playlists, albums, artists, paged songs, favorites, and voice search. Spec: `docs/features/android-auto.md`.
- Done: Home (greeting, shelves, empty scan and Telegram) and Paging 3 for library songs, albums, artists, and search songs.

The home-screen widget and the baseline profile seed are on master in `[Unreleased]`. They are not part of the 0.5.0 tag.

## 0.6.0 — Playlists — Done

Shipped in the 0.4.0 tag.

Specs: `docs/features/playlists.md`, `docs/features/smart-playlists.md`.

- Playlist CRUD, reorder, and add from anywhere.
- M3U import and export.
- Favorites.
- Play count, last played, and history.
- Smart playlists: Recently played, Most played, Recently added, Favorites, Never played.
- A test APK built from current `master` is planned. It is not tagged and it is not a GitHub Release. Signing uses the upload key in `~/.nava-keys/` (`docs/RELEASING.md`, skill `release-build`).

## 0.7.0 — Premium UI — Done

Released 2026-10-29.

Spec: `docs/features/now-playing-ui.md`. Home shelves: `docs/features/home.md`.

- Done in 0.5.0: immersive Now Playing, shared artwork, swipe or tap from the mini player, Home shelves, empty/loading/error states, paging, predictive back, and transport haptics.
- Done on this branch, unreleased: Nava dark-first preset (default), bold type, Spotify-style Home, floating glass mini player and bottom pill (Home, Library, Folders, separate Search), artwork gradients on Now Playing and detail headers, skeleton loaders. Jump-back tiles are equal-width pairs, song rows load embedded art then album art, and Search shows recent searches plus browse tiles. Folders can be hidden, songs can be hidden, and Telegram music is grouped in Library.
- Still open: a device-generated baseline profile.
- On master in `[Unreleased]`: the baseline profile seed (`docs/performance/baseline-profile.md`) and the Now Playing widget. A device-generated profile is still open.

## 0.8.0 — Octave-style redesign, folders & themes — Done

Released 2026-11-17 (versionCode 9).

Spec: [docs/PRODUCT_SPEC.fa.md](PRODUCT_SPEC.fa.md).

| PR | Work | Status |
|---|---|---|
| p31 | Product spec and design tokens | Done |
| p32 | Adaptive theming from cover art | Done |
| p33 | Now Playing sheet and synced lyrics | Done |
| p33b | Lyrics source: offline only, or offline plus LRCLIB | Done |
| p34 | Queue redesign | Done |
| p35 | Library and Home redesign | Done |
| p36 | Track context sheet | Done |
| p37 | Row swipe actions and card-style Settings | Done |
| p38 | Go to folder and Jump to now playing | Done |
| p39 | Pinned folders and home-screen shortcuts | Done |
| p40 | Theme settings section | Done |
| p40b | Telegram login with a QR code | Done |
| p41 | Release 0.8.0 | Done |
| p42 | Local music scan on Android 13+ and a manual rescan | Done |
| p44 | Selected Telegram chats list their songs, with sync status | Done |
| p45 | Per-tab back stacks, tab reselect, recent search on submit | Done |
| p46 | Cold start off the main thread, paged folders, baseline seed | Done |
| p48 | Telegram private downloads via optional Shizuku | Done |

### Shipped earlier

The settings surface is already on master. This milestone does not rebuild it.

- Audio: loudness normalization without a ReplayGain tag is done. The first play measures; the next play applies it. Tag ReplayGain, crossfade, the equalizer, skip silence, and speed shipped in 0.5.0.
- Library folder include and exclude, and minimum duration, shipped in 0.5.0. Playback, appearance, privacy, and About shipped with that release. The privacy policy screen is on master in `[Unreleased]`.

Appearance (0.3.0) and the `gms` crash-report switch (0.3.x) are already shipped. 0.8 groups them with the controls above.

## 0.8.1 — Library scan, Telegram files, Home and polish — Done

Released 2026-11-17 (versionCode 10).

- Home opens with Continue listening, then pinned folders, and later shelves are omitted when empty. Folders show a cover, song count, and parent path. Coming back to Home keeps the shelves.
- Telegram sign-in is hidden. Music already saved by Telegram apps stays in the library and plays locally.
- Titles and artists hide promo text on screen. A large library shows the first saved songs while the scan continues.
- Queue swipe, like animation, empty lyrics, resume after a force-stop, Sources back, and one-line setting labels are fixed. English and Persian.

## 0.8.5 — Folders, playback sync, and Next up — Done

Prepared 2026-11-26 (versionCode 14). The operator signs and publishes.

- A folder header shows the song count and total duration. The alphabet scroller on folder songs and the Folders list shows only letters that exist, including Persian.
- Mini player swipe: left is next, right is previous, and the cover and transport stay visible. Swipe right on a folder pins or unpins it.
- Library has Recently picked. Swipe up on the full player opens the queue. Auto-advance updates Now Playing, the mini player, and Continue listening. Recently played and Most played record plays and refresh while open. Next up follows the chosen mode. Settings has a compact debug log.
- Telegram features need the arm64-v8a or universal build. `libtdjni` ships only for arm64-v8a. Other ABI packages still play local music.

## 0.9.0 — Design system and hardening — Done

Prepared 2026-11-26 (versionCode 15) on `rel/0.9.0`. The operator signs, publishes, and runs `D:\Dev\nava-work\cursor-090\smoke-090.ps1`. That harness was not run for this prep.

- Search opens over the current screen. The page underneath stays, including its scroll. Enter saves the query. Back, the dimmed area, or another tab closes search. Suggestions are at most eight submitted queries. Playing a result records Recently picked and leaves search open. An album or artist result opens that page. The `search` route only opens the overlay over Home.
- Home is denser. Continue listening shows only while playback is idle, and only when that song is still in the library, with the song's cover. Pinned folders and Recently played are compact rows sized by the density tokens.
- Albums are compact rows with an alphabet bar. Library is one hub. A hidden-song notice leaves on its own and when the screen changes. Play and Shuffle on a list are small circles.
- Sort is an opaque sheet on every library list and every playlist (user and automatic). Nine fields, ascending or descending, stored per list. Persian collation folds Arabic yeh and kaf.
- Nine visual styles. Immersive Audio is the default. New launcher icon.
- Artist credits drop a leading track number and common site tags, split collaborations, and group the same artist under one id (`ArtistNameParser`). `AC/DC` is not split. `Simon & Garfunkel` stays one artist.
- Telegram sign-in (phone, QR, custom API keys, chat selection) is hidden for 0.8.1+. The code stays behind `ENABLE_TELEGRAM_SIGN_IN` (off). Local files from Telegram apps do not need a session.
- Settings, Sources, Back does not crash when Settings is not on the stack. Segmented setting labels stay on one line and the row scrolls.
- Accessibility: TalkBack labels were reviewed in code (`docs/accessibility.md`). A device TalkBack pass and font scale are still open. Contrast for built-in themes is `ContrastTest`.
- RTL and Persian string keys are checked by `StringParityTest`. A device pass is still open.
- Performance budgets (the 1.0 numbers below). Cold-start measurement: `docs/performance/baseline-profile.md`. The library scan commits pages of 150 before tag reads (`perf/progressive-scan`). Device cold-start numbers are still open.

These checks stay open for 1.0:

- Crash-free rate on opt-in `gms` data.
- F-Droid reproducibility for `foss`. A draft recipe is in `docs/release/fdroid.md` (not submitted). It builds the `foss` flavor and builds TDLib from source, because `.so` files are not committed.
- Store listing text exists in English and Persian (`fastlane/metadata/android/`). The 512 icon, the 1024x500 feature graphic, and phone screenshots in English and Persian are still missing (`docs/release/store-listing.md`).
- The foss release runtime classpath is checked by `verifyFossGoogleFree` (no Firebase, Play services, Play, or ML Kit). `check` depends on that task.
- Play pre-launch report for `gms`.
- Reuse music already downloaded by official Telegram apps and forks (Telegram Web build, Plus, Telegram X, Nekogram, and others). Detect with MediaStore, then SAF. Match on file name, exact size, and duration or title and performer. Head hash is only the tie-breaker. Link the row and play the local file. Do not download it again. Dedup shows one entry. Spec: `docs/specs/telegram-downloads-reuse.md`. Not done.

## 1.0.0 — Sellable — Later

All of the following are true on a release candidate. Each one is checked by a test, a documented measurement, or a release checklist item. A missing check blocks the tag. The live status of each item is in `docs/release/checklist-1.0.md`.

- Cold start under 1.5 s on a mid-range arm64 device (release build, from process start to the first interactive library or home frame).
- A 10k-track library finishes its first scan in under 60 s and an incremental scan in under 3 s on that same class of device.
- Main paths (launch, permission grant, scan, play, pause, seek, queue change, settings) report no ANR and no StrictMode violation in a debuggable build.
- Crash-free sessions are at least 99.5% on `gms`, measured from opt-in Crashlytics data only. `foss` is not part of that figure.
- Every user-visible string exists in English and Persian. Checked by `StringParityTest` (`values` and `values-fa`, including plurals and string arrays, ignoring `translatable="false"`).
- Every control has a TalkBack label. Checked by the code audit in `docs/accessibility.md`. A device pass is still open.
- Every theme meets WCAG AA contrast for text and icons on their surfaces. Checked by `ContrastTest` for light, dark, AMOLED, each preset, and the default accent. Dynamic color and artwork tints are outside that test.
- The repository contains no secrets, keystores, `local.properties`, or `.so` files. Checked by `RepositoryHygieneTest`.
- The `foss` build is Google-free (no Firebase, no Play Services, no Play, no ML Kit). `verifyFossGoogleFree` checks the foss release runtime classpath, and `check` depends on it.
- A signed Android App Bundle is produced for Play App Signing. The upload key stays outside the repository (`docs/RELEASING.md`).
- A privacy policy is published and linked from the store listing and from Settings. `docs/PRIVACY.md` is shown from Settings > About, and the web row uses one URL constant (`PrivacyPolicy.URL`). The same URL is recorded in `docs/release/store-listing.md`. The listing is not published yet.
- Store listing text exists in English and Persian. The 512 icon, the 1024x500 feature graphic, and phone screenshots in English and Persian are still missing.
- Music already downloaded by Telegram on a device is linked and played locally, once, including dedup to one entry (`docs/specs/telegram-downloads-reuse.md`).
- The release build was produced with `~/.nava-keys/telegram.properties` present, so build-time keys are in that build. The values are not printed.
- The release APK or AAB is signed with the same upload key in `~/.nava-keys/`. Losing that key blocks updates.

## Credit

Inspired by grammusic-ios by @Haskeptic. Nava is a separate program. That upstream name is not the name of this product.
