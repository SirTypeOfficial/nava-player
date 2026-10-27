# Compose package structure

UI is Compose Multiplatform in shared modules. The activity is a thin host.

## Modules

```text
:shared:ui:designsystem
  io.github.sirtypeofficial.nava.designsystem
    theme/        NavaTheme, tokens, presets, contrast helper
    component/    one file per catalog component
    preview/      preview fixtures, not used by the app runtime

:shared:ui:navigation
  io.github.sirtypeofficial.nava.navigation
    Route.kt

:shared:ui:feature-auth
  io.github.sirtypeofficial.nava.auth
    WelcomeScreen.kt
    WelcomeViewModel.kt
    ... one screen file and one view model file per route

:shared:ui:feature-library
  io.github.sirtypeofficial.nava.library.ui

:shared:ui:feature-player
  io.github.sirtypeofficial.nava.player.ui

:shared:ui:feature-settings
  io.github.sirtypeofficial.nava.settings.ui

:android:app
  io.github.sirtypeofficial.nava
    NavaActivity.kt
    NavaApp.kt          NavHost and shell
    di/                 Koin modules that need Context
```

A screen file holds the composable and a `UiState` data class. The ViewModel maps repository data into `UiState`. The composable does not import DAOs or `TelegramClient`.

## Host

```kotlin
@Composable
fun NavaApp(settings: AppSettings, dynamic: ColorScheme?) {
    NavaTheme(settings, dynamic) {
        Scaffold(
            bottomBar = { if (showBar) NavaBar(...) },
        ) { padding ->
            Box(Modifier.padding(padding)) {
                NavHost(...)
                if (showMini) MiniPlayer(...)
            }
        }
    }
}
```

`NavaActivity` collects settings, builds a dynamic scheme when allowed, and calls `NavaApp`. It requests runtime permissions only through the permission screens' callbacks.

## Previews and screenshots

Each component preview has a light and a dark variant. Roborazzi shots for S09 and S14, light and dark, LTR and RTL, are ticket P1-27. Goldens live in the module's screenshot directory and are reviewed in the PR. An agent does not "update goldens" to hide a real layout change without saying so in the PR.

## What does not go in Compose

The playback service, the notification, TDLib, and MediaStore. They are Android classes the ViewModel reaches through interfaces.

## Resource files

Strings and fonts live in `:android:app` `src/main/res` for MVP, because Compose Multiplatform resource handling changes between versions. Ticket P0-02 checks the Compose Multiplatform version's resource story. If `composeResources` is stable for that version, strings live in `:shared:ui:designsystem/composeResources` instead, and feature modules read them with the Compose resource API. Pick one in P0-01 and write the choice at the top of this file's PR. Do not split strings across both systems.

Fonts follow the same decision.
