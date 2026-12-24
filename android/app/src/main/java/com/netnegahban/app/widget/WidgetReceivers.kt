package com.netnegahban.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object WidgetUpdateBus {
    private const val PREFS = "widget_update_state"
    private const val LAST_EMIT = "last_emit"
    private const val LAST_REFRESH = "last_refresh"

    /** Coalesces app events to at most one refresh per minute; never blocks the caller. */
    fun requestRefresh(context: Context, force: Boolean = false) {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!WidgetUpdatePolicy.shouldEmit(prefs.getLong(LAST_EMIT, 0L), now, force)) return
        prefs.edit().putLong(LAST_EMIT, now).apply()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { WidgetDataProvider.refreshAll(appContext) }
        }
    }

    fun markRefreshed(context: Context, nowMs: Long) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(LAST_REFRESH, nowMs).apply()
    }

    fun lastRefresh(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(LAST_REFRESH, 0L)

    fun clear(context: Context) {
        runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        }
    }
}

abstract class LocalOnlyWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WidgetDataProvider.refreshAll(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdateScheduler.schedule(context.applicationContext)
        WidgetUpdateBus.requestRefresh(context.applicationContext, force = true)
    }
}

class PlanWidgetReceiver : LocalOnlyWidgetProvider()
class StatusWidgetReceiver : LocalOnlyWidgetProvider()
class QuickTestWidgetReceiver : LocalOnlyWidgetProvider()
