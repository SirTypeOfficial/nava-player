# ADR-0012: accountId in the schema, one account in the UI

- Status: Proposed
- Date: 2026-10-27
- Deciders: default for PLAN section 13 question 8

## Context

Multi-account Telegram support is Phase 4. Retrofitting `accountId` onto tracks, chats, sessions, and secure keys after the first real library is a migration that touches every query. Voice notes are a related "do it later" item (Phase 5) and do not need schema now.

Demo mode needs an account row too, or every query grows a null check.

## Decision

- Every Telegram row carries `accountId`. Local MediaStore and SAF rows use the scope `device`. Favorites are device-global and store `clusterId`, so they survive across one Telegram account and local files.
- The UI signs into one Telegram account. There is no account switcher in MVP.
- TDLib's directory is `{noBackupFilesDir}/tdlib/{accountId}/`.
- Logout wipes that account's Telegram rows and directory, then recomputes clusters. It does not delete local files or device-global theme settings. Details are in `docs/user-flows/telegram-setup.md`.
- Voice notes and audio documents are not scanned. The audio filter is `searchMessagesFilterAudio` only.

## Options considered

1. **Column now, UI later (chosen).** Cheap insurance.
2. **Single-account schema, migrate in Phase 4.** Smaller v1, expensive later.
3. **Multi-account UI in MVP.** Cuts into playback and the local library, which are the actual MVP risks.

## Consequences

- DAOs take an `accountId` even when the caller has only one.
- Demo account id is the constant `demo`. It never opens a TDLib directory.
- Reverse this decision before P0-09 (the Room schema).

## Confirmation

The product owner confirms or rejects this ADR. Silence means implement it.
