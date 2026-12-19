package com.notispool.app.util

import com.notispool.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed interface UpdateOutcome {
    data class UpToDate(val version: String) : UpdateOutcome
    data class Available(
        val latestVersion: String,
        val downloadUrl: String,
        val releaseUrl: String,
        val releaseNotes: String
    ) : UpdateOutcome

    data object NoPublicRelease : UpdateOutcome
    data class Error(val message: String) : UpdateOutcome
}

object UpdateChecker {
    const val GITHUB_REPO_URL = "https://github.com/sachinmandawi/Notispool"
    const val GITHUB_RELEASES_URL = "$GITHUB_REPO_URL/releases"
    const val GITHUB_ISSUES_URL = "$GITHUB_REPO_URL/issues"
    const val GITHUB_NEW_ISSUE_URL = "$GITHUB_REPO_URL/issues/new"
    private const val GITHUB_API_URL = "https://api.github.com/repos/sachinmandawi/Notispool/releases/latest"

    const val UPI_ID = "darkcaptain@ybl"
    const val BINANCE_UID = "1138545342"

    suspend fun checkForUpdates(currentVersion: String = BuildConfig.VERSION_NAME): UpdateOutcome =
        withContext(Dispatchers.IO) {
            runCatching {
                val connection = (URL(GITHUB_API_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Notispool-Android/${BuildConfig.VERSION_NAME}")
                    connectTimeout = 8_000
                    readTimeout = 8_000
                }
                try {
                    when (val code = connection.responseCode) {
                        HttpURLConnection.HTTP_OK -> {
                            val body = connection.inputStream.bufferedReader().use { it.readText() }
                            parseReleaseResponse(body, currentVersion)
                        }
                        HttpURLConnection.HTTP_NOT_FOUND -> UpdateOutcome.NoPublicRelease
                        else -> UpdateOutcome.Error("GitHub returned HTTP $code")
                    }
                } finally {
                    connection.disconnect()
                }
            }.getOrElse { err ->
                UpdateOutcome.Error(err.localizedMessage ?: "Check your internet connection")
            }
        }

    internal fun parseReleaseResponse(jsonText: String, currentVersion: String): UpdateOutcome {
        val json = JSONObject(jsonText)
        val rawTag = json.optString("tag_name", "").trim()
        val latest = normalizeVersion(rawTag)
        val releaseUrl = json.optString("html_url", GITHUB_RELEASES_URL).ifBlank { GITHUB_RELEASES_URL }
        val notes = json.optString("body", "").trim()

        var downloadUrl = releaseUrl
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                val url = asset.optString("browser_download_url", "")
                if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                    downloadUrl = url
                    break
                }
            }
        }

        return if (isNewerVersion(latest, currentVersion)) {
            UpdateOutcome.Available(
                latestVersion = rawTag.ifBlank { "v$latest" },
                downloadUrl = downloadUrl,
                releaseUrl = releaseUrl,
                releaseNotes = notes
            )
        } else {
            UpdateOutcome.UpToDate(currentVersion)
        }
    }

    internal fun isNewerVersion(latestRaw: String, currentRaw: String): Boolean {
        val latest = normalizeVersion(latestRaw)
        val current = normalizeVersion(currentRaw)
        if (latest.isEmpty()) return false

        val lParts = latest.split('.').mapNotNull { it.toIntOrNull() }
        val cParts = current.split('.').mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(lParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val l = lParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }

    fun buildBugReportUrl(
        versionName: String,
        versionCode: Int,
        manufacturer: String,
        model: String,
        sdkInt: Int,
        androidRelease: String,
        permEnabled: Boolean,
        listenerConnected: Boolean
    ): String {
        val title = "[Bug] "
        val device = listOf(manufacturer.trim(), model.trim())
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(" ")
        val body = buildString {
            appendLine("## Describe the bug")
            appendLine()
            appendLine()
            appendLine("## Steps to reproduce")
            appendLine("1. ")
            appendLine("2. ")
            appendLine()
            appendLine("## Environment")
            appendLine("- App: Notispool v$versionName ($versionCode)")
            appendLine("- Device: ${device.ifBlank { "Android" }}")
            appendLine("- Android: $androidRelease (API $sdkInt)")
            appendLine("- Notification Access: ${if (permEnabled) "enabled" else "disabled"} | Listener: ${if (listenerConnected) "connected" else "disconnected"}")
        }
        val encTitle = URLEncoder.encode(title, StandardCharsets.UTF_8.name())
        val encBody = URLEncoder.encode(body, StandardCharsets.UTF_8.name())
        return "$GITHUB_NEW_ISSUE_URL?title=$encTitle&body=$encBody"
    }

    private fun normalizeVersion(raw: String): String =
        raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
}
