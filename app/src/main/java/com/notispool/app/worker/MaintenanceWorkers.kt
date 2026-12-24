package com.notispool.app.worker

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.notispool.app.NotispoolApp
import com.notispool.app.R
import com.notispool.app.service.KeepAliveService
import com.notispool.app.service.LauncherBadge
import com.notispool.app.ui.MainActivity
import com.notispool.app.widget.NotispoolWidgetProvider
import java.util.Calendar
import java.util.concurrent.TimeUnit

class PurgeWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val repo = (ctx as NotispoolApp).repository
        repo.purgeExpired()
        val today = repo.getTodayCountSync()
        val deleted = repo.getDeletedCountSync()
        val muted = repo.getMutedCountToday()
        val unread = repo.getUnreadCountSync()
        KeepAliveService.updateCounts(ctx, today, deleted, unread)
        LauncherBadge.sync(ctx, unread, repo.settings.value.launcherBadgeEnabled)
        NotispoolWidgetProvider.updateAll(ctx, today, deleted, muted)
        return Result.success()
    }
}

class DigestWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val repo = (applicationContext as NotispoolApp).repository
        val count = repo.getMutedCountToday()
        if (count <= 0) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }
        if (!NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
            return Result.success()
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, "digest")
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, NotispoolApp.DIGEST_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notispool)
            .setContentTitle("$count muted alerts today")
            .setContentText("Tap to open your Notispool daily summary.")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(DIGEST_NOTIFICATION_ID, notification)
        }
        return Result.success()
    }

    companion object {
        private const val DIGEST_NOTIFICATION_ID = 4100
    }
}

object WorkScheduler {
    private const val PURGE_WORK = "notispool_purge"
    private const val DIGEST_WORK = "notispool_digest"

    fun schedulePurge(context: Context) {
        val request = PeriodicWorkRequestBuilder<PurgeWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PURGE_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun scheduleDigest(context: Context, hour: Int, minute: Int, replaceExisting: Boolean = true) {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val delayMs = (next.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
        val request = PeriodicWorkRequestBuilder<DigestWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DIGEST_WORK,
            if (replaceExisting) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
