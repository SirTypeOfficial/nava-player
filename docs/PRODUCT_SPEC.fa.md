# سند کامل محصول Nava (نوا)

> نسخه‌ی سند: ۱.۰ — تاریخ: ۱۷ نوامبر ۲۰۲۶ (به وقت تهران)
> وضعیت کد در زمان نوشتن: نسخه‌ی **0.7.0** منتشرشده (تگ v0.7.0) + کارهای `[Unreleased]` روی master؛ نسخه‌ی **0.8.0** در حال برنامه‌ریزی.
> هدف این سند: اگر هیچ خط کدی وجود نداشت، هر کسی با خواندن این سند دقیقاً بداند Nava چیست، چه می‌کند، چه چیزی را عمداً نمی‌کند و چطور باید رفتار کند.
> قرارداد: مواردی که در گفتگوها تصمیم گرفته نشده‌اند و نویسنده‌ی سند اضافه کرده با برچسب **«پیشنهاد»** مشخص شده‌اند. هر چیزی بدون این برچسب، یا تصمیم گرفته شده یا در کد موجود است.

منابع: گفتگوهای پروژه (۲۶ اکتبر تا ۱۷ نوامبر ۲۰۲۶)، ریپوی `SirTypeOfficial/nava-player` (README، CHANGELOG، `docs/PLAN.md`، `docs/ROADMAP.md`، `docs/features/*`، `docs/specs/telegram-downloads-reuse.md`، `docs/screens/*`)، پروژه‌ی upstream `TheMalenia/grammusic-ios`، یادداشت `plan-0.8.0.md`، و بررسی UI/UX اپ Octave در اندازه‌ی گوشی.

---

## ۱. چشم‌انداز و کاربر هدف

**Nava** یک موزیک‌پلیر اندرویدی حرفه‌ای و قابل‌فروش است که دو منبع را در **یک کتابخانه‌ی واحد** نشان می‌دهد:

1. **موسیقی روی گوشی** (فایل‌های لوکال، از MediaStore و پوشه‌هایی که کاربر با SAF انتخاب می‌کند).
2. **موسیقی تلگرام** کاربر (از حساب خودش، با کتابخانه‌ی رسمی TDLib)، به‌خصوص آهنگ‌هایی که اپ‌های تلگرام **از قبل روی گوشی دانلود کرده‌اند**.

**قانون طلایی:** آهنگی که یک اپ تلگرام قبلاً روی گوشی ذخیره کرده، **هیچ‌وقت دوباره دانلود نمی‌شود**؛ Nava همان فایل را پیدا می‌کند و پخش می‌کند.

**حس محصول:** کیفیت و ظرافت در سطح Spotify و Telegram، با الگوبرداری از UI/UX اپ **Octave** (نوار شیشه‌ای شناور، رنگ تطبیقی از کاور، پخش‌کننده‌ی تمام‌صفحه، لیریکس سبک Apple Music). پیش‌فرض تیره، تأکید سبز `#1DB954`.

**کاربر هدف:**
- کاربر فارسی‌زبان (و انگلیسی‌زبان) که موسیقی‌اش را از کانال‌ها و چت‌های تلگرام می‌گیرد و حالا صدها یا هزاران فایل پراکنده در پوشه‌های `Telegram Audio`، `Telegram Documents`، `Download/Telegram` و غیره دارد.
- کسی که می‌خواهد این فایل‌ها **مرتب** (بر اساس پوشه، چت/کانال، آلبوم، هنرمند) و **بدون تکرار** نمایش داده شوند.
- کسی که کنترل کامل می‌خواهد: مخفی‌کردن پوشه یا آهنگ، پین‌کردن پوشه‌ها، صف هوشمند، تم دلخواه.

**مدل کسب‌وکار:** «enterprise-grade و sellable». **تصمیم ۱۷ نوامبر ۲۰۲۶:** اپ فعلاً **رایگان** است و فقط از **GitHub Releases** پخش می‌شود (APK امضاشده‌ی gms). انتشار در Google Play فعلاً برنامه‌ریزی نشده؛ معماری flavorها (`gms`/`foss`) برای استور و F-Droid در آینده حفظ می‌شود.

---

## ۲. اصول و محدودیت‌ها

### ۲.۱ حقوقی و لایسنس
| موضوع | تصمیم |
|---|---|
| نام محصول | **Nava** (نوا). هرگز نام یا برند **GramMusic** استفاده نمی‌شود (نه در UI، نه در استور، نه در آیکون). |
| Package | `io.github.sirtypeofficial.nava` |
| لایسنس | **GPL-3.0-or-later** (اثر مشتق از grammusic-ios که GPL-2.0-or-later است؛ فقط از commit `8eb5080` به بعد upstream استفاده شده چون ۷ commit اول لایسنس دیگری داشتند). |
| اعتبار (credit) | در About و README: «Inspired by / ported from grammusic-ios by @Haskeptic». Nava برنامه‌ی جداگانه‌ای است. |
| نام‌های حساس | در نام و توضیحات استور از «Telegram» و «-gram» در نام اپ استفاده نمی‌شود (سیاست Google Play). |
| Octave | فقط الگوبرداری از UX؛ هیچ asset، کد، محتوا یا منبع موسیقی از Octave استفاده نمی‌شود. |

### ۲.۲ حریم خصوصی
- کتابخانه، پلی‌لیست‌ها، علاقه‌مندی‌ها، تاریخچه‌ی پخش و تنظیمات **فقط روی گوشی** می‌مانند. Nava حساب کاربری، سرور، تبلیغات و Analytics ندارد.
- ترافیک تلگرام فقط به سرورهای تلگرام می‌رود.
- تنها داده‌ی ارسالی: **گزارش کرش** در flavor `gms`، **پیش‌فرض خاموش**، فقط با رضایت کاربر (Settings › Privacy). فقط نوع خطا و stack؛ بدون پیام، مسیر فایل، عنوان آهنگ یا شماره تلفن. خاموش‌کردن، گزارش‌های ارسال‌نشده را پاک می‌کند.
- `foss` هیچ کد Firebase/Google Play Services ندارد (با تسک `verifyFossGoogleFree` کنترل می‌شود).
- سیاست حریم خصوصی داخل اپ (Settings › About) به فارسی و انگلیسی.

