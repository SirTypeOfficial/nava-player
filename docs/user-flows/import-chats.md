# UF-04 Choose chats and channels to import

Phase: MVP for the import list. "Hide from library" after the fact is the same flag, edited later from Settings. Profile music is Phase 2.

Import chooses which chats are scanned for `messageAudio`. It does not download every file.

## Flowchart

```mermaid
flowchart TD
  Open[S08 Import]
  Load[loadChats / getChats]
  List[Show title and type]
  Toggle[User checks chats]
  Save[setImportedChats]
  Scan[searchChatAudio paged into Room]
  Lib[Library]
  Open --> Load --> List --> Toggle --> Save --> Scan --> Lib
```

## Steps

| Step | Detail | Phase |
|---|---|---|
| 1 | Call `loadChats` until TDLib reports the main list is loaded, then `getChats`. Show a progress state. Cap the first page at 100 chats and offer "Load more" | MVP |
| 2 | Each row: title, type (channel, group, private), checkbox. Bots are visible and off by default | MVP |
| 3 | A search field filters the list locally by folded title (`algorithms/search-ranking.md` fold) | MVP |
| 4 | "Import" is enabled when at least one chat is checked, or when the user taps "Skip for now" | MVP |
| 5 | Skip writes an empty import set and still finishes onboarding | MVP |
| 6 | Save calls `LibraryRepository.setImportedChats` then `syncAll`. The library screen may already be visible with a "Adding songs" inline progress | MVP |
| 7 | Sync pages `searchChatAudio` with `limit = 100` until `nextFromMessageId` is null, per chat, under `supervisorScope` | MVP |
| 8 | Each parsed message becomes a copy via `algorithms/telegram-metadata.md`, then dedup rebuild runs once at the end of the sync | MVP |

Chats are not filtered to "only chats that contain audio" before the first scan, because TDLib does not offer that cheaply. After the first sync, a chat with zero audio shows a caption "No audio yet" in Settings and stays imported so a later message can appear. Phase 2 may add a badge with the count.

## Edge cases

- `FLOOD_WAIT` during chat load: show the wait and retry that call. Do not clear the checks the user already made.
- User rotates or leaves during sync: the job continues in the application scope, not the ViewModel scope. Returning shows progress from `LibrarySummary`.
- Unchecking a chat on a later visit removes its Telegram copies on the next sync and rebuilds clusters. Playlist items that pinned those copies are removed. Local copies stay.
- Private chats titled with a person's name are shown because they are the user's account. They are not uploaded anywhere.
- A chat the user leaves on Telegram: the next sync drops copies whose messages no longer return. If `Telegram.Deleted` happens per message, that copy is removed.
- Duplicate forwards in two imported chats become two copies and one L1 cluster. The list does not collapse them.
- Demo mode opens S08 with three fake chats pre-checked. The user can uncheck and save. No network.
- Empty account (zero chats): empty state "No chats yet" and a Skip button.
- Titles in Persian and Arabic use RTL row layout. The checkbox stays at the start edge.
