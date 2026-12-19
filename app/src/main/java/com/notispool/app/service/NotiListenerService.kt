package com.notispool.app.service

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.notispool.app.NotispoolApp
import com.notispool.app.R
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.data.repo.VaultRepository
import com.notispool.app.domain.CategoryClassifier
import com.notispool.app.domain.DedupHasher
import com.notispool.app.domain.DeleteDetector
import com.notispool.app.ui.MainActivity
import com.notispool.app.util.SpoolLogger
import com.notispool.app.widget.NotispoolWidgetProvider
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
        if (sbn == null) return
        try {
            val pkg = sbn.packageName ?: return
            if (pkg == packageName) return

            val repo = (application as NotispoolApp).repository
            if (repo.settings.value.capturePaused) {
                SpoolLogger.i("Posted", "SKIP [paused] $pkg")
                return
            }

            val notification = sbn.notification ?: return
            val extras = notification.extras ?: return

            if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) {
                return
            }
            if (sbn.isOngoing) return

            val extracted = extractContent(extras)
            if (extracted == null || extracted.text.isBlank()) {
                return
            }
            if (DeleteDetector.isRedactedSensitive(extracted.text)) {
                SpoolLogger.w("Posted", "SKIP [redacted_otp] $pkg")
                return
            }

            val appLabel = repo.resolveAppLabel(pkg)
            val postTime = if (sbn.postTime > 0L) sbn.postTime else System.currentTimeMillis()
            val threadTitle = extracted.title.ifBlank { appLabel }
            val threadKey = "$pkg|$threadTitle"
            val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
            val isChat = pkg in VaultRepository.CHAT_PACKAGES ||
                notification.category == Notification.CATEGORY_MESSAGE ||
                template.contains("MessagingStyle", ignoreCase = true) ||
                extracted.fromMessagingStyle
            val category = CategoryClassifier.classify(pkg, extracted.text, isChat)

            scope.launch {
                try {
                    val rule = repo.getOrCreateRule(pkg, appLabel, postTime)
                    if (!rule.saveEnabled) {
                        SpoolLogger.i("Rule", "SKIP [disabled] $appLabel")
                        return@launch
                    }

                    if (DeleteDetector.isDeletedMarker(extracted.text)) {
                        repo.markLastDeleted(threadKey)
                        SpoolLogger.w("Deleted", "FLAGGED $appLabel | $threadTitle")
                        syncBadgeAndWidget(repo)
                        return@launch
                    }

                    val keywords = repo.getWatchKeywordsSync()
                    val matchedKeyword = CategoryClassifier.matchKeyword(threadTitle, extracted.text, keywords)
                    val isMatched = matchedKeyword != null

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
                            isDigestMuted = rule.digestMuted,
                            isMatched = isMatched,
                            category = category
                        )
                    )

                    if (rowId == -1L) {
                        return@launch
                    }

                    val snippet = extracted.text.take(40)
                    SpoolLogger.s("DB", "SAVED #$rowId [$category${if (isMatched) " MATCH=$matchedKeyword" else ""}] $appLabel | $threadTitle: $snippet")

                    if (isMatched && repo.settings.value.watchAlertsEnabled) {
                        postWatchAlert(matchedKeyword!!, appLabel, threadTitle, extracted.text, rowId.toInt())
                    }

                    if (rule.dismissFromShade || rule.digestMuted) {
                        if (rule.dismissFromShade) {
                            runCatching { cancelNotification(sbn.key) }
                        }
                    }

                    syncBadgeAndWidget(repo)
                } catch (t: Throwable) {
                    SpoolLogger.e("DB", "Save failed for $pkg", t)
                }
            }
        } catch (t: Throwable) {
            SpoolLogger.e("Posted", "Unhandled error", t)
        }
    }

    private suspend fun syncBadgeAndWidget(repo: VaultRepository) {
        val today = repo.getTodayCountSync()
        val deleted = repo.getDeletedCountSync()
        val muted = repo.getMutedCountToday()
        val unread = repo.getUnreadCountSync()
        KeepAliveService.updateCounts(this, today, deleted, unread)
        LauncherBadge.sync(this, unread, repo.settings.value.launcherBadgeEnabled)
        NotispoolWidgetProvider.updateAll(this, today, deleted, muted)
    }

    private fun postWatchAlert(keyword: String, appLabel: String, title: String, text: String, id: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, "watched")
        }
        val pi = PendingIntent.getActivity(
            this,
            3000 + (id % 500),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alert = NotificationCompat.Builder(this, NotispoolApp.WATCH_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notispool)
            .setContentTitle("Match \"$keyword\" • $appLabel")
            .setContentText("$title: $text")
            .setStyle(NotificationCompat.BigTextStyle().bigText("$title: $text"))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        runCatching {
            NotificationManagerCompat.from(this).notify(5000 + (id % 500), alert)
        }
    }

    override fun onDestroy() {
        _isConnected.value = false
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
