# UF-13 Settings

Phase: MVP for the rows listed as MVP. Other rows are absent until their phase, not shown as "coming soon" tombstones. A single "About" row is MVP.

## Flowchart

```mermaid
flowchart TD
  Lib[Library top bar]
  Set[S21 Settings]
  Theme[UF-11]
  Tg[Telegram account]
  LibSet[Library]
  Store[Storage]
  About[S22 About]
  Lib --> Set
  Set --> Theme
  Set --> Tg
  Set --> LibSet
  Set --> Store
  Set --> About
```

## Steps

| Row | Action | Phase |
|---|---|---|
| Theme | Opens S19 | MVP |
| Source filter default | Same chips as the library, persisted | MVP |
| Hide duplicates | Switch, UF-10 | MVP |
| Minimum duration | A dialog with 0, 15, 30, 60 seconds. Default 30. Changing it re-filters the local library on next sync. Telegram messages shorter than the minimum are not inserted | MVP |
| Resume playback | Switch, default on | MVP |
| Gapless | Switch, default on | MVP |
| Telegram | Shows display name, Log out | MVP |
| Add folder | SAF picker, adds a `saf_root` | MVP |
| Folders | List of SAF roots with Remove | MVP |
| Storage | Opens S20 | MVP |
| Language | System, English, Persian | MVP |
| About | Version, license, credit line, link to source repo | MVP |
| Preferred-copy order | Drag list | Phase 3 |
| Lyrics provider toggle | | Phase 3 |
| Equalizer | | Phase 4 |
| Backup | | Phase 4 |

Language "System" follows the device. "Persian" forces `fa` and RTL. The choice is stored in DataStore and applied in `attachBaseContext` / the Compose locale. It does not change Telegram's account language.

## Edge cases

- Log out confirmation is UF-03. The row does not log out on a single tap.
- Remove SAF root revokes the persistable permission and deletes copies whose locator was under that root, then rebuilds clusters.
- Add folder cancelled in the system picker: no change.
- About does not include a GramMusic logo. It includes the credit sentence from the handbook.
- Settings is not available during onboarding, except the system back gesture.
- Every switch has a semantics label equal to the row title, and the state is announced.
