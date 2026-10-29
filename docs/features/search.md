# Search

Milestone: 0.7.0. The indexed search itself shipped earlier. This page is the empty state and the artwork on result rows.

## Empty query

The field is a filled, fully rounded bar. A clear control shows while the query is not empty. With an empty query the screen shows:

1. Recent searches, when any exist. Each row has a history icon, the query (tap runs it again), and a trailing remove control. Clear drops the whole list. History is the existing settings preference, newest first, case-insensitive duplicates removed, capped at 10.
2. Browse. Large two-column tiles in palette colors: Artists, Albums, Folders, Telegram, and Playlists. Genres is included only when genre data exists; the database does not store genre yet, so that tile stays hidden. The label is black or white, whichever has the higher contrast on that swatch.

Artists, Albums, and Playlists open the matching library tab. Folders switches to the Folders destination on the bottom pill, then the songs in the chosen folder. Telegram opens the existing Telegram screen. Search itself is the round button beside the pill, not a fourth item inside it.

## While typing

Results stay grouped under bold Songs, Artists, and Albums headers. Song rows use the shared artwork loader: embedded picture from the media id, then the album-art content URI, then the note placeholder. Thumbnails are requested at 192 px and cached by media id and album id.

## Tests

- `SearchBrowseTest` — genre tile, palette index, label color.
- `LibraryAudioSettingsTest` — recent-search cap, dedup, and removing one query.
- `SettingsRepositoryTest` — stored history round trip, including remove.
- `SearchViewModelTest` — debounce and play (unchanged).
