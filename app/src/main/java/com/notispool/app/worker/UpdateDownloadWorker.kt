package com.notispool.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.notispool.app.util.UpdateChecker
import com.notispool.app.util.UpdateNotifier
import kotlinx.coroutines.CancellationException

/**
 * Downloads an update APK off the BroadcastReceiver timeout window and updates
 * [UpdateNotifier] notifications safely using generation guards.
 */
class UpdateDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val appCtx = applicationContext
        val latestTag = inputData.getString(KEY_LATEST_TAG).orEmpty().ifBlank { "Update" }
        val downloadUrl = inputData.getString(KEY_DOWNLOAD_URL).orEmpty()
        val generation = inputData.getLong(KEY_GENERATION, -1L)

        if (generation < 0L || isStopped) {
            return Result.success()
        }
        // Sync generation after process death so subsequent cancels supersede this worker.
        UpdateNotifier.downloadGeneration.compareAndSet(0L, generation)
        if (UpdateNotifier.downloadGeneration.get() > generation) {
            return Result.success()
        }
        if (downloadUrl.isBlank() ||
            !downloadUrl.endsWith(".apk", ignoreCase = true) ||
            !UpdateChecker.isAllowedGithubUrl(downloadUrl)
        ) {
            if (UpdateNotifier.downloadGeneration.get() <= generation) {
                UpdateNotifier.showDownloadError(appCtx)
            }
            return Result.failure()
        }

        UpdateNotifier.showDownloading(appCtx, latestTag, percent = 0, indeterminate = true)

        var lastPct = -1
        var lastNotifyMs = 0L
        return try {
            val result = UpdateChecker.downloadApkWithProgress(
                context = appCtx,
                downloadUrl = downloadUrl
            ) { done, total ->
                if (isStopped || UpdateNotifier.downloadGeneration.get() > generation) {
                    return@downloadApkWithProgress
                }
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
            if (isStopped || UpdateNotifier.downloadGeneration.get() > generation) {
                return Result.success()
            }
            result.onSuccess { apkFile ->
                UpdateNotifier.showDownloadReady(appCtx, latestTag, apkFile)
            }.onFailure { err ->
                if (err !is CancellationException) {
                    UpdateNotifier.showDownloadError(appCtx)
                }
            }
            if (result.isSuccess) Result.success() else Result.failure()
        } catch (_: CancellationException) {
            if (UpdateNotifier.downloadGeneration.get() <= generation) {
                UpdateNotifier.dismissNotification(appCtx)
            }
            Result.success()
        }
    }

    companion object {
        private const val WORK_NAME = "notispool_update_download"
        private const val KEY_LATEST_TAG = "latest_tag"
        private const val KEY_DOWNLOAD_URL = "download_url"
        private const val KEY_GENERATION = "generation"

        fun enqueue(context: Context, latestTag: String, downloadUrl: String, generation: Long) {
            val request = OneTimeWorkRequestBuilder<UpdateDownloadWorker>()
                .setInputData(
                    workDataOf(
                        KEY_LATEST_TAG to latestTag,
                        KEY_DOWNLOAD_URL to downloadUrl,
                        KEY_GENERATION to generation
                    )
                )
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        }

        fun cancel(context: Context) {
            runCatching {
                WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK_NAME)
            }
        }
    }
}
