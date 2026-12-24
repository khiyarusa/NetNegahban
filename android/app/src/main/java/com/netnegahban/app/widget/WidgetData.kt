package com.netnegahban.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.LocaleList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.widget.RemoteViews
import com.netnegahban.app.MainActivity
import com.netnegahban.app.R
import com.netnegahban.app.core.data.ConnectionSnapshotCache
import com.netnegahban.app.core.data.GuardianRepository
import com.netnegahban.app.core.data.NumeralStyle
import com.netnegahban.app.core.data.PlanRepository
import com.netnegahban.app.core.data.SettingsRepository
import com.netnegahban.app.core.data.SpeedHistorySkeleton
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.Rat
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.service.GuardianConnectivity
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.JalaliParts
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.Locale

/** Pure update/staleness policy. Widgets never measure or query NetworkStatsManager. */
object WidgetUpdatePolicy {
    const val PERIODIC_MINUTES = 30L
    const val MIN_EVENT_INTERVAL_MS = 60_000L
    const val STALE_AFTER_MS = 60 * 60 * 1000L

    fun shouldEmit(lastEmittedMs: Long, nowMs: Long, force: Boolean): Boolean =
        force || lastEmittedMs <= 0L || nowMs < lastEmittedMs || nowMs - lastEmittedMs >= MIN_EVENT_INTERVAL_MS

    fun isStale(updatedMs: Long, nowMs: Long, staleAfterMs: Long = STALE_AFTER_MS): Boolean =
        updatedMs <= 0L || nowMs < updatedMs || nowMs - updatedMs > staleAfterMs

    fun ageMinutes(updatedMs: Long, nowMs: Long): Int =
        if (updatedMs <= 0L) 0 else ((nowMs - updatedMs).coerceAtLeast(0L) / 60_000L).coerceAtMost(999L).toInt()
}

data class WidgetSnapshot(
    val hasPlan: Boolean,
    val remaining: String,
    val days: String,
    val predicted: String,
    val planMeta: String,
    val remainingFraction: Float,
    val status: String,
    val updatedLabel: String,
    val stale: Boolean,
    val ageMinutes: Int,
)

data class TileContent(
    val active: Boolean,
    val subtitleRes: Int,
    val remainingArg: String? = null,
)

object WidgetStateMapper {
    fun quality(snapshot: ConnectionSnapshot): Int = qualityRes(snapshot.quality)

    fun qualityRes(quality: SignalQuality): Int = when (quality) {
        SignalQuality.EXCELLENT -> R.string.connection_quality_excellent
        SignalQuality.GOOD -> R.string.connection_quality_good
        SignalQuality.FAIR -> R.string.connection_quality_fair
        SignalQuality.POOR -> R.string.connection_quality_poor
        SignalQuality.UNKNOWN -> R.string.connection_quality_unknown
        SignalQuality.OFFLINE -> R.string.connection_quality_offline
    }

    fun ratRes(rat: Rat): Int? = when (rat) {
        Rat.GSM_2G -> R.string.connection_rat_2g
        Rat.UMTS_3G -> R.string.connection_rat_3g
        Rat.LTE_4G -> R.string.connection_rat_4g
        Rat.NR_5G -> R.string.connection_rat_5g
        Rat.UNKNOWN -> null
    }

    fun transportRes(transport: String): Int = when (transport) {
        "wifi" -> R.string.connection_transport_wifi
        "mobile" -> R.string.connection_transport_mobile
        "ethernet" -> R.string.connection_transport_ethernet
        "none" -> R.string.connection_quality_offline
        else -> R.string.connection_transport_unknown
    }

    /** Tile never starts a data test; tap opens the speed pre-test confirmation screen. */
    fun tileContent(offline: Boolean, guardianEnabled: Boolean, remainingText: String?): TileContent = when {
        offline -> TileContent(active = false, subtitleRes = R.string.tile_offline)
        remainingText != null -> TileContent(
            active = true,
            subtitleRes = R.string.tile_remaining,
            remainingArg = remainingText,
        )
        guardianEnabled -> TileContent(active = true, subtitleRes = R.string.tile_guardian_on)
        else -> TileContent(active = true, subtitleRes = R.string.tile_idle)
    }
}

