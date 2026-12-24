package com.notispool.app.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.notispool.app.BuildConfig
import com.notispool.app.data.prefs.VaultPrefs
import com.notispool.app.worker.UpdateDownloadWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Handles periodic update checks and notification action buttons for [UpdateNotifier].
 */
class UpdateNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        when (intent.action) {
            ACTION_CHECK_UPDATE -> handleCheckUpdate(appCtx)
            ACTION_DOWNLOAD_UPDATE -> handleDownloadUpdate(appCtx, intent)
            ACTION_CANCEL_DOWNLOAD -> handleCancelDownload(appCtx)
            ACTION_DISMISS_UPDATE -> UpdateNotifier.dismissNotification(appCtx)
        }
    }

    private fun handleCheckUpdate(appCtx: Context) {
        val prefs = VaultPrefs(appCtx)
        val enabled = prefs.settings.value.updateNotificationsEnabled
        val now = System.currentTimeMillis()
        if (!UpdateNotifier.shouldCheckForUpdate(now, prefs.getLastUpdateCheckMs(), enabled)) {
            return
        }
        val pendingResult = goAsync()
        receiverScope.launch {
            try {
                withTimeoutOrNull(CHECK_TIMEOUT_MS) {
                    val outcome = UpdateChecker.checkForUpdates(
                        currentVersion = BuildConfig.VERSION_NAME,
                        connectTimeoutMs = 4_000,
                        readTimeoutMs = 4_000
                    )
                    prefs.setLastUpdateCheckMs(System.currentTimeMillis())
                    if (outcome is UpdateOutcome.Available) {
                        val lastNotified = prefs.getLastNotifiedUpdateVersion()
                        if (UpdateNotifier.shouldNotifyForVersion(
                                latestTag = outcome.latestVersion,
                                currentVersion = BuildConfig.VERSION_NAME,
                                lastNotifiedTag = lastNotified,
                                enabled = prefs.settings.value.updateNotificationsEnabled
                            )
                        ) {
                            val posted = UpdateNotifier.showUpdateAvailable(
                                context = appCtx,
                                latestTag = outcome.latestVersion,
                                downloadUrl = outcome.downloadUrl,
                                releaseUrl = outcome.releaseUrl
                            )
                            if (posted) {
                                prefs.setLastNotifiedUpdateVersion(outcome.latestVersion)
                            }
                        }
                    }
                }
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }

    private fun handleDownloadUpdate(appCtx: Context, intent: Intent) {
        val latestTag = intent.getStringExtra(EXTRA_LATEST_TAG).orEmpty().ifBlank { "Update" }
        val downloadUrl = intent.getStringExtra(EXTRA_DOWNLOAD_URL).orEmpty()
        if (downloadUrl.isBlank() ||
            !downloadUrl.endsWith(".apk", ignoreCase = true) ||
            !UpdateChecker.isAllowedGithubUrl(downloadUrl)
        ) {
            UpdateNotifier.showDownloadError(appCtx)
            return
        }

        val generation = UpdateNotifier.downloadGeneration.incrementAndGet()
        UpdateNotifier.showDownloading(appCtx, latestTag, percent = 0, indeterminate = true)
        UpdateDownloadWorker.enqueue(
            context = appCtx,
            latestTag = latestTag,
            downloadUrl = downloadUrl,
            generation = generation
        )
    }

    private fun handleCancelDownload(appCtx: Context) {
        UpdateNotifier.downloadGeneration.incrementAndGet()
        UpdateDownloadWorker.cancel(appCtx)
        UpdateNotifier.dismissNotification(appCtx)
    }

    companion object {
        const val ACTION_CHECK_UPDATE = "com.notispool.app.action.CHECK_UPDATE"
        const val ACTION_DOWNLOAD_UPDATE = "com.notispool.app.action.DOWNLOAD_UPDATE"
        const val ACTION_CANCEL_DOWNLOAD = "com.notispool.app.action.CANCEL_DOWNLOAD"
        const val ACTION_DISMISS_UPDATE = "com.notispool.app.action.DISMISS_UPDATE"

        const val EXTRA_LATEST_TAG = "extra_latest_tag"
        const val EXTRA_DOWNLOAD_URL = "extra_download_url"
        const val EXTRA_RELEASE_URL = "extra_release_url"

        private const val CHECK_TIMEOUT_MS = 8_500L
        private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
