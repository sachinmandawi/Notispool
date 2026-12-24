package com.notispool.app.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.notispool.app.BuildConfig
import com.notispool.app.R
import com.notispool.app.ui.MainActivity
import com.notispool.app.worker.UpdateDownloadWorker
import java.io.File
import java.util.concurrent.atomic.AtomicLong

/**
 * Minimal 12-hour update notifier.
 * Notifications intentionally omit release notes to stay compact and actionable.
 */
object UpdateNotifier {
    const val CHANNEL_ID = "app_updates"
    const val NOTIFICATION_ID = 9001
    const val UPDATE_CHECK_INTERVAL_MS = 12L * 60L * 60L * 1000L

    private const val NOTIFICATION_COLOR = 0xFF16A34A.toInt()
    private const val REQ_CHECK_ALARM = 9101
    private const val REQ_OPEN_APP = 9102
    private const val REQ_DOWNLOAD_NOW = 9103
    private const val REQ_DISMISS = 9104
    private const val REQ_CANCEL = 9105
    private const val REQ_INSTALL = 9106

    internal val downloadGeneration = AtomicLong(0L)

    fun shouldCheckForUpdate(nowMs: Long, lastCheckMs: Long, enabled: Boolean): Boolean {
        if (!enabled) return false
        if (lastCheckMs <= 0L) return true
        if (nowMs < lastCheckMs) return true
        return (nowMs - lastCheckMs) >= UPDATE_CHECK_INTERVAL_MS
    }

    fun shouldNotifyForVersion(
        latestTag: String,
        currentVersion: String,
        lastNotifiedTag: String?,
        enabled: Boolean
    ): Boolean {
        if (!enabled) return false
        val cleanLatest = latestTag.trim()
        if (cleanLatest.isEmpty()) return false
        if (!UpdateChecker.isNewerVersion(cleanLatest, currentVersion)) return false
        val normalizedLatest = cleanLatest.removePrefix("v").removePrefix("V")
        val normalizedLast = lastNotifiedTag?.trim()?.removePrefix("v")?.removePrefix("V")
        return normalizedLast.isNullOrEmpty() || !normalizedLatest.equals(normalizedLast, ignoreCase = true)
    }

