<div align="center">

<img src="public/pharmapos-icon.svg" alt="PharmaPOS" width="110" height="110" />

# PharmaPOS — ফার্মাপিওএস

**Pharmacy • POS • Possibilities**

বাংলা ফার্মেসির জন্য অফলাইন-ফার্স্ট পিওএস, স্টক, ব্যাচ ও প্রিন্টিং সফটওয়্যার। এখন **সম্পূর্ণ নেটিভ Kotlin + Jetpack Compose Android অ্যাপ** (v2.0.1)।

ব্র্যান্ড রঙ: **Navy Blue** (#0A2342, #133C6E) · **Green** (#10B981, #059669) · **White** (#FFFFFF)

[![Android APK](https://img.shields.io/badge/Download-Android%20APK-10b981?style=for-the-badge&logo=android&logoColor=white)](https://github.com/mohammad-sheikh-shahinur-rahman/Pharma/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://github.com/mohammad-sheikh-shahinur-rahman/Pharma/tree/main/android)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://github.com/mohammad-sheikh-shahinur-rahman/Pharma/tree/main/android)

</div>

---

## 📥 ডাউনলোড (Android)

সর্বশেষ রিলিজ **[Releases](https://github.com/mohammad-sheikh-shahinur-rahman/Pharma/releases/latest)** পেজে আছে।

- APK ফাইল: `PharmaPOS-<version>-android.apk` (নতুন রিলিজে AAB `PharmaPOS-<version>-android.aab`-ও থাকে)
- বর্তমান সংস্করণ: **v2.0.1** (নেটিভ Kotlin সংস্করণ, versionCode 201)
- প্যাকেজ আইডি: `com.itamadersomajinc.pharmapos`
- ন্যূনতম Android: 8.0 (API 26), টার্গেট API 35
- APK-টি রিলিজ কী দিয়ে সাইন করা, তাই ফোনে সরাসরি ইনস্টল হয়। আগে "Install unknown apps" চালু করুন।

`main` ব্রাঞ্চে পুশ করলে GitHub Actions (`Android Native Release`) নিজেই unit tests, emulator instrumentation tests চালায়, signed APK + AAB বিল্ড ও যাচাই করে GitHub Release-এ আপলোড করে।

---

## ✨ কী কী আছে

| ফিচার | বিবরণ |
| --- | --- |
| 🧾 **দ্রুত বিক্রি (POS)** | Trigram সার্চ, বারকোড/GTIN, বক্স/পাতা/পিস ইউনিট, FEFO অ্যালোকেশন, ডিসকাউন্ট, ক্যাশ/বিকাশ/নগদ/কার্ড, বাকি বিক্রয়ে অটো বকেয়া |
| 📦 **FEFO ব্যাচ ও মজুদ** | মেয়াদ আগে শেষ হওয়া ব্যাচ আগে বিক্রি, রিকল, স্টক লেভেল/মেয়াদ/DGDA ফিল্টার, নতুন ওষুধ ও ব্যাচ যোগ |
| 🏭 **কোম্পানি ও ঔষধের তালিকা** | বাংলাদেশের ১০০+ প্রস্তুতকারক কোম্পানি, ২৮০+ জেনেরিক, ৬০ ডোজ ফর্ম, ১০০ ক্যাটাগরি, স্টোরেজ ও শ্রেণি — সব খোঁজা যায়, আর তালিকায় না থাকলে নিজে নাম লিখে যোগ করা যায় |
| 🖨️ **বাংলা থার্মাল মেমো** | মেমো ১-বিট বিটম্যাপ → ESC/POS Raster (GS v 0); ৫৮/৮০ মিমি, PNG, `.bin`, সিস্টেম প্রিন্ট (PDF) |
| 🏷️ **DGDA খাতা** | অ্যান্টিবায়োটিক বিক্রয়ের রোগী/ডাক্তার/BMDC/ব্যাচ নিবন্ধন, CSV এক্সপোর্ট |
| 🔐 **লগইন ও পিন** | সুপার এডমিন ও ক্যাশিয়ার, ৪-সংখ্যার কুইক পিন, পুরোনো পাসওয়ার্ড (`boribox2026`, `pharmapos2026`, `admin`) গ্রহণযোগ্য |
| 💰 **হিসাব ও রিপোর্ট** | বিক্রয়/খরচের খতিয়ান, লাভ-ক্ষতি (P&L), ক্যাশ ক্লোজিং, Z-রিপোর্ট, সাপ্লায়ার ও গ্রাহক বকেয়া |
| 💬 **এসএমএস গেটওয়ে** | GreenWeb / GoTISMS / SSL Wireless কনফিগ, পরীক্ষামূলক এসএমএস, অফলাইনে লোকাল কিউ |
| ☁️ **ব্যাকআপ** | প্রকৃত লোকাল এনক্রিপ্টেড ব্যাকআপ (AES-256-GCM, Android Keystore), WorkManager দৈনিক অটো-ব্যাকআপ, Downloads/PharmaPOS কপি |
| 📱 **মোবাইল কাউন্টার** | ফোনের জন্য ফুল-স্ক্রিন POS মোড (একই কার্ট ও বিক্রয় ইঞ্জিন) |
| 🌗 **থিম** | Light / Dark / System — Material 3 Expressive, Navy-Green-White ব্র্যান্ডিং |

> বিস্তারিত মাইগ্রেশন রিপোর্ট (IMPLEMENTED / TESTED / VERIFIED): [`docs/NATIVE_MIGRATION_REPORT.md`](docs/NATIVE_MIGRATION_REPORT.md)

---

## 🔑 প্রথমবার লগইন

প্রথমবার চালু হলে ৩ ধাপের অনবোর্ডিং উইজার্ড আসবে (ফার্মেসির তথ্য ও লোগো → সুপার এডমিন → চালু করুন)। "ডেমো ডেটায় যান" দিয়ে স্যাম্পল ডেটা নিয়েও শুরু করা যায়।

- ডিফল্ট ইউজারনেম: `admin`
- পাসওয়ার্ড / পিন: `pharmapos2026`, `boribox2026`, `admin` অথবা ইউজারের ৪-সংখ্যার পিন (`1234`)

---

## 🛠️ প্রযুক্তি (নেটিভ অ্যান্ড্রয়েড)

- **ভাষা:** Kotlin 2.0.21, Java 17
- **UI:** Jetpack Compose, Material 3 (Expressive shapes/typography), Material Icons Extended
- **আর্কিটেকচার:** MVVM + Clean Architecture (`ui → ViewModel → domain → data`)
- **ডেটাবেজ:** Room (offline-first, 13 টেবিল)
- **DI:** Hilt 2.52
- **Async:** Kotlin Coroutines + Flow
- **নেভিগেশন:** Navigation Compose
- **সেশন/থিম:** DataStore Preferences
- **ব্যাকগ্রাউন্ড:** WorkManager (দৈনিক ব্যাকআপ)
- **বিল্ড:** AGP 8.7.3, Gradle 8.9, KSP, GitHub Actions

```
android/
  app/src/main/java/com/itamadersomajinc/pharmapos/
    domain/        model, engine (FEFO, UnitCalculator, TrigramSearch, HLC, SMS, Analytics, EscPos), validation, repository
    data/          Room (entities/dao/db/seed), repository impl, session (DataStore, CartStore), migration, backup
    di/            Hilt modules
    ui/            theme, components, navigation, onboarding, login, shell, dashboard, pos, receipt, inventory, accounts, dgda, sync, mobilepos, settings, docs
  app/src/test/            JVM unit tests
  app/src/androidTest/     Room DB tests, Compose UI tests, navigation tests, launch smoke test
docs/NATIVE_MIGRATION_REPORT.md
src/                         পুরোনো React/Tauri রেফারেন্স কোড (এখন Android বিল্ডে ব্যবহৃত হয় না)
src-tauri/                   পুরোনো Tauri রেফারেন্স কোড
.github/workflows/android-release.yml
```

---

## 💻 লোকাল ডেভেলপমেন্ট ও বিল্ড

প্রয়োজন: JDK 17, Android SDK Platform 35 + Build-Tools 35.0.0, Gradle 8.9 (বা Android Studio Ladybug+)।

```bash
cd android
gradle testDebugUnitTest           # JVM unit tests
gradle assembleDebug               # debug APK
gradle connectedDebugAndroidTest   # emulator/device instrumentation tests
gradle assembleRelease bundleRelease
```

সাইন করা রিলিজ বিল্ডের জন্য এনভায়রনমেন্ট ভেরিয়েবল:

```bash
export ANDROID_KEYSTORE_PATH=/path/to/pharmapos-release.jks
export ANDROID_KEYSTORE_PASSWORD=********
export ANDROID_KEY_ALIAS=pharmapos          # ঐচ্ছিক (ডিফল্ট: pharmapos)
export ANDROID_KEY_PASSWORD=********        # ঐচ্ছিক (ডিফল্ট: store password)
```

CI-তে ব্যবহৃত secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`।

---

## 🔄 BoriBox / পুরোনো Tauri অ্যাপ থেকে মাইগ্রেশন

- পুরোনো Tauri SQLite ডেটাবেজ (`pharmapos.db`, `records`/`meta` টেবিল) প্রথম চালুতে নিরাপদে Room-এ ইমপোর্ট হয়; পুরোনো ফাইল পড়া হয় শুধু read-only মোডে, মুছে ফেলা হয় না।
- পুরোনো পাসওয়ার্ড `boribox2026` এখনো লগইনে চলে; পুরোনো ফোল্ডার `com.softdows.boribox` স্পর্শ করা হয় না।
- বিস্তারিত ও সীমাবদ্ধতা (গুগল ড্রাইভ আপলোড নেই, LAN সিঙ্ক নেই, ক্যামেরা স্ক্যান নেই): [`docs/NATIVE_MIGRATION_REPORT.md`](docs/NATIVE_MIGRATION_REPORT.md)

---

<div align="center">
<sub>IT Amadersomaj Inc দ্বারা তৈরিকৃত, পরিচালিত এবং স্বত্ত্ব নিয়ন্ত্রিত</sub>
</div>
