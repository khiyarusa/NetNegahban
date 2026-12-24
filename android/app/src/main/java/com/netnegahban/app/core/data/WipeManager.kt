package com.netnegahban.app.core.data

import android.app.NotificationManager
import android.content.Context
import androidx.work.WorkManager
import com.netnegahban.app.service.GuardianController
import com.netnegahban.app.service.GuardianService
import com.netnegahban.app.tile.GuardianTileService
import com.netnegahban.app.widget.WidgetDataProvider
import com.netnegahban.app.widget.WidgetUpdateBus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

data class WipeInventory(
    val tests: Int = 0,
    val usageDays: Int = 0,
    val planConfigured: Boolean = false,
    val outages: Int = 0,
    val diagnoses: Int = 0,
    val guardianEnabled: Boolean = false,
    val warningsEnabled: Boolean = true,
    val customLanguage: Boolean = false,
) {
    val isEmpty: Boolean
        get() = tests == 0 && usageDays == 0 && !planConfigured && outages == 0 &&
            diagnoses == 0 && !guardianEnabled && warningsEnabled && !customLanguage
}

data class WipeBeforeAfter(
    val before: WipeInventory,
    val after: WipeInventory,
)

object WipeManager {
    suspend fun inventory(context: Context): WipeInventory = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val plan = runCatching { PlanRepository(app).draft.first() }.getOrNull()
        val guardian = runCatching { GuardianRepository(app).current() }.getOrNull()
        val warning = runCatching { WarningRepository(app).current() }.getOrNull()
        val settings = runCatching { SettingsRepository(app).settings.first() }.getOrNull()
        val liveOutages = runCatching {
            com.netnegahban.app.core.ffi.CoreFacade.detectOutageEpisodes(OutageStore(app).readAll())
        }.getOrDefault(emptyList())
        val archived = runCatching { OutageArchiveStore(app).readAll() }.getOrDefault(emptyList())
        WipeInventory(
            tests = runCatching { SpeedHistorySkeleton(app).readAll().size }.getOrDefault(0),
            usageDays = runCatching { UsageHistoryStore(app).readAll().size }.getOrDefault(0),
            planConfigured = plan?.volumeBytes?.let { it > 0L } == true,
            outages = (liveOutages + archived).distinctBy { it.kind to it.startMs }.size,
            diagnoses = runCatching { DiagnosisHistoryStore(app).readAll().size }.getOrDefault(0),
            guardianEnabled = guardian?.enabled == true,
            warningsEnabled = warning?.enabled ?: true,
            customLanguage = settings != null &&
                (settings.language != AppLanguage.SYSTEM || settings.numerals != NumeralStyle.LATIN),
        )
    }

    /**
     * Stops background work, clears every local store/cache, refreshes widgets/tile and
     * verifies the inventory is empty; any failure is reported (never claims success).
     */
    suspend fun wipe(context: Context): WipeBeforeAfter? = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val before = inventory(app)
        runCatching { GuardianService.stop(app) }
        runCatching { WorkManager.getInstance(app).cancelUniqueWork(GuardianController.FALLBACK_WORK_NAME) }
        runCatching { WorkManager.getInstance(app).cancelUniqueWork("plan_warning_periodic") }
        runCatching { WorkManager.getInstance(app).cancelUniqueWork("widget_update_periodic") }
        runCatching {
            app.getSystemService(NotificationManager::class.java)?.cancelAll()
        }
        val clears = listOf<suspend () -> Unit>(
            { SettingsRepository(app).clear() },
            { PlanRepository(app).clear() },
            { WarningRepository(app).clear() },
            { OutageStore(app).clear() },
            { UsageHistoryStore(app).clear() },
            { SpeedHistorySkeleton(app).clear() },
            { GuardianRepository(app).clear() },
            { DiagnosisHistoryStore(app).clear() },
            { OutageArchiveStore(app).clear() },
        )
        var ok = true
        for (clear in clears) {
            if (runCatching { clear() }.isFailure) ok = false
        }
        ConnectionSnapshotCache.clear(app)
        WidgetUpdateBus.clear(app)
        runCatching { File(app.cacheDir, "share").deleteRecursively() }
        runCatching { WidgetDataProvider.refreshAll(app) }
        runCatching { GuardianTileService.requestSync(app) }
        val after = inventory(app)
        if (!ok || !after.isEmpty) return@withContext null
        WipeBeforeAfter(before, after)
    }
}
