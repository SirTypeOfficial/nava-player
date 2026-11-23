# نقشه‌ی موزیک‌پلیر اندروید (Telegram + لوکال)، بر پایه‌ی پورت GramMusic iOS — نسخه‌ی ۲ (پیش‌نویس برای تأیید)

> وضعیت: **فقط برنامه‌ریزی**. هنوز هیچ کدی نوشته نشده، چیزی نصب نشده، هیچ ریپویی ساخته نشده و با کسی تماس گرفته نشده.
> تاریخ: سه‌شنبه ۲۷ اکتبر ۲۰۲۶ (به وقت تهران، UTC+3:30)
> منبع: `https://github.com/TheMalenia/grammusic-ios`، commit `21ae9cc` (آخرین commit، ۹ اکتبر ۲۰۲۶، 17:34 به وقت تهران)
> این کار **پورت یک کد متن‌باز GPL** است، نه مهندسی معکوس.
> **تغییر نسبت به نسخه‌ی ۱:** هدف از «پورت اندروید GramMusic» به «یک موزیک‌پلیر کامل اندروید» تغییر کرد: دو منبع (تلگرام + موسیقی روی گوشی) در یک کتابخانه، مدیریت و مخفی‌کردن duplicateها، چند تم، تقریباً همه‌ی قابلیت‌های ممکن، و معماری **Kotlin Multiplatform** برای اینکه بعداً نسخه‌ی iOS هم ساخته شود. نسخه‌ی قبلی در `PLAN.v1.md` نگه داشته شده.

---

## ۰. خلاصه‌ی مدیریتی

- **محصول:** یک موزیک‌پلیر اندروید که **هم فایل‌های صوتی تلگرام** (با TDLib رسمی و `api_id`/`api_hash` خودت) و **هم موسیقی روی گوشی** (MediaStore + پوشه‌هایی که با SAF انتخاب می‌کنی) را در **یک کتابخانه‌ی واحد** نشان می‌دهد. هر آهنگ برچسب منبع دارد و صفحه‌های هنرمند و آلبوم از هر دو منبع ادغام می‌شوند.
- **Duplicateها:** تشخیص نسخه‌های تکراری بین چت‌های تلگرام و فایل‌های لوکال (با `remoteUniqueId`، عنوان+هنرمند نرمال‌شده با تلورانس مدت، حجم/hash، و بعداً اثر انگشت صوتی Chromaprint)، یک toggle «مخفی‌کردن duplicateها»، قوانین «نسخه‌ی ترجیحی» (لوکال به تلگرام، bitrate بالاتر و…) و صفحه‌ی بازبینی.
- **تم‌ها:** Material You (رنگ پویا)، روشن/تیره/AMOLED، چند پالت آماده، انتخاب Accent، رنگ‌گرفتن Now Playing از کاور؛ موتور تم بر پایه‌ی **design token**.
- **آینده‌ی iOS:** پروژه از روز اول **Kotlin Multiplatform (KMP)** است: منطق (دامنه، کتابخانه، dedup، پلی‌لیست، لیریکس، متادیتا، زمان‌بندی دانلود، دیتابیس، تنظیمات، رابط تلگرام) در ماژول‌های مشترک؛ UI با Compose که تا حد ممکن **Compose Multiplatform**-سازگار نوشته می‌شود؛ پخش‌کننده پشت interface مشترک (Media3 در اندروید، AVFoundation در iOS). جزئیات و trade-offها در بخش ۲.۲.
- **پایه‌ی iOS که پورت می‌کنیم:** GramMusic یک موزیک‌پلیر native برای iOS 17+ است که با **TDLib رسمی** (wrapper سوئیفتی `TDLibKit 1.5.2`، روی **TDLib 1.8.64، commit `e0943d06`**) به حساب تلگرام کاربر وصل می‌شود. کد لایه‌بندی‌شده است (`TelegramBackend` واقعی + Mock، `PlayerEngine`، `DownloadScheduler` خالص، `Resolver` چندلایه) و **۳۶۷ تست واحد** دارد که برای ما «مشخصات اجرایی» هستند. حدود **۲۷.۷ هزار خط Swift** (با تست‌ها ۳۳.۸ هزار).
- لایسنس upstream **GPL-2.0-or-later** است، ولی **۷ commit اول** تحت لایسنس «Personal Use Source-Available» بوده‌اند؛ **فقط از commit `8eb5080` به بعد استفاده می‌کنیم**. پروژه‌ی ما **GPL-3.0-or-later** است (بخش ۷).
- **پیش‌فرض‌ها (تا وقتی خلافش را بگویی):** GPL-3.0-or-later، flavorهای `foss` (پیش‌فرض) و `gms`، `minSdk 26`، انتشار اول در **GitHub Releases**.
- **زمان:** MVP (تلگرام + لوکال، کتابخانه‌ی واحد، toggle duplicate، تم‌های پایه) حدود **۵ تا ۷ هفته**؛ نسخه‌ی 1.0 با تقریباً همه‌ی قابلیت‌ها حدود **۱۶ تا ۲۲ هفته**؛ نسخه‌ی iOS بعد از آن حدود **۸ تا ۱۲ هفته** (بخش ۱۰).
- **کامپیوترت:** Docker Desktop و WSL Ubuntu **از قبل نصب‌اند** و دیسک داده‌ی Docker به‌تنهایی **۵۱ GB روی C** است؛ دلیل اصلی پر بودن C همین است (بخش ۸ و ۹).

---

## ۱. نسخه‌ی iOS: ویژگی‌ها و معماری

### ۱.۱ ویژگی‌ها (از README، release notes، کد و صفحه‌ی App Store)

| # | ویژگی | تأیید در سورس |
|---|---|---|
| F1 | ورود با شماره تلفن، کد، رمز دومرحله‌ای (2FA)، انتخاب کشور | `NLoginView` (۸۷۵ خط)، `NCountryPicker`، `setAuthenticationPhoneNumber`/`checkAuthenticationCode`/`checkAuthenticationPassword` |
| F2 | حالت Demo با شماره `+1 555 0100` و داده‌ی Mock و ۶ قطعه‌ی CC0 | `AppConfig.demoPhoneNumber`، `MockTelegramBackend`، `Resources/DemoAudio` |
| F3 | Import چت‌ها/کانال‌ها به کتابخانه، Hide from Library | `NImportChatsView`، `loadChats`/`getChats`، `importedChats`/`removedChats` |
| F4 | لیست آهنگ‌های هر چت (`searchChatMessages` با `searchMessagesFilterAudio`) و صفحه‌بندی | `NChatAudioView`، `ChatAudioCollection`، `TrackCollection` |
| F5 | Profile Music (موسیقی پروفایل تلگرام): مشاهده، افزودن، حذف، ترتیب | `TelegramService+Profile`، `getUserProfileAudios`، `addProfileAudio`، `removeProfileAudio`، `setProfileAudioPosition` |
| F6 | پلی‌لیست‌های شخصی + پلی‌لیست‌های هوشمند (Favorites، Downloaded، Your Profile، Search)، pin، مرتب‌سازی، undo | `Persistence/Playlist.swift`، `PlaylistService(+Undo)` (SwiftData) |
| F7 | دنبال‌کردن هنرمند + صفحه‌ی هنرمند (جمع‌آوری آهنگ‌ها از همه‌ی چت‌ها) | `NArtistView`، `NAddArtistSheet`، `followedArtists` |
| F8 | Home: Recently played، «New in your chats»، shelfها | `NHomeView`، `NTrackShelfView` |
| F9 | جستجوی سراسری: تب Telegram (Songs/Artists/Chats/Playlists با `searchMessages`) + **inline botهای موسیقی** که کاربر وصل می‌کند (نام نمایشی، prefix، صفحه‌بندی خودکار، retry محدود) | `MusicSearchController`، `SearchSourceStore`، `InlineMusicSearch`، `getInlineQueryResults` با Saved Messages به‌عنوان context، `#url#` file generation |
| F10 | جستجوی محلی داخل چت/پلی‌لیست/هنرمند (scoped search) | `AudioSearch`، `NScopedSearchTransition` |
| F11 | Search playlist اختیاری (فقط آهنگ‌هایی که واقعاً شنیده شده‌اند) | `isSearch` playlist، `saveSearchResults` |
| F12 | Hidden songs (برگشت‌پذیر و per-account) | `HiddenTracksStore`، `NHiddenSongsView` |
| F13 | انتخاب گروهی: Select all (همه‌ی صفحه‌ها)، افزودن به پلی‌لیست، Remove/Hide/Unhide | `NTrackSelection`، `NPlaylistAddition` |
| F14 | پخش: صف (Queue) با آیتم‌های دستی و context، shuffle، **progressive shuffle** برای چت‌های بزرگ، repeat (off/all/one)، resume بعد از اجرای مجدد، سرعت پخش 0.75 تا 2x، **sleep timer**، auto-skip آهنگ خراب، watchdog برای stall و reload خودکار | `PlayerEngine` (AVPlayer) |
| F15 | استریم همزمان با دانلود (قابل خاموش‌کردن) | `TDLibFileStreamer` + `AVAssetResourceLoader` با `tgstream://`، `downloadFile(offset, limit, priority: 32)` |
| F16 | پخش در پس‌زمینه، Lock Screen، Control Center و Now Playing (Dynamic Island در توضیحات App Store) | `MPRemoteCommandCenter`/`MPNowPlayingInfoCenter`، `AVAudioSession` |
| F17 | دانلود آفلاین صریح، Download all، کش پخش با سقف حجم (Cache limit)، «Keep everything I play»، اولویت پخش بالاتر از دانلود گروهی | `DownloadScheduler` (pure، lane رزرو برای current/next، backoff)، `AudioCacheLedger`، `NDownloadsSheet` |
| F18 | حالت آفلاین: کپسول اتصال، پخش فایل‌های دانلودشده از `remoteFileId` با `getRemoteFile` | `NOfflineDock`، `TelegramConnectionState` |
| F19 | لیریکس: LRCLIB (synced/plain) + لیریکس embedded در فایل، کارت پیش‌نمایش، نمای کامل، seek با ضربه روی خط | `LyricsService`، `LyricsResolver`، `Lyrics.parse`، `NSyncedLyricsList`، `NLyricsSheet` |
| F20 | کاور دولایه: Provisional (thumbnail تلگرام) و Final (کاور embedded یا iTunes Search API)، کش دیسکی versioned | `Resolver`، `ArtworkDiskCache` (`covers-v2`/`thumbs-v2`)، `CoverArtService` |
| F21 | اکولایزر ۵ باند (biquad سفارشی روی real-time thread) + presetها (Bass Booster، Vocal، Electronic، Rock، Acoustic، Flat، Custom) + RMS برای میله‌های visualizer | `AudioLevelTap` (`MTAudioProcessingTap`)، `EqualizerPreset`، `NEqualizerSheet` |
| F22 | Share Card با ابعاد 1080x1920، اشتراک snippet لیریکس، **Instagram Stories** (عکس/ویدیو پس‌زمینه از طریق pasteboard و `instagram-stories://`) | `ShareService` (۵۱۹ خط)، `NShareSheetView` |
| F23 | ویجت Recently Played (WidgetKit + App Group) | `GramMusicWidgets/RecentlyPlayedWidget.swift`، `WidgetSharedStore` |
| F24 | App Intents (Siri/Shortcuts): Play، Pause، Toggle، Next، Previous | `AppIntents/GramMusicIntents.swift` |
| F25 | تم: حالت روشن/تیره، رنگ تأکیدی (Accent)، سبک artwork، طراحی «Nocturne»/liquid glass، پس‌زمینه‌ی Aurora | `AppTheme`، `Accent`، `NGlass`، `NAuroraBackdrop` |
| F26 | Moderation: Report (به تلگرام)، Block user/bot، Leave channel/group، لیست Blocked | `TelegramService+Moderation`، `reportChat`، `setMessageSenderBlockList`، `leaveChat` |
| F27 | Community: پیشنهاد یک‌باره‌ی join به کانال `@GramMusicApp` | `NJoinChannelView`، `TelegramService+Community` |
| F28 | Terms of Use و Privacy Policy داخل اپ، پیوند حذف اکانت تلگرام | `Resources/Legal`، `NTermsSheet` |
| F29 | Analytics و Crashlytics از Firebase (اختیاری، فقط نوع رویداد و بدون محتوا: `play_track`، `view_lyrics`، `add_to_playlist` و…) | `AnalyticsService`، Firebase 10.29.0 |
| F30 | بومی‌سازی: en (پایه) + fa، ar، ru، es. ۱۴۸ رشته؛ فونت Vazirmatn برای فارسی | `Localizable.xcstrings`، `Resources/Fonts` (OFL 1.1) |
| F31 | پاک‌کردن همه‌ی داده‌های حساب هنگام logout (کلیدهای per-account) | `StorageKeys.perAccount` |
| F32 | تب AI Playlist (Composer → Recipe → Selector). **در iOS با `AppConfig.aiEnabled = false` غیرفعال است.** | `Services/AI/*` (۹۵ تست) |
| F33 | صفحه‌ی مخفی چت/پیام‌رسانی قدیمی (`sendMessage`، callback query). **legacy است و جزو محصول نیست.** | `NChatMessagingView`، `ChatMessagingController` |