### ۲.۳ امنیت
- **فقط TDLib رسمی** (نسخه‌ی پین‌شده‌ی 1.8.69). هیچ API غیررسمی، scraping یا کلاینت ثالث.
- `api_id`/`api_hash` متعلق به خود پروژه، از فایل بیرون از ریپو (`~/.nava-keys/telegram.properties`) در زمان build به `BuildConfig` تزریق می‌شوند. **هرگز در ریپو commit نمی‌شوند.** کاربر می‌تواند در Settings › Telegram › Advanced کلید دلخواه خودش را بگذارد (رمزشده با Android Keystore، AES-GCM، در `noBackupFilesDir`).
- Session و دیتابیس TDLib در `noBackupFilesDir`، از backup و انتقال دستگاه مستثنا.
- هیچ keystore، رمز، `google-services.json`، `local.properties` یا فایل `.so` در ریپو نیست (تست `RepositoryHygieneTest`).
- لاگ‌ها شامل شماره تلفن، کد، رمز یا hash نیستند.
- همه‌ی buildها با keystore پروژه (`~/.nava-keys/`) امضا می‌شوند؛ از دست رفتن آن کلید یعنی عدم امکان آپدیت.

### ۲.۴ قانون «دوباره دانلود نکن»
1. اگر یک فایل محلی به پیام تلگرام لینک شده باشد، همان فایل پخش می‌شود.
2. اگر TDLib فایل را کامل در کش خودش دارد، همان مسیر خوانده می‌شود.
3. فقط در غیر این صورت، استریم از TDLib (`downloadFile`) — و فقط برای آهنگی که کاربر خودش پخش کرده.
4. Nava هیچ پیامی نمی‌فرستد، در هیچ چتی join نمی‌شود و فایلی را که کاربر پخش یا ذخیره نکرده دانلود نمی‌کند.

### ۲.۵ دامنه‌ی فعلی
- **فقط لوکال + تلگرام.** هیچ استریم آنلاین، رادیو، ویترین Apple Music، صفحه‌ی «New»، Deezer، Last.fm trending یا ورود با Discord (چیزهایی که Octave دارد) فعلاً در دامنه نیست.

---

## ۳. واژه‌نامه
| واژه | معنی در Nava |
|---|---|
| Copy (نسخه) | یک فایل یا پیام صوتی مشخص: لوکال (`ms:`)، SAF (`saf:`) یا تلگرام (`tg:`). |
| Cluster (خوشه‌ی تکراری) | گروه نسخه‌هایی که یک آهنگ‌اند. آمار، علاقه‌مندی و پلی‌لیست روی خوشه حساب می‌شود. |
| Preferred copy | نسخه‌ای از خوشه که نمایش و پخش می‌شود (لوکال بر تلگرام، lossless بر lossy، bitrate بالاتر، …). |
| L1–L5 | سطوح تشخیص تکراری (بخش ۸). |
| Telegram (downloaded) | فایلی که اپ تلگرام روی گوشی ذخیره کرده و Nava به پیامش لینک کرده. |
| Context | لیستی که پخش از آن شروع شده (آلبوم، پوشه، پلی‌لیست، نتیجه‌ی جستجو، چت…). |
| User-queue zone | بخشی از صف که کاربر با Play next / Add to queue پر می‌کند. |
| Next-up rule | قانون انتخاب آهنگ بعدی وقتی صف و context تمام شده. |
| Hidden item | پوشه یا آهنگی که کاربر از ایندکس مخفی کرده (فایل حذف نمی‌شود). |
| Pinned folder | پوشه‌ای که مثل پلی‌لیست پین شده (0.8.0). |
| Smart playlist | لیست خودکار (Recently played، Most played، …). |
| Glass pill | نوار ناوبری شیشه‌ای شناور پایین صفحه. |
| Adaptive theming | رنگ‌گرفتن پس‌زمینه از کاور آهنگ/آلبوم. |
| foss / gms | دو flavor: بدون گوگل / نسخه‌ی Google Play. |

---

## ۴. معماری اطلاعات و ناوبری

### ۴.۱ ساختار کلی
- **نوار پایین (Glass pill):** سه مقصد **Home**، **Library**، **Folders** + یک **دکمه‌ی گرد جدای Search** کنار آن.
- **Mini player:** کپسول شناور بالای نوار، رنگ‌گرفته از کاور؛ فقط وقتی صف خالی نیست.
- **Settings:** آیکون چرخ‌دنده در نوار بالای Home و Library.
- **Now Playing:** شیت تمام‌صفحه با کشیدن مینی‌پلیر به بالا یا ضربه.
- ناوبری با back سیستم و predictive back.

### ۴.۲ نقشه‌ی صفحه‌ها
| شناسه | صفحه | دسترسی از |
|---|---|---|
| S01–S03 | خوش‌آمد، مجوز صوت، مجوز نوتیفیکیشن | اولین اجرا |
| S04–S07 | کلید API (فقط Advanced)، شماره، کد، رمز دومرحله‌ای | Settings › Telegram |
| S08 | انتخاب چت‌ها و کانال‌ها | بعد از ورود تلگرام |
| — | Home | تب ۱ |
| S09 | Library (Songs، Albums، Artists، Folders، Playlists) | تب ۲ |
| — | Folders (لیست پوشه‌ها + گروه Telegram) | تب ۳ |
| S13 | Search | دکمه‌ی گرد |
| S10 / S11 / S12 | آلبوم / هنرمند / آهنگ‌های چت | از لیست‌ها |
| — | پوشه (آهنگ‌های یک پوشه) | Folders، Go to folder |
| — | پلی‌لیست / smart playlist | Library › Playlists |
| S14 | Now Playing | مینی‌پلیر |
| S16 | Lyrics | Now Playing |
| S15 | Queue | Now Playing |
| S25 | Context sheet آهنگ | long-press / «…» |
| S21 | Settings و زیرصفحه‌ها | چرخ‌دنده |
| — | Hidden items | Settings › Music folders، Library › Folders |
| S18 | بازبینی تکراری‌ها | (بعداً) |
| S19 | Theme | Settings › Appearance |
| S22 | About | Settings |

---

## ۵. مشخصات صفحه‌به‌صفحه

### ۵.۱ اولین اجرا و Onboarding
1. **خوش‌آمد** با نام Nava و یک جمله: «موسیقی گوشی و تلگرامت، یک‌جا».
2. **مجوز صوت:** `READ_MEDIA_AUDIO` (API 33+) یا `READ_EXTERNAL_STORAGE` (≤32). `MANAGE_EXTERNAL_STORAGE` هرگز. رد مجوز → صفحه‌ی توضیح + دکمه‌ی تلاش مجدد/تنظیمات سیستم.
3. **مجوز نوتیفیکیشن** (API 33+) برای کنترل پخش.
4. اسکن اول در پس‌زمینه (هرگز روی main thread)، با نوار پیشرفت «Scanning x / y».
5. پیشنهاد اختیاری اتصال تلگرام (رد کردن، کتابخانه‌ی لوکال را کاملاً قابل‌استفاده نگه می‌دارد).
6. تم پیش‌فرض: **تیره** با پالت Nava (سبز `#1DB954`، پس‌زمینه‌ی تقریباً مشکی).

