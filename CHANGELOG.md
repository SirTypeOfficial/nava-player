# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.9.0] - 2026-11-26

### Added
- Nine visual styles, with Immersive Audio as the default.
- Search opens over the screen you are already on. That screen stays visible. Enter saves the query and shows results. Back, the dimmed area, or another tab closes search and leaves the screen where it was.
- A new launcher icon.

### Changed
- Covers are decoded at the size on screen. A song row stays a small thumbnail. The full player and wide headers use a sharper cover, and a huge picture is still sampled down.
- The debug log is read after the app has opened, so startup does not stop to read that file.
- Search suggestions are submitted queries only, at most eight, with remove and clear. Results follow a short pause after typing and run off the main thread. Browse tiles and picked songs are not on Search. Recently picked stays in Library. Playing a result still records it and leaves search open. An album or artist result closes search and opens that page.
- Home is denser. Continue listening is a compact row with the song's cover, and it appears only when nothing is playing and that song is still in the library. Pinned folders and Recently played are compact rows.
- Albums are compact rows with an alphabet bar. Library is one hub. A hidden-song notice leaves on its own within a few seconds, and also leaves when you change screens.
- Play and Shuffle on a list are small circles, and the bottom bar is a short pill.
- Every library list and every playlist sorts from one opaque sheet: Title, Artist, Album, Date added, Play count, Duration, Last played, File name, and Folder, with Ascending and Descending written out. Each list remembers its own choice. Arabic yeh and kaf sort with Persian yeh and kaf.
- Artist names that are the same person are one artist. A leading track number (`01.Sepehr Khalse`, `01 -`, `1)`) and a site tag such as `- نیک موزیک`, `(www.x.com)`, or `@site` are left off the credit. `feat.`, `ft.`, `&`, a comma, a spaced `x`, and Persian `و` split extra artists. `AC/DC` stays one artist. `Simon & Garfunkel` stays one artist. The saved file is unchanged.

### Removed
- Leftover text from the old palette list, the old name sort, and Home labels that are no longer on screen.
- The library tab strip, the album grid, and the search browse page.

## [0.8.5] - 2026-11-26

### Added
- A folder shows how many songs it contains and their total length.
- An alphabet bar on a folder's songs and on the Folders list jumps only to letters that are in that list, including Persian.
- Library has Recently picked, the same songs you play from Search, on its own row and page.
- Swipe up on the full player opens the queue. Swipe down closes it.
- Settings, Debug log: short coded lines for errors and a few playback diagnostics, with Copy all and Clear. The log is kept across a restart.

### Changed
- Mini player: swipe left for the next song and right for the previous song. A partial swipe snaps back. The cover and the play and next buttons stay on screen.
- On the Folders list, swipe right pins or unpins that folder. Pinned folders stay at the top. Swipe left does nothing.
- Next up uses the mode chosen in Settings, Playback (same list, same folder, same album, file name, or the whole library) when playback starts.
- A long library scan saves each page of tag and hash work, so songs already read stay in the library.
- Telegram features need the arm64-v8a or universal build. `libtdjni` is only included for arm64-v8a. A build for another processor still plays music already on the phone, and Telegram stays unavailable instead of closing the app.

### Fixed
- When a song ends and the next one starts, the full player, the mini player, and Home's Continue listening follow the new song.
- Recently played and Most played record a play, including when the player advances on its own, and those lists update while they are open.
- A recently played song is no longer a blank tile with only a raw file id. The row shows the title, or the file name, and a placeholder cover.

## [0.8.4] - 2026-11-19

### Added
- Search: songs you play from results appear under Recently picked (tap to play, remove one, clear all) instead of typed queries.

### Changed
- Songs without an artist show an empty subtitle instead of "Unknown artist".
- Faster start: an unchanged library is not re-processed, and new photos or downloads no longer trigger a full music rescan.
- Smoother first open of each screen (generated baseline profile).

### Fixed
- The mini player, the notification, the lock screen and the widget now show the playing song's own cover, not the album cover.
- Tapping the playback notification opens Nava straight on the full player.
- Huge or damaged embedded covers never crash the app or run it out of memory.
- The Telegram helper process no longer stays running after Nava is closed.

## [0.8.3] - 2026-11-19

