# Nava

Nava is a professional Android music player. It plays audio from the user's own Telegram account, through official TDLib and the user's own `api_id` and `api_hash`, and audio that is already on the phone. Both show up in one library, with source badges, duplicate hiding, and several themes.

The application id is `io.github.sirtypeofficial.nava`. The name is temporary. A coding session starts with [docs/PROJECT_MEMORY.md](docs/PROJECT_MEMORY.md), then the standing rules in [AGENTS.md](AGENTS.md) and the docs under `docs/`.

Nava is a separate program. It is not affiliated with Telegram.

## Principles

Standing rules for agents and releases are in [AGENTS.md](AGENTS.md).

- Official TDLib only, at the pin in `docs/TDLIB_VERSION.md`. Music already downloaded by Telegram on the device is detected, linked, and played locally. It is not downloaded again (`docs/specs/telegram-downloads-reuse.md`).
- `foss` has no Google, Firebase, Play, or ML Kit. `gms` adds Firebase Crashlytics only after explicit opt-in, and that switch is off by default.
- GPL-3.0-or-later. Inspired by grammusic-ios by @Haskeptic. That project's name, logo, and brand are not used.
- Release signing keys and Telegram build keys live only in `~/.nava-keys/` outside this repository. Every update uses the same upload key.

## Documentation

Product specification (Persian): [docs/PRODUCT_SPEC.fa.md](docs/PRODUCT_SPEC.fa.md).

## Start here

| Document | What it is |
|---|---|
| [docs/PROJECT_MEMORY.md](docs/PROJECT_MEMORY.md) | Durable project memory: vision, requirements, decision log, releases, known issues, and how agents work together. Read this first; append new decisions to its log. |
| [docs/HANDBOOK.md](docs/HANDBOOK.md) | Vision, principles, glossary, MVP versus 1.0, license. Persian summary at the top. |
| [docs/PLAN.md](docs/PLAN.md) | Full engineering plan (Persian), including the feature catalog and phases. |
| [docs/IMPLEMENTATION_GUIDE.md](docs/IMPLEMENTATION_GUIDE.md) | Phase 0 and Phase 1 tickets, and the Windows 11 D: drive setup. |
| [docs/SKILLS.md](docs/SKILLS.md) | Cursor skills, vendored upstream copies, and the path map from those skills onto this repo. |
| [docs/PROGRESS.md](docs/PROGRESS.md) | Empty handoff log. One short block per finished ticket. |
| [docs/TDLIB_VERSION.md](docs/TDLIB_VERSION.md) | Pinned TDLib version (1.8.69) and how to fill in the commit. |
| [AGENTS.md](AGENTS.md) | Standing rules and the session entry point. |
| [docs/adr/README.md](docs/adr/README.md) | Decisions that were open in the plan, with the default that coding should follow. |

## Architecture

| Document | What it is |
|---|---|
| [docs/architecture/overview.md](docs/architecture/overview.md) | Layers, module graph, source sets. |
| [docs/architecture/modules.md](docs/architecture/modules.md) | Responsibilities and Kotlin signatures. |
| [docs/architecture/dependencies.md](docs/architecture/dependencies.md) | Who may depend on whom. |
| [docs/architecture/threading.md](docs/architecture/threading.md) | Coroutines and dispatchers. |
| [docs/architecture/errors.md](docs/architecture/errors.md) | `NavaError` and retries. |
| [docs/architecture/di.md](docs/architecture/di.md) | Koin modules. |
| [docs/architecture/persistence.md](docs/architecture/persistence.md) | Room schema and ER diagram. |
| [docs/architecture/caching-and-storage.md](docs/architecture/caching-and-storage.md) | On-disk layout and eviction. |
| [docs/architecture/security.md](docs/architecture/security.md) | Credentials, session, wipe. |

## Behavior

| Document | What it is |
|---|---|
| [docs/user-flows/README.md](docs/user-flows/README.md) | Index of user flows. |
| [docs/user-flows/first-launch.md](docs/user-flows/first-launch.md) | First launch and onboarding. |
| [docs/user-flows/permissions.md](docs/user-flows/permissions.md) | Local audio and notifications. |
| [docs/user-flows/telegram-setup.md](docs/user-flows/telegram-setup.md) | API credentials, phone, code, 2FA, QR, logout. |
| [docs/user-flows/import-chats.md](docs/user-flows/import-chats.md) | Choosing chats to import. |
| [docs/user-flows/library-browsing.md](docs/user-flows/library-browsing.md) | Library browsing. |
| [docs/user-flows/search.md](docs/user-flows/search.md) | Search. |
| [docs/user-flows/playback-and-queue.md](docs/user-flows/playback-and-queue.md) | Playback and queue. |
| [docs/user-flows/now-playing-and-lyrics.md](docs/user-flows/now-playing-and-lyrics.md) | Now Playing and lyrics. |
| [docs/user-flows/playlists-and-favorites.md](docs/user-flows/playlists-and-favorites.md) | Playlists and favorites. |
| [docs/user-flows/duplicates.md](docs/user-flows/duplicates.md) | Duplicate hiding and review. |
| [docs/user-flows/theme-selection.md](docs/user-flows/theme-selection.md) | Themes. |
| [docs/user-flows/offline-downloads.md](docs/user-flows/offline-downloads.md) | Streaming cache and later downloads. |
| [docs/user-flows/settings.md](docs/user-flows/settings.md) | Settings. |
| [docs/user-flows/errors-and-empty.md](docs/user-flows/errors-and-empty.md) | Empty and error states. |

## Screens, algorithms, UI

| Document | What it is |
|---|---|
| [docs/screens/inventory.md](docs/screens/inventory.md) | Screen list. |
| [docs/screens/navigation.md](docs/screens/navigation.md) | Navigation graph and routes. |
| [docs/screens/](docs/screens/) | One spec per screen (`s01` through `s25`). |
| [docs/algorithms/README.md](docs/algorithms/README.md) | Pure functions, complexity, and test tables. |
| [docs/ui/design-system.md](docs/ui/design-system.md) | Tokens, presets, type, motion. |
| [docs/ui/components.md](docs/ui/components.md) | Component catalog. |
| [docs/ui/compose-structure.md](docs/ui/compose-structure.md) | Package layout. |
| [docs/ui/localization-rtl.md](docs/ui/localization-rtl.md) | English and Persian strings, RTL rules. |

## License and credits

Nava is free software under the GNU General Public License, version 3 or any later version. See [LICENSE](LICENSE) and [NOTICE](NOTICE).

Inspired by [grammusic-ios](https://github.com/TheMalenia/grammusic-ios) by @Haskeptic. Nava is a separate program. Portions of the design and algorithms are derived from that repository, GPL-2.0-or-later. Only commit `8eb5080` and later were consulted. That project's name, logo, and brand are not used.

TDLib is copyright Telegram and licensed under the Boost Software License 1.0. It is built with OpenSSL 3.x (Apache-2.0). Vazirmatn and Source Sans 3, when added, stay under the SIL Open Font License 1.1.
