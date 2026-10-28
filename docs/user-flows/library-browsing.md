# UF-05 Library browsing

Phase: MVP for Songs, Albums, Artists, source filter, chat list, album detail, artist detail. Folders, genres, years, Home, and hidden songs are later.

## Flowchart

```mermaid
flowchart TD
  Lib[S09 Library]
  Songs[Songs tab]
  Albums[Albums tab]
  Artists[Artists tab]
  Filter[Source filter]
  Album[S10 Album]
  Artist[S11 Artist]
  Chat[S12 Chat audio]
  Menu[Track menu]
  Lib --> Songs
  Lib --> Albums --> Album
  Lib --> Artists --> Artist
  Filter --> Songs
  Songs --> Chat
  Songs --> Menu
  Menu --> Play
  Menu --> Fav[Favorite UF-09]
  Menu --> Versions[Version picker UF-10]
```

## Steps

| Step | Detail | Phase |
|---|---|---|
| 1 | Bottom nav Library opens S09 on the Songs tab | MVP |
| 2 | Songs is a paged list of `LibraryRow`. Each row is `TrackRow`: title, artist, duration, `SourceBadge`, artwork thumbnail | MVP |
| 3 | Source filter chips: All, Telegram, On this phone, Downloaded. The choice is written to `LibrarySettings.sourceFilter` | MVP |
| 4 | A chat chip row lists imported chats. Tapping one sets `LibraryQuery.chatId` and is mutually exclusive with the folder filter | MVP |
| 5 | Tap a row: `PlayerController.play` with the current visible list as context, `startIndex` of that row | MVP |
| 6 | Albums tab: grid of `AlbumCard`. Tap opens S10 | MVP |
| 7 | S10 lists tracks in disc then track-number order. Telegram albums without track numbers use message time. Play starts at the tapped track with the album as context | MVP |
| 8 | Artists tab and S11: merged artist, their albums, then tracks. Follow button is not shown | MVP for the page, Phase 2 for follow |
| 9 | Pull to refresh calls `syncAll(UserRefresh)` | MVP |
| 10 | Long-press a row opens the track menu | MVP |

Track menu actions in MVP: Play next, Add to queue, Favorite, Choose version (if `clusterSize > 1`), Go to album, Go to artist. "Hide song" is Phase 2. "Edit tags" is Phase 3.

## Edge cases

- Hide duplicates on: the list shows preferred copies only. Badge `×N` when `clusterSize > 1`. Specified in UF-10.
- A copy with empty artist displays the string `unknown_artist`.
- Duration 0 displays `0:00` and still plays if the player later learns a duration.
- Very long lists use Paging 3 (`LazyPagingItems`), not a single `collect` of every row. The next page is requested about 20 rows before the end. Placeholders are off. Play all and shuffle ask the repository for every matching id, not only the loaded page.
- Stale page: if a sync completes, the list refreshes from page 0 and tries to keep the scroll anchor stable by `CopyId`. If that id vanished, stay at the top of the current page index.
- Filter Downloaded with nothing downloaded: empty state UF-14, not an error.
- Album with tracks from Telegram and MediaStore: one album, badges differ per row. That is the merge spec, not a bug.
- RTL: the overflow icon is at the end edge. Duration stays beside it and remains LTR digits.
