First public build of **DataWatch** — an offline mobile data usage tracker for Android 10+.

### Download
- **DataWatch-1.0-debug.apk** — debug-signed, installable on any Android 10+ phone (arm64, armv7, x86, x86_64). To install, copy it to your phone and allow "install unknown apps", or use `adb install -r DataWatch-1.0-debug.apk`.

### Highlights
- Plan setup with Daily / Monthly / custom validity
- Dashboard with period usage, remaining data, daily budget, 7-day chart
- Per-app usage with Today / 7 days / Plan filters and real app icons
- 30-day history chart stored on-device
- Alerts at 50% / 80% / 100% and an optional silent ongoing notification
- Quick Settings tile showing remaining data and today's usage
- **Demo data** enabled by default for previewing on an emulator; turn it off in Settings to read real `NetworkStatsManager` numbers
- No `INTERNET` permission, no accounts, no ads, no analytics

### Notes
- This is a debug build, not a Play Store release; it is not signed with a release key.
- Verified on an Android 16 emulator, including the real NetworkStats path. Not yet verified on a physical phone (OEM subscriber-id quirks, dual SIM, real tethering buckets, Doze timing).
- First launch requires granting **Usage Access** (Settings → Special app access → Usage access → DataWatch).
