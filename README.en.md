# Budgetpools

[Deutsche Version](README.md)

A budgeting app for Android that works without an account and without an internet connection. You split your monthly money into pools and book expenses straight out of them.

**Download:** [latest version](https://github.com/nykl3ar-max/Budgetpools/releases/latest)

## Version 2.1.0

- “New entry” is the single entry point: expense, income, saving, transfer and cash in one sheet.
- Entries can be edited; deleting one also removes its cash counterpart.
- Expenses without a pool come straight from the free money: the start screen subtracts them, the list marks them “No pool”.
- Deleting a pool keeps linked fixed costs and makes them open again; transfers are unwound on the surviving side.
- Editing a fixed cost that was already booked removes the old booking instead of letting the two drift apart.
- Calmer interface: neutral greys, one accent colour with white text, hairlines instead of stacked cards, slimmer sheets, no animated setup background.
- A double tap on save no longer books twice. Existing data is kept (database v7).

## Version 2.0.0

- A new interface from scratch: one accent colour, six type sizes, hairline cards instead of shadows, a single primary action per page.
- Three-step setup: language and name, income, pools with a live total. Fixed costs are added later inside the app.
- Fixed start screen order: daily budget, pools, open fixed costs, cash and the latest entries.
- Entries with a month bar, search, filters and a collapsible per-pool breakdown.
- Settings on a single page in three groups; the start-page configurator and density switch are gone.
- Every form is a clean sheet, still without an account or an internet connection.

## Version 1.1.3

- Setup cleaned up: no explainer cards, four progress segments, a fixed continue button at the bottom, language and name up front.
- Start screen: pools live in one card with a row per pool, thin bar and status; “New pool” is the only action in the empty list.
- Without income the start screen shows 0.00 and a clear hint instead of a placeholder.
- Navigation sits above the gesture bar, system bars match the app colour.
- Export and import removed completely, including CSV. Resetting data restarts the app.

## Version 1.1.1

- Export and import removed. The CSV export stays.
- Forms stay fully visible with the keyboard open, including cancel and save.
- Data, settings and the custom start screen survive every update; the setup assistant does not reappear.
- The month rollover no longer runs backwards after changing the start day of the financial month.

## Version 1.1.0

- The start screen is built from widgets now: overview, actions, pools, open fixed costs, cash and activity. Each one can be switched on or off and reordered with arrows, including a preview and a reset.
- Cash can be switched off in settings. Card, buttons, payment type and filter disappear; existing entries are kept.
- New design: calm surfaces, one accent colour out of four, compact density and icon navigation.
- Forms slide up as bottom sheets, tab changes cross-fade, widgets appear with a stagger.
- Settings in three short sections: General, Planning, and Data & app.
- German, English and Polish complete.

## Version 1.0.11

- New short guide on the start screen explaining the idea in three lines, dismissed with one tap.
- The setup assistant now has smooth transitions, an animated progress bar and touch feedback.
- Greeting and assistant address you by name.
- The start screen points out a pool that is running low.
- Smaller fixes around income and fixed costs.

## Version 1.0.10

- Manually planned income is now taken into account.
- Fixed costs without a pool can be ticked off without demanding a pool.
- Fixed costs are no longer deducted twice.
- Automatic fixed costs and automatic income no longer require a pool.
- Duplicate entries from the setup suggestions are prevented.

## Version 1.0.9

- Updates are downloaded in the app and handed to the installer.
- Configurable check interval: daily, weekly, monthly or never.
- Notification when a new version is available.
- Polish is part of the release build again.

## Older versions

The full list lives under [releases](https://github.com/nykl3ar-max/Budgetpools/releases).