**معیار پذیرش:** اولین اجرا با کتابخانه‌ی واقعی بدون ANR و کرش؛ بازکردن مجدد اپ «در حال بارگذاری» نمی‌ماند (باگ گزارش‌شده در 0.3.0، رفع‌شده در 0.4.0).

### ۵.۲ ورود به تلگرام
- با کلیدهای داخلی build، فرم `api_id`/`api_hash` **هرگز** نمایش داده نمی‌شود (حتی لحظه‌ای)؛ اولین فریم «در حال اتصال» و بعد **شماره تلفن** (باگ 0.6.1، رفع در 0.7.0).
- مراحل: شماره → کد ورود → رمز 2FA (اگر لازم). خطاها (کد اشتباه، FLOOD_WAIT) روی همان مرحله با متن فارسی/انگلیسی؛ در FLOOD_WAIT دکمه تا پایان شمارش معکوس غیرفعال.
- `authorizationStateWaitRegistration` = خطا (ثبت‌نام داخل اپ نداریم).
- **ورود با QR** (تصمیم ۱۷ نوامبر، هدف 0.8.0): در صفحه‌ی شماره، گزینه‌ی «ورود با کد QR» → TDLib `requestQrCodeAuthentication` → در `authorizationStateWaitOtherDeviceConfirmation` لینک `tg://login?token=…` به‌صورت QR نمایش داده می‌شود و با تمدید توکن خودکار به‌روز می‌شود؛ کاربر با Telegram روی گوشی/دسکتاپ دیگر (Settings › Devices › Link Desktop Device) اسکن می‌کند؛ سپس در صورت نیاز رمز 2FA. بازگشت به ورود با شماره همیشه ممکن است.
- **Advanced:** Settings › Telegram › «کلید API سفارشی»؛ کلید ذخیره‌شده بر کلید داخلی مقدم است؛ پاک‌کردن = بازگشت به داخلی.
- **انتخاب منابع:** لیست چت‌ها و کانال‌ها (اصلی + آرشیو، تا ۱۰٬۰۰۰، فیلتر با عنوان، loading/error با retry)، با toggle برای هر کدام.
- **Logout:** خروج TDLib، حذف پوشه‌ی TDLib، حذف ردیف‌ها و علاقه‌مندی‌های تلگرام و cursorهای sync. فایل‌های لوکال دست نمی‌خورند. نصب تازه‌ای که هرگز وارد نشده پاک‌سازی نمی‌شود.
- کتابخانه‌ی native TDLib فقط یک‌بار و فقط پس از اولین استفاده یا وجود session بارگذاری می‌شود.

### ۵.۳ Home
- سلام بر اساس زمان روز (صبح ۰۵–۱۱، ظهر ۱۲–۱۶، عصر ۱۷–۲۱، شب).
- **قفسه‌ها به ترتیب** (قفسه‌ی خالی نمایش داده نمی‌شود):
  1. **Pinned folders** (0.8.0): ردیف پوشه‌های پین‌شده — **همیشه اولین قفسه** (تصمیم ۱۷ نوامبر).
  2. **Jump back in:** تا ۶ آلبوم/پلی‌لیست اخیر در شبکه‌ی دوستونی هم‌عرض؛ کاشی فرد آخر کل ردیف را می‌گیرد.
  3. **Recently played** (۱۲)، 4. **Most played** (۳۰ روز اخیر؛ اگر خالی، کل زمان)، 5. **Recently added** (۱۲)، 6. **Favorites** (۱۲)، 7. **Your playlists**، 8. **Made for you:** تا ۴ میکس روزانه بر اساس هنرمندان برتر (روی دستگاه).
- **بدون تکرار به‌صورت پیش‌فرض:** در Recently/Most played یک آهنگ فقط یک‌بار می‌آید، حتی اگر Hide duplicates خاموش باشد؛ Most played تعداد پخش ادغام‌شده را جمع می‌زند و قفسه دوباره تا سقف پر می‌شود.
- کتابخانه‌ی خالی: یک empty state با «اسکن این گوشی» و «اتصال تلگرام».
- بارگذاری اول: skeleton، نه spinner.
- ضربه روی آهنگ = پخش آن قفسه؛ long-press = context sheet.

### ۵.۴ Search
- نوار پرشده‌ی گرد؛ دکمه‌ی پاک‌کردن.
- **کوئری خالی:** جستجوهای اخیر (تا ۱۰، حذف تکی و پاک‌کردن همه) + کاشی‌های بزرگ Browse: Artists، Albums، Folders، Telegram، Playlists (Genres وقتی داده‌ی ژانر باشد).
- **حین تایپ:** گروه‌های Songs، Artists، Albums؛ تطبیق بدون حساسیت به «ي/ی» و «ك/ک» و اعراب؛ تطابق پیشوندی بالاتر؛ نتایج Songs با Paging 3 و بدون سقف ۱۰۰.
- آیتم‌های مخفی در جستجو نمی‌آیند.
- بعداً: جستجوی زنده در تلگرام (`searchMessages`) و inline botها (از upstream) — بک‌لاگ.

### ۵.۵ Library
- **کاشی بزرگ گرادیانی «Liked Songs / پسندیده‌ها»** بالای صفحه (0.8.0).
- **لیست با آیکون** (0.8.0): Playlists، Artists، Albums، Songs، Folders، Telegram، Recently played (و Pinned folders بالای همه).
- تب‌های فعلی (0.7.0): Songs، Albums، Artists، Folders، Playlists.
- **مرتب‌سازی Songs:** عنوان، هنرمند، آلبوم، تاریخ افزودن، مدت، نام فایل (طبیعی: 2 قبل از 10)، **Folder** (مسیر پوشه سپس نام فایل با سرتیتر گروه)، صعودی/نزولی؛ ذخیره در DataStore. در 0.8.0 در یک **منوی شیشه‌ای** با تیک رنگی، به‌علاوه‌ی «تعداد پخش» و «آخرین پخش».
- تغییر sort یا فیلتر → لیست به بالا برمی‌گردد؛ بازگشت به صفحه → موقعیت اسکرول حفظ می‌شود.
- **چیپ Telegram** در Songs برای فیلتر آهنگ‌های تلگرام (شامل دانلودشده‌ها).
- Play all و Shuffle روی کل نتیجه (نه فقط ردیف‌های لودشده).
- Paging 3 برای Songs/Albums/Artists.
- برچسب منبع روی ردیف‌ها: گوشی / Telegram / Telegram (downloaded).

