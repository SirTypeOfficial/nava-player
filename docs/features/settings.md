# Settings surface

Milestone: 0.8.0. S21 already has Hide duplicates (0.2.0), Appearance (0.3.0), and, on `gms`, Privacy / crash reports (0.3.x). This spec groups the rest.

## Purpose

Put audio, library, playback, appearance, and privacy controls in one screen, each persisted, each available in English and Persian.

## Screens

- Settings, sections: Audio, Library, Playback, Appearance, Privacy, About. Telegram stays above Audio.
- Folder picker for include and exclude (SAF tree or a list of known library folders)

## User flows

1. Open Settings. Sections are Audio, Library, Playback, Appearance, Privacy, in that order.
2. **Audio.** ReplayGain mode: off, track, or album. Preamp −6..+6 dB. Prevent clipping is on by default. Equalizer presets and band sliders bind `android.media.audiofx.Equalizer` to the player audio session, with an enable switch. A missing effect does not throw. Presets are queried with a temporary session id 0 before playback, and the last successful list is stored in DataStore. Skip silence is off by default. Speed and pitch default to 1× and range from 0.5× to 2×. Crossfade is off, or 1–12 seconds, default off. The playback service observes the settings flow and applies them live. Local scans read `REPLAYGAIN_TRACK_GAIN`, `REPLAYGAIN_ALBUM_GAIN`, and the matching peaks from the first 256 KiB (Vorbis comments, ID3 TXXX, or UTF-16 text). Album mode falls back to the track tag. ReplayGain off keeps unity volume. A missing tag keeps unity volume until a stored measurement exists. Gain is `10^(dB/20)` on the player volume and cannot exceed 1. Normalize untagged tracks sits under ReplayGain and defaults on. The switch is disabled while ReplayGain is off. When ReplayGain is on and the track has no tag for the selected mode, a later play uses `gain = -18 LUFS − measured`, clamped to −12..+6 dB, then the same preamp and clipping rule. There is no peak on that path, so clipping prevention does not boost above 0 dB, and the player volume still cannot exceed 1. The first play only measures. After 30 seconds, or when the track ends, the integrated LUFS is stored in `noBackupFilesDir/loudness.txt` (about 5000 ids, oldest dropped). A tagged track ignores that file.
3. **Library.** Include folders and exclude folders. An empty include list means the whole MediaStore library. Exclude wins over include. Paths are stored relative. Minimum duration is off, 10, 30, or 60 seconds and defaults to 30. Changing it or the folders starts a rescan. Short or excluded rows leave the library index. Files stay on disk. Hide duplicates stays here.
4. **Playback.** Next-up rule stays. Pause when audio becomes noisy calls Media3 `setHandleAudioBecomingNoisy` on every settings change, including mid-session (default on). Gapless is one ExoPlayer playlist. Crossfade off leaves that playlist untouched. Crossfade on ramps the same player's volume with an equal-power curve (see `docs/features/queue-context.md`). Resume on headset connect is out of scope.
5. **Appearance.** The existing theme controls (mode, AMOLED, preset, dynamic color, artwork colors). They are not duplicated.
6. **Privacy.** On `gms`, the crash-report switch (`docs/features/crash-reporting.md`). On `foss`, that switch is hidden. Clear search history and clear play history ask for confirmation. Clearing play history uses `PlayStatsRepository` and does not delete audio files.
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
