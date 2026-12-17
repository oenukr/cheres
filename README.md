# Cheres

[![Android CI](https://github.com/oenukr/financisto/actions/workflows/android.yml/badge.svg)](https://github.com/oenukr/financisto/actions/workflows/android.yml)

## About

**Cheres** is an open-source, privacy-first personal finance tracker for Android.

## Features

- Multiple accounts, multiple currencies
- Home currency and exchange rates
- Transfers with downloadable rates
- Scheduled & recurring transactions
- Split transactions
- Hierarchical categories with custom attributes
- Recurring budgets
- Projects and payees
- Filtering and reporting
- Cloud backup (Dropbox, Google Drive)
- Automatic daily backups
- QIF/CSV import/export

## History & Attribution

Cheres is forked from **Financisto** (originally created by Denis Solonenko) and modernized for current Android devices. Full Git commit history and upstream copyright/attribution notices are preserved in accordance with the GNU General Public License v2.0 only. See [NOTICE](NOTICE) for third-party and upstream attributions.

## Migrating from Financisto

Cheres remains compatible with `.backup` files exported from Financisto:

1. In Financisto, create a database backup (`.backup`).
2. Copy the `financisto/pictures` folder from external storage into `cheres/pictures` on the new device (Cheres also checks legacy `financisto/pictures` as a fallback when viewing existing receipts). If you have older transaction pictures stored in the old device's `Pictures` folder, copy those into the new device's `Pictures` folder as well.
3. In Cheres, open **Menu → Permissions**. If the **Storage** switch is off, turn it on and select the folder that contains the Financisto `.backup` file in the system folder picker. If the **Storage** switch is already on, you cannot change the folder here. Copy the `.backup` file into the backup folder that Cheres already uses.
4. If Cheres already contains data you want to keep, create a backup first via **Menu → Backup Database** — restoring replaces all existing data and does not create an automatic recovery backup.
5. Open **Menu → Restore Database** and select the Financisto `.backup` file.

## Licensing

This project is licensed under the GNU General Public License v2.0 only - see the [LICENSE](LICENSE) file for details.
