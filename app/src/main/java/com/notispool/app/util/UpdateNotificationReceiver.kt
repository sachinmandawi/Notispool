package com.notispool.app.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.notispool.app.BuildConfig
import com.notispool.app.data.prefs.VaultPrefs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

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
                val outcome = UpdateChecker.checkForUpdates(BuildConfig.VERSION_NAME)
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
                        prefs.setLastNotifiedUpdateVersion(outcome.latestVersion)
                        UpdateNotifier.showUpdateAvailable(
                            context = appCtx,
                            latestTag = outcome.latestVersion,
                            downloadUrl = outcome.downloadUrl,
                            releaseUrl = outcome.releaseUrl
                        )
                    }
                }
            } finally {
                pendingResult.finish()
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

        UpdateNotifier.activeDownloadJob?.cancel()
        UpdateNotifier.downloadCancelled = false
        UpdateNotifier.showDownloading(appCtx, latestTag, percent = 0, indeterminate = true)

        val pendingResult = goAsync()
        var lastPct = -1
        var lastNotifyMs = 0L

        val job = receiverScope.launch {
            try {
                val result = UpdateChecker.downloadApkWithProgress(
                    context = appCtx,
                    downloadUrl = downloadUrl
                ) { done, total ->
                    if (UpdateNotifier.downloadCancelled) return@downloadApkWithProgress
                    val now = System.currentTimeMillis()
                    if (total > 0L) {
                        val pct = ((done * 100L) / total).toInt().coerceIn(0, 100)
                        if (pct != lastPct && (pct - lastPct >= 3 || now - lastNotifyMs >= 400L || pct == 100)) {
                            lastPct = pct
                            lastNotifyMs = now
                            UpdateNotifier.showDownloading(appCtx, latestTag, percent = pct, indeterminate = false)
                        }
                    } else if (now - lastNotifyMs >= 600L) {
                        lastNotifyMs = now
                        UpdateNotifier.showDownloading(appCtx, latestTag, percent = 0, indeterminate = true)
                    }
                }
                if (UpdateNotifier.downloadCancelled) {
                    UpdateNotifier.dismissNotification(appCtx)
                    return@launch
                }
                result.onSuccess { apkFile ->
                    UpdateNotifier.showDownloadReady(appCtx, latestTag, apkFile)
                }.onFailure { err ->
                    if (err !is CancellationException && !UpdateNotifier.downloadCancelled) {
                        UpdateNotifier.showDownloadError(appCtx)
                    }
                }
            } catch (_: CancellationException) {
                UpdateNotifier.dismissNotification(appCtx)
            } finally {
                UpdateNotifier.activeDownloadJob = null
                pendingResult.finish()
            }
        }
        UpdateNotifier.activeDownloadJob = job
    }

    private fun handleCancelDownload(appCtx: Context) {
        UpdateNotifier.downloadCancelled = true
        UpdateNotifier.activeDownloadJob?.cancel()
        UpdateNotifier.activeDownloadJob = null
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

        private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
