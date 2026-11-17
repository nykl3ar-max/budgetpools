# Budgetpools

Budgetpools is a local-first budgeting app for Android. It organises a monthly budget into freely defined pools, records income, expenses and savings, and keeps cash separate from account money. All data stays on the device.

The app is written in Java against the Android framework only. It has no third-party runtime dependencies, no analytics, no advertising and no background services.

Current release: **v1.0.2** (Android 7.0 and newer)

## Offline by design

- All data is stored in a local SQLite database on the device.
- Nothing is uploaded, synchronised or shared automatically.
- The only network request in the entire app is the manual update check in the settings, and it runs only after the user taps "Check for updates".
- No account, no sign-up, no cloud.

## Features

### Budget pools
- Create any number of pools, each with a name, a monthly budget and its own accent colour.
- Every pool shows the remaining amount, the percentage still available and a progress bar with a subtle warning colour when a pool is low or empty.
- Move money between pools, adjust budgets and correct the current balance at any time.
- Choose per pool, or globally, whether remaining money is carried into the next financial month or the pool is reset to its standard budget.

### Total budget
- The total budget aggregates all pools and has its own selectable colour together with the same amount, percentage and progress bar display.

### Income
- Either a fixed monthly income that is credited automatically at the start of each financial month, or manual income entries each month.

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

Navigation is limited to four tabs: Start, Records, Fixed costs and Settings. The start screen is the single hub. It shows the greeting, the total budget with all three values, quick actions for a new entry and a transfer, the cash balance, the pools and the recent activity. A pool is opened with a tap and offers its detail and actions in one place, instead of showing four separate links on every card.

All booking types (expense, income, saving, cash in, cash out, transfer) are handled by one form. The type chips inside that form show or hide only the fields that are needed, so a booking is two taps away from the start screen. A floating button on the start and records screens opens that form from anywhere.

To make the state readable at a glance:

- Every pool and the total budget carry a status label: on track, low below 20 percent, empty at zero.
- Amounts use tabular figures so columns align, and the progress bars show the remaining share directly under the figures.
- The total card adds three headline figures: available per remaining day, income this month and expenses this month.
- The records screen shows income, expenses and savings for the selected period above the list, and groups entries by day with the daily net amount.
- Pool cards use a border in their own colour, so a pool can be recognised without reading the name.

## Installation

1. Download `Budgetpools-v1.0.2.apk` from the releases page.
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
