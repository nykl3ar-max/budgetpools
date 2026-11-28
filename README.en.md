# Budgetpools

[Deutsche Version](README.md)

A trilingual, fully offline budgeting app for Android built on the envelope principle: the monthly money is split into freely defined pools, expenses are booked straight out of the matching pool, and cash is kept separate from account money. All data stays on the device.

The app is written in Java directly against the Android framework. It has no third-party runtime dependencies, no tracking, no advertising and no background services.

Current release: **v1.0.9** (Android 7.0 and newer)

## Languages

- German, English and Polish, fully translated.
- On first start and in the setup wizard the language is always German, regardless of the system language.
- The switcher "Deutsch | English | Polski" sits in the top right of setup step 1 and in the settings, and changes the interface immediately.

## Offline by design

- All data lives in a local SQLite database on the device.
- Nothing is uploaded, synchronised or shared automatically.
- The only network requests in the entire app belong to the manual update check in the settings: read the latest release and, after confirmation, download its APK. Nothing runs in the background, not even a check at startup.
- No account, no sign-up, no cloud.

## Features

### Budget pools
- Any number of pools, each with a name, a monthly budget and its own accent colour.
- Every pool card shows the remaining amount large, the budget next to it, a status badge and a progress bar.
- Traffic light on the remaining amount: green "On track" (more than 30 % left), amber "Running low" (1–30 %), blue "Spot on" at exactly 0.00, red "Over budget" below zero.
- A "- Expense" button sits right on the card and opens the expense dialog with this pool preselected.
- Tapping the card opens the details: past expenses, change the budget, move money between pools, delete the pool.
- An optional savings goal per pool, for example for a reserve or a holiday.
- Per pool or globally, choose whether leftover money carries into the next financial month or the pool resets to its standard budget.

### Setup
- Four steps with a progress bar: basics and language, income, fixed costs, pools.
- Step 1: language, optional first name for the greeting, currency (EUR by default) and the start day of the financial month (day 1 by default).
- Step 2: monthly income, either carried over automatically every month or entered manually.
- Step 3: fixed costs with name, amount and mode, plus a live line "income − fixed costs = X free for your pools".
- Step 4: suggestions for groceries, tobacco, fuel, drugstore, leisure, clothing and reserve, free names, a budget and an optional "already spent this month". A permanent line shows "available after fixed costs | planned in pools | not yet planned (buffer)".
- Reachable at any time through "Open the monthly planning / setup wizard" in the settings.

### Start
- Time-of-day greeting with the name, the financial month and the days left.
- Card "Total still available" (pool balances plus free buffer), "Per day left" on the right, and income, fixed costs and free buffer below.
- A task card only while income is missing or manual fixed costs are open; it disappears once everything is done.
- Pools, a cash card with "+ Cash in" and "- Cash out", and the latest entries.

### Recording an expense
- Large amount field with a decimal keypad, pool preselected and switchable.
- Live preview under the amount, for example "Groceries afterwards: 112.50 left", coloured by the traffic light.
- Optional note, payment method account/card or cash, and a date (today by default). Cash also creates a cash entry.

### Entries
- Month selector with arrows and a "All time" toggle.
- A summary of income | expenses | fixed costs and a distribution strip showing how much each pool consumed.
- Search by note, pool or amount, plus filter chips for all, expenses, income, fixed costs, cash and individual pools.
- A list grouped by date; tapping opens edit or delete, and the pool balance updates immediately.

### Fixed costs
- A card with total fixed costs, already paid and still open.
- Each item has a checkbox on the left: ticking books the amount immediately and deducts it, unticking cleanly reverses the deduction.
- The amount stays editable at any time.
- No duplicated income: income is managed centrally.

### Cash
- A separate cash balance with its own cash-in and cash-out records, independent of the pools.

### Categories
- Presets: fuel, groceries, tobacco, leisure, subscriptions, clothing, drugstore, reserve.
- Presets can be hidden and shown again; own categories can be created, renamed and deleted.