### Added
- Library: new Recently played, Recently added and Most played rows; each opens up to 1000 songs.

### Changed
- Smoother first open of Search, Library, Settings and Folders: one shared library cache and less work on the main thread.

## [0.8.2] - 2026-11-19

### Added
- Faster library scans: the first scan writes songs in growing pages, and a rescan skips unchanged songs.
- Faster next/previous: skipping inside the current queue no longer rereads every song.
- Telegram: Shizuku finds Telegram forks and their folders; the Android/media grant prompt hides while Shizuku is connected.
- A Telegram folder grant adds a source and no longer stops the rest of the library from scanning.
- Folders: long-press menu with Play, Shuffle, Pin, Hide, Exclude from scan and Folder settings.
- Full player: swipe down anywhere to collapse.

### Fixed
- Granting a Telegram folder no longer hides the rest of your music.

## [0.8.1] - 2026-11-17

### Changed
- Home opens with Continue listening, then pinned folders, recently played, new songs from Telegram, songs added on the phone, most played, your top artists, and songs you have not heard in a while. A shelf with nothing to show is left out. An empty library shows a scan card with permission, Shizuku when it can help, and the live scan count. Library is for browsing: Liked Songs, playlists, artists, albums, songs, and Telegram. The Folders tab shows each folder with its cover, song count, and parent path, so two folders named Music stay distinct. English and Persian.
- Telegram sign-in is hidden in this version. Phone, QR, custom API keys, and chat selection stay in the app and are not shown. Music already saved by Telegram on the phone stays in the library. English and Persian.
- Song titles, artists, and albums hide promo text such as site names, @handles, and Telegram ads in lists, Now Playing, the queue, and the notification. Search and duplicate matching use that cleaned text. The file and its stored tags stay as they are. English and Persian letter forms (ي/ی and ك/ک) share one spelling on screen.
- A large library shows the first saved songs while the rest of the scan continues. Unchanged files are not read again, and a file that cannot be hashed does not make the next launch scan forever. The first launch still asks for music access before Home; if that stays off, Home and Library keep the Allow banner.

### Fixed
- Go to folder keeps the song selected, with an accent background, until you leave that folder. The highlighted row is selected in the accessibility tree as well as on screen. Other rows in that list stay unselected. Jump to now playing scrolls that song fully into view on Songs and the other lists that show it, and the button sits fully on screen above the mini player. Songs already found can play while the first scan is still running.
- The queue sheet shows Continuing from, Save, and Clear above the song list as soon as the sheet opens. Save and Clear stay on screen without scrolling the queue. English and Persian.
- Hide from library lists that song under Settings, Music folders, Hidden items. The row opens the list, and Unhide puts the song back in the library. English and Persian.
- Home stays filled in after you open Library, Folders, Search, or Settings and come back. It no longer turns into a blank page.
- Queue rows no longer keep the red Remove background behind the title. Remove shows only while a row is swiped away. A song-row swipe to Like plays the heart and returns to a normal row, including when Reduce motion is on. “No lyrics found” sits below the song title in Now Playing, in English and Persian.
- Closing or force-stopping the app keeps the current song, queue, and playhead. Opening Nava shows that song in the mini player, paused, and Play continues from the saved second. Shuffle and repeat are kept. A file that was removed is skipped.
- Telegram downloads already on the phone show up from the official app’s `Android/media` and `Android/data` folders (Audio, Documents, Music, and cache), including Telegram Web, Telegram X, and an SD card. Shizuku lists those trees when it is allowed. `Android/media` can also appear from the music library without Shizuku when Android has indexed it. Music folders such as an artist or “CD 1” are no longer shown as Telegram chats. Telegram songs are grouped by artist and album, with the folder name as a source chip. A copy that is also in the music library is one row with a Telegram badge. English and Persian.
- Back from Settings, Sources no longer closes the app when Settings is not still open behind that screen, including when Sources was opened from Home or after app data was cleared. Back returns to Settings when that screen is open, and to the previous screen otherwise.
- Segmented settings keep each label on one line. “Add to queue” no longer wraps onto a second line, in English or Persian. The row scrolls sideways on a phone.

## [0.8.0] - 2026-11-17

