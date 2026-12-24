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
 * Silent foreground guard that keeps capture alive on aggressive OEMs (HyperOS/MIUI/Vivo/Oppo).
 */
class KeepAliveService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        createChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val repo = (application as NotispoolApp).repository
        if (intent?.action == ACTION_STOP ||
            !repo.settings.value.keepAliveEnabled ||
            !NotiListenerService.isEnabled(this)
        ) {
            isRunning = false
            // Satisfy Android 12+ startForegroundService contract before stopping.
            runCatching {
                val stub = buildNotification(this, todayCount = 0, deletedCount = 0, unreadCount = 0)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(NOTIFICATION_ID, stub, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } else {
                    startForeground(NOTIFICATION_ID, stub)
                }
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val initialCount = intent?.getIntExtra(EXTRA_TODAY_COUNT, -1) ?: -1
        val initialDeleted = intent?.getIntExtra(EXTRA_DELETED_COUNT, -1) ?: -1
        val initialUnread = intent?.getIntExtra(EXTRA_UNREAD_COUNT, -1) ?: -1
        val initialNotification = buildNotification(
            context = this,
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
            isRunning = true
            if (initialCount < 0 || initialUnread < 0) {
                refreshAsync()
            }
        }.onFailure {
            isRunning = false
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
                nm?.notify(NOTIFICATION_ID, buildNotification(this@KeepAliveService, today, deleted, unread))
            }
            LauncherBadge.sync(this@KeepAliveService, unread, repo.settings.value.launcherBadgeEnabled)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        isRunning = false
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID_SILENT = "notispool_guard_silent_v3"
        const val NOTIFICATION_ID = 4200
        private const val ACTION_STOP = "com.notispool.app.action.STOP_GUARD"
        private const val EXTRA_TODAY_COUNT = "extra_today_count"
        private const val EXTRA_DELETED_COUNT = "extra_deleted_count"
        private const val EXTRA_UNREAD_COUNT = "extra_unread_count"

        @Volatile
        var isRunning: Boolean = false
            private set

        private fun createChannel(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val silentChannel = NotificationChannel(
                CHANNEL_ID_SILENT,
                "Background Vault Guard",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps notification capture alive reliably in the background."
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(silentChannel)
        }

        fun buildNotification(
            context: Context,
            todayCount: Int,
            deletedCount: Int,
            unreadCount: Int
        ): Notification {
            val appCtx = context.applicationContext
            val settings = (appCtx as NotispoolApp).repository.settings.value
            val openIntent = Intent(appCtx, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val pi = PendingIntent.getActivity(
                appCtx,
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
                else -> "Recording locally • No trackers"
            }

            return NotificationCompat.Builder(appCtx, CHANNEL_ID_SILENT)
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
                .setNumber(0)
                .build()
        }

        fun start(context: Context) {
            val appCtx = context.applicationContext
            val app = appCtx as? NotispoolApp ?: return
            if (!app.repository.settings.value.keepAliveEnabled || !NotiListenerService.isEnabled(appCtx)) {
                return
            }
            runCatching {
                val intent = Intent(appCtx, KeepAliveService::class.java)
                ContextCompat.startForegroundService(appCtx, intent)
            }.onFailure {
                SpoolLogger.w("Guard", "Start skipped: ${it.javaClass.simpleName}: ${it.message}")
            }
        }

        fun refresh(context: Context) {
            val appCtx = context.applicationContext
            val app = appCtx as? NotispoolApp ?: return
            if (!app.repository.settings.value.keepAliveEnabled || !NotiListenerService.isEnabled(appCtx)) {
                if (isRunning) stop(appCtx)
                return
            }
            if (!isRunning) {
                start(appCtx)
                return
            }
            CoroutineScope(Dispatchers.IO).launch {
                val repo = app.repository
                updateCounts(
                    context = appCtx,
                    todayCount = repo.getTodayCountSync(),
                    deletedCount = repo.getDeletedCountSync(),
                    unreadCount = repo.getUnreadCountSync()
                )
            }
        }

        fun updateCounts(context: Context, todayCount: Int, deletedCount: Int, unreadCount: Int) {
            val appCtx = context.applicationContext
            val app = appCtx as? NotispoolApp ?: return
            if (!app.repository.settings.value.keepAliveEnabled || !NotiListenerService.isEnabled(appCtx)) {
                if (isRunning) stop(appCtx)
                return
            }
            if (isRunning) {
                runCatching {
                    createChannel(appCtx)
                    val nm = appCtx.getSystemService(NotificationManager::class.java) ?: return
                    nm.notify(NOTIFICATION_ID, buildNotification(appCtx, todayCount, deletedCount, unreadCount))
                }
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
            isRunning = false
            runCatching {
                context.applicationContext.stopService(Intent(context.applicationContext, KeepAliveService::class.java))
            }
        }
    }
}
