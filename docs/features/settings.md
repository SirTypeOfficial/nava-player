# Settings surface

Milestone: 0.8.0. S21 already has Hide duplicates (0.2.0), Appearance (0.3.0), and, on `gms`, Privacy / crash reports (0.3.x). This spec groups the rest.

## Purpose

Put audio, library, playback, appearance, and privacy controls in one screen, each persisted, each available in English and Persian.

## Screens

- Settings root: Playback, Library & folders, Theme, Sources, Telegram, Privacy, About. Each section is a rounded card with a coloured icon, a title, a one-line summary, and a chevron. TalkBack treats the card as a button named with its title. The card opens its screen. System back and predictive back pop that screen. Telegram opens the existing sign-in screen. A search field at the top matches setting titles and keywords in English and Persian, including folded yeh (ي/ی), then opens that screen and briefly highlights the row. English and Persian.
- Sources: three cards. Telegram saved music counts songs already tagged as downloaded by Telegram and offers Rescan plus grants for Music/Telegram and Download/Telegram. Other Telegram apps opens the folder picker at Android/media. A grant is stored with the storage picker and the folder is included. Losing the grant shows the grant buttons again. Telegram downloads (via Shizuku) is optional and read-only. It shows whether Shizuku is missing, stopped, waiting for permission, or connected, with the song count when connected. Get Shizuku opens https://shizuku.rikka.app/. Grant permission and Rescan are on the card. The steps are: install Shizuku, start it with Wireless debugging on Android 11 and newer, then return and grant. English and Persian.
- Playback: next up, swipe actions, lyrics source, pause when unplugged, gapless note, and the audio controls (ReplayGain, equalizer, skip silence, speed, pitch, crossfade). Swipe toward the layout end defaults to Like and swipe toward the start defaults to Add to queue. Each edge can be None, Like, Add to queue, Play next, or Hide. Right-to-left mirrors the physical direction. The queue keeps swipe-to-remove, and reorder mode turns song swipes off. TalkBack gets the same actions. A setting with two to four choices uses a segmented control: crossfade is Off or On and then a 1–12 second slider, ReplayGain is Off, Track, or Album, and theme mode stays segmented. Switches are the pill Material 3 switch, and the whole row still toggles. Lyrics source is Offline only until the listener chooses Offline + online (LRCLIB). The line under the choice says that online mode sends only the title, artist, album, and duration to lrclib.net. The choice is saved and the open lyrics sheet follows it immediately. English and Persian.
- Library & folders: hide duplicates, minimum duration, Rescan library, Scan report, and a row into Music folders. Rescan runs off the main thread, can be cancelled, and then says how many songs were found. Scan report shows the last scan time and the rows seen, dropped, and kept. A thin indeterminate bar sits under that app bar only while a scan is running.
- Music folders: one row per detected folder (name, shortened path, song count) and one control that cycles Default, Included, Excluded. Search and All / Included / Excluded chips stay on screen and show counts. Add folder uses SAF OpenDocumentTree. Grant Telegram folder uses the same picker with the official tree as `EXTRA_INITIAL_URI`. Empty include still scans the whole library. Exclude wins over include. Files stay on disk.
- Theme: a live preview (mini player and a library row), mode System / Light / Dark / Black (AMOLED, default Dark), palettes, accent swatches, Device colors on Android 12 and later, Colors from artwork (default on) with the artwork-blur strength slider (0..1, default 0.6), corner radius Compact / Default / Rounded, glass intensity (0..1, default 0.6), and Reduce motion (Follow system / On / Off, default Follow system). English and Persian.
- Privacy: the crash-report switch (gms only), clear search history, clear play history, and the privacy policy. The switch reads and writes the same DataStore flag `CrashReporterModule` already collects.
- About: version, licence, credit, source, open-source licences.

## User flows

1. Open Settings. Pick Playback, Library & folders, Theme, Sources, Telegram, Privacy, or About.
2. **Audio.** ReplayGain mode: off, track, or album. Preamp −6..+6 dB. Prevent clipping is on by default. Equalizer presets and band sliders bind `android.media.audiofx.Equalizer` to the player audio session, with an enable switch. A missing effect does not throw. Presets are queried with a temporary session id 0 before playback, and the last successful list is stored in DataStore. Skip silence is off by default. Speed and pitch default to 1× and range from 0.5× to 2×. Crossfade is off, or 1–12 seconds, default off. The playback service observes the settings flow and applies them live. Local scans read `REPLAYGAIN_TRACK_GAIN`, `REPLAYGAIN_ALBUM_GAIN`, and the matching peaks from the first 256 KiB (Vorbis comments, ID3 TXXX, or UTF-16 text). Album mode falls back to the track tag. ReplayGain off keeps unity volume. A missing tag keeps unity volume until a stored measurement exists. Gain is `10^(dB/20)` on the player volume and cannot exceed 1. Normalize untagged tracks sits under ReplayGain and defaults on. The switch is disabled while ReplayGain is off. When ReplayGain is on and the track has no tag for the selected mode, a later play uses `gain = -18 LUFS − measured`, clamped to −12..+6 dB, then the same preamp and clipping rule. There is no peak on that path, so clipping prevention does not boost above 0 dB, and the player volume still cannot exceed 1. The first play only measures. After 30 seconds, or when the track ends, the integrated LUFS is stored in `noBackupFilesDir/loudness.txt` (about 5000 ids, oldest dropped). A tagged track ignores that file.
3. **Library & folders.** Hide duplicates and minimum duration stay here. Minimum duration is off, 10, 30, or 60 seconds and defaults to 30. Music folders lists detected folders. Each row is Default, Included, or Excluded. An empty include list means the whole MediaStore library. Exclude wins over include. Paths are stored relative. Changing the duration or a folder starts a rescan. Short or excluded rows leave the library index. Files stay on disk.
4. **Playback.** Next-up rule stays. Pause when audio becomes noisy calls Media3 `setHandleAudioBecomingNoisy` on every settings change, including mid-session (default on). Gapless is one ExoPlayer playlist. Crossfade off leaves that playlist untouched. Crossfade on ramps the same player's volume with an equal-power curve (see `docs/features/queue-context.md`). Resume on headset connect is out of scope.
5. **Theme.** The preview, mode, palettes, accent, device colors, artwork colors, artwork blur, corner radius, glass intensity, and reduce motion are one screen. Mode Black is AMOLED: dark surfaces become black. A Dark theme that already had the black-background flag shows as Black. Device colors uses the platform dynamic scheme on Android 12 and later and is hidden below that. Otherwise every control uses the selected palette or accent: `secondary` and `tertiary` match `primary` (Nava dark primary is `#1DB954`). Colors from artwork defaults on. Artwork blur defaults to 0.6 and applies immediately. Corner radius is Compact 0.5, Default 1.0, or Rounded 1.5. Glass intensity defaults to 0.6. Both are stored and applied by `NavaTheme` immediately. The Now Playing widget uses the same colors and corner radius. Reduce motion defaults to Follow system: animator scale 0 skips motion, On always skips it, and Off keeps it.
6. **Privacy.** On `gms`, the only crash-report switch (`docs/features/crash-reporting.md`), bound to `SettingsRepository.crashReportsEnabled`. On `foss`, that switch is hidden. Clear search history and clear play history ask for confirmation. Clearing play history uses `PlayStatsRepository` and does not delete audio files. The privacy policy lives here.
7. **About.** Version name, GPL-3.0-or-later, credit to grammusic-ios by @Haskeptic, source link `https://github.com/SirTypeOfficial/nava-player`, and a short open-source licence notice.

