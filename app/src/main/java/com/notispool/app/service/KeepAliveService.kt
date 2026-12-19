package com.notispool.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.notispool.app.NotispoolApp
import com.notispool.app.R
import com.notispool.app.ui.MainActivity
import com.notispool.app.util.SpoolLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Silent foreground guard that keeps capture alive on aggressive OEMs (HyperOS/MIUI/Vivo/Oppo)
 * and publishes the live daily saved count as the launcher icon badge number.
 */
class KeepAliveService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val initialCount = intent?.getIntExtra(EXTRA_TODAY_COUNT, -1) ?: -1
        val initialDeleted = intent?.getIntExtra(EXTRA_DELETED_COUNT, -1) ?: -1
        val initialUnread = intent?.getIntExtra(EXTRA_UNREAD_COUNT, -1) ?: -1
        val initialNotification = buildNotification(
            todayCount = initialCount.coerceAtLeast(0),
            deletedCount = initialDeleted.coerceAtLeast(0),
            unreadCount = initialUnread.coerceAtLeast(0)
        )

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    initialNotification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, initialNotification)
            }
            if (initialCount < 0 || initialUnread < 0) {
                refreshAsync()
            }
        }.onFailure {
            SpoolLogger.e("Guard", "startForeground failed", it)
            stopSelf()
        }

        return START_STICKY
    }

    private fun refreshAsync() {
        scope.launch {
            val repo = (application as NotispoolApp).repository
            val today = repo.getTodayCountSync()
            val deleted = repo.getDeletedCountSync()
            val unread = repo.getUnreadCountSync()
            runCatching {
                val nm = getSystemService(NotificationManager::class.java)
                nm.notify(NOTIFICATION_ID, buildNotification(today, deleted, unread))
            }
        }
    }

    private fun buildNotification(todayCount: Int, deletedCount: Int, unreadCount: Int): Notification {
        val settings = (application as NotispoolApp).repository.settings.value
        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pi = PendingIntent.getActivity(
            this,
            2001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            settings.capturePaused -> "Notispool paused"
            unreadCount > 0 -> "$unreadCount unread • $todayCount saved today"
            todayCount > 0 -> "$todayCount saved today"
            else -> "Notispool active"
        }

        val subtitle = when {
            settings.capturePaused -> "Tap to resume recording"
            deletedCount > 0 -> "$deletedCount deleted caught • Offline vault"
            else -> "Recording locally • Zero internet"
        }

        val showBadge = settings.launcherBadgeEnabled && unreadCount > 0
        val channelId = if (showBadge) CHANNEL_ID_BADGE else CHANNEL_ID_SILENT

        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_stat_notispool)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(pi)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setBadgeIconType(NotificationCompat.BADGE_ICON_SMALL)
            .setNumber(if (showBadge) unreadCount else 0)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        val badgeChannel = NotificationChannel(
            CHANNEL_ID_BADGE,
            "Vault Guard & Badge",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps notification capture alive and displays unread count badge."
            setShowBadge(true)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
        }
        val silentChannel = NotificationChannel(
            CHANNEL_ID_SILENT,
            "Vault Guard (No Badge)",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps notification capture alive silently once messages are read."
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
        }
        nm.createNotificationChannel(badgeChannel)
        nm.createNotificationChannel(silentChannel)
    }

    companion object {
        const val CHANNEL_ID_BADGE = "notispool_guard_badge_v3"
        const val CHANNEL_ID_SILENT = "notispool_guard_silent_v3"
        const val NOTIFICATION_ID = 4200
        private const val ACTION_STOP = "com.notispool.app.action.STOP_GUARD"
        private const val EXTRA_TODAY_COUNT = "extra_today_count"
        private const val EXTRA_DELETED_COUNT = "extra_deleted_count"
        private const val EXTRA_UNREAD_COUNT = "extra_unread_count"

        fun start(context: Context) {
            runCatching {
                val intent = Intent(context, KeepAliveService::class.java)
                ContextCompat.startForegroundService(context, intent)
            }.onFailure {
                SpoolLogger.w("Guard", "Start skipped: ${it.javaClass.simpleName}: ${it.message}")
            }
        }

        fun updateCounts(context: Context, todayCount: Int, deletedCount: Int, unreadCount: Int) {
            val app = context.applicationContext as? NotispoolApp ?: return
            if (!app.repository.settings.value.keepAliveEnabled) return
            runCatching {
                val intent = Intent(context.applicationContext, KeepAliveService::class.java).apply {
                    putExtra(EXTRA_TODAY_COUNT, todayCount)
                    putExtra(EXTRA_DELETED_COUNT, deletedCount)
                    putExtra(EXTRA_UNREAD_COUNT, unreadCount)
                }
                ContextCompat.startForegroundService(context.applicationContext, intent)
            }
        }

        fun clearOwnAlertBadges(context: Context) {
            runCatching {
                val nm = context.getSystemService(NotificationManager::class.java) ?: return
                nm.activeNotifications.forEach { sbn ->
                    val cid = sbn.notification?.channelId
                    if (cid == NotispoolApp.WATCH_CHANNEL_ID || cid == NotispoolApp.DIGEST_CHANNEL_ID) {
                        nm.cancel(sbn.tag, sbn.id)
                    }
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, KeepAliveService::class.java))
            }
        }
    }
}
