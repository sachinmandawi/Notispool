package com.notispool.app.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.notispool.app.NotispoolApp
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.data.repo.VaultRepository
import com.notispool.app.domain.DedupHasher
import com.notispool.app.domain.DeleteDetector
import com.notispool.app.util.SpoolLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NotiListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        val activeCount = runCatching { activeNotifications?.size ?: 0 }.getOrDefault(-1)
        SpoolLogger.s("Listener", "CONNECTED (activeNotifications=$activeCount)")
        val app = application as? NotispoolApp
        if (app?.repository?.settings?.value?.keepAliveEnabled == true) {
            KeepAliveService.start(this)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
        SpoolLogger.w("Listener", "DISCONNECTED - requesting rebind")
        requestRebindSafe(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) {
            SpoolLogger.w("Posted", "SKIP [null_sbn]")
            return
        }
        try {
            val pkg = sbn.packageName ?: return
            if (pkg == packageName) {
                SpoolLogger.i("Posted", "SKIP [self] id=${sbn.id}")
                return
            }

            val notification = sbn.notification
            if (notification == null) {
                SpoolLogger.w("Posted", "SKIP [null_notification] $pkg")
                return
            }

            val extras = notification.extras
            if (extras == null) {
                SpoolLogger.w("Posted", "SKIP [null_extras] $pkg")
                return
            }

            val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
            if (isGroupSummary) {
                val preview = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.take(36).orEmpty()
                SpoolLogger.i("Posted", "SKIP [group_summary] $pkg ${if (preview.isNotEmpty()) "| $preview" else ""}")
                return
            }

            if (sbn.isOngoing) {
                if (notification.category != Notification.CATEGORY_PROGRESS) {
                    SpoolLogger.i("Posted", "SKIP [ongoing] $pkg")
                }
                return
            }

            val extracted = extractContent(extras)
            if (extracted == null || extracted.text.isBlank()) {
                val keys = runCatching { extras.keySet().take(8).joinToString(",") }.getOrDefault("?")
                SpoolLogger.w("Posted", "SKIP [empty_text] $pkg keys=[$keys]")
                return
            }

            if (DeleteDetector.isRedactedSensitive(extracted.text)) {
                SpoolLogger.w("Posted", "SKIP [redacted_otp] $pkg")
                return
            }

            val repo = (application as NotispoolApp).repository
            val appLabel = repo.resolveAppLabel(pkg)
            val postTime = if (sbn.postTime > 0L) sbn.postTime else System.currentTimeMillis()
            val threadTitle = extracted.title.ifBlank { appLabel }
            val threadKey = "$pkg|$threadTitle"
            val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
            val isChat = pkg in VaultRepository.CHAT_PACKAGES ||
                notification.category == Notification.CATEGORY_MESSAGE ||
                template.contains("MessagingStyle", ignoreCase = true) ||
                extracted.fromMessagingStyle

            scope.launch {
                try {
                    val rule = repo.getOrCreateRule(pkg, appLabel, postTime)
                    if (!rule.saveEnabled) {
                        SpoolLogger.i("Rule", "SKIP [save_disabled] $appLabel ($pkg)")
                        return@launch
                    }

                    if (DeleteDetector.isDeletedMarker(extracted.text)) {
                        repo.markLastDeleted(threadKey)
                        SpoolLogger.w("Deleted", "FLAGGED $appLabel | $threadTitle")
                        return@launch
                    }

                    val dedupHash = DedupHasher.hash(threadKey, extracted.text, postTime)
                    val rowId = repo.insertNotification(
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

                    val snippet = extracted.text.take(40)
                    if (rowId == -1L) {
                        SpoolLogger.i("DB", "SKIP [duplicate] $appLabel | $threadTitle: $snippet")
                    } else {
                        SpoolLogger.s("DB", "SAVED #$rowId [chat=$isChat muted=${rule.digestMuted}] $appLabel | $threadTitle: $snippet")
                    }

                    if (rule.digestMuted && rule.dismissFromShade) {
                        runCatching { cancelNotification(sbn.key) }
                            .onFailure { SpoolLogger.w("Shade", "Dismiss failed for $appLabel: ${it.message}") }
                    }
                } catch (t: Throwable) {
                    SpoolLogger.e("DB", "Save failed for $pkg", t)
                }
            }
        } catch (t: Throwable) {
            SpoolLogger.e("Posted", "Unhandled error", t)
        }
    }

    override fun onDestroy() {
        _isConnected.value = false
        SpoolLogger.i("Listener", "Service destroyed")
        scope.cancel()
        super.onDestroy()
    }

    private data class ExtractedMessage(
        val title: String,
        val text: String,
        val fromMessagingStyle: Boolean = false
    )

    @Suppress("DEPRECATION")
    private fun extractContent(extras: Bundle): ExtractedMessage? {
        val convTitle = runCatching {
            extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()
        }.getOrNull()
        val baseTitle = runCatching {
            extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
        }.getOrNull().orEmpty()

        val msgArray = runCatching {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        }.onFailure {
            SpoolLogger.w("Extract", "EXTRA_MESSAGES read failed: ${it.javaClass.simpleName}")
        }.getOrNull()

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
                return ExtractedMessage(finalTitle, finalBody, fromMessagingStyle = true)
            }
        }

        val bigText = runCatching {
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
        }.getOrNull()
        val plainText = runCatching {
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
        }.getOrNull()
        val textLines = runCatching {
            extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.mapNotNull { it?.toString()?.trim() }
                ?.filter { it.isNotEmpty() }
                ?.joinToString("\n")
        }.getOrNull()
        val subText = runCatching {
            extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim()
        }.getOrNull()

        val body = listOfNotNull(bigText, plainText, textLines, subText)
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()

        if (body.isEmpty()) return null
        val title = convTitle?.takeIf { it.isNotEmpty() } ?: baseTitle
        return ExtractedMessage(title, body, fromMessagingStyle = false)
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        @Volatile
        private var lastForceRebindAtMs = 0L

        fun isEnabled(context: Context): Boolean {
            return runCatching {
                val flat = Settings.Secure.getString(
                    context.contentResolver,
                    "enabled_notification_listeners"
                ) ?: return false
                val target = ComponentName(context, NotiListenerService::class.java).flattenToString()
                val shortTarget = ComponentName(context, NotiListenerService::class.java).flattenToShortString()
                flat.split(':').any {
                    it.equals(target, ignoreCase = true) || it.equals(shortTarget, ignoreCase = true)
                }
            }.onFailure {
                SpoolLogger.e("Listener", "isEnabled check failed", it)
            }.getOrDefault(false)
        }

        fun requestRebindSafe(context: Context) {
            runCatching {
                requestRebind(ComponentName(context, NotiListenerService::class.java))
                SpoolLogger.i("Listener", "requestRebind() sent")
            }.onFailure {
                SpoolLogger.e("Listener", "requestRebind() failed", it)
            }
        }

        fun forceRebind(context: Context, ignoreCooldown: Boolean = false) {
            val now = System.currentTimeMillis()
            if (!ignoreCooldown && now - lastForceRebindAtMs < 5_000L) return
            lastForceRebindAtMs = now

            runCatching {
                val cn = ComponentName(context.applicationContext, NotiListenerService::class.java)
                val pm = context.applicationContext.packageManager
                pm.setComponentEnabledSetting(
                    cn,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
                pm.setComponentEnabledSetting(
                    cn,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
                requestRebind(cn)
                SpoolLogger.w("Listener", "FORCE_REBIND component toggle executed")
            }.onFailure {
                SpoolLogger.e("Listener", "FORCE_REBIND failed", it)
            }
        }
    }
}
