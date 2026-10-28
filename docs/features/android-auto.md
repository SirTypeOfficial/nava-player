# Android Auto

Nava exposes the library to Android Auto through the existing playback service. The service is a Media3 `MediaLibrarySession`. The phone controller, the widget, ReplayGain, crossfade, and the sleep timer use that same player.

## Browse tree

Root items, in order:

- Home: Recently played, Most played, Recently added
- Playlists
- Albums (grid)
- Artists (grid)
- Songs (list, paged)
- Favorites

Albums, artists, playlists, and the three Home lists open as lists of songs. Telegram tracks are included when they are already in the library. Songs follow the library's stored order, not the songs-tab sort.

Home lists come from `SmartPlaylists` with a limit of 100, except Favorites, which is the full list. The phone Home shelf still shows 12 items, and its Most played row prefers the last 30 days. Auto's Most played list is all-time.

Empty nodes return an empty list. The root stays available when the library is empty.

## Media ids

Ids are a small codec (`BrowseMediaIds`):

- `album:123`, `playlist:4`, `song:55` for ids that contain no colon
- `:` and `%` inside an id are percent-encoded, so a copy id such as `ms:external:7` round-trips
- A song id can name its queue, for example `song:ms%3Aexternal%3A7:album:album%3Aada%3Ablue`

The player queue still uses the library copy id (`ms:…`, `tg:…`, `saf:…`). ReplayGain and play counts keep working. Artwork is a `content://` URI (`content://media/external/audio/albumart/…`). Bitmaps are not put in extras.

Content style hints use `MediaConstants`: category list at the root, grid for album and artist folders, list for songs.

## Playback and search

`onSetMediaItems` / `onAddMediaItems` expand one browse id into its parent queue and start at the chosen song. An album song plays that album. A playlist song plays that playlist. A Home or Favorites song plays that list. Search plays the song matches for that query.

Items that already have a URI are left unchanged, so the in-app controller and the widget do not take a database trip.

Voice search calls the library search repository. Results are capped at 20, songs first, then albums, then artists. Database work runs on `Dispatchers.IO` and is returned as a `ListenableFuture` (`kotlinx-coroutines-guava`).

SAF copies have no playback URI yet, so Auto skips them.

## Who may connect

`onConnect` allows:

- Nava's own package, including sleep-timer commands
- `com.android.systemui`, `com.android.bluetooth`
- Android Auto: `com.google.android.projection.gearhead` (this is also what the Desktop Head Unit uses)
- Assistant: `com.google.android.googlequicksearchbox`
- Automotive packages: `com.google.android.carassistant`, `com.android.car.media`, `com.android.car.carlauncher`, `com.google.android.apps.automotive.templates.host`
- Callers with uid 1000 (system) or 1002 (bluetooth), so an OEM template is not blocked only because its package name differs

Everyone else is rejected. Sleep-timer custom commands stay limited to Nava's package.

The manifest keeps the old `MediaSessionService` action next to `MediaLibraryService` and `MediaBrowserService`, so the existing `MediaController` token still resolves. `com.google.android.gms.car.application` points at `automotive_app_desc.xml` (`<uses name="media"/>`). That meta-data is XML only. The `foss` flavor does not depend on Play services.

## Desktop Head Unit

1. In SDK Manager, install **Android Auto Desktop Head Unit** (SDK Tools). The executable is `%ANDROID_HOME%\extras\google\auto\desktop-head-unit.exe`. On this machine `ANDROID_HOME` is `D:\Dev\Android\Sdk`.
2. Install a debug build (`assembleFossDebug` or `assembleGmsDebug`) on a phone with USB debugging.
3. Open Android Auto on the phone. Enable developer mode by tapping the version about ten times. In developer settings, turn on **Unknown sources** (a sideloaded build is not from Play) and start the head unit server.
4. Plug the phone in and run `adb forward tcp:5277 tcp:5277`.
5. Run `desktop-head-unit.exe`.
6. Open Nava in the media list. Check Home, an album queue (the tapped song should be current, with the rest of the album after it), Favorites, and a search.

The car does not update a node until it is opened again.