**تأیید ویژگی‌هایی که در صورت‌مسئله آمده بود:**
- کتابخانه‌ی صوتی تلگرام با پلی‌لیست و صفحه‌ی هنرمند: ✅ (F3–F7)
- جستجو با inline music bot: ✅ (F9)
- لیریکس همگام (synced): ✅ (F19، از LRCLIB)
- خروجی Instagram Story: ✅ (F22)
- گوش‌دادن آفلاین: ✅ (F17، F18)
- لاگ استفاده با Firebase: ✅ (F29)، اختیاری و فقط وقتی `GoogleService-Info.plist` وجود داشته باشد
- `GramMusicWidgets`: ✅ (F23)
- `project.yml` (XcodeGen): ✅ (targetها: اپ، ویجت، تست، UI test؛ پکیج‌ها: TDLibKit و Firebase)
- **اختلاف:** توضیحات App Store از «voice notes» حرف می‌زند، ولی کد فقط `messageAudio` (و audio documentهای inline bot) را می‌خواند. `messageVoiceNote` اصلاً پیاده نشده.
- **تأییدنشده:** جمله‌ی «نسخه‌ی اندروید به‌زودی» را نه در صفحه‌ی App Store که خواندم دیدم و نه در ریپو. احتمالاً در کانال تلگرام اعلام شده. بهتر است خودت در کانال چک کنی.

### ۱.۲ معماری iOS (ماژول به ماژول)

```
GramMusicApp.swift ─► NocturneShell (تب‌ها، mini-player، dock)
        │
        ├── Nocturne/ (SwiftUI)  Auth/ Screens/ Detail/ Player/ Components/  + AppTheme/Accent
        │
        ├── Services/
        │     TelegramService (+Search, +Downloads, +Profile, +Moderation, +Community)  ← @Observable facade
        │         └── TelegramBackend (protocol)
        │               ├── TDLibTelegramBackend  (TDLibKit، استریمر، #url#)
        │               └── MockTelegramBackend   (دمو/تست)
        │     PlayerEngine ── AudioLevelTap (EQ + RMS)
        │     DownloadScheduler (pure) ← TelegramService+Downloads (driver)
        │     AudioCacheLedger (بودجه‌ی کش)
        │     Resolver<K,V> ── ArtworkDiskCache   (کاور، لیریکس، عکس چت/هنرمند)
        │     CoverArtService (iTunes)، LyricsService (LRCLIB)، LyricsResolver
        │     MusicSearchController، SearchSourceStore، InlineMusicSearch، AudioSearch، Retry
        │     HiddenTracksStore، AnalyticsService، AI/ (Composer، RecipeSelector، …)
        │
        ├── Persistence/ (SwiftData): Playlist، TrackRef، PlaylistService
        ├── Models/: AudioTrack، TelegramChat، Lyrics، AudioFormat، EqualizerPreset، StorageKeys، Widget*
        ├── AppIntents/
        └── GramMusicWidgets/ (extension)
```

نکته‌های کلیدی برای پورت:
- **هویت آهنگ:** `remoteUniqueId` پایدار است و برای کلید پلی‌لیست‌ها استفاده می‌شود. `remoteFileId` برای resolve آفلاین با `getRemoteFile` به کار می‌رود. `fileId` محلی فقط در همان session معتبر است. این مدل را عیناً نگه می‌داریم.
- **Persistence:** SwiftData فقط برای `Playlist`/`TrackRef` است. بقیه‌ی state (recently played، play count، queue، cacheها، تنظیمات) در `UserDefaults` و با کلیدهای per-account ذخیره می‌شود.
- **پارامترهای TDLib:** `useMessageDatabase/useFileDatabase/useChatInfoDatabase = true`، `useSecretChats = false`، `databaseEncryptionKey` خالی. در اندروید پیشنهاد می‌کنم کلید رمزگذاری با Android Keystore ساخته شود.
- **متدهای TDLib که استفاده شده‌اند** (همه API رسمی): `setTdlibParameters`، `getOption`، `setAuthenticationPhoneNumber`، `checkAuthenticationCode`، `checkAuthenticationPassword`، `logOut`، `close`، `getMe`، `getUser`، `loadChats`، `getChats`، `getChat`، `getSupergroup`، `getChatMember`، `getChatHistory`، `getMessage`، `searchChatMessages` و `searchMessages` (با `searchMessagesFilterAudio`)، `getUserProfileAudios`، `addProfileAudio`، `removeProfileAudio`، `setProfileAudioPosition`، `downloadFile`، `cancelDownloadFile`، `getFile`، `getRemoteFile`، `getFileDownloadedPrefixSize`، `deleteFile`، `searchPublicChat`، `createPrivateChat`، `getInlineQueryResults`، `sendInlineQueryResultMessage`*، `joinChat`، `leaveChat`، `reportChat`، `setMessageSenderBlockList`، `getBlockedMessageSenders`، `setNetworkType`، `sendMessage`* و `getCallbackQueryAnswer`*. (* = فقط در مسیر legacy/مخفی)
- **سرویس‌های بیرونی:** iTunes Search API (کاور)، LRCLIB (لیریکس، بدون کلید)، Firebase (اختیاری)، Instagram (اشتراک). **سرور اختصاصی ندارد.**

---

## ۲. استک پیشنهادی (اندروید، آماده برای iOS)

> **Decision note (2026-10-28).** The table and section 2.2 below stay as the original proposal. [ADR-0002](adr/0002-tdlib-packaging.md) is unchanged so that history stays intact.
>
> - **Android TDLib, milestone 0.4.0:** official Java/JNI (`org.drinkless.tdlib.TdApi` and `libtdjni.so`), version **1.8.69** ([TDLIB_VERSION.md](TDLIB_VERSION.md)). This is the Android path. The `td_json` client plus generated Kotlin remains the recorded option for a later shared iOS client, not the Android implementation.
> - **Firebase:** `gms` only, Crashlytics only, off until the user opts in. No Analytics. The `foss` build does not link Firebase. See the note in section 6 and [RELEASING.md](RELEASING.md). Versioned milestones are in [ROADMAP.md](ROADMAP.md).

### ۲.۱ جدول استک

| لایه | انتخاب | چرا | جایگزین |
|---|---|---|---|
| زبان | **Kotlin 2.x** (K2) | استاندارد اندروید، Coroutines، پایه‌ی KMP | — |
| ساختار پروژه | **Kotlin Multiplatform**: هدف‌های `androidTarget` + `iosArm64`/`iosSimulatorArm64` (هدف iOS فعلاً فقط کامپایل می‌شود، در CI روی macOS) | منطق یک بار نوشته می‌شود (بخش ۲.۲) | اندروید خالص (سریع‌تر برای شروع، ولی iOS یعنی بازنویسی) |
| UI | **Jetpack Compose + Material 3**، با کتابخانه‌های **Compose Multiplatform** (`org.jetbrains.compose`) برای صفحه‌های مشترک | معادل SwiftUI؛ همان کد بعداً روی iOS هم اجرا می‌شود | Views/XML |
| ناوبری | Navigation Compose (نسخه‌ی multiplatform، type-safe routes) | روی هر دو پلتفرم کار می‌کند | Voyager، Decompose |
| ViewModel | `androidx.lifecycle` ViewModel (multiplatform) + StateFlow | مشترک بین دو پلتفرم | MVIKotlin |
| پخش (اندروید) | **Media3: ExoPlayer + `MediaLibraryService` + `MediaSession`** | پس‌زمینه، نوتیفیکیشن، lock screen، **Android Auto**، Wear، Bluetooth، Assistant؛ پشتیبانی Opus/Ogg/WebM/FLAC/ALAC | VLC (سنگین) |
| پخش (iOS، بعداً) | **AVFoundation** (`AVQueuePlayer` برای پخش ساده، `AVAudioEngine` برای EQ/crossfade) پشت interface مشترک | همان رویکرد GramMusic iOS که جواب داده | — |
| استریم از تلگرام | `TdlibDataSource` سفارشی (Media3 `DataSource`)؛ در iOS معادل `AVAssetResourceLoader` | `downloadFile(offset, limit)` + خواندن prefix | دانلود کامل و بعد پخش |
| پردازش صدا | **`AudioProcessor`های سفارشی Media3**: EQ پارامتریک (پورت biquad از `AudioLevelTap`)، ReplayGain، crossfade، visualizer RMS/FFT؛ `audiofx` (BassBoost، Virtualizer، LoudnessEnhancer) به‌عنوان گزینه | رفتار یکسان روی همه‌ی گوشی‌ها | فقط `android.media.audiofx` (روی بعضی OEMها بی‌ثبات) |
| تلگرام | **TDLib رسمی (`tdlib/td`)**، build از سورس، pin روی commit نسخه‌ی iOS (1.8.64 / `e0943d06`)، با OpenSSL 3 | رسمی؛ BSL-1.0؛ روی اندروید و iOS هر دو رسمی build می‌شود (بخش ۲.۲) | AARهای community (**توصیه نمی‌شود**، supply chain تأییدنشده) |
| رابط Kotlin روی TDLib | `TelegramGateway` در `commonMain` + کلاس‌های TL **تولیدشده (codegen) از `td_api.tl`** با kotlinx.serialization روی **`td_json`**؛ transport پلتفرمی: اندروید با JNI `JsonClient`، iOS با cinterop به `td_json_client` | یک پیاده‌سازی برای هر دو پلتفرم | اندروید: `org.drinkless.tdlib.TdApi` (type-safe ولی فقط JVM) |
| موسیقی لوکال | **MediaStore** (اسکن سریع، بدون مجوز اضافه جز `READ_MEDIA_AUDIO`) + **SAF** (`OpenDocumentTree` با persistable permission برای پوشه‌های دلخواه، SD card، پوشه‌های `.nomedia`) | پوشش کامل؛ مطابق سیاست Play (بدون `MANAGE_EXTERNAL_STORAGE`) | فقط MediaStore (پوشه‌های مخفی را نمی‌بیند) |
| خواندن/نوشتن تگ | **TagLib (C++، LGPL-2.1/MPL-1.1) از طریق JNI** برای خواندن و نوشتن (ID3v2، Vorbis، FLAC، MP4، Opus)، کاور embedded، USLT/SYLT | سریع، دقیق و **روی iOS هم با cinterop قابل استفاده است** | **jaudiotagger** (Java خالص، LGPL؛ ساده‌تر برای شروع، ولی وابستگی‌های `java.awt` و فرمت‌های کمتر؛ فقط JVM). پیشنهاد: MVP با `MediaMetadataRetriever` + jaudiotagger، فاز ۳ مهاجرت به TagLib |
| لیریکس | پارسر LRC/Enhanced LRC مشترک + LRCLIB + تگ embedded + فایل `.lrc` کنار آهنگ | — | — |
| اثر انگشت صوتی | **Chromaprint** (LGPL-2.1) با PCM حاصل از `MediaCodec` (اندروید) / `AVAssetReader` (iOS)؛ اختیاری و بعد از 1.0 | تشخیص duplicate حتی با تگ متفاوت | فقط مقایسه‌ی متادیتا |
| دیتابیس | **Room KMP** با `BundledSQLiteDriver` (یک نسخه‌ی SQLite یکسان، FTS برای جستجو) | API آشنای اندروید، روی iOS هم پشتیبانی رسمی دارد | **SQLDelight** (SQL-first، KMP بالغ). در فاز ۰ یک spike کوچک برای FTS و queryهای dedup انجام می‌دهیم |
| تنظیمات | **DataStore KMP** (Preferences؛ Proto برای تم و قوانین dedup) | per-account، مشترک | multiplatform-settings |
| DI | **Koin** (KMP) | Hilt روی iOS کار نمی‌کند؛ Koin در هر دو | Hilt فقط در لایه‌ی اندروید + kotlin-inject |
| همروندی | Coroutines + Flow | — | — |
| شبکه | **Ktor client** (OkHttp engine در اندروید، Darwin در iOS) + kotlinx.serialization | مشترک | OkHttp/Retrofit (فقط JVM) |
| کار پس‌زمینه | **WorkManager** (اندروید) برای دانلود گروهی، اسکن کتابخانه، fingerprint؛ در iOS `BGTaskScheduler` | پشت interface `BackgroundJobs` | — |
| تصویر | **Coil 3** (multiplatform) + fetcher سفارشی برای فایل‌های TDLib و کاور embedded | — | Glide |
| ویجت | **Jetpack Glance** | معادل WidgetKit | RemoteViews |
| Cast | Media3 Cast (فقط flavor `gms`) + HTTP server محلی (Ktor server یا NanoHTTPD) برای فایل‌های لوکال/TDLib | — | — |
| تست | kotlin.test، Turbine، **Robolectric**، **Roborazzi** (screenshot روی JVM)، Compose UI test | بدون emulator، مناسب cloud agent | Paparazzi |
| Build | Gradle Kotlin DSL + Version Catalog + convention plugins (`build-logic`)، JDK 21 | — | — |
| کیفیت | ktlint/detekt، Android Lint، Dependency Guard، Kover | — | — |

