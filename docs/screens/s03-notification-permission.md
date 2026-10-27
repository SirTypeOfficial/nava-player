# S03 Notification permission

- Phase: MVP
- Route: `NotificationPermission`
- Spec: UF-01, UF-02

## Purpose

Explain lock-screen controls, then ask on API 33+. Also the branch between demo and Telegram sign-in.

## Entry points

S02.

## Layout

```text
+----------------------------------+
| Lock screen controls             |
| Nava shows the song and the      |
| pause button on the lock screen. |
|                                  |
| [ Allow notifications ]          |
| [ Not now ]                      |
|                                  |
| How do you want to listen?       |
| [ Try the demo ]                 |
| [ Sign in to Telegram ]          |
+----------------------------------+
```

On API 26–32, hide "Allow notifications" and keep "Not now" renamed to "Continue". The two listening choices stay.

## Components

Title, body, two permission buttons, a divider, two choice buttons.

## States

Content only.

## Actions

| Action | Result |
|---|---|
| Allow notifications | System dialog on API 33+, then stay here |
| Not now / Continue | Set `notificationPermissionHandled` |
| Try the demo | Turn demo on, seed mock data, set `onboarding.completed`, navigate to Library and clear the onboarding graph |
| Sign in to Telegram | `Credentials` |

The listening choices are enabled after the permission step is handled, or immediately on API 26–32.

## Navigation

`Library` or `Credentials`.

## RTL

Stacked full-width buttons.

## Accessibility

The two choices are buttons, not radio buttons, because they navigate.