    internal fun formatVersionTag(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.isEmpty()) "v0.0.0"
        else if (trimmed.startsWith("v", ignoreCase = true)) "v" + trimmed.drop(1)
        else "v$trimmed"
    }

    fun ensureChannel(context: Context) {
        val nm = context.applicationContext.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "App Updates",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Silent alerts when a new Notispool version is available."
            setShowBadge(true)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
        }
        nm.createNotificationChannel(channel)
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun buildCheckAlarmPendingIntent(context: Context, flags: Int = PendingIntent.FLAG_UPDATE_CURRENT): PendingIntent? {
        val intent = Intent(context.applicationContext, UpdateNotificationReceiver::class.java).apply {
            action = UpdateNotificationReceiver.ACTION_CHECK_UPDATE
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            REQ_CHECK_ALARM,
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedule(context: Context, replaceExisting: Boolean = true) {
        val appCtx = context.applicationContext
        ensureChannel(appCtx)
        if (!replaceExisting && buildCheckAlarmPendingIntent(appCtx, PendingIntent.FLAG_NO_CREATE) != null) {
            return
        }
        val pi = buildCheckAlarmPendingIntent(appCtx, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + UPDATE_CHECK_INTERVAL_MS
        am.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            UPDATE_CHECK_INTERVAL_MS,
            pi
        )
    }

    fun cancel(context: Context) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        buildCheckAlarmPendingIntent(appCtx, PendingIntent.FLAG_NO_CREATE)?.let { pi ->
            am?.cancel(pi)
            pi.cancel()
        }
        downloadGeneration.incrementAndGet()
        UpdateDownloadWorker.cancel(appCtx)
        dismissNotification(appCtx)
    }

    fun dismissNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID)
        }
    }

    private fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context.applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context.applicationContext,
            REQ_OPEN_APP,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showUpdateAvailable(
        context: Context,
        latestTag: String,
        downloadUrl: String,
        releaseUrl: String
    ): Boolean {
        val appCtx = context.applicationContext
        ensureChannel(appCtx)
        if (!canPostNotifications(appCtx)) return false

        val displayLatest = formatVersionTag(latestTag)
        val currentTag = formatVersionTag(BuildConfig.VERSION_NAME)
        val isDirectApk = downloadUrl.endsWith(".apk", ignoreCase = true) &&
            UpdateChecker.isAllowedGithubUrl(downloadUrl)

        val updateNowIntent = if (isDirectApk) {
            val dlIntent = Intent(appCtx, UpdateNotificationReceiver::class.java).apply {
                action = UpdateNotificationReceiver.ACTION_DOWNLOAD_UPDATE
                putExtra(UpdateNotificationReceiver.EXTRA_LATEST_TAG, displayLatest)
                putExtra(UpdateNotificationReceiver.EXTRA_DOWNLOAD_URL, downloadUrl)
                putExtra(UpdateNotificationReceiver.EXTRA_RELEASE_URL, releaseUrl)
            }
            PendingIntent.getBroadcast(
                appCtx,
                REQ_DOWNLOAD_NOW,
                dlIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            val safeUrl = releaseUrl.takeIf { UpdateChecker.isAllowedGithubUrl(it) }
                ?: UpdateChecker.GITHUB_RELEASES_URL
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            PendingIntent.getActivity(
                appCtx,
                REQ_DOWNLOAD_NOW,
                viewIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val laterIntent = Intent(appCtx, UpdateNotificationReceiver::class.java).apply {
            action = UpdateNotificationReceiver.ACTION_DISMISS_UPDATE
        }
        val laterPendingIntent = PendingIntent.getBroadcast(
            appCtx,
            REQ_DISMISS,
            laterIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notispool)
            .setColor(NOTIFICATION_COLOR)
            .setContentTitle("Update Available: $displayLatest")
            .setContentText("New version is ready to download")
            .setSubText("$currentTag → $displayLatest")
            .setContentIntent(openAppPendingIntent(appCtx))
            .setAutoCancel(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "Update Now", updateNowIntent)
            .addAction(0, "Later", laterPendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(appCtx).notify(NOTIFICATION_ID, notification)
        }.isSuccess
    }

    fun showDownloading(context: Context, latestTag: String, percent: Int, indeterminate: Boolean) {
        val appCtx = context.applicationContext
        ensureChannel(appCtx)
        if (!canPostNotifications(appCtx)) return

        val displayLatest = formatVersionTag(latestTag)
        val clamped = percent.coerceIn(0, 100)
        val cancelIntent = Intent(appCtx, UpdateNotificationReceiver::class.java).apply {
            action = UpdateNotificationReceiver.ACTION_CANCEL_DOWNLOAD
        }
        val cancelPendingIntent = PendingIntent.getBroadcast(
            appCtx,
            REQ_CANCEL,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notispool)
            .setColor(NOTIFICATION_COLOR)
            .setContentTitle("Downloading $displayLatest…")
            .setContentText(if (indeterminate) "Downloading update…" else "$clamped%")
            .setProgress(100, clamped, indeterminate)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "Cancel", cancelPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(appCtx).notify(NOTIFICATION_ID, notification)
        }
    }

    fun showDownloadReady(context: Context, latestTag: String, apkFile: File) {
        val appCtx = context.applicationContext
        ensureChannel(appCtx)
        if (!canPostNotifications(appCtx)) return

        val displayLatest = formatVersionTag(latestTag)
        val installIntent = Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_INSTALL_UPDATE_PATH, apkFile.absolutePath)
        }
        val installPendingIntent = PendingIntent.getActivity(
            appCtx,
            REQ_INSTALL,
            installIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notispool)
            .setColor(NOTIFICATION_COLOR)
            .setContentTitle("Notispool $displayLatest Ready")
            .setContentText("Tap Install to update")
            .setContentIntent(installPendingIntent)
            .setOngoing(false)
            .setAutoCancel(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "Install", installPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(appCtx).notify(NOTIFICATION_ID, notification)
        }
    }

    fun showDownloadError(context: Context) {
        val appCtx = context.applicationContext
        ensureChannel(appCtx)
        if (!canPostNotifications(appCtx)) return

        val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notispool)
            .setColor(NOTIFICATION_COLOR)
            .setContentTitle("Update Download Failed")
            .setContentText("Tap to retry in Notispool")
            .setContentIntent(openAppPendingIntent(appCtx))
            .setOngoing(false)
            .setAutoCancel(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(appCtx).notify(NOTIFICATION_ID, notification)
        }
    }
}
