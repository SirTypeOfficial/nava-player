# UF-06 Search across sources

Phase: MVP is local library search (title, artist, album) over what is already in Room. Phase 2 adds live Telegram `searchGlobalAudio`, scoped search inside a chat or playlist, and artist hits. Phase 3 adds inline bots. This flow specifies all of them so the MVP screen does not invent a layout that cannot grow.

## Flowchart

```mermaid
flowchart TD
  Open[S13 Search]
  Type[User types]
  Debounce[300 ms debounce]
  Local[Rank local copies]
  Live[Live Telegram search]
  Show[Grouped results]
  Open --> Type --> Debounce --> Local --> Show
  Debounce --> Live --> Show
```

Phase 1 does not draw the live branch. The field still searches Room.

## Steps

| Step | Detail | Phase |
|---|---|---|
| 1 | Search icon in the Library top bar, or the Search tab, focuses the field | MVP |
| 2 | Empty query shows no results and a short hint, not the whole library | MVP |
| 3 | After 300 ms of quiet, run `AudioSearch.rank` on the current library snapshot, limit 100 | MVP |
| 4 | Results are `TrackRow`s with source badges. Tap plays that copy and a context of the result list | MVP |
| 5 | Tabs or sections: Songs, Artists, Albums | Songs MVP. Artists and Albums sections Phase 2 if the MVP list is only songs. Do not show empty tabs |
| 6 | A "Telegram" section appends `searchGlobalAudio` results that are not already in the library, labeled "Not in your library yet" | Phase 2 |
| 7 | Adding a live result plays it and ingests the copy | Phase 2 |
| 8 | Scoped search (inside album, chat, playlist) reuses the same field with the scope as a caption chip that can be cleared | Phase 2 |
| 9 | Inline bot results | Phase 3, behind the search screen's extra section, not a new tab in MVP |

Ranking rules are [`../algorithms/search-ranking.md`](../algorithms/search-ranking.md). Every token must match. Persian and Arabic letter variants match.

## Edge cases

- Query of only spaces or punctuation: treat as empty.
- Rapid typing cancels the previous search job.
- Demo mode searches the mock library only.
- Hide-duplicates on: search ranks copies, then `applyHide`, so the same recording appears once.
- A match only in the file name still hits, because rank includes the file name.
- Offline: local search works. The Phase 2 live section shows `Telegram.Offline` inline and keeps local hits.
- RTL query with Latin artist name: the field follows the first strong character. Results stay in the list direction of the locale.
- Do not send the query to any server in MVP.
