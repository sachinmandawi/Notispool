package com.notispool.app.service

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Person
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
import com.notispool.app.data.db.ThreadRuleEntity
import com.notispool.app.data.repo.VaultRepository
import com.notispool.app.domain.BatchExtractor
import com.notispool.app.domain.CategoryClassifier
import com.notispool.app.domain.DedupHasher
import com.notispool.app.domain.DeleteDetector
import com.notispool.app.domain.ExtractedNotificationItem
import com.notispool.app.domain.RawMessagingItem
import com.notispool.app.ui.MainActivity
import com.notispool.app.util.SpoolLogger
import com.notispool.app.widget.NotispoolWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NotiListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val seenDeleteMarkers = object : LinkedHashSet<String>() {
        override fun add(element: String): Boolean {
            val added = super.add(element)
            if (size > 256) {
                val it = iterator()
                if (it.hasNext()) {
                    it.next()
                    it.remove()
                }
            }
            return added
        }
    }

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

            val basePostTime = if (sbn.postTime > 0L) sbn.postTime else System.currentTimeMillis()
            val extractedItems = extractContentBatch(extras, basePostTime)
            if (extractedItems.isEmpty()) {
                return
            }

            val appLabel = repo.resolveAppLabel(pkg)
            val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
            val isChatNotification = pkg in VaultRepository.CHAT_PACKAGES ||
                notification.category == Notification.CATEGORY_MESSAGE ||
                template.contains("MessagingStyle", ignoreCase = true) ||
                extractedItems.any { it.fromMessagingStyle }

            scope.launch {
                try {
                    val rule = repo.getOrCreateRule(pkg, appLabel, basePostTime)
                    if (!rule.saveEnabled) {
                        SpoolLogger.i("Rule", "SKIP [disabled] $appLabel")
                        return@launch
                    }

                    val keywords = repo.getWatchKeywordsSync()
                    val ignoredWords = repo.getIgnoredWordsSync()
                    val threadRuleCache = HashMap<String, ThreadRuleEntity?>()
                    var anySavedOrFlagged = false
                    var anySaved = false

                    for (entry in extractedItems) {
                        if (entry.text.isBlank()) continue
                        if (DeleteDetector.isRedactedSensitive(entry.text)) {
                            SpoolLogger.w("Posted", "SKIP [redacted_otp] $pkg")
                            continue
                        }

                        val threadTitle = entry.title.ifBlank { appLabel }
                        val threadKey = "$pkg|$threadTitle"
                        val threadRule = threadRuleCache.getOrPut(threadKey) {
                            repo.getThreadRule(threadKey)
                        }
                        if (threadRule?.excluded == true) {
                            SpoolLogger.i("Rule", "SKIP [excluded_contact] $appLabel")
                            continue
                        }

                        if (DeleteDetector.isDeletedMarker(entry.text)) {
                            val delKey = "$threadKey|${entry.text.trim()}|${entry.postedAt / 10_000L}|${entry.occurrenceIndex}"
                            val isNewDelete = synchronized(seenDeleteMarkers) { seenDeleteMarkers.add(delKey) }
                            if (isNewDelete) {
                                repo.markLastDeleted(threadKey)
                                SpoolLogger.w("Deleted", "FLAGGED $appLabel")
                                anySavedOrFlagged = true
                            }
                            continue
                        }

                        val ignoredMatch = CategoryClassifier.matchIgnoredWord(threadTitle, entry.text, ignoredWords)
                        if (ignoredMatch != null) {
                            SpoolLogger.i("Filter", "SKIP [ignored_word] $appLabel")
                            continue
                        }

                        val category = CategoryClassifier.classify(pkg, entry.text, isChatNotification)
                        val matchedKeyword = CategoryClassifier.matchKeyword(threadTitle, entry.text, keywords)
                        val isMatched = matchedKeyword != null

                        val dedupHash = DedupHasher.hash(
                            threadKey = threadKey,
                            text = entry.text,
                            postTimeMs = entry.postedAt,
                            occurrenceIndex = entry.occurrenceIndex
                        )
                        val rowId = repo.insertNotification(
                            NotificationEntity(
                                packageName = pkg,
                                appLabel = appLabel,
                                threadKey = threadKey,
                                title = threadTitle,
                                text = entry.text,
                                postedAt = entry.postedAt,
                                dedupHash = dedupHash,
                                isChat = isChatNotification,
                                isDigestMuted = rule.digestMuted,
                                isMatched = isMatched,
                                category = category
                            )
                        )

                        if (rowId == -1L) {
                            continue
                        }

                        anySaved = true
                        anySavedOrFlagged = true
                        SpoolLogger.s("DB", "SAVED #$rowId [$category len=${entry.text.length}${if (isMatched) " MATCH" else ""}] $appLabel")

                        val isContactMuted = threadRule?.muted == true
                        if (matchedKeyword != null && !isContactMuted && repo.settings.value.watchAlertsEnabled) {
                            postWatchAlert(matchedKeyword, appLabel, threadTitle, entry.text, rowId.toInt())
                        }
                    }

                    if (rule.dismissFromShade && anySaved) {
                        runCatching { cancelNotification(sbn.key) }
                    }

                    if (anySavedOrFlagged) {
                        syncBadgeAndWidget(repo)
                    }
                } catch (ce: CancellationException) {
                    throw ce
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
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return

        val safeSlot = (id and 0x7FFFFFFF) % 500
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, "watched")
        }
        val pi = PendingIntent.getActivity(
            this,
            3000 + safeSlot,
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
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()

        runCatching {
            NotificationManagerCompat.from(this).notify(5000 + safeSlot, alert)
        }
    }

    override fun onDestroy() {
        _isConnected.value = false
        scope.cancel()
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun extractContentBatch(extras: Bundle, fallbackPostTimeMs: Long): List<ExtractedNotificationItem> {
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
            val rawItems = msgArray.mapNotNull { entry ->
                val bundle = entry as? Bundle ?: return@mapNotNull null
                val msgText = runCatching {
                    bundle.getCharSequence("text")?.toString()?.trim()
                }.getOrNull().orEmpty()
                if (msgText.isEmpty()) return@mapNotNull null

                val senderName = runCatching {
                    bundle.getCharSequence("sender")?.toString()?.trim()
                }.getOrNull().orEmpty()
                    .ifEmpty {
                        val person = when {
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                                runCatching { bundle.getParcelable("sender_person", Person::class.java) }.getOrNull()
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ->
                                runCatching {
                                    @Suppress("DEPRECATION")
                                    bundle.getParcelable("sender_person") as? Person
                                }.getOrNull()
                            else -> null
                        }
                        person?.name?.toString()?.trim().orEmpty()
                    }
                val msgTime = runCatching { bundle.getLong("time", 0L) }.getOrDefault(0L)
                RawMessagingItem(sender = senderName, text = msgText, timestampMs = msgTime)
            }
            val extracted = BatchExtractor.extractFromMessagingItems(
                conversationTitle = convTitle,
                baseTitle = baseTitle,
                fallbackPostTimeMs = fallbackPostTimeMs,
                items = rawItems
            )
            if (extracted.isNotEmpty()) return extracted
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

        val body = listOfNotNull(bigText, textLines, plainText, subText)
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()

        if (body.isEmpty()) return emptyList()
        val title = convTitle?.takeIf { it.isNotEmpty() } ?: baseTitle
        return listOf(
            ExtractedNotificationItem(
                title = title,
                text = body,
                postedAt = fallbackPostTimeMs,
                occurrenceIndex = 0,
                fromMessagingStyle = false
            )
        )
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
