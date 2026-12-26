# Masarifi — Offline-First Personal Finance Tracker

> **This Code Has been totally written by AI**

An offline-first Android app built with Kotlin, Jetpack Compose (Material 3), and Room (KSP) to track personal income, expenses, and monthly budgets in **EGP**.

## Features
- **Dashboard:** Current monthly net balance, all-time total balance, month-over-month spending comparison, multi-wallet balance strip, pending recurring bills quick-log card, 6-month Income vs. Expense Canvas bar chart, custom Compose Canvas donut chart + category progress bars, budget quick view, and recent transactions.
- **Multiple Wallets & Transfers:** Built-in **Cash**, **Bank Card**, and **E-Wallet** accounts plus custom wallets and wallet-to-wallet transfers (excluded from income/expense inflation).
- **Recurring Bills & Salary:** Save fixed monthly items (Salary, Rent, Internet, etc.) and log them for any month in 1 tap.
- **Custom Categories:** Create, rename, recolor, and budget your own expense or income categories.
- **Fast Add / Edit Flow:** Expense/Income/Transfer toggle, exact decimal EGP input, quick-add amount chips (`+20`, `+50`, `+100`, `+200`, `+500`), wallet & category chips, date picker, and optional notes.
- **Transactions History:** Date-grouped list, search, type/wallet/category filters with 1-tap clear, swipe-to-delete with **Undo**, and 1-tap duplicate for today.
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
  - **Smart Insights:** Analyze *Last 7 Days*, *Last 30 Days*, *Selected Month*, or *This Year* with exact average daily spend, biggest expense, and highest-spending day highlights.
- **Data Safety & Portability:**
  - **Full JSON Backup & Restore (v2, backwards-compatible with v1):** Back up all transactions, budgets, wallets, custom categories, and recurring items to a `.json` file and restore anytime (Merge or Replace All atomically).
  - **CSV Export & Import:** Export the selected month or all time (UTF-8 BOM for Arabic Excel compatibility) and import `.csv` transactions back via Android's system file picker with zero storage permissions needed.

## Tech Stack
- **UI:** Kotlin + Jetpack Compose (Material 3) + Navigation Compose + `HorizontalPager`
- **Database:** AndroidX Room (SQLite) with KSP
- **Money Precision:** Exact integer minor units (`Long` piasters, zero `Float`/`Double` currency math)
- **Architecture:** Clean MVVM (`data/`, `domain/`, `ui/`) with Coroutines & `StateFlow`
- **Build:** Gradle Kotlin DSL (`minSdk = 26`, `targetSdk = 35`)

## Build & Run
```bash
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
