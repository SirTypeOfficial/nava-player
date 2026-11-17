# Navigation

ADR-0008. One activity, one `NavHost`. Onboarding is a nested graph that is not on the back stack once `onboarding.completed` is true.

## Graph

```mermaid
flowchart TD
  Welcome[S01 Welcome]
  Audio[S02 Audio]
  Notif[S03 Notifications]
  Creds[S04 Credentials]
  Phone[S05 Phone]
  Code[S06 Code]
  Pass[S07 Password]
  Qr[S23 QR]
  Import[S08 Import]
  Library[S09 Library]
  Album[S10 Album]
  Artist[S11 Artist]
  Chat[S12 Chat]
  Search[S13 Search]
  Fav[S17 Favorites]
  Now[S14 Now Playing]
  Lyrics[S16 Lyrics]
  Theme[S19 Theme]
  Settings[S21 Settings]
  Downloads[S20 Downloads]
  About[S22 About]
  Dup[S18 Duplicates]
  Welcome --> Audio --> Notif
  Notif -->|demo| Library
  Notif -->|sign in| Creds --> Phone
  Phone --> Code
  Phone --> Qr
  Code --> Pass
  Code --> Import
  Pass --> Import
  Qr --> Import
  Import --> Library
  Library --> Album --> Artist
  Library --> Artist
  Library --> Chat
  Library --> Search
  Library --> Fav
  Library --> Settings
  Search --> Album
  Search --> Now
  Library --> Now
  Fav --> Now
  Now --> Lyrics
  Settings --> Theme
  Settings --> Downloads
  Settings --> About
  Settings --> Import
  Settings --> Creds
  Settings --> Dup
```

Bottom navigation destinations: `Library`, `Search`, `Favorites`. The bar is hidden on the onboarding graph and on `NowPlaying` and `Lyrics`.

## Routes

```kotlin
@Serializable sealed interface Route {
    @Serializable data object Welcome : Route
    @Serializable data object AudioPermission : Route
    @Serializable data object NotificationPermission : Route
    @Serializable data object Credentials : Route
    @Serializable data object Phone : Route
    @Serializable data object Code : Route
    @Serializable data object Password : Route
    @Serializable data object QrLogin : Route
    @Serializable data object ImportChats : Route
    @Serializable data object Library : Route
    @Serializable data class Album(val id: String) : Route
    @Serializable data class Artist(val id: String) : Route
    @Serializable data class ChatAudio(val accountId: String, val chatId: Long) : Route
    @Serializable data object Search : Route
    @Serializable data object Favorites : Route
    @Serializable data object NowPlaying : Route
    @Serializable data object Lyrics : Route
    @Serializable data object Duplicates : Route
    @Serializable data object Theme : Route
    @Serializable data object Downloads : Route
    @Serializable data object Settings : Route
    @Serializable data object About : Route
}
```

## Shell

```text
+----------------------------------+
| destination content              |
|                                  |
|----------------------------------|
| Mini player, if queue non-empty  |
| and destination is not NowPlaying|
|----------------------------------|
| Library | Search | Favorites     |
+----------------------------------+
```

The mini player is a composable sibling of `NavHost`, not a route. Queue (S15), track menu (S25), and version picker (S24) are `ModalBottomSheet`s owned by the screen that opened them. They are not in the back stack. The system back gesture closes the sheet first, then pops the route.

## Back behavior

| From | Back |
|---|---|
| Onboarding steps except Welcome | Previous onboarding step |
| Welcome | Leave the activity |
| Home when it is the start destination | Leave the activity |
| Library, Folders, or Search at that root | Home |
| A screen opened on a tab | Pop within that tab |
| Now Playing sheet | Drag down or system back closes the sheet. Playback continues |
| Search with the keyboard open | Hide the keyboard first |

Home, Library, Folders, and Search each keep their own back stack. Switching uses `popUpTo(startDestination)` with `saveState = true` only when a screen sits above the start destination (an empty save drops Home on the next back), plus `launchSingleTop` and `restoreState = true`. Re-tapping the current tab pops that tab to its root. Re-tapping the root scrolls its list to the top (instant when Reduce motion is on). The highlighted pill item is the tab root still on the stack, including when an album or playlist was opened from Home. Deep links and shortcuts still push onto the current stack; they do not build a new graph.

After onboarding, the start destination is `Home`. The onboarding graph is removed with `popUpTo` inclusive so Back does not return to the phone screen.

## Deep links

None in MVP. Do not register an intent filter beyond `MAIN` / `LAUNCHER`.
