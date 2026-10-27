# SPDX-License-Identifier: GPL-3.0-or-later
# R8 rules for the Nava app. Room, Media3, Coil, Koin and DataStore ship their own consumer
# rules; keep this file for app-specific additions only.

# Keep line numbers for readable crash stack traces.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
