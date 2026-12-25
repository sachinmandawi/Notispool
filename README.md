<div align="center">

<img src="assets/icon-512.png" alt="Notispool Logo" width="96" height="96" />

# Notispool

**Local Notification Vault • Deleted Message Recovery • Daily Summary**

[![GitHub Release](https://img.shields.io/github/v/release/sachinmandawi/Notispool?style=flat-square&color=16A34A&logo=github)](https://github.com/sachinmandawi/Notispool/releases/latest)
[![Build & Test](https://github.com/sachinmandawi/Notispool/actions/workflows/android-build.yml/badge.svg)](https://github.com/sachinmandawi/Notispool/actions/workflows/android-build.yml)
[![Platform](https://img.shields.io/badge/Platform-Android_8.0+-3DDC84?style=flat-square&logo=android&logoColor=white)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-00E676?style=flat-square)](LICENSE)

Clean Material 3 notification history vault with curated Light, Dark, AMOLED, and dynamic Material themes. Every notification is stored locally on your device with zero analytics or trackers.

[**Download APK (`Notispool-v2.13.1.apk`, ~2.32 MB)**](https://github.com/sachinmandawi/Notispool/releases/latest)

</div>

## Showcase

<div align="center">
  <table style="table-layout:fixed;width:100%;">
    <tr>
      <td align="center" width="33%"><img src="showcase/01_Notispool_Chats.png" width="210" alt="Smart Chats" /><br /><sub><b>Smart Chats</b></sub></td>
      <td align="center" width="33%"><img src="showcase/02_Notispool_Deleted_Recovery.png" width="210" alt="Deleted Messages" /><br /><sub><b>Deleted Messages</b></sub></td>
      <td align="center" width="33%"><img src="showcase/03_Notispool_Contact_Controls.png" width="210" alt="Contact Controls" /><br /><sub><b>Contact Controls</b></sub></td>
    </tr>
    <tr>
      <td align="center" width="33%"><img src="showcase/04_Notispool_Full_Feed.png" width="210" alt="Notification Feed" /><br /><sub><b>Notification Feed</b></sub></td>
      <td align="center" width="33%"><img src="showcase/05_Notispool_Per_App_Control.png" width="210" alt="Per-App Saving" /><br /><sub><b>Per-App Saving</b></sub></td>
      <td align="center" width="33%"><img src="showcase/06_Notispool_Daily_Summary.png" width="210" alt="Daily Summary" /><br /><sub><b>Daily Summary</b></sub></td>
    </tr>
    <tr>
      <td align="center" width="33%"><img src="showcase/07_Notispool_Activity_Stats.png" width="210" alt="7-Day Insights" /><br /><sub><b>7-Day Insights</b></sub></td>
      <td align="center" width="33%"><img src="showcase/08_Notispool_Settings.png" width="210" alt="Clean Settings" /><br /><sub><b>Clean Settings</b></sub></td>
      <td align="center" width="33%"><img src="showcase/09_Notispool_Color_Themes.png" width="210" alt="47 Color Themes" /><br /><sub><b>47 Color Themes</b></sub></td>
    </tr>
  </table>
</div>

## Highlights
- **Chats** — Grouped conversations with `DELETED` indicators, offline read tracking without blue ticks, full `MessagingStyle` batch capture, and per-contact Pin / Mute / Exclude
- **Feed** — Full searchable history with `All / Deleted / Keywords` filters
- **Apps** — Opt-in per-app saving, mute-to-summary toggles, and shade auto-dismiss
- **Summary** — Daily summary schedule, 7-day activity stats, and category breakdown
- **Keywords & Ignore Words** — Priority keyword alerts plus spam/ignore blocklist filtering (`good morning`, `sale`, `promo`)
- **Backup & Data** — Export/import JSON & TXT backups locally, Trash Bin (7-day Undo), and auto-clean
- **Frosted Vault Lock** — Bottom-sheet Biometric / PIN gate with a smooth Trace-Draw fingerprint animation (works even at `0x` animation scale)
- **Clean Settings & Swipe Navigation** — Grouped categories (**Permissions `x/3`**, **Capture & Privacy**, **Keywords & Schedule**, **Themes**, **Backup**, **Diagnostic Logs**, **Donate**, **More apps**), ultra-compact dialogs, `HorizontalPager` left/right swipe across bottom tabs, and polished Back flow
- **12-Hour Update Alerts & Seasonal Overlays** — Silent direct update notifications (`Update Now` / `Later` → download progress → `Install`, no release notes clutter) with an **Update Notifications** toggle, current version pill on **Check for Updates**, auto-seasonal header overlays (Christmas Dec 20–27, New Year Dec 28–Jan 5, Republic Day Jan 24–27), and Android 13+ `<monochrome>` themed icon
- **Privacy** — Zero trackers, no `QUERY_ALL_PACKAGES`; `INTERNET` permission is used solely for GitHub release update checks (manual & optional 12-hour background toggle)

## What's New in v2.13.1
- Moved background APK downloads to `UpdateDownloadWorker` with generation-guarded cancellation (eliminates `goAsync()` timeout & race risks)
- Added strict HTTPS/host redirect validation, atomic `.part` writes, and ZIP/size APK integrity verification
- Fixed update notification permission suppression, deferred install intent until App Lock unlocks, added `BiometricPrompt` double-tap guard, scrubbed PII from listener logs, added `KeepAliveService` early-exit FGS guard, paused `SeasonalOverlay`/`LockOverlay` frames offscreen, and cleared stale `WATCHED` filter when switching to Chats

### Recent Release (`v2.13.0`)
- Synced CleanBar ultra-compact dialog/popup style (`240dp`/`248dp`/`268dp`, `18dp` radius, `32dp` buttons) and `withFrameNanos` update spinner fix (`0x` scale safe)
- Reorganized Settings with **Permissions `x/3`**, **Capture & Privacy**, **Keywords & Schedule** (removed right time pill), **Backup**, **Diagnostic Logs**, **More apps** (`CleanBar` & `NetCordon`), shared **Donate** screen, and version pill on **Check for Updates** (removed `About` section header)
- Upgraded **App Lock** to a Frosted Bottom Sheet with Trace-Draw fingerprint animation
- Added optional 12-hour direct update notifications (no release notes clutter), `HorizontalPager` tab swipe, improved Back flow, auto-seasonal overlays, and Android 13+ `<monochrome>` icon layer

## Stack
Kotlin 2.0 • Jetpack Compose • Material 3 • Room (KSP) • WorkManager • BiometricPrompt • JUnit (`36` unit tests in CI)

## More Apps by Sachin Mandawi
- **[CleanBar](https://github.com/sachinmandawi/CleanBar)** — 1-tap status bar hider via Shizuku.
- **[NetCordon](https://github.com/sachinmandawi/NetCordon)** — Rootless firewall via Shizuku.

## Build
Push to `main` (GitHub Actions runs unit tests + builds APKs) or run locally with Android SDK 35 + JDK 17:
```bash
./gradlew testDebugUnitTest assembleDebug
```

## Contributing
Pull requests, bug reports, and ideas are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md).

## License & Credits
Licensed under [GPL-3.0](LICENSE). Curated light/dark palettes and procedural wallpaper art are adapted from [AntiGem](https://github.com/antigem/antigem) (also available in [antigem-themes](https://github.com/sachinmandawi/antigem-themes)).
