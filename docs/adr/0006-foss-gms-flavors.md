# ADR-0006: foss and gms product flavors

- Status: Proposed
- Date: 2026-10-27
- Deciders: default from `docs/PLAN.md` sections 0 and 6, pending product-owner confirmation

## Context

The first release is a GitHub Release of an APK that can also be built for F-Droid later. Firebase Analytics and Crashlytics are optional in the iOS app and are not acceptable in a default GPL build that people cannot turn off. Play Services are also how Chromecast and ML Kit would arrive, both post-1.0 or `gms`-only.

`minSdk` 26 and `compileSdk` 36 are the PLAN defaults. `minSdk` 26 is Android 8.0, which still covers the Media3 and notification APIs we need without the oldest storage edge cases.

## Decision

- Product flavors `foss` (default) and `gms`, dimension `distribution`.
- `foss` does not depend on Firebase, Play Services, ML Kit, or Cast. It is what CI assembles and what developers install.
- `gms` may add those SDKs in Phase 4. Until that ticket, the `gms` source set is empty and its dependencies match `foss`, so the flavor switch stays real without pulling SDKs early.
- `google-services.json` is gitignored. A `gms` build without that file still compiles; analytics calls are no-ops behind `Analytics` interface whose `foss` implementation does nothing.
- `minSdk` is 26. `compileSdk` and `targetSdk` are 36.
- First public distribution is GitHub Releases of the `foss` APK. Play Store and F-Droid submission are out of scope until the product owner asks.

## Options considered

1. **Two flavors, foss default (chosen).** One codebase, a clean F-Droid story, an explicit place for proprietary SDKs.
2. **foss only.** Simpler, and it makes the later Cast/Crashlytics work a new dimension under time pressure.
3. **gms default.** Conflicts with the GPL-first release and with F-Droid.

## Consequences

- Tickets name the flavor they build. The default command is `assembleFossDebug`.
- Do not guard Play Services with `try/catch ClassNotFoundException` sprinkled through features. Use the `Analytics` / later `CastController` interface.
- Reverse the flavor split before P0-06. Changing `minSdk` after users install a build is a migration, so reject that part before the first APK leaves the machine.

## Confirmation

The product owner confirms or rejects this ADR. Silence means implement it.