### ۲.۲ تصمیم Kotlin Multiplatform

**تصمیم پیشنهادی:** «KMP از روز اول برای منطق، Compose Multiplatform برای UI مشترک، و پلتفرم-native برای پخش و یکپارچگی با سیستم‌عامل». یعنی هدف iOS از فاز ۰ در Gradle تعریف می‌شود و CI آن را **کامپایل** می‌کند تا هیچ کد Android-only به‌اشتباه وارد `commonMain` نشود، ولی خود اپ iOS بعد از 1.0 اندروید ساخته می‌شود.

**چه چیزی مشترک است (`commonMain`):**
- مدل دامنه: `Track`، `Source`، `Album`، `Artist`، `Playlist`، `QueueItem`، `Lyrics`، `ThemeTokens`
- کتابخانه‌ی واحد، ادغام هنرمند/آلبوم، **موتور dedup** و قوانین نسخه‌ی ترجیحی
- پلی‌لیست‌ها، smart/auto playlistها، تاریخچه و آمار، صف (منطق، نه خود پخش)
- پارسر LRC/Enhanced LRC، `LyricsResolver`، `Resolver` کاور، کلاینت LRCLIB/iTunes (Ktor)
- `DownloadScheduler` خالص و `CacheLedger`
- رابط `TelegramGateway` + کلاس‌های TL تولیدشده + state machine ورود
- دیتابیس (Room KMP) و تنظیمات (DataStore KMP)
- backup/restore، import/export M3U، scrobbling (Last.fm/ListenBrainz)
- **ViewModelها و بیشتر صفحه‌های Compose** (Library، Search، Playlist، Artist، Settings، Dedup review)

**پشت `expect/actual` یا interface (پیاده‌سازی جدا در هر پلتفرم):**
| interface مشترک | اندروید (`androidMain`) | iOS (`iosMain`) |
|---|---|---|
| `PlayerController` (play/pause/seek/queue/speed/pitch/repeat، رویدادها به‌صورت Flow) | Media3 ExoPlayer داخل `MediaLibraryService` | `AVQueuePlayer`/`AVAudioEngine` + `MPNowPlayingInfoCenter` |
| `AudioEffects` (EQ، bass، ReplayGain، crossfade) | `AudioProcessor`های Media3 + `audiofx` | `AVAudioUnitEQ` و node‌های `AVAudioEngine` |
| `TdTransport` (send/receive رشته‌ی JSON) | JNI `JsonClient` (`libtdjson`) | cinterop به `td_json_client_*` در xcframework |
| `LocalMusicSource` (اسکن، تغییرات، دسترسی فایل) | MediaStore + SAF + `ContentObserver` | `MPMediaQuery` (فقط آهنگ‌های بدون DRM) + Files app (`UIDocumentPicker`) |
| `TagIO` (خواندن/نوشتن تگ و کاور) | TagLib JNI (یا jaudiotagger در MVP) | TagLib با cinterop |
| `Fingerprinter` | `MediaCodec` → Chromaprint | `AVAssetReader` → Chromaprint |
| `BackgroundJobs` | WorkManager | `BGTaskScheduler` |
| `SecureStore` (کلید دیتابیس TDLib) | Android Keystore | Keychain |
| `ShareCardExporter` | Bitmap + Intent استوری Instagram | `UIPasteboard` + `instagram-stories://` (همان کد GramMusic) |

**چه چیزی فقط اندروید می‌ماند:** `MediaLibraryService` و نوتیفیکیشن مدیا، **Android Auto**، **Wear OS**، ویجت‌های **Glance**، Quick Settings Tile، App Shortcuts، Material You dynamic color (iOS معادل ندارد و آنجا پالت‌های preset و رنگ کاور استفاده می‌شود)، SAF و MediaStore، `audiofx`، Chromecast از طریق Media3 (iOS خودش SDK Cast جدا دارد)، flavorهای `foss`/`gms`. در iOS هم چیزهای مخصوص iOS (WidgetKit، App Intents، Live Activity/Dynamic Island، CarPlay) native و جدا نوشته می‌شوند، با Swift و داده‌ی مشترک.

**وضعیت TDLib روی دو پلتفرم:** TDLib رسمی هم برای اندروید (`example/android`، خروجی `.so` برای هر ABI + رابط Java/JSON) و هم برای iOS (`example/ios`، xcframework با OpenSSL، که GramMusic iOS از طریق TDLibKit از آن استفاده می‌کند) build می‌شود. API یکسان است، پس رابط `TelegramGateway` با یک پیاده‌سازی مبتنی بر `td_json` برای هر دو کافی است. TDLib پایگاه‌داده و فایل‌ها را خودش مدیریت می‌کند، پس هر پلتفرم فقط مسیر پوشه و `databaseEncryptionKey` را می‌دهد.

**Trade-offها:**
| موضوع | مزیت KMP | هزینه |
|---|---|---|
| زمان شروع | — | حدود ۱ تا ۱.۵ هفته‌ی بیشتر در فاز ۰ (build-logic، هدف iOS در CI، codegen TL) |
| کتابخانه‌ها | Ktor، Koin، Coil، Room KMP، DataStore KMP همه multiplatform هستند | Hilt، Retrofit، OkHttp مستقیم و jaudiotagger قابل استفاده در `commonMain` نیستند |
| TDLib | یک پیاده‌سازی برای هر دو پلتفرم | به‌جای `TdApi` آماده، باید از `td_api.tl` کلاس‌های Kotlin تولید کنیم (حدود ۱ هفته)، و serialize/deserialize JSON کمی کندتر از JNI مستقیم است (برای موزیک‌پلیر قابل‌چشم‌پوشی) |
| UI | بیشتر صفحه‌ها روی iOS هم اجرا می‌شوند | ظاهر کاملاً native iOS نیست؛ صفحه‌هایی مثل Now Playing ممکن است در iOS با SwiftUI بازنویسی شوند |
| Build iOS | — | **کامپایل و اجرای iOS به macOS + Xcode نیاز دارد**؛ روی ویندوز تو قابل انجام نیست. راه‌حل: runner `macos` در GitHub Actions برای کامپایل، و یک Mac (خودت یا اجاره‌ای) برای اجرای واقعی |
| ریسک | منطق مهم (dedup، کتابخانه) فقط یک بار تست می‌شود | اگر iOS هیچ‌وقت ساخته نشود، هزینه‌ی اضافه حدود ۱۰٪ است |

**نکته‌ی برند:** نسخه‌ی iOS ما با GramMusic iOS هم‌پوشانی دارد. اگر مسیر همکاری با نویسنده (بخش ۷.۳) انتخاب شود، ممکن است به‌جای iOS جدید، ماژول‌های مشترک KMP به‌صورت XCFramework به خود GramMusic iOS داده شود (مثلاً موتور dedup و منبع لوکال).

### ۲.۳ ساختار ماژول‌ها
```
build-logic/                    (convention plugins: kmp-library، android-app، compose، detekt)
:shared:model                   commonMain — Track، Source، Album، Artist، Playlist، Lyrics، ThemeTokens
:shared:database                commonMain — Room KMP (entities، DAOها، FTS، migrations)
:shared:settings                commonMain — DataStore KMP (تنظیمات، تم، قوانین dedup، per-account)
:shared:telegram:api            commonMain — TelegramGateway، AuthStateMachine، کلاس‌های TL تولیدشده
:shared:telegram:tdjson         expect/actual TdTransport (androidMain: JNI JsonClient؛ iosMain: cinterop)
:shared:telegram:mock           commonMain — MockTelegramGateway (Demo + تست)
:shared:local                   interface LocalMusicSource + TagIO (پیاده‌سازی در androidMain/iosMain)
:shared:library                 commonMain — کتابخانه‌ی واحد، ادغام هنرمند/آلبوم، جستجو، folder tree
:shared:dedup                   commonMain — نرمال‌سازی، کلیدها، خوشه‌بندی، قوانین ترجیح (+ Fingerprinter interface)
:shared:playlists               commonMain — پلی‌لیست‌ها، smart/auto، تاریخچه، آمار، M3U، backup
:shared:metadata                commonMain — Resolver، کاور (iTunes/embedded)، LRCLIB، LyricsParser، ترجمه
:shared:download                commonMain — DownloadScheduler خالص، CacheLedger (+ BackgroundJobs interface)
:shared:player:api              commonMain — PlayerController، QueueManager، AudioEffects، SleepTimer، A-B
:shared:scrobble                commonMain — Last.fm، ListenBrainz (اختیاری)
:shared:ui:designsystem         Compose Multiplatform — ThemeEngine (tokens)، کامپوننت‌ها، تایپوگرافی، Vazirmatn
:shared:ui:feature-*            Compose Multiplatform — library، search، playlist، artist، album، settings، dedup، lyrics، stats، auth
:android:player                 Media3 MediaLibraryService، TdlibDataSource، AudioProcessorها، Cast
:android:local                  MediaStore + SAF + TagLib JNI (یا jaudiotagger)
:android:native                 libtdjson.so، TagLib، Chromaprint (artifact پین‌شده از CI)
:android:widget                 Glance
:android:auto | :android:wear   Android Auto (درخت مرور) | Wear OS (اختیاری)
:android:app                    Activity، ناوبری، Koin، flavorهای foss/gms، dynamic color، QS tile، shortcuts
:ios:app (بعداً)                Xcode project؛ SwiftUI shell + ComposeUIViewController، AVFoundation player، WidgetKit
```

---

## ۳. ماتریس هم‌ترازی (Parity)

سختی: 🟢 کم، 🟡 متوسط، 🔴 زیاد

> **نکته‌ی نسخه‌ی ۲:** شماره‌ی فازها در این جدول با نقشه‌ی راه جدید (بخش ۱۰) هم‌خوان است: MVP = فاز ۱، و مواردی که قبلاً «فاز ۴» بودند حالا در فاز ۴ (صدا و پلتفرم) قرار دارند. کاتالوگ کامل‌تر در بخش ۴.۵ است.