### ۵.۶ Folders
- لیست پوشه‌هایی که آهنگ دارند و طبق قوانین Include/Exclude مجازند (Exclude مقدم است؛ Include خالی = همه).
- **ردیف:** کلاژ ۲×۲ از حداکثر ۴ کاور متمایز (یا یک کاور، یا placeholder)، نام پوشه، مسیر والد کوتاه‌شده، تعداد آهنگ.
- **Sort:** نام A–Z (پیش‌فرض)، Z–A، تعداد آهنگ، تازه‌ترین؛ locale-aware؛ ذخیره‌شده.
- **Telegram در بالای لیست پین است:** گروه‌بندی بر اساس عنوان چت/کانال (وقتی پیام شناخته‌شده است)، وگرنه بر اساس پوشه‌ی دانلود (Telegram Audio، Documents، Files، Music، Download/Telegram). هر گروه: تعداد، Play، Shuffle.
- **صفحه‌ی پوشه:** آهنگ‌ها به ترتیب نام فایل (طبیعی)، دکمه‌های Play و Shuffle، اکشن‌های معمول ردیف.
- **Hide:** روی ردیف پوشه (long-press/overflow) و صفحه‌ی پوشه؛ روی ردیف آهنگ.
- **Pin** (0.8.0): پین پوشه به‌عنوان پلی‌لیست؛ «افزودن به صفحه‌ی اصلی گوشی».
- دکمه‌ی Hidden items در نوار بالا کنار sort.

### ۵.۷ صفحه‌ی آلبوم، هنرمند، پلی‌لیست، چت
- هدر با کاور بزرگ و **گرادیان رنگ کاور** که در پس‌زمینه محو می‌شود (adaptive theming، 0.8.0 با تاری قابل تنظیم).
- دکمه‌های Play (گرد بزرگ) و Shuffle؛ overflow.
- آلبوم: ترتیب disc/track از تگ (یا ترتیب پیام در تلگرام). هنرمند: آهنگ‌ها از همه‌ی پوشه‌ها و چت‌ها، با ادغام نام نرمال‌شده.
- پلی‌لیست کاربر: تغییر نام، حذف (با تأیید؛ فایل‌ها حذف نمی‌شوند)، Reorder با drag (اسکرول خودکار نزدیک لبه)، حذف ردیف، Move up/down برای TalkBack.
- Smart playlistها: قابل تغییر نام/حذف/جابه‌جایی نیستند؛ empty state توضیح می‌دهد چطور پر می‌شوند.
- Empty / loading / error state یکسان (آیکون، عنوان، توضیح کوتاه، retry).

### ۵.۸ Mini player
- کپسول شیشه‌ای شناور بالای نوار، رنگ سطح ترکیب‌شده با رنگ کاور (vibrant → dominant → muted)، خط پیشرفت نازک.
- کشیدن افقی = آهنگ بعدی/قبلی (جهت مطابق RTL/LTR) با haptic؛ کشیدن به بالا یا ضربه = Now Playing (کاور shared element).
- در صف خالی پنهان است.

### ۵.۹ Now Playing (0.8.0: شیت تمام‌صفحه به سبک Octave)
- دستگیره‌ی کشیدن بالای شیت؛ کشیدن به پایین = بستن.
- کاور بزرگ با گوشه‌های گرد؛ پس‌زمینه‌ی گرادیان/تار از کاور؛ کشیدن کاور به چپ/راست = تغییر آهنگ.
- عنوان، هنرمند (لینک به هنرمند)، قلب (Favorite).
- نوار پیشرفت باریک با زمان سپری‌شده و باقی‌مانده.
- کنترل‌ها: قبلی، پخش/توقف (انیمیشن scale)، بعدی؛ shuffle و repeat.
- **سه دکمه‌ی پایین:** Lyrics، خروجی صدا (Output switcher سیستم)، Queue.
- منوی «…»: Sleep timer، Go to album، Go to artist، **Go to folder** (0.8.0)، Add to playlist، Share، سرعت/pitch.
- Sleep timer chip با شمارش معکوس، +۵ دقیقه، لغو.
- haptic روی کنترل‌ها مطابق تنظیم سیستم؛ با Reduce Motion یا animator scale = 0 انیمیشن‌ها حذف.
- معیار: کنتراست WCAG AA روی هر گرادیان؛ font scale 200% بدون بریدگی؛ کنترل‌ها حداقل 48dp.

### ۵.۱۰ Lyrics
- منابع (آفلاین): فایل `.lrc`/`.LRC` هم‌نام کنار آهنگ (اولویت)، سپس تگ داخلی (ID3 SYLT/USLT، Vorbis `LYRICS`/`UNSYNCEDLYRICS`، MP4 `©lyr`).
- **نمای سبک Apple Music** (0.8.0): خط فعلی بزرگ، سفید و پررنگ؛ بقیه‌ی خط‌ها تار و کم‌رنگ؛ اسکرول نرم خودکار؛ ضربه روی خط = seek.
- لیریکس ساده (unsynced) فقط اسکرول می‌شود.
- آهنگ‌های تلگرام بدون فایل محلی در حالت «فقط آفلاین» empty state هستند. در حالت آنلاین همان درخواست LRCLIB با عنوان، هنرمند، آلبوم و مدت انجام می‌شود.
- **منبع لیریکس قابل انتخاب در Settings** (تصمیم ۱۷ نوامبر، 0.8.0): «فقط آفلاین» (**پیش‌فرض**) یا «آفلاین + آنلاین از LRCLIB». در حالت آنلاین فقط وقتی منبع آفلاین نبود، با عنوان/هنرمند/آلبوم/مدت از `lrclib.net` درخواست می‌شود (بدون حساب، بدون ارسال فایل)، نتیجه روی دستگاه cache می‌شود، و خطای شبکه بی‌صدا به empty state می‌رسد. خاموش‌کردن = هیچ درخواست شبکه‌ای.

