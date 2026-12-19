# Notispool

**Local Notification Vault • Deleted Message Recovery • Daily Summary**

Clean Material 3 notification history vault with Dark, Light, AMOLED, and dynamic Material themes. Every notification is stored locally on your device with zero analytics or trackers.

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
