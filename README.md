# Notispool

**Offline Notification Vault • Deleted Message Recovery • Daily Digest**

Zero clutter. AMOLED black. **No `INTERNET` permission** — every notification stays on your device.

## Highlights
- **Chats** — Grouped conversations with `DELETED` badges and no blue ticks
- **Feed** — Full searchable history with `All / Deleted / Starred` filters
- **Digest** — Silence noisy promo apps into one daily 8:00 PM summary
- **Vault Lock** — Biometric / PIN gate built in
- **Play-Safe** — Prominent disclosure included, no `QUERY_ALL_PACKAGES`, no `INTERNET`

## Stack
Kotlin 2.0 • Jetpack Compose • Material 3 • Room (KSP) • WorkManager • BiometricPrompt

## Build
Push to `main` (GitHub Actions runs unit tests + builds APKs) or run locally with Android SDK 35 + JDK 17:
```bash
./gradlew testDebugUnitTest assembleDebug
```
