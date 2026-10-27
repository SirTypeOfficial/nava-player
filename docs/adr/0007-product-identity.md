# ADR-0007: Product name, application id, and palette names

- Status: Proposed
- Date: 2026-10-27
- Deciders: temporary identity from the product owner, pending a final name

## Context

PLAN section 7.3 leaves the name open and suggests Nava as a temporary name that does not contain "gram" or "tele". The package id suggested there is `io.github.sirtypeofficial.nava`. The task that opened this documentation set uses that name and id.

PLAN section 4.4 lists example palettes including "Nocturne" and "Aurora", which are visual names used by GramMusic. GPL does not grant trademark or trade-dress rights. Using those names for our themes would blur the two products.

## Decision

- The user-visible name is **Nava** until a later ADR replaces it.
- `applicationId` and the Kotlin root package are `io.github.sirtypeofficial.nava`.
- `namespace` matches the application id.
- Do not use "GramMusic", "Nocturne", or "Aurora" in the UI, theme ids, or package names.
- MVP presets are **Ink**, **Ocean**, and **Firuze**. Later presets, already named so design work does not drift, are Dawn, Sunset, Forest, Mono, and Rose. Tokens are in `docs/ui/design-system.md`.
- The launcher icon is not the GramMusic logo. Phase 1 may ship a simple typographic "N" monogram in Ink. A final icon is a design task, not a port.

## Options considered

1. **Nava / the GitHub-based application id (chosen).** Matches the owner’s temporary choice. No "gram" or "tele" in the id.
2. **Keep coding under `com.example`.** Guarantees a migration of every file and of the TDLib session directory.
3. **Reuse upstream palette names.** Rejected. They identify the other product.

## Consequences

- Renaming later means an application-id change, which is a new install unless a migration is planned. Prefer confirming the name before the first APK anyone else installs. Internal debug builds may still use this id.
- TDLib files live under the application data directory, so they follow the id automatically.
- Reverse the name before P0-06 (the app module). Palette names can change up until P1-27 by editing the token file and the string resources.

## Confirmation

The product owner confirms this temporary identity or replaces it. Silence means implement it.
