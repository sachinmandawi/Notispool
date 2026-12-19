package com.notispool.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.notispool.app.data.db.VaultDatabase
import com.notispool.app.data.prefs.VaultPrefs
import com.notispool.app.data.repo.VaultRepository
import com.notispool.app.util.SpoolLogger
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

        createDigestChannel()
        WorkScheduler.schedulePurge(this)
        val settings = prefs.settings.value
        WorkScheduler.scheduleDigest(this, settings.digestHour, settings.digestMinute)
    }

    private fun createDigestChannel() {
        val channel = NotificationChannel(
            DIGEST_CHANNEL_ID,
            getString(R.string.digest_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.digest_channel_desc)
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val DIGEST_CHANNEL_ID = "notispool_daily_digest"
    }
}
