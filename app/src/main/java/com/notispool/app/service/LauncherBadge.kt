package com.notispool.app.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.notispool.app.R
import com.notispool.app.ui.MainActivity
import com.notispool.app.util.SpoolLogger

/**
 * Publishes and clears the launcher app icon unread count using a non-ongoing,
 * silent notification on a badged IMPORTANCE_DEFAULT channel (required by HyperOS / Android 15,
 * which exclude ongoing foreground service notifications from icon badges).
 */
object LauncherBadge {

    const val CHANNEL_ID = "notispool_unread_badge_v1"
    const val BADGE_NOTIFICATION_ID = 4300

    @Volatile
    private var lastLoggedState: Int = Int.MIN_VALUE

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Unread Count Badge",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Displays the unread count badge on the Notispool home screen icon."
            setShowBadge(true)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }
        nm.createNotificationChannel(channel)
    }

    fun sync(context: Context, unreadCount: Int, enabled: Boolean) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        val nmCompat = NotificationManagerCompat.from(appContext)

        if (!enabled || unreadCount <= 0) {
            runCatching { nmCompat.cancel(BADGE_NOTIFICATION_ID) }
            if (unreadCount <= 0) {
                KeepAliveService.clearOwnAlertBadges(appContext)
            }
            if (lastLoggedState != 0) {
                lastLoggedState = 0
                SpoolLogger.i("Badge", "Cleared (unread=$unreadCount, enabled=$enabled)")
            }
            return
        }

        if (!hasNotificationPermission(appContext)) {
            if (lastLoggedState != -2) {
                lastLoggedState = -2
                SpoolLogger.w("Badge", "Skipped: POST_NOTIFICATIONS permission missing")
            }
            return
        }

        if (!nmCompat.areNotificationsEnabled()) {
            if (lastLoggedState != -3) {
                lastLoggedState = -3
                SpoolLogger.w("Badge", "Skipped: app notifications disabled in system settings")
            }
            return
        }

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            appContext,
            4301,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (unreadCount == 1) "1 unread notification" else "$unreadCount unread notifications"
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notispool)
            .setContentTitle(title)
            .setContentText("Tap to read in Notispool without blue ticks")
            .setContentIntent(pi)
            .setOngoing(false)
            .setAutoCancel(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setBadgeIconType(NotificationCompat.BADGE_ICON_SMALL)
            .setNumber(unreadCount)
            .build()

        val miuiApplied = applyMiuiMessageCount(notification, unreadCount)
        runCatching {
            nmCompat.notify(BADGE_NOTIFICATION_ID, notification)
            if (lastLoggedState != unreadCount) {
                lastLoggedState = unreadCount
                SpoolLogger.i("Badge", "Published count=$unreadCount miuiExtra=$miuiApplied")
            }
        }.onFailure {
            SpoolLogger.e("Badge", "Notify failed", it)
        }
    }

    private fun applyMiuiMessageCount(notification: Notification, count: Int): Boolean {
        return runCatching {
            val extraField = notification.javaClass.getField("extraNotification")
            val extra = extraField.get(notification) ?: return false
            val setMsg = runCatching {
                extra.javaClass.getMethod("setMessageCount", Int::class.javaPrimitiveType)
            }.getOrNull()
            if (setMsg != null) {
                setMsg.invoke(extra, count)
                true
            } else {
                val countField = extra.javaClass.getDeclaredField("messageCount")
                countField.isAccessible = true
                countField.setInt(extra, count)
                true
            }
        }.getOrDefault(false)
    }
}
