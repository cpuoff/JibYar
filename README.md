# جیب‌یار (JibYar)

مدیر جیب شخصی فارسی و راست‌به‌چپ با تقویم شمسی، ثبت خودکار تراکنش از روی پیامک‌های بانکی (با بلوک‌های regex قابل‌ساخت)، یادآوری سررسیدها، بودجه و هدف، دنگ و قرض، پشتیبان JSON و قفل ۴ رقمی.

- کاملاً آفلاین (بدون هیچ مجوز اینترنتی)
- Kotlin + Jetpack Compose + Material 3 + Room + WorkManager
- کمینه‌ی اندروید: 7.0 (API 24) — هدف: Android 15 (API 35)

## دانلود آخرین APK

آخرین نسخه‌ی ساخته‌شده توسط GitHub Actions:

- از صفحه‌ی Releases: <https://github.com/cpuoff/JibYar/releases/latest>
- لینک مستقیم فایل: <https://github.com/cpuoff/JibYar/releases/latest/download/JibYar-debug.apk>

پس از دانلود، روی گوشی نصب کن. اگر اندروید ۱۳ به بعد هنگام دادن اجازه‌ی پیامک پیغام «محدود» داد، در تنظیمات ← برنامه‌ها ← جیب‌یار از منوی سه‌نقطه‌ی بالای صفحه «Allow restricted settings» را بزن و دوباره اجازه بده.

## امکانات

- **خانه**: مانده‌ی ماه، درآمد/هزینه/پس‌انداز، بودجه‌ی کل ماه، بنر تراکنش‌های دسته‌بندی‌نشده‌ی پیامکی، دسته‌ها و آخرین ثبت‌ها
- **+ ثبت**: هزینه/درآمد/پس‌انداز، مبلغ با جداکننده‌ی هزارگان و ارقام فارسی، تاریخ شمسی، انتخاب دسته، ساخت دسته‌ی جدید، «ثبت و ساخت میان‌بر»
- **گزارش**: انتخاب ماه، تفکیک دسته‌ای، نمودار ۱۲ ماه سال با Canvas، جستجو در همه‌ی ماه‌ها
- **بلوک‌های پیامک**: ساخت بلوک برای هر بانک، چند شماره‌ی فرستنده (دستی یا از صندوق پیامک)، نمونه‌ی واریز/برداشت، تشخیص خودکار نقش عددها (مبلغ/مانده/تاریخ/ساعت/نادیده)، ساخت خودکار الگوی regex قابل‌ویرایش، آزمایش زنده، شنونده‌ی لحظه‌ای پیامک، اعلان با دسته‌بندی سریع، اسکن ۶۰ روز اخیر صندوق پیامک
- **سررسیدها**: قسط‌ها با تعداد و تاریخ شمسی، یادآوری چند روز قبل (WorkManager + آلارم روزانه ۹ صبح)، «پرداخت شد» با ثبت هم‌زمان هزینه
- **بودجه و هدف**: سقف ماهانه‌ی کل و هر دسته، هدف‌های پس‌انداز
- **دنگ و قرض**: طلب/بدهی با تسویه
- **پشتیبان**: خروجی/اشتراک‌گذاری JSON و بازیابی
- **قفل**: رمز ۴ رقمی با صفحه‌کلید و قفل خودکار
- **راهنما**: آموزش کامل فارسی

## ساخت محلی

نیازمندی‌ها: JDK 17، Android SDK Platform 35، Gradle 8.9 (یا استفاده از wrapper).

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

فایل APK در `app/build/outputs/apk/debug/app-debug.apk` ساخته می‌شود.

## ساختار کد

```
app/src/main/java/com/jibyar/app/
├── MainActivity.kt, JibYarApp.kt
├── core/        JalaliCalendar.kt, PersianText.kt
├── sms/         SmsModels, SmsRegexGenerator, SmsParser, SmsInboxReader, SmsProcessor, SmsReceiver
├── data/        Entities, JibYarDao, AppDatabase, Prefs, BackupData, Seed
├── work/        Notifications, ReminderWorker, ReminderScheduler (Alarm + Boot)
└── ui/          theme/, components/, screens/, AppRoot.kt, MainViewModel.kt
```
