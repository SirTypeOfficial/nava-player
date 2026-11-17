# Lyrics

Milestone: 0.5.0 playback, shipped in p15. Offline only. Now Playing already has the artwork accent (`docs/features/now-playing-ui.md`).

## Sources

Loaded when the listener opens Lyrics for the current track. Nothing is read during a library scan, and nothing is stored in Room.

1. Sidecar file next to the audio, same base name, `.lrc` then `.LRC`. Files larger than 256 KiB are skipped.
2. Embedded text from the first 256 KiB of the file, the same window as ReplayGain:
   - ID3v2.3 and ID3v2.4 `SYLT` when the time unit is milliseconds, otherwise `USLT`
   - Vorbis / FLAC `LYRICS`, then `UNSYNCEDLYRICS`
   - MP4 `©lyr` (`data` atom, UTF-8)
3. Telegram tracks have no lyrics. The sheet shows the empty state and does not open a file.

A sidecar wins over embedded text. Extracted tag text is capped at 64 KiB. The last result for each track and path is kept in a small in-memory LRU (24 entries), including a miss.

## LRC

`parseLrc` accepts `[mm:ss.xx]`, `[mm:ss:xx]` (the third field is a fraction, not hours), and `[mm:ss]`. Several stamps on one line become several lines. `[offset:+ms]` or `[offset:-ms]` is added to every stamp (a positive offset shows the line later). Other `[tag:value]` lines are dropped. A leading BOM and CR/LF are ignored. Blank edges of plain text are removed; a blank line in the middle stays. Synced lines are sorted by time, and equal times keep their original order. Text with no stamps is unsynced.

`currentLineIndex(lines, positionMs)` is a binary search. It returns the last line whose time is at or before the playhead, or -1 before the first stamp. Unsynced lines return -1.

## Now Playing

Lyrics open over the Now Playing sheet. The current synced line is large, bold, and full opacity in the on-colour. Other lines are smaller, at reduced opacity, and slightly blurred on API 31 and newer. Auto-scroll keeps the active line about one third of the way down the list. Tapping a synced line seeks. If the listener scrolls the list, auto-follow waits three seconds before it takes over again. Plain lyrics only scroll. Reduce motion skips the blur and jumps to the active line instead of animating. Each line uses the content text direction, so Persian and English can share a song.

Empty state title: "No lyrics found". Hint: put a `.lrc` file next to the song, with the same name. English and Persian, with content descriptions on the control, the close button, and seekable lines.

## Tests

- `LyricsParseTest` — stamps, offset, metadata, BOM, CR/LF, blanks, stable sort, binary search.
- `LyricsTagTest` — synthetic ID3, Vorbis, and MP4 bytes.
- `LocalLyricsReaderTest` — sidecar wins, oversized sidecar falls back, Telegram skips the read.
- `LyricsCacheTest` — a stored miss and LRU eviction.
- `NowPlayingViewModelTest` — load, cache, track change, plain text, empty, Telegram.
- `PlayerSheetLogicTest` — active-line follow pause, artwork swipe including right-to-left, and the menu.
- `NowPlayingSheetTest` — the sheet opens from the mini player, back closes it, and the three bottom buttons stay labelled at a large font scale.
- `LyricsParseTest.currentLineIndexBeforeFirstAndAfterLast` — playhead before the first stamp and after the last line.

## Still open

- Online lookup is not called.
- ID3v2.2, ID3 unsynchronisation, and tags past 256 KiB are missed until the file is read another way.
- SYLT in MPEG frames is ignored. MP4 freeform (`----`) lyrics atoms are not read.
- Word-level timestamps inside a line are left in the text.
- There is no user offset control; only the offset inside the file is applied.
- If scoped storage hides the sidecar path, embedded tags are the fallback.
