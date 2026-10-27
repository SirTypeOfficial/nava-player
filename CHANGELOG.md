# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.1.0] - 2026-10-27

### Added
- Room KMP database schema v1 with library repository and Koin dependency graph.
- MediaStore scanner for on-device music with runtime permission flow.
- Queue manager (shuffle, repeat off/all/one, move, remove, jump) and a Media3 `MediaSessionService` for background playback with a media notification.
- Material 3 "Ink" light and dark theme.
- Library screen with Songs, Albums and Artists tabs, album and artist detail screens.
- Mini player, Now Playing screen with seek bar and transport controls, and a queue sheet.
- English and Persian (RTL) strings.
- Gradle build with version catalog and `build-logic` convention plugins (`nava.kmp.library`, `nava.android.app`, `nava.android.library`, `nava.compose`).
- Kotlin Multiplatform module graph: `:shared:model`, `:shared:database`, `:shared:settings`, `:shared:dedup`, `:shared:library`, `:shared:player:api`, `:shared:local`, `:shared:telegram:api`, `:shared:ui:designsystem`, `:android:player`, `:android:local`, `:android:app`.
- Android app shell `io.github.sirtypeofficial.nava` with `foss` and `gms` flavors, minSdk 26, and backup rules that exclude TDLib and secure storage.
- Debug-only Telegram credential prefill from `local.properties` or environment variables; release builds carry no credentials.
- Domain model types, `CopyId` helpers and `TextFold` with Persian/Arabic folding.

### Changed
- TDLib pin set to 1.8.69 at commit `0e88653dcbf4e44c73cb655a05b58cd749a91169`.