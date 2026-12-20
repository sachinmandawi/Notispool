package com.notispool.app.domain

import com.notispool.app.data.db.NotificationEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Serializes and parses offline Notispool vault backups (JSON primary, TXT fallback).
 */
object VaultBackupCodec {

    private const val BUCKET_MS = 10_000L
    private val TXT_HEADER_REGEX = Regex("""^\[(\d{4}-\d{2}-\d{2}\s+\d{2}:\d{2})]\s+(.+?)\s+\|\s+(.+?)\s+\[([A-Z,_]+)]\s*$""")

    private fun safeOptString(obj: JSONObject, key: String): String {
        return if (obj.isNull(key)) "" else obj.optString(key, "").trim()
    }

    private fun sanitizeLine(value: String): String =
        value.replace('\r', ' ').replace('\n', ' ').trim()

    fun encodeTxt(items: List<NotificationEntity>): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        return buildString {
            appendLine("Notispool Export (${items.size} items)")
            appendLine("----------------------------------------")
            items.forEach { n ->
                val flags = buildList {
                    add(n.category.uppercase(Locale.US))
                    if (n.isDeleted) add("DELETED")
                    if (n.isMatched) add("WATCH")
                    if (n.isDigestMuted) add("MUTED")
                    if (n.isStarred) add("STAR")
                }.joinToString(",")
                appendLine("[${fmt.format(Date(n.postedAt))}] ${sanitizeLine(n.appLabel)} | ${sanitizeLine(n.title)} [$flags]")
                appendLine("  ${sanitizeLine(n.text)}")
            }
        }
    }

    fun encodeJson(items: List<NotificationEntity>, exportedAtMs: Long = System.currentTimeMillis()): String {
        val root = JSONObject().apply {
            put("app", "Notispool")
            put("version", 2)
            put("exportedAt", exportedAtMs)
            put("count", items.size)
            val arr = JSONArray()
            items.forEach { n ->
                arr.put(
                    JSONObject().apply {
                        put("id", n.id)
                        put("packageName", n.packageName)
                        put("appLabel", n.appLabel)
                        put("threadKey", n.threadKey)
                        put("title", n.title)
                        put("text", n.text)
                        put("postedAt", n.postedAt)
                        put("category", n.category)
                        put("isChat", n.isChat)
                        put("isDeleted", n.isDeleted)
                        put("isStarred", n.isStarred)
                        put("isRead", n.isRead)
                        put("isDigestMuted", n.isDigestMuted)
                        put("isMatched", n.isMatched)
                    }
                )
            }
            put("items", arr)
        }
        return root.toString(2)
    }

    fun decodeBackup(
        raw: String,
        chatPackages: Set<String>,
        resolveLabel: (String) -> String
    ): List<NotificationEntity> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()

        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            return decodeJson(trimmed, chatPackages, resolveLabel)
        }
        return decodeTxt(trimmed, chatPackages)
    }

    private fun decodeJson(
        trimmed: String,
        chatPackages: Set<String>,
        resolveLabel: (String) -> String
    ): List<NotificationEntity> {
        val arr: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            else -> {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("items") ?: throw IllegalArgumentException("Missing items array")
            }
        }

        val out = ArrayList<NotificationEntity>(arr.length())
        val seenBuckets = HashMap<String, Int>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val pkg = safeOptString(item, "packageName")
            val title = safeOptString(item, "title")
            val text = safeOptString(item, "text")
            if (pkg.isEmpty() || title.isEmpty() || text.isEmpty()) continue

            val appLabel = safeOptString(item, "appLabel").ifEmpty { resolveLabel(pkg) }
            val postedAt = item.optLong("postedAt", 0L).takeIf { it > 0L } ?: System.currentTimeMillis()
            val threadKey = safeOptString(item, "threadKey").ifEmpty { "$pkg|$title" }
            val isChat = if (item.has("isChat") && !item.isNull("isChat")) item.optBoolean("isChat") else pkg in chatPackages
            val rawCategory = safeOptString(item, "category").lowercase(Locale.US)
            val category = if (rawCategory in CategoryClassifier.ALL_CATEGORIES) {
                rawCategory
            } else {
                CategoryClassifier.classify(pkg, text, isChat)
            }
            val isDeleted = !item.isNull("isDeleted") && item.optBoolean("isDeleted", false)
            val isStarred = !item.isNull("isStarred") && item.optBoolean("isStarred", false)
            val isRead = if (item.has("isRead") && !item.isNull("isRead")) item.optBoolean("isRead", true) else true
            val isDigestMuted = !item.isNull("isDigestMuted") && item.optBoolean("isDigestMuted", false)
            val isMatched = !item.isNull("isMatched") && item.optBoolean("isMatched", false)
            val bucketKey = "$threadKey|${text.trim()}|${postedAt / BUCKET_MS}"
            val occ = seenBuckets[bucketKey] ?: 0
            seenBuckets[bucketKey] = occ + 1
            val dedupHash = DedupHasher.hash(threadKey, text, postedAt, occ)

            out.add(
                NotificationEntity(
                    packageName = pkg,
                    appLabel = appLabel,
                    threadKey = threadKey,
                    title = title,
                    text = text,
                    postedAt = postedAt,
                    dedupHash = dedupHash,
                    isChat = isChat,
                    isDeleted = isDeleted,
                    isStarred = isStarred,
                    isRead = isRead,
                    isDigestMuted = isDigestMuted,
                    isMatched = isMatched,
                    category = category
                )
            )
        }
        return out
    }

    private fun decodeTxt(
        trimmed: String,
        chatPackages: Set<String>
    ): List<NotificationEntity> {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val lines = trimmed.lines()
        val out = mutableListOf<NotificationEntity>()
        val seenBuckets = HashMap<String, Int>()
        var i = 0
        while (i < lines.size) {
            val match = TXT_HEADER_REGEX.matchEntire(lines[i].trimEnd())
            if (match != null) {
                val dateStr = match.groupValues[1]
                val appLabel = match.groupValues[2].trim()
                val title = match.groupValues[3].trim()
                val flags = match.groupValues[4].split(',').map { it.trim() }
                val body = if (i + 1 < lines.size && lines[i + 1].startsWith("  ")) {
                    i++
                    lines[i].trim()
                } else {
                    ""
                }
                if (appLabel.isNotEmpty() && title.isNotEmpty() && body.isNotEmpty()) {
                    val postedAt = runCatching { fmt.parse(dateStr)?.time }.getOrNull() ?: System.currentTimeMillis()
                    val slug = appLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
                        .ifEmpty { (appLabel.hashCode() and 0x7FFFFFFF).toString(16) }
                    val pkg = LABEL_TO_PACKAGE[appLabel.lowercase(Locale.US)] ?: "imported.$slug"
                    val threadKey = "$pkg|$title"
                    val isDeleted = "DELETED" in flags
                    val isMatched = "WATCH" in flags
                    val isDigestMuted = "MUTED" in flags
                    val isStarred = "STAR" in flags
                    val category = flags.firstOrNull { it in setOf("CHAT", "FINANCE", "SOCIAL", "PROMO", "SYSTEM") }
                        ?.lowercase(Locale.US) ?: CategoryClassifier.SYSTEM
                    val isChat = category == CategoryClassifier.CHAT || pkg in chatPackages
                    val bucketKey = "$threadKey|${body.trim()}|${postedAt / BUCKET_MS}"
                    val occ = seenBuckets[bucketKey] ?: 0
                    seenBuckets[bucketKey] = occ + 1
                    val dedupHash = DedupHasher.hash(threadKey, body, postedAt, occ)
                    out.add(
                        NotificationEntity(
                            packageName = pkg,
                            appLabel = appLabel,
                            threadKey = threadKey,
                            title = title,
                            text = body,
                            postedAt = postedAt,
                            dedupHash = dedupHash,
                            isChat = isChat,
                            isDeleted = isDeleted,
                            isStarred = isStarred,
                            isRead = true,
                            isDigestMuted = isDigestMuted,
                            isMatched = isMatched,
                            category = category
                        )
                    )
                }
            }
            i++
        }
        return out
    }

    private val LABEL_TO_PACKAGE = mapOf(
        "whatsapp" to "com.whatsapp",
        "wa business" to "com.whatsapp.w4b",
        "telegram" to "org.telegram.messenger",
        "instagram" to "com.instagram.android",
        "signal" to "org.thoughtcrime.securesms",
        "gmail" to "com.google.android.gm"
    )
}
