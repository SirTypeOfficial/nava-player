---
name: gradle-build-performance
description: Fast, reproducible Gradle builds for Nava on a Windows 11 PC with a nearly full C drive - version catalog, build-logic convention plugins, configuration cache, build cache, parallelism, JVM args, and keeping GRADLE_USER_HOME/Android SDK/AVDs on drive D. Use when editing any *.gradle.kts, libs.versions.toml, gradle.properties, or when builds are slow or fail on disk space.
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
  inspired-by: new-silvermoon/awesome-android-agent-skills gradle-build-performance (Apache-2.0), Kotlin/kotlin-agent-skills kotlin-tooling-agp9-migration (Apache-2.0), Gradle & AGP docs
---

# Gradle build performance

## Machine layout (owner's PC, Windows 11)
Before changing anything, check current values (`Write-Output $env:GRADLE_USER_HOME`, `Get-Command java`, `sdkmanager --version`). Tools may already be installed but off PATH. Standing rule: `AGENTS.md` section 7. Do not delete SDKs, Docker or WSL data, other projects, or old worktrees.
- `GRADLE_USER_HOME=D:\Dev\.gradle`. Never let it default to `C:\Users\<you>\.gradle`.
- `ANDROID_HOME=D:\Dev\Android\Sdk` (platforms 34–36, build-tools 36.0.0). AVDs and Android user data stay on D, not on C.
- Worktrees live on D under `D:\Dev\...`. Kotlin daemon and Gradle temp follow `GRADLE_USER_HOME`. PowerShell 5 uses `;`, not `&&`.
- JDK 21 (Android Studio's bundled JBR is fine): set `org.gradle.java.home` only if needed; prefer Gradle toolchains + foojay resolver.

## gradle.properties (project)
```
org.gradle.jvmargs=-Xmx4g -XX:+UseParallelGC -Dfile.encoding=UTF-8
kotlin.daemon.jvmargs=-Xmx3g
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configuration-cache=true
org.gradle.configuration-cache.parallel=true
android.useAndroidX=true
android.nonTransitiveRClass=true
kotlin.code.style=official
```
(Lower -Xmx if the PC has <= 16 GB RAM.)

## Structure
- All versions/plugins in `gradle/libs.versions.toml` (`[versions] [libraries] [bundles] [plugins]`). No version literals in module scripts.
- `build-logic/` included build with convention plugins (`nava.android.application`, `nava.kmp.library`, `nava.compose`, `nava.room`, `nava.test`). Module scripts stay < 30 lines.
- `settings.gradle.kts`: `enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")`, `dependencyResolutionManagement { repositoriesMode = FAIL_ON_PROJECT_REPOS }`.
- KSP (not kapt). Avoid `buildSrc` (invalidates whole build on change).
- AGP 9.x: KMP libraries use `com.android.kotlin.multiplatform.library`; built-in Kotlin replaces `org.jetbrains.kotlin.android` in Android-only modules. Follow `Kotlin/kotlin-agent-skills` `kotlin-tooling-agp9-migration` if a migration error appears.

## Keep config-cache compatible
- No `project.` access inside task actions; use `providers.gradleProperty`, `layout.buildDirectory`.
- Signing and Telegram keys are files under `~/.nava-keys/` (skill `android-security-secrets`), not `local.properties`. Load any properties at configuration time with `providers.fileContents`, never inside task actions. `local.properties` holds the local SDK dir and is never committed or printed.

## Daily commands (cheap first)
- `./gradlew :module:assembleDebug` rather than root `build`.
- `--offline` when dependencies are cached; `--quiet` to keep agent context small.
- Diagnose slowness: `./gradlew assembleDebug --scan` is external (needs approval to publish) → prefer `--profile` (local HTML in build/reports/profile).
- Disk check before big builds: free space on C and D. C is tight. Caches live in `D:\Dev\.gradle`. Do not delete SDKs, Docker or WSL data, other projects, or old worktrees. Ask the owner before pruning caches.

## Dependency updates
Use `gradle/libs.versions.toml` + Renovate/Dependabot PRs; only stable versions unless a feature truly needs alpha (document why).
