package com.netnegahban.app.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.netnegahban.app.MainActivity
import com.netnegahban.app.R
import com.netnegahban.app.core.data.PlanRepository
import com.netnegahban.app.core.data.WarningRepository
import com.netnegahban.app.core.ffi.CoreFacade
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

/** Calm plan warnings: low-importance channel, deep link home, one action max. */
object PlanWarningNotifier {
    const val CHANNEL_WARNINGS = "plan_warnings"
    const val CHANNEL_REMINDERS = "plan_reminders"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val warnings = NotificationChannel(
            CHANNEL_WARNINGS,
            context.getString(R.string.warning_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.warning_channel_desc)
            setShowBadge(false)
        }
        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.warning_reminder_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { setShowBadge(false) }
        manager.createNotificationChannel(warnings)
        manager.createNotificationChannel(reminders)
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun show(context: Context, title: String, body: String, critical: Boolean, eventId: String) {
        ensureChannels(context)
        if (!canNotify(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_DESTINATION, MainActivity.DESTINATION_USAGE)
        }
        val actionIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_DESTINATION, MainActivity.DESTINATION_USAGE)
        }
        val pending = PendingIntent.getActivity(
            context,
            1201,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(
            context,
            if (critical) CHANNEL_REMINDERS else CHANNEL_WARNINGS,
        )
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .addAction(
                0,
                context.getString(R.string.warning_view_usage),
                PendingIntent.getActivity(
                    context,
                    eventId.hashCode(),
                    actionIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(1201, notification)
        }
    }
}

/** Pure text assembly so notification wording can be unit-tested. */
object WarningText {
    fun percentPhrase(percent: Int, persianDigits: Boolean = false): String =
        (if (persianDigits) "$percent٪" else "$percent%").let { phrase ->
            if (!persianDigits) {
                phrase
            } else {
                phrase.map { if (it.isDigit()) ('۰'.code + it.digitToInt()).toChar() else it }.joinToString("")
            }
        }

}

/** Shared plan-warning evaluation used by the periodic worker and the guardian service. */
object PlanWarningEvaluator {
    suspend fun run(context: Context): Boolean {
        val plan = PlanRepository(context).draft.first()
        if (plan.volumeBytes <= 0L) return true
        val warningsRepository = WarningRepository(context)
        warningsRepository.syncPlan(plan)
        val prefs = warningsRepository.current()
        if (!prefs.enabled) return true
        val cal = Calendar.getInstance()
        val usage = com.netnegahban.app.core.platform.UsagePlatform.query(context, plan.periodDays)
        val measuredUsage = if (usage.permissionGranted) {
            plan.copy(usedBytes = usage.mobileBytes)
        } else {
            plan
        }
        val warnings = CoreFacade.evaluatePlanWarnings(
            draft = measuredUsage,
            todayYear = cal.get(Calendar.YEAR),
            todayMonth = cal.get(Calendar.MONTH) + 1,
            todayDay = cal.get(Calendar.DAY_OF_MONTH),
            planKey = "${plan.operatorId}:${plan.periodDays}:${plan.volumeBytes}",
            enabled = prefs.enabled,
            thresholds = prefs.thresholds.sorted(),
            paceWarning = prefs.paceWarning,
            quietStartHour = prefs.quietStartHour,
            quietEndHour = prefs.quietEndHour,
            alreadyWarned = prefs.alreadyWarned.toList(),
            paceWarned = prefs.paceWarned,
            nowHour = cal.get(Calendar.HOUR_OF_DAY),
        ) ?: return false
        val status = CoreFacade.computePlanStatus(
            measuredUsage,
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
        val remainingBytes = status?.remainingBytes ?: 0L
        val appSettings = com.netnegahban.app.core.data.SettingsRepository(context).settings.first()
        val persianDigits = appSettings.numerals == com.netnegahban.app.core.data.NumeralStyle.PERSIAN
        for (event in warnings.events) {
            if (!event.deliverNotification) continue
            val title = when {
                event.kind == "pace" -> context.getString(R.string.warning_pace_title)
                event.kind == "exhausted" -> context.getString(R.string.warning_exhausted_title)
                else -> context.getString(R.string.warning_threshold_title, WarningText.percentPhrase(event.thresholdPercent, persianDigits))
            }
            val body = if (event.kind == "pace") {
                context.getString(R.string.warning_pace_body)
            } else {
                context.getString(
                    R.string.warning_threshold_body,
                    WarningText.percentPhrase(event.thresholdPercent, persianDigits),
                    com.netnegahban.app.ui.i18n.Formatters(appSettings.language, appSettings.numerals).bytes(remainingBytes),
                )
            }
            PlanWarningNotifier.show(context, title, body, event.critical, event.id)
        }
        warningsRepository.markChecked(
            warnings.newThresholds,
            warnings.paceFired,
            System.currentTimeMillis(),
        )
        return true
    }
}

class PlanWarningWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result =
        if (PlanWarningEvaluator.run(applicationContext)) Result.success() else Result.retry()
}

object PlanWarningScheduler {
    private const val WORK_NAME = "plan_warning_periodic"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<PlanWarningWorker>(6, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(true)
                    .build(),
            )
            .build()
        runCatching {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
