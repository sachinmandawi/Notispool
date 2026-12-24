package com.notispool.app.data.prefs

import android.content.Context
import com.notispool.app.ui.theme.SpoolThemeCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    SYSTEM("Auto"),
    LIGHT("Light"),
    DARK("Dark"),
    MATERIAL("Material")
}

data class VaultSettings(
    val disclosureAccepted: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val keepAliveEnabled: Boolean = true,
    val launcherBadgeEnabled: Boolean = true,
    val capturePaused: Boolean = false,
    val watchAlertsEnabled: Boolean = true,
    val updateNotificationsEnabled: Boolean = true,
    val notifPermPrompted: Boolean = false,
    val retentionDays: Int = 30,
    val digestHour: Int = 20,
    val digestMinute: Int = 0,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val lightThemeId: String = SpoolThemeCatalog.LIGHT_DEFAULT,
    val darkThemeId: String = SpoolThemeCatalog.DARK_DEFAULT
)

class VaultPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("notispool_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<VaultSettings> = _settings.asStateFlow()

    private fun readSettings(): VaultSettings {
        val rawTheme = prefs.getString(KEY_THEME, ThemeMode.LIGHT.name) ?: ThemeMode.LIGHT.name
        val migratedAmoled = rawTheme.equals("AMOLED", ignoreCase = true)
        val theme = if (migratedAmoled) {
            ThemeMode.DARK
        } else {
            runCatching { ThemeMode.valueOf(rawTheme) }.getOrDefault(ThemeMode.LIGHT)
        }
        val savedLightId = prefs.getString(KEY_LIGHT_THEME_ID, null)
            ?.takeIf { SpoolThemeCatalog.find(it)?.dark == false }
            ?: SpoolThemeCatalog.LIGHT_DEFAULT
        val savedDarkId = prefs.getString(KEY_DARK_THEME_ID, null)
            ?.takeIf { SpoolThemeCatalog.find(it)?.dark == true }
            ?: if (migratedAmoled) SpoolThemeCatalog.AMOLED_ID else SpoolThemeCatalog.DARK_DEFAULT
        return VaultSettings(
            disclosureAccepted = prefs.getBoolean(KEY_DISCLOSURE, false),
            biometricLockEnabled = prefs.getBoolean(KEY_LOCK, false),
            keepAliveEnabled = prefs.getBoolean(KEY_KEEP_ALIVE, true),
            launcherBadgeEnabled = prefs.getBoolean(KEY_LAUNCHER_BADGE, true),
            capturePaused = prefs.getBoolean(KEY_PAUSED, false),
            watchAlertsEnabled = prefs.getBoolean(KEY_WATCH_ALERTS, true),
            updateNotificationsEnabled = prefs.getBoolean(KEY_UPDATE_NOTIFICATIONS, true),
            notifPermPrompted = prefs.getBoolean(KEY_NOTIF_PROMPTED, false),
            retentionDays = prefs.getInt(KEY_RETENTION, 30),
            digestHour = prefs.getInt(KEY_DIGEST_HOUR, 20),
            digestMinute = prefs.getInt(KEY_DIGEST_MINUTE, 0),
            themeMode = theme,
            lightThemeId = savedLightId,
            darkThemeId = savedDarkId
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
    fun setUpdateNotificationsEnabled(enabled: Boolean) = update { putBoolean(KEY_UPDATE_NOTIFICATIONS, enabled) }
    fun setNotifPermPrompted(prompted: Boolean) = update { putBoolean(KEY_NOTIF_PROMPTED, prompted) }
    fun setRetentionDays(days: Int) = update { putInt(KEY_RETENTION, days) }
    fun setThemeMode(mode: ThemeMode) = update { putString(KEY_THEME, mode.name) }

    fun selectTheme(id: String, dark: Boolean) = update {
        if (dark) putString(KEY_DARK_THEME_ID, id) else putString(KEY_LIGHT_THEME_ID, id)
        val currentRaw = prefs.getString(KEY_THEME, ThemeMode.LIGHT.name) ?: ThemeMode.LIGHT.name
        val currentMode = if (currentRaw.equals("AMOLED", ignoreCase = true)) {
            ThemeMode.DARK
        } else {
            runCatching { ThemeMode.valueOf(currentRaw) }.getOrDefault(ThemeMode.LIGHT)
        }
        // Keep Auto following the system; switch fixed/Material modes to the picked side so it shows right away.
        if (currentMode != ThemeMode.SYSTEM) {
            putString(KEY_THEME, if (dark) ThemeMode.DARK.name else ThemeMode.LIGHT.name)
        }
    }

    fun setDigestTime(hour: Int, minute: Int) = update {
        putInt(KEY_DIGEST_HOUR, hour.coerceIn(0, 23))
        putInt(KEY_DIGEST_MINUTE, minute.coerceIn(0, 59))
    }

    fun getLastUpdateCheckMs(): Long = prefs.getLong(KEY_LAST_UPDATE_CHECK_MS, 0L)
    fun setLastUpdateCheckMs(value: Long) {
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK_MS, value).apply()
    }

    fun getLastNotifiedUpdateVersion(): String? = prefs.getString(KEY_LAST_NOTIFIED_UPDATE_VERSION, null)
    fun setLastNotifiedUpdateVersion(tag: String?) {
        prefs.edit().putString(KEY_LAST_NOTIFIED_UPDATE_VERSION, tag).apply()
    }

    companion object {
        private const val KEY_DISCLOSURE = "disclosure_accepted"
        private const val KEY_LOCK = "biometric_lock_enabled"
        private const val KEY_KEEP_ALIVE = "keep_alive_enabled"
        private const val KEY_LAUNCHER_BADGE = "launcher_badge_enabled"
        private const val KEY_PAUSED = "capture_paused"
        private const val KEY_WATCH_ALERTS = "watch_alerts_enabled"
        private const val KEY_UPDATE_NOTIFICATIONS = "update_notifications_enabled"
        private const val KEY_NOTIF_PROMPTED = "notif_perm_prompted"
        private const val KEY_RETENTION = "retention_days"
        private const val KEY_DIGEST_HOUR = "digest_hour"
        private const val KEY_DIGEST_MINUTE = "digest_minute"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_LIGHT_THEME_ID = "light_theme_id"
        private const val KEY_DARK_THEME_ID = "dark_theme_id"
        private const val KEY_LAST_UPDATE_CHECK_MS = "last_update_check_ms"
        private const val KEY_LAST_NOTIFIED_UPDATE_VERSION = "last_notified_update_version"
    }
}
