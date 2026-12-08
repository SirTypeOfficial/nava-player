# Home

Milestone: 0.7.0. Implemented in p12. Now Playing motion that already shipped stays in `docs/features/now-playing-ui.md`.

## Purpose

Home is the first destination on the floating glass pill (Home, Library, Folders, plus a separate Search button). It greets the listener and shows a short, fixed set of shelves from the on-device library. Nothing is loaded from the network. A gear at the top end opens Settings. The list is padded above the pill and the mini player. Each pill destination keeps the screens opened from it. Tapping the current one returns to its root, and tapping that root again scrolls the list to the top.

## Shelves

Empty shelves are omitted. Continue listening is first when there is something to resume. Pinned folders are next, or first when nothing is waiting to resume. Order, when a shelf has items:

1. Continue listening — one compact row for the last album, playlist, folder, or track, with that song's cover. It is shown only while nothing is playing, and only when that song is still in the library. One tap resumes that list at the last track.
2. Pinned folders — compact rows: cover (one artwork, or up to four), song count, parent path when the folder has one, Play, Shuffle, reorder, and unpin. A hidden or excluded folder is omitted. No songs in the library means this shelf stays hidden.
3. Recently played — up to 12 tracks, as compact rows.
4. New from Telegram — up to 12 recently added files whose path is a known Telegram tree. A normal Music folder does not appear here.
5. Recently added — phone files only, not the Telegram tree, up to 12 tracks.
6. Most played — play events in the last 30 days, or all-time counts when that window is empty.
7. Your top artists — up to 4 mixes, one per top artist.
8. Haven't heard in a while — tracks last played more than 30 days ago, up to 12.

An empty library shows one onboarding card: allow music access, scan, live scan progress, and a Shizuku action when Shizuku is installed but not ready. The card hides once any shelf has something to show. A scan that is still running can keep the small “Scanning… N songs” line.

A daily mix is that artist's tracks, then tracks that share an album or a genre, in that order. The same input always builds the same mix. Genre is honoured when the snapshot has one. The database does not store genre yet, so today's mixes add same-album tracks only.

A library with no tracks and no playlists shows one empty state: scan this phone, or open Telegram.

Home shelves always show one row per song, whether or not Hide duplicates is on. `dedupeHomeShelf` drops a repeated track id and keeps the latest row, and it keeps one copy from a duplicate cluster (the preferred copy). Most played adds the play counts of the rows it merges. The loader records a cluster's play count once, so that sum does not count the same plays twice. Each shelf is filled to its limit after the collapse.

## Behaviour

The greeting uses the device zone offset and an injectable clock. Morning is 05–11, afternoon 12–16, evening 17–21, and night is every other hour. The title sits in one top bar. Continue listening, pinned folders, and Recently played are compact rows whose art and height come from `navaHomeMetrics` (48dp art and 64dp row at comfortable density; the row never goes under 48dp). Other shelves are a horizontal row of smaller cards (112dp at comfortable density). A blank artist line is omitted. Shelf titles use the compact title style. `jumpBackPairs` still pairs an index range so a leftover spans a full row; Home does not draw that grid. The first load shows `HomeSkeleton` instead of a spinner. Shelf entrance uses the motion tokens and is skipped when motion is reduced.

Tapping a track plays that shelf. Tapping a mix plays the mix. Tapping an album or playlist opens it. Long-press on a track opens the song menu (play next, queue, favorite, add to playlist). Album rows have no separate menu.

Shelf building is one snapshot on the injected IO dispatcher. Lists use stable keys. The top gradient reuses the artwork accent helper. Press scale and the first-load shelf motion are skipped when the animator scale is off. Copy is English and Persian.

## Tests

- `HomeDedupeTest` — repeated id, preferred cluster copy, summed play counts, limit refill, stable order.
- `HomeShelvesTest` — order, limits, hidden shelves, Telegram versus a normal Music folder, continue listening, mix order, greeting, one copy per cluster.
- `HomeShelfVisibilityTest` — empty library shows onboarding, shelves appear only with data, pinned follows continue, two Music folders keep different parents.
- `ShellBackStackTest.homeContentReturnsAfterLibraryAndFolders` — Home’s composable is on screen again after Library and after Folders.
- `HomeJumpLayoutTest` — pair widths and the spanning odd tile.
- `HomeRepositoryTest` — a recorded play shows up on the recent shelf.
- `HomeViewModelTest` — snapshot, play, empty, failure, scan permission.
- `ShellBackStackTest` — reselect pops to the tab root, switching restores each stack, root reselect counts a scroll, and back leaves Home only from Home.
- `SearchRepositoryTest.searchPagesPastTheOldCapAndKeepsRankOrder` — more than 100 hits, prefix before infix, paged with the existing cursor source.

## Still open

Baseline profile generation. Shared-element moves from these cards into album or Now Playing. A persisted genre column.
