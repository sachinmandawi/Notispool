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
        val initialNotification = buildNotification(
            todayCount = initialCount.coerceAtLeast(0),
            deletedCount = initialDeleted.coerceAtLeast(0)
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
            if (initialCount < 0) {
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
            runCatching {
                val nm = getSystemService(NotificationManager::class.java)
                nm.notify(NOTIFICATION_ID, buildNotification(today, deleted))
            }
        }
    }

    private fun buildNotification(todayCount: Int, deletedCount: Int): Notification {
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

        val title = if (settings.capturePaused) {
            "Notispool paused"
        } else if (todayCount > 0) {
            "$todayCount saved today"
        } else {
            "Notispool active"
        }

        val subtitle = when {
            settings.capturePaused -> "Tap to resume recording"
            deletedCount > 0 -> "$deletedCount deleted caught • Offline vault"
            else -> "Recording locally • Zero internet"
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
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

        if (settings.launcherBadgeEnabled && todayCount > 0) {
            builder.setNumber(todayCount)
        } else {
            builder.setNumber(0)
        }

        return builder.build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun createChannel() {
        // v2 channel uses IMPORTANCE_LOW silently so launchers (HyperOS/One UI/Pixel) show badge numbers.
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Vault Guard & Badge",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps notification capture alive and displays today's saved count badge."
            setShowBadge(true)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "notispool_guard_v2"
        const val NOTIFICATION_ID = 4200
        private const val ACTION_STOP = "com.notispool.app.action.STOP_GUARD"
        private const val EXTRA_TODAY_COUNT = "extra_today_count"
        private const val EXTRA_DELETED_COUNT = "extra_deleted_count"

        fun start(context: Context) {
            runCatching {
                val intent = Intent(context, KeepAliveService::class.java)
                ContextCompat.startForegroundService(context, intent)
            }.onFailure {
                SpoolLogger.w("Guard", "Start skipped: ${it.javaClass.simpleName}: ${it.message}")
            }
        }

        fun updateCounts(context: Context, todayCount: Int, deletedCount: Int) {
            val app = context.applicationContext as? NotispoolApp ?: return
            if (!app.repository.settings.value.keepAliveEnabled) return
            runCatching {
                val intent = Intent(context.applicationContext, KeepAliveService::class.java).apply {
                    putExtra(EXTRA_TODAY_COUNT, todayCount)
                    putExtra(EXTRA_DELETED_COUNT, deletedCount)
                }
                ContextCompat.startForegroundService(context.applicationContext, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, KeepAliveService::class.java))
            }
        }
    }
}
