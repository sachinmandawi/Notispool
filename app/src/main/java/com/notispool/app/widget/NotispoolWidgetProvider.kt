package com.notispool.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.notispool.app.NotispoolApp
import com.notispool.app.R
import com.notispool.app.ui.MainActivity
import com.notispool.app.util.SpoolLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class NotispoolWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(8_500L) {
                    val repo = (appCtx as NotispoolApp).repository
                    val today = repo.getTodayCountSync()
                    val deleted = repo.getDeletedCountSync()
                    val muted = repo.getMutedCountToday()
                    updateIds(appCtx, manager, ids, today, deleted, muted)
                }
            } catch (t: Throwable) {
                SpoolLogger.e("Widget", "Update failed", t)
            } finally {
                runCatching { pending.finish() }
            }
        }
    }

    companion object {
        fun updateAll(context: Context, today: Int, deleted: Int, muted: Int) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, NotispoolWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    updateIds(context, manager, ids, today, deleted, muted)
                }
            }
        }

        private fun updateIds(
            context: Context,
            manager: AppWidgetManager,
            ids: IntArray,
            today: Int,
            deleted: Int,
            muted: Int
        ) {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context,
                4001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_notispool).apply {
                    setTextViewText(R.id.widget_today, today.toString())
                    setTextViewText(R.id.widget_deleted, deleted.toString())
                    setTextViewText(R.id.widget_muted, muted.toString())
                    setOnClickPendingIntent(R.id.widget_root, pi)
                }
                manager.updateAppWidget(id, views)
            }
        }
    }
}
