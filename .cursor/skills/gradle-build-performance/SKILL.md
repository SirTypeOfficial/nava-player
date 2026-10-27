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
Before changing anything, check current values (`echo %GRADLE_USER_HOME%`, `where java`, `sdkmanager --version`); tools may already be installed but off PATH.
- `GRADLE_USER_HOME=D:\dev\.gradle` (user env var). Never let it default to `C:\Users\<u>\.gradle`.
- `ANDROID_HOME=D:\dev\Android\Sdk`, `ANDROID_AVD_HOME=D:\dev\Android\avd`, `ANDROID_USER_HOME=D:\dev\.android`.
- Project checkout on D (e.g. `D:\dev\nava-player`). Kotlin daemon & Gradle temp follow GRADLE_USER_HOME.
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
- Read secrets with `providers.fileContents(layout.projectDirectory.file("local.properties"))` or a small `Properties` load at configuration time, never inside tasks.

## Daily commands (cheap first)
- `./gradlew :module:assembleDebug` rather than root `build`.
- `--offline` when dependencies are cached; `--quiet` to keep agent context small.
- Diagnose slowness: `./gradlew assembleDebug --scan` is external (needs approval to publish) → prefer `--profile` (local HTML in build/reports/profile).
- Disk check before big builds: free space on C and D; clean with `./gradlew clean` + delete `D:\dev\.gradle\caches\build-cache-*` older than 30 days if D is low.

## Dependency updates
Use `gradle/libs.versions.toml` + Renovate/Dependabot PRs; only stable versions unless a feature truly needs alpha (document why).