### ۵.۱۱ Queue (0.8.0)
- **چهار دکمه‌ی کپسولی:** Shuffle، Repeat (off/all/one)، Autoplay (ادامه با next-up rule)، Stop at end of queue.
- بخش «**Continuing from X**» (نام context) با دکمه‌های **Save** (ذخیره به‌عنوان پلی‌لیست) و **Clear**.
- بخش «Next in queue» (user-queue zone) جدا از ادامه‌ی context.
- کشیدن ردیف = حذف؛ نگه‌داشتن دستگیره = جابه‌جایی؛ منوی ردیف: Play next، Add to playlist، Favorite، Remove، Move up/down.
- دکمه‌ی شناور «Jump to now playing».

### ۵.۱۲ Context sheet آهنگ (0.8.0: شیت پایین‌صفحه)
- هدر: کاور، عنوان، هنرمند؛ پس‌زمینه‌ی تار از کاور.
- گزینه‌ها: **Play next**، **Add to queue**، **Add to playlist**، Favorite، **Go to album**، **Go to artist**، **Go to folder**، **Hide from library**، **Share** (فایل لوکال)، اطلاعات فایل (پیشنهاد: فرمت، bitrate، مسیر، منبع).

### ۵.۱۳ Settings
دسته‌ها (کارت‌های گرد با آیکون رنگی؛ 0.8.0: جستجو بالای Settings):

| بخش | گزینه | پیش‌فرض |
|---|---|---|
| **Playback** | Next-up rule: Same list / Same folder / Same album / File name / Whole library | Same list |
| | Pause when headphones unplugged (اعمال زنده) | روشن |
| | Resume last queue (بازیابی متوقف) | روشن |
| | Gapless | روشن (خودکار وقتی crossfade خاموش) |
| | Crossfade: Off یا ۱–۱۲ ثانیه (equal-power؛ آهنگ‌های هم‌آلبوم fade نمی‌شوند) | Off |
| | ReplayGain: Off / Track / Album | Off |
| | Preamp −۶ تا +۶ dB | 0 dB |
| | Prevent clipping | روشن |
| | Normalize untagged tracks (هدف −18 LUFS) | روشن (فقط وقتی ReplayGain روشن) |
| | Equalizer (presetها و باندهای دستگاه) | خاموش |
| | Skip silence | خاموش |
| | Speed / Pitch: 0.5× تا 2× | 1× |
| | Sleep timer: آخرین مدت و fade ذخیره می‌شود | — |
| | Row swipe actions (0.8.0): راست = Like، چپ = Add to queue، قابل تغییر | Like / Queue |
| **Library & folders** | Hide duplicates | **روشن** |
| | Minimum duration: Off / 10 / 30 / 60 s | 30 s |
| | Music folders: هر پوشه Default / Included / Excluded، جستجو، چیپ‌های All/Included/Excluded با شمارش، Add folder (SAF) | Include و Exclude خالی |
| | Find music downloaded by Telegram (SAF با مسیر اولیه‌ی پوشه‌ی تلگرام) | — |
| | Hidden items (ردیف با شمارش: «۲ مورد مخفی» / «چیزی مخفی نیست») | — |
| **Appearance / Theme** | Theme mode: System / Light / Dark / AMOLED black | **Dark** |
| | Palette (Nava، Ink، …) و Accent | Nava، سبز `#1DB954` |
| | Device colors (Material You، Android 12+) | خاموش |
| | Colors from artwork (adaptive theming) + شدت | روشن |
| | Glass/blur intensity (0.8.0) | متوسط (پیشنهاد) |
| | Corner radius (0.8.0) | متوسط (پیشنهاد) |
| | Reduce motion (0.8.0) | پیروی از سیستم |
| **Telegram** | ورود/خروج، منابع چت، Advanced: کلید API سفارشی | — |
| **Privacy** | Send crash reports (فقط gms) | **خاموش** |
| | Clear search history / Clear play history (با تأیید) | — |
| **About** | نسخه، GPL-3.0-or-later، credit grammusic-ios و @Haskeptic، لینک سورس، لایسنس‌های متن‌باز، سیاست حریم خصوصی | — |

قواعد UI: کل ردیف سوییچ را تغییر می‌دهد (نه فقط خود سوییچ)؛ هر ردیف یک خط توضیح کوتاه؛ هر مقدار در DataStore ذخیره و پس از kill پروسه باقی می‌ماند.

### ۵.۱۴ Hidden items
- صفحه‌ی مستقل «Hidden items»؛ هر پوشه/آهنگ مخفی با دکمه‌ی Unhide؛ «Unhide all» با تأیید؛ empty state «چیزی مخفی نیست».
- دسترسی از Settings › Music folders و Library › Folders.

### ۵.۱۵ Themes (0.8.0)
- حالت‌ها: System / Light / Dark / AMOLED.
- رنگ: پالت‌های آماده + Accent + Material You (Android 12+).
- رنگ تطبیقی از کاور روشن/خاموش و شدت آن؛ گردی گوشه‌ها؛ شدت شیشه/تاری.
- تغییرات **فوری** روی کل اپ (و ویجت/نوتیفیکیشن تا جای ممکن)؛ ذخیره در DataStore؛ RTL حفظ.
- همه‌ی ترکیب‌های داخلی WCAG AA (تست `ContrastTest`).

### ۵.۱۶ ویجت و Android Auto
- **ویجت Now Playing** (Glance): ۲×۱ قابل تغییر اندازه؛ عنوان، هنرمند، کاور، قبلی/پخش/بعدی؛ ضربه = Now Playing.
- **Android Auto:** درخت مرور Home (Recently/Most played/Recently added)، Playlists، Albums، Artists، Songs، Favorites؛ جستجوی صوتی؛ آهنگ‌های مخفی حذف؛ عنوان واقعی آهنگ (نه شناسه‌ی داخلی).
- **میان‌برهای صفحه‌ی اصلی** (0.8.0): پوشه یا پلی‌لیست با pinned shortcut؛ dynamic shortcuts برای پوشه‌های پین‌شده‌ی برتر.

---

## ۶. نیازمندی‌های عملکردی و معیار پذیرش

