# Settings surface

Milestone: 0.8.0. S21 already has Hide duplicates (0.2.0), Appearance (0.3.0), and, on `gms`, Privacy / crash reports (0.3.x). This spec groups the rest.

## Purpose

Put audio, library, playback, appearance, and privacy controls in one screen, each persisted, each available in English and Persian.

## Screens

- Settings (S21), five sections: Audio, Library, Playback, Appearance, Privacy
- Folder picker for include and exclude (SAF tree or a list of known library folders)

## User flows

1. Open Settings. Sections are Audio, Library, Playback, Appearance, Privacy, in that order.
2. **Audio.** ReplayGain mode: off, track, or album. Normalization when a tag is missing: off or on. Equalizer opens the platform `AudioEffect` attached to the current player audio-session id (system equalizer UI when the device provides one). Skip silence: off by default. Speed: 1× by default, choices from 0.75× through 2×.
3. **Library.** Include folders and exclude folders. An empty include list means the whole MediaStore library. Exclude wins over include. Minimum duration defaults to 30 seconds (the 0.1 scanner rule) and is editable. The next scan applies it. Raising the minimum drops short rows from the library. It does not delete files.
4. **Playback.** Next-up rule, sort default, gapless, crossfade, and resume. Behavior is `docs/features/queue-context.md`. This screen only stores the values.
5. **Appearance.** Theme mode, AMOLED, preset, dynamic color, artwork colors. Already shipped in 0.3.0. 0.8 keeps those controls and does not add a new theme engine.
6. **Privacy.** On `gms`, the crash-report switch (`docs/features/crash-reporting.md`). On `foss`, the Privacy section does not offer crash reports. No other network toggle is added here.

## Edge cases

- Equalizer: if the device has no `AudioEffect` for the session, the row is disabled and playback continues with no effect. Changing tracks updates the session id and rebinds.
- Skip silence off leaves samples untouched. The setting is forwarded to the player. A unit test uses a fake processor and does not decode audio.
- Speed survives process death. 1× is the default after install.
- Exclude of a folder that is also included: the folder is excluded.
- Minimum duration 0 keeps every audio row the scanner already accepts. It does not enable `MANAGE_EXTERNAL_STORAGE`.
- A scan in progress keeps the old threshold until it finishes. The next scan uses the new one.
- `foss` never shows a Firebase switch, even if a `google-services.json` is present on the machine.

## Acceptance criteria

- Each new value round-trips through DataStore and survives process death.
- Defaults: ReplayGain off, normalization off, skip silence off, speed 1×, minimum duration 30 seconds, include list empty, resume and gapless unchanged from 0.5.
- Exclude beats include in the scanner filter. A fixture file in an excluded folder is absent after scan. A file shorter than the minimum is absent. The file is still on disk.
- Equalizer bind is called with the player session id. A missing effect does not throw to the user.
- `foss` settings state has `crashReportsAvailable == false`.
- New labels exist in English and Persian and have content descriptions.

## Tests

- `SettingsRepositoryTest`: defaults and round-trip for the new keys.
- `LibraryScanFilterTest`: include, exclude-wins, minimum duration, files not deleted.
- `AudioEffectBindingTest`: session id forwarded; missing effect disables the row.
- `SettingsViewModelTest`: `foss` hides crash reports; speed and ReplayGain updates.
