# Crash reporting

Milestone: 0.3.x, done and unreleased. `gms` only. Opt-in. No Analytics.

## Purpose

Collect crash and sanitized non-fatal reports from users who turn the feature on, and keep the `foss` build free of Firebase.

## Screens

- Settings > Privacy (S21), shown only when the build can report (`gms` with Firebase configured)
- No first-run prompt. The default is off.

## User flows

1. On a `foss` build, or on a `gms` build without `google-services.json`, Privacy does not offer crash reports. The reporter is a no-op.
2. On a configured `gms` build, Settings > Privacy shows **Send crash reports**, default off. The manifest keeps collection disabled until the user chooses, so nothing is sent before that choice.
3. The user turns it on. The choice is stored in DataStore (`crash_reports_enabled`) and applied with the Crashlytics collection flag.
4. The user turns it off. Collection stops and unsent reports are deleted.
5. Scan failures, playback failures, and Telegram failures call `CrashReporter` only. Reports include the error type, the area key, and the stack. They omit the exception message, the cause chain's messages, file paths, titles, phone numbers, and chat ids. `CancellationException` is not reported.

## Edge cases

- Collection stays off if the process starts before Settings is read. The stored flag is applied at startup on a background dispatcher.
- A scan error already reported inside the scanner is not reported a second time by the library screen.
- Debug and `foss` tests must pass with no network and no Firebase project.
- `google-services.json` is supplied at build time from outside the repository. It is not a source file.
- Analytics and the advertising id stay off. This feature does not log `play_track` or any content event.

## Acceptance criteria

- Default is off. A round-trip persists on and off.
- `foss` manifest and dependency set contain no Firebase. `isAvailable` is false and the Privacy switch is absent.
- `reportSanitized` drops the message and the cause, copies the stack, and skips cancellation.
- A failed scan reports one sanitized error. A player error reports `ErrorArea.Player` and the error code name, not the media title.
- Turning the switch off deletes unsent reports (wired to the SDK in the `gms` source set; the unit test asserts the repository flag and the reporter call).
- Strings for the switch and its summary exist in English and Persian.

## Tests

- `SettingsRepositoryTest.crashReportsDefaultOffAndRoundTrip`
- `SettingsViewModelTest` crash-report toggle
- `ReportSanitizedTest.stripsMessageAndCauseAndSkipsCancellation`
- `MediaStoreMusicSourceTest.failedSyncReportsSanitizedError`
- `FossManifestTest`: merged `foss` manifest has no Firebase