object WidgetIntents {
    fun open(context: Context, destination: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_DESTINATION, destination)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

/** Small software ring drawn once per widget refresh (no custom view or Glance dependency). */
object WidgetRingRenderer {
    fun sweepDegrees(fraction: Float, rtl: Boolean): Float {
        val sweep = fraction.coerceIn(0f, 1f) * 360f
        return if (rtl) -sweep else sweep
    }

    fun render(context: Context, fraction: Float, dark: Boolean, sizeDp: Int = 68): Bitmap {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val size = (sizeDp * density).toInt().coerceAtLeast(24)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = size * 0.12f
        val inset = stroke / 2f
        val rect = RectF(inset, inset, size - inset, size - inset)
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            color = context.getColor(if (dark) R.color.widget_track_dark else R.color.widget_track_light)
        }
        val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            color = context.getColor(if (dark) R.color.widget_accent_dark else R.color.widget_accent_light)
        }
        canvas.drawArc(rect, 0f, 360f, false, track)
        val rtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val sweep = sweepDegrees(fraction, rtl)
        if (sweep != 0f) canvas.drawArc(rect, -90f, sweep, false, arc)
        return bitmap
    }
}

object WidgetLocale {
    /** Widgets run outside Activity, so apply the persisted app language explicitly. */
    fun localize(context: Context, language: com.netnegahban.app.core.data.AppLanguage): Context {
        val locale = when (language) {
            com.netnegahban.app.core.data.AppLanguage.SYSTEM -> return context
            com.netnegahban.app.core.data.AppLanguage.PERSIAN -> Locale.forLanguageTag("fa-IR")
            com.netnegahban.app.core.data.AppLanguage.ENGLISH -> Locale.forLanguageTag("en-US")
            com.netnegahban.app.core.data.AppLanguage.RUSSIAN -> Locale.forLanguageTag("ru-RU")
        }
        val config = Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
            setLocales(LocaleList(locale))
        }
        return context.createConfigurationContext(config)
    }
}

