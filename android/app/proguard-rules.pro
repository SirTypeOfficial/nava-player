# SPDX-License-Identifier: GPL-3.0-or-later
# R8 rules for the Nava app. Room, Media3, Coil, Koin and DataStore ship their own consumer
# rules; keep this file for app-specific additions only.

# Keep line numbers for readable crash stack traces.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Shizuku loads the user service by name in its own process.
-keep class io.github.sirtypeofficial.nava.local.platform.TelegramDataUserService { *; }
-keep class io.github.sirtypeofficial.nava.local.platform.AudioCandidate { *; }
-keep class io.github.sirtypeofficial.nava.local.platform.ITelegramDataService { *; }
-keep class io.github.sirtypeofficial.nava.local.platform.ITelegramDataService$Stub { *; }
-keep class io.github.sirtypeofficial.nava.local.platform.ITelegramDataService$Stub$Proxy { *; }
