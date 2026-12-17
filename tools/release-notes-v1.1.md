**DataWatch v1.1** — live tracking by default, and the data scale now starts at MB.

### Download
- **DataWatch-1.1-debug.apk** — debug-signed, installable on any Android 10+ phone. Copy it to your phone and allow "install unknown apps", or use `adb install -r DataWatch-1.1-debug.apk`.

### What changed
- **Live data is now the default.** New installs read real `NetworkStatsManager` numbers straight after you grant Usage Access. Demo data is opt-in — only the "Skip for now — explore with demo data" path turns it on, and it can be toggled any time in Settings.
- **Upgrading from v1.0:** if you never explicitly toggled Demo data, the app switches to live tracking automatically.
- **MB-first plan setup.** The data limit field starts in MB (e.g. `500` MB) with a one-tap **MB / GB** switch next to it. Switching units converts the entered value instead of resetting it. Default plan for new installs is 500 MB.
- **MB-up display scale.** Amounts are shown in MB and GB; values under 1 MB appear as a fraction of an MB (e.g. `0.03 MB`) instead of dropping to KB/B. The Quick Settings tile and notification follow the same rule.

### Notes
- This is a debug build, not a Play Store release; it is not signed with a release key.
- Verified on an Android 16 emulator: real Usage Access screen flow, MB/GB conversion, live data path, demo toggle, per-app usage, history, alerts, ongoing notification and Quick Settings tile. Not yet verified on a physical phone (OEM subscriber-id quirks, dual SIM, real tethering buckets, Doze timing).
- First launch requires granting **Usage Access** (Settings → Special app access → Usage access → DataWatch).
