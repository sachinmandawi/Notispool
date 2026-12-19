package com.notispool.app.data.prefs

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VaultSettings(
    val disclosureAccepted: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val keepAliveEnabled: Boolean = true,
    val retentionDays: Int = 30,
    val digestHour: Int = 20,
    val digestMinute: Int = 0
)

class VaultPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("notispool_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<VaultSettings> = _settings.asStateFlow()

    private fun readSettings() = VaultSettings(
        disclosureAccepted = prefs.getBoolean(KEY_DISCLOSURE, false),
        biometricLockEnabled = prefs.getBoolean(KEY_LOCK, false),
        keepAliveEnabled = prefs.getBoolean(KEY_KEEP_ALIVE, true),
        retentionDays = prefs.getInt(KEY_RETENTION, 30),
        digestHour = prefs.getInt(KEY_DIGEST_HOUR, 20),
        digestMinute = prefs.getInt(KEY_DIGEST_MINUTE, 0)
    )

    fun setDisclosureAccepted(accepted: Boolean) {
        prefs.edit().putBoolean(KEY_DISCLOSURE, accepted).apply()
        _settings.value = readSettings()
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCK, enabled).apply()
        _settings.value = readSettings()
    }

    fun setKeepAliveEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_ALIVE, enabled).apply()
        _settings.value = readSettings()
    }

    fun setRetentionDays(days: Int) {
        prefs.edit().putInt(KEY_RETENTION, days).apply()
        _settings.value = readSettings()
    }

    fun setDigestTime(hour: Int, minute: Int) {
        prefs.edit()
            .putInt(KEY_DIGEST_HOUR, hour)
            .putInt(KEY_DIGEST_MINUTE, minute)
            .apply()
        _settings.value = readSettings()
    }

    companion object {
        private const val KEY_DISCLOSURE = "disclosure_accepted"
        private const val KEY_LOCK = "biometric_lock_enabled"
        private const val KEY_KEEP_ALIVE = "keep_alive_enabled"
        private const val KEY_RETENTION = "retention_days"
        private const val KEY_DIGEST_HOUR = "digest_hour"
        private const val KEY_DIGEST_MINUTE = "digest_minute"
    }
}
