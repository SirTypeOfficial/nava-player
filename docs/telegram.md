# Telegram sign-in

Release builds read `TELEGRAM_API_ID` and `TELEGRAM_API_HASH` from `~/.nava-keys/telegram.properties` (outside the repo) into `BuildConfig`. Those values are never written into docs, logs, or the repository.

## Built-in keys

When the build has keys and the user has not saved custom ones, sign-in does not show the `api_id` / `api_hash` form, not even filled in and not for the first frame. The screen starts on a connecting state. The keys are sent to TDLib before that frame. The next step is the phone number, then the code, then the 2FA password if Telegram asks.

The phone step also offers **Log in with QR code**. Telegram on another signed-in device scans the code (Settings, Devices, Link Desktop Device). A new link from TDLib replaces the image. **Use phone number instead** returns to the phone number. The credential form stays the Advanced path only.

## Advanced override

Settings > Telegram > Advanced opens the existing credential form. Keys saved there replace the built-in ones. **Use built-in keys** deletes the saved file and the next sign-in uses the built-in keys again. Saved keys still win over the built-in ones for as long as the file exists.

## Builds without keys

A foss or dev build with no keys keeps the old flow: the credential form is the first step.

## When TDLib starts

The native library is loaded once, from TDLib's own client class, inside a single lock. Nava does not call `System.loadLibrary` itself. The client is created once.

It is not started at process launch when this install has never signed in and has no saved credentials. It starts when a saved session or saved credentials exist, or on the first Telegram call after that.

## Already on disk

Playback of a Telegram song uses the file that is already on the device when any of these is true: `telegram_audio.local_path` is set, the message is matched to a local file, or TDLib reports the file download as complete. That path is opened directly. `downloadFile` runs only when the file is not on disk yet. A second copy of the same bytes stays one library row.