### Settings
- Language (Deutsch / English / Polski), name, currency, appearance (dark / light / system), start day of the financial month, app lock via device PIN or biometrics.
- Income, the rollover rule and the setup wizard.
- Data: export and import a JSON backup, export all entries as CSV, reset all data with two confirmations.
- About: version and "Check for updates".
- Category management and optional reminders for due fixed costs (19:00).

## Design

- Background #0D0F12, cards #161A20 with a 1dp border #262C36, 16dp radius and 16dp padding.
- Inputs and secondary buttons #1E242D, primary text #F3F5F8, secondary text #949EAE.
- Traffic light: green #2ECC71, amber #F59E0B, blue #38BDF8, red #EF4444.
- Dark mode is the default; light and system default are available.
- Amounts use tabular figures, the remaining amount is large and bold (22–26sp) with the budget small next to it.
- All money is stored and calculated as integer cents, so exactly 0.00 stays exactly 0 cents.
- Percentages carry exactly one percent sign, no emojis, single-colour icons only.

## Structure

Four tabs:

1. **Start** answers "where do I stand right now" and covers the current financial month only.
2. **Entries** is the monthly and all-time review with search and filters.
3. **Fixed costs** manages the monthly obligations.
4. **Settings** bundles language, planning, data and updates.

Income, expenses, savings, cash and transfers all use one form whose type chips show only the fields that are needed.

## Installation

1. Download `Budgetpools-v1.0.9.apk` from the releases page.
2. Allow installation from unknown sources for the file manager or browser you use.
3. Open the APK and install it.

Later versions can also be installed through the update check in the settings. An existing installation is updated in place as long as later releases are signed with the same key.

## Building from source

Requirements: JDK 17 and Android SDK platform 34 with build tools 34.0.0.

```
./gradlew assembleRelease
```

The build expects a release keystore at `keystore/budgetpools-release.jks` with the alias `budgetpools`. Passwords can be supplied through `BP_KEYSTORE_PASSWORD`, `BP_KEY_PASSWORD` and `BP_KEY_ALIAS`. The keystore is not part of the repository; keep a personal copy, because future updates must be signed with the same key.

The result is written to `app/build/outputs/apk/release/app-release.apk`.

## Project layout

```
app/src/main/java/com/budgetpools/app    application source
app/src/main/res/values                 English texts
app/src/main/res/values-de              German texts
app/src/main/res/values-pl              Polish texts
app/src/main/res/values-night           dark theme
```

Main components:

- `Db` – local SQLite storage for settings, pools, entries, fixed costs and categories.
- `MonthEngine` – financial month calculation, rollover and automatic bookings.
- `MainActivity` and the screen classes – one activity, programmatic views, no layout inflation.
- `Backup` – JSON export and import.
- `Csv` – semicolon separated export of all entries.
- `Reminders` and `ReminderReceiver` – the optional daily notification at 19:00.
- `UpdateChecker` – the manual release check, the APK download and the hand-over to the system installer.
- `ApkProvider` – read-only access to the downloaded APK for the installer.

## Update check

The settings let you choose whether the app looks for a new version daily, weekly, monthly or never (default: weekly). The check runs in the background without a dialog and announces a new version as a notification; tapping it opens the app and starts the update flow.

"Check for updates" downloads the newest version into the app and then opens the Android installer:

- Always the newest release is downloaded, never an intermediate version.
- When the "install unknown apps" permission is missing, the app asks for it and continues the installation automatically afterwards.
- The file is stored in the app cache and handed to the installer through the app's own content provider; nothing is ever installed silently.

Notifications need permission from Android 13 on; the app asks for it as soon as an interval is enabled.

### Testing notifications (tool outside the app)

`tools/notify-test.sh` builds and installs the debug variant `com.budgetpools.app.debug`, grants the notification permission and fires the real update notification. `--system` posts a plain system notification instead, `--status` shows channels and permissions. The test receiver exists only in the debug build; the release APK does not contain it.

## Privacy

Budgetpools stores data only in its private app directory. Uninstalling the app removes the database. Use the backup function before uninstalling if the data is needed later.
