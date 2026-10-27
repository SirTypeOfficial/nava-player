# UF-01 First launch and onboarding

Phase: MVP, except where a row says otherwise.

The first run teaches three facts: Nava plays music the user already has, Telegram needs their own API credentials, and local files are optional. It does not ask for an account on a Nava server, because there isn't one.

## Flowchart

```mermaid
flowchart TD
  Launch[Cold start]
  Done{onboarding.completed?}
  Restore[Restore queue if resume is on]
  Shell[Library shell]
  Welcome[S01 Welcome]
  Audio[S02 Audio permission]
  Notif[S03 Notification permission]
  Choice{Demo or Telegram?}
  Demo[Load mock library]
  Creds[S04 Credentials]
  Phone[S05 Phone]
  Code[S06 Code]
  TwoFa[S07 Password]
  Import[S08 Import chats]
  Mark[Set onboarding.completed]
  Launch --> Done
  Done -->|yes| Restore
  Restore --> Shell
  Done -->|no| Welcome
  Welcome --> Audio
  Audio --> Notif
  Notif --> Choice
  Choice -->|Try demo| Demo
  Demo --> Mark
  Mark --> Shell
  Choice -->|Sign in| Creds
  Creds --> Phone
  Phone --> Code
  Code -->|password required| TwoFa
  TwoFa --> Import
  Code -->|ready| Import
  Import --> Mark
```

QR is a branch on S05, specified in UF-03. It still ends at Import.

## Steps

| Step | Screen | User action | Result | Phase |
|---|---|---|---|---|
| 1 | S01 Welcome | Read, tap Continue | Go to audio permission | MVP |
| 2 | S02 | Allow or Not now | Either way, continue. Denial is stored as handled | MVP |
| 3 | S03 | Allow or Not now | Same. On API 32 and below there is no system dialog | MVP |
| 4 | S01 choice is repeated on a short "How do you want to listen" footer of S03, or if credentials are still missing, S04's two buttons | Try demo | `DemoGate` on, mock library seeded, onboarding complete, Library | MVP |
| 5 | | Sign in to Telegram | S04 | MVP |
| 6 | S04–S08 | Finish UF-03 and UF-04 | onboarding.completed = true, Library | MVP |
| 7 | Later launch | none | Skip onboarding. If `PlaybackSettings.resumeOnLaunch` and a snapshot exists, the mini player shows the restored track paused at the saved position | MVP |

Welcome copy states: music stays on device or in the user's Telegram account; Nava is GPL-3.0; this is not affiliated with GramMusic or Telegram the company. Link to the license in About, not a wall of legal text.

## Edge cases

- Process death mid-onboarding: `OnboardingSettings` flags say which permission step was handled. Start again at the first incomplete step. Do not show Welcome twice if `audioPermissionHandled` is true.
- User denies audio and chooses demo: Library shows demo tracks and an empty local section. No crash.
- User backgrounded the app on the code screen: TDLib keeps running. On return, show the same `AuthState`.
- `onboarding.completed` is true but the Telegram session is dead: open Library, not onboarding. Show the signed-out banner from UF-14.
- A second profile on the phone is a separate Android user and a separate install data directory. Nothing special to build.
- RTL: the Continue button stays at the end edge. The pager dots, if any, are not used; this is a linear stack, not a carousel.
