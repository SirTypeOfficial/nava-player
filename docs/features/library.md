# Library

Milestone: 0.7.0. The Folders tab and folder sort landed in p29. Song, album, and artist browsing already shipped.

## Tabs

The library tab row is Songs, Albums, Artists, Folders, and Playlists. Folders lists each folder that contains songs and is still allowed by the Music folders include and exclude rules. An empty include list keeps every folder that is not excluded. A folder in both lists is excluded.

Each row shows:

- Artwork: a 2×2 collage of up to four distinct album covers. One cover is shown on its own. If a folder has no album art, the first embedded cover is used, otherwise the note placeholder.
- The folder name, which is the last path segment.
- A shortened parent path on the second line.
- The song count.

The sort menu is Name A–Z (the default), Name Z–A, Song count (most songs first), and Recently added (newest song in the folder first). Comparison is locale-aware and case-insensitive. The choice is stored in settings.

Tapping a folder opens its songs, sorted by file name so that 2 comes before 10. Play and Shuffle start that list. Each row has the usual song actions.

## Song sort

The Songs tab sort menu adds Folder. Songs are ordered by folder path, then by file name. While Folder is selected, a header with the folder name starts each group. This choice is stored with the other song sorts.

## Tests

- `LibraryFoldersTest` — counts, newest song, distinct covers, include/exclude, name and count sorts, natural file-name order, group headers.
- `LibraryViewModelTest` — the Folders tab, excluded folders, and saved folder and song sorts.
- `SettingsRepositoryTest.nextUpAndSongSortRoundTrip` — folder sort and the Folder song sort survive a restart.
