package com.notispool.app.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.notispool.app.NotispoolApp
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.data.repo.VaultRepository
import com.notispool.app.domain.DedupHasher
import com.notispool.app.domain.DeleteDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class NotiListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        val notification = sbn.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if (sbn.isOngoing) return

        val extras = notification.extras ?: return
        val extracted = extractContent(extras) ?: return
        if (extracted.text.isBlank()) return
        if (DeleteDetector.isRedactedSensitive(extracted.text)) return

        val repo = (application as NotispoolApp).repository
        val appLabel = repo.resolveAppLabel(pkg)
        val postTime = if (sbn.postTime > 0L) sbn.postTime else System.currentTimeMillis()
        val threadTitle = extracted.title.ifBlank { appLabel }
        val threadKey = "$pkg|$threadTitle"
        val isChat = pkg in VaultRepository.CHAT_PACKAGES ||
            notification.category == Notification.CATEGORY_MESSAGE

        scope.launch {
            val rule = repo.getOrCreateRule(pkg, appLabel, postTime)
            if (!rule.saveEnabled) return@launch

            if (DeleteDetector.isDeletedMarker(extracted.text)) {
                repo.markLastDeleted(threadKey)
                return@launch
            }

            val dedupHash = DedupHasher.hash(threadKey, extracted.text, postTime)
            repo.insertNotification(
                NotificationEntity(
                    packageName = pkg,
                    appLabel = appLabel,
                    threadKey = threadKey,
                    title = threadTitle,
                    text = extracted.text,
                    postedAt = postTime,
                    dedupHash = dedupHash,
                    isChat = isChat,
                    isDigestMuted = rule.digestMuted
                )
            )

            if (rule.digestMuted && rule.dismissFromShade) {
                try {
                    cancelNotification(sbn.key)
                } catch (_: Exception) {
                    // Ignore transient dismissal errors
                }
            }
        }
    }

    override fun onListenerDisconnected() {
        requestRebind(ComponentName(this, NotiListenerService::class.java))
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private data class ExtractedMessage(val title: String, val text: String)

    @Suppress("DEPRECATION")
    private fun extractContent(extras: Bundle): ExtractedMessage? {
        val convTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()
        val baseTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val msgArray = extras.getParcelableArray(Notification.EXTRA_MESSAGES)

        if (!msgArray.isNullOrEmpty()) {
            val lastBundle = msgArray.lastOrNull() as? Bundle
            val msgText = lastBundle?.getCharSequence("text")?.toString()?.trim().orEmpty()
            val sender = lastBundle?.getCharSequence("sender")?.toString()?.trim().orEmpty()
            if (msgText.isNotEmpty()) {
                val finalTitle = convTitle?.takeIf { it.isNotEmpty() }
                    ?: sender.ifEmpty { baseTitle }
                val finalBody = if (!convTitle.isNullOrEmpty() && sender.isNotEmpty() && sender != convTitle) {
                    "$sender: $msgText"
                } else {
                    msgText
                }
                return ExtractedMessage(finalTitle, finalBody)
            }
        }

        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString()
            ?.trim()
            .orEmpty()

        if (text.isEmpty()) return null
        val title = convTitle?.takeIf { it.isNotEmpty() } ?: baseTitle
        return ExtractedMessage(title, text)
    }

    companion object {
        fun isEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val target = ComponentName(context, NotiListenerService::class.java).flattenToString()
            return flat.split(':').any { it.equals(target, ignoreCase = true) }
        }
    }
}