| iOS | معادل اندروید | سختی | فاز |
|---|---|---|---|
| F1 ورود (تلفن/کد/2FA، کشور) | Compose + state machine از `updateAuthorizationState`؛ پشتیبانی QR login (`requestQrCodeAuthentication`) به‌عنوان امتیاز اضافه | 🟡 | MVP |
| F2 Demo/Mock | `MockTelegramBackend` در Kotlin + همان ۶ فایل CC0 | 🟢 | MVP |
| F3 Import چت | `loadChats` + `getChats`، فیلتر چت‌هایی که آهنگ دارند | 🟡 | MVP |
| F4 آهنگ‌های چت + صفحه‌بندی | Paging 3 روی `searchChatMessages(filter=Audio)` | 🟡 | MVP |
| F5 Profile Music (خواندن/نوشتن) | همان متدهای TDLib | 🟢 | فاز ۲ |
| F6 پلی‌لیست‌ها + هوشمندها + undo | Room + Snackbar undo | 🟡 | فاز ۲ (Favorites در MVP) |
| F7 هنرمند | Room + query روی performer | 🟡 | فاز ۲ |
| F8 Home | LazyColumn/Row؛ «New in your chats» | 🟡 | فاز ۲ |
| F9 جستجوی تلگرام | `searchMessages(chatListMain, Audio)` | 🟡 | فاز ۲ |
| F9 inline botها + `#url#` | `getInlineQueryResults` + `updateFileGenerationStart` و دانلود OkHttp و `writeGeneratedFilePart`/`finishFileGeneration` | 🔴 | فاز ۳ |
| F10 جستجوی scoped | فیلتر محلی (پورت `AudioSearch`) | 🟢 | فاز ۲ |
| F11 Search playlist | Room flag | 🟢 | فاز ۳ |
| F12 Hidden songs | Room | 🟢 | فاز ۲ |
| F13 انتخاب گروهی | Compose multi-select + fetch-before-commit | 🟡 | فاز ۲ |
| F14 صف/shuffle/repeat/resume/سرعت/sleep timer | Media3 (`setShuffleModeEnabled`، `setRepeatMode`، `setPlaybackSpeed`) + صف سفارشی (manual vs context) + ذخیره‌ی state | 🟡 | MVP (پایه)، فاز ۲ (progressive shuffle و sleep timer) |
| F14 watchdog و auto-skip | `Player.Listener.onPlayerError` + retry policy؛ پورت `PlaybackResilienceTests` | 🟡 | فاز ۲ |
| F15 استریم | `TdlibDataSource` (سخت‌ترین قطعه‌ی فنی) | 🔴 | MVP |
| F16 پس‌زمینه/Lock screen/Now Playing | `MediaLibraryService` + `MediaSession` (رایگان در Media3)؛ Dynamic Island → نوتیفیکیشن مدیا + Media Output | 🟢 | MVP |
| F17 دانلود آفلاین/کش/اولویت | پورت `DownloadScheduler` (pure) + WorkManager + `AudioCacheLedger` | 🔴 | فاز ۳ |
| F18 آفلاین + `getRemoteFile` | `ConnectivityManager` + `updateConnectionState` | 🟡 | فاز ۳ |
| F19 لیریکس (LRCLIB + embedded، synced، seek) | OkHttp + پورت `Lyrics.parse` + Compose LazyColumn | 🟡 | فاز ۳ |
| F20 کاور دولایه | پورت `Resolver` + `ArtworkStore` (فایل در `cacheDir/artwork/<ns>-v2`) | 🟡 | MVP (thumbnail)، فاز ۳ (iTunes/embedded) |
| F21 اکولایزر ۵ باند + presetها + visualizer | `AudioProcessor` سفارشی (biquad DF-II) | 🔴 | فاز ۴ |
| F22 Share Card + Instagram Stories | رندر Compose به Bitmap (1080x1920) + Intent `com.instagram.share.ADD_TO_STORY` (نیازمند **Facebook App ID**) + ShareSheet | 🟡 | فاز ۴ |
| F23 ویجت Recently Played | Glance (مستقیم از Room/DataStore؛ App Group لازم نیست) | 🟢 | فاز ۴ |
| F24 App Intents | MediaSession برای Assistant + App Shortcuts (`shortcuts.xml`) + Quick Settings Tile | 🟢 | فاز ۴ |
| F25 تم/Accent/Glass/Aurora | Material 3 + Dynamic Color + تم Nocturne سفارشی؛ blur با `Modifier.blur`/RenderEffect (API 31+) | 🟡 | از فاز ۱ تا ۴ |
| F26 Report/Block/Leave | همان متدهای TDLib | 🟢 | فاز ۳ (برای Google Play لازم است: UGC policy) |
| F27 کانال Community | **بستگی به تصمیم برند دارد** (کانال خودت یا کانال اصلی با اجازه) | 🟢 | فاز ۴ |
| F28 Terms/Privacy | متن جدید برای اپ ما (نه کپی با نام GramMusic) | 🟢 | فاز ۴ |
| F29 Firebase Analytics/Crashlytics | **Flavor `gms` اختیاری**؛ flavor `foss` بدون Firebase (مناسب F-Droid) | 🟢 | فاز ۴ |
| F30 بومی‌سازی en/fa/ar/ru/es + RTL | `strings.xml` (تبدیل از `xcstrings` با اسکریپت) + RTL خودکار Compose + Vazirmatn | 🟢 | MVP (en/fa)، فاز ۴ (بقیه) |
| F31 پاک‌سازی per-account | DataStore و Room با accountId | 🟢 | MVP |
| F32 AI Playlist (در iOS غیرفعال) | پورت منطق خالص + تست‌ها؛ UI بعداً | 🟡 | بعد از ۱.۰ |
| F33 صفحه‌ی legacy پیام‌رسانی | **پورت نمی‌شود** | — | — |

---

## ۴. قابلیت‌های جدید: دو منبع، duplicateها، تم‌ها و کاتالوگ کامل

### ۴.۱ منبع لوکال (موسیقی روی گوشی)

- **اسکن MediaStore:** `MediaStore.Audio.Media` با `IS_MUSIC`، فیلتر حداقل مدت (پیش‌فرض ۳۰ ثانیه، برای حذف صدای زنگ و voice)، فیلتر پوشه‌ها (include/exclude). با `ContentObserver` و `MediaStore.getGeneration` فقط تغییرات اسکن می‌شوند.
- **پوشه‌های SAF:** کاربر با `ACTION_OPEN_DOCUMENT_TREE` پوشه اضافه می‌کند (SD card، پوشه‌ی دانلود تلگرام دسکتاپ، پوشه‌های `.nomedia`)؛ `takePersistableUriPermission`؛ اسکن بازگشتی با `DocumentsContract` در WorkManager.
- **مجوزها:** `READ_MEDIA_AUDIO` (API 33+)، `READ_EXTERNAL_STORAGE` (API ≤32)؛ برای ویرایش تگ فایل‌های MediaStore از `MediaStore.createWriteRequest` (API 30+). **`MANAGE_EXTERNAL_STORAGE` استفاده نمی‌شود.**
- **تگ‌ها:** عنوان، هنرمند، هنرمند آلبوم، آلبوم، شماره‌ی track/disc، سال، ژانر، آهنگساز، bitrate، sample rate، bit depth، codec، ReplayGain (track/album)، lyrics (USLT/SYLT/`LYRICS`)، کاور embedded؛ پشتیبانی از چند هنرمند با جداکننده‌های قابل تنظیم (`;`، `/`، `feat.`، `&`).
- **فایل‌های کنار آهنگ:** `song.lrc` (synced)، `song.txt`، `cover.jpg`/`folder.jpg` برای کاور پوشه.
- **فرمت‌ها:** MP3، AAC/M4A، FLAC، ALAC، Opus، Ogg Vorbis، WAV، AIFF، WebM/MKA (بیشتر با ExoPlayer؛ در صورت نیاز extension FFmpeg در flavor جدا).
- **CUE sheet** (یک فایل FLAC با چند track): P2.

### ۴.۲ کتابخانه‌ی واحد

- **مدل:** هر `Track` یک یا چند `TrackSource` دارد: `Telegram(chatId, messageId, remoteUniqueId, remoteFileId)` یا `Local(mediaStoreId | safUri, path, size, mtime)`. برچسب منبع در UI (آیکون تلگرام/گوشی + نام چت/پوشه) نمایش داده می‌شود.
- **فیلتر منبع:** «همه / تلگرام / گوشی / دانلودشده (آفلاین)»، و فیلتر per-chat یا per-folder.
- **ادغام هنرمند و آلبوم:** کلید نرمال‌شده (حروف کوچک، حذف لهجه‌ها با NFKD، یکسان‌سازی «ي/ی» و «ك/ک»، حذف `feat.`، `(Remastered)`، `- Official Audio` و پرانتزهای رایج) + جدول **alias دستی** («این دو هنرمند یکی هستند»). صفحه‌ی هنرمند آهنگ‌ها را از همه‌ی چت‌ها و پوشه‌ها جمع می‌کند؛ صفحه‌ی آلبوم ترتیب track/disc را از تگ لوکال یا ترتیب پیام در تلگرام می‌گیرد.
- **نماها:** Songs، Albums، Artists، Album artists، Genres، Years، Folders (درخت پوشه)، Chats (منبع تلگرام)، Playlists.
- **جستجوی سراسری:** FTS روی عنوان/هنرمند/آلبوم/لیریکس ذخیره‌شده در هر دو منبع + جستجوی زنده‌ی تلگرام (`searchMessages`) + inline botها، با تب‌ها و برچسب منبع.
- **پلی‌لیست‌ها** می‌توانند ترکیبی از آهنگ لوکال و تلگرام باشند (کلید پایدار: `remoteUniqueId` یا hash محتوای فایل لوکال).

### ۴.۳ مدیریت duplicateها

**سطوح تشخیص (از قطعی به احتمالی):**
| سطح | کلید | اطمینان | زمان |
|---|---|---|---|
| L1 | همان `remoteUniqueId` تلگرام (یک فایل که در چند چت forward شده) | قطعی | MVP |
| L2 | حجم فایل یکسان + hash سریع (مثلاً xxHash64 روی ۶۴ KB اول و آخر + حجم)؛ برای تلگرام بعد از دانلود یا از prefix | خیلی بالا | MVP (لوکال)، فاز ۳ (تلگرام) |
| L3 | عنوان+هنرمند نرمال‌شده یکسان و اختلاف مدت ≤ ۲ ثانیه (قابل تنظیم) | بالا | MVP |
| L4 | شباهت fuzzy (Jaro-Winkler/Levenshtein روی عنوان، با transliteration فارسی/لاتین) + مدت | متوسط، فقط پیشنهاد در صفحه‌ی بازبینی | فاز ۳ |
| L5 | اثر انگشت صوتی **Chromaprint** (AcoustID محلی، بدون ارسال به سرور) | بالا حتی با تگ متفاوت | بعد از 1.0 |

**گروه‌بندی:** آهنگ‌ها در «خوشه‌ی duplicate» قرار می‌گیرند (union-find). هر خوشه یک **نسخه‌ی ترجیحی** دارد.

**قوانین نسخه‌ی ترجیحی** (ترتیب‌پذیر با drag در تنظیمات، پیش‌فرض):
1. فایل لوکال یا دانلودشده بر تلگرامِ دانلودنشده
2. فرمت lossless بر lossy
3. bitrate بالاتر
4. تگ و کاور کامل‌تر
5. چت/پوشه‌ی اولویت‌دار (کاربر می‌تواند چت یا پوشه‌ی «اصلی» تعیین کند)
6. قدیمی‌ترین (یا جدیدترین) پیام

**UI:**
- toggle **«مخفی‌کردن duplicateها»** (سراسری + per-view)؛ وقتی روشن است فقط نسخه‌ی ترجیحی نمایش داده می‌شود و badge «×۳» تعداد نسخه‌ها را نشان می‌دهد؛ با long-press نسخه‌ی دیگری انتخاب می‌شود.
- **صفحه‌ی بازبینی duplicateها:** لیست خوشه‌ها با سطح اطمینان، مقایسه‌ی کنار هم (منبع، فرمت، bitrate، حجم، مدت)، دکمه‌های «این را ترجیح بده»، «این‌ها duplicate نیستند» (استثنای دائمی)، «ادغام دستی»، و برای فایل‌های لوکال «حذف فایل» (با تأیید و از طریق `MediaStore.createDeleteRequest`؛ هیچ‌وقت خودکار).
- آمار و پلی‌لیست‌ها روی **خوشه** حساب می‌شوند، نه روی هر نسخه (پخش هر نسخه یک play count برای آهنگ).
- **هیچ چیزی در تلگرام حذف نمی‌شود**؛ «مخفی‌کردن» فقط در کتابخانه‌ی محلی است.

### ۴.۴ موتور تم

- **Design tokens** (در `:shared:ui:designsystem`): `ColorTokens` (primary، surface، surfaceContainer×5، onX، accent، scrim، …)، `TypographyTokens` (با Vazirmatn برای fa/ar و فونت لاتین)، `ShapeTokens`، `MotionTokens`، `ElevationTokens`. هر تم فقط یک مجموعه token است؛ تم جدید = یک فایل JSON/Kotlin.
- **حالت‌ها:** سیستم / روشن / تیره / **AMOLED** (مشکی خالص) / زمان‌بندی (غروب تا طلوع).
- **منبع رنگ:** Material You (dynamic color، API 31+)، **پالت‌های آماده** (مثلاً Nocturne، Aurora، Ocean، Sunset، Forest، Mono، Rose، Persian Turquoise)، **Accent picker** (چرخ رنگ + HEX)، **رنگ از کاور** در Now Playing و mini-player (با `androidx.palette` در اندروید یا الگوریتم material-color-utilities مشترک) با انیمیشن نرم بین آهنگ‌ها.
- **سبک‌ها:** پس‌زمینه‌ی blur کاور، Aurora، گرادیانت، ساده؛ شکل کاور (گرد، مربع، دایره‌ی چرخان «vinyl»)؛ چگالی لیست (فشرده/معمولی)؛ اندازه‌ی فونت.
- **Export/Import تم** (JSON) و پیش‌نمایش زنده. تم‌ها روی ویجت‌ها و نوتیفیکیشن هم اعمال می‌شوند.
- بررسی کنتراست WCAG AA خودکار در تست‌ها؛ Roborazzi برای هر تم × روشن/تیره × RTL/LTR.

### ۴.۵ کاتالوگ کامل قابلیت‌ها

> اولویت: **P0** = MVP، **P1** = تا 1.0، **P2** = 1.x، **P3** = اختیاری/آزمایشی. ستون «فاز» به نقشه‌ی راه بخش ۱۰ اشاره دارد.

