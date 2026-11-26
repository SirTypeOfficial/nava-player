# Library

Milestone: 0.7.0. The Folders tab and folder sort landed in p29. Song, album, and artist browsing already shipped. The Library tab home (Liked Songs tile and icon list) landed in p35. The 0.9.0 sort sheet replaces the glass menu.

## Library home

The Library tab opens a home for browsing, not a copy of Home. It does not show Continue listening, pinned folders, Recently played, New from Telegram, Recently added, Most played, or the auto mixes. A large gradient tile shows Liked Songs (Persian: آهنگ‌های پسندیده) and the favourites count. Tapping it opens Favorites.

The icon list under the tile is Playlists, Artists, Albums, Songs, and Telegram. Each row has a tinted icon, the title, a count, and a chevron. Playlists, Artists, Albums, and Songs open the existing tab screens, which keep their tab row and the sort, filter, and hide actions. Telegram opens groups that contain only Telegram-path files, grouped by artist and album, with the folder or chat as a secondary line. Counts follow the visible library.

The Folders pill is a folder tree, not a path dump and not a second Library. Each row has a cover mosaic, the song count, Play, and Shuffle. Two folders with the same name show different parent paths, so “Music” under an SD card is not the same row as “Music” under Telegram. Pinned folder cards use the same mosaic, count, and parent line.

## Tabs

The library tab row is Songs, Albums, Artists, Folders, and Playlists. The bottom pill also has a Folders destination that opens the folder list as its own screen. A gear at the top end of Library opens Settings. Folders lists each folder that contains songs and is still allowed by the Music folders include and exclude rules. The tab reads that list as pages, the same way Songs does. An empty include list keeps every folder that is not excluded. A folder in both lists is excluded.

Each row shows:

- Artwork: a 2×2 collage of up to four distinct album covers. One cover is shown on its own. If a folder has no album art, the first embedded cover is used, otherwise the note placeholder.
- The folder name, which is the last path segment.
- A shortened parent path on the second line.
- The song count.

Until the user picks a sort, folders stay in the saved folder order: name A–Z, name Z–A, song count, or recently added. After that, the sort sheet order is stored for the folders list. Comparison of names is locale-aware. Arabic yeh and kaf fold to Persian before that comparison.

Tapping a folder opens its songs, sorted by file name so that 2 comes before 10. Play and Shuffle start that list. The header takes a gradient from the first cover, with that cover blurred behind it, unless Colors from artwork is off or the folder has no art. Each row has the usual song actions. A Telegram group uses the same header.

## Song sort

Every library list and every playlist (user and automatic) opens the same opaque sort sheet. The fields are Title, Artist, Album, Date added, Play count, Duration, Last played, File name, and Folder. Ascending and Descending are labelled. Play count and last played come from `play_stats` on the cluster. A song with no stat stays last in both directions. Equal play counts and last-played times are ordered by title, and that title tie is not reversed. File names use natural digit order (`track2` before `track10`). Folder orders by folder path, then by file name. Songs keep one stored sort (`song_sort`). Every other list stores its own key, such as `album:<id>`, `artist:<id>`, `playlist:<id>`, `folder:<path>`, `smart:recently_played`, `albums`, `artists`, `folders`, and `playlists`. Until a list has been sorted, it keeps the order it already had. Changing the song sort returns that list to the top. On songs, a folder sort still starts each group with the folder name.

## Hidden items

Hide is on a folder row (long-press and the overflow menu) and on the folder screen. On a song, long-press and the overflow icon open the track context sheet, and Hide from library is one of its rows. A hidden folder includes every song under that path. A hidden song is one row. Both are stored in `hidden_items` and applied in the library repository, so they drop out of songs, albums, artists and their counts, folders, search, Home, smart playlists, Play and Shuffle, and Android Auto.

Hiding a song shows “Hidden from the library” with Undo. Undo puts that song back. Share in the sheet is only for a file on the phone (a content URI, or a FileProvider URI for a path). A Telegram song that is not on the phone has no Share. File info shows format, bitrate, size, and the path or the Telegram chat, plus a source badge. Go to folder opens the song’s folder, scrolls that song fully into view, and keeps that row selected with an accent background until you leave the screen. Other rows stay unselected. A Telegram song that is not on the phone opens its chat instead. A hidden or excluded folder shows “That folder is hidden or excluded” and does not open.

A song you already put on a playlist stays in that playlist. It is left out of the playback queue, including Play all and Shuffle.

Hidden items is its own screen (`settings/hidden`). The title is Hidden items. Each hidden folder or song has Unhide, and Unhide all asks for confirmation. An empty list says nothing is hidden.

