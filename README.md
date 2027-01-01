<p align="center">
  <img src="app/src/main/res/drawable/jibyar_logo.png" width="140" alt="JibYar logo" />
</p>

<h1 align="center">JibYar — جیب‌یار</h1>

<p align="center">
  مدیر جیب شخصی فارسی و آفلاین، با ثبت خودکار تراکنش از پیامک‌های بانکی.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-1.4.0-E07A8E?style=for-the-badge" alt="Version 1.4.0" />
  <img src="https://img.shields.io/badge/platform-Android%207.0%2B%20(API%2024)-6DC296?style=for-the-badge&logo=android&logoColor=white" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Kotlin-100%25-8FA6F2?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-C68FE0?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
</p>

<p align="center">
  <a href="https://github.com/cpuoff/JibYar/releases/latest">
    <img src="https://img.shields.io/github/v/release/cpuoff/JibYar?style=for-the-badge&label=Release&color=D9B26F" alt="Latest release" />
  </a>
  <a href="https://github.com/cpuoff/JibYar/releases/download/latest/JibYar-debug.apk">
    <img src="https://img.shields.io/badge/%E2%AC%87%20Download-JibYar--debug.apk-9E445A?style=for-the-badge" alt="Download APK" />
  </a>
</p>

---

## دانلود و نصب

