# Now Playing widget

Milestone: 0.5.0. A home-screen widget shows the current track and the transport controls.

## Behavior

- The picker offers a 2×1 widget. The user can resize it horizontally and vertically.
- Wide layouts show the title and artist. Album art is shown when the file can be read. Otherwise a note icon is shown.
- Previous, play/pause, and next control the session. With an empty queue, play asks the playback service to resume the last queue.
- A tap on the widget body opens Now Playing. The transport buttons do not open the app.
- The playback service publishes updates. If no widget is placed, it does not read the library for the widget.

## Where it lives

- `WidgetState` and `PlaybackWidgetBridge` in `:android:player` map playback to the text and decide when to publish.
- `NavaNowPlayingWidget` (Glance 1.2.0) draws the widget. `GlanceNowPlayingWidgetSink` stores the state and refreshes Glance.
- `widgetModule` is registered from `NavaApplication`. Both flavors use the same AndroidX artifacts. `foss` does not add Play services.
- `MainActivity` reads `EXTRA_OPEN_NOW_PLAYING` in `onCreate` and `onNewIntent`. `NavaApp` then opens the Now Playing screen.

Strings, English and Persian: `widget_now_playing_name`, `widget_now_playing_description`, `widget_nothing_playing`.
