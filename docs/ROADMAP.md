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
| 0.5.0 | Queue and playback | In progress |
| 0.6.0 | Playlists | Next |
| 0.7.0 | Premium UI | Later |
| 0.8.0 | Settings surface | Later |
| 0.9.0 | Hardening / RC | Later |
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
- Phone, code, and 2FA login.
- Chat and channel picker. Audio message listing.
- `TdlibDataSource` streaming via `downloadFile` with priority and offset.
- Library merge with local tracks. L1 dedup by Telegram file unique id.

The `td_json` plus generated-Kotlin path stays in ADR-0002 as history and as the recorded option for a later iOS client. It is not the Android 0.4 implementation. `docs/PLAN.md` section 2 has the decision note.

## 0.5.0 — Queue and playback — In progress

The 0.1.0 queue (play, shuffle, repeat, move, remove, jump) is Done. Queue context, the playlists data layer and the playlists UI shipped in the 0.4.0 tag. Spec: `docs/features/queue-context.md`.

- Done: next-up rules (same list, same album, same folder, file name, whole library).
- Done: play next and add to queue.
- Done: songs sort options.
- Done: resume the last queue, restored paused.
- Done: gapless playback (one Media3 playlist). Crossfade off leaves that playlist as it is.
- Done: crossfade off, or 1–12 seconds (default off). Equal-power volume ramp on the one player. The same album title skips the fade.
- Done: ReplayGain from local tags (`REPLAYGAIN_TRACK_GAIN`, `REPLAYGAIN_ALBUM_GAIN`, and peaks). Loudness normalization without a tag is still later.
- Done: sleep timer in the playback service. Presets 5/10/15/30/45/60/90, a custom minute count, or the end of the current track. Optional fade over the last 30 seconds. Extend by 5 minutes or cancel. Spec: `docs/features/sleep-timer.md`.
- Now Playing home-screen widget (Glance 1.2.0): title, artist, artwork, previous, play/pause, and next. A tap opens Now Playing. Starts at 2×1 and resizes horizontally or vertically. Spec: `docs/features/widget.md`.
- Done: offline lyrics on Now Playing. A sidecar `.lrc` or `.LRC` file with the same name, or embedded ID3 USLT/SYLT, Vorbis `LYRICS` / `UNSYNCEDLYRICS`, and MP4 `©lyr`, read when the listener opens lyrics. Telegram tracks and online lookup are later. Spec: `docs/features/lyrics.md`.
- Android Auto browse tree: Home (recently played, most played, recently added), playlists, albums, artists, paged songs, favorites, and voice search. Spec: `docs/features/android-auto.md`.

## 0.6.0 — Playlists — Next

Specs: `docs/features/playlists.md`, `docs/features/smart-playlists.md`.

- Playlist CRUD, reorder, and add from anywhere.
- M3U import and export.
- Favorites.
- Play count, last played, and history.
- Smart playlists: Recently played, Most played, Recently added, Favorites, Never played.

## 0.7.0 — Premium UI — Later

Spec: `docs/features/now-playing-ui.md`. Home shelves: `docs/features/home.md`.

- Dark-first layout and bold type.
- Immersive Now Playing with an artwork gradient.
- Shared-element transitions. Swipe the mini player up into Now Playing.
- Home (p12, on `feat/home-screen`): first bottom-bar destination. Greeting, Jump back in, Recently played, Most played (30 days, then all-time), Recently added, Favorites, Your playlists, and on-device daily mixes. Empty library offers a scan and Telegram. Search songs use Paging 3 with no 100-row cap.
- Empty, loading, and error states.
- Spacing tokens, Material 3 motion, predictive back, haptics, edge-to-edge.
- Paging 3 for library songs, albums, and artists (done in p10). A seed baseline profile and `:android:baselineprofile` shipped in p13 (`docs/performance/baseline-profile.md`). A device-generated profile is still open.

## 0.8.0 — Settings surface — Later

Spec: `docs/features/settings.md`.

- Audio: loudness normalization when a file has no ReplayGain tag is still open. Tag ReplayGain, crossfade, the equalizer, skip silence, and speed are already in Settings.
- Library: folder include and exclude, minimum duration.
- Playback, appearance, and privacy.

Appearance (0.3.0) and the `gms` crash-report switch (0.3.x) are already shipped. 0.8 groups them with the controls above.

## 0.9.0 — Hardening / RC — Later

- Accessibility: TalkBack, contrast, font scale.
- RTL and Persian QA.
- Performance budgets (the 1.0 numbers below). Cold-start measurement: `docs/performance/baseline-profile.md`.
- Crash-free rate on opt-in `gms` data.
- F-Droid reproducibility for `foss`.
- Play pre-launch report for `gms`.

## 1.0.0 — Sellable — Later

All of the following are true on a release candidate. Each one is checked by a test, a documented measurement, or a release checklist item. A missing check blocks the tag.

- Cold start under 1.5 s on a mid-range arm64 device (release build, from process start to the first interactive library or home frame).
- A 10k-track library finishes its first scan in under 60 s and an incremental scan in under 3 s on that same class of device.
- Main paths (launch, permission grant, scan, play, pause, seek, queue change, settings) report no ANR and no StrictMode violation in a debuggable build.
- Crash-free sessions are at least 99.5% on `gms`, measured from opt-in Crashlytics data only. `foss` is not part of that figure.
- Every user-visible string exists in English and Persian.
- Every control has a TalkBack label.
- Every theme meets WCAG AA contrast for text and icons on their surfaces.
- The repository contains no secrets, keystores, `local.properties`, or `.so` files.
- The `foss` build is Google-free (no Firebase, no Play Services).
- A signed Android App Bundle is produced for Play App Signing. The upload key stays outside the repository (`docs/RELEASING.md`).
- A privacy policy is published and linked from the store listing and from Settings.
- Store listing assets exist (icon, feature graphic, phone screenshots in English and Persian).

## Credit

Inspired by grammusic-ios by @Haskeptic. Nava is a separate program. That upstream name is not the name of this product.
