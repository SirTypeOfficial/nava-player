# S02 Audio permission

- Phase: MVP
- Route: `AudioPermission`
- Spec: UF-02

## Purpose

Ask to read music already on the phone. Skipping is a valid outcome.

## Entry points

S01 Continue. Settings "Grant access" when permission is missing and the user wants the prompt again. If the system will not show a dialog, that entry opens app settings instead and this route is skipped.

## Layout

```text
+----------------------------------+
| Music on this phone              |
| Nava can list songs MediaStore   |
| already knows about. You can     |
| also add folders later.          |
|                                  |
| [ Allow access ]                 |
| [ Not now ]                      |
+----------------------------------+
```

## Components

Title, body, primary button, text button.

## States

Content only. The system dialog is not drawn by us.

## Actions

| Action | Result |
|---|---|
| Allow access | Platform permission request. On return, set `audioPermissionHandled` and go to S03 whatever the answer was |
| Not now | Set the flag and go to S03 |
| System grants | Schedule `sync(AfterPermission)` and go to S03 |
| System denies | Go to S03 |

## Navigation

Always forward to `NotificationPermission` from this step during onboarding.

## RTL

Full-width buttons, stacked.

## Accessibility

Both buttons are in the accessibility tree, Not now is not a tiny link.
