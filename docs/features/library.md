# Library

Milestone: 0.7.0. The Folders tab and folder sort landed in p29. Song, album, and artist browsing already shipped.

## Tabs

The library tab row is Songs, Albums, Artists, Folders, and Playlists. The bottom pill also has a Folders destination that opens the folder list as its own screen. A gear at the top end of Library opens Settings. Folders lists each folder that contains songs and is still allowed by the Music folders include and exclude rules. An empty include list keeps every folder that is not excluded. A folder in both lists is excluded.

Each row shows:

- Artwork: a 2×2 collage of up to four distinct album covers. One cover is shown on its own. If a folder has no album art, the first embedded cover is used, otherwise the note placeholder.
- The folder name, which is the last path segment.
- A shortened parent path on the second line.
- The song count.

The sort menu is Name A–Z (the default), Name Z–A, Song count (most songs first), and Recently added (newest song in the folder first). Comparison is locale-aware and case-insensitive. The choice is stored in settings.

Tapping a folder opens its songs, sorted by file name so that 2 comes before 10. Play and Shuffle start that list. Each row has the usual song actions.

## Song sort

The Songs tab sort menu adds Folder. Songs are ordered by folder path, then by file name. While Folder is selected, a header with the folder name starts each group. This choice is stored with the other song sorts.

## Hidden items

Hide is on a folder row (long-press and the overflow menu) and on the folder screen, and on a song row (long-press and the overflow menu). A hidden folder includes every song under that path. A hidden song is one row. Both are stored in `hidden_items` and applied in the library repository, so they drop out of songs, albums, artists and their counts, folders, search, Home, smart playlists, Play and Shuffle, and Android Auto.

A song you already put on a playlist stays in that playlist. It is left out of the playback queue, including Play all and Shuffle.

Hidden items is its own screen (`settings/hidden`). The title is Hidden items. Each hidden folder or song has Unhide, and Unhide all asks for confirmation. An empty list says nothing is hidden.

Settings, Music folders, opens that screen from a Hidden items row above the folder list. The subtitle is a count, such as "2 hidden", or "Nothing hidden". Library, Folders, opens the same screen from the top bar, next to sort. The Music folders list no longer repeats the hidden rows.

## Telegram

The Folders tab pins Telegram at the top. It opens groups. A file with a known chat or channel title is grouped under that title. Otherwise the group is the Telegram download folder (Telegram Audio, Documents, Files, Music, or the Telegram download folder). Each group shows a count and opens Play and Shuffle. The Songs tab has a Telegram chip for those songs, including files Telegram already saved on the device. A second copy of the same file stays hidden by the usual duplicate rule.

## Tests

- `LibraryFoldersTest` — counts, newest song, distinct covers, include/exclude, name and count sorts, natural file-name order, group headers.
- `LibraryViewModelTest` — the Folders tab, excluded folders, and saved folder and song sorts.
- `SettingsRepositoryTest.nextUpAndSongSortRoundTrip` — folder sort and the Folder song sort survive a restart.
- `HiddenLibraryTest` — hide, unhide, a folder covering subfolders, search, Home, smart playlists, and a playlist row that stays stored.
- `TelegramMusicGroupsTest` — chat title versus download subfolder.
