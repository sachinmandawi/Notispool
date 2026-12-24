package com.notispool.app.util

import com.notispool.app.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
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

    suspend fun checkForUpdates(
        currentVersion: String = BuildConfig.VERSION_NAME,
        connectTimeoutMs: Int = 8_000,
        readTimeoutMs: Int = 8_000
    ): UpdateOutcome =
        withContext(Dispatchers.IO) {
            try {
                val connection = (URL(GITHUB_API_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Notispool-Android/${BuildConfig.VERSION_NAME}")
                    connectTimeout = connectTimeoutMs
                    readTimeout = readTimeoutMs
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

    suspend fun downloadApkWithProgress(
        context: android.content.Context,
        downloadUrl: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val outputFile = File(context.cacheDir, UPDATE_APK_FILE_NAME)
        val partFile = File(context.cacheDir, "$UPDATE_APK_FILE_NAME.part")
        var realConn: HttpURLConnection? = null
        try {
            var currentUrl = downloadUrl
            if (!isAllowedGithubUrl(currentUrl)) {
                return@withContext Result.failure(Exception("Untrusted update download URL"))
            }
            var redirectCount = 0
            while (redirectCount < 5) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 30000
                    setRequestProperty("User-Agent", "Notispool-Android/${BuildConfig.VERSION_NAME}")
                    instanceFollowRedirects = false
                }
                val code = try {
                    conn.responseCode
                } catch (e: Exception) {
                    conn.disconnect()
                    throw e
                }
                if (code == HttpURLConnection.HTTP_MOVED_PERM || code == HttpURLConnection.HTTP_MOVED_TEMP ||
                    code == HttpURLConnection.HTTP_SEE_OTHER || code == 307 || code == 308
                ) {
                    val nextUrl = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (nextUrl.isNullOrBlank()) {
                        return@withContext Result.failure(Exception("Invalid redirect URL"))
                    }
                    val resolved = URL(URL(currentUrl), nextUrl).toString()
                    if (!isAllowedGithubUrl(resolved)) {
                        return@withContext Result.failure(Exception("Blocked redirect to untrusted host"))
                    }
                    currentUrl = resolved
                    redirectCount++
                } else {
                    realConn = conn
                    break
                }
            }
            val finalConn = realConn ?: return@withContext Result.failure(Exception("Too many redirects"))
            if (finalConn.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(Exception("Download failed (HTTP ${finalConn.responseCode})"))
            }
            val totalBytes = finalConn.contentLengthLong
            val contentEncoding = finalConn.contentEncoding
            if (partFile.exists()) partFile.delete()
            var lastReportAt = 0L
            finalConn.inputStream.use { input ->
                java.io.FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var bytesRead: Int
                    var totalRead = 0L
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        if (!isActive) throw CancellationException("Download cancelled")
                        output.write(buffer, 0, bytesRead)
                        totalRead += bytesRead
                        val now = System.currentTimeMillis()
                        if (now - lastReportAt >= 80L) {
                            lastReportAt = now
                            val bytesSoFar = totalRead
                            withContext(Dispatchers.Main) {
                                onProgress(bytesSoFar, totalBytes)
                            }
                        }
                    }
                }
            }
            if (!isActive) throw CancellationException("Download cancelled")
            if (!isValidApkFile(partFile, totalBytes, contentEncoding)) {
                partFile.delete()
                return@withContext Result.failure(Exception("Downloaded APK is incomplete or invalid"))
            }
            if (outputFile.exists()) outputFile.delete()
            if (!partFile.renameTo(outputFile)) {
                partFile.copyTo(outputFile, overwrite = true)
                partFile.delete()
            }
            val finalTotal = if (totalBytes > 0L) totalBytes else outputFile.length()
            withContext(Dispatchers.Main) {
                onProgress(outputFile.length(), finalTotal)
            }
            Result.success(outputFile)
        } catch (ce: CancellationException) {
            partFile.delete()
            throw ce
        } catch (e: Exception) {
            partFile.delete()
            Result.failure(e)
        } finally {
            realConn?.disconnect()
        }
    }

    fun installDownloadedApk(context: android.content.Context, apkFile: File): Result<Unit> {
        return try {
            if (!apkFile.isFile || apkFile.length() <= 0L) {
                return Result.failure(IllegalStateException("Update APK is missing or empty"))
            }
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun downloadAndInstallApk(
        context: android.content.Context,
        downloadUrl: String,
        onProgress: (Float) -> Unit,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val outputFile = java.io.File(context.cacheDir, UPDATE_APK_FILE_NAME)
        val partFile = java.io.File(context.cacheDir, "$UPDATE_APK_FILE_NAME.part")
        var realConn: HttpURLConnection? = null
        try {
            var currentUrl = downloadUrl
            if (!isAllowedGithubUrl(currentUrl)) {
                withContext(Dispatchers.Main) { onError("Untrusted update download URL") }
                return@withContext
            }
            var redirectCount = 0
            while (redirectCount < 5) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 30000
                    setRequestProperty("User-Agent", "Notispool-Android/${BuildConfig.VERSION_NAME}")
                    instanceFollowRedirects = false
                }
                val code = try {
                    conn.responseCode
                } catch (e: Exception) {
                    conn.disconnect()
                    throw e
                }
                if (code == HttpURLConnection.HTTP_MOVED_PERM || code == HttpURLConnection.HTTP_MOVED_TEMP ||
                    code == HttpURLConnection.HTTP_SEE_OTHER || code == 307 || code == 308) {
                    val nextUrl = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (nextUrl.isNullOrBlank()) { withContext(Dispatchers.Main) { onError("Invalid redirect URL") }; return@withContext }
                    val resolved = URL(URL(currentUrl), nextUrl).toString()
                    if (!isAllowedGithubUrl(resolved)) {
                        withContext(Dispatchers.Main) { onError("Blocked redirect to untrusted host") }
                        return@withContext
                    }
                    currentUrl = resolved
                    redirectCount++
                } else {
                    realConn = conn
                    break
                }
            }
            val finalConn = realConn ?: run { withContext(Dispatchers.Main) { onError("Too many redirects") }; return@withContext }
            if (finalConn.responseCode != HttpURLConnection.HTTP_OK) {
                withContext(Dispatchers.Main) { onError("Download failed (HTTP ${finalConn.responseCode})") }
                return@withContext
            }
            val totalBytes = finalConn.contentLengthLong
            val contentEncoding = finalConn.contentEncoding
            if (partFile.exists()) partFile.delete()
            finalConn.inputStream.use { input ->
                java.io.FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    var totalRead = 0L
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        if (!isActive) throw CancellationException("Download cancelled")
                        output.write(buffer, 0, bytesRead)
                        totalRead += bytesRead
                        if (totalBytes > 0L) {
                            withContext(Dispatchers.Main) { onProgress(totalRead.toFloat() / totalBytes.toFloat()) }
                        }
                    }
                }
            }
            if (!isValidApkFile(partFile, totalBytes, contentEncoding)) {
                partFile.delete()
                withContext(Dispatchers.Main) { onError("Downloaded APK is incomplete or invalid") }
                return@withContext
            }
            if (outputFile.exists()) outputFile.delete()
            if (!partFile.renameTo(outputFile)) {
                partFile.copyTo(outputFile, overwrite = true)
                partFile.delete()
            }
            withContext(Dispatchers.Main) { onProgress(1f) }
            val installRes = installDownloadedApk(context, outputFile)
            if (installRes.isFailure) {
                val msg = installRes.exceptionOrNull()?.localizedMessage ?: "Installer unavailable"
                withContext(Dispatchers.Main) { onError(msg) }
                return@withContext
            }
            withContext(Dispatchers.Main) { onComplete() }
        } catch (ce: CancellationException) {
            partFile.delete()
            throw ce
        } catch (e: Exception) {
            partFile.delete()
            withContext(Dispatchers.Main) { onError(e.localizedMessage ?: "Download failed") }
        } finally {
            realConn?.disconnect()
        }
    }

    internal const val UPDATE_APK_FILE_NAME = "Notispool_latest_update.apk"

    internal fun isValidApkFile(file: File, expectedLength: Long, contentEncoding: String?): Boolean {
        if (!file.isFile) return false
        val len = file.length()
        if (len < 4L) return false
        val isIdentityEncoding = contentEncoding.isNullOrBlank() ||
            contentEncoding.equals("identity", ignoreCase = true)
        if (isIdentityEncoding && expectedLength > 0L && len != expectedLength) return false
        return runCatching {
            file.inputStream().use { input ->
                val magic = ByteArray(4)
                val read = input.read(magic)
                read == 4 && magic[0] == 'P'.code.toByte() && magic[1] == 'K'.code.toByte() &&
                    ((magic[2] == 0x03.toByte() && magic[3] == 0x04.toByte()) ||
                        (magic[2] == 0x05.toByte() && magic[3] == 0x06.toByte()))
            }
        }.getOrDefault(false)
    }

    fun formatReleaseNotes(raw: String): String {
        if (raw.isBlank()) return ""
        fun clean(s: String): String = s
            .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
            .replace(Regex("__(.+?)__"), "$1")
            .replace(Regex("`(.+?)`"), "$1")
            .replace(Regex("\\[(.+?)\\]\\((.+?)\\)"), "$1")
            .trim()
        val lines = raw.replace("\r\n", "\n").trim().lines()
        val out = mutableListOf<String>()
        var firstHeadingDone = false
        for (line in lines) {
            val t = line.trim()
            when {
                t.isEmpty() -> { if (out.isNotEmpty() && out.last().isNotEmpty()) out.add("") }
                t.startsWith("### ") -> out.add("🔹 " + clean(t.removePrefix("### ")))
                t.startsWith("## ") -> {
                    val title = clean(t.removePrefix("## "))
                    out.add((if (!firstHeadingDone) "✨ " else "🛠 ") + title)
                    firstHeadingDone = true
                }
                t.startsWith("# ") -> out.add("🎉 " + clean(t.removePrefix("# ")))
                t.startsWith("- ") || t.startsWith("* ") -> out.add("• " + clean(t.drop(2).trimStart()))
                Regex("^\\d+\\.\\s+").containsMatchIn(t) -> out.add("• " + clean(t.replaceFirst(Regex("^\\d+\\.\\s+"), "")))
                else -> out.add(clean(t))
            }
        }
        return out.joinToString("\n").trim()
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
