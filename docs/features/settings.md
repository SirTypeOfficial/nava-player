# Settings surface

Milestone: 0.8.0. S21 already has Hide duplicates (0.2.0), Appearance (0.3.0), and, on `gms`, Privacy / crash reports (0.3.x). This spec groups the rest.

## Purpose

Put audio, library, playback, appearance, and privacy controls in one screen, each persisted, each available in English and Persian.

## Screens

- Settings, sections: Audio, Library, Playback, Appearance, Privacy, About. Telegram stays above Audio.
- Folder picker for include and exclude (SAF tree or a list of known library folders)

## User flows

1. Open Settings. Sections are Audio, Library, Playback, Appearance, Privacy, in that order.
2. **Audio.** ReplayGain mode: off, track, or album. Preamp −6..+6 dB. Prevent clipping is on by default. Equalizer presets and band sliders bind `android.media.audiofx.Equalizer` to the player audio session, with an enable switch. A missing effect does not throw. Skip silence is off by default. Speed and pitch default to 1× and range from 0.5× to 2×. The playback service observes the settings flow and applies them live. ReplayGain tags are not read from files yet: the choice is stored, and gain is applied only when a tag is present in the pure mapping. Until a scanner reads tags, playback volume stays at unity.
3. **Library.** Include folders and exclude folders. An empty include list means the whole MediaStore library. Exclude wins over include. Paths are stored relative. Minimum duration is off, 10, 30, or 60 seconds and defaults to 30. Changing it or the folders starts a rescan. Short or excluded rows leave the library index. Files stay on disk. Hide duplicates stays here.
4. **Playback.** Next-up rule stays. Pause when audio becomes noisy uses Media3 `setHandleAudioBecomingNoisy` when the playback service is created (default on). Gapless is one ExoPlayer playlist; the screen notes that crossfade is not available. Resume on headset connect is out of scope.
5. **Appearance.** The existing theme controls (mode, AMOLED, preset, dynamic color, artwork colors). They are not duplicated.
6. **Privacy.** On `gms`, the crash-report switch (`docs/features/crash-reporting.md`). On `foss`, that switch is hidden. Clear search history and clear play history ask for confirmation. Clearing play history uses `PlayStatsRepository` and does not delete audio files.
7. **About.** Version name, GPL-3.0-or-later, credit to grammusic-ios by @Haskeptic, source link `https://github.com/SirTypeOfficial/nava-player`, and a short open-source licence notice.

## Edge cases

- Equalizer: if the device has no effect for the session, the row is disabled and playback continues. Changing the audio session rebinds.
- Skip silence off leaves samples untouched. The setting is forwarded to the player. A unit test uses a fake sink and does not decode audio.
- Speed and pitch survive process death. 1× is the default after install.
- Pause-on-unplug is read when the playback service starts. A change while that service is already running waits for the next time the service is created.
- Room is not opened on the main thread at startup. `DatabaseStartup` runs the open on the injected IO dispatcher, and the first composition waits until that open has happened off the main thread. StrictMode stays on in debug.
- Exclude of a folder that is also included: the folder is excluded.
- Minimum duration 0 keeps every audio row the scanner already accepts. It does not enable `MANAGE_EXTERNAL_STORAGE`.
- A scan in progress keeps the old threshold until it finishes. The next scan uses the new one.
- `foss` never shows a Firebase switch, even if a `google-services.json` is present on the machine.

## Acceptance criteria

- Each new value round-trips through DataStore and survives process death.
- Defaults: ReplayGain off, preamp 0 dB, prevent clipping on, skip silence off, speed and pitch 1×, minimum duration 30 seconds, include and exclude lists empty, pause-on-unplug on, resume and gapless unchanged.
- Exclude beats include in the scanner filter. A fixture file in an excluded folder is absent after scan. A file shorter than the minimum is absent. The file is still on disk.
- Equalizer bind is called with the player session id. A missing effect does not throw to the user.
- `foss` settings state has `crashReportsAvailable == false`.
- New labels exist in English and Persian and have content descriptions.

## Tests

- `SettingsRepositoryTest`: defaults and round-trip for the new keys.
- `LibraryAudioSettingsTest`: include, exclude-wins, minimum duration, files not deleted, ReplayGain with clipping prevention.
- `AudioEffectBindingTest`: session id forwarded; missing effect disables the binding; speed, silence, and gain mapping.
- `SettingsViewModelTest`: `foss` hides crash reports; speed, ReplayGain, minimum duration, and clear play history.
- `DatabaseStartupTest`: the opener runs on the injected dispatcher.
- `ReorderMathTest`: edge auto-scroll speed.
