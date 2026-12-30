<div align="center">

<img src="public/pharmapos-icon.svg" alt="PharmaPOS" width="110" height="110" />

# PharmaPOS — ফার্মাপিওএস

**Pharmacy • POS • Possibilities**

বাংলা ফার্মেসির জন্য অফলাইন-ফার্স্ট পিওএস, স্টক, ব্যাচ ও প্রিন্টিং সফটওয়্যার।

ব্র্যান্ড রঙ: **Navy Blue** (#0A2342, #133C6E) · **Green** (#10B981, #059669) · **White** (#FFFFFF)

[![Android APK](https://img.shields.io/badge/Download-Android%20APK-10b981?style=for-the-badge&logo=android&logoColor=white)](https://github.com/mohammad-sheikh-shahinur-rahman/Pharma/releases/latest)
[![Desktop](https://img.shields.io/badge/Desktop-Tauri%202%20%2B%20Rust-0f172a?style=for-the-badge&logo=rust&logoColor=white)](https://github.com/mohammad-sheikh-shahinur-rahman/Pharma/releases/latest)
[![Frontend](https://img.shields.io/badge/Frontend-React%2019%20%2B%20TypeScript-38bdf8?style=for-the-badge&logo=react&logoColor=white)](https://github.com/mohammad-sheikh-shahinur-rahman/Pharma)

</div>

---

## 📥 ডাউনলোড (Android APK)

সর্বশেষ APK ফাইল **[Releases](https://github.com/mohammad-sheikh-shahinur-rahman/Pharma/releases/latest)** পেজে আছে।

- ফাইল নাম: `PharmaPOS-<version>-android.apk` (বর্তমান সংস্করণ: `v1.1.2`)
- প্যাকেজ আইডি: `com.itamadersomajinc.pharmapos`
- APK-টি রিলিজ কী দিয়ে সাইন করা, তাই ফোনে সরাসরি ইনস্টল হয়।
- ইনস্টল করার আগে ফোনের সেটিংসে "Install unknown apps" চালু করুন।

নতুন কোড `main` ব্রাঞ্চে পুশ হলে GitHub Actions নিজেই APK বিল্ড করে ওই রিলিজে আপলোড করে দেয়। হাতে চালাতে চাইলে Actions ট্যাবে গিয়ে **Android APK Release** ওয়ার্কফ্লো রান করুন।

---

## ✨ কী কী আছে

| ফিচার | বিবরণ |
| --- | --- |
| 🧾 **দ্রুত বিক্রি (POS)** | ওষুধের নাম, বারকোড বা জিটিআইএন দিয়ে দ্রুত ক্যাশ মেমো। |
| 📦 **FEFO ব্যাচ ম্যানেজমেন্ট** | যে ব্যাচের মেয়াদ আগে শেষ হবে, সেটাই আগে বিক্রি হয়। মেয়াদোত্তীর্ণ ও স্টক-আউট ওষুধ উপরে দেখায়। |
| 🖨️ **বাংলা থার্মাল মেমো** | মেমো আগে ছবি (canvas) হিসেবে তৈরি হয়, তারপর ১-বিট ESC/POS ডেটায় পাঠানো হয়। তাই বাংলা যুক্তাক্ষর ঠিকভাবে প্রিন্ট হয়। ৫৮মিমি ও ৮০মিমি প্রিন্টার কাজ করে। |
| 🏷️ **ডিজিডিএ রেজিস্টার** | অ্যান্টিবায়োটিক ও প্রেসক্রিপশনের তথ্য লগ রাখার ব্যবস্থা। |
| 🔐 **লগইন ও পিন** | সুপার এডমিন ও ক্যাশিয়ারের আলাদা অ্যাকাউন্ট, ৪ ডিজিটের কুইক পিন। |
| 💰 **খাতা ও রিপোর্ট** | বকেয়া আদায়, সাপ্লায়ার পেমেন্ট, খরচ, ক্যাশ ক্লোজিং, জেড-রিপোর্ট, বিক্রয় রিপোর্ট (এক্সেল)। |
| 💬 **বকেয়া এসএমএস** | গ্রিনওয়েব / গোটিএসএমএস দিয়ে কাস্টমারের কাছে বকেয়ার মেসেজ। |
| ☁️ **ব্যাকআপ** | লোকাল এনক্রিপ্টেড ব্যাকআপ, আর গুগল ড্রাইভ ব্যাকআপ ফোল্ডার `PharmaPOS_Pharmacy_Backups`। |
| 📱 **মোবাইল পিওএস** | লোকাল ওয়াই-ফাই দিয়ে মোবাইল ব্রাউজার থেকে ক্যাশ কাউন্টার। |

---

## 🔑 প্রথমবার লগইন

প্রথমবার চালু হলে অনবোর্ডিং উইজার্ড আসবে। সেখানে ফার্মেসির নাম, ঠিকানা, লাইসেন্স নম্বর, লোগো ও অ্যাডমিন পাসওয়ার্ড সেট করুন।

উইজার্ড না দিলে ডিফল্ট লগইন:

- ইউজারনেম: `admin`
- পাসওয়ার্ড / পিন: `pharmapos2026` অথবা `1234`

> প্রথম লগইনের পর পাসওয়ার্ড ও পিন বদলে নিন।

---

## 🛠️ প্রযুক্তি

- **ফ্রন্টএন্ড:** React 19, TypeScript, Vite, Tailwind CSS, Lucide Icons
- **ডেস্কটপ ও মোবাইল শেল:** Tauri 2 + Rust
- **ডেটাবেজ:** SQLite (স্কিমা: `src/db/schema.sql`), ব্রাউজার স্টোরেজে অফলাইন ডেটা
- **প্রিন্টিং:** Rust-এ ESC/POS রাস্টারাইজার (`src-tauri/src/printer/`)
- **বিল্ড:** GitHub Actions (Android APK), Tauri CLI (Desktop)

```
src/                  React অ্যাপ (কম্পোনেন্ট, সার্ভিস, ডেটা)
src/db/schema.sql     SQLite স্কিমা
src-tauri/            Tauri ও Rust কোড
  src/lib.rs          Tauri কমান্ড ও অ্যাপ এন্ট্রি
  src/main.rs         ডেস্কটপ এন্ট্রি পয়েন্ট
  src/printer/        ESC/POS রাস্টারাইজার
  tauri.conf.json     অ্যাপ কনফিগ ও identifier
  icons/              সব প্ল্যাটফর্মের আইকন
.github/workflows/    Android APK বিল্ড ও রিলিজ ওয়ার্কফ্লো
public/               আইকন ও স্ট্যাটিক ফাইল
```

---

## 💻 লোকাল ডেভেলপমেন্ট

প্রয়োজন: Node.js 20+, Rust (stable), ডেস্কটপ বিল্ডের জন্য Tauri-র সিস্টেম ডিপেন্ডেন্সি।

```bash
npm ci
npm run dev        # http://localhost:3000
npm run lint       # TypeScript চেক
npm run build      # প্রোডাকশন ফ্রন্টএন্ড বিল্ড
```

### ডেস্কটপ বিল্ড

```bash
npx tauri icon public/pharmapos-icon.svg   # আইকন দরকার হলে
npm run tauri build
```

### Android APK (নিজে বিল্ড করতে)

প্রয়োজন: Android SDK, NDK 27, Java 17, আর Rust-এর Android টার্গেট।

```bash
rustup target add aarch64-linux-android armv7-linux-androideabi i686-linux-android x86_64-linux-android
export ANDROID_HOME=/path/to/android-sdk
export NDK_HOME=$ANDROID_HOME/ndk/27.0.12077973
npm ci
npx tauri android init --ci
npx tauri android build --apk
```

APK পাবেন: `src-tauri/gen/android/app/build/outputs/apk/`

---

## 🔄 BoriBox থেকে PharmaPOS

পুরোনো ইনস্টলেশন থেকে আপগ্রেড করলেও ডেটা ঠিক থাকবে:

- পুরোনো `boribox_*` লোকাল স্টোরেজ কী প্রথমবার চালুতে `pharmapos_*`-এ কপি হয়।
- পুরোনো ডেস্কটপ ডেটা ফোল্ডার (`com.softdows.boribox`) নতুন ফোল্ডারে (`com.itamadersomajinc.pharmapos`) কপি হয়। পুরোনো ফোল্ডার মুছে যায় না।
- পুরোনো পাসওয়ার্ড `boribox2026` এখনো লগইনে চলে।

---

<div align="center">
<sub>IT Amadersomaj Inc দ্বারা তৈরিকৃত, পরিচালিত এবং স্বত্ত্ব নিয়ন্ত্রিত</sub>
</div>
