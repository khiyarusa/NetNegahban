package com.netnegahban.app.tile

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.netnegahban.app.MainActivity
import com.netnegahban.app.R
import com.netnegahban.app.core.data.GuardianRepository
import com.netnegahban.app.core.data.PlanRepository
import com.netnegahban.app.core.data.SettingsRepository
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.service.GuardianConnectivity
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.widget.WidgetStateMapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * Quick Settings tile: status/remaining, tap opens the speed pre-test (never starts traffic
 * from the tile). Android has no app callback for tile long-press; the system owns that gesture.
 */
class GuardianTileService : TileService() {
    private var scope: CoroutineScope? = null

    override fun onStartListening() {
        super.onStartListening()
        scope?.cancel()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { worker ->
            worker.launch {
                val content = withContext(Dispatchers.IO) { loadTileState() }
                val tile = qsTile ?: return@launch
                tile.state = if (content.active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                tile.label = getString(R.string.tile_label)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val subtitle = if (content.remainingArg != null) {
                        getString(content.subtitleRes, content.remainingArg)
                    } else {
                        getString(content.subtitleRes)
                    }
                    tile.subtitle = subtitle
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val subtitle = if (content.remainingArg != null) {
                        getString(content.subtitleRes, content.remainingArg)
                    } else {
                        getString(content.subtitleRes)
                    }
                    tile.stateDescription = subtitle
                }
                tile.updateTile()
            }
        }
    }

    override fun onStopListening() {
        scope?.cancel()
        scope = null
        super.onStopListening()
    }

    private suspend fun loadTileState(): com.netnegahban.app.widget.TileContent {
        val app = applicationContext
        val guardian = GuardianRepository(app).current()
        val plan = PlanRepository(app).draft.first()
        val settings = SettingsRepository(app).settings.first()
        val formatter = Formatters(settings.language, settings.numerals)
        val cal = Calendar.getInstance()
        val status = if (plan.volumeBytes > 0L) {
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
        val net = GuardianConnectivity.read(app)
        val offline = !net.connected || net.transport == "none"
        val remaining = status?.let { formatter.bytes(it.remainingBytes) }
        return WidgetStateMapper.tileContent(offline, guardian.enabled, remaining)
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(MainActivity.EXTRA_DESTINATION, MainActivity.DESTINATION_SPEED)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startActivityAndCollapse(
                    PendingIntent.getActivity(this, 2301, intent, PendingIntent.FLAG_IMMUTABLE),
                )
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        }
        requestSync(applicationContext)
    }

    companion object {
        fun requestSync(context: Context) {
            runCatching {
                TileService.requestListeningState(
                    context,
                    ComponentName(context, GuardianTileService::class.java),
                )
            }
        }
    }
}
