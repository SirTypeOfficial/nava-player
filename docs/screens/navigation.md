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
| Library when it is the start destination | Leave the activity |
| Album, Artist, Chat, Settings and children | Pop |
| Now Playing | Pop to the underlying tab. Playback continues |
| Search opened as a tab | Stay in the app, switch is not a push |

After onboarding, the start destination is `Library`. The onboarding graph is removed with `popUpTo` inclusive so Back does not return to the phone screen.

## Deep links

None in MVP. Do not register an intent filter beyond `MAIN` / `LAUNCHER`.
