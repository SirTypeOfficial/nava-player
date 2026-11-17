# Home

Milestone: 0.7.0. Implemented in p12. Now Playing motion that already shipped stays in `docs/features/now-playing-ui.md`.

## Purpose

Home is the first destination on the floating glass pill (Home, Library, Folders, plus a separate Search button). It greets the listener and shows a short, fixed set of shelves from the on-device library. Nothing is loaded from the network. A gear at the top end opens Settings. The list is padded above the pill and the mini player. Each pill destination keeps the screens opened from it. Tapping the current one returns to its root, and tapping that root again scrolls the list to the top.

## Shelves

Empty shelves are omitted. Order, when a shelf has items:

1. Pinned folders — the folders and Telegram groups you pinned, in your order. This shelf is always first when it has something to show. A hidden or excluded folder is omitted. The cards match Library: collage, Play, Shuffle, reorder, unpin, and add to home screen.
2. Jump back in — up to 6 recently played albums and playlists, shown as equal-width pairs (at most 8). An odd last tile spans the row.
3. Recently played — up to 12 tracks.
4. Most played — play events in the last 30 days. If that window is empty, all-time play counts.
5. Recently added — by scan or import time, up to 12 tracks.
6. Favorites — up to 12 tracks.
7. Your playlists — non-empty smart playlists, then user playlists.
8. Made for you — up to 4 daily mixes, one per top artist.

A daily mix is that artist's tracks, then tracks that share an album or a genre, in that order. The same input always builds the same mix. Genre is honoured when the snapshot has one. The database does not store genre yet, so today's mixes add same-album tracks only.

A library with no tracks and no playlists shows one empty state: scan this phone, or open Telegram.

Home shelves always show one row per song, whether or not Hide duplicates is on. `dedupeHomeShelf` drops a repeated track id and keeps the latest row, and it keeps one copy from a duplicate cluster (the preferred copy). Most played adds the play counts of the rows it merges. The loader records a cluster's play count once, so that sum does not count the same plays twice. Each shelf is filled to its limit after the collapse.

## Behaviour

The greeting uses the device zone offset and an injectable clock. Morning is 05–11, afternoon 12–16, evening 17–21, and night is every other hour. The expanded title uses the bold headline style. Jump back in is a non-lazy two-column grid inside the home list: each tile is `surfaceContainerHigh`, 6 dp corners, 8 dp gaps, a 56 dp artwork flush to the start, and a bold two-line title. `jumpBackPairs` keeps every row full; a leftover tile spans instead of sitting in a half-width cell. The other shelves are horizontal rows of square cards with 8 dp artwork, a bold title, and a secondary subtitle. Shelf titles are bold. The first load shows `HomeSkeleton` instead of a spinner. Shelf entrance uses `MotionEmphasizedMs` and is skipped when the animator scale is off.

Tapping a track plays that shelf. Tapping a mix plays the mix. Tapping an album or playlist opens it. Long-press on a track opens the song menu (play next, queue, favorite, add to playlist). Album rows have no separate menu.

Shelf building is one snapshot on the injected IO dispatcher. Lists use stable keys. The top gradient reuses the artwork accent helper. Press scale and the first-load shelf motion are skipped when the animator scale is off. Copy is English and Persian.

## Tests

- `HomeDedupeTest` — repeated id, preferred cluster copy, summed play counts, limit refill, stable order.
- `HomeShelvesTest` — order, limits, hidden shelves, mix order, greeting, one copy per cluster.
- `HomeJumpLayoutTest` — pair widths and the spanning odd tile.
- `HomeRepositoryTest` — a recorded play shows up on the recent shelf.
- `HomeViewModelTest` — snapshot, play, empty, failure, scan permission.
- `ShellBackStackTest` — reselect pops to the tab root, switching restores each stack, root reselect counts a scroll, and back leaves Home only from Home.
- `SearchRepositoryTest.searchPagesPastTheOldCapAndKeepsRankOrder` — more than 100 hits, prefix before infix, paged with the existing cursor source.

## Still open

Baseline profile generation. Shared-element moves from these cards into album or Now Playing. A persisted genre column.