[دانلود آخرین APK (دیباگ)](https://github.com/cpuoff/JibYar/releases/download/latest/JibYar-debug.apk)

- صفحه‌ی نسخه‌ها: <https://github.com/cpuoff/JibYar/releases/latest>
- اندروید 7.0 (API 24) به بالا، هدف Android 15 (API 35)
- بعد از دانلود، فایل `JibYar-debug.apk` را روی گوشی نصب کنید.

> در اندروید ۱۳ به بالا، اگر هنگام دادن اجازه‌ی پیامک پیغام «محدود» دیدید، به **تنظیمات ← برنامه‌ها ← JibYar** بروید، از منوی سه‌نقطه **Allow restricted settings** را بزنید و دوباره اجازه بدهید.

---

## امکانات

### ثبت خودکار از پیامک بانکی
- برای هر بانک یک بلوک پیامک می‌سازید (فرستنده‌ی عددی یا حروفی). با چسباندن نمونه‌ی واریز و برداشت، برنامه مبلغ، مانده، تاریخ و ساعت را تشخیص می‌دهد و یک الگوی regex قابل ویرایش می‌سازد.
- الگو را می‌توان روی نمونه آزمایش کرد و نقش هر عدد را دید.
- پیامک‌های جدید همان لحظه خوانده می‌شوند و از روی اعلان می‌توان دسته‌بندی‌شان کرد.
- امکان اسکن پیامک‌های ۹۰ روز اخیر یا خواندن همه‌ی پیامک‌های قبلی هر بلوک، با تاریخ و ساعت خود پیامک.
- پیامک تکراری دوباره ثبت نمی‌شود.
- مانده‌ی هر حساب را می‌توان دستی وارد کرد. تا وقتی آن را پاک نکنید، پیامک‌های جدید تغییرش نمی‌دهند.

### پیامک‌های شناسایی‌شده
- تراکنش‌ها به ترتیب زمان پیامک، از جدید به قدیم.
- فیلتر همه، دسته‌بندی‌نشده، دسته‌بندی‌شده، حذف‌شده، برداشت، واریز و بلوک بانکی.
- تراکنش حذف‌شده به بخش «حذف‌شده» می‌رود و در جمع‌ها، مانده‌ها و نمودارها حساب نمی‌شود. از همان‌جا می‌توان آن را بازگرداند یا برای همیشه حذف کرد.
- اسکن دوباره‌ی پیامک‌ها، تراکنش‌های حذف‌شده را برنمی‌گرداند.

### ثبت و دسته‌بندی
- ثبت هزینه و درآمد با تاریخ شمسی و امکان ساخت میان‌بر.
- دسته و زیردسته بدون محدودیت. با حذف دسته‌ی والد، زیردسته‌هایش به دسته‌ی اصلی تبدیل می‌شوند و تراکنشی از بین نمی‌رود.
- پیشنهاد دسته بر اساس کلیدواژه (اسنپ، تپسی، دیجی، بیمه، اجاره و …) با قوانین قابل تعریف.
- پیوست عکس رسید از گالری، بدون مجوز ذخیره‌سازی. عکس در حافظه‌ی خصوصی برنامه می‌ماند.

### صفحه‌ی خانه
جمع مانده‌ی حساب‌ها، درآمد و هزینه‌ی ماه، پیامک‌های دسته‌بندی‌نشده، دسته‌ها و آخرین ثبت‌ها.

### بودجه، اقساط و بدهی
- **بودجه:** برای یک دسته، چند دسته یا همه‌ی هزینه‌ها، با نوار پیشرفت رنگی، خرج مجاز روزانه تا پایان ماه و هشدار ماهانه.
- **اقساط و سررسیدها:** تعداد اقساط، یادآوری چند روز قبل و ثبت هزینه با زدن «پرداخت شد».
- **طلب و بدهی:** جمع طلب، بدهی و تراز، پرداخت جزئی، تسویه و سررسید اختیاری با یادآوری.
- **چک:** پرداختی و دریافتی با شماره، سررسید، وضعیت (در جریان، پاس‌شده، برگشتی) و یادآوری.
- **یادداشت مالی:** برای اجاره، قبض یا خرید مهم، با مبلغ اختیاری.

### گزارش و جستجو
- گزارش هر ماه شمسی به تفکیک دسته.
- نمودار روزانه و ۱۲ ماهه، سهم دسته‌ها، مقایسه با ماه قبل، تراز دخل‌وخرج و نرخ پس‌انداز.
- جستجو در یادداشت، متن پیامک، بانک، دسته و مبلغ، با فیلتر نوع، دسته، بازه‌ی تاریخ، مبلغ و وضعیت.

### پشتیبان و خروجی
- خروجی CSV برای اکسل، با انتخاب بازه.
- پشتیبان‌گیری JSON و بازیابی کامل.

### ظاهر
- آیکون‌های دورنگ Phosphor.
- فونت وزیرمتن برای فارسی و SF Pro Rounded برای انگلیسی و اعداد.

### امنیت و حریم خصوصی
- برنامه مجوز `INTERNET` ندارد و داده‌ها فقط روی گوشی می‌مانند.
- قفل ۴ رقمی که با رفتن برنامه به پس‌زمینه فعال می‌شود. رمز به صورت هش ذخیره می‌شود.

---

## فناوری‌ها

- Kotlin
- Jetpack Compose و Material 3، چیدمان راست‌به‌چپ
- Room (SQLite)
- WorkManager و AlarmManager برای یادآوری‌ها
- Navigation Compose
- فونت‌ها: [SF Pro Rounded](https://github.com/cpuoff/Chande) و [Vazirmatn](https://github.com/rastikerdar/vazirmatn) (مجوز OFL 1.1)
- آیکون‌ها: [Phosphor Icons](https://github.com/phosphor-icons/core) (مجوز MIT)

---

## ساخت پروژه

نیازمندی‌ها: JDK 17، Android SDK Platform 35 و Gradle 8.9 (یا wrapper).

```bash
./gradlew testDebugUnitTest assembleDebug
```

- فقط تست‌ها: `./gradlew testDebugUnitTest`
- خروجی APK: `app/build/outputs/apk/debug/app-debug.apk`

---

## ساختار کد

```
app/src/main/java/com/jibyar/app/
├── MainActivity.kt, JibYarApp.kt
├── core/        JalaliCalendar.kt, PersianText.kt, BalanceLogic.kt, CsvExporter.kt,
│                BudgetCalculator.kt, DebtCheckLogic.kt, SmartCategoryMatcher.kt, TransactionSearchFilter.kt
├── sms/         SmsModels, SmsRegexGenerator, SmsParser, SmsInboxReader, SmsProcessor, SmsReceiver
├── data/        Entities, JibYarDao, AppDatabase, Migration4_5, ReceiptStore, Prefs, BackupData, Seed
├── work/        Notifications, ReminderWorker, ReminderScheduler (Alarm + Boot), BudgetNotifier
└── ui/          theme/, components/ (JibFonts, Common, CategoryDialogs, CategoryManagerSheet, …),
                 icons/ (PhosphorIcons), screens/ (Home, AddTransaction, Reports, Analytics,
                 SmsBlocks, SmsTransactions, Installments, Budgets, Debts, Checks, Search,
                 Rules, Backup, Lock, Guide, …), AppRoot.kt, MainViewModel.kt
```

---

<p align="center">
  ساخته‌شده با ❤️ برای مدیریت راحت‌تر جیب — <a href="https://github.com/cpuoff/JibYar">github.com/cpuoff/JibYar</a>
</p>