### Added
- Telegram sign-in can use a QR code from the phone step. Scan it from Telegram on a phone that is already signed in: Settings, Devices, Link Desktop Device. The code updates when Telegram sends a new link. Use phone number instead returns to the phone step. A password step still appears when the account has one. English and Persian.
- Pin a folder or a Telegram group from its row menu or from the screen menu. Pinned folders stay at the top of Library and are the first Home shelf. Play and Shuffle use the folder as it is now. Drag to reorder, or use Move up and Move down. Unpin removes the shortcut from those lists. Add to home screen pins a folder, a Telegram group, or a playlist you made. If the launcher cannot add a shortcut, Nava says so. The top four pinned folders are also launcher shortcuts and open that folder already playing. English and Persian.
- Go to folder, from the song menu and from Now Playing, opens that song’s folder and highlights it. A Telegram song that is not on the phone opens its chat instead. If the folder is hidden or excluded, Nava shows a message and stays where you were. Long lists (folder, Songs, album, playlist, Telegram chat, and the queue) show Jump to now playing when the current song is scrolled away. English and Persian.
- Song rows swipe toward the layout end to like the song and toward the start to add it to the queue. Right-to-left layouts mirror that. Settings, Playback, Swipe actions can set each direction to None, Like, Add to queue, Play next, or Hide. The row shows a coloured icon, ticks at the threshold, confirms with a snackbar, and springs back. Reorder mode and the queue do not use these swipes. TalkBack offers the same actions. English and Persian.
- Settings opens as rounded cards with a coloured icon for Playback, Library & folders, Appearance, Sources, Telegram, Privacy, and About. A search field at the top finds a setting by its English or Persian title, including ي and ی, and opens that screen with the row highlighted. Choices with a few options use segmented buttons, and switches stay on the whole row. English and Persian.
- A song’s more button, and a long-press on the song, opens one bottom sheet: cover, title, artist, and a blurred cover on Android 12 and later. The actions are Play next, Add to queue, Add to playlist, Favorite, Go to album, Go to artist, Hide from library with Undo, Share for a file on the phone, and File info. Go to folder stays hidden until that screen exists. From the queue the sheet also has Remove, Move up, and Move down. A Telegram song that is not on the phone has no Share. English and Persian.
- Library opens with a Liked Songs tile that shows how many songs you have liked, then a list for Playlists, Artists, Albums, Songs, Folders, Telegram, and Recently played. The top of that screen is reserved for pinned folders. English and Persian.
- The queue has Shuffle, Repeat, Autoplay, and Stop at end of queue. Autoplay is on until you turn it off. Off stops when this list ends. Stop at end of queue stops after the last queued song, even if Repeat is set to all, and then turns itself off. The queue shows Now playing, Next in queue, and Continuing from the album, playlist, or folder you started, with Save and Clear. Save makes a playlist in the order you see; Clear drops the rest of that list and keeps the current song. English and Persian.
- Settings, Playback, Lyrics source stays Offline only until you choose Offline + online (LRCLIB). Online lookup runs only when the song has no lyrics on the device. It sends the title, artist, album, and duration to lrclib.net, saves the result on the device, and the lyrics view credits LRCLIB. A network failure stays on the empty lyrics screen. English and Persian.
- Now Playing opens as a full-screen sheet from the mini player. Drag the handle down, or go back, to close it. Swipe the cover for the next or previous song. Lyrics, audio output, and the queue are the bottom row. The more menu has the sleep timer, album, artist, playlist, share for a song on the phone, and speed and pitch. Synced lyrics keep the current line large and follow playback; tap a line to jump there. English and Persian.
- Settings, Appearance, Colors from artwork is on until you turn it off. Album, artist, playlist, folder, and chat screens, and Now Playing, take a gradient from the cover and show a blurred cover behind the header. Artwork blur sets how strong that blur is. Reduce motion can follow the system, stay on, or stay off. Titles on those gradients keep readable contrast. English and Persian.
- Settings, Sources, can list music the official Telegram app already saved in its private folder. This needs Shizuku, it is optional, and it only reads those files. Nothing is copied or downloaded. If Shizuku is not running, those songs stay in the library and say to start Shizuku before they play. English and Persian.
- Music Telegram already saved on this device shows up without signing in. Settings, Sources lists Music/Telegram and Download/Telegram, other Telegram apps under Android/media, and a placeholder for private downloads. Home can open that screen once. Songs can filter to tracks with no artist or album. English and Persian.
- The first launch asks for music access before Home: “Nava needs access to your music”, then one Allow button. If access is still missing, Home and Library show the same request. A full rescan is in the Library menu and in Settings, Library & folders, with Cancel, “Scanning… N songs”, and “Found N songs”. Settings, Library & folders, Scan report shows the last scan time and how many rows were seen, dropped, and kept. Pull down on Songs to scan again. English and Persian.
- Settings, Theme, has a live preview of the mini player and a library row. Mode is System, Light, Dark, or Black. Black is the AMOLED background. Palettes and accent swatches stay, including Nava green `#1DB954`. Device colors stays hidden below Android 12. Colors from artwork and its blur strength, corner radius (Compact, Default, Rounded), and glass intensity apply immediately and stay after the app is closed. The home-screen widget uses those colors and the corner radius. English and Persian.

