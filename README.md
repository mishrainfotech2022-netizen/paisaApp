# PaisaTrack

**PaisaTrack** is a 100% offline personal income, expense, savings, budget, and monthly calendar Android app built with Kotlin, Jetpack Compose, Material 3, MVVM, and Room Database.

## Key Features

- **100% Offline & Private**: All financial records stay strictly inside your phone's local Room SQLite database. No Firebase, no cloud sync, no login, no ads, and no subscriptions.
- **Exact Paise-Precision Calculations**: Monetary values are stored as integer `Long` paise to prevent rounding drift.
  - `Monthly Savings = Monthly Income − Monthly Expenses`
  - `Monthly Closing Balance = Monthly Opening Balance + Monthly Income − Monthly Expenses`
  - `Next Month Opening Balance = Previous Month Closing Balance`
  - `Total Available Balance = Initial Capital + All Income − All Expenses`
  - Carried-forward balances are never double-counted as income.
- **Interactive Monthly Calendar**: Displays every day of the month with daily income totals in green, daily expense totals in red, today's highlight, transaction indicators, and tap-to-view Date Details with quick Add/Edit/Delete actions.
- **Home Dashboard**: Six key metric cards (Total Available Balance, Opening Balance, Monthly Income, Monthly Expenses, Monthly Savings, Monthly Budget Remaining), quick Add Income/Expense actions, Income vs. Expense bar summary, budget alerts, and recent transactions.
- **Transaction History**: Separate Expense History and Income History tabs with search, date filter, category filter, payment method filter, monthly totals, and edit/delete actions.
- **Reports & Analytics**: Monthly and Yearly reports, previous-month comparison deltas, Category-wise Expense Donut chart, Daily Spending bar chart with Highest Spending Day highlight, Income vs. Expense grouped bar chart, and Monthly Savings Trend line chart.
- **Monthly Budget System**: Per-month spending limits with optional default carry-over, usage percentage, 80% warning banner, and 100% exceeded alert.
- **Settings & Data Safety**: Edit Opening Capital, change currency (₹ INR default), Light/Dark/System themes, Export to CSV, Full Local Backup (JSON), and Restore Backup with preview confirmation.
- **Optional GitHub Releases APK Updater**: Configure your own public GitHub Releases URL (or direct HTTPS `.apk` URL) in Settings. Internet is only accessed when you explicitly tap **Download Latest APK**.

## Open & Run in Android Studio

1. Open the project folder in **Android Studio**.
2. Click **Sync Project with Gradle Files**.
3. Select your connected Android phone or emulator (Android 8.0 / API 26 or newer).
4. Click **Run** to build and install PaisaTrack.

## Building Debug & Release APKs via GitHub Actions

A workflow is included at `.github/workflows/android-build.yml`:
- Runs on **JDK 21 (Temurin)**, which is required by Robolectric 4.16.1 when testing against Android SDK 36 (app bytecode targets Java 17 compatibility).
- Automatically restores `debug.keystore` from `debug.keystore.base64` (or generates a standard debug keystore via `keytool`) so `:app:validateSigningDebug` passes in CI without manual uploads.
- Every push runs unit tests and builds the **Debug APK** artifact (`PaisaTrack-debug-apk`).
- To sign release builds automatically, add `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` to your repository's **Settings → Secrets and variables → Actions**.
- Pushing a version tag (e.g. `v1.0.0`) automatically attaches the APKs to a new GitHub Release, which works directly with the in-app **Download Latest APK** button.

## Configuring "Download Latest APK"

The default updater URL is pre-configured to your GitHub Releases page:

`https://github.com/mishrainfotech2022-netizen/paisaApp/releases`

1. Push the project to that repository and publish a release (for example by pushing tag `v1.0.0`, which triggers `.github/workflows/android-build.yml`).
2. In the app, tap **Settings → App Updates → Download Latest APK**.
3. You can also change this URL anytime via **Configure GitHub Releases URL**.