| حوزه | قابلیت | اولویت | فاز | یادداشت |
|---|---|---|---|---|
| منبع | تلگرام: ورود (تلفن/کد/2FA/QR)، Import چت، آهنگ‌های چت با صفحه‌بندی، استریم | P0 | ۱ | پورت F1–F4، F15 |
| منبع | لوکال: MediaStore + SAF، تگ، کاور embedded، `.lrc` کنار فایل | P0 | ۱ | بخش ۴.۱ |
| منبع | Profile Music تلگرام | P1 | ۲ | F5 |
| منبع | چند حساب تلگرام (multi-account) | P1 | ۴ | پوشه‌ی TDLib جدا برای هر حساب |
| منبع | Voice notes و audio documentها | P2 | ۵ | `searchMessagesFilterVoiceNote`/`Document`، پیش‌فرض خاموش |
| کتابخانه | کتابخانه‌ی واحد با برچسب منبع، ادغام هنرمند/آلبوم | P0 | ۱ | بخش ۴.۲ |
| کتابخانه | **toggle مخفی‌کردن duplicate** (L1–L3) | P0 | ۱ | بخش ۴.۳ |
| کتابخانه | صفحه‌ی بازبینی duplicate، قوانین ترجیح، L4 | P1 | ۳ | — |
| کتابخانه | Chromaprint (L5) | P3 | ۵ | — |
| کتابخانه | نمای Folder (درخت) | P1 | ۲ | — |
| کتابخانه | Genres/Years/Album artists، مرتب‌سازی چندگانه | P1 | ۲ | — |
| کتابخانه | Hidden songs، انتخاب گروهی | P1 | ۲ | F12، F13 |
| کتابخانه | دنبال‌کردن هنرمند، Home (Recently، New in chats، shelfها) | P1 | ۲ | F7، F8 |
| جستجو | جستجوی سراسری بین منابع (FTS) + تلگرام زنده + scoped | P0 (پایه)، P1 (کامل) | ۱/۲ | — |
| جستجو | inline music botها + `#url#` | P1 | ۳ | F9 |
| جستجو | جستجوی صوتی (Assistant: «Play X on Nava») | P2 | ۴ | MediaSession `onPlayFromSearch` |
| پخش | صف (دستی + context)، shuffle، repeat، resume | P0 | ۱ | — |
| پخش | **Gapless** | P0 | ۱ | پیش‌فرض ExoPlayer؛ نیاز به متادیتای encoder delay/padding |
| پخش | progressive shuffle، smart shuffle (کم‌تکرار) | P1 | ۲ | — |
| پخش | **Crossfade** (۰ تا ۱۲ ثانیه) + crossfade هوشمند (نه در آلبوم‌های gapless) | P1 | ۴ | دو instance ExoPlayer یا AudioProcessor |
| پخش | **سرعت و pitch** مستقل (0.5x تا 3x، ±۱۲ نیم‌پرده) | P1 | ۲ | `PlaybackParameters` |
| پخش | **Sleep timer** (دقیقه، پایان آهنگ، پایان صف، fade-out) | P1 | ۲ | — |
| پخش | **A-B repeat** | P1 | ۴ | — |
| پخش | ادامه‌ی پادکست/کتاب صوتی از همان نقطه برای فایل‌های بلند | P2 | ۵ | — |
| پخش | watchdog، auto-skip آهنگ خراب، retry | P1 | ۲ | F14 |
| صدا | **EQ** گرافیکی ۵/۱۰ باند + پارامتریک، presetها، per-device (هدفون/بلندگو/BT) | P1 | ۴ | پورت `AudioLevelTap` |
| صدا | **Bass boost، Virtualizer**، Loudness | P1 | ۴ | `audiofx` + جایگزین نرم‌افزاری |
| صدا | **ReplayGain** (track/album) + نرمال‌سازی بدون تگ (تحلیل loudness در پس‌زمینه) | P1 | ۴ | — |
| صدا | Mono، تعادل چپ/راست، skip silence | P2 | ۴ | `SilenceSkippingAudioProcessor` |
| صدا | Visualizer (میله، موج) | P2 | ۴ | RMS/FFT |
| پلی‌لیست | پلی‌لیست شخصی، pin، undo، Favorites | P0 (Favorites)، P1 | ۱/۲ | F6 |
| پلی‌لیست | **Smart playlist قاعده‌محور** (منبع، چت، هنرمند، ژانر، سال، play count، آخرین پخش، تاریخ افزودن، rating) | P1 | ۳ | — |
| پلی‌لیست | **Auto playlists**: پرپخش‌ها، اخیراً اضافه‌شده، هرگز پخش‌نشده، فراموش‌شده‌ها، Downloaded | P1 | ۲ | — |
| پلی‌لیست | **Import/Export M3U/M3U8** (و PLS) | P1 | ۳ | مسیرهای لوکال + URI مخصوص تلگرام |
| پلی‌لیست | AI playlist (پورت منطق F32) | P3 | ۵ | در iOS غیرفعال است |
| آمار | **تاریخچه و آمار** (بیشترین هنرمند/آهنگ، زمان شنیدن، heatmap، «Wrapped» سالانه، فقط روی دستگاه) | P1 | ۳ | — |
| متادیتا | **ویرایشگر تگ** برای فایل‌های لوکال (تکی و گروهی، کاور، lyrics) | P1 | ۳ | TagLib/jaudiotagger + `createWriteRequest` |
| متادیتا | override تگ برای آهنگ‌های تلگرام (فقط در دیتابیس محلی) | P1 | ۳ | — |
| متادیتا | کاور دولایه (thumbnail → embedded/iTunes)، کاور پوشه | P0 (thumbnail/embedded)، P1 | ۱/۳ | F20 |
| لیریکس | **Synced lyrics**: embedded (USLT/SYLT) + `.lrc` + LRCLIB، seek با ضربه، offset، Enhanced LRC (کلمه‌به‌کلمه) | P1 | ۳ | F19 |
| لیریکس | ترجمه‌ی لیریکس (اختیاری؛ ML Kit on-device در `gms`، یا خاموش در `foss`) | P3 | ۵ | — |
| لیریکس | ذخیره‌ی لیریکس LRCLIB در فایل `.lrc` یا تگ | P2 | ۳ | — |
| آفلاین | **مدیر دانلود تلگرام** (صف، اولویت، فقط Wi-Fi، حین شارژ، دانلود خودکار پلی‌لیست‌های pin‌شده، سقف کش، محل ذخیره) | P1 | ۳ | پورت `DownloadScheduler` |
| آفلاین | حالت آفلاین (`getRemoteFile`) | P1 | ۳ | F18 |
| آفلاین | «ذخیره در حافظه‌ی گوشی» (کپی فایل دانلودشده به Music/ تا مستقل از تلگرام شود) | P2 | ۳ | با تگ‌نویسی |
| سیستم | پس‌زمینه، **lock screen**، نوتیفیکیشن مدیا، هدست/Bluetooth | P0 | ۱ | Media3 |
| سیستم | **سبک‌های نوتیفیکیشن** (دکمه‌های سفارشی: favorite، shuffle، repeat، ±10s) | P1 | ۴ | `CommandButton` |
| سیستم | **ویجت‌ها (Glance)**: Now Playing (چند اندازه)، Recently played، پلی‌لیست | P1 | ۴ | F23 |
| سیستم | **Android Auto** | P1 | ۴ | درخت مرور + جستجو |
| سیستم | **Chromecast** | P2 | ۵ | flavor `gms` + HTTP server محلی |
| سیستم | **Wear OS** (کنترل + مرور ساده) | P3 | ۵ | ماژول جدا |
| سیستم | Quick Settings Tile، App Shortcuts، Assistant | P2 | ۴ | F24 |
| سیستم | Headset gestures (دو/سه‌بار فشار)، شروع خودکار با اتصال BT، توقف با جداشدن هدفون | P1 | ۲ | — |
| اشتراک | **Share card / Instagram Story** (کاور، لیریکس snippet، ویدیو پس‌زمینه) | P1 | ۴ | F22، Facebook App ID |
| اشتراک | اشتراک لینک پیام تلگرام یا خود فایل | P1 | ۲ | — |
| داده | **Backup/Restore** (پلی‌لیست، تنظیمات، تم، قوانین dedup، آمار) در JSON/ZIP، به فایل یا Saved Messages تلگرام | P1 | ۴ | — |
| داده | Scrobbling **Last.fm / ListenBrainz** (offline queue) | P2 | ۵ | کلید API Last.fm از خودت |
| ظاهر | تم‌ها (بخش ۴.۴): پایه | P0 | ۱ | Material You، روشن/تیره/AMOLED، ۳ پالت |
| ظاهر | تم‌ها: کامل (Accent picker، رنگ کاور، export/import، سبک‌ها) | P1 | ۴ | — |
| زبان | **en/fa** + RTL | P0 | ۱ | — |
| زبان | **ar/ru/es** | P1 | ۴ | تبدیل از `xcstrings` |
| امنیت | قفل اپ با بیومتریک (اختیاری)، Moderation (Report/Block/Leave) | P1 | ۳ | F26، لازم برای Play |
| تلگرام | Demo mode | P0 | ۱ | F2 |
| کیفیت | Crashlytics/Analytics فقط در `gms` | P2 | ۴ | F29 |
| iOS | اپ iOS با ماژول‌های مشترک | P2 | ۶ | بخش ۲.۲ |

(جدول هم‌ترازی iOS در بخش ۳ هنوز معتبر است؛ این کاتالوگ آن را گسترش می‌دهد و پیشنهادهای بخش ۴ نسخه‌ی ۱ را در خود دارد.)

---

## ۵. دسترسی به تلگرام: اصول امنیتی

1. **فقط TDLib رسمی.** هیچ scraping یا API غیررسمی. `api_id`/`api_hash` را **خودت** از `https://my.telegram.org/apps` می‌گیری. این‌ها اعتبارنامه‌ی کلاینت هستند و با توکن BotFather فرق دارند.
2. **سکرت‌ها هیچ‌وقت در git نمی‌روند:**
   - `local.properties` (که پیش‌فرض در `.gitignore` اندروید است):
     ```properties
     telegram.apiId=YOUR_ID
     telegram.apiHash=YOUR_HASH
     ```
   - در `app/build.gradle.kts` از روی `local.properties` یا متغیر محیطی (`TELEGRAM_API_ID`/`TELEGRAM_API_HASH` برای CI) به `BuildConfig.TELEGRAM_API_ID`/`TELEGRAM_API_HASH` تزریق می‌شوند. اگر مقدار نباشد، placeholder (`0`/`""`) گذاشته می‌شود و اپ به حالت Demo می‌رود، دقیقاً مثل `AppConfig.hasValidCredentials` در iOS.
   - یک `local.properties.example` با placeholder در ریپو می‌گذاریم.
   - `.gitignore`: `local.properties`، `*.jks`، `*.keystore`، `google-services.json`، `secrets.properties`، `.env*`، پوشه‌های session/td-db.
   - GitHub: secret scanning + push protection فعال؛ در CI مقدارها از GitHub Actions Secrets می‌آیند.
   - **توجه:** `api_hash` داخل APK قابل استخراج است (برای همه‌ی کلاینت‌های تلگرام همین‌طور است). obfuscation فقط کار را سخت‌تر می‌کند. مهم این است که در ریپوی عمومی نباشد.
3. **Session TDLib** در `noBackupFilesDir` قرار می‌گیرد، با `databaseEncryptionKey` تصادفی که با **Android Keystore** رمزگذاری شده. `android:allowBackup` برای پوشه‌ی TDLib خاموش است (`dataExtractionRules`).
4. اپ **هیچ پیامی نمی‌فرستد**. فقط کارهایی که کاربر صریحاً انجام می‌دهد، مثل iOS: Profile Music، join کانال، Report، Block یا Leave.
5. لاگ‌ها: `setLogVerbosityLevel(1)` در release؛ هیچ شماره تلفن، کد یا توکنی لاگ نمی‌شود.

---

## ۶. Firebase و حریم خصوصی

> **Decision note (2026-10-28).** The bullets below proposed Crashlytics and Analytics together on `gms`. The decision since then is narrower: Crashlytics only, on `gms` only, collection off by default, opt-in under Settings > Privacy. Reports carry the error type and stack, not messages, paths, titles, or phone numbers. Turning the switch off deletes unsent reports. Analytics is not shipped. `foss` stays free of Firebase. Wiring and consent are in [RELEASING.md](RELEASING.md) and [features/crash-reporting.md](features/crash-reporting.md).