Settings, Music folders, opens that screen from a Hidden items row above the folder list. The subtitle is a count of hidden folders and songs, such as "2 hidden", or "Nothing hidden". A song hidden from its menu is included in that count as soon as the row is saved. Library, Folders, opens the same screen from the top bar, next to sort. The Music folders list no longer repeats the hidden rows.

## Telegram

The Folders tab pins Telegram at the top. It opens groups. A file with a known chat or channel title is grouped under that title. Otherwise the group is the Telegram download folder (Telegram Audio, Documents, Files, Music, or the Telegram download folder). Each group shows a count and opens Play and Shuffle. The Songs tab has a Telegram chip for those songs, including files Telegram already saved on the device. A second copy of the same file stays hidden by the usual duplicate rule.

## On-device scan

The first launch asks for music access before Home. Allow opens the system dialog for `READ_MEDIA_AUDIO` on Android 13 and newer, and `READ_EXTERNAL_STORAGE` on older versions. Notification permission is asked on the first play, and it does not block the library. If access was refused for good, Allow opens the app’s system settings. Home and Library keep a banner until access is granted. Returning from Settings with access granted starts a scan.

The scan reads each volume name Android reports, and the merged external volume when no single volume returned rows. Pending and trashed rows are skipped. A row is audio when it is music, an audiobook, or an `audio/*` type. A missing or zero duration is kept. A duration that can be read, and is shorter than the minimum, is dropped. Folder rules, hidden rows, unreadable rows, and duplicates are counted. The last counts are stored as library meta (`last_scan_report`) and shown under Settings, Library & folders, Scan report.

Songs are saved in pages of 150 as soon as MediaStore returns them, before tags and hashes are read. The first page can be opened and played while the rest of the scan continues. Home and Library show “Scanning… N songs” for that work; it does not cover the list. A file that still has the same path, size, and modified time is not opened again. A hash that cannot be read does not start the whole scan over on the next launch. A new or removed file is picked up from the music library’s change notifications, and that pass does not chain into an endless rescan. `tools/gen-perf-fixture.py` writes 5,000 tiny tagged files for a smoke timing run.

Library’s overflow and Settings, Library & folders, can rescan. The scan runs off the main thread and can be cancelled. While it runs the label is “Scanning… N songs”. When it finishes, a snackbar says “Found N songs”. Songs can be pulled down to start the same rescan.

A blank artist or album, and the MediaStore text “&lt;unknown&gt;”, is shown as Unknown artist or Unknown album in lists, Home, the mini player, and the notification. A credit joined with `feat.`, `ft.`, `featuring`, `&`, `x`, `/`, or a Persian comma is the main artist plus featured artists. The Persian comma is recognised with or without a space before it. Arabic and Persian forms of the same letters share one artist.

Titles, artists, and albums are cleaned only when shown, searched, or compared as duplicates. A stored tag keeps the text from the file. Domains, links, @handles, Telegram ads (تلگرام، کانال، telegram), and bracket or pipe wrappers around that junk are dropped. Arabic ي، ى، and ك are shown as Persian ی and ک. A tag that is empty or only junk falls back to a file name of the form Artist - Title. `feat.`, `ft.`, `&`, commas, and the Persian comma still separate artists. The audio file is not rewritten.

## Tests

- `LibraryFoldersTest` — counts, newest song, distinct covers, include/exclude, name and count sorts, natural file-name order, group headers.
- `LibraryFoldersPagingTest` — the Folders tab shows a folder supplied as a page.
- `LibraryViewModelTest` — the Folders tab, excluded folders, saved folder and song sorts, icon-list counts, and play-count order.
- `LibrarySongSortTest` — play count and last played, ties by title, missing stats last.
- `LibraryHomeTest` — the Liked Songs tile, the pinned-folders slot (empty until a folder is pinned), and each icon-list destination.
- `LibrarySortMenuTest` — the sort sheet lists every field, marks the selected row, and switches direction with the words Ascending and Descending.
- `SortListRoutesTest` — each list route has its own sort key.
- `ListSortTest` — each field sorts ascending and descending, including Persian collation.
- `SettingsRepositoryTest.nextUpAndSongSortRoundTrip` — folder sort, the Folder song sort, play count, and last played survive a restart.
- `HiddenLibraryTest` — hide, unhide, a folder covering subfolders, search, Home, smart playlists, and a playlist row that stays stored.
- `DisplayMetadataNormalizerTest` — promo domains, handles, and Telegram ads drop out; Persian text stays; a junk tag falls back to Artist - Title.
- `SearchRepositoryTest.junkTagsStayStoredButDisplayAndSearchUseTheSong` — the stored tag is unchanged, the row shows the song, and a site name does not match.
- `TelegramMusicGroupsTest` — chat title versus download subfolder.
