# Notispool

**Local Notification Vault • Deleted Message Recovery • Daily Summary**

Clean Material 3 notification history vault with Dark, Light, AMOLED, and dynamic Material themes. Every notification is stored locally on your device with zero analytics or trackers.

## Showcase

<table align="center">
  <tr>
    <td align="center" width="25%"><img src="showcase/1Notispool.png" width="200" alt="1. Notispool — Local Notification Vault" /></td>
    <td align="center" width="25%"><img src="showcase/2Notispool.png" width="200" alt="2. Read Secretly — No Blue Ticks" /></td>
    <td align="center" width="25%"><img src="showcase/3Notispool.png" width="200" alt="3. Full Searchable History — Feed" /></td>
    <td align="center" width="25%"><img src="showcase/4Notispool.png" width="200" alt="4. Smart Contact Controls — Pin, Mute, Exclude" /></td>
  </tr>
  <tr>
    <td align="center" width="25%"><img src="showcase/5Notispool.png" width="200" alt="5. Control Every Single App — Opt-In Saving" /></td>
    <td align="center" width="25%"><img src="showcase/6Notispool.png" width="200" alt="6. Daily Summary Brief" /></td>
    <td align="center" width="25%"><img src="showcase/7Notispool.png" width="200" alt="7. 7-Day Activity Insights" /></td>
    <td align="center" width="25%"><img src="showcase/8Notispool.png" width="200" alt="8. Customize & Protect — Biometric Lock & Themes" /></td>
  </tr>
</table>

## Highlights
- **Chats** — Grouped conversations with `DELETED` indicators, offline read tracking without blue ticks, full `MessagingStyle` batch capture, and per-contact Pin / Mute / Exclude
- **Feed** — Full searchable history with `All / Deleted / Keywords` filters
- **Apps** — Opt-in per-app saving, mute-to-summary toggles, and shade auto-dismiss
- **Summary** — Daily summary schedule, 7-day activity stats, and category breakdown
- **Keywords & Ignore Words** — Priority keyword alerts plus spam/ignore blocklist filtering (`good morning`, `sale`, `promo`)
- **Backup & Data** — Export/import JSON & TXT backups locally, Trash Bin (7-day Undo), and auto-clean
- **Vault Lock** — Biometric / PIN gate built in
- **Privacy** — Zero trackers, no `QUERY_ALL_PACKAGES`; `INTERNET` permission is used solely for manual GitHub release update checks

## Stack
Kotlin 2.0 • Jetpack Compose • Material 3 • Room (KSP) • WorkManager • BiometricPrompt

## Build
Push to `main` (GitHub Actions runs unit tests + builds APKs) or run locally with Android SDK 35 + JDK 17:
```bash
./gradlew testDebugUnitTest assembleDebug
```

## Contributing
Pull requests, bug reports, and ideas are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md).

## License & Credits
Licensed under [GPL-3.0](LICENSE). Curated light/dark palettes and procedural wallpaper art are adapted from [AntiGem](https://github.com/antigem/antigem) (also available in [antigem-themes](https://github.com/sachinmandawi/antigem-themes)).