### Changed
- Sorting songs uses a glass menu. The chosen order has a check, and a switch flips ascending and descending. Play count and Last played are saved with the other song orders. Changing the sort still returns the list to the top. Folders uses the same menu for its existing orders. English and Persian.
- The bottom bar is a floating glass pill: Home, Library, and Folders, with a separate Search button. Settings is a gear on the Home and Library top bars. The mini player floats above that pill, tinted from the artwork, and a sideways swipe skips toward the layout end or start. English and Persian.
- Hide duplicates is on unless you turned it off. A new install, and an install that never stored the switch, hide extra copies. A switch you set to off stays off.
- The Songs list returns to the top when the sort or the Telegram filter changes. Opening the list again keeps the place you had scrolled to.

### Fixed
- Settings section cards are buttons for TalkBack, so each section is announced with its title and can be activated from the card.
- TalkBack on/off state for queue pills, shuffle, sleep-timer fade, Telegram sources, and crash reports says On or Off (روشن or خاموش). Those labels no longer pick up Compose’s English pseudolocale text. English and Persian.
- The Library Folders tab lists each paged music folder.
- Cold start keeps the library database, the settings file, and Telegram off the main thread until the first frame is on screen. The first music scan waits for that frame. Folder lists are paged, and song durations are reused while a list scrolls. Debug builds log `time-to-first-frame` and `time-to-library-ready` under the logcat tag `NavaPerf`.
- A selected Telegram chat or channel lists its songs. Audio sent as a file is included when its type is audio, or when the type is missing and the name is an audio file. A photo or PDF is not listed as a song. A file already on the device, including one Telegram has finished downloading, plays from that file. Each source shows Syncing, Synced N songs, or an error with Retry. English and Persian.
- An artist credit that uses a Persian comma, including one with no space before the comma, is split into the main artist and the featured artists.
- Tapping the current Home, Library, or Folders tab returns to that tab’s start. Tapping it again scrolls that list to the top. Each tab keeps the screens opened there. Back moves inside the tab, then to Home, then leaves the app. The Search button opens the field with the keyboard up. Back hides the keyboard before leaving Search. A recent search is saved when the query is submitted or a result is opened, not on each letter.
- On-device music on Android 13, 14, and 15 (including HyperOS) is indexed after music access is granted. The scan reads every storage volume, keeps audio whose duration is missing or still zero, and keeps audio in public folders even when the store did not mark it as music. A blank artist or album, and the store’s “&lt;unknown&gt;”, show as Unknown artist and Unknown album. English and Persian.
- Debug lint no longer stops on the generated TDLib `TdApi.java` source. That file is compiled as a generated source and is not passed to lint.
- A settings switch turns on or off when you tap the row, not only the switch itself. A disabled row does not change. TalkBack treats the row as one switch.
- Hidden items is its own screen, with Unhide and Unhide all. Settings, Music folders, shows a Hidden items row and a count above the folder list. Library, Folders, opens the same screen from the top bar. English and Persian.

## [0.7.0] - 2026-10-29