| شناسه | قابلیت | معیار پذیرش | نسخه |
|---|---|---|---|
| FR-01 | اسکن MediaStore افزایشی | بدون ANR؛ فایل بدون تغییر دوباره hash نمی‌شود؛ generation ثابت (Android 11+) اسکن را رد می‌کند؛ ۱۰k آهنگ: اسکن اول < ۶۰ ثانیه، افزایشی < ۳ ثانیه | 0.4 |
| FR-02 | Include/Exclude پوشه و حداقل مدت | فایل پوشه‌ی Exclude یا کوتاه‌تر از حد، از ایندکس حذف ولی روی دیسک باقی | 0.5 |
| FR-03 | Dedup L1–L3 + Hide duplicates | دو نسخه‌ی یکسان لوکال یا لوکال/تلگرام → یک ردیف وقتی روشن؛ دو ردیف وقتی خاموش | 0.2/0.7 |
| FR-04 | استفاده‌ی مجدد از دانلودهای تلگرام | فایل موجود در پوشه‌ی تلگرام لینک می‌شود و بدون `downloadFile` پخش می‌شود؛ برچسب Telegram (downloaded) | 0.6 |
| FR-05 | Sync تلگرام | از cursor ادامه؛ حداکثر ۲ چت هم‌زمان؛ FLOOD_WAIT رعایت؛ uncheck چت → حذف نسخه‌هایش | 0.4 |
| FR-06 | استریم تلگرام | خواندن فقط وقتی prefix دانلودشده offset را پوشش دهد؛ timeout ۸ ثانیه → خطای قابل retry؛ بستن پخش دانلود را لغو کند | 0.4 |
| FR-07 | صف و context | Play next جلوی user zone؛ Add to queue انتهای آن؛ sort صف کاربر را جابه‌جا نکند | 0.4/0.5 |
| FR-08 | Resume | تا ۵٬۰۰۰ آیتم، index و موقعیت هر ۵ ثانیه و هنگام pause؛ بازیابی متوقف | 0.4 |
| FR-09 | Favorites روی خوشه | قلب یک نسخه همه‌ی خوشه را علامت بزند؛ logout تلگرام فقط علاقه‌مندی‌های تلگرام را پاک کند | 0.4 |
| FR-10 | Play count | یک‌بار در هر بار پخش پس از min(30s، نصف مدت) | 0.4 |
| FR-11 | M3U/M3U8 | import گزارش خطوط بی‌تطابق؛ هیچ track جعلی؛ export با `#EXTINF` | 0.4 |
| FR-12 | Sleep timer | presetها ۵…۹۰، سفارشی ۱–۳۶۰، پایان آهنگ؛ fade ۳۰ ثانیه؛ بعد از kill پروسه باقی | 0.5 |
| FR-13 | Lyrics آفلاین | sidecar بر embedded مقدم؛ synced با ضربه seek | 0.6 |
| FR-14 | Folders tab | فقط پوشه‌های مجاز؛ sort ذخیره؛ آهنگ‌ها به ترتیب طبیعی نام فایل | 0.7 |
| FR-15 | Hide پوشه/آهنگ | از Songs، Albums، Artists، Folders، Search، Home، smart playlists، Play/Shuffle و Android Auto حذف؛ پلی‌لیست ردیف را نگه دارد ولی در صف نیاورد | 0.7 |
| FR-16 | گروه‌بندی تلگرام | گروه بر اساس چت/کانال یا پوشه‌ی دانلود؛ Play/Shuffle هر گروه | 0.7 |
| FR-17 | Go to folder | از context sheet و منوی Now Playing؛ پوشه باز، روی آهنگ اسکرول و هایلایت | 0.8 |
| FR-18 | Jump to now playing | دکمه‌ی شناور فقط وقتی آهنگ در حال پخش خارج از دید است؛ ضربه = اسکرول به آن؛ در پوشه، Songs، آلبوم، پلی‌لیست، تلگرام، صف | 0.8 |
| FR-19 | Pin folder | پوشه‌ی پین‌شده بالای Library و قفسه‌ی Home؛ با تغییر محتوا به‌روز؛ قابل مرتب‌سازی و unpin | 0.8 |
| FR-20 | Home-screen shortcut | `requestPinShortcut` برای پوشه/پلی‌لیست؛ باز کردن میان‌بر = باز و پخش؛ در لانچر بدون پشتیبانی، پیام مناسب | 0.8 |
| FR-21 | تم‌ها | تغییر فوری، ذخیره، AA کنتراست | 0.3/0.8 |
| FR-22 | Adaptive theming | گرادیان از کاور در آلبوم/پلی‌لیست/هنرمند/Now Playing؛ toggle و شدت تاری؛ بدون کاور = سطح تم | 0.8 |
| FR-23 | Row swipe | راست = Like، چپ = Add to queue؛ قابل تغییر/خاموش در Settings؛ اکشن جایگزین برای TalkBack | 0.8 |
| FR-24 | Settings search | جستجوی عنوان هر گزینه و پرش به آن | 0.8 |
| FR-25 | Crash reports | gms: پیش‌فرض خاموش؛ foss: سوییچ پنهان | 0.4 |

---

## ۷. رفتار موتور پخش
- **Media3**: `MediaLibraryService` + `MediaSession`؛ پخش پس‌زمینه، نوتیفیکیشن مدیا، lock screen، هدست/بلوتوث، Android Auto، ویجت — همه یک player.
- **Metadata:** هر MediaItem عنوان، هنرمند، آلبوم، مدت و artworkUri دارد؛ هرگز شناسه‌ی داخلی به‌جای عنوان (باگ 0.6.1).
- **Queue:** context + user zone؛ shuffle فقط ادامه‌ی context را به هم می‌ریزد؛ repeat off/all/one؛ حذف آهنگ جاری = شروع بعدی؛ حذف آخرین = توقف و پنهان‌شدن مینی‌پلیر.
- **Next-up rule** وقتی صف و context تمام شد: Same list، Same folder (برای تلگرام: چت منبع)، Same album، File name، Whole library.
- **Stop at end of queue** (0.8.0): پس از آخرین آیتم، autoplay اجرا نشود.
- **Gapless:** یک playlist در ExoPlayer؛ آیتم بعدی از قبل `setNext`.
- **Crossfade:** ramp حجم equal-power روی همان player (cos/sin)؛ آهنگ‌های با عنوان آلبوم یکسان fade نمی‌شوند؛ اولین آیتم fade-in ندارد.
- **ReplayGain و Loudness:** gain = `10^(dB/20)`، هرگز بیش از 1؛ برای فایل بدون تگ اندازه‌گیری BS.1770 در اولین پخش و اعمال در پخش‌های بعدی.
- **Audio focus:** رعایت focus سیستم (توقف در تماس، کم‌کردن صدا در اعلان‌ها) و pause هنگام جدا شدن هدفون.
- **Speed/pitch، skip silence، EQ** (`audiofx.Equalizer` روی session).
- **Sleep timer** در سرویس پخش.
- **خطا:** آهنگ خراب یا timeout تلگرام → retry/skip، بدون هنگ.
- **Output switcher** (0.8.0): دکمه‌ی خروجی صدا در Now Playing (پنل خروجی مدیای سیستم).

