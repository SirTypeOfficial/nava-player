# S08 Import chats

- Phase: MVP
- Route: `ImportChats`
- Spec: UF-04

## Purpose

Choose which chats feed the library.

## Entry points

First `AuthState.Ready`. Settings, Telegram, "Chats in your library".

## Layout

```text
+----------------------------------+
| Chats                         [x]|
| [ Search chats               ]   |
| [ ] Channel name            ch   |
| [x] Group name              gr   |
| [ ] Person                  dm   |
|                                  |
| [ Skip for now ] [ Import ]      |
+----------------------------------+
```

During onboarding the close icon is hidden. From Settings it pops.

## Components

Search field, checkbox rows, `SourceBadge`-like type label, two buttons.

## States

| State | What shows |
|---|---|
| Loading | Full-screen loading for the first page |
| Content | The list. Load more at the end |
| Empty | UF-14 `empty_chats_title` and Skip |
| Error | `ErrorState` with Retry, checks the user already made are kept in the ViewModel |

## Actions

| Action | Result |
|---|---|
| Toggle | Updates the in-memory set |
| Import | `setImportedChats` with the checked ids, then Library |
| Skip | `setImportedChats(empty)`, then Library |
| Search | Local fold filter |

Import shows progress on the button until the write completes. The audio scan continues after navigation.

## Navigation

`Library` and clear onboarding. From Settings, pop.

## RTL

Checkbox at the start edge. Type label at the end.

## Accessibility

Each row is a checkbox with the chat title. Import announces the count: "Import 3 chats".
