# Budgetpools

[Deutsche Version](README.md)

Budgetpools is a budgeting app for Android that works without an account and without an internet connection. You split your monthly money into pools – groceries, fuel, leisure and so on – and book every expense straight out of the matching pool. That way you always know how much is left in each area instead of reconciling at the end of the month.

Current version: **1.0.10** (Android 7.0 or newer)

## Installation

1. Download `Budgetpools-v1.0.10.apk` from the [releases page](https://github.com/nykl3ar-max/Budgetpools/releases/latest).
2. Android asks once whether the app may be installed from that source.
3. Install and open it.

An update replaces the old version and keeps your data.

## What it does

- **Pools**: as many budgets as you like, each with its own name and colour. Every card shows the remaining amount and a bar that changes colour with the spending.
- **Traffic light**: green while more than 30 % is left, amber for the last 30 %, blue at exactly 0.00 and red only once you spent more than planned.
- **Quick booking**: “- Expense” right on the pool card, type the amount, done. The dialog previews what will be left.
- **Fixed costs**: rent, electricity, subscriptions – deducted at the start of the month or ticked off by hand. Amounts stay editable.
- **Cash**: a separate balance next to the account.
- **Entries**: by month or all time, with search, filters and full editing.
- **Backup**: JSON for everything, CSV for the entries. Both stay on the device.
- **App lock**: optional device PIN or fingerprint.

On first start a four-step assistant walks through name, income, fixed costs and pools. It can be reopened from the settings at any time.

## Languages

German, English and Polish. The app always starts in German; switch it in the assistant or the settings and the interface changes immediately.

## Updates

The settings offer a daily, weekly, monthly or no automatic check for a new version, weekly by default. When one is found, a notification appears. Tapping “Check for updates” downloads the newest version into the app and opens the installer; if the permission for that is missing, Android asks and the installation continues afterwards.

Always the newest version is downloaded, never an intermediate one.

## Your data

Everything stays on the phone. No account, no cloud, no analytics, no ads. The app uses the network only for the update check, and that runs only when you tap it or the chosen interval is due.

A backup is worth it before uninstalling, because that deletes the database.

## About this version

This release fixes manually planned income being reported as missing after the assistant, and fixed costs without a pool demanding a pool when ticked off. Polish is part of the release APK again.
