# UF-02 Permissions

Phase: MVP.

Nava asks for two runtime permissions, both skippable. Playback of Telegram audio needs neither. Local MediaStore scan needs audio permission. The playback notification needs notification permission on API 33+.

## Flowchart

```mermaid
flowchart TD
  Need{Which permission?}
  Audio[READ_MEDIA_AUDIO or READ_EXTERNAL_STORAGE]
  Notif[POST_NOTIFICATIONS]
  Grant{System result}
  Ok[Scan or enable notification]
  Deny[Continue without that feature]
  Banner[In-app banner with Open settings]
  Need --> Audio --> Grant
  Need --> Notif --> Grant
  Grant -->|allow| Ok
  Grant -->|deny| Deny --> Banner
```

## Steps

| Step | What happens | Phase |
|---|---|---|
| 1 | Before the system dialog, the screen explains why in one sentence | MVP |
| 2 | API 33+: request `READ_MEDIA_AUDIO`. API 26–32: request `READ_EXTERNAL_STORAGE` | MVP |
| 3 | API 33+: request `POST_NOTIFICATIONS`. API 26–32: skip the dialog and treat notification as granted | MVP |
| 4 | If audio is granted, `MusicSource.sync(AfterPermission)` runs | MVP |
| 5 | If audio is denied, local MediaStore stays empty. SAF "Add folder" still works, because it uses a document grant | MVP |
| 6 | If notifications are denied, playback still starts. The mini player shows a banner: "Notifications are off, so lock-screen controls may be missing." Action opens app notification settings | MVP |
| 7 | Settings can re-request. If the system says "don't ask again", the button opens the app details screen instead of a dialog that would no-op | MVP |

Manifest entries are listed in [`../architecture/security.md`](../architecture/security.md).

## Edge cases

- Partial photo access does not exist for this app. Ignore `READ_MEDIA_VISUAL_USER_SELECTED`.
- Permission revoked in system settings while the library is open: the next `ContentObserver` or resume calls `sync`, availability becomes `PermissionMissing`, and the local filter shows the empty state from UF-14. Telegram rows remain.
- Granting audio later does not duplicate rows. MediaStore ids are stable `CopyId`s.
- Do not request permissions from a service. Request them from the activity before starting playback only for notifications, and only if the user has not already handled the prompt.
- Denying notification must not prevent `startForeground`. On API 33 the notification may be hidden by the system; the service still starts. Catch `SecurityException` and surface `Playback` error only if foreground start itself fails.
- HyperOS / MIUI may add extra toggles. The in-app copy tells the user to allow music access if the system list is empty. No vendor SDK.
