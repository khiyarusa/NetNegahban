package com.netnegahban.app.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.netnegahban.app.MainActivity
import com.netnegahban.app.R
import com.netnegahban.app.core.data.GuardianAlertPolicy
import com.netnegahban.app.core.data.GuardianDayPolicy
import com.netnegahban.app.core.data.GuardianHealthPolicy
import com.netnegahban.app.core.data.GuardianPrefs
import com.netnegahban.app.core.data.GuardianRepository
import com.netnegahban.app.core.data.MonitorPolicyData
import com.netnegahban.app.core.data.OutageStore
import com.netnegahban.app.core.data.PlanRepository
import com.netnegahban.app.core.data.SettingsRepository
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.OutageSampleData
import com.netnegahban.app.notify.PlanWarningEvaluator
import com.netnegahban.app.notify.PlanWarningNotifier
import com.netnegahban.app.tile.GuardianTileService
import com.netnegahban.app.widget.WidgetUpdateBus
import com.netnegahban.app.ui.i18n.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar

/**
 * Local-only background guardian. No wake locks and no background network measurement:
 * network callbacks wake the local check, while delays come from the Rust sampling policy.
 *
 * Foreground service type: `dataSync` (declared with FOREGROUND_SERVICE_DATA_SYNC). It is
 * started only from an explicit in-app opt-in; Android 15's 6-hour dataSync timeout falls
 * back to WorkManager and the UI explains that honestly.
 */
class GuardianService : Service() {
    private var scope: CoroutineScope? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var systemReceiverRegistered = false
    private val wakeSignal = Channel<Unit>(Channel.CONFLATED)

    private val networkCallbackImpl = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            wakeSignal.trySend(Unit)
        }

        override fun onLost(network: Network) {
            wakeSignal.trySend(Unit)
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            wakeSignal.trySend(Unit)
        }
    }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            wakeSignal.trySend(Unit)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching {
                    GuardianRepository(applicationContext).setEnabled(false)
                    androidx.work.WorkManager.getInstance(applicationContext)
                        .cancelUniqueWork(GuardianController.FALLBACK_WORK_NAME)
                }
            }
            return START_NOT_STICKY
        }
        val notification = GuardianNotifier.status(this, running = true)
        val started = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.isSuccess
        if (!started) {
            stopSelf()
            return START_NOT_STICKY
        }
        registerEventSources()
        if (scope == null) {
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { workerScope ->
                workerScope.launch { monitorLoop() }
            }
        }
        return START_STICKY
    }

    private fun registerEventSources() {
        if (networkCallback == null) {
            runCatching {
                val cm = applicationContext.getSystemService(ConnectivityManager::class.java) ?: return@runCatching
                cm.registerDefaultNetworkCallback(networkCallbackImpl)
                networkCallback = networkCallbackImpl
            }
        }
        if (!systemReceiverRegistered) {
            runCatching {
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_SCREEN_OFF)
                    addAction(Intent.ACTION_POWER_CONNECTED)
                    addAction(Intent.ACTION_POWER_DISCONNECTED)
                }
                ContextCompat.registerReceiver(
                    this,
                    systemReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED,
                )
                systemReceiverRegistered = true
            }
        }
    }

    private fun unregisterEventSources() {
        networkCallback?.let { callback ->
            runCatching {
                applicationContext.getSystemService(ConnectivityManager::class.java)
                    ?.unregisterNetworkCallback(callback)
            }
        }
        networkCallback = null
        if (systemReceiverRegistered) {
            runCatching { unregisterReceiver(systemReceiver) }
            systemReceiverRegistered = false
        }
    }

    private suspend fun monitorLoop() {
        val repo = GuardianRepository(applicationContext)
        while (currentCoroutineContext().isActive) {
            val prefs = repo.current()
            if (!prefs.enabled) {
                stopSelf()
                break
            }
            val now = System.currentTimeMillis()
            val platform = AndroidGuardianPlatform(applicationContext).snapshot()
            val samples = GuardianDayPolicy.samplesToday(prefs, now)
            val policy = GuardianController.policy(
                prefs = prefs,
                platform = platform,
                nowHour = GuardianController.currentHour(),
                samplesToday = samples,
            )
            if (policy?.localSampleAllowed == true) {
                runCatching {
                    GuardianMonitorChecks.runLocal(
                        context = applicationContext,
                        prefs = prefs,
                        platform = platform,
                        policy = policy,
                        nowMs = now,
                    )
                }
            }
            runCatching { GuardianNotifier.update(applicationContext, repo.current()) }
            val delayMs = (policy?.nextCheckMs ?: DEFAULT_CHECK_MS)
                .coerceIn(MIN_CHECK_MS, MAX_CHECK_MS)
            withTimeoutOrNull(delayMs) { wakeSignal.receive() }
        }
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                val repo = GuardianRepository(applicationContext)
                repo.setFallbackOnly(true)
                val prefs = repo.current()
                val platform = AndroidGuardianPlatform(applicationContext).snapshot()
                GuardianController.sync(applicationContext, prefs, platform)
            }
        }
    }

    override fun onDestroy() {
        unregisterEventSources()
        scope?.cancel()
        scope = null
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.netnegahban.app.guardian.STOP"
        const val NOTIFICATION_ID = 2101
        const val MIN_CHECK_MS = 5 * 60 * 1000L
        const val MAX_CHECK_MS = 6 * 60 * 60 * 1000L
        const val DEFAULT_CHECK_MS = 15 * 60 * 1000L

        /** Returns false when the OS refuses a background FGS start so callers can fall back. */
        fun start(context: Context): Boolean = runCatching {
            val intent = Intent(context, GuardianService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            true
        }.getOrDefault(false)

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, GuardianService::class.java)) }
            runCatching {
                context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
            }
        }
    }
}

