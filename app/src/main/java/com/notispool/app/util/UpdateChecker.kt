package com.notispool.app.util

import com.notispool.app.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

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

    private val ALLOWED_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    const val BUY_ME_A_COFFEE_DISPLAY = "buymeacoffee.com/smandavi202"
    const val BUY_ME_A_COFFEE_URL = "https://$BUY_ME_A_COFFEE_DISPLAY"
    const val UPI_ID = "darkcaptain@ybl"
    const val BINANCE_UID = "1138545342"

    suspend fun checkForUpdates(currentVersion: String = BuildConfig.VERSION_NAME): UpdateOutcome =
        withContext(Dispatchers.IO) {
            try {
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
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                UpdateOutcome.Error(err.localizedMessage ?: "Check your internet connection")
            }
        }

    suspend fun getReleaseNotes(version: String = BuildConfig.VERSION_NAME): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val tag = version.removePrefix("v").removePrefix("V").trim()
                val connection = (URL("https://api.github.com/repos/sachinmandawi/Notispool/releases/tags/v$tag").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Notispool-Android/${BuildConfig.VERSION_NAME}")
                    connectTimeout = 8_000
                    readTimeout = 8_000
                }
                try {
                    if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                        return@withContext Result.failure(Exception("HTTP ${connection.responseCode}"))
                    }
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    Result.success(JSONObject(body).optString("body", "").trim())
                } finally {
                    connection.disconnect()
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                Result.failure(err)
            }
        }

    internal fun isAllowedGithubUrl(url: String): Boolean {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
        val host = uri.host?.lowercase(Locale.US) ?: return false
        val validPort = uri.port == -1 || uri.port == 443
        return scheme == "https" && host in ALLOWED_HOSTS && validPort && uri.userInfo == null
    }

    internal fun isAllowedExternalUrl(url: String): Boolean =
        isAllowedGithubUrl(url) || url.trim() == BUY_ME_A_COFFEE_URL

    internal fun parseReleaseResponse(jsonText: String, currentVersion: String): UpdateOutcome {
        val json = JSONObject(jsonText)
        val rawTag = json.optString("tag_name", "").trim()
        val rawReleaseUrl = if (json.isNull("html_url")) "" else json.optString("html_url", "").trim()
        val releaseUrl = rawReleaseUrl.takeIf(::isAllowedGithubUrl) ?: GITHUB_RELEASES_URL
        val notes = if (json.isNull("body")) "" else json.optString("body", "").trim()

        var downloadUrl = releaseUrl
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = if (asset.isNull("name")) "" else asset.optString("name", "")
                val url = if (asset.isNull("browser_download_url")) "" else asset.optString("browser_download_url", "").trim()
                if (name.endsWith(".apk", ignoreCase = true) && isAllowedGithubUrl(url)) {
                    downloadUrl = url
                    break
                }
            }
        }

        return if (isNewerVersion(rawTag, currentVersion)) {
            UpdateOutcome.Available(
                latestVersion = rawTag,
                downloadUrl = downloadUrl,
                releaseUrl = releaseUrl,
                releaseNotes = notes
            )
        } else {
            UpdateOutcome.UpToDate(currentVersion)
        }
    }

    internal fun isNewerVersion(latestRaw: String, currentRaw: String): Boolean {
        val latest = parseSemVer(latestRaw) ?: return false
        val current = parseSemVer(currentRaw) ?: return false
        val maxLen = maxOf(latest.parts.size, current.parts.size)
        for (i in 0 until maxLen) {
            val l = latest.parts.getOrElse(i) { 0 }
            val c = current.parts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        // Stable release (no prerelease tag) is newer than a prerelease with same numbers.
        return latest.preRelease == null && current.preRelease != null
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

    private data class ParsedVersion(val parts: List<Int>, val preRelease: String?)

    private fun parseSemVer(raw: String): ParsedVersion? {
        val trimmed = raw.trim().removePrefix("v").removePrefix("V").substringBefore('+')
        if (trimmed.isEmpty()) return null
        val core = trimmed.substringBefore('-')
        val pre = trimmed.substringAfter('-', "").takeIf { it.isNotEmpty() }
        val segs = core.split('.')
        if (segs.isEmpty()) return null
        val parts = ArrayList<Int>(segs.size)
        for (s in segs) {
            val n = s.toIntOrNull() ?: return null
            if (n < 0) return null
            parts.add(n)
        }
        return ParsedVersion(parts = parts, preRelease = pre)
    }
}