---

## ۸. ایندکس کتابخانه و قواعد Dedup
- **منابع:** MediaStore (`IS_MUSIC` یا هر `audio/*` زیر `Android/media/<package>/Telegram/...`)، پوشه‌های SAF، پیام‌های صوتی و سندهای audio-mime تلگرام.
- **تگ‌ها:** عنوان، هنرمند، آلبوم، track/disc، سال، ReplayGain، lyrics، کاور embedded.
- **کاور:** embedded → album-art URI → placeholder.
- **نرمال‌سازی متن:** NFKD، یکسان‌سازی «ي/ی»، «ك/ک»، حذف `feat.`، `(Remastered)` و …
- **سطوح تکراری:**

| سطح | کلید | اقدام |
|---|---|---|
| L1 | همان `remoteUniqueId` تلگرام یا لینک فایل محلی | خودکار |
| L2 | حجم یکسان + hash سریع (۶۴KB) | خودکار |
| L3 | عنوان+هنرمند نرمال یکسان و اختلاف مدت ≤ ۲ ثانیه | خودکار |
| L4 | شباهت fuzzy | بعداً، فقط پیشنهاد |
| L5 | Chromaprint محلی | بعد از 1.0 |

- **Preferred copy:** لوکال/دانلودشده > lossless > bitrate بالاتر > تگ کامل‌تر.
- **تطبیق فایل تلگرام با فایل محلی:** فقط با **حجم یکسان**؛ قوانین: (a) نام فایل نرمال یکسان → قوی؛ (b) مدت ±۲s و عنوان/هنرمند یکسان → قوی؛ (c) تنها کاندید و مدت ±۲s → محتمل؛ (d) چند کاندید → hash سر فایل، وگرنه بدون لینک. پسوندهای ` (1)` و `_1` نادیده گرفته می‌شوند.
- **پوشه‌های شناخته‌شده‌ی تلگرام:** `Android/media/<package>/Telegram/Telegram Audio|Documents|Files|Music`، `Telegram/...`، `Download/Telegram`، `Download/Nekogram`، `Download/Telegram X`؛ پکیج‌های رسمی و forkها (Telegram، Web، Beta، Plus، Telegram X، Nekogram، NekoX، Nagram، exteraGram).
- **هیچ‌چیز در تلگرام حذف نمی‌شود و هیچ فایلی خودکار حذف نمی‌شود.**

---

## ۹. یکپارچگی با تلگرام (خلاصه‌ی فنی)
- TDLib 1.8.69 (commit `0e88653d`) با Java/JNI (`libtdjni.so`)، build بازتولیدپذیر با `tools/build-tdlib-android.sh` بیرون از ریپو.
- متدها: احراز هویت، `loadChats`/`getChats`، `searchChatMessages` (فیلتر Audio)، `getFile`، `downloadFile` (priority 32)، `cancelDownloadFile`، `getFileDownloadedPrefixSize`.
- URI پخش: `nava-tg://file/<fileId>` از طریق `TdlibDataSource`.
- بدون ارسال پیام، join، report یا block در دامنه‌ی فعلی.
- بعداً (بک‌لاگ از upstream): Profile Music، جستجوی سراسری تلگرام، inline music botها، مدیر دانلود آفلاین صریح، چند حساب، voice notes.

---

## ۱۰. نمای کلی مدل داده
| موجودیت | توضیح |
|---|---|
| `local_audio` | فایل لوکال: id، مسیر نسبی، حجم، mtime، hash، تگ‌ها، ReplayGain، `source_kind` (local / telegram_downloaded) |
| `telegram_audio` | پیام صوتی: chatId، messageId، fileId، remoteUniqueId، حجم، مدت، عنوان، `local_copy_id` |
| clusters | گروه تکراری‌ها و preferred copy |
| playlists / playlist_items | پلی‌لیست کاربر با position |
| favorites | روی خوشه |
| play_stats / history | تعداد پخش، آخرین پخش، رویدادها (فقط روی دستگاه) |
| hidden_items | پوشه یا آهنگ مخفی |
| queue_snapshot | صف برای resume |
| pinned_folders (0.8.0) | مسیر، ترتیب، تاریخ پین |
| DataStore | همه‌ی تنظیمات، sortها، تم، چت‌های انتخاب‌شده و cursorها |
| فایل‌ها در noBackupFilesDir | `loudness.txt`، `sleep-timer.txt`، session TDLib، کلیدهای رمزشده |

Room KMP با migration صریح برای هر نسخه‌ی schema و تست migration.

---

## ۱۱. نیازمندی‌های غیرعملکردی
| حوزه | هدف |
|---|---|
| Cold start | < ۱.۵ ثانیه روی گوشی میان‌رده arm64 (release، با baseline profile) |
| اسکن | ۱۰k آهنگ: اول < ۶۰s، افزایشی < ۳s |
| روان بودن | بدون ANR و بدون تخلف StrictMode در مسیرهای اصلی؛ لیست‌ها با Paging و stable key |
| پایداری | crash-free ≥ ۹۹.۵٪ (داده‌ی opt-in gms) |
| دسترس‌پذیری | برچسب TalkBack برای هر کنترل؛ کنترل ≥ 48dp؛ font scale تا 200%؛ اکشن جایگزین برای drag و swipe |
| کنتراست | WCAG AA برای همه‌ی تم‌های داخلی |
| زبان | فارسی و انگلیسی کامل (`StringParityTest`)؛ RTL صحیح؛ فونت مناسب فارسی؛ متن طبیعی |
| آفلاین | همه‌چیز جز تلگرامِ دانلودنشده بدون اینترنت کار می‌کند |
| باتری | بدون کار پس‌زمینه‌ی دوره‌ای غیرضروری؛ observer با debounce؛ دانلود فقط برای پخش |
| Motion | با Reduce Motion / animator scale 0، انیمیشن‌های غیرضروری حذف |
| حجم | APK arm64 sideload؛ AAB با همه‌ی ABIها برای Play |

---

## ۱۲. Flavorها و انتشار
| | foss | gms |
|---|---|---|
| Firebase / Play Services | ندارد (کنترل خودکار) | فقط Crashlytics، opt-in |
| کانال | GitHub Releases (بعداً شاید F-Droid) | **GitHub Releases** (فعلاً؛ Google Play برنامه‌ریزی نشده) |
| TDLib | از سورس build می‌شود | همان |

