package com.notispool.app.util

import android.content.Context
import android.os.Build
import com.notispool.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LogLevel(val code: String) {
    INFO("I"),
    SAVED("S"),
    WARN("W"),
    ERROR("E")
}

data class LogEntry(
    val id: Long,
    val timestampMs: Long,
    val level: LogLevel,
    val tag: String,
    val message: String
) {
    fun formatLine(): String {
        val time = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date(timestampMs))
        return "$time [${level.code}] $tag: $message"
    }
}

object SpoolLogger {
    private const val MAX_ENTRIES = 300
    private const val LOG_FILE_NAME = "spool_logs.txt"

    private val lock = Any()
    private var nextId = 1L
    private var logFile: File? = null

    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    fun init(context: Context) {
        synchronized(lock) {
            if (logFile != null) return
            val file = File(context.applicationContext.filesDir, LOG_FILE_NAME)
            logFile = file
            if (file.exists()) {
                val restored = runCatching {
                    file.readLines().takeLast(MAX_ENTRIES).mapNotNull(::parseLine)
                }.getOrDefault(emptyList())
                _entries.value = restored.reversed()
            }
        }
        i("App", "Started v${BuildConfig.VERSION_NAME} (API ${Build.VERSION.SDK_INT}, ${Build.MANUFACTURER} ${Build.MODEL})")
    }

    fun i(tag: String, message: String) = append(LogLevel.INFO, tag, message)
    fun s(tag: String, message: String) = append(LogLevel.SAVED, tag, message)
    fun w(tag: String, message: String) = append(LogLevel.WARN, tag, message)

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        val detail = if (throwable != null) {
            "$message | ${throwable.javaClass.simpleName}: ${throwable.message}"
        } else {
            message
        }
        append(LogLevel.ERROR, tag, detail)
    }

    private fun append(level: LogLevel, tag: String, message: String) {
        val cleanMsg = message.replace('\n', ' ').trim()
        val entry: LogEntry
        val fileToWrite: File?
        synchronized(lock) {
            entry = LogEntry(
                id = nextId++,
                timestampMs = System.currentTimeMillis(),
                level = level,
                tag = tag,
                message = cleanMsg
            )
            val updated = (listOf(entry) + _entries.value).take(MAX_ENTRIES)
            _entries.value = updated
            fileToWrite = logFile
            if (fileToWrite != null) {
                runCatching {
                    val serialized = updated.asReversed().joinToString("\n") {
                        "${it.timestampMs}|${it.level.name}|${it.tag}|${it.message}"
                    }
                    fileToWrite.writeText(serialized)
                }
            }
        }
    }

    private fun parseLine(line: String): LogEntry? {
        val parts = line.split('|', limit = 4)
        if (parts.size < 4) return null
        val ts = parts[0].toLongOrNull() ?: return null
        val lvl = runCatching { LogLevel.valueOf(parts[1]) }.getOrDefault(LogLevel.INFO)
        return LogEntry(id = nextId++, timestampMs = ts, level = lvl, tag = parts[2], message = parts[3])
    }

    fun clear() {
        synchronized(lock) {
            _entries.value = emptyList()
            runCatching { logFile?.delete() }
        }
        i("Logs", "Cleared")
    }

    fun exportText(permEnabled: Boolean, listenerConnected: Boolean, totalSaved: Int): String {
        val header = buildString {
            appendLine("Notispool Diagnostic Report")
            appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} | Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("PermissionEnabled: $permEnabled | ListenerConnected: $listenerConnected | SavedInDB: $totalSaved")
            appendLine("----------------------------------------")
        }
        val body = _entries.value.asReversed().joinToString("\n") { it.formatLine() }
        return header + body.ifEmpty { "(no log entries)" }
    }
}