- پیشنهاد: **دو flavor**:
  - `foss`: بدون Firebase و Google Play Services. مناسب F-Droid/GitHub Releases و سازگار با روح GPL.
  - `gms`: با Crashlytics/Analytics و با `google-services.json` **خودت** (ignored). رویدادها فقط از نوع «action» و بدون محتوا هستند، مثل iOS.
- iTunes/LRCLIB: مثل iOS، فقط عنوان، هنرمند و مدت؛ با toggle خاموش‌کردن لیریکس.
- Privacy Policy جدید با نام اپ ما.

---

## ۷. مسائل حقوقی و لایسنس

### ۷.۱ واقعیت‌هایی که تأیید کردم

- فایل `LICENSE`: متن کامل **GNU GENERAL PUBLIC LICENSE Version 2, June 1991** (`Copyright (C) 1989, 1991 Free Software Foundation, Inc.`).
- عبارت «or later» در README و `docs/development.md` آمده، نه در فایل LICENSE:
  > Copyright (C) 2026 GramMusic contributors.
  >
  > GramMusic is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 2 of the License, or (at your option) any later version.
  >
  > GramMusic is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
- README: «**Open source under GNU GPL version 2 or later (`GPL-2.0-or-later`).**» و «This license does not grant rights to other people's music **or trademark rights**.»
- **هیچ فایل Swift هدر copyright یا SPDX ندارد** (همه‌ی فایل‌ها را بررسی کردم). GitHub لایسنس را «GPL-2.0» تشخیص می‌دهد.
- **تاریخچه‌ی لایسنس:** commit اول `bb59de0` با پیام «initialize GramMusic project and personal-use license» تحت «GramMusic Personal Use Source-Available License 1.0» بوده که توزیع و استفاده‌ی تجاری را ممنوع می‌کرد. در commit `8eb5080` (۹ اکتبر ۲۰۲۶، 15:57 به وقت تهران) با پیام «adopt GPL-2.0-or-later» عوض شده. **پیامد:** فقط از commit `8eb5080` به بعد (عملاً HEAD `21ae9cc`) پورت می‌کنیم و به نسخه‌های قدیمی‌تر استناد نمی‌کنیم.
- لایسنس‌های شخص ثالث: فونت‌های **Vazirmatn** و **Bricolage Grotesque** تحت **SIL OFL 1.1** هستند (باید فایل لایسنس کنارشان بماند و نمی‌شود فونت را جداگانه فروخت). صداهای Demo تحت **CC0 1.0** هستند. **TDLib** تحت **BSL-1.0** است و **OpenSSL** (درون TDLib) تحت Apache-2.0، که با GPLv3 سازگار است. در GPLv2-only، بین Apache-2.0 و GPLv2 ناسازگاری شناخته‌شده‌ای وجود دارد، اما چون «or later» هست، اثر مشتق می‌تواند GPLv3 باشد. TDLib به‌صورت پیش‌فرض OpenSSL 1.1.1 را استفاده می‌کند که لایسنس OpenSSL/SSLeay دارد و آن هم با GPL مشکل کلاسیک دارد. **راه‌حل پیشنهادی:** پروژه را **GPL-3.0-or-later** منتشر کنیم (که «or later» نسخه‌ی اصلی اجازه می‌دهد) و TDLib را با **OpenSSL 3.x (Apache-2.0)** build کنیم.
- ایمیل لایسنس و امنیت نویسنده: `grammusic@proton.me`. Seller در App Store: «Ya bez SAREY». کاربر گیت: `TheMalenia`. کانال: `@GramMusicApp`. (نام کاربری @Haskeptic را تو گفتی؛ در ریپو ندیدمش.)

### ۷.۲ تعهدات اثر مشتق

1. لایسنس **GPL-2.0-or-later** یا (پیشنهاد من) **GPL-3.0-or-later**. فایل `LICENSE`، `NOTICE` و `CREDITS.md`.
2. حفظ notice اصلی: «Portions derived from GramMusic for iOS, Copyright (C) 2026 GramMusic contributors, https://github.com/TheMalenia/grammusic-ios, GPL-2.0-or-later».
3. هدر SPDX در هر فایل Kotlin: `// SPDX-License-Identifier: GPL-3.0-or-later` و خط copyright، که در فایل‌های مشتق به نویسنده‌ی اصلی هم اشاره می‌کند.
4. ارائه‌ی سورس کامل هر build منتشرشده، شامل اسکریپت‌های build و نسخه‌ی پین‌شده‌ی TDLib.
5. صفحه‌ی «About / Open-source licenses» داخل اپ (با `oss-licenses` یا AboutLibraries).
6. **نام، برند و لوگو:** GPL حق علامت تجاری نمی‌دهد. **از نام «GramMusic»، لوگو، آیکون (`Assets.xcassets/Logo`)، کانال `@GramMusicApp` و متن Terms/Privacy با نام آن‌ها بدون اجازه‌ی کتبی استفاده نمی‌کنیم.** بخش‌های Community و Terms را هم بازنویسی می‌کنیم.
7. محتوای موسیقی: دسترسی به تلگرام حق بازنشر موسیقی نمی‌دهد. اپ فقط پخش‌کننده است.

### ۷.۳ پیشنهاد: اول با نویسنده صحبت کنیم

چون (به گفته‌ی تو) نسخه‌ی اندروید رسمی «به‌زودی» اعلام شده، **پیشنهادم این است که قبل از هر کاری خودت به نویسنده (@Haskeptic / @GramMusicApp / grammusic@proton.me) پیام بدهی** و همکاری روی نسخه‌ی رسمی اندروید را پیشنهاد کنی. (من با کسی تماس نگرفته‌ام. اگر بخواهی، متن پیام را برایت پیش‌نویس می‌کنم.)

| گزینه | مزایا | معایب |
|---|---|---|
| **A. همکاری روی نسخه‌ی رسمی** | استفاده‌ی قانونی از نام، برند و کانال؛ کاربران موجود؛ هماهنگی با roadmap نویسنده؛ احتمالاً ریپو در org آن‌ها؛ از کار تکراری جلوگیری می‌شود (شاید خودشان شروع کرده باشند) | تصمیم‌ها مشترک است؛ ممکن است سبک کار، تکنولوژی یا زمان‌بندی دیگری بخواهند؛ مالکیت محصول با آن‌هاست؛ احتمال رد شدن یا جواب‌ندادن |
| **B. fork مستقل GPL با نام دیگر** | آزادی کامل؛ شروع فوری؛ مالکیت پروژه با خودت؛ قانونی است (GPL اجازه می‌دهد) | بدون برند و کاربران موجود؛ احتمال رقابت مستقیم با نسخه‌ی رسمی وقتی منتشر شود؛ باید Privacy/Terms، آیکون و هویت جدید ساخت؛ کار تکراری اگر نسخه‌ی رسمی زود بیاید |
| **C. ترکیبی** (پیشنهاد من) | پیام بده و هم‌زمان فاز ۰ و ۱ را که خنثی هستند (TDLib build، اسکلت، پورت منطق خالص و تست‌ها) با **نام موقت** شروع کن. کد GPL است و در هر دو مسیر قابل استفاده است | اگر نویسنده معماری یا استک دیگری بخواهد، شاید بخشی از کار عوض شود |

**نام‌های موقت (placeholder):** `Tunegram`*، `Nava` (نوا)، `Avaz` (آواز)، `ChannelTunes`، `Sorood` (سرود)، `TeleTune`*.
(* قبل از انتخاب نهایی باید از نظر علامت تجاری و تداخل با «Telegram» در Google Play چک شود. سیاست Google Play استفاده از «Telegram» و «-gram» را حساس می‌کند. ترجیحم یک نام بدون «gram» و «tele» است، مثل **Nava** یا **Avaz**.)
Package id پیشنهادی: `io.github.sirtypeofficial.nava` (بعداً قابل تغییر است).

---

## ۸. وضعیت فعلی کامپیوتر (DESKTOP-KSKMRNC)، بررسی فقط-خواندنی

> machineId درست کامپیوتر `f51be045…` است (`9f0df904…` گوشی POCO X6 Pro 5G است). بررسی دوم در ۲۷ اکتبر ۲۰۲۶، حدود ساعت 14:50 به وقت تهران انجام شد: مسیرهای رایج C: و D:، PATH، متغیرهای محیطی، SDK، کش Gradle، Docker و WSL. **هیچ چیزی تغییر داده، اجرا (start) یا نصب نشد**؛ WSL و Docker در حالت توقف ماندند.

| مورد | وضعیت |
|---|---|
| سیستم‌عامل | Windows 11 Pro (build 26200) |
| CPU / RAM / GPU | Intel Core i5-14400 / 31.7 GB / NVIDIA RTX 5070 |
| درایو C | **۱۲.۲ GB آزاد**: بحرانی |
| درایو D | **۶۵.۱ GB آزاد** |
| **بزرگ‌ترین مصرف‌کننده‌ی C** | **دیسک داده‌ی Docker:** `%LOCALAPPDATA%\Docker\wsl\disk\docker_data.vhdx` = **۵۱.۰ GB**؛ WSL Ubuntu: `%LOCALAPPDATA%\wsl\{e44161ba…}\ext4.vhdx` = ۴.۶ GB |
| Android Studio | `C:\Program Files\Android\Android Studio`، نسخه‌ی **2025.1.3**؛ `studio64.exe` در PATH نیست (طبیعی است) |
| Android SDK | `%LOCALAPPDATA%\Android\Sdk` (۴.۲ GB). جای دیگری روی C یا D پیدا نشد |
| Gradle | `%USERPROFILE%\.gradle` (۱.۱۶ GB)؛ wrapperهای 8.9، 8.11.1، **9.2.0**؛ فقط ۶۲ ماژول در کش (Kotlin stdlib 2.0.20، Dagger)؛ Compose، Media3 و Room در کش **نیستند** |
| متغیرهای محیطی | `JAVA_HOME` (User) = JBR اندروید استودیو. `ANDROID_HOME`، `ANDROID_SDK_ROOT`، `GRADLE_USER_HOME`، `KOTLIN_HOME` تعریف نشده‌اند |
| در PATH | ✅ git، gh، docker، wsl، python، node، ninja. ❌ java، adb، gradle، kotlinc، cmake، sdkmanager |
| `.konan` (Kotlin/Native) و `.m2` | وجود ندارند |

### ۸.۱ جدول «از قبل نصب‌شده در برابر نیاز به نصب»

| ابزار | وضعیت فعلی | در PATH؟ | لازم است؟ | اقدام |
|---|---|---|---|---|
| JDK 21 | ✅ **JBR 21.0.7** داخل Android Studio (`…\Android Studio\jbr`)؛ JDK دیگری در C/D پیدا نشد | ❌ (فقط `JAVA_HOME`) | بله | **نصب لازم نیست.** فقط `%JAVA_HOME%\bin` به PATH اضافه شود |
| Android Studio | ✅ 2025.1.3 | — | بله | نصب لازم نیست؛ به‌روزرسانی به نسخه‌ی پایدار ۲۰۲۶ **توصیه می‌شود** (برای AGP جدید و Compose Multiplatform). نصب جدید روی D اختیاری |
| SDK Platform | ✅ android-34، android-35 | — | compileSdk 36 | **نصب `platforms;android-36`** (حدود ۷۰ MB). android-34 را می‌شود بعداً پاک کرد |
| Build-tools | ✅ 34.0.0، 35.0.0، 35.0.1، 36.0.0 | — | بله | کافی است |
| Platform-tools (adb) | ✅ 36.0.0 | ❌ | بله | فقط افزودن به PATH |
| Emulator + system image | ✅ emulator + `android-36/google_apis_playstore/x86_64`؛ **هیچ AVDای ساخته نشده** | ❌ | اختیاری | نصب لازم نیست؛ ساخت یک AVD (یا فقط تست روی POCO) |
| cmdline-tools (`sdkmanager`) | ❌ | ❌ | برای CLI/اسکریپت | **نصب** `cmdline-tools;latest` (حدود ۱۵۰ MB) — اختیاری چون SDK Manager داخل Studio هم کار می‌کند |
| NDK | ❌ | — | فقط اگر TDLib/TagLib/Chromaprint را **روی همین کامپیوتر** build کنیم | پیشنهاد: native libها در CI یا Docker build می‌شوند و به‌صورت artifact می‌آیند ⇒ **فعلاً نصب نشود**. در غیر این صورت `ndk;27.x` روی D (حدود ۲ GB) |
| CMake (SDK) | ❌ (در PATH هم نیست) | ❌ | مثل NDK | مثل NDK؛ در صورت نیاز `cmake;3.31.x` (حدود ۵۰ MB) |
| Ninja | ✅ از pip پایتون (`…\Python313\Scripts\ninja.exe`) | ✅ | فقط با NDK | نصب لازم نیست |
| Gradle | ✅ wrapperهای 8.9، 8.11.1، 9.2.0 در کش | ❌ (لازم نیست) | از طریق wrapper | **نصب global لازم نیست.** پروژه `gradlew` دارد؛ اگر نسخه‌ی pin‌شده جدیدتر باشد، خودکار دانلود می‌شود (~۱۵۰ MB) |
| کش وابستگی‌ها | تقریباً خالی برای این استک | — | بله | در اولین sync حدود ۱.۵ تا ۳ GB دانلود می‌شود (Compose MP، Media3، Room KMP، Ktor، Koin) — **بعد از انتقال `GRADLE_USER_HOME` به D** |
| Kotlin | ✅ پلاگین Kotlin داخل Studio (2.1.10)؛ `kotlinc` مستقل نیست | ❌ | نه به‌صورت مستقل | **نصب لازم نیست**؛ نسخه‌ی Kotlin را Gradle plugin تعیین می‌کند |
| Kotlin/Native toolchain (`.konan`) | ❌ | — | فقط برای هدف iOS | روی ویندوز هدف iOS کامپایل نمی‌شود؛ در CI macOS دانلود می‌شود. **روی این کامپیوتر لازم نیست** |
| Docker Desktop | ✅ **4.77.0** (client 29.5.3)، موتور **خاموش** | ✅ | برای build محلی TDLib (اختیاری) | نصب لازم نیست. **دیسک ۵۱ GB آن باید به D منتقل یا پاک‌سازی شود** (بخش ۹.۱.۱) |
| WSL2 | ✅ Ubuntu (پیش‌فرض، نسخه‌ی ۲) + `docker-desktop`، هر دو Stopped | ✅ | اختیاری (جایگزین Docker برای build TDLib) | نصب لازم نیست؛ انتقال به D اختیاری |
| git | ✅ 2.49.0 | ✅ | بله | کافی است (به‌روزرسانی اختیاری) |
| gh | ✅ 2.101.0 (۱۵ سپتامبر ۲۰۲۶) | ✅ | بله | کافی است |
| Python | ✅ 3.13.3 | ✅ | برای اسکریپت تبدیل `xcstrings` و codegen | کافی است |
| Node.js | ✅ 26.2.0 | ✅ | نه | — |
| macOS + Xcode | ❌ (ویندوز) | — | فقط برای iOS (فاز ۶) | runner macOS در GitHub Actions، یا یک Mac |