- امضا با upload key در `~/.nava-keys/`؛ AAB برای Play App Signing.
- versionCode در هر انتشار +۱ (0.7.0 = 8، 0.8.0 = 9).
- انتشار در GitHub Releases با تأیید صاحب پروژه (برای 0.8.0 تأیید شد، ۱۷ نوامبر)؛ هیچ انتشار در استور بدون تأیید.
- متن استور فارسی/انگلیسی آماده است؛ آیکون ۵۱۲، feature graphic و اسکرین‌شات‌ها هنوز نیست.

---

## ۱۳. وضعیت قابلیت‌ها بر اساس نسخه
| نسخه | محتوا | وضعیت |
|---|---|---|
| 0.1.0 | Room، اسکنر MediaStore، صف، سرویس Media3، Library پایه، Now Playing، فارسی/RTL، flavorها | ✅ |
| 0.2.0 | کاور، جستجو با folding فارسی، Dedup L1–L3، Hide duplicates، R8 و امضا | ✅ |
| 0.3.0 | موتور تم، AMOLED، پالت، Accent، Material You، رنگ از کاور | ✅ |
| 0.4.0 | رفع ANR اولین اجرا، اسکن افزایشی، Crashlytics opt-in، تلگرام (TDLib)، queue context، next-up، sort، resume، پلی‌لیست‌ها، Favorites، smart playlists، M3U | ✅ |
| 0.5.0 | Sleep timer، Home، Paging، crossfade، ReplayGain، تنظیمات صدا، UI premium Now Playing، drag/swipe در صف | ✅ |
| 0.6.0/0.6.1 | کلید داخلی تلگرام، استفاده‌ی مجدد از دانلودهای تلگرام، Android Auto، ویجت، lyrics آفلاین، loudness، TalkBack، baseline profile | ✅ |
| 0.7.0 | Settings دسته‌ای، Music folders، Home/Search بازطراحی، تب Folders، Hide پوشه/آهنگ، گروه تلگرام، رفع ۶ باگ smoke test | ✅ (۴۲۴ تست سبز) |
| Unreleased | نوار شیشه‌ای + دکمه‌ی Search، مینی‌پلیر شیشه‌ای، Hide duplicates پیش‌فرض روشن، ردیف کامل سوییچ، بازگشت به بالا با sort، صفحه‌ی Hidden items | ✅ روی master |
| **0.8.0** | بازطراحی Octave (adaptive theming، Now Playing شیت، lyrics Apple-style، صف جدید، Library جدید، context sheet، swipe، Settings کارتی + جستجو)، Go to folder، Jump to now playing، Pin folder، Home-screen shortcut، Theme section | 🟡 برنامه‌ریزی |
| 0.9.0 | Hardening: TalkBack و RTL روی دستگاه، baseline profile واقعی، asset استور، F-Droid | بعدی |
| 1.0.0 | معیارهای «sellable» (بخش ۱۱)؛ تمرکز بر درست‌کار کردن همه‌ی قابلیت‌های فعلی؛ انتشار از GitHub | بعداً |

### بک‌لاگ به سمت 1.0 و بعد از آن
- **Nava Wrapped** (آمار شنیدن به سبک استوری، فقط روی دستگاه) — **بعد از 1.0** (تصمیم ۱۷ نوامبر).
- صفحه‌ی بازبینی تکراری‌ها و قوانین ترجیح قابل تنظیم، L4.
- اسکن واقعی درخت SAF.
- ژانر و سال، Album artists.
- Smart playlist قاعده‌محور سفارشی.
- ویرایشگر تگ (فایل لوکال).
- جستجوی سراسری تلگرام، Profile Music، مدیر دانلود آفلاین، چند حساب (از upstream).
- Share card / Instagram Story؛ Backup/Restore؛ A-B repeat؛ Quick Settings tile.
- زبان‌های عربی/روسی/اسپانیایی — **فعلاً نه** (تصمیم ۱۷ نوامبر: تمرکز روی درست‌کار کردن قابلیت‌های فعلی؛ فقط فارسی و انگلیسی).
- (پیشنهاد) قفل بیومتریک، Chromecast، Wear OS، نسخه‌ی iOS با ماژول‌های KMP.

---

## ۱۴. خارج از دامنه (فعلاً)
- هر نوع استریم آنلاین، رادیو، صفحه‌ی New، ویترین Apple Music، Last.fm، Deezer، ورود Discord.
- iTunes artwork آنلاین. (LRCLIB فقط به‌صورت اختیاری برای لیریکس مجاز است؛ بخش ۵.۱۰.)
- ارسال پیام، join، report و block در تلگرام؛ صفحه‌ی legacy پیام‌رسانی upstream.
- AI playlist.
- حذف خودکار فایل‌ها؛ `MANAGE_EXTERNAL_STORAGE`.
- Analytics.

---

## ۱۵. تصمیم‌های صاحب محصول (۱۷ نوامبر ۲۰۲۶)
1. **مدل درآمد:** فعلاً رایگان.
2. **انتشار:** فعلاً فقط GitHub (Releases)؛ Google Play برنامه‌ریزی نشده.
3. **دکمه‌ی Search:** دکمه‌ی گرد جدا کنار نوار شیشه‌ای می‌ماند (تب چهارم نمی‌شود).
4. **رنگ اصلی:** سبز `#1DB954` فعلاً می‌ماند.
5. **Pinned folders:** همیشه اولین قفسه‌ی Home.
6. **لیریکس:** هر دو حالت در Settings قابل انتخاب: فقط آفلاین (پیش‌فرض) یا آفلاین + LRCLIB آنلاین.
7. **ورود با QR در تلگرام:** اضافه شود (0.8.0).
8. **Nava Wrapped:** بعد از 1.0.
9. **حداقل اندروید:** minSdk 26 (Android 8) می‌ماند.
10. **زبان‌ها:** زبان جدید فعلاً نه؛ اولویت درست کار کردن همه‌ی قابلیت‌های فعلی.
11. **برنچ قدیمی `feat/m4-telegram`:** فعلاً نگه داشته می‌شود (حذف نمی‌شود).

باز مانده: پیش‌فرض‌های پیشنهادی 0.8.0 (تاری و گردی «متوسط»، Autoplay روشن، Stop at end of queue خاموش) با همین مقادیر اعمال می‌شوند مگر صاحب محصول خلافش را بگوید.
