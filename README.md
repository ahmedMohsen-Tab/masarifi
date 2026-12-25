# Masarifi — Offline-First Personal Finance Tracker

> **This Code Has been totally written by AI**

An offline-first Android app built with Kotlin, Jetpack Compose (Material 3), and Room (KSP) to track personal income, expenses, and monthly budgets in **EGP**.

## Features
- **Dashboard:** Current monthly net balance, all-time total balance, month-over-month spending comparison, custom Compose Canvas donut chart + category progress bars, budget quick view, and recent transactions.
- **Fast Add / Edit Flow:** Expense/Income toggle, exact decimal EGP input, quick-add amount chips (`+20`, `+50`, `+100`, `+200`, `+500`), category chips, date picker, and optional notes.
- **Transactions History:** Date-grouped list, search, type/category filters with 1-tap clear, swipe-to-delete with **Undo**, and 1-tap duplicate for today.
- **Monthly Budget Tracker:** Overall monthly spending cap plus optional per-category limits with **80%** warning and **100%** over-limit visual indicators and instant post-save alerts.
- **Seamless Navigation:** Swipe left/right between Dashboard, History, and Budget (`HorizontalPager`) with a stationary month switcher.
- **Local CSV Export:** Export the selected month or all time using Android's `CreateDocument("text/csv")` (UTF-8 BOM for Arabic Excel compatibility, zero storage permissions needed).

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