**خلاصه:** برای شروع اندروید **تقریباً هیچ نصب جدیدی لازم نیست**؛ فقط `platforms;android-36` (و اختیاری `cmdline-tools`)، افزودن JDK و platform-tools به PATH، و مهم‌تر از همه آزادکردن C.

---

## ۹. راه‌اندازی محیط توسعه روی درایو D (متناسب با وضعیت فعلی)

> این مراحل را **خودت** اجرا می‌کنی (یا بعد از تأیید، با هم). اول Android Studio را کامل ببند.

### ۹.۱ ساختار پوشه‌ها
```
D:\Android\Sdk            ← ANDROID_HOME (انتقال SDK فعلی از C)
D:\Android\.android       ← ANDROID_USER_HOME
D:\Android\.android\avd   ← ANDROID_AVD_HOME
D:\Android\.gradle        ← GRADLE_USER_HOME
D:\Android\Studio-system  ← کش/ایندکس Android Studio (idea.system.path)
D:\Android\Studio-config  ← (اختیاری) idea.config.path
D:\Dev\jdk-21             ← (اختیاری) Temurin 21؛ در غیر این صورت از JBR استفاده می‌کنیم
D:\Dev\grammusic-android  ← محل clone ریپو
```

### ۹.۱.۱ آزادکردن C: دیسک Docker و WSL (مهم‌ترین قدم)

> بیشترین فضای C را Docker گرفته (۵۱ GB). قبل از هر کاری تصمیم با خودت است: **انتقال** یا **پاک‌سازی**. هیچ‌کدام را من انجام نداده‌ام.

- **اول ببین چه چیزی داخلش است** (Docker Desktop را باز کن و بعد):
  ```powershell
  docker system df
  ```
- **گزینه‌ی ۱، انتقال به D (بدون از دست رفتن image/volume):** Docker Desktop ▸ Settings ▸ Resources ▸ Advanced ▸ **Disk image location** = `D:\Docker` ▸ Apply & restart.
- **گزینه‌ی ۲، پاک‌سازی (برگشت‌ناپذیر برای imageها و containerهای استفاده‌نشده):** `docker system prune -a` و در صورت اطمینان `--volumes`. سپس برای کوچک‌شدن واقعی فایل vhdx: Settings ▸ Troubleshoot ▸ **Clean / Purge data**، یا `wsl --shutdown` و `Optimize-VHD` (نیاز به Hyper-V module).
- **WSL Ubuntu (۴.۶ GB، اختیاری):**
  ```powershell
  wsl --shutdown
  wsl --manage Ubuntu --move D:\WSL\Ubuntu
  ```
- برای build TDLib، Docker در CI (GitHub Actions) اجرا می‌شود؛ پس Docker محلی فقط برای تست اختیاری لازم است.


### ۹.۲ دستورها (PowerShell، کاربر عادی)
```powershell
# 1) پوشه‌ها
New-Item -ItemType Directory -Force D:\Android\Sdk, D:\Android\.android\avd, D:\Android\.gradle, D:\Android\Studio-system, D:\Dev | Out-Null

# 2) انتقال SDK و کش‌های فعلی (حدود ۵.۴ GB از C آزاد می‌شود)
robocopy "$env:LOCALAPPDATA\Android\Sdk" D:\Android\Sdk /E /MOVE /R:1 /W:1
robocopy "$env:USERPROFILE\.android" D:\Android\.android /E /MOVE /R:1 /W:1
robocopy "$env:USERPROFILE\.gradle" D:\Android\.gradle /E /MOVE /R:1 /W:1

# 3) متغیرهای محیطی (User)
[Environment]::SetEnvironmentVariable('ANDROID_HOME',      'D:\Android\Sdk', 'User')
[Environment]::SetEnvironmentVariable('ANDROID_SDK_ROOT',  'D:\Android\Sdk', 'User')   # برای ابزارهای قدیمی
[Environment]::SetEnvironmentVariable('ANDROID_USER_HOME', 'D:\Android\.android', 'User')
[Environment]::SetEnvironmentVariable('ANDROID_AVD_HOME',  'D:\Android\.android\avd', 'User')
[Environment]::SetEnvironmentVariable('GRADLE_USER_HOME',  'D:\Android\.gradle', 'User')
# JAVA_HOME فعلی (JBR 21) کار می‌کند؛ اگر Temurin را روی D نصب کردی:
# [Environment]::SetEnvironmentVariable('JAVA_HOME', 'D:\Dev\jdk-21', 'User')

# 4) PATH (adb، emulator، java)
$p = [Environment]::GetEnvironmentVariable('Path','User')
$add = 'D:\Android\Sdk\platform-tools;D:\Android\Sdk\emulator;D:\Android\Sdk\cmdline-tools\latest\bin;%JAVA_HOME%\bin'
[Environment]::SetEnvironmentVariable('Path', "$p;$add", 'User')
```

### ۹.۳ Android Studio
- `Help ▸ Edit Custom Properties…` (فایل `idea.properties` در config) و این‌ها را اضافه کن:
  ```
  idea.system.path=D:/Android/Studio-system
  idea.log.path=D:/Android/Studio-system/log
  ```
- `Settings ▸ Languages & Frameworks ▸ Android SDK ▸ Android SDK Location` = `D:\Android\Sdk`
- `Settings ▸ Build ▸ Gradle ▸ Gradle JDK` = `JAVA_HOME` (21)
- پیشنهاد: Android Studio را به آخرین نسخه‌ی پایدار ۲۰۲۶ به‌روز کن. اگر خواستی، نصب جدید را در `D:\Program Files\Android\Android Studio` بگذار تا ۳ GB دیگر از C آزاد شود.
- (اختیاری، تصمیم با خودت) پاک‌کردن پوشه‌های config و کش قدیمی `AndroidStudio2024.3` در `%LOCALAPPDATA%\Google` و `%APPDATA%\Google`.
- SDK Manager: platform **36** (یا جدیدترین)، build-tools 36.x، platform-tools، emulator. یک system image فقط **x86_64 Google APIs** (حدود ۱.۵ تا ۲ GB). یا اصلاً emulator نساز و با POCO X6 Pro تست کن.
- در `gradle.properties` پروژه: `org.gradle.jvmargs=-Xmx6g -XX:+UseParallelGC`، `org.gradle.caching=true`، `org.gradle.configuration-cache=true` (RAM ۳۲ GB برای این کافی است).
- Emulator با WHPX کار می‌کند (فعال است). RTX 5070 برای GPU emulation (`-gpu host`) مناسب است.

### ۹.۴ بررسی بعد از تنظیم
```powershell
java -version ; adb version ; echo $env:ANDROID_HOME $env:GRADLE_USER_HOME
```

---

## ۱۰. نقشه‌ی راه فازبندی‌شده

**فرض اجرا (تاریخچه، منسوخ شده):** این پلن در شروع کار Cursor و مدل grok-4.7 را فرض کرده بود. **قانون فعلی (تأیید مالک، ۲۳ نوامبر ۲۰۲۶):** Nava: no Cursor models/cloud agents; free models via FreeLLMAPI only (confirmed by owner Nov 23, 2026). صحت‌سنجی همچنان با کد و تست است، نه با computerUse یا مرورگر یا subagentهای explore. یعنی:
- همه‌ی صحت‌سنجی‌ها با **کد و تست** انجام می‌شود: kotlin.test/JUnit، Robolectric، Compose UI test روی Robolectric، **Roborazzi screenshot test** (تصاویر PNG در PR برای بازبینی تو، برای هر تم و هر جهت RTL/LTR)، و `./gradlew lint detekt allTests assembleDebug` در CI (GitHub Actions؛ job جدا روی macOS برای کامپایل هدف iOS).
- تست روی دستگاه واقعی (POCO) و login واقعی تلگرام را **خودت** انجام می‌دهی. هر فاز یک checklist دستی دارد.
- هر تسک = یک PR کوچک با تست. تست‌های iOS به‌عنوان spec ترجمه می‌شوند.
- agent هیچ‌وقت `api_id` واقعی نمی‌بیند؛ همه‌چیز با `MockTelegramGateway` و یک کتابخانه‌ی لوکال ساختگی (فایل‌های CC0) تست می‌شود.

