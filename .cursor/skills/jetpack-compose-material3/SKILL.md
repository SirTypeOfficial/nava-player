---
name: jetpack-compose-material3
description: Nava UI rules for Jetpack Compose / Compose Multiplatform with Material 3 - theme engine (dynamic color, dark, AMOLED, preset palettes), design tokens, RTL-safe layouts, accessibility, previews and state hoisting. Use when building or reviewing any screen, component, theme or animation.
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
  inspired-by: android/skills edge-to-edge & jetpack-compose-performance (Apache-2.0), chrisbanes/skills compose-* (Apache-2.0), skydashnet/material-design-3-ui-skill (MIT)
---

# Compose + Material 3 for Nava

## Theme engine (single source of truth)
- Direction is the dark-first bold design system in ROADMAP 0.7.0, implemented by this theme engine. Light, system, AMOLED, presets, and dynamic color stay available. New layout work follows the dark-first system. English and Persian string parity, and RTL, are first-class (`AGENTS.md` section 11).
- `NavaTheme(themeSpec: ThemeSpec, content)` in `shared/ui/theme`. `ThemeSpec` = `mode` (System/Light/Dark), `amoled: Boolean`, `palette` (Dynamic | Preset(id) | Custom(seed: Color)), `contrast`, `fontScaleOverride?`.
- Android 12+: `dynamicLightColorScheme/dynamicDarkColorScheme(context)`; otherwise generate from seed (material-kolor or MaterialKolor `rememberDynamicColorScheme(seed, isDark)`). AMOLED = dark scheme with `background/surface = Color.Black` and surfaceContainer* tokens darkened.
- Optional "album-art theming": derive seed from current artwork (androidx.palette on Android) and animate scheme changes with `animateColorAsState` per token (cap at 300 ms).
- Persist `ThemeSpec` in DataStore; read as `StateFlow` before first frame (no theme flash: use SplashScreen API `setKeepOnScreenCondition`).
- Tokens: use `MaterialTheme.colorScheme.*`, `typography.*`, `shapes.*` only. No hardcoded `Color(0xFF...)` or `sp` in screens. Spacing via `NavaSpacing` object (4/8/12/16/24/32 dp) in `CompositionLocal`.
- Typography: Vazirmatn for fa/ar + Latin fallback (see skill `localization-rtl-persian`).

## Layout and RTL
- Use `start`/`end`, never `left`/`right`; `Arrangement.Start`, `Alignment.Start`, `PaddingValues(start=..)`.
- Directional icons (back, next, queue arrows): `Icons.AutoMirrored.*` or `Modifier.graphicsLayer { if (rtl) scaleX = -1f }`. Media transport icons (play/skip) are NOT mirrored (they follow timeline convention); seek bar progress IS mirrored automatically by Slider.
- Edge-to-edge is mandatory (targetSdk 35+): `enableEdgeToEdge()` and `WindowInsets` handling - see vendor skill `edge-to-edge`.
- Adaptive: `NavigationSuiteScaffold` (bottom bar on phones, rail on tablets/foldables); list-detail for Library on wide screens.

## Component rules
- Stateless composables + hoisted state: `Screen(state: UiState, onEvent: (Event) -> Unit)`; a thin `ScreenRoute` collects the ViewModel with `collectAsStateWithLifecycle()`.
- Every list: `LazyColumn` with stable `key = { it.id }` and `contentType`. Artwork via Coil 3 (`AsyncImage`) with fixed size + `crossfade` and memory cache keys.
- Mini-player + full player: one `SharedTransitionLayout`; avoid recomposing the whole tree on position ticks - read progress in a small leaf composable (`Modifier.drawBehind`/lambda read).
- Bottom sheets for track actions; `SnackbarHost` for undo (delete/hide duplicate).

## Accessibility (must pass)
- Touch targets >= 48dp; `contentDescription` on icon-only buttons (localized); decorative images `null`.
- `Modifier.semantics { stateDescription = ... }` on play/pause and shuffle/repeat toggles; seek bar exposes `progressBarRangeInfo`.
- Contrast: check custom palettes against WCAG AA (4.5:1 body text) in a unit test.
- Support font scale 200% without clipping (test with Roborazzi at fontScale 2f).

## Previews and verification
- Each screen: `@Preview` for light, dark, AMOLED, RTL (`locale = "fa"`), fontScale 1.5. Previews take fake `UiState`, never ViewModels.
- Verify UI with Roborazzi screenshot tests + Compose UI tests (skill `android-testing`). Do not open a browser or start emulator-driving/computer-use agents to "look" at UI.

Performance details: `../vendor/android-skills/jetpack-compose-performance/SKILL.md` (load only for jank/recomposition work).
