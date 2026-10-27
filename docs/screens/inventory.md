# Screen inventory

Routes are the type-safe names in [`navigation.md`](navigation.md). Sheets that are not destinations are marked Sheet. Phase is when the screen first ships. Later actions on an earlier screen are called out in the screen spec, not as extra rows.

| ID | Screen | Phase | Route or kind | Opens from |
|---|---|---|---|---|
| S01 | Welcome | MVP | `Welcome` | Cold start when onboarding is incomplete |
| S02 | Audio permission | MVP | `AudioPermission` | S01 |
| S03 | Notification permission | MVP | `NotificationPermission` | S02 |
| S04 | API credentials | MVP | `Credentials` | S03 Sign in, Settings when logged out |
| S05 | Phone number | MVP | `Phone` | S04 |
| S06 | Confirmation code | MVP | `Code` | S05 |
| S07 | Two-factor password | MVP | `Password` | S06 when `WaitPassword` |
| S23 | QR sign-in | MVP | `QrLogin` | S05 |
| S08 | Import chats | MVP | `ImportChats` | After `AuthState.Ready` on first run, Settings |
| S09 | Library | MVP | `Library` | Bottom nav, end of onboarding |
| S10 | Album | MVP | `Album` | S09, S13, track menu |
| S11 | Artist | MVP | `Artist` | S09, S10, track menu |
| S12 | Chat audio | MVP | `ChatAudio` | S09 chat chip, S08 after import is not auto-nav |
| S13 | Search | MVP | `Search` | Bottom nav or Library search icon. One route, bottom nav selects it |
| S14 | Now Playing | MVP | `NowPlaying` | Mini player |
| S15 | Queue | MVP | Sheet over S14 | S14 queue button |
| S16 | Lyrics | Phase 3 | `Lyrics` | S14 |
| S17 | Favorites | MVP | `Favorites` | Bottom nav, heart target |
| S18 | Duplicate review | Phase 3 | `Duplicates` | Settings |
| S24 | Version picker | MVP | Sheet | Track menu |
| S25 | Track menu | MVP | Sheet | Long-press a `TrackRow` |
| S19 | Theme | MVP | `Theme` | Settings |
| S20 | Downloads | MVP | `Downloads` | Settings |
| S21 | Settings | MVP | `Settings` | Library top bar |
| S22 | About | MVP | `About` | Settings |

Not screens: the mini player (component), the duplicate hint banner (component on S09), dialogs for logout and delete.

Deferred, do not invent while building MVP: Home, folder browser, genres, hidden songs, equalizer, share card, stats, Android Auto, widgets. Their behavior is in `docs/PLAN.md` section 4.5 and the user flows. The first ticket of that phase writes the screen spec before the UI.