| فاز | محتوا | خروجی / Milestone | تخمین* |
|---|---|---|---|
| **۰. پایه (KMP)** | ریپو (توسط خودت یا با اجازه‌ی صریح)، `build-logic`، ماژول‌های `:shared:*` خالی با هدف android + iOS، Version Catalog، CI (Linux + macOS)، lint/detekt، **build TDLib رسمی** (Docker در CI، OpenSSL 3، commit پین‌شده، `libtdjson`) و انتشار artifact، **codegen کلاس‌های TL از `td_api.tl`**، spike دیتابیس (Room KMP در برابر SQLDelight، FTS)، تزریق سکرت از `local.properties`، LICENSE/NOTICE | `assembleDebug` و کامپایل iOS سبز؛ TDLib روی دستگاه `getOption("version")` را جواب می‌دهد | ۱.۵ تا ۲ هفته |
| **۱. MVP** | Auth تلگرام + Demo؛ Import چت و آهنگ‌های چت؛ **منبع لوکال** (MediaStore + SAF، تگ پایه، کاور embedded، `.lrc`)؛ **کتابخانه‌ی واحد** (Songs/Albums/Artists با ادغام، برچسب منبع، فیلتر منبع)؛ **dedup L1–L3 + toggle مخفی‌کردن** با قانون پیش‌فرض «لوکال اول»؛ **پخش**: `MediaLibraryService`، استریم TDLib، gapless، صف، shuffle/repeat، resume، lock screen و نوتیفیکیشن؛ mini-player و Now Playing؛ Favorites؛ جستجوی پایه؛ **تم‌های پایه** (سیستم/روشن/تیره/AMOLED، Material You، ۳ پالت preset، روی token engine)؛ en/fa + RTL؛ logout و پاک‌سازی | **APK دیباگ** روی POCO: آهنگ‌های تلگرام و گوشی در یک لیست، duplicateها مخفی، پخش در پس‌زمینه | ۴ تا ۵ هفته |
| **۲. کتابخانه‌ی کامل** | پلی‌لیست‌ها (pin، sort، undo)، auto playlistها، هنرمند/follow، Home، نمای Folder، Genres/Years، جستجوی کامل (FTS + تلگرام + scoped)، hidden songs، انتخاب گروهی، Profile Music، progressive shuffle، **سرعت/pitch**، **sleep timer**، resilience پخش، کنترل هدست | هم‌ترازی هسته‌ی کتابخانه با iOS + کتابخانه‌ی لوکال کامل | ۳ هفته |
| **۳. آفلاین، متادیتا و dedup پیشرفته** | مدیر دانلود (`DownloadScheduler` + WorkManager + CacheLedger)، حالت آفلاین، **لیریکس synced** (embedded + `.lrc` + LRCLIB، Enhanced LRC)، کاور دولایه، **ویرایشگر تگ**، override تگ تلگرام، **صفحه‌ی بازبینی duplicate** + قوانین ترجیح + L4 + hash تلگرام، **smart playlist**، **M3U import/export**، تاریخچه و آمار، inline botها + `#url#`، Moderation | **Alpha** خصوصی | ۳ تا ۴ هفته |
| **۴. صدا و پلتفرم** | **EQ** (AudioProcessor) + **bass/virtualizer** + **ReplayGain** + **crossfade** + **A-B repeat** + skip silence + visualizer؛ **ویجت‌های Glance**؛ **Android Auto**؛ سبک‌های نوتیفیکیشن؛ QS tile/shortcuts/Assistant؛ **تم کامل** (Accent picker، رنگ کاور، export/import)؛ **Share card + Instagram Story**؛ **backup/restore**؛ **multi-account**؛ ar/ru/es؛ flavorهای `foss`/`gms`؛ About و لایسنس‌ها، Privacy/Terms | **Beta** در GitHub Releases | ۳ تا ۴ هفته |
| **۵. 1.0 و فراتر** | R8، baseline profile، بهینه‌سازی باتری و حافظه، accessibility؛ سپس 1.x: **Chromecast**، **Wear OS**، **scrobbling**، voice notes، Chromaprint (L5)، ترجمه‌ی لیریکس، CUE، AI playlist | **1.0** در GitHub Releases؛ بعد F-Droid/Play در صورت تصمیم | ۲ هفته تا 1.0، بعد پیوسته |
| **۶. iOS** | Xcode project، SwiftUI shell + صفحه‌های Compose Multiplatform، `PlayerController` با AVFoundation، `TdTransport` با xcframework TDLib، `LocalMusicSource` با MPMediaQuery/Files، WidgetKit، App Intents، CarPlay (اختیاری) | TestFlight داخلی (نیاز به Mac و Apple Developer) | ۸ تا ۱۲ هفته |

\* تخمین برای یک نفر با کمک agent است و شامل بازبینی و تست دستی تو می‌شود. **MVP حدود ۵ تا ۷ هفته** (فاز ۰ + ۱)، **1.0 حدود ۱۶ تا ۲۲ هفته**، و iOS حدود ۸ تا ۱۲ هفته‌ی بعد از آن.

### ریسک‌ها
1. **`TdlibDataSource` (استریم):** seek به ناحیه‌ی دانلودنشده، m4a بدون moov اول، هماهنگی priority با DownloadScheduler. **کاهش ریسک:** prototype در فاز ۱، تست با فایل‌های واقعی، fallback به دانلود کامل.
2. **build TDLib:** ۳۰ تا ۶۰ دقیقه در Docker، ~۲۰ تا ۳۰ MB برای هر ABI، ناسازگاری OpenSSL. **کاهش ریسک:** build یک‌باره در CI، artifact پین‌شده، فقط arm64-v8a و x86_64.
3. **KMP و codegen TL:** هزینه‌ی اولیه‌ی بیشتر و کتابخانه‌هایی که multiplatform نیستند. **کاهش ریسک:** spike در فاز ۰؛ اگر codegen گیر کند، fallback موقت به `TdApi` جاوا فقط در `androidMain` پشت همان interface.
4. **دقت dedup:** false positive (نسخه‌ی live/remix به‌عنوان duplicate) یا false negative (تگ‌های فارسی/فینگلیش متفاوت). **کاهش ریسک:** فقط L1–L3 خودکار مخفی می‌کنند؛ L4/L5 فقط پیشنهاد در صفحه‌ی بازبینی؛ استثنای دائمی «duplicate نیستند»؛ تست‌های واحد با مجموعه‌ی نمونه‌ی فارسی/انگلیسی؛ کلمات کلیدی remix/live/acoustic/instrumental مانع ادغام خودکار.
5. **کارایی کتابخانه‌ی بزرگ** (ده‌ها هزار آهنگ لوکال + چت‌های بزرگ): اسکن تدریجی در WorkManager، FTS، Paging 3، ایندکس‌های Room، پروفایل‌گیری با baseline profile.
6. **مجوزهای ذخیره‌سازی و Scoped Storage:** ویرایش و حذف فایل لوکال فقط با تأیید سیستم (`createWriteRequest`/`createDeleteRequest`)؛ رفتار متفاوت HyperOS/MIUI. **کاهش ریسک:** تست روی POCO در هر فاز.
7. **cloud agent بدون UI testing:** Roborazzi، checklist دستی و PRهای کوچک.
8. **محدودیت‌های Google Play (اگر بعداً Play):** UGC policy، نام (کلمه‌ی Telegram)، `FOREGROUND_SERVICE_MEDIA_PLAYBACK`، `READ_MEDIA_AUDIO`، Data safety.
9. **Rate limit و FLOOD_WAIT تلگرام** در Import بزرگ یا hash تلگرام: پورت `Retry` و backoff؛ hash فقط برای فایل‌های دانلودشده.
10. **حقوقی/برند** (بخش ۷.۳) و **لایسنس کتابخانه‌های native**: TagLib (LGPL/MPL) و Chromaprint (LGPL) با GPL-3.0 سازگارند؛ extension FFmpeg در صورت استفاده باید با پیکربندی LGPL/GPL build شود.
11. **دامنه‌ی بزرگ («همه‌ی قابلیت‌ها»):** خطر طولانی‌شدن. **کاهش ریسک:** اولویت P0–P3 و انتشار مرحله‌ای؛ هر قابلیت P2/P3 پشت feature flag.
12. **فضای دیسک:** C فقط ۱۲ GB آزاد دارد؛ قبل از شروع، بخش ۹ (به‌خصوص ۹.۱.۱) انجام شود.
13. **Instagram Stories** روی اندروید به Facebook App ID نیاز دارد.
14. **iOS** به Mac، Xcode و حساب Apple Developer (سالانه ۹۹ دلار برای TestFlight/App Store) نیاز دارد.

---

## ۱۱. پیشنهاد ریپو و گردش کار

- ریپوی جدید **عمومی، GPL** زیر کاربر GitHub **`SirTypeOfficial`** با نام موقت `nava-android` (یا نام نهایی). **ساخته نشده.** ساختش با خودت یا بعد از تأیید صریح تو.
- شاخه‌ها: `main` (محافظت‌شده) و PRهای `feat/*`، `fix/*`. Conventional Commits. CI اجباری برای merge.
- فایل‌ها: `LICENSE` (GPL-3.0-or-later)، `NOTICE` (اعتبار GramMusic iOS)، `README` (با ذکر «derived from GramMusic for iOS by TheMalenia, GPL-2.0-or-later»)، `CONTRIBUTING` (DCO sign-off)، `SECURITY.md`، `local.properties.example`، `docs/PORTING.md` (نگاشت فایل‌به‌فایل iOS → Kotlin).
- GitHub Actions: `lint`، `allTests`، `roborazzi verify`، `assembleDebug` (Linux)، **کامپایل هدف iOS** (runner macOS)؛ و workflowهای جداگانه‌ی `native-build` برای TDLib/TagLib/Chromaprint (دستی/پین‌شده).
- **Agents / coding tools:** **Nava: no Cursor models/cloud agents; free models via FreeLLMAPI only (confirmed by owner Nov 23, 2026).** Workers on the maintainer PC use free CLIs (OpenCode, Kilo, Cline, Crush, Aider) on separate branches. They must not push to `master` or access secrets. The GramMusic Android agent reviews and merges.
- اسکریپت تبدیل `Localizable.xcstrings` به `values-*/strings.xml` برای همگام‌ماندن ترجمه‌ها با upstream.
- پیگیری upstream: commitهای جدید `grammusic-ios` به‌صورت دوره‌ای بررسی و در `docs/PORTING.md` علامت زده می‌شوند.

---

## ۱۲. چیزهایی که محمدرضا باید فراهم کند

1. **`api_id` و `api_hash` شخصی** از `https://my.telegram.org/apps`. فقط در `local.properties` روی کامپیوتر خودت؛ برای CI در GitHub Secrets. هرگز در چت یا ریپو قرار نگیرد.
2. **یک حساب تلگرام تست** با چند کانال/چت موسیقی (یک چت بزرگ با بیش از ۱۰۰ آهنگ، چند فایل Opus/FLAC/m4a، و **چند آهنگ تکراری** در چت‌های مختلف برای تست dedup).
3. **چند آهنگ لوکال روی POCO** که بعضی‌شان همان آهنگ‌های تلگرام باشند (برای تست ادغام و dedup)، به‌علاوه‌ی یک فایل `.lrc`.
4. **تصمیم درباره‌ی مسیر:** همکاری با نویسنده، fork مستقل، یا ترکیبی (بخش ۷.۳).
5. **نام و package id نهایی** (یا تأیید نام موقت `Nava` / `io.github.sirtypeofficial.nava`) و آیکون.
6. **تأیید پیش‌فرض‌ها:** GPL-3.0-or-later، `foss` (پیش‌فرض) + `gms`، `minSdk 26`، انتشار اول در GitHub Releases.
7. **تأیید KMP از روز اول** (بخش ۲.۲) یا ترجیح اندروید خالص.
8. **آزادکردن C** (بخش ۹.۱.۱: Docker ۵۱ GB) و **انتقال SDK و Gradle به D** (بخش ۹)، و فعال‌کردن Wireless debugging روی POCO. اگر بخواهی، با اجازه‌ی صریحت خودم انجامشان می‌دهم.
9. **دسترسی‌ها:** ساخت ریپو زیر `SirTypeOfficial` (یا اجازه‌ی صریح به من)، و اتصال ریپو به Cursor.
10. (اختیاری، بعداً) Facebook App ID برای Instagram Stories؛ کلید API Last.fm؛ پروژه‌ی Firebase و `google-services.json` برای `gms`؛ برای iOS: یک Mac و حساب Apple Developer.

---

## ۱۳. سؤال‌های باز

1. همکاری با نویسنده یا fork مستقل؟ (و آیا فاز ۰ و ۱ با نام موقت هم‌زمان شروع شود؟)
2. نام اپ و package id؟
3. **KMP از روز اول** (پیشنهاد من) یا اندروید خالص و تصمیم iOS بعداً؟
4. **قانون پیش‌فرض نسخه‌ی ترجیحی** در duplicateها: «لوکال اول، بعد bitrate بالاتر» مناسب است؟ و آیا L3 (عنوان+هنرمند+مدت) هم به‌صورت خودکار مخفی کند یا فقط پیشنهاد بدهد؟
5. **کدام قابلیت‌ها برایت مهم‌ترند** که از P1 به MVP بیایند؟ (مثلاً EQ، لیریکس synced، sleep timer، ویجت)
6. **پالت‌های تم:** اسم/رنگ خاصی در ذهنت هست؟ (پیش‌فرض: Nocturne، Aurora، Ocean، …)
7. پیش‌فرض‌ها (GPL-3.0-or-later، `foss`/`gms`، minSdk 26، GitHub Releases) را تأیید می‌کنی؟
8. multi-account و voice notes: فاز ۴/۵ (پیش‌فرض) یا زودتر؟
9. Docker: **انتقال** دیسک به D یا **پاک‌سازی**؟

---

## پیوست: منابع بررسی‌شده
- `CONTEXT.md`، `README.md`، `LICENSE`، `PRIVACY_POLICY.md`، `project.yml`، `.gitignore`، `Config/README.md`
- `docs/development.md`، `docs/music-search.md`، `docs/privacy-policy.md`، `docs/release-notes-1.1.0.md`، `docs/release-checklist-1.1.0.md`، `docs/testflight-notes.md`
- `GramMusic/Services/*` (به‌ویژه `TDLibTelegramBackend`، `PlayerEngine`، `DownloadScheduler`، `Resolver`، `AudioLevelTap`، `ShareService`، `AnalyticsService`)، `Persistence/*`، `Models/*`، `AppIntents/*`، `GramMusicWidgets/*`، `Resources/*` (Legal، Fonts، DemoAudio/CREDITS، Localizable)
- تاریخچه‌ی git (۱۸ commit)، GitHub API (ستاره‌ها، issueها، لایسنس)، صفحه‌ی App Store `id6804196304`
- `tdlib/td/example/android` (روش build رسمی)
