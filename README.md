# Budgetpools

Dreisprachiger, vollständig offline arbeitender Budgetplaner nach dem Umschlag-Prinzip (Deutsch, English, Polski).
Alle Beträge werden intern in Cent gerechnet; die Ampel zeigt grün, amber, blau bei exakt 0,00 EUR und rot.

Budgetpools is a local-first budgeting app for Android. It organises a monthly budget into freely defined pools, records income, expenses and savings, and keeps cash separate from account money. All data stays on the device.

The app is written in Java against the Android framework only. It has no third-party runtime dependencies, no analytics, no advertising and no background services.

Current release: **v1.0.8** (Android 7.0 and newer)

## Offline by design

- All data is stored in a local SQLite database on the device.
- Nothing is uploaded, synchronised or shared automatically.
- The only network requests in the entire app belong to the manual update check in the settings: reading the latest release and, after confirmation, downloading its APK. Nothing runs in the background.
- No account, no sign-up, no cloud.

## Features

### Budget pools
- Create a pool in two steps: pick the purpose and enter the budget. The name follows the purpose and can be edited.
- Balance, month-end rule and colour sit under "More options", so the common case stays short.
- The first-start setup is a guided wizard in four steps: profile and period, income, fixed costs, and the first budgets. It can be reopened from the settings.
- A card on the start screen lists whatever is still missing until income, fixed costs and at least one category exist.
- Create any number of pools, each with a name, a monthly budget and its own accent colour.
- Every pool shows the remaining amount, how much of its budget is already spent as a percentage, and a bar that fills with the spent share.
- The bar and the status label follow the remaining amount: green while more than 30 percent is left, yellow in the last 30 percent, and red only when more was spent than planned. Landing exactly on zero counts as success, not as an overrun.
- The top card shows the budget of the month, the money not yet assigned to pools, and the total remaining amount.
- Every pool card carries an "+ Expense" button, so a purchase is one tap away.
- A pool can be linked to a category, for example groceries. Choosing that category in an entry then preselects the pool automatically.
- Move money between pools, adjust budgets and correct the current balance at any time.
- Choose per pool, or globally, whether remaining money is carried into the next financial month or the pool is reset to its standard budget.
- An optional savings goal per pool, for example for a reserve or a holiday, is kept under "More options".

### Total budget
- The total budget aggregates all pools and has its own selectable colour together with the same amount, percentage and progress bar display.

### Income
- Either a fixed monthly income that is credited automatically at the start of each financial month, or manual income entries each month.
- The model is chosen in the first-start setup and can be changed at any time in the settings.
- With manual income, the start screen shows whether the income for the current month has been entered and offers the entry directly.

### Fixed costs
- Record recurring expenses such as rent, electricity or subscriptions.
- Each item, or all items globally, can be deducted automatically from the income at the start of the month, or be marked as paid manually each month.
- Manual items carry a checkbox on the start screen and in the fixed cost tab. Ticking it books the amount immediately and deducts it from the budget, unticking removes that booking again.
- Amounts stay editable at any time, so a changed rent is one tap away.

### Entries
- Income, expenses, savings and transfers between pools.
- Optional category, note and date for every entry.
- Search by title, category or amount, and filter by type and by a single category.
- Delete an entry at any time; its amount is returned to the pool.
- An analysis block shows which share of the total budget went into each category.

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
6. Data: local backup as one JSON file with restore, and a CSV export of all entries.
7. App lock: optional device PIN, pattern or biometric check when opening the app.
8. Category management.
9. Rollover rule for pools, globally or per pool.
10. Optional local reminders: due manual fixed costs and a daily entry reminder, both at 19:00.
11. Delete all data, protected by two confirmations.
12. Installed version, a manual release check, and the download and installation of a newer version.

## Interface

The interface is deliberately plain: flat surfaces, one accent colour per element, no gradients, no illustrations, no emojis. Light and dark themes use the same layout.

### Structure

Navigation is limited to four tabs and each tab has one job.

1. **Start** answers "where do I stand right now". It covers the current financial month only and keeps five blocks apart: total budget with daily budget, the open tasks of the month with a checkbox per manual fixed cost, the categories with their budgets, the cash tile with its own buttons, and the latest entries. A setup card appears as long as income, fixed costs or categories are missing.
2. **Records** is the monthly review. It shows one financial month at a time with a month selector, key figures for that month, a breakdown of expenses by category, a type filter and the entries grouped by day.
3. **Fixed costs** handles the monthly obligations: total, automatic and manual items, the global deduction rule, the income rule, and the mark-as-paid flow.
4. **Settings** holds language, name, currency, appearance, month start day, backup, app lock, categories, rollover and the update check.

The screen flow follows the month: start it with income and fixed costs, book day to day from the start screen, review the month in records, and let the rollover rule carry or reset what is left.

All booking types (expense, income, saving, cash in, cash out, transfer) are handled by one form. The type chips inside that form show or hide only the fields that are needed, so a booking is two taps away from the start screen. The round button on the start and records screens opens a short menu with expense, income and transfer instead of duplicating the same button twice.

To make the state readable at a glance:

- Every pool and the total budget carry a traffic light on the remaining amount: on track above 30 percent left, watch from 30 percent, "exactly on budget" at zero, over budget only below zero.
- Amounts use tabular figures so columns align, and the progress bars show the remaining share directly under the figures.
- The total card adds three headline figures: available per remaining day, income this month and expenses this month.
- The records screen shows income, expenses and savings for the selected month above the list, groups entries by day with the daily net amount, and ranks the month expenses by category with share bars.
- Earlier financial months can be reviewed with the month selector, including their figures and category breakdown.
- Open manual fixed costs are visible on the start screen with their count and sum, and can be booked in one step with "Pay all".
- Pool cards use a border in their own colour, so a pool can be recognised without reading the name.

## Installation

1. Download `Budgetpools-v1.0.8.apk` from the releases page.
2. Allow installation from unknown sources for the file manager or browser you use.
3. Open the APK and install it.

Later versions can also be installed from inside the app through the update check in the settings.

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
- `Csv` - semicolon separated export of all entries.
- `Reminders` and `ReminderReceiver` - the optional daily notification at 19:00.
- `UpdateChecker` - the manual release check, the APK download and the hand-over to the system installer.
- `ApkProvider` - read-only access to the downloaded APK for the installer.

## Update check

The app checks the latest release once per start and offers the download only when a newer version exists; the settings keep a manual check. The app reads the latest release from the release repository `nykl3ar-max/Budgetpools-releases`, with this repository as a fallback, compares the tag with the installed version and, if a newer version exists, downloads the APK and hands it to the Android installer.

- The file is downloaded into the app cache and passed to the system installer; the app never installs anything silently.
- Android 8 and newer needs the "install unknown apps" permission for Budgetpools once. When it is missing, the app opens the matching settings screen.
- The source code lives in `nykl3ar-max/Budgetpools`. The release repository `nykl3ar-max/Budgetpools-releases` only carries the release APKs, no source.

## Privacy

Budgetpools stores data only in its private app directory. Uninstalling the app removes the database. Use the backup function before uninstalling if the data is needed later.
