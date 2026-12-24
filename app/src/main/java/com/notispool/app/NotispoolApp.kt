package com.notispool.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.notispool.app.data.db.VaultDatabase
import com.notispool.app.data.prefs.VaultPrefs
import com.notispool.app.data.repo.VaultRepository
import com.notispool.app.service.LauncherBadge
import com.notispool.app.util.SpoolLogger
import com.notispool.app.util.UpdateNotifier
import com.notispool.app.worker.WorkScheduler

class NotispoolApp : Application() {

    lateinit var repository: VaultRepository
        private set

    override fun onCreate() {
        super.onCreate()
        SpoolLogger.init(this)
        val db = VaultDatabase.get(this)
        val prefs = VaultPrefs(this)
        repository = VaultRepository(this, db.dao(), prefs)

        createChannels()
        WorkScheduler.schedulePurge(this)
        val settings = prefs.settings.value
        WorkScheduler.scheduleDigest(
            context = this,
            hour = settings.digestHour,
            minute = settings.digestMinute,
            replaceExisting = false
        )
    }

    private fun createChannels() {
        val nm = getSystemService(NotificationManager::class.java)

        val digestChannel = NotificationChannel(
            DIGEST_CHANNEL_ID,
            getString(R.string.digest_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.digest_channel_desc)
            setShowBadge(false)
        }

        val watchChannel = NotificationChannel(
            WATCH_CHANNEL_ID,
            "Keyword Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Instant alert when a notification matches your watched keywords."
            setShowBadge(true)
        }

        nm.createNotificationChannel(digestChannel)
        nm.createNotificationChannel(watchChannel)
        LauncherBadge.ensureChannel(this)
        UpdateNotifier.ensureChannel(this)
    }

    companion object {
        const val DIGEST_CHANNEL_ID = "notispool_daily_digest"
        const val WATCH_CHANNEL_ID = "notispool_watch_alerts"
    }
}
