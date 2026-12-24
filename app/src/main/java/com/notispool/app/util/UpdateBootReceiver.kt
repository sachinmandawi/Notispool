package com.notispool.app.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.notispool.app.data.prefs.VaultPrefs

/**
 * Re-registers the 12-hour inexact update check alarm after reboot or app upgrade.
 */
class UpdateBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val appCtx = context.applicationContext
        val enabled = VaultPrefs(appCtx).settings.value.updateNotificationsEnabled
        if (enabled) {
            UpdateNotifier.schedule(appCtx)
        } else {
            UpdateNotifier.cancel(appCtx)
        }
    }
}