object WidgetRenderer {
    private fun isNight(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun base(context: Context, layoutId: Int, dark: Boolean): RemoteViews =
        RemoteViews(context.packageName, layoutId).apply {
            val rtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
            setInt(
                R.id.widget_root,
                "setLayoutDirection",
                if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR,
            )
            setInt(
                R.id.widget_root,
                "setBackgroundResource",
                if (dark) R.drawable.widget_background_dark else R.drawable.widget_background_light,
            )
            setTextColor(
                R.id.widget_title,
                context.getColor(if (dark) R.color.widget_meta_dark else R.color.widget_meta_light),
            )
            setTextColor(
                R.id.widget_value,
                context.getColor(if (dark) R.color.widget_text_dark else R.color.widget_text_light),
            )
            setTextColor(
                R.id.widget_meta,
                context.getColor(if (dark) R.color.widget_meta_dark else R.color.widget_meta_light),
            )
            setTextColor(
                R.id.widget_age,
                context.getColor(if (dark) R.color.widget_meta_dark else R.color.widget_meta_light),
            )
        }

    fun plan(context: Context, snapshot: WidgetSnapshot, small: Boolean): RemoteViews {
        val dark = isNight(context)
        val layout = if (small) R.layout.widget_plan_small else R.layout.widget_plan
        val meta = if (snapshot.hasPlan) {
            if (small) snapshot.days else snapshot.planMeta
        } else {
            context.getString(R.string.widget_no_plan)
        }
        return base(context, layout, dark).apply {
            setTextViewText(R.id.widget_title, context.getString(R.string.widget_plan_title))
            setTextViewText(R.id.widget_value, snapshot.remaining)
            setTextViewText(R.id.widget_meta, meta)
            setTextViewText(R.id.widget_age, snapshot.updatedLabel)
            setImageViewBitmap(
                R.id.widget_ring,
                WidgetRingRenderer.render(context, snapshot.remainingFraction, dark),
            )
            setContentDescription(
                R.id.widget_root,
                if (snapshot.hasPlan) {
                    context.getString(
                        R.string.widget_plan_description,
                        snapshot.remaining,
                        "${snapshot.planMeta} · ${snapshot.updatedLabel}",
                    )
                } else {
                    context.getString(R.string.widget_plan_description_setup)
                },
            )
            setOnClickPendingIntent(
                R.id.widget_root,
                WidgetIntents.open(
                    context,
                    if (snapshot.hasPlan) MainActivity.DESTINATION_USAGE else MainActivity.DESTINATION_PLAN,
                    2201,
                ),
            )
        }
    }

    fun status(context: Context, snapshot: WidgetSnapshot): RemoteViews {
        val dark = isNight(context)
        return base(context, R.layout.widget_status, dark).apply {
            setTextViewText(R.id.widget_title, context.getString(R.string.widget_status_title))
            setTextViewText(R.id.widget_value, snapshot.status)
            setTextViewText(R.id.widget_meta, snapshot.updatedLabel)
            setViewVisibility(R.id.widget_ring, View.GONE)
            setViewVisibility(R.id.widget_age, View.GONE)
            setContentDescription(
                R.id.widget_root,
                context.getString(R.string.widget_status_description, snapshot.status, snapshot.updatedLabel),
            )
            setOnClickPendingIntent(
                R.id.widget_root,
                WidgetIntents.open(context, MainActivity.DESTINATION_HOME, 2202),
            )
        }
    }

    fun quick(context: Context): RemoteViews {
        val dark = isNight(context)
        return base(context, R.layout.widget_quick, dark).apply {
            setTextViewText(R.id.widget_title, context.getString(R.string.widget_quick_title))
            setTextViewText(R.id.widget_value, context.getString(R.string.widget_quick_action))
            setTextColor(
                R.id.widget_value,
                context.getColor(if (dark) R.color.widget_accent_dark else R.color.widget_accent_light),
            )
            setViewVisibility(R.id.widget_ring, View.GONE)
            setViewVisibility(R.id.widget_meta, View.GONE)
            setViewVisibility(R.id.widget_age, View.GONE)
            setContentDescription(
                R.id.widget_root,
                context.getString(R.string.widget_quick_description),
            )
            setOnClickPendingIntent(
                R.id.widget_root,
                WidgetIntents.open(context, MainActivity.DESTINATION_SPEED, 2203),
            )
        }
    }
}

object WidgetDataProvider {
    suspend fun load(context: Context, nowMs: Long = System.currentTimeMillis()): WidgetSnapshot {
        val settings = SettingsRepository(context).settings.first()
        val formatter = Formatters(settings.language, settings.numerals)
        val plan = PlanRepository(context).draft.first()
        val guardian = GuardianRepository(context).current()
        val latest = runCatching { SpeedHistorySkeleton(context).readAll().lastOrNull() }.getOrNull()
        val latestMs = latest?.first?.toLongOrNull() ?: 0L
        val hasPlan = plan.volumeBytes > 0L
        val cal = Calendar.getInstance()
        val status = if (hasPlan) {
            runCatching {
                CoreFacade.computePlanStatus(
                    plan,
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH),
                )
            }.getOrNull()
        } else {
            null
        }
        val days = if (status != null) {
            context.getString(R.string.widget_days_left, formatter.digits(status.daysLeft.toString()))
        } else {
            ""
        }
        val predicted = if (status != null && !status.exhausted) {
            formatter.jalali(
                JalaliParts(status.predictedEndYear, status.predictedEndMonth, status.predictedEndDay),
            )
        } else {
            ""
        }
        val planMeta = when {
            status == null -> ""
            status.exhausted -> context.getString(R.string.plan_exhausted)
            predicted.isNotEmpty() -> context.getString(R.string.widget_plan_meta, days, predicted)
            else -> days
        }
        val fraction = if (status != null && status.effectiveVolumeBytes > 0L) {
            (status.remainingBytes.toFloat() / status.effectiveVolumeBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        val cache = ConnectionSnapshotCache.load(context)
        val updated = listOf(
            guardian.lastHeartbeatMs,
            latestMs,
            cache?.updatedAtMs ?: 0L,
        ).maxOrNull() ?: 0L
        val stale = WidgetUpdatePolicy.isStale(updated, nowMs)
        val ageMinutes = WidgetUpdatePolicy.ageMinutes(updated, nowMs)
        return WidgetSnapshot(
            hasPlan = hasPlan,
            remaining = if (status != null) formatter.bytes(status.remainingBytes) else context.getString(R.string.widget_setup),
            days = days,
            predicted = predicted,
            planMeta = planMeta,
            remainingFraction = fraction,
            status = statusText(context, formatter, cache, nowMs),
            updatedLabel = updatedLabel(context, formatter, updated, nowMs, stale),
            stale = stale,
            ageMinutes = ageMinutes,
        )
    }

    private fun statusText(
        context: Context,
        formatter: Formatters,
        cache: com.netnegahban.app.core.data.CachedConnection?,
        nowMs: Long,
    ): String {
        val live = GuardianConnectivity.read(context)
        if (!live.connected || live.transport == "none") {
            return context.getString(R.string.connection_no_internet_title)
        }
        if (live.captivePortal) return context.getString(R.string.connection_captive_title)
        if (!live.validated) return context.getString(R.string.widget_status_unvalidated)
        val transportLabel = context.getString(WidgetStateMapper.transportRes(live.transport))
        val cacheFresh = cache != null && cache.updatedAtMs > 0L &&
            nowMs >= cache.updatedAtMs && nowMs - cache.updatedAtMs <= 30 * 60 * 1000L &&
            cache.transport.name.equals(live.transport, ignoreCase = true)
        if (!cacheFresh || cache == null) return transportLabel
        val parts = mutableListOf<String>()
        cache.operatorName?.let { parts += formatter.isolate(it) }
        WidgetStateMapper.ratRes(cache.rat)?.let { parts += context.getString(it) }
        if (cache.quality != SignalQuality.UNKNOWN && cache.quality != SignalQuality.OFFLINE) {
            parts += context.getString(WidgetStateMapper.qualityRes(cache.quality))
        }
        if (parts.isEmpty()) parts += transportLabel
        return parts.joinToString(" · ")
    }

    private fun updatedLabel(
        context: Context,
        formatter: Formatters,
        updatedMs: Long,
        nowMs: Long,
        stale: Boolean,
    ): String {
        if (updatedMs <= 0L) return context.getString(R.string.widget_never_updated)
        val minutes = WidgetUpdatePolicy.ageMinutes(updatedMs, nowMs)
        val age = when {
            minutes < 1 -> context.getString(R.string.widget_updated_now)
            minutes < 60 -> context.getString(R.string.widget_updated_minutes, formatter.digits(minutes.toString()))
            minutes < 24 * 60 -> context.getString(
                R.string.widget_updated_hours,
                formatter.digits((minutes / 60).toString()),
            )
            else -> context.getString(
                R.string.widget_updated_days,
                formatter.digits((minutes / (24 * 60)).toString()),
            )
        }
        return if (stale) context.getString(R.string.widget_updated_stale, age) else age
    }

    suspend fun refreshAll(context: Context) {
        val settings = SettingsRepository(context).settings.first()
        val localized = WidgetLocale.localize(context, settings.language)
        val snapshot = load(localized)
        val manager = AppWidgetManager.getInstance(context)
        val planIds = manager.getAppWidgetIds(ComponentName(context, PlanWidgetReceiver::class.java))
        for (id in planIds) {
            val options = manager.getAppWidgetOptions(id)
            val small = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250) < 220
            manager.updateAppWidget(id, WidgetRenderer.plan(localized, snapshot, small))
        }
        for (id in manager.getAppWidgetIds(ComponentName(context, StatusWidgetReceiver::class.java))) {
            manager.updateAppWidget(id, WidgetRenderer.status(localized, snapshot))
        }
        for (id in manager.getAppWidgetIds(ComponentName(context, QuickTestWidgetReceiver::class.java))) {
            manager.updateAppWidget(id, WidgetRenderer.quick(localized))
        }
        WidgetUpdateBus.markRefreshed(context, System.currentTimeMillis())
    }
}
