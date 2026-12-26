# Masarifi — Offline-First Personal Finance Tracker

> **This Code Has been totally written by AI**

An offline-first Android app built with Kotlin, Jetpack Compose (Material 3), and Room (KSP) to track personal income, expenses, and monthly budgets in **EGP**.

## Features
- **Dashboard:** Gradient Hero Balance card (monthly net balance, all-time total balance, month-over-month spending comparison), 1-tap Quick Actions (`Expense`, `Income`, `Transfer`), **1-Tap Quick Templates** (*Coffee 45*, *Metro 10*, etc. with instant Undo), multi-wallet balance strip, pending recurring bills quick-log card, 6-month Income vs. Expense Canvas bar chart, custom Compose Canvas donut chart + animated category progress bars, budget quick view, and recent transactions.
- **Multiple Wallets & Transfers:** Built-in **Cash**, **Bank Card**, and **E-Wallet** accounts plus custom wallets and wallet-to-wallet transfers (excluded from income/expense inflation).
- **Recurring Bills & Salary:** Save fixed monthly items (Salary, Rent, Internet, etc.) and log them for any month in 1 tap.
- **Custom Categories:** Create, rename, recolor, and budget your own expense or income categories.
- **Fast Add / Edit Flow:** Auto-focused amount input with built-in exact-integer math operators (`+`, `−`, `×`, `÷`, `=`), quick-add chips (`+20`, `+50`, `+100`, `+200`, `+500`), Expense/Income/Transfer toggle, wallet & category chips, date picker, optional notes, `#tags`, receipt photo attachments, and home-icon long-press app shortcuts.
- **Transactions History & Spending Calendar:** Switch between **List** (date-grouped list, instant search including `#tag`, compact collapsible `Filters` panel, swipe-to-delete with haptic feedback & **Undo**, 1-tap duplicate) and **Calendar** (monthly spending heatmap showing daily totals, colored intensity indicators, and 1-tap day transactions).
- **Monthly Budget Tracker:** Overall monthly spending cap plus optional per-category limits (built-in & custom) with **80%** warning and **100%** over-limit visual indicators and instant post-save alerts.
- **Money Planning (Goals & Debts Tab):**
  - **Savings Goals:** Create savings targets with colors and target dates, deposit from any wallet (with optional wallet deduction), and track exact progress bars.
  - **Debts & Loans Tracker:** Track **Owed to me** vs **I owe** balances, record partial payments, and use 1-tap **Mark Paid** to automatically log the settlement transaction into your chosen wallet.
- **Seamless Navigation:** Swipe left/right between Dashboard, History, Budget, and Plans (`HorizontalPager`).
- **Localization, Privacy & Settings:**
  - **Arabic + English Switch:** Instant English / العربية UI toggle with full right-to-left (RTL) layout.
  - **Theme Picker:** Switch between **System**, **Light**, and **Dark** themes anytime.
  - **Hide Balances Mode (Eye Toggle):** 1-tap eye button in the top bar masks all amounts (`EGP •••••`) across the app and home widget.
  - **Home Screen Widget:** Native Android home-screen widget displaying your live monthly net balance, income/expenses, and a 1-tap **`+`** quick-add shortcut.
  - **Multi-Currency Support:** Switch display currency anytime between `EGP`, `USD`, `EUR`, and `SAR`.
  - **Fingerprint / PIN App Lock:** Protect your finances using Android's native `BiometricPrompt` (fingerprint, face, or device PIN).
  - **Daily Offline Reminder:** Schedule a quiet local evening reminder notification (persists across phone reboots, zero internet needed).
- **Reports & Attachments:**
  - **Monthly PDF Statement:** Export a clean, multi-page A4 `.pdf` financial statement using Android's native `PdfDocument` API (zero external libraries).
  - **Receipt Photo Attachments:** Snap a photo with the camera or pick from your gallery to attach compressed private receipt images to any transaction, with full-screen preview.
  - **Smart Insights, Net Worth & Tag Reports:** View **Total Net Worth** (`Wallets + Savings Goals + Owed to me − I owe`), analyze *Last 7 Days*, *Last 30 Days*, *Selected Month*, *This Year*, or any **Custom Date Range**, and drill into **Spending by `#Tag`** (e.g., total cost of `#travel`).
- **Pro Offline Extras:**
  - **Split Bill Calculator:** Divide shared expenses equally with exact minor-unit math (zero lost piasters), either logging the full bill + creating **Owed to me** debts for each friend in 1 tap, or logging only your own share.
  - **Transaction Tags (`#work`, `#travel`, `#urgent`, custom):** Tag any transaction, view `#tag` pills on transaction rows, filter by tag in History, and preserve tags in CSV & JSON Backup (v4).
  - **Google Play Release Signing Ready:** Supports optional `keystore.properties` (see `keystore.properties.example`) with R8 minification and resource shrinking for compact `.aab` Play Store bundles.
- **Account Registration, Login & Firebase Cloud Backup:**
  - First-launch **Register / Login** screen with **Continue with Google** (Android Credential Manager), **Continue Offline (Guest)** option, live password strength meter, and instant English/Arabic toggle.
  - Powered by **Firebase Authentication** (Email/Password + Google Sign-In + Forgot Password reset) and **Cloud Firestore** per-user Gzip-compressed backups (`users/{uid}/backups/latest`) using the full v5 JSON backup format (including Favorite Templates).
  - Optional **Automatic Daily Cloud Backup (Wi-Fi)** via WorkManager, auto-prompt to restore existing cloud backups right after login, and Play Store-compliant in-app **Delete Account & Cloud Data** in Settings.
- **Data Safety & Portability:**
  - **Full JSON Backup & Restore (v4, backwards-compatible with v1–v3):** Back up all transactions (including tags), budgets, wallets, custom categories, recurring items, savings goals, and debts to a `.json` file and restore anytime (Merge or Replace All atomically).
  - **CSV Export & Import:** Export the selected month or all time (UTF-8 BOM for Arabic Excel compatibility, including `#tags`) and import `.csv` transactions back via Android's system file picker with zero storage permissions needed.

## Tech Stack
- **UI:** Kotlin + Jetpack Compose (Material 3) + Navigation Compose + `HorizontalPager`
- **Database:** AndroidX Room (SQLite) with KSP
- **Money Precision:** Exact integer minor units (`Long` piasters, zero `Float`/`Double` currency math)
- **Architecture:** Clean MVVM (`data/`, `domain/`, `ui/`) with Coroutines & `StateFlow`
- **Build:** Gradle Kotlin DSL (`minSdk = 26`, `targetSdk = 35`)

## Build & Run
```bash
./gradlew testDebugUnitTest assembleDebug lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Firebase Cloud Auth & Backup Setup
1. Create a free Firebase project at [console.firebase.google.com](https://console.firebase.google.com) and add an Android app with package `com.personalfinance.tracker`.
2. Download `google-services.json` and place it at `app/google-services.json` (git-ignored automatically).
3. In Firebase Console, enable **Authentication → Email/Password** and **Firestore Database**, then paste `firestore.rules` into Firestore Rules so each user can only access their own backups.
4. Rebuild the app — Gradle applies `com.google.gms.google-services` automatically when `app/google-services.json` is present.

## Google Play Release Bundle (.aab)
Copy `keystore.properties.example` to `keystore.properties`, point it at your `.jks` keystore, and run:
```bash
./gradlew bundleRelease
```
