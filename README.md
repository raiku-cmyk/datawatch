# DataWatch

A private, offline Android app that tracks mobile data usage against your own plan. Built with Kotlin and Jetpack Compose. Android 10+ (minSdk 29).

No accounts, no ads, no analytics — and no `INTERNET` permission at all, so the app cannot send anything anywhere.

**Download:** grab the installable APK from [Releases](https://github.com/raiku-cmyk/datawatch/releases/tag/v1.0) (debug-signed, Android 10+), or build it yourself below.

| Home | Per-app usage | History |
|---|---|---|
| ![Home](shots/03-home.jpg) | ![Apps](shots/04-apps.jpg) | ![History](shots/05-history.jpg) |

| Alerts | Settings | Quick Settings tile |
|---|---|---|
| ![Alerts](shots/10-alerts.jpg) | ![Settings](shots/07-settings.jpg) | ![Tile](shots/08-qs-tile.jpg) |

## Features

- **Plan setup** — data limit (GB), start date, and validity: Daily, Monthly (anchored on the start day, clamped in shorter months) or a custom number of days.
- **Dashboard** — used today, used this period, remaining, days left, suggested daily budget, progress bar and a 7-day usage chart.
- **Per-app usage** — icon, name and mobile data per app, sorted highest to lowest, with Today / Last 7 days / Plan period filters, a donut breakdown and a "Today" detail view.
- **Quick Settings tile** — shows remaining data and today's usage (`Data 700M left` / `304M today`), refreshed every time the panel is opened; tapping opens the app.
- **Ongoing notification** — silent, with a progress bar and the same numbers, as a fallback for phones that hide tile subtitles.
- **Alerts** — notifications at 50 %, 80 % and 100 % of the plan limit, once per threshold per period.
- **History** — daily bar chart for the last 30 days, stored on the device.
- **Diagnostics** — compares the app's device total, the sum of per-app usage and the unattributed remainder, and links straight to Android's built-in data usage screen.

## How it reads usage

- `NetworkStatsManager.querySummaryForDevice(TYPE_MOBILE, …)` for device totals.
- `NetworkStatsManager.querySummary(TYPE_MOBILE, …)` for per-UID usage.
- Mobile only — Wi-Fi is never queried.
- `NetworkTemplate` is `@SystemApi`, so the app uses the public `(networkType, subscriberId)` entry points and tries `null` then `""` as the subscriber id, remembering the first strategy that works on the device.
- Uninstalled apps (UIDs that no longer resolve) and hotspot/tethering (`UID -5`) get their own rows. Apps sharing a UID are grouped and counted once.
- Anything NetworkStats doesn't assign to an app is shown as **Other / unattributed** so totals reconcile.

## Battery

Nothing polls. Usage is refreshed when the app is opened, when the tile panel opens, and once an hour through a `WorkManager` job (no foreground service, no wake locks, no network). That means alerts can arrive up to about an hour late — the deliberate trade-off for not keeping a service alive.

## Demo mode

On first launch **Demo data** is on, so the UI is populated on devices without mobile traffic (for example an emulator). App names and icons are real; only the byte counts are synthetic. Turn it off in **Settings → Demo data** to read real `NetworkStatsManager` numbers. The header chip shows `DEMO` or `LIVE`.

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
- The sum of per-app rows is usually a little lower than the device total (tethering, UID 0/kernel, removed apps, VPN). DataWatch shows that gap as **Other / unattributed** instead of hiding it.
- Size units are decimal (1 GB = 1,000,000,000 bytes), matching Android Settings.
- OEM skins (One UI, HyperOS, ColorOS) may keep their own numbers; compare against Settings, not the OEM widget.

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

Verified on an Android 16 emulator: onboarding, real `NetworkStatsManager` path, per-app list, history, alert at 80 %, ongoing notification and the Quick Settings tile. Not yet verified on a physical phone (OEM subscriber-id quirks, dual SIM, real tethering buckets, Doze timing, reboot persistence).