### Added
- Library has a Folders tab in the same row as Albums and Playlists. A folder shows its name, a shortened path, the song count, and up to four album covers. Sort by name (A–Z or Z–A), song count, or recently added. The choice is saved. Opening a folder plays its songs in file-name order (2 before 10), with Play, Shuffle, and the usual song actions. Only folders allowed by the Music folders rules are listed. English and Persian.
- Hide a folder or a song from the library index. Hidden folders include everything under them. Songs, albums, artists, folders, search, Home, smart playlists, Play, Shuffle, and Android Auto skip them. A playlist keeps the row and leaves it out of the queue. Settings, Music folders lists them, with Unhide and Unhide all. English and Persian.
- Library Folders pins Telegram. Groups use the chat or channel title when that message is known, otherwise the Telegram download folder. Each group has a count and Play and Shuffle. Songs has a Telegram chip. A file already on disk is played from that file and is not downloaded again.
- The Songs sort menu can sort by folder. Songs are ordered by folder path, then file name, and each folder name is shown as a group header while that sort is selected. The choice is saved.

### Changed
- Home shelves show one copy of a song even when Hide duplicates is off. A repeated track is kept once, at its most recent row. A duplicate cluster is kept as the preferred copy. Most played adds the play counts of the merged rows, and each shelf is filled back up to its limit after duplicates are removed.
- Settings opens as six categories: Playback, Library & folders, Appearance, Telegram, Privacy, and About. Music folders is its own list: a shortened path, a song count, and one Default / Included / Excluded control per folder, plus search and SAF add-folder. Appearance and the crash-report switch appear once. Preset and accent themes use that accent for secondary and tertiary as well as primary. English and Persian.
- Home “Jump back in” is an equal-width two-column grid. Each tile has 56 dp artwork, a bold two-line title, and the same width as its pair. A leftover tile spans the row.
- Song lists, including Recently added, load embedded artwork, then the album-art content URI, then the note placeholder.
- An empty Search shows recent searches (up to 10, with remove and clear) and large browse tiles for Artists, Albums, Folders, Telegram, and Playlists. The field is a filled rounded bar. English and Persian.

### Fixed
- Telegram sign-in with the app's own keys opens on the phone number. The API key form is not shown. Custom keys are under Settings, Telegram, Advanced. Clearing them uses the built-in keys again. A build without keys still asks for them.
- Hide duplicates now hides a second on-device copy of the same song, including two files with the same tags or the same size and file-name titles. Song lists, album and artist pages, search, Home, and counts show one row.
- The playback notification, lock screen, and Android Auto show the song title instead of the internal id.
- Telegram's native library loads once, and only after a saved sign-in or the first time you open Telegram.
- The first launch uses the dark theme: green accent and a near-black background. A theme you already chose is kept.
- Settings help under each item is one short line, in English and Persian.

## [0.6.1] - 2026-10-28

### Changed
- Release builds now carry the project's Telegram app keys (`TELEGRAM_API_ID`, `TELEGRAM_API_HASH`) from `~/.nava-keys/telegram.properties`, outside the repository. Telegram sign-in starts at the phone number; the credential screen stays as an advanced override. No code changes since 0.6.0.

## [0.6.0] - 2026-10-28

### Added
- Build-time Telegram keys: `TELEGRAM_API_ID` and `TELEGRAM_API_HASH` from `~/.nava-keys/telegram.properties` (outside the repository) go into `BuildConfig` for debug and release. With them, sign-in starts at the phone number; the credential screen stays as an advanced override. Without the file the build works and asks at runtime.
- Music Telegram already saved on the device is reused. Nava does not download that track again. The library row is labeled Telegram (downloaded), in English and Persian. Spec: `docs/specs/telegram-downloads-reuse.md`.
- Store listing text in English and Persian under `fastlane/metadata/android/` (title, short and full description, and a changelog for versionCode 5). Icon, feature graphic, and phone screenshots are still missing. See `docs/release/store-listing.md`.
- Draft F-Droid recipe in `docs/release/fdroid.md` (not submitted). `verifyFossGoogleFree` fails the foss release runtime classpath if it resolves Firebase, Play services, Play, or ML Kit. `check` depends on that task.
- ReplayGain can normalize tracks that have no ReplayGain tag. The first play measures integrated loudness; a later play applies it toward −18 LUFS. The switch is on by default and stays disabled while ReplayGain is off. English and Persian.
- Android Auto can browse Home, playlists, albums, artists, songs, and favorites, and can search. Playing a song starts that album, playlist, or list. The `foss` build does not add Play services. See `docs/features/android-auto.md`.
- TalkBack: button roles on custom rows, on/off state on switches and shuffle, state text on sliders, and a description on placeholder artwork. Checklist in `docs/accessibility.md`.
- Release checks: English/Persian string parity, WCAG AA contrast for built-in themes, and a repository hygiene test for secrets, keystores and native libraries.
- Privacy policy in Settings > About, in English and Persian. The same text is in `docs/PRIVACY.md`, and one row opens that page.
- Home-screen Now Playing widget: title, artist, artwork, and previous, play/pause, and next. A tap opens Now Playing. English and Persian.
- Release builds install a baseline profile on first launch (both flavours). A seed profile covers startup, Home, and Library. Generate the full profile on a device with the tasks in `docs/performance/baseline-profile.md`.
- Now Playing can show lyrics from a sidecar `.lrc` file (same name, `.lrc` or `.LRC`) or from the audio file (ID3 USLT/SYLT, Vorbis `LYRICS` and `UNSYNCEDLYRICS`, MP4 lyrics). Synced lines follow playback and a tap seeks. Plain lyrics scroll. English and Persian. Telegram tracks and online lookup are not included.

