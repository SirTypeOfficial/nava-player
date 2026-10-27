# ADR-0008: Navigation Compose

- Status: Proposed
- Date: 2026-10-27
- Deciders: default from `docs/PLAN.md` section 2.1, pending product-owner confirmation

## Context

The app has an onboarding stack and a main shell with a bottom bar, a mini player, and full-screen player. PLAN allows Navigation Compose (multiplatform, type-safe), Voyager, or Decompose. Routes are listed in `docs/screens/navigation.md` and must stay the same no matter which library renders them.

Compose Multiplatform is already the UI toolkit (ADR-0001). A navigation library that shares routes between Android and a later iOS Compose host avoids a second router.

## Decision

Use **Navigation Compose** with type-safe routes (`kotlinx.serialization` route types).

- Route classes live in `:shared:ui:navigation` and are the only route names. Strings like `"library"` are not passed around by features.
- The Android activity hosts one `NavHost`. Onboarding and the main shell are nested graphs.
- The mini player is not a destination. It overlays the shell scaffold and hides on Now Playing and during onboarding.
- Bottom destinations for MVP: Library, Search, Favorites. Settings is an icon on Library, not a tab.
- Dialogs and sheets (track menu, version picker, queue) are routes or `ModalBottomSheet` state owned by the current screen. They are specified per screen. They do not get their own Activity.

## Options considered

1. **Navigation Compose (chosen).** Official, type-safe, and the multiplatform artifact tracks Compose.
2. **Voyager.** Screen model is pleasant and it is another stack to learn beside the official one.
3. **Decompose.** Strong component tree, more structure than this app needs in Phase 1.

## Consequences

- Deep links are declared on the route, not inside a composable. MVP deep links: none required. Phase 4 may add `nava://copy/{id}`.
- Reverse this decision before P1-02 (the first real NavHost). The route list itself should survive a library change.

## Confirmation

The product owner confirms or rejects this ADR. Silence means implement it.
