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

    private val TXT_HEADER_REGEX = Regex("""^\[(\d{4}-\d{2}-\d{2}\s+\d{2}:\d{2})]\s+(.+?)\s+\|\s+(.+?)\s+\[([A-Z,_]+)]\s*$""")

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
                }.joinToString(",")
                appendLine("[${fmt.format(Date(n.postedAt))}] ${n.appLabel} | ${n.title} [$flags]")
                appendLine("  ${n.text.replace('\n', ' ')}")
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
                        put("isRead", n.isRead)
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
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val pkg = item.optString("packageName").trim()
            val title = item.optString("title").trim()
            val text = item.optString("text").trim()
            if (pkg.isEmpty() || title.isEmpty() || text.isEmpty()) continue

            val appLabel = item.optString("appLabel").trim().ifEmpty { resolveLabel(pkg) }
            val postedAt = item.optLong("postedAt", 0L).takeIf { it > 0L } ?: System.currentTimeMillis()
            val threadKey = item.optString("threadKey").trim().ifEmpty { "$pkg|$title" }
            val isChat = if (item.has("isChat")) item.optBoolean("isChat") else pkg in chatPackages
            val rawCategory = item.optString("category").trim().lowercase(Locale.US)
            val category = rawCategory.ifEmpty { CategoryClassifier.classify(pkg, text, isChat) }
            val isDeleted = item.optBoolean("isDeleted", false)
            val isRead = if (item.has("isRead")) item.optBoolean("isRead", true) else true
            val isMatched = item.optBoolean("isMatched", false)
            val dedupHash = DedupHasher.hash(threadKey, text, postedAt)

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
                    isRead = isRead,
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
                    val pkg = LABEL_TO_PACKAGE[appLabel.lowercase(Locale.US)]
                        ?: "imported.${appLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")}"
                    val threadKey = "$pkg|$title"
                    val isDeleted = "DELETED" in flags
                    val isMatched = "WATCH" in flags
                    val category = flags.firstOrNull { it in setOf("CHAT", "FINANCE", "SOCIAL", "PROMO", "SYSTEM") }
                        ?.lowercase(Locale.US) ?: CategoryClassifier.SYSTEM
                    val isChat = category == CategoryClassifier.CHAT || pkg in chatPackages
                    val dedupHash = DedupHasher.hash(threadKey, body, postedAt)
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
                            isRead = true,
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
