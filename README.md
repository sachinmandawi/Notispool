# Notispool

**Local Notification Vault • Deleted Message Recovery • Daily Summary**

Clean Material 3 notification history vault with Dark, Light, AMOLED, and dynamic Material themes. Every notification is stored locally on your device with zero analytics or trackers.

## Showcase

| 1. Chats Vault | 2. Read Without Blue Ticks | 3. Searchable Feed | 4. Contact Controls |
| :---: | :---: | :---: | :---: |
| <img src="showcase/1Notispool.png" width="200" alt="Notispool Local Notification Vault — Chats" /> | <img src="showcase/2Notispool.png" width="200" alt="Read Secretly — No Blue Ticks" /> | <img src="showcase/3Notispool.png" width="200" alt="Full Searchable History — Feed" /> | <img src="showcase/4Notispool.png" width="200" alt="Smart Contact Controls — Pin, Mute, Exclude" /> |

| 5. Per-App Saving | 6. Daily Summary | 7. Activity Insights | 8. Settings & Lock |
| :---: | :---: | :---: | :---: |
| <img src="showcase/5Notispool.png" width="200" alt="Control Every Single App — Opt-In Saving" /> | <img src="showcase/6Notispool.png" width="200" alt="Daily Summary Brief" /> | <img src="showcase/7Notispool.png" width="200" alt="7-Day Activity Insights" /> | <img src="showcase/8Notispool.png" width="200" alt="Customize & Protect — Biometric Lock & Themes" /> |

## Highlights
- **Chats** — Grouped conversations with `DELETED` indicators, offline read tracking without blue ticks, full `MessagingStyle` batch capture, and per-contact Pin / Mute / Exclude
- **Feed** — Full searchable history with `All / Deleted / Keywords` filters
- **Apps** — Opt-in per-app saving, mute-to-summary toggles, and shade auto-dismiss
- **Summary** — Daily summary schedule, 7-day activity stats, and category breakdown
- **Keywords & Ignore Words** — Priority keyword alerts plus spam/ignore blocklist filtering (`good morning`, `sale`, `promo`)
- **Backup & Data** — Export/import JSON & TXT backups locally and configure auto-clean
- **Vault Lock** — Biometric / PIN gate built in
- **Privacy** — Zero trackers, no `QUERY_ALL_PACKAGES`; `INTERNET` permission is used solely for manual GitHub release update checks

## Stack
Kotlin 2.0 • Jetpack Compose • Material 3 • Room (KSP) • WorkManager • BiometricPrompt

## Build
Push to `main` (GitHub Actions runs unit tests + builds APKs) or run locally with Android SDK 35 + JDK 17:
```bash
./gradlew testDebugUnitTest assembleDebug
```