### Changed
- Agent rules, skills and release docs consolidated.
- Dark-first Nava preset is the default: near-black surfaces, one green accent, and bold titles. Home uses a greeting, compact recent tiles, and large square shelves. The mini player is a floating card tinted from the artwork. Now Playing and album, artist, and playlist headers fade that accent into the background. Lists show a skeleton while they load, and the shimmer stops when animations are off. Ink and the other presets, including light mode, stay available. English and Persian.
- Dark accent colors are mixed a little further toward white so text on the accent meets WCAG AA (4.5:1). Light accents are unchanged.
- Playlist detail loads tracks with Paging 3, ordered by position. Play, shuffle, and play from a row still use the whole playlist. Reorder loads every row only while editing. Smart playlists page in the list as well. English and Persian.

### Fixed
- Release builds failed in `expand*ArtProfileWildcards`: the seed baseline profile used flags on class rules. Class rules are now plain, with a wildcard method rule per class.
- Player and Telegram modules pass Android lint with no errors (Media3 opt-ins, session error codes).
- An armed sleep timer survives process death. Time still left is restored, including the fade over the last 30 seconds. A timer that already expired is cleared and playback is not started. End of track comes back only for the same track.

## [0.5.0] - 2026-10-28

### Added
- Sleep timer on Now Playing: 5, 10, 15, 30, 45, 60, or 90 minutes, a custom length, or the end of the current track. Optional fade over the last 30 seconds, on top of ReplayGain and crossfade. Add 5 minutes or cancel from the countdown chip. The last duration and fade choice are remembered. English and Persian.
- Home is the first tab. It greets by time of day and shows Jump back in, Recently played, Most played (last 30 days, then all-time), Recently added, Favorites, Your playlists, and daily mixes built on the device from top artists. Empty shelves stay hidden. A new library offers a scan and Telegram. English and Persian.
- Library songs, albums, and artists load with Paging 3. Play all and shuffle on the songs tab use every song that matches the current filter and sort, not only the rows already on screen. English and Persian.
- Crossfade in Settings > Audio: off, or 1–12 seconds (default off). Off keeps gapless playback. An equal-power volume ramp fades the end of a track into the next one. Tracks that share an album title are not faded. English and Persian.
- ReplayGain tags from local files (`REPLAYGAIN_TRACK_GAIN`, `REPLAYGAIN_ALBUM_GAIN`, and peaks when present). Track or album mode, preamp, and clipping prevention set the player volume. No tag stays at unity. Unchanged files are not re-read; the first scan after this update reads tags once.
- Settings for audio (ReplayGain mode, preamp, clipping prevention, equalizer, skip silence, speed, and pitch), library folders and minimum track length, pause when headphones unplug, clear search history, and clear play history. About shows the version, the GPL-3.0-or-later licence, a credit, the source repository, and an open-source notice. English and Persian.
- Drag-to-reorder scrolls a long list when the dragged row nears the top or bottom edge.
- Now Playing artwork gradient from the album's vibrant, dominant, or muted colour, with a play/pause scale, an animated play button, elapsed and remaining time, and haptic feedback on previous, play/pause, next, and favorite. Those animations are skipped when the system animator scale is off.
- Mini player tinted from the same colour, with a progress line. Swipe sideways to skip (the direction follows layout direction), and swipe up or tap to open Now Playing. The artwork is a shared element. Predictive back closes Now Playing.
- Queue drag to reorder, swipe to remove, and the song menu (play next, add to playlist, favorite, remove). Move up and down stay in the menu and as accessibility actions.
- Playlist drag to reorder through the same list component, saved with the existing playlist move. Move up and down stay for accessibility.
- Empty, loading, and error states with an icon, a title, and a short hint on the library tabs, album, artist, and playlist screens (English and Persian).

