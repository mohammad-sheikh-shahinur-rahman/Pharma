# PharmaPOS Native Android Migration Report (v2.0.0)

Tauri + React + Vite + TypeScript Android app → native Kotlin Android app.

- **Version:** 2.0.0 (versionCode 200) — next appropriate version after v1.1.3
- **Package:** `com.itamadersomajinc.pharmapos`
- **Min SDK:** 26 (Android 8.0), **Target/Compile SDK:** 35
- **Brand:** PharmaPOS · "Pharmacy Management & POS System" · *Pharmacy • POS • Possibilities* · IT Amadersomaj Inc
- Legacy reference code (`src/`, `src-tauri/`) is kept in the repository unchanged. The shipped Android app is built only from `android/`.

---

## 1. IMPLEMENTED

### 1.1 Stack (all in `android/`)

| Requirement | Implementation |
| --- | --- |
| Kotlin | 2.0.21, Java 17 |
| Jetpack Compose + Material 3 | Compose BOM 2024.12.01, Material3, Material3 Expressive shapes/typography, material-icons-extended |
| MVVM + Clean Architecture | `ui/` (Composables + ViewModels) → `domain/` (model, engine, validation, repository contract) → `data/` (Room, DataStore, repository impl, migration, backup) |
| Room | 13 tables: `products, batches, sales, expenses, supplier_bills, customer_dues, cashier_closings, users, sms_logs, backup_history, crdt_log, settings, meta` |
| Hilt | 2.52, `AppModule`, `BackupEntryPoint`, `@HiltAndroidApp PharmaPosApp`, `@AndroidEntryPoint MainActivity` |
| Coroutines + Flow | All repository reads are `Flow`, writes are `suspend`, sale creation in `withTransaction` |
| Navigation Compose | 2.8.5, `Routes` (dashboard, pos, inventory, accounts, dgda, sync, settings, docs, mobilepos) |
| DataStore | `SessionStore` (setup flag, current user, theme, legacy-migration marker) |
| WorkManager | `AutoBackupWorker` daily periodic local backup |

### 1.2 WebView removal

- No Tauri, no WebView, no HTML/CSS/React/JS rendering in the Android build. `android/` contains only Kotlin sources, Compose UI and Android resources.
- Every screen was rebuilt as Compose code.

### 1.3 Screens rebuilt in Compose

