---
name: telegram-downloads-reuse
description: Reuse music already downloaded by official Telegram apps and forks (Telegram Web build, Plus, Telegram X, Nekogram, and others) instead of downloading it again. Use when touching Telegram sync, TDLib downloadFile, the local library scan, MediaStore or SAF import, or duplicate linking. Spec docs/specs/telegram-downloads-reuse.md.
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
---

# Reuse Telegram downloads

Standing rule: `AGENTS.md` section 5. The spec `docs/specs/telegram-downloads-reuse.md` is the behavior contract. This skill is how to apply it. If the spec and this skill disagree, the spec wins.

## Rule

Music already downloaded on the device by the official Telegram apps, or by a fork, is detected, matched to the Telegram message, linked in the database, and played from that local file. Nava does not call `downloadFile` for a linked file. Dedup shows one library entry for the pair. A file that does not match still streams through TDLib as today.

Respect TDLib's cache. The scan reads shared storage. It does not delete, move, or rewrite TDLib's files directory.

## Where to look

MediaStore first (audio, and documents with an audio MIME type). If MediaStore cannot see a tree the user has granted, use that SAF document tree as the fallback.

Starting set of shared-storage folders. The spec may add paths; scan those too.

| Client | Folders under shared storage |
|---|---|
| Official Telegram | `Telegram/Telegram Audio`, `Telegram/Telegram Documents`, `Android/media/org.telegram.messenger/` |
| Telegram Web build | The same Telegram Audio and Documents layout when that build writes them |
| Plus | That app's audio and documents directories (`org.telegram.plus`, often a `Telegram` or Plus folder) |
| Telegram X | `Android/media/org.thunderdog.challegram/` and its audio folder |
| Nekogram | `Nekogram/`, `Android/media/tw.nekomimi.nekogram/` |

Match only files that sit in one of these trees. Do not treat the user's whole music library as a Telegram download.

## Matching order

Compare each candidate to an imported Telegram message. All of the required fields must agree. Do not link on title alone.

1. File name matches, and size matches exactly, and either duration matches or both title and performer match.
2. If more than one candidate still matches, the head hash (the same fast content hash local files already use) is the tie-breaker.
3. If nothing matches, leave the message unlinked. Do not guess and do not download "just in case" when a later scan might match.

Then store the link on the library row and play the local content URI. The Telegram copy and the local file are one dedup entry.

## Tests to keep

Do not delete these behaviors when editing sync, scan, or playback:

- Name + exact size + duration links one message to one file.
- Name + exact size + title and performer links when duration is absent.
- A different size does not link.
- Two candidates that tie are split by head hash, or left unlinked when the hash does not pick one.
- A linked row plays the local URI and does not call `downloadFile`.
- Hide-duplicates shows one row for the linked pair.
- When MediaStore returns nothing and a SAF tree is granted, the fallback can still link.
- The scan does not delete or rewrite the TDLib cache directory.

No real Telegram account in unit tests. Use fakes for messages and a fake file list.
