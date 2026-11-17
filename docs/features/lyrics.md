# Lyrics

Milestone: 0.5.0 playback, shipped in p15. Online lookup is optional and off by default (p33b). Now Playing already has the artwork accent (`docs/features/now-playing-ui.md`).

## Sources

Loaded when the listener opens Lyrics for the current track. Nothing is read during a library scan. File lyrics are not stored in Room.

1. Sidecar file next to the audio, same base name, `.lrc` then `.LRC`. Files larger than 256 KiB are skipped.
2. Embedded text from the first 256 KiB of the file, the same window as ReplayGain:
   - ID3v2.3 and ID3v2.4 `SYLT` when the time unit is milliseconds, otherwise `USLT`
   - Vorbis / FLAC `LYRICS`, then `UNSYNCEDLYRICS`
   - MP4 `©lyr` (`data` atom, UTF-8)
3. LRCLIB, only when Settings, Playback, Lyrics source is Offline + online (LRCLIB), and only after the offline read found nothing. Telegram tracks with no local file can use this path from title, artist, album, and duration. Offline only, the default, makes no request.

A sidecar wins over embedded text, and either wins over LRCLIB. Extracted tag text is capped at 64 KiB. The last result for each track is kept in a small in-memory LRU (24 entries), including a confirmed miss. A network failure is not kept, so opening lyrics again tries once more.

## LRCLIB

`GET https://lrclib.net/api/get?track_name&artist_name&album_name&duration` with the duration in rounded seconds. The user agent is `Nava/<versionName> (https://github.com/SirTypeOfficial/nava-player)`. The call runs on the IO dispatcher with an 8 second timeout. A 404 may call `/api/search?track_name&artist_name` once and keep the hit whose duration is within 3 seconds. `syncedLyrics` is preferred, then `plainLyrics`. `instrumental: true` shows Instrumental. The sheet adds "Lyrics from LRCLIB" when this source was used. English and Persian.

The response, including a miss, is stored under the app cache directory. A miss expires after 7 days. A found lyric stays until that metadata key changes. Nothing in the request is an account id or the audio file. A failure shows the same empty state as a missing file, with no toast.

## LRC

`parseLrc` accepts `[mm:ss.xx]`, `[mm:ss:xx]` (the third field is a fraction, not hours), and `[mm:ss]`. Several stamps on one line become several lines. `[offset:+ms]` or `[offset:-ms]` is added to every stamp (a positive offset shows the line later). Other `[tag:value]` lines are dropped. A leading BOM and CR/LF are ignored. Blank edges of plain text are removed; a blank line in the middle stays. Synced lines are sorted by time, and equal times keep their original order. Text with no stamps is unsynced.

`currentLineIndex(lines, positionMs)` is a binary search. It returns the last line whose time is at or before the playhead, or -1 before the first stamp. Unsynced lines return -1.

## Now Playing

Lyrics open over the Now Playing sheet. The current synced line is large, bold, and full opacity in the on-colour. Other lines are smaller, at reduced opacity, and slightly blurred on API 31 and newer. Auto-scroll keeps the active line about one third of the way down the list. Tapping a synced line seeks. If the listener scrolls the list, auto-follow waits three seconds before it takes over again. Plain lyrics only scroll. Reduce motion skips the blur and jumps to the active line instead of animating. Each line uses the content text direction, so Persian and English can share a song.

Empty state title: "No lyrics found". Hint: put a `.lrc` file next to the song, with the same name. The sheet has its own opaque background. The song title and artist sit under the Lyrics heading, with the cover when the track has one, and the empty message, loading indicator, or lyric lines sit below that block so they do not cover the title. Long titles ellipsize. English and Persian, with content descriptions on the control, the close button, and seekable lines.

## Tests

- `LyricsParseTest` — stamps, offset, metadata, BOM, CR/LF, blanks, stable sort, binary search.
- `LyricsTagTest` — synthetic ID3, Vorbis, and MP4 bytes.
- `LocalLyricsReaderTest` — sidecar wins, oversized sidecar falls back, Telegram skips the read.
- `LyricsCacheTest` — a stored miss and LRU eviction.
- `LrcLibParseTest` — synced, plain, instrumental, search within 3 seconds, one 404 search, no search on HTTP 500.
- `LyricsLookupTest` — sidecar and embedded before online, offline-only makes no call, cache hit, 7-day miss, network failure is not stored.
- `SettingsRepositoryTest.lyricsSourceDefaultsOfflineAndRoundTrips` — DataStore default and round trip.
- `FileLyricsCacheTest` — cache file round trip.
- `NowPlayingViewModelTest` — load, cache, track change, plain text, empty, Telegram, offline-only makes no call, online applies immediately, Telegram uses a cached online lyric.
- `PlayerSheetLogicTest` — active-line follow pause, artwork swipe including right-to-left, and the menu.
- `NowPlayingSheetTest` — the sheet opens from the mini player, back closes it, and the three bottom buttons stay labelled at a large font scale.
- `LyricsParseTest.currentLineIndexBeforeFirstAndAfterLast` — playhead before the first stamp and after the last line.

## Still open

- ID3v2.2, ID3 unsynchronisation, and tags past 256 KiB are missed until the file is read another way.
- SYLT in MPEG frames is ignored. MP4 freeform (`----`) lyrics atoms are not read.
- Word-level timestamps inside a line are left in the text.
- There is no user offset control; only the offset inside the file is applied.
- If scoped storage hides the sidecar path, embedded tags are the fallback.