| Screen | File | Notes |
| --- | --- | --- |
| Onboarding wizard (3 steps) | `ui/onboarding/` | Pharmacy info, logo pick from gallery (validated ≤2 MB, image/* only), printer paper width, super-admin creation, quick PIN, demo skip, summary |
| Login | `ui/login/` | User list, PIN/password field, touch keypad, legacy passwords, error banner, re-run onboarding link |
| Main shell | `ui/shell/MainShell.kt` | Header (logo, pharmacy, role badge, quick POS, settings, logout), bottom nav (Dashboard/POS/Inventory/Accounts) + "More" Material 3 `ModalBottomSheet` (DGDA, Sync, Settings, Docs, role switch, mobile view, logout), Snackbar host, cart badge |
| Dashboard | `ui/dashboard/` | Welcome card, KPI cards (today sales, invoice count, critical expiry, antibiotic sales), expiry radar, recent sales |
| POS counter | `ui/pos/` | Trigram search, category chips, product cards with `+বক্স/+পাতা/+পিস`, FEFO badge, cart with unit switch/qty ±/remove, FEFO allocation line, optional customer fields, payment method chips, discount %, paid/change, checkout, receipt preview |
| Prescription dialog | `ui/pos/PosScreen.kt` | Patient/doctor/BMDC/hospital/date/indication; optional (matches legacy rule for rush hours) |
| Receipt preview / thermal print | `ui/pos/ReceiptDialog.kt`, `ui/receipt/ReceiptBitmap.kt` | Bengali receipt rendered to 1-bit bitmap, ESC/POS GS v 0 raster inspector (hex), 58/80 mm, PNG export, ESC/POS `.bin` export, Android `PrintManager` PDF output |
| Inventory | `ui/inventory/` | Stock stats, tabs Products/Batches/Alerts, search (name/generic/DAR/rack/batch), stock-level/expiry/DGDA filters, priority sorting, product card, add-product dialog (full DGDA/schedule/unit/pricing form + optional initial batch), add-batch dialog (unit conversion, default +18 months, rack, invoice), batch details + recall toggle |
| Accounts | `ui/accounts/` | Tabs Overview / Cashier Closing (Z) / Dues; date filters Today/Yesterday/Week/Month/All; today payment-method split; P&L (hidden for CASHIER); product analytics; sales & expense ledgers; add-expense dialog; live drawer reconciliation; closing dialog (default opening ৳2000, shift "সারাদিনের হিসাব (Full Day)"); Z-report preview/share/save/print; supplier bill payments (CASH creates `SUPPLIER_PAYMENT` expense recorded by "ফার্মাসিস্ট রফিক"); customer due collection |
| DGDA antibiotic logbook | `ui/dgda/` | Summary cards, search, registered/unregistered badges, patient/doctor/BMDC/batch details, CSV export (UTF-8 BOM) to Downloads |
| Sync & backup | `ui/sync/` | Local CRDT node card (HLC), pending count, one-tap encrypted backup, backup history, CRDT change log, open Mobile POS |
| Mobile POS | `ui/mobilepos/` | Full-screen counter mode sharing the same POS engine and cart |
| Settings | `ui/settings/` | Profile form, theme selector (system/light/dark), RBAC matrix, user list + add user, role switch, logout, rerun onboarding, SMS gateway config + test SMS (deducts ৳0.35 on success) + SMS logs, backup config/encryption/Google connection state/local backup + history |
| Docs | `ui/docs/` | Native architecture & release documentation screen |

### 1.4 Business logic ported to Kotlin (`domain/`)

- `UnitCalculator` — Box ⇄ Strip ⇄ Piece conversion, breakdown to Bengali units, Bengali numerals.
- `FefoEngine` — FEFO allocation (skips recalled/empty batches, partial allocation allowed as before), expiry thresholds (<0 expired, ≤30 days critical, ≤90 warning).
- `TrigramSearch` — in-memory trigram/prefix/barcode/generic search with category filter.
- `CrdtClock` (`HybridLogicalClock`) — `${ms.toString(36)}-${counter.toString(36)}-DESKTOP_MAIN`, remote merge.
- `Analytics` — date filters, today payment split, P&L, product analytics, inventory rows/sorting/stats, closing builder, supplier/customer due updates.
- `SmsGateway` — BD phone normalize/validate, templates, provider payloads (GreenWeb/GoTISMS/SSL Wireless), HTTP transport, offline queue fallback identical to legacy.
- `EscPos` + `ReceiptFormatter` — raster encoder, DGDA CSV, sales CSV, Z-report text, plain receipt.
- `Validators` — every Bengali validation message from the legacy screens, default PIN `1234`, password rules, login accepts user PIN or `pharmapos2026` / `boribox2026` / `admin`.
- `PharmaRepositoryImpl.createSale` — single transaction: persist invoice → deduct allocated batches by `batch_number + product_id` → create customer due when `net_payable > paid` → append CRDT log entry.
- Product defaults preserved: new barcode `894` + 10 digits, schedule auto-derives `is_antibiotic` / `is_prescription_required`, default batch expiry +18 months, rack `র্যাক A-01`, 5 boxes, strip default POS unit.
- Seed data (10 products, 12 batches, demo admin/profile) copied from `mockDatabase.ts` / `SeedData.kt`.

### 1.5 Native platform behaviour

- Offline-first Room database (single JSON-document row per record, matching the legacy `records(collection, id, data)` store so legacy import is 1:1).
- **Legacy data migration:** `LegacyDataMigrator` finds an old Tauri `pharmapos.db` (app files dir, parent dir, external files dir), copies `records` rows into Room once (marker in DataStore), carries over `meta.setup_completed`. The legacy file is opened read-only and never modified.
- **Sessions:** `SessionStore` (DataStore `pharmapos_session`). Session is restored after process death; logout clears the user id and requires login again.
- **Lifecycle/config:** `MainActivity` handles orientation/screenSize/uiMode config changes, `enableEdgeToEdge`, `adjustResize` keyboard handling, scrollable forms with `imePadding()`.
- **Permissions:** no runtime dangerous permissions needed (gallery access through the system Photo Picker/GetContent; exports through MediaStore Downloads on API 29+ or app-owned public Downloads dir on API 26–28; printing through `PrintManager`).
- **Backup:** `BackupManager` writes a real JSON snapshot of the database to `filesDir/backups` and `Downloads/PharmaPOS`, encrypted with AES-256-GCM using an Android Keystore key (`pharmapos_backup_key`) when encryption is enabled; recorded in `backup_history`; `AutoBackupWorker` runs daily via WorkManager.
- **Theme:** Light/Dark/System via `PharmaPosTheme`, brand palette Navy `#0A2342/#133C6E`, Green `#10B981/#059669`, White. All screens use Material 3 components.
- **Responsive:** scroll-based layouts, weighted cards, `horizontalScroll` chip rows and `heightIn` dialogs, tested on phone emulator profile.

### 1.6 Legacy compatibility kept

- Old password `boribox2026` (plus `pharmapos2026`, `admin`, and user PIN) accepted at login.
- Old Tauri SQLite `records`/`meta` DB import.
- Old `com.softdows.boribox` app data is not touched; migration only reads candidate `pharmapos.db` files.
- Invoice formats preserved: `ইনভয়েস-<year><last5>` (desktop/POS), HLC node id `DESKTOP_MAIN`.
- Old brand name "SoftDows" no longer appears in UI; brand is IT Amadersomaj Inc / PharmaPOS.

### 1.7 Known gaps / intentionally not implemented

1. **Google Drive upload is not implemented.** The legacy app only simulated a Drive connection. Native keeps the Google connection as configuration state and performs real **local encrypted** backups instead. UI text in Settings → Backup and Docs states this explicitly.
2. **Legacy WebView localStorage is not migrated.** The old Tauri Android build stored data in rusqlite JSON rows (`pharmapos.db`), which is imported. Any data that existed only in a browser localStorage (web preview) is not readable from the native app.
3. **LAN / multi-device sync is not implemented.** The legacy LAN server ran inside the web app; native records every change in the CRDT log and shows the local node, but no LAN server/client exists in v2.0.0.
4. **Camera barcode scanning is not implemented.** The legacy "scan" button generated a random barcode (fake); it was removed rather than faked. Barcode text search and GTIN entry work.
5. **Importing a native backup file back into the app (restore)** is not exposed in UI yet; backups are created and exportable to Downloads.
6. Old `src/` (React/Tauri) remains in the repo as reference but is no longer part of the Android build.
7. Cashier role: P&L is hidden and Settings/Sync are reachable from the UI, but RBAC is enforced only at the screen level (P&L hidden), not as a hard security boundary for Settings writes.

---

## 2. TESTED (written, run through CI)

Automated tests are in `android/app/src/test` (JVM) and `android/app/src/androidTest` (instrumented).

### 2.1 Unit tests (`gradle testDebugUnitTest`)

| File | Coverage |
| --- | --- |
| `domain/UnitCalculatorTest.kt` | Unit conversion, breakdown Bengali formatting, Bengali digits, unit prices |
| `domain/UnitCalculatorTest.kt` (FefoEngineTest) | FEFO order, recall/empty skipping, partial allocation, expiry boundaries |
| `domain/UnitCalculatorTest.kt` (TrigramSearchTest) | Barcode/prefix/generic/fuzzy matches, category filters, no-match |
| `domain/UnitCalculatorTest.kt` (CrdtClockTest) | HLC format, monotonic counter, remote merge |
| `domain/UnitCalculatorTest.kt` (ValidatorsTest) | All onboarding/product/batch/expense/due/login/logo validation rules |
| `domain/EnginesTest.kt` (SmsGatewayTest) | Phone normalization/validation, template compile, provider payloads, success/failure/offline queue |
| `domain/EnginesTest.kt` (EscPosTest) | Raster header/image/cut bytes, wide raster header bytes |
| `domain/EnginesTest.kt` (AnalyticsTest) | Date filters, payment split, P&L, product analytics, closing/variance, dues updates, inventory rows/sorting, empty-state math |
| `domain/EnginesTest.kt` (ReceiptFormatterTest) | DGDA CSV (BOM, headers, rows), sales CSV, plain receipt, Z-report |
| `ui/PosViewModelTest.kt` | Cart add/merge, FEFO allocation, unit switch, qty floor, remove, totals/discount/change, checkout sale fields + HLC, cart clear, receipt state, antibiotic flag + optional prescription, credit sale |
| `ui/PosViewModelTest.kt` (AuthViewModelTest) | Login with PIN/legacy passwords/wrong credential, no-user error, onboarding step validation + payload |
| `ui/AccountsAndSettingsViewModelTest.kt` | Overview aggregation, P&L visibility for cashier, expense adding, closing creation/variance, supplier payment (+drawer expense rule), customer due collection |

### 2.2 Database tests (instrumented, Room in-memory)

`androidTest/.../DatabaseTest.kt`
- Seeding (10 products, 12 batches, defaults), demo mode.
- Onboarding bootstrap (admin + profile + setup flag).
- `createSale`: sale persisted, batch pieces deducted, customer due created only when unpaid, CRDT entry appended, recall toggle.
- Fully paid sale creates no due.
- Expenses, users, closings persist; snapshot JSON export contains collections.

### 2.3 Compose UI tests

`androidTest/.../ComposeUiTest.kt`
- `DashboardContent`: welcome text, KPI card, recent invoice, navigation callback on "নতুন বিক্রয়".
- `PosContent`: empty-cart hint, product card click adds strip, `+বক্স` chip adds box, disabled checkout on empty cart.
- `PosContent` with cart: FEFO allocation line, subtotal/discount/payable/change figures.
- `ReceiptPaperPreview`: branding, invoice, item, prescription bar, totals, footer.
- `DocsScreen`: architecture content and version.

### 2.4 Navigation tests

`androidTest/.../NavigationTest.kt`
- `Routes.title` for every destination and `moreTabs` membership.
- NavHost navigation across all 8 main destinations with `saveState/restoreState` options and back-stack check.
- `TestNavHostController`: start at dashboard, navigate to mobile POS, pop back.

### 2.5 Instrumentation smoke test

`androidTest/.../AppLaunchTest.kt` — launches the real `MainActivity` (Hilt app, Room, DataStore, WorkManager scheduling) and asserts it is not finishing/destroyed.

---

## 3. VERIFIED (actually observed)

Only items actually observed are listed here. All of them come from the GitHub Actions workflow run **"Android Native Release" #52962480660** on commit `1af031feb3ee511b532286b697f0541ec272171b` (branch `main`), which finished with conclusion **success**.

### 3.1 Verified on CI

| Item | What was observed |
| --- | --- |
| JVM unit tests (`testDebugUnitTest`) | Job **JVM unit tests** = success. BUILD SUCCESSFUL. The test set contains 50 JVM tests (count from the earlier failing run of the same set; the final run passed all of them). |
| Instrumented tests (`connectedDebugAndroidTest`) | Job **Instrumentation tests (API 34 emulator)** = success on a Pixel 6 / API 34 x86_64 emulator: `Starting 15 tests on emulator-5554`, `Finished 15 tests`, BUILD SUCCESSFUL. These 15 cover DatabaseTest, ComposeUiTest, NavigationTest and AppLaunchTest (real `MainActivity` launch with Hilt/Room/DataStore/WorkManager). |
| Release build (`assembleRelease` + `bundleRelease`) | Job **Build signed APK + AAB and publish release** = success; `BUILD SUCCESSFUL`; outputs `PharmaPOS-2.0.0-android.apk` (15,393,132 bytes) and `PharmaPOS-2.0.0-android.aab` (14,561,281 bytes). |
| APK signature (`apksigner verify`) | `Verifies`; `Verified using v2 scheme (APK Signature Scheme v2): true`; `V2 Signer: certificate SHA-256 digest: 732d2b499fd47c4c9bffe421bcfb6d7b9359272e882f4cd24ff669ad95d1e3bd`. |
| GitHub Release `v2.0.0` | Release "PharmaPOS v2.0.0 (Native Android)", published, not draft, not prerelease, with both assets uploaded by the workflow. The SHA-256 values below match the ones computed by the workflow and by the GitHub release API digest. |

Release assets (https://github.com/mohammad-sheikh-shahinur-rahman/Pharma/releases/tag/v2.0.0):

| Asset | Size | SHA-256 |
| --- | --- | --- |
| `PharmaPOS-2.0.0-android.apk` | 15,393,132 bytes | `026cdd16632b6d72d9b2f9affacc2200f5e82ccebefdf116e0feb91f6df6ef9b` |
| `PharmaPOS-2.0.0-android.aab` | 14,561,281 bytes | `ae23e1f0ab7b52530244cbb7079059a04f2663eb653fe1aac2e77ee7622c272a` |

### 3.2 Not verified

- **Device/emulator UI appearance:** the authoring environment has no Android device. The APK was launched only by the automated `AppLaunchTest` on the CI emulator; no human viewed the screens. Visual layout, light/dark theme rendering, Bengali glyph shaping on screen, touch feel, gestures, keyboard behaviour and different screen sizes were **not** visually verified. Compose UI tests check text, nodes and click handlers only.
- **Legacy data migration on a real device:** `LegacyDataMigrator` has unit/instrumented coverage of the repository paths, but a real legacy `com.softdows.boribox` database file was not present on the emulator, so end-to-end import of real legacy data was **not** verified.
- **Physical thermal printer:** raster ESC/POS output and the receipt bitmap are covered by unit tests; printing on a real Bluetooth/USB thermal printer was **not** verified.
- **Real SMS delivery:** `SmsGateway` payloads and offline queue are unit-tested; no real SMS gateway was called.
- **Real Google Drive upload, LAN sync, camera scanning, Google sign-in:** not implemented (see 1.7), therefore not verified.
- **Install on a physical Android 8 device:** minSdk 26 is configured and the emulator ran API 34 only; an API 26 device was not tested.

---

## 4. Build & release

The workflow `.github/workflows/android-release.yml` runs on every push to `main` (and manually):

1. `unit-tests` — Java 17, Gradle 8.9, Android SDK platform 35 + build-tools 35.0.0, `gradle testDebugUnitTest`.
2. `instrumented-tests` — API 34 x86_64 Pixel 6 emulator, `gradle connectedDebugAndroidTest`.
3. `build-release` — decodes `ANDROID_KEYSTORE_BASE64`/`ANDROID_KEYSTORE_PASSWORD` secrets into a keystore, builds `assembleRelease` + `bundleRelease` with signing config, verifies the APK signature with `apksigner`, renames outputs to `PharmaPOS-2.0.0-android.apk` / `.aab`, uploads workflow artifacts and publishes GitHub Release `v2.0.0`.

Local build (needs JDK 17 + Android SDK 35):

```bash
cd android
gradle testDebugUnitTest
gradle assembleRelease bundleRelease
# signed build: set ANDROID_KEYSTORE_PATH, ANDROID_KEYSTORE_PASSWORD (optional ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD)
```

---

## 5. v2.0.1 — Company & medicine type lists, custom entry, UI/UX pass

### 5.1 IMPLEMENTED

- **Company list (Bangladesh):** `domain/model/CatalogData.kt` has 108 manufacturer names (Square, Incepta, Beximco, Renata, ACI, Healthcare, Eskayef, Opsonin, Acme, Aristopharma, Beacon, Popular, Radiant, Unimed, Drug International, Delta, Essential Drugs (EDCL), Gonoshasthaya, Ibn Sina, popular importers and others). Companies already saved with products are merged into the picker automatically.
- **Medicine type lists:** 286 generic names, 60 dosage forms, 100 therapeutic categories, 8 storage conditions, 4 schedules. All are searchable.
- **Custom entry everywhere:** the generic, company, dosage form, category and storage pickers have a "তালিকায় নেই? নিজে লিখুন" row. The typed name is saved with the product and appears first in later pickers. Schedule stays a fixed list because it drives the antibiotic/prescription rules.
- **Picker UI:** new `ui/components/FormControls.kt` — `PickerField` (clickable field → searchable Material 3 `ModalBottomSheet` with option count, search box, check mark on the selected row and custom entry), `DatePickerField` (calendar button → Material 3 `DatePickerDialog`, typing still allowed), `FormSection`, `FullScreenFormDialog`.
- **Add medicine / Add batch forms:** rebuilt as full-screen dialogs (`ui/inventory/InventoryForms.kt`) with fixed header, grouped sections, scroll body and bottom action bar that stays above the keyboard. Replaces the old cramped 2-column chip grid.
- **Inventory screen:** LazyColumn list, responsive stat grid (4 across on ≥600 dp width, 2×2 on phones), segmented tabs, clear-search button, pill chips with icons, restyled product/batch cards via theme colors.
- **UI/UX and dark theme pass:** common components refreshed (pill `Badge`, pill `SelectChip` with icon, rounded `AppTextField`, flatter `AppButton` with theme-aware default colors, theme-aware `SectionHeader`/`EmptyState`). Hard-coded light-only colors across accounts, POS, dashboard, settings, onboarding, login, shell, DGDA and sync were replaced with `MaterialTheme.colorScheme` tokens so light and dark themes are both readable. Icon-only fixes: `warningColor()` for amber text.
- Version bumped to **2.0.1 (versionCode 201)**; `SeedData.APP_VERSION` updated; docs test expectation updated to `সংস্করণ ২.০.১`.

### 5.2 TESTED

- New JVM tests `domain/CatalogDataTest.kt` (5 cases): manufacturer list ≥80 and unique with known companies present; dosage forms ≥40 with known types; categories ≥60; generics ≥150; storage list; `merged()` keeps built-ins first and appends custom names; schedule labels.
- New Compose UI test `ComposeUiTest.addProductFormOpensCompanyPickerAndSelectsCompany`: opens the add-medicine form, scrolls to the company picker, opens the bottom sheet, checks the custom-entry row, picks "Incepta Pharmaceuticals Ltd." and checks the field value.
- Existing 50 JVM tests and 15 instrumented tests still pass.

### 5.3 VERIFIED (observed on CI)

Run **"Android Native Release" #52973279066**, commit `1590850a4d9569ee810857c898336221ceb9667c`, conclusion **success**:

| Item | Observed |
| --- | --- |
| JVM unit tests | Job **JVM unit tests** = success; `BUILD SUCCESSFUL` (existing 50 + 5 new CatalogDataTest cases). |
| Instrumented tests | Job **Instrumentation tests (API 34 emulator)** = success; `Starting 16 tests on emulator-5554`, `Finished 16 tests`, `BUILD SUCCESSFUL` (Database, Compose UI incl. new picker test, Navigation, App launch). |
| Release build | Job **Build signed APK + AAB and publish release** = success; `PharmaPOS-2.0.1-android.apk` 15,442,284 bytes, `PharmaPOS-2.0.1-android.aab` 14,604,889 bytes. |
| APK signature | `Verified using v2 scheme (APK Signature Scheme v2): true`; certificate SHA-256 `732d2b499fd47c4c9bffe421bcfb6d7b9359272e882f4cd24ff669ad95d1e3bd`. |
| Release `v2.0.1` | Published, not draft, not prerelease; assets and SHA-256 match the workflow output and the GitHub release API digest. |

Release assets (https://github.com/mohammad-sheikh-shahinur-rahman/Pharma/releases/tag/v2.0.1):

| Asset | Size | SHA-256 |
| --- | --- | --- |
| `PharmaPOS-2.0.1-android.apk` | 15,442,284 bytes | `8592da29c716a922dfe357c5734bf2895fb18a4937decec05700f29127cb4e9d` |
| `PharmaPOS-2.0.1-android.aab` | 14,604,889 bytes | `d815ee1d4ca9b5f13311814ea25c1cb51d59298153517da7b7445a111bbf61f2` |

### 5.4 NOT VERIFIED

- **Visual look on a device:** still no phone or emulator screen was viewed by a person. The new forms, pickers and theme-aware colors were checked only by the Compose UI tests (nodes, text, clicks) on the CI emulator; layout, spacing, Bengali text wrapping, bottom-sheet height and dark-theme contrast were **not** visually reviewed. Please check them on a phone.
- **"All companies in Bangladesh":** the built-in list has 108 real manufacturer names. It is not guaranteed to be the complete DGDA register; any missing company can be typed with "নিজে লিখুন" and is then stored with the product.
- **Real device flows** (legacy DB import, thermal printer, SMS delivery, API 26 device) remain unverified as listed in 3.2.
