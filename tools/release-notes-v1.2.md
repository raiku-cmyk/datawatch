**DataWatch v1.2** — a more complete read of NetworkStats, and an honest per-app breakdown.

### Download
- **DataWatch-1.2-debug.apk** — debug-signed, installable on any Android 10+ phone. Copy it to your phone and allow "install unknown apps", or use `adb install -r DataWatch-1.2-debug.apk`.

### What changed
- **No more zero-byte subscriber mismatch.** A wrong subscriber id (`null` vs `""`) returns 0 bytes without an error. DataWatch now queries every public strategy (`querySummaryForDevice`, `querySummaryForUser` and `querySummary`, each with `null` and `""`) and uses the largest answer; per-app usage does the same and picks the map with the larger total.
- **Plan total never reads below the app list.** If the device summary and the sum of per-UID buckets disagree by a few KB, the larger value is used.
- **Per-app list fixed and merged honestly.** UIDs that resolve to the same thing (all system UIDs, removed-app UIDs, work-profile UIDs) are merged into one row — "Android system", "Uninstalled apps", "Other user / work profile" — instead of repeating "Uninstalled apps" several times. Hotspot stays its own row.
- **"Where it goes" donut fixed.** Top 4 apps, then "More apps" and "Other / unattributed" use one consistent denominator, so percentages always add up to 100% and match the list below.

### Notes
- This is a debug build, not a Play Store release; it is not signed with a release key.
- What is counted: mobile data only (Wi-Fi is never queried), via the same public NetworkStatsManager APIs Android Settings builds on. Not counted: Wi-Fi, and on some dual-SIM phones a second SIM's traffic (see README → "What it can still miss").
- Verified on an Android 16 emulator in live and demo modes. Not yet verified on a physical phone (OEM subscriber-id quirks, dual SIM, real tethering buckets, Doze timing, reboot persistence).
- First launch requires granting **Usage Access** (Settings → Special app access → Usage access → DataWatch).