object GuardianNotifier {
    const val CHANNEL_ID = "guardian_status"
    const val CHANNEL_ALERTS = "guardian_alerts"
    const val ALERT_ID_QUALITY = 2104
    const val ALERT_ID_SUMMARY = 2105

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val status = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.guardian_notification_channel),
            NotificationManager.IMPORTANCE_MIN,
        ).apply {
            description = context.getString(R.string.guardian_notification_description)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }
        val alerts = NotificationChannel(
            CHANNEL_ALERTS,
            context.getString(R.string.guardian_alerts_channel),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.guardian_alerts_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(status)
        manager.createNotificationChannel(alerts)
    }

    fun status(
        context: Context,
        running: Boolean,
        body: String? = null,
    ): Notification {
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context,
            2102,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            context,
            2103,
            Intent(context, GuardianService::class.java).setAction(GuardianService.ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(context.getString(R.string.guardian_notification_title))
            .setContentText(body ?: context.getString(R.string.guardian_notification_body))
            .setContentIntent(open)
            .setOngoing(running)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .addAction(0, context.getString(R.string.guardian_stop), stop)
            .build()
    }

    @SuppressLint("MissingPermission")
    suspend fun update(context: Context, prefs: GuardianPrefs) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (!prefs.enabled) {
            manager.cancel(GuardianService.NOTIFICATION_ID)
            return
        }
        val body = GuardianNotificationText.remainingLine(context)
        runCatching {
            manager.notify(
                GuardianService.NOTIFICATION_ID,
                status(context, prefs.enabled, body),
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun showAlert(context: Context, title: String, body: String, notificationId: Int) {
        ensureChannel(context)
        if (!PlanWarningNotifier.canNotify(context)) return
        val open = PendingIntent.getActivity(
            context,
            2200 + notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .build()
        runCatching {
            NotificationManagerCompatCompat.notify(context, notificationId, notification)
        }
    }

    fun showQualityAlert(context: Context) {
        showAlert(
            context,
            context.getString(R.string.guardian_quality_alert_title),
            context.getString(R.string.guardian_quality_alert_body),
            ALERT_ID_QUALITY,
        )
    }

    suspend fun showDailySummary(context: Context, checksToday: Int) {
        val settings = SettingsRepository(context).settings.first()
        val formatter = Formatters(settings.language, settings.numerals)
        showAlert(
            context,
            context.getString(R.string.guardian_summary_title),
            context.getString(R.string.guardian_summary_body, formatter.digits(checksToday.toString())),
            ALERT_ID_SUMMARY,
        )
    }
}

/** Small indirection keeps the suppress annotation local to NotificationManagerCompat usage. */
private object NotificationManagerCompatCompat {
    @SuppressLint("MissingPermission")
    fun notify(context: Context, id: Int, notification: Notification) {
        if (!PlanWarningNotifier.canNotify(context)) return
        androidx.core.app.NotificationManagerCompat.from(context).notify(id, notification)
    }
}

object GuardianNotificationText {
    /** Persistent notification shows remaining plan when a plan exists, otherwise a calm status. */
    suspend fun remainingLine(context: Context): String? = runCatching {
        val plan = PlanRepository(context).draft.first()
        if (plan.volumeBytes <= 0L) return@runCatching null
        val cal = Calendar.getInstance()
        val status = CoreFacade.computePlanStatus(
            plan,
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        ) ?: return@runCatching null
        val settings = SettingsRepository(context).settings.first()
        val formatter = Formatters(settings.language, settings.numerals)
        context.getString(
            R.string.guardian_notification_remaining,
            formatter.bytes(status.remainingBytes),
        )
    }.getOrNull()
}

class GuardianFallbackWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val context = applicationContext
        val repo = GuardianRepository(context)
        val prefs = repo.current()
        if (!prefs.enabled) return Result.success()
        runCatching {
            val now = System.currentTimeMillis()
            val platform = AndroidGuardianPlatform(context).snapshot()
            val policy = GuardianController.policy(
                prefs = prefs,
                platform = platform,
                nowHour = GuardianController.currentHour(),
                samplesToday = GuardianDayPolicy.samplesToday(prefs, now),
            )
            if (policy?.localSampleAllowed == true) {
                GuardianMonitorChecks.runLocal(context, prefs, platform, policy, now)
            }
            GuardianNotifier.update(context, repo.current())
        }
        return Result.success()
    }
}

/** Reads current connectivity once for a local-only sample; no network request is made. */
object GuardianConnectivity {
    fun read(context: Context): GuardianLocalNetState {
        return runCatching {
            val cm = context.getSystemService(ConnectivityManager::class.java)
            val active = cm?.activeNetwork
            val caps = active?.let { cm.getNetworkCapabilities(it) }
            val hasNetwork = active != null && caps != null
            val transport = GuardianTransportResolver.fromCapabilities(
                hasNetwork = hasNetwork,
                hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
                hasCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true,
                hasEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true,
            )
            GuardianLocalNetState(
                connected = hasNetwork,
                transport = transport,
                validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
                captivePortal = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true,
            )
        }.getOrDefault(GuardianLocalNetState(false, "unknown", false, false))
    }

    fun toOutageSample(
        state: GuardianLocalNetState,
        nowMs: Long,
        foreground: Boolean = false,
    ): OutageSampleData = OutageSampleData(
        nowMs = nowMs,
        transportNone = !state.connected || state.transport == "none",
        validated = state.validated,
        captivePortal = state.captivePortal,
        signalPoor = false,
        foreground = foreground,
    )
}

object GuardianMonitorChecks {
    /**
     * One local check shared by the foreground service and WorkManager fallback:
     * outage sample, plan warning evaluator (same Rust rules), optional quality/summary alerts.
     */
    suspend fun runLocal(
        context: Context,
        prefs: GuardianPrefs,
        platform: GuardianPlatformState,
        policy: MonitorPolicyData,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean {
        if (!policy.localSampleAllowed) return false
        val repo = GuardianRepository(context)
        val net = GuardianConnectivity.read(context)
        runCatching {
            OutageStore(context).append(GuardianConnectivity.toOutageSample(net, nowMs))
        }
        repo.recordLocalCheck(nowMs)
        WidgetUpdateBus.requestRefresh(context)
        GuardianTileService.requestSync(context)

        if (!platform.lowBattery && !platform.batterySaver) {
            runCatching { PlanWarningEvaluator.run(context) }
        }

        if (prefs.qualityAlerts && !policy.alertsPaused &&
            GuardianAlertPolicy.shouldQualityAlert(
                connected = net.connected,
                validated = net.validated,
                captivePortal = net.captivePortal,
                lastAlertMs = prefs.lastQualityAlertMs,
                nowMs = nowMs,
            )
        ) {
            GuardianNotifier.showQualityAlert(context)
            repo.markQualityAlert(nowMs)
        }

        val todayKey = GuardianHealthPolicy.dayKey(nowMs)
        if (GuardianAlertPolicy.shouldDailySummary(
                enabled = prefs.dailySummary,
                alertsPaused = policy.alertsPaused,
                lastSummaryDayKey = prefs.lastSummaryDayKey,
                todayKey = todayKey,
                nowHour = GuardianController.currentHour(),
            )
        ) {
            val checks = GuardianDayPolicy.samplesToday(repo.current(), nowMs)
            GuardianNotifier.showDailySummary(context, checks)
            repo.markSummary(todayKey)
        }
        return true
    }
}
