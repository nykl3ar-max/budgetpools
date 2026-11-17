# Budgetpools

Budgetpools is a local-first budgeting app for Android. It organises a monthly budget into freely defined pools, records income, expenses and savings, and keeps cash separate from account money. All data stays on the device.

The app is written in Java against the Android framework only. It has no third-party runtime dependencies, no analytics, no advertising and no background services.

Current release: **v1.0.4** (Android 7.0 and newer)

## Offline by design

- All data is stored in a local SQLite database on the device.
- Nothing is uploaded, synchronised or shared automatically.
- The only network request in the entire app is the manual update check in the settings, and it runs only after the user taps "Check for updates".
- No account, no sign-up, no cloud.

## Features

### Budget pools
- Create any number of pools, each with a name, a monthly budget and its own accent colour.
- Every pool shows the remaining amount, how much of its budget is already spent as a percentage, and a bar that fills with the spent share.
- The bar and the status label use three colours: green while less than 70 percent is spent, yellow from 70 percent, red once the budget is exceeded.
- A pool can be linked to a category, for example groceries. Choosing that category in an entry then preselects the pool automatically.
- Move money between pools, adjust budgets and correct the current balance at any time.
- Choose per pool, or globally, whether remaining money is carried into the next financial month or the pool is reset to its standard budget.

### Total budget
- The total budget aggregates all pools and has its own selectable colour together with the same amount, percentage and progress bar display.

### Income
- Either a fixed monthly income that is credited automatically at the start of each financial month, or manual income entries each month.
- The model is chosen in the first-start setup and can be changed at any time in the settings.
- With manual income, the start screen shows whether the income for the current month has been entered and offers the entry directly.

### Fixed costs
- Record recurring expenses such as rent, electricity or subscriptions.
- Each item, or all items globally, can be deducted automatically from the income at the start of the month, or be marked as paid manually each month.

### Entries
- Income, expenses, savings and transfers between pools.
- Optional category, note and date for every entry.
- Delete an entry at any time; its amount is returned to the pool.

### Cash
- A separate cash balance with its own cash-in and cash-out records, independent of the pools.

### Categories
- Preset categories in German and English: Fuel, Groceries, Tobacco, Leisure, Subscriptions.
- Presets can be hidden and shown again; own categories can be created, renamed and deleted.

### Settings
1. Language: German or English, following the system language on first start.
2. Name: edit or remove the optional name used in the greeting.
3. Currency: EUR, USD, CHF, GBP, JPY, CAD, AUD, SEK, NOK, DKK, PLN, TRY.
4. Appearance: light, dark or system default.
5. Start day of the financial month: any day from 1 to 31.
6. Local backup: export all data into one JSON file and restore it again.
7. App lock: optional device PIN, pattern or biometric check when opening the app.
8. Category management.
9. Rollover rule for pools, globally or per pool.
10. Delete all data, protected by two confirmations.
11. Installed version and a manual GitHub release check.

## Interface

The interface is deliberately plain: flat surfaces, one accent colour per element, no gradients, no illustrations, no emojis. Light and dark themes use the same layout.

### Structure

Navigation is limited to four tabs and each tab has one job.

1. **Start** answers "where do I stand right now". It covers the current financial month only: greeting, days left, total budget with amount, percentage, bar and status, three headline figures, quick actions, the pools, cash, what is still open in fixed costs, and the latest bookings.
2. **Records** is the monthly review. It shows one financial month at a time with a month selector, key figures for that month, a breakdown of expenses by category, a type filter and the entries grouped by day.
3. **Fixed costs** handles the monthly obligations: total, automatic and manual items, the global deduction rule, the income rule, and the mark-as-paid flow.
4. **Settings** holds language, name, currency, appearance, month start day, backup, app lock, categories, rollover and the update check.

The screen flow follows the month: start it with income and fixed costs, book day to day from the start screen, review the month in records, and let the rollover rule carry or reset what is left.

All booking types (expense, income, saving, cash in, cash out, transfer) are handled by one form. The type chips inside that form show or hide only the fields that are needed, so a booking is two taps away from the start screen. A floating button on the start and records screens opens that form from anywhere.

To make the state readable at a glance:

- Every pool and the total budget carry a status label driven by the spent share: on track, watch from 70 percent, over budget at 100 percent.
- Amounts use tabular figures so columns align, and the progress bars show the remaining share directly under the figures.
- The total card adds three headline figures: available per remaining day, income this month and expenses this month.
- The records screen shows income, expenses and savings for the selected month above the list, groups entries by day with the daily net amount, and ranks the month expenses by category with share bars.
- Earlier financial months can be reviewed with the month selector, including their figures and category breakdown.
- Open manual fixed costs are visible on the start screen with their count and sum, and can be booked in one step with "Pay all".
- Pool cards use a border in their own colour, so a pool can be recognised without reading the name.

## Installation

1. Download `Budgetpools-v1.0.4.apk` from the releases page.
2. Allow installation from unknown sources for the file manager or browser you use.
3. Open the APK and install it.

An existing installation is updated in place as long as later releases are signed with the same key.

## Building from source

Requirements: JDK 17 and Android SDK platform 34 with build tools 34.0.0.

```
./gradlew assembleRelease
```

The build expects a release keystore at `keystore/budgetpools-release.jks` with the alias `budgetpools`. The passwords can be supplied through the environment variables `BP_KEYSTORE_PASSWORD`, `BP_KEY_PASSWORD` and `BP_KEY_ALIAS`. The keystore is not part of the repository; keep a personal copy, because future updates must be signed with the same key.

The result is written to `app/build/outputs/apk/release/app-release.apk`.

## Project layout

```
app/src/main/java/com/budgetpools/app    application source
app/src/main/res/values                 English texts, light theme
app/src/main/res/values-de              German texts
app/src/main/res/values-night           dark theme
```

Main components:

- `Db` - local SQLite storage for settings, pools, entries, fixed costs and categories.
- `MonthEngine` - financial month calculation, rollover and automatic bookings.
- `MainActivity` and the screen classes - one activity, programmatic views, no layout inflation.
- `Backup` - JSON export and import.
- `UpdateChecker` - the single network call, triggered only from the settings.

## Update check

The app reads the latest release of this repository through the GitHub Releases API. GitHub requires authentication to read releases of private repositories, so an anonymous check from a device cannot return release data while the repository stays private. In that case the app reports that release information is not available, or that no connection exists. To enable live checks without publishing the source, point `UpdateChecker.REPO` at a public repository that only carries release assets, or make this repository public.

## Privacy

Budgetpools stores data only in its private app directory. Uninstalling the app removes the database. Use the backup function before uninstalling if the data is needed later.