## Edge cases

- Normalize untagged tracks does nothing until a measurement exists, and nothing while ReplayGain is off. Silence, or less than one 400 ms block, is not stored.
- Equalizer: if the device has no effect for the session, the row is disabled and playback continues. Changing the audio session rebinds. A session id 0 probe, or the DataStore cache, fills presets before the first play. A failed probe with an empty cache marks the effect missing.
- Skip silence off leaves samples untouched. The setting is forwarded to the player. A unit test uses a fake sink and does not decode audio.
- Speed and pitch survive process death. 1× is the default after install.
- Pause-on-unplug is applied when the setting changes, including while the playback service is already running.
- Unchanged files keep the incremental scan skip (size, mtime, and hash). A changed file is read again and picks up ReplayGain tags. After this schema, the first scan also reads tags once for rows that have never been checked (`replay_gain_seen` is false), without rehashing them. A failed read is stored as no tag until the file changes. Tags past the first 256 KiB are not seen.
- Room is not opened on the main thread at startup. `DatabaseStartup` runs the open on the injected IO dispatcher, and the first composition waits until that open has happened off the main thread. StrictMode stays on in debug.
- Exclude of a folder that is also included: the folder is excluded.
- Minimum duration 0 keeps every audio row the scanner already accepts. It does not enable `MANAGE_EXTERNAL_STORAGE`.
- A scan in progress keeps the old threshold until it finishes. The next scan uses the new one.
- `foss` never shows a Firebase switch, even if a `google-services.json` is present on the machine.
- Sources can open from Home while Settings is not on the back stack. Back from that screen pops Sources only. Back from Sources opened from Settings returns to Settings. The gear on a nested settings screen returns to Settings only when Settings is still on the stack; otherwise it opens Settings. `popBackStack(route)` and `getBackStackEntry(route)` are not called for a route that is not on the stack. Other settings pages still pop one screen, so Music folders returns to Library & folders.
- Segmented settings keep every English and Persian label on one line. The row scrolls sideways on a phone so “Add to queue” is not wrapped or clipped.

## Acceptance criteria

- Each new value round-trips through DataStore and survives process death.
- Defaults: ReplayGain off, normalize untagged tracks on (inactive until ReplayGain is on), preamp 0 dB, prevent clipping on, skip silence off, speed and pitch 1×, crossfade off, minimum duration 30 seconds, include and exclude lists empty, pause-on-unplug on, resume and gapless unchanged.
- Exclude beats include in the scanner filter. A fixture file in an excluded folder is absent after scan. A file shorter than the minimum is absent. The file is still on disk.
- Equalizer bind is called with the player session id. A missing effect does not throw to the user.
- `foss` settings state has `crashReportsAvailable == false`.
- New labels exist in English and Persian and have content descriptions.

## Tests

- `SettingsRepositoryTest`: defaults and round-trip for the new keys.
- `LibraryAudioSettingsTest`: include, exclude-wins, minimum duration, files not deleted, ReplayGain with clipping prevention, equalizer catalog fallback.
- `LoudnessMeterTest`, `LoudnessStoreTest`, and `LoudnessGainTest`: integrated LUFS, the loudness file, and untagged gain.
- `ReplayGainScanTest`: tag text, missing values, ID3 null separator, UTF-16.
- `CrossfadeTest`: equal-power curve, off, same album, head and tail.
- `NavaDatabaseTest.replayGainColumnsRoundTrip` and the v2 migration (new columns null, seen false).
- `AudioEffectBindingTest`: session id forwarded; missing effect disables the binding; speed, silence, and gain mapping.
- `SettingsViewModelTest`: `foss` hides crash reports; speed, ReplayGain, minimum duration, and clear play history.
- `DatabaseStartupTest`: the opener runs on the injected dispatcher.
- `ReorderMathTest`: edge auto-scroll speed.
