# Nava 0.9.0 performance

Measured 26 November 2026 on the maintainer PC. Cold start and scroll jank are not in this file. The operator adds emulator timings.

Plan baseline for 0.8.5 on emulator nava34, same session: cold start 453 ms, startup rescan 774 ms, first full scan 54.7 s, Folders scroll jank 3.5 %, gms arm64 APK 26,407,619 bytes, gms universal 30,116,797 bytes.

## Universal gms release APK

Command:

```text
.\gradlew.bat :android:app:assembleGmsRelease -Pnava.allAbis=true --no-daemon --console=plain
```

`apkanalyzer` from `D:\Dev\Android\Sdk\cmdline-tools\latest`. The sizes below were measured on versionCode 14 (0.8.5). This release is versionName 0.9.0, versionCode 15. Cold start and scroll jank are still the operator's measurement.

| | Before T9 | After T9 |
|---|---:|---:|
| File size (bytes) | 30,163,621 | 30,157,009 |
| Download size (bytes) | 17,004,886 | 17,000,944 |

File size dropped by 6,612 bytes. Download size dropped by 3,942 bytes.

Largest raw entries after T9:

| Bytes | Entry |
|---:|---|
| 19,812,640 | `/lib/arm64-v8a/libtdjni.so` |
| 2,099,062 | `/classes2.dex` |
| 1,917,170 | `/classes.dex` |
| 1,281,456 | `/lib/arm64-v8a/libsqliteJni.so` |
| 1,254,892 | `/lib/armeabi-v7a/libsqliteJni.so` |
| 1,189,688 | `/lib/x86_64/libsqliteJni.so` |
| 1,140,764 | `/lib/x86/libsqliteJni.so` |
| 704,432 | `/resources.arsc` |

`resources.arsc` was 711,044 bytes before. The 19 unused strings removed from both locales account for that drop. `libtdjni.so` is arm64 only and was not touched. The four `libsqliteJni.so` copies are there because `-Pnava.allAbis=true` lifts the arm64-only filter. The phone sideload build stays arm64. No runtime dependency was unused: paging, Glance, ZXing, Palette, Coil, Media3, and Crashlytics are referenced, and R8 already shrinks Material icons.

## Startup and lists

`Application.onCreate` still only starts Koin, the crash reporter, and the log. Opening the database, the MediaStore scan, and the player stay behind the first drawn frame.

The debug log file is read on a background thread. A write that arrives first waits for that read, then appends, so a crash line is not saved over the previous log. The path is `dataDir/files/debug-log.txt`, the same file as `filesDir`, without calling `filesDir` during `onCreate`.

Song rows no longer build a nested composition per cover. The decode size follows the view: a row uses its token, and the full player and full-bleed headers use the size on screen, capped at 512 px. The memory-cache key includes that edge, so a row thumbnail is not reused as the player cover. The track's own embedded picture is still tried before the MediaStore thumbnail and the album picture.

## R8 keep rules

`android/app/proguard-rules.pro` was reviewed and left as it is. It keeps line numbers, `org.drinkless.tdlib.**` for JNI, and the Shizuku user-service classes that are loaded by name. Room, Media3, Coil, Koin, and DataStore ship their own consumer rules.

## Not measured here

Cold start, startup rescan, first full scan, and scroll jank need the emulator. Do not treat the APK delta as a device timing.
