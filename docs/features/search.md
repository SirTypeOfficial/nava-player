# Search

Milestone: 0.7.0. The indexed search itself shipped earlier. This page is the empty state and the artwork on result rows.

## Empty query

The field is a filled pill. It takes focus and the keyboard opens. A clear control shows while the query is not empty. With an empty query the screen shows submitted queries only, when any exist. Each row has a history icon, the query (tap runs it again), and a trailing remove control. Clear drops the whole list. A query is stored only when the keyboard Search action is used or a suggestion is opened. Typing alone does not store it, and playing a result does not store it. History is newest first, separate from Recently picked, duplicates match without case or diacritics and move to the top, and the list is capped at 10. A one-time cleanup drops an older entry that is a strict prefix of a newer one (the keystroke chains already on disk).

There are no browse tiles and no picked songs on this screen. Recently picked stays a Library row. Search itself is the round button beside the pill, not a fourth item inside it.

## While typing

Results follow about 200 ms after the last letter, on a background dispatcher. Enter runs the search immediately and stores the query. Results stay grouped under Songs, Albums, and Artists. Song rows use the shared artwork loader: embedded picture from the media id, then the album-art content URI, then the note placeholder. Thumbnails are requested at 192 px and cached by media id and album id.

The folded title, artist, and album keys are built once per library change and reused. Playing a result still records Recently picked.

Matching uses the same cleaned title, artist, and album as the lists. A domain, @handle, or Telegram ad in the tag is not part of the match. Arabic ي and ك match Persian ی and ک. The stored tag is not changed.

## Tests

- `LibrarySearchIndexTest` — prefix ranks before a contains match; a duplicate can be hidden.
- `SearchRepositoryTest` — fold, junk tags, hide-duplicates, rank order, and the folded index is not rebuilt while the library is unchanged.
- `LibraryAudioSettingsTest` — recent-search cap, diacritic dedup, prefix cleanup, and removing one query.
- `SettingsRepositoryTest` — stored history round trip, including remove, and the one-time prefix migration.
- `SearchViewModelTest` — debounce and play; playing a result records a pick and not the typed query.
- `SearchQueryHistoryTest` — Enter stores the query and does not record a pick.
- `SearchFieldTest` — the field takes focus, the Search key submits, and back is consumed while the field or keyboard is up.
- `RecentlyPickedTest` — idle Search shows submitted queries, not picks or browse tiles.
