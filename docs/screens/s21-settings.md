# S21 Settings

- Phase: MVP
- Route: `Settings`
- Spec: UF-13

## Purpose

The list of preferences that exist in this phase.

## Entry points

Library gear icon.

## Layout

```text
+----------------------------------+
| <  Settings                      |
| Appearance                       |
|   Theme                       >  |
| Library                          |
|   Hide duplicates          [sw]  |
|   Minimum duration         30s > |
|   Add a folder                >  |
|   Folders                     >  |
| Playback                         |
|   Resume playback          [sw]  |
|   Gapless                  [sw]  |
| Telegram                         |
|   Signed in as Name              |
|   Chats in your library       >  |
|   Log out                        |
| Storage                          |
|   Downloads                   >  |
| Language                      >  |
| About                         >  |
+----------------------------------+
```

Language opens a dialog with System, English, Persian. Folders opens a simple list route that can be a state of this screen: each root has Remove. That list is not a separate inventory id. It is a second page of S21 implemented as a nested destination only if the dialog would be cramped. Prefer a second composable on the same ViewModel pushed as part of Settings' own back stack state, not a new public route. If the navigation library makes that awkward, add `SafRoots` as a route in the same ticket and update `navigation.md`.

Minimum duration opens a dialog with 0, 15, 30, 60.

## Components

`Settings` section headers, rows, switches, dialogs.

## States

Content. Log out shows a confirm dialog from UF-03, which is a state of this screen.

## Actions

See UF-13. Log out is never a single tap.

## Navigation

`Theme`, `Downloads`, `About`, `ImportChats`, and after logout `Credentials` or `Phone`.

## RTL

Switches stay at the end edge. Section headers align to the start.

## Accessibility

Switches have the row title as the label. Log out is a button, and the dialog is modal.
