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

The Lyrics control sits beside favorite. The sheet uses the artwork accent on the active line and as a short gradient. Synced lyrics highlight the current line and scroll it into view; both the colour change and the scroll are instant when the animator scale is off. Tapping a synced line seeks. Unsynced lyrics scroll without a highlight. Each line uses the content text direction, so Persian and English can share a song.

Empty state title: "No lyrics found". Hint: put a `.lrc` file next to the song, with the same name. English and Persian, with content descriptions on the control, the close button, and seekable lines.

## Tests

- `LyricsParseTest` — stamps, offset, metadata, BOM, CR/LF, blanks, stable sort, binary search.
- `LyricsTagTest` — synthetic ID3, Vorbis, and MP4 bytes.
- `LocalLyricsReaderTest` — sidecar wins, oversized sidecar falls back, Telegram skips the read.
- `LyricsCacheTest` — a stored miss and LRU eviction.
- `NowPlayingViewModelTest` — load, cache, track change, plain text, empty, Telegram.

## Still open

- Online lookup is not called.
- ID3v2.2, ID3 unsynchronisation, and tags past 256 KiB are missed until the file is read another way.
- SYLT in MPEG frames is ignored. MP4 freeform (`----`) lyrics atoms are not read.
- Word-level timestamps inside a line are left in the text.
- There is no user offset control; only the offset inside the file is applied.
- If scoped storage hides the sidecar path, embedded tags are the fallback.
