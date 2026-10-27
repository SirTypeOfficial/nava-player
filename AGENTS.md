# Agent guide for Nava

Nava is a professional Android music player for Telegram (official TDLib, the user's own `api_id` and `api_hash`) and on-device audio, in one library. The repository is GPL-3.0-or-later. The product is not GramMusic. Credit and trademark rules are in `docs/HANDBOOK.md`.

This repository's source of truth for scope is `docs/PLAN.md`. Where that plan left a choice open, `docs/adr/` records a Proposed default. Implement the default. Do not reopen the choice inside a feature pull request.

## Before you write code

1. Read `docs/HANDBOOK.md` (the Persian summary at the top is enough to confirm you have the right product, then the English sections).
2. Read the ticket in `docs/IMPLEMENTATION_GUIDE.md` from top to bottom, including dependencies.
3. Read every doc the ticket names. Also read the screen spec and the user flow if the ticket touches UI.
4. If the ticket is an algorithm, read `docs/algorithms/` for that algorithm and implement it in `commonMain` with the test table. Do not invent a second behavior in the UI.

## Models and tools

- Use Grok models only.
- Do not spawn computer-use, browser-testing, or explore subagents.
- Verify with unit tests, Robolectric, Compose tests, and Gradle. Do not claim a real device was tested.
- Do not install the Android SDK, NDK, or TDLib on a machine that is not the owner's Windows PC. CI builds TDLib.

## Architecture

- Module graph: `docs/architecture/overview.md`.
- Public interfaces: `docs/architecture/modules.md`. Change a signature only by editing that file in the same PR.
- Dependency direction and forbidden imports: `docs/architecture/dependencies.md`.
- Threads, errors, Koin: `docs/architecture/threading.md`, `errors.md`, `di.md`.
- Schema and files: `docs/architecture/persistence.md`, `caching-and-storage.md`, `security.md`.

`commonMain` must not import Android, ExoPlayer, OkHttp, Hilt, or `java.awt`.

## Secrets

Never commit or log `api_hash`, `api_id` values that are real, phone numbers, login codes, passwords, or the TDLib encryption key. `local.properties` stays untracked. Debug samples in tests must be obvious fakes. Details: `docs/architecture/security.md` and `.cursor/rules/secrets.mdc`.

## Style

- Kotlin, 4 spaces, explicit types on public signatures.
- SPDX header on every Kotlin and Gradle Kotlin file, third line when the file ports a GramMusic algorithm. See the handbook.
- Conventional Commits. `Signed-off-by` trailer.
- One ticket, one branch, one PR. Branches for agent work use the form the session instructions require.
- UI strings come from the catalog in `docs/ui/localization-rtl.md`. Add a key there in the same PR.
- No GramMusic name, logo, or palette name (Nocturne, Aurora) in the product.

## Tests

- Algorithm tickets include the test table from the spec.
- Pure functions do not touch disk, network, or `System.currentTimeMillis()`.
- Pass a clock and a `Random` in.
- Fakes, not the production Koin graph, except `KoinGraphTest`.

## Docs

Behavior changes update the spec in the same PR. The Persian summary in the handbook stays accurate if the product scope changes. ADR status moves from Proposed to Accepted only when the product owner says so.

## Order of work

Phase 0 tickets, then Phase 1, in the order the guide lists, respecting "Depends on". Do not pull Phase 2 features forward.