### Changed
- Search song results use Paging 3. The old 100-row cap is gone. Prefix matches still rank before infix matches.
- Audio files sent as documents (audio MIME type) are imported with audio messages. Forwarded audio is included because Telegram still reports it as audio.
- Closing the player cancels the Telegram download for the file that was playing. Other queued files are not reprioritized.

### Fixed
- Pause when headphones unplug applies as soon as the switch changes, including while playback is already running.
- Equalizer presets and bands can show in Settings before playback starts. A device without an equalizer leaves the control off and playback continues.
- The Room database is no longer opened on the main thread during startup. StrictMode stays on in debug builds.
- A failed library scan shows an error with retry when that tab has nothing to list.
- Telegram playback waits on TDLib's downloaded prefix, not the on-disk file length, and a seek outside that prefix starts a new download. A timeout or a failed download is reported to the player instead of hanging, and closing playback cancels the wait.
- The Telegram chat list loads the main and archive lists past the first 100 chats, drops duplicate ids, and can be filtered by title. A failed load shows an error with retry (English and Persian).
- If this device had a Telegram session and the session is closed, asks for a phone number again, or the stored credentials are gone, Telegram tracks, Telegram favorites, and sync cursors are removed. A fresh install that never signed in is left alone.
- Telegram sync resumes from the saved cursor, waits out flood-wait, keeps already imported tracks when a chat fails, and imports at most two chats at once.

## [0.4.0] - 2026-10-28

### Added
- Opt-in crash reports for the Google Play (gms) build through Firebase Crashlytics: off by default and switched on under Settings > Privacy (English and Persian). Turning it off deletes unsent reports.
- Sanitized non-fatal reports for scan and playback errors: error type and stack only, with no messages, paths or titles.
- docs/RELEASING.md: upload key, signing lookup, Firebase setup, bundles and versioning.
- docs/ROADMAP.md: versioned plan to 1.0 with measurable release criteria, plus feature specs in docs/features/.
- Queue context: tapping a song plays it inside the list it came from (songs, album, artist or search results) as one gapless Media3 playlist.
- Next-up rule in Settings > Playback: same list (default), same album, same folder, file-name order or whole library.
- Play next and Add to queue in each song's overflow menu, with a confirmation snackbar (English and Persian).
- Songs sort by title, artist, album, date added, duration or file name, ascending or descending, saved with DataStore. File names sort naturally (track2 before track10).
- Resume: the last queue (up to 5,000 items), index and position are saved every 5 seconds and on pause, and restored paused on the next launch.
- Scan progress bar in the library (`Scanning x / y`), in English and Persian.
- StrictMode thread and VM policies in debuggable builds.
- Playlists data layer: create, rename, delete, reorder and add tracks (duplicates of the same cluster are skipped), stored in the database.
- Favorites per duplicate cluster, so hearting one copy marks every copy. Telegram logout clears only Telegram favorites.
- Play counts and history: a play counts once per visit after min(30 s, half the track). Stored on the device only.
- Built-in smart playlists: Recently played, Most played, Recently added, Favorites and Never played.
- M3U and M3U8 import and export. Import reports lines it could not match and never creates placeholder tracks.
- Playlists tab in the library: user playlists plus Favorites, Recently played, Most played, Recently added and Never played, with an empty state for each.
- Playlist screen: play, shuffle, remove and move up or down. Rename and delete ask for a name or confirmation. Delete does not remove audio files.
- Add to playlist from the song menu, including a new playlist. A favorite action is on that menu and a heart is on Now Playing.
- M3U import and export through the system file picker, with a snackbar for the match and skip counts (English and Persian).
- Telegram sign-in under Settings > Telegram through official TDLib: your own api_id and api_hash, phone number, login code and 2FA password, with a flood-wait countdown and log out (English and Persian).
- Telegram music sources: after sign-in, Settings > Telegram lists chats and channels with toggles. Selected chats are imported into the library and streamed through a Media3 data source (`nava-tg://file/<fileId>`). Copies that share a file unique id, or that match a local file on size, duration and title, are grouped, and playback prefers the local file. Log out removes Telegram tracks, Telegram favorites and the sync cursors.
- Optional :android:telegram module: builds against prebuilt TDLib Java/JNI artifacts kept outside the repository, or as a stub when they are absent. tools/build-tdlib-android.sh rebuilds them reproducibly.

