# Premium Now Playing and Home

Milestone: 0.7.0. S14 and the mini player already exist in a basic form (0.1.0). This spec is the visual and navigation pass.

## Purpose

Make playback and the home screen feel deliberate: dark-first, large type, artwork as the backdrop, and lists that stay smooth on a large library.

## Shipped in p6a

Now Playing draws a gradient from the artwork colour (vibrant, then dominant, then muted) over a blurred, darkened cover. The blur follows Settings, Appearance, Artwork blur. With Colors from artwork off, or with no artwork, the screen stays on the theme surface. The title colour meets WCAG AA. Reduce motion follows Settings: Follow system treats animator scale 0 as reduced. Play and pause scale the art and cross-fade the icon, unless Reduce motion is on, or it follows the system and the animator scale is 0. The seek row shows elapsed and remaining time. Previous, play/pause, next, and favorite trigger haptic feedback.

Now Playing is a full-screen sheet over the current tab (p33). A drag handle sits at the top. Dragging it down, or system back including a completed predictive-back gesture, closes the sheet and leaves playback running. The artwork keeps the shared-element move from the mini player and uses the large corner token. A horizontal swipe on the artwork skips: left is next in left-to-right, and right-to-left mirrors that. The swipe ticks the haptic. The title, a tappable artist, and favorite sit under the art. The seek row stays thin, with elapsed and remaining time. Shuffle, previous, play/pause, next, and repeat are one row. Lyrics, audio output, and the queue are the bottom row. Audio output opens the system output panel (the media-output panel on API 34, the volume panel from API 29, otherwise sound settings, and Bluetooth settings if that panel is not installed). The more menu has the sleep timer, go to album, go to artist, go to folder, add to playlist, share, and speed and pitch. Share is only there when the track is a file on the device. Go to folder opens the song’s folder, or the Telegram chat when the song is not on the phone. A hidden or excluded folder shows a snackbar instead. Speed and pitch write the existing playback settings, which the player already applies.

The mini player is a floating glass pill just above the navigation pill. Glass blur, scrim, and corner radius come from `NavaGlass` and `NavaShapes` (defaults match the shipped pill; below API 31 the blur is a scrim only). Its fill is the theme surface mixed toward the artwork colour (vibrant, then dominant, then muted), cached per album id and computed off the main thread. With no artwork it stays on the surface colour. A thin progress line keeps a 3:1 accent. A swipe toward the layout end skips next and a swipe toward the start skips previous, including in right-to-left layouts. The pill springs back and ticks the haptic when the swipe passes the threshold. A swipe up or a tap opens Now Playing, and the artwork is a shared element. The pill is hidden when nothing is queued. System back, including predictive back, pops Now Playing.

The queue is one list: long-press the handle to drag, swipe a row to remove it, and open the song menu for play next, add to playlist, favorite, and remove. The red Remove background and its label are drawn only while that swipe is in progress, including the dismiss animation. At rest the row shows the title and artist. Move up and down stay in that menu and as accessibility actions. Playlist detail uses the same handle and persists with `PlaylistRepository.move`.

Home shipped in p12 (`docs/features/home.md`). Lyrics on Now Playing shipped in p15 (`docs/features/lyrics.md`). The checked-in baseline seed covers startup, Home, Library songs, and Now Playing (`docs/performance/baseline-profile.md`). A device-generated profile is still open. Library songs, albums, artists, and folders use Paging 3. Search songs are paged the same way and are no longer capped at 100. Playlist detail stays one list so drag-to-reorder can see every row. Dragging does not auto-scroll a long list. List artwork is decoded at thumbnail size, off the main thread, with crossfade off.

## Screens

- Home (p12): Jump back in, Recently played, Most played, Recently added, Favorites, Playlists, Made for you. Telegram is the empty-library action, not its own shelf.
- Now Playing (S14)
- Mini player
- Library and playlist lists that can grow past a few hundred rows

## User flows

1. Cold start with a library opens Home. Empty shelves are omitted. A library with no tracks explains that a scan or a Telegram import fills Home.
2. The user swipes the mini player up, or taps it, and lands on Now Playing. The artwork is the shared element. Predictive back and the system back gesture return to the previous screen and the mini player.
3. Now Playing is edge-to-edge. The artwork fills the top. A gradient from the artwork color keeps the title and controls readable. Transport controls, seek, favorite, and queue stay on the bottom.
4. Loading shows a placeholder, not a spinner that covers the last good title. Errors use the UF-14 pattern: what failed, and one retry action. Empty Home explains that scans and Telegram import fill the shelves.
5. Haptics fire on play/pause and on favorite. They follow the system haptic setting.
6. Library songs, albums, and artists use Paging 3. Scrolling does not load every row's artwork at once. Chat audio and playlist detail are still open.
7. A release build ships a baseline profile that covers Home, library scroll, and opening Now Playing.

## Edge cases

- No artwork: the gradient uses the theme surface. Text still meets WCAG AA.
- Font scale at 200% does not clip the title or the transport controls. Controls stay at least 48 dp.
- RTL: the seek direction and the shared-element transition still move with the gesture. Play next and queue icons do not swap meaning.
- AMOLED dark: the gradient may fade to black. Light theme is supported. The default theme is dark.
- Predictive back is cancelled if the user reverses the gesture. The mini player does not duplicate.
- Paging: a row deleted by a scan disappears on the next page load without crashing the list.

## Acceptance criteria

- Home shelf order is Jump back in, Recently played, Most played, Recently added, Favorites, Playlists, Made for you. Empty shelves are hidden.
- Mini player swipe and tap both open Now Playing. Back returns to the source screen.
- Contrast of title and controls on the gradient meets WCAG AA in every preset, including AMOLED and artwork colors. A test checks token pairs, not a screenshot.
- Empty, loading, and error states exist for Home and Now Playing, in English and Persian, with TalkBack labels on every control.
- A list test feeds more rows than one page and asserts only the requested page is loaded.
- Baseline profile generation is a documented Gradle task and the profile file is produced for the release variant.

## Tests

- `HomeSectionOrderTest` on the view-model state.
- Compose semantics test: mini player click opens the Now Playing sheet; back closes it; Lyrics, audio output, and queue stay labelled. `PlayerSheetLogicTest` checks the artwork swipe, including right-to-left.
- `ContrastTest` extended for the gradient fallback and artwork-on-primary pairs.
- Paging source test: page size, and a deletion does not duplicate keys.
- Font-scale and RTL semantics checks on S14 (title visible, controls labeled).
