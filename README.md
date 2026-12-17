# DataWatch

A private, offline Android app that tracks mobile data usage against your own plan. Built with Kotlin and Jetpack Compose. Android 10+ (minSdk 29).

No accounts, no ads, no analytics — and no `INTERNET` permission at all, so the app cannot send anything anywhere.

**Download:** grab the installable APK from [Releases](https://github.com/raiku-cmyk/datawatch/releases/latest) (debug-signed, Android 10+), or build it yourself below.

| Home | Per-app usage | History |
|---|---|---|
| ![Home](shots/26-demo-250mb.jpg) | ![Apps](shots/04-apps.jpg) | ![History](shots/05-history.jpg) |

| Alerts | Settings | Quick Settings tile |
|---|---|---|
| ![Alerts](shots/10-alerts.jpg) | ![Settings](shots/07-settings.jpg) | ![Tile](shots/08-qs-tile.jpg) |

Plan setup accepts **MB** (default) or **GB**: ![Plan setup](shots/21-plan-mb.jpg)

## Features

- **Plan setup** — data limit in **MB** (default) or **GB**, with a one-tap unit switch, start date, and validity: Daily, Monthly (anchored on the start day, clamped in shorter months) or a custom number of days.
- **Dashboard** — used today, used this period, remaining, days left, suggested daily budget, progress bar and a 7-day usage chart.
- **Per-app usage** — icon, name and mobile data per app, sorted highest to lowest, with Today / Last 7 days / Plan period filters, a donut breakdown and a "Today" detail view.
- **Quick Settings tile** — shows remaining data and today's usage (`Data 700M left` / `304M today`), refreshed every time the panel is opened; tapping opens the app.
- **Ongoing notification** — silent, with a progress bar and the same numbers, as a fallback for phones that hide tile subtitles.
- **Alerts** — notifications at 50 %, 80 % and 100 % of the plan limit, once per threshold per period.
- **History** — daily bar chart for the last 30 days, stored on the device.
- **Diagnostics** — compares the app's device total, the sum of per-app usage and the unattributed remainder, and links straight to Android's built-in data usage screen.

## How it reads usage

- **Device total:** `NetworkStatsManager.querySummaryForDevice(TYPE_MOBILE, …)` — the same system counters Android's own data usage screen is built on.
- **Per-app usage:** `NetworkStatsManager.querySummary(TYPE_MOBILE, …)`, summed per UID.
- **Mobile only — Wi-Fi is never queried.** Wi-Fi calling and Wi-Fi-offloaded traffic are not part of a mobile plan's counters.
- `NetworkTemplate` is `@SystemApi`, so the app uses the public `(networkType, subscriberId)` entry points. Different phones expect `null` or `""` as the subscriber id, and a wrong id returns **0 rather than an error** — so every strategy (device summary, user summary, per-UID summary, `null` and `""`) is queried and the largest answer is used. The same applies per app. If a phone still reports 0, **Settings → Diagnostics** shows the source that answered.
- The plan total is never allowed to read lower than the sum of the app rows when the kernel providers disagree by a few KB.
- Uninstalled apps, hotspot/tethering (`UID -5`), system UIDs and work-profile UIDs are each merged into a single row. Apps sharing a UID are grouped and counted once.
- Anything the device total has that per-app buckets don't assign is shown as **Other / unattributed** so totals reconcile.

### What it can still miss (be aware)

- **Not real-time.** Android flushes NetworkStats in batches, and DataWatch reads them on open, on tile open and hourly. A number can lag the live counter by a few KB and alerts can be up to an hour late.
- **Dual SIM.** The public API's `null` subscriber id may cover only the default data SIM. DataWatch does not ask for phone permissions to read SIM serials, so usage on a second SIM can be missing on some phones. Compare with Settings → SIM → App data usage.
- **OEM skins / unusual subscriber ids.** If a manufacturer's NetworkStats rejects every public strategy, the device total stays at 0 and Diagnostics shows an error note.
- **Before install / after reboot.** Android keeps daily NetworkStats buckets for roughly 90 days, so a plan period that started before you installed DataWatch is still read. Our own 30-day history file only keeps what has been synced since install.
- **Carrier billing differences.** Zero-rated/free data, carrier rounding and operator-side cycle times are not known to the app; the plan limit and cycle are the ones you enter.

## Battery

Nothing polls. Usage is refreshed when the app is opened, when the tile panel opens, and once an hour through a `WorkManager` job (no foreground service, no wake locks, no network). That means alerts can arrive up to about an hour late — the deliberate trade-off for not keeping a service alive.

## Data source: live by default

DataWatch reads real `NetworkStatsManager` numbers by default (`LIVE` chip on the Home plan card). Granting **Usage Access** on the first screen is all it needs.

**Demo data** is an opt-in preview for devices without mobile traffic (for example an emulator). Choosing **"Skip for now — explore with demo data"** on the permission screen turns it on for the first plan; you can toggle it any time in **Settings → Demo data**. App names and icons are real; only the byte counts are synthetic. The chip shows `DEMO` when it is on.

Amounts are displayed in **MB and up** (decimal: 1 GB = 1,000,000,000 bytes); anything below 1 MB is shown as a fraction of an MB (e.g. `0.03 MB`).

## Build

Requirements: JDK 17 and the Android SDK (platform 36, build-tools 36).

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or open the folder in Android Studio and run the `app` configuration.

On first launch the app walks through granting **Usage Access** (Settings → Special app access → Usage access → DataWatch). Without it, `NetworkStatsManager` returns nothing.

## Notes on comparing with Android's data usage screen

Both read the same kernel counters, so numbers land within a few MB once the period matches.

- Android's screen follows your carrier's billing cycle; DataWatch follows the start date and validity you set.
- The device summary and the sum of per-app rows come from different kernel accounting providers and can differ by a few KB. DataWatch uses the larger of the two and shows any positive gap as **Other / unattributed** instead of hiding it.
- Size units are decimal (1 GB = 1,000,000,000 bytes), matching Android Settings.
- OEM skins (One UI, HyperOS, ColorOS) may keep their own numbers; compare against Settings, not the OEM widget.
- Existing installs from v1.0 that never explicitly toggled Demo data switch to live tracking automatically on upgrade.

## Project layout

```
app/src/main/java/dev/nischal/datawatch/
├── core/        period math, byte/date formatting, Usage Access check
├── data/        NetworkStats sources, app/UID resolver, plan store, history store, repository, demo data
├── notify/      channels, ongoing notification, threshold alerts
├── tile/        DataTileService (Quick Settings tile)
├── work/        hourly WorkManager refresh
└── ui/          theme, shared components and the five Compose screens
```

## Status

Verified on an Android 16 emulator: onboarding through the real Android Usage Access screen, MB/GB plan entry and unit conversion, live `NetworkStatsManager` path by default (largest-answer strategy selection, diagnostics reconciling device total and app sum), merged system/removed-app rows, demo toggle, per-app list, history, alert at 80 %, ongoing notification and the Quick Settings tile. Not yet verified on a physical phone (OEM subscriber-id quirks, dual SIM, real tethering buckets, Doze timing, reboot persistence).