### Security
- Telegram api_id and api_hash are entered at runtime, never bundled, and stored encrypted with an AndroidKeyStore AES-GCM key in no-backup storage. Backup and device-transfer rules exclude TDLib data.
- google-services.json is copied in at build time from outside the repository and is never committed. The foss build stays free of Google and Firebase code.

### Fixed
- First launch no longer freezes or crashes after granting access: the MediaStore scan and file hashing run on a background dispatcher instead of the main thread.
- Overlapping scans from the library screen and the MediaStore observer are serialized; a request during a running scan becomes a single follow-up.

### Changed
- Database schema v3 with an explicit migration from v2. The unused v2 playlist and play-stats placeholder tables are replaced; library data is kept.
- Library scans are incremental: unchanged files keep their stored hash, and on Android 11+ an unchanged MediaStore generation skips the scan.
- Scan results are written in batches of 500 rows and hashed in batches of 100, with deduplication once at the end.


## [0.3.0] - 2026-10-27

### Added
- Theme engine: light, dark and system modes, AMOLED pure black, preset palettes and an accent picker, applied instantly and saved with DataStore.
- Material You dynamic color on Android 12 and later.
- Optional Now Playing colors taken from the album art (androidx palette).
- Appearance section in Settings, in English and Persian.
- Local scans compute the fast content hash so level 2 duplicate detection fires for local files.

## [0.2.0] - 2026-10-27

### Added
- Album art from MediaStore loaded with Coil 3, with a placeholder fallback.
- Search screen over songs, albums and artists with Persian/Arabic-insensitive matching (folded, indexed columns; prefix matches first).
- Duplicate detection levels L1-L3 (same Telegram file, same size and fast hash, same normalized title/artist and duration) with a preferred copy per group.
- Settings screen with a persisted Hide duplicates switch (DataStore).
- Release build with R8 code and resource shrinking, arm64-v8a only by default, signed with a key kept outside the repository.

### Changed
- Database schema v2 with a 1 to 2 migration that keeps existing data.

## [0.1.0] - 2026-10-27

### Added
- Room KMP database schema v1 with library repository and Koin dependency graph.
- MediaStore scanner for on-device music with runtime permission flow.
- Queue manager (shuffle, repeat off/all/one, move, remove, jump) and a Media3 `MediaSessionService` for background playback with a media notification.
- Material 3 "Ink" light and dark theme.
- Library screen with Songs, Albums and Artists tabs, album and artist detail screens.
- Mini player, Now Playing screen with seek bar and transport controls, and a queue sheet.
- English and Persian (RTL) strings.
- Gradle build with version catalog and `build-logic` convention plugins (`nava.kmp.library`, `nava.android.app`, `nava.android.library`, `nava.compose`).
- Kotlin Multiplatform module graph: `:shared:model`, `:shared:database`, `:shared:settings`, `:shared:dedup`, `:shared:library`, `:shared:player:api`, `:shared:local`, `:shared:telegram:api`, `:shared:ui:designsystem`, `:android:player`, `:android:local`, `:android:app`.
- Android app shell `io.github.sirtypeofficial.nava` with `foss` and `gms` flavors, minSdk 26, and backup rules that exclude TDLib and secure storage.
- Debug-only Telegram credential prefill from `local.properties` or environment variables; release builds carry no credentials.
- Domain model types, `CopyId` helpers and `TextFold` with Persian/Arabic folding.

### Changed
- TDLib pin set to 1.8.69 at commit `0e88653dcbf4e44c73cb655a05b58cd749a91169`.
