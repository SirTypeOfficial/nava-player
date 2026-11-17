# Search

Milestone: 0.7.0. The indexed search itself shipped earlier. This page is the empty state and the artwork on result rows.

## Empty query

The field is a filled, fully rounded bar. A clear control shows while the query is not empty. With an empty query the screen shows:

1. Recent searches, when any exist. Each row has a history icon, the query (tap runs it again), and a trailing remove control. Clear drops the whole list. A query is stored only when the keyboard Search action is used or a song, album, or artist result is opened. Typing alone does not store it. History is newest first, duplicates match without case or diacritics and move to the top, and the list is capped at 10. A one-time cleanup drops an older entry that is a strict prefix of a newer one (the keystroke chains already on disk).
2. Browse. Large two-column tiles in palette colors: Artists, Albums, Folders, Telegram, and Playlists. Genres is included only when genre data exists; the database does not store genre yet, so that tile stays hidden. The label is black or white, whichever has the higher contrast on that swatch.

Artists, Albums, and Playlists open the matching library tab. Folders switches to the Folders destination on the bottom pill, then the songs in the chosen folder. Telegram opens the existing Telegram screen. Search itself is the round button beside the pill, not a fourth item inside it.

## While typing

Results stay grouped under bold Songs, Artists, and Albums headers. Song rows use the shared artwork loader: embedded picture from the media id, then the album-art content URI, then the note placeholder. Thumbnails are requested at 192 px and cached by media id and album id.

Matching uses the same cleaned title, artist, and album as the lists. A domain, @handle, or Telegram ad in the tag is not part of the match. Arabic ي and ك match Persian ی and ک. The stored tag is not changed.

## Tests

- `SearchBrowseTest` — genre tile, palette index, label color.
- `LibraryAudioSettingsTest` — recent-search cap, diacritic dedup, prefix cleanup, and removing one query.
- `SettingsRepositoryTest` — stored history round trip, including remove, and the one-time prefix migration.
- `SearchViewModelTest` — debounce and play; keystrokes stay out of history until submit or play.
- `SearchFieldTest` — the field takes focus, the Search key submits, and back is consumed while the field or keyboard is up.
