package com.notispool.app.data.prefs

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    AMOLED("AMOLED"),
    MATERIAL("Material")
}

data class VaultSettings(
    val disclosureAccepted: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val keepAliveEnabled: Boolean = true,
    val launcherBadgeEnabled: Boolean = true,
    val capturePaused: Boolean = false,
    val watchAlertsEnabled: Boolean = true,
    val notifPermPrompted: Boolean = false,
    val retentionDays: Int = 30,
    val digestHour: Int = 20,
    val digestMinute: Int = 0,
    val themeMode: ThemeMode = ThemeMode.DARK
)

class VaultPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("notispool_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<VaultSettings> = _settings.asStateFlow()

    private fun readSettings(): VaultSettings {
        val rawTheme = prefs.getString(KEY_THEME, ThemeMode.DARK.name) ?: ThemeMode.DARK.name
        val theme = runCatching { ThemeMode.valueOf(rawTheme) }.getOrDefault(ThemeMode.DARK)
        return VaultSettings(
            disclosureAccepted = prefs.getBoolean(KEY_DISCLOSURE, false),
            biometricLockEnabled = prefs.getBoolean(KEY_LOCK, false),
            keepAliveEnabled = prefs.getBoolean(KEY_KEEP_ALIVE, true),
            launcherBadgeEnabled = prefs.getBoolean(KEY_LAUNCHER_BADGE, true),
            capturePaused = prefs.getBoolean(KEY_PAUSED, false),
            watchAlertsEnabled = prefs.getBoolean(KEY_WATCH_ALERTS, true),
            notifPermPrompted = prefs.getBoolean(KEY_NOTIF_PROMPTED, false),
            retentionDays = prefs.getInt(KEY_RETENTION, 30),
            digestHour = prefs.getInt(KEY_DIGEST_HOUR, 20),
            digestMinute = prefs.getInt(KEY_DIGEST_MINUTE, 0),
            themeMode = theme
        )
    }

    private fun update(block: android.content.SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply(block).apply()
        _settings.value = readSettings()
    }

    fun setDisclosureAccepted(accepted: Boolean) = update { putBoolean(KEY_DISCLOSURE, accepted) }
    fun setBiometricLockEnabled(enabled: Boolean) = update { putBoolean(KEY_LOCK, enabled) }
    fun setKeepAliveEnabled(enabled: Boolean) = update { putBoolean(KEY_KEEP_ALIVE, enabled) }
    fun setLauncherBadgeEnabled(enabled: Boolean) = update { putBoolean(KEY_LAUNCHER_BADGE, enabled) }
    fun setCapturePaused(paused: Boolean) = update { putBoolean(KEY_PAUSED, paused) }
    fun setWatchAlertsEnabled(enabled: Boolean) = update { putBoolean(KEY_WATCH_ALERTS, enabled) }
    fun setNotifPermPrompted(prompted: Boolean) = update { putBoolean(KEY_NOTIF_PROMPTED, prompted) }
    fun setRetentionDays(days: Int) = update { putInt(KEY_RETENTION, days) }
    fun setThemeMode(mode: ThemeMode) = update { putString(KEY_THEME, mode.name) }

    fun setDigestTime(hour: Int, minute: Int) = update {
        putInt(KEY_DIGEST_HOUR, hour.coerceIn(0, 23))
        putInt(KEY_DIGEST_MINUTE, minute.coerceIn(0, 59))
    }

    companion object {
        private const val KEY_DISCLOSURE = "disclosure_accepted"
        private const val KEY_LOCK = "biometric_lock_enabled"
        private const val KEY_KEEP_ALIVE = "keep_alive_enabled"
        private const val KEY_LAUNCHER_BADGE = "launcher_badge_enabled"
        private const val KEY_PAUSED = "capture_paused"
        private const val KEY_WATCH_ALERTS = "watch_alerts_enabled"
        private const val KEY_NOTIF_PROMPTED = "notif_perm_prompted"
        private const val KEY_RETENTION = "retention_days"
        private const val KEY_DIGEST_HOUR = "digest_hour"
        private const val KEY_DIGEST_MINUTE = "digest_minute"
        private const val KEY_THEME = "theme_mode"
    }
}
