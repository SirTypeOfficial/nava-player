# Playlists, favorites, and history

Milestone: 0.6.0. Favorites as a heart on a row can land with this milestone. Custom playlists are not part of 0.1–0.3.

## Purpose

Let the user keep ordered lists, mark favorites, import and export M3U, and record plays on the device.

## Screens

- Playlists list and playlist detail (new)
- Favorites (S17)
- Add-to-playlist sheet, opened from the track menu (S25), album, artist, search, queue, Now Playing, and a chat's audio list
- History list (new; can be a smart playlist row plus a full list)

Playlist detail, including a smart playlist, loads with a header gradient from the first track's cover and a blurred cover behind that header. Colors from artwork off, or a list with no art, stays on the theme surface. User playlists load with a Room `PagingSource` ordered by `position` (Paging 3, same page size as library songs). Smart playlists (Recently played, Most played, Recently added, Favorites, Never played) are paged in the list too, but not from Room. Each row is a preferred copy chosen in Kotlin from the cluster, play stats, and favorites, so there is no single SQL query to page. Recently played, most played, recently added, and never played are also capped at 100 rows before that paging. Favorites is not capped.

## User flows

1. Create a playlist with a non-empty name. Rename and delete it. Delete asks for confirmation and does not delete audio files.
2. Add one track or the current selection from any screen that shows tracks. Duplicates of the same cluster already in the list are skipped.
3. Reorder by drag. Remove a row. The playlist order is manual and is not rewritten by library sort. Browsing a playlist is paged. Drag reorder loads every row only while Reorder is on, because the drag list needs the whole order. Done returns to the paged list. Remove works from a paged row by its saved position.
4. Play the playlist from a row or from Play. That list becomes the queue context (0.5). Play, shuffle, and play-from-row use every id in order, not only the rows already on screen. A playlist you made can also be added to the home screen; that shortcut opens it and starts playback. Smart playlists do not offer that action.
5. Export writes an extended M3U (`#EXTINF` with duration and title). Local rows use their file path. Telegram rows use a Nava URI that names the file unique id. Import reads M3U and M3U8, matches paths and URIs to library copies, and reports lines it could not match. Unmatched lines are skipped, not created as fake tracks.
6. Favorites: the heart toggles the cluster. Hearting a duplicate group fills every member. Logout of Telegram removes Telegram favorites and keeps local ones.
7. A play is counted once per visit when position crosses `min(30 seconds, half the duration)`. Skipping earlier does not count. The count and last-played time are stored on the cluster, not on each copy. History appends that event on device only.

## Edge cases

- Empty name is rejected. Names may be Persian. Two playlists may share a name.
- Delete the last row: the playlist remains, empty.
- Import of a file with zero matches shows an error and creates no playlist.
- Import does not download Telegram files that are not already in the library.
- A missing local file stays in the playlist as an unavailable row. Play skips it and does not delete the row.
- History and play count survive theme changes and an incremental scan. They are removed when the cluster is deleted or when the user clears history (Settings, when that action exists).
- M3U export does not include `api_hash`, phone numbers, or message text.

## Acceptance criteria

- CRUD, reorder, and add-from-library round-trip in the database.
- Adding a track that is already in the playlist does not insert a second row.
- Heart on a clustered row sets every member. Telegram logout clears only Telegram favorites.
- Play count follows the 30-second / half-duration rule, once per visit.
- An M3U fixture with one local path, one Telegram URI, and one unknown path imports two rows and reports one skip.
- Export of that playlist round-trips the two rows.
- Strings for create, rename, delete, import, export, favorites, and history errors exist in English and Persian.

## Tests

- `PlaylistRepositoryTest`: create, rename, delete, reorder, dedupe add, empty playlist, paged order.
- `NavaDatabaseTest`: playlist paging query returns rows in position order.
- `FavoritesRepositoryTest`: cluster heart, logout wipe of Telegram rows only.
- `PlayCountTest`: under threshold, over 30 seconds, over half of a short file, repeat of the same visit.
- `M3uImportExportTest`: the three-line fixture and a round-trip.
