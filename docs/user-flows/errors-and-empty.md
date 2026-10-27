# UF-14 Errors and empty states

Phase: MVP for every state a Phase 1 screen can reach. Later screens reuse `EmptyState` and the error mapping in `architecture/errors.md`.

Empty is not an error. A failure that the user can retry is an error. A permission the user declined is an empty state with an action, not a stack trace.

## Flowchart

```mermaid
flowchart TD
  Load[Screen load]
  State{Result}
  Loading[Loading indicator]
  Ready[Content]
  Empty[EmptyState]
  Err[ErrorState]
  Load --> Loading --> State
  State -->|items| Ready
  State -->|zero items| Empty
  State -->|NavaError| Err
  Err -->|Retry| Load
```

## Catalog

| Surface | Condition | Title key | Body | Action | Phase |
|---|---|---|---|---|---|
| Library songs | No copies at all | `empty_library_title` | Add a folder or import chats | Open settings or import | MVP |
| Library songs | Filter excludes everything | `empty_filter_title` | This filter has no songs | Clear filter | MVP |
| Library | Local permission missing and filter is On this phone | `empty_permission_title` | Nava cannot read phone music | Grant access | MVP |
| Albums / artists | No tags resolved | `empty_albums_title` | Songs are still on the Songs tab | Go to songs | MVP |
| Search | Query non-empty, zero hits | `empty_search_title` | Try another spelling | none | MVP |
| Search | Query empty | hint, not an empty-error | Type a title or artist | none | MVP |
| Favorites | None | `empty_favorites_title` | Tap the heart on a song | none | MVP |
| Import | Zero chats | `empty_chats_title` | This account has no chats yet | Skip | MVP |
| Chat | Imported chat has no audio | `empty_chat_audio_title` | No audio in this chat | none | MVP |
| Downloads | Cache is 0 bytes | `empty_downloads_title` | Play a Telegram song and it will be cached while you listen | none | MVP |
| Lyrics | None | `empty_lyrics_title` | No lyrics in this file | Retry when a provider exists | Phase 3 |
| Player | `PlayerState.error` set and queue paused | inline banner on S14 and mini player | `NavaError.userMessageKey()` | Retry | MVP |
| Auth screens | `NavaError.Auth` | inline under the field | see UF-03 | fix the field | MVP |
| Global | Session expired while browsing | banner on Library | Sign in again to refresh Telegram songs. Local songs still play | Sign in | MVP |
| Global | Offline in Phase 3 | capsule | Offline. Playing saved songs | none | Phase 3 |

## Rules

- Loading a paged list shows a linear indicator at the top, not a full-screen spinner that hides already loaded rows. The first page with no cache uses a full-screen loading state.
- Errors show `ErrorState`: icon, title, supporting text, Retry. The supporting text is the string for `NavaError`, never `throwable.message`.
- Retry repeats the last user action (sync, submit code, load page), once per tap.
- Snackbars are for short confirmations (favorite added is not a snackbar in MVP; the heart is enough). Phase 2 undo uses a snackbar. MVP uses a snackbar only for "Saved" after copying an api hash help link, and for `FloodWait` if it happens outside a form.
- Multiple errors do not stack modals. One banner, newest code wins.
- Empty artwork is not an empty screen.

## Edge cases

- Retry while a retry is running: ignore.
- Error during playback does not navigate away from the library.
- Configuration change keeps `LoadState` in the ViewModel.
- TalkBack reads the empty title and the action as a button.
- Persian empty titles are full sentences, not machine-truncated English.
