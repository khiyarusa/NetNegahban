package com.netnegahban.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.netnegahban.app.service.GuardianController
import com.netnegahban.app.tile.GuardianTileService
import com.netnegahban.app.widget.WidgetUpdateBus
import com.netnegahban.app.widget.WidgetUpdateScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.netnegahban.app.notify.PlanWarningNotifier
import com.netnegahban.app.notify.PlanWarningScheduler
import com.netnegahban.app.ui.NetNegahbanRoot
import com.netnegahban.app.ui.i18n.LocaleManager

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_DESTINATION = "destination"
        const val DESTINATION_HOME = "home"
        const val DESTINATION_USAGE = "usage"
        const val DESTINATION_SPEED = "speed"
        const val DESTINATION_PLAN = "plan"
        const val DESTINATION_SETTINGS = "settings"
        const val DESTINATION_EXPORT = "export"

        fun routeForDestination(destination: String?): String? = when (destination) {
            DESTINATION_SPEED -> com.netnegahban.app.ui.Routes.SPEED
            DESTINATION_USAGE -> com.netnegahban.app.ui.Routes.USAGE
            DESTINATION_PLAN -> com.netnegahban.app.ui.Routes.PLAN
            DESTINATION_SETTINGS -> com.netnegahban.app.ui.Routes.SETTINGS
            DESTINATION_EXPORT -> com.netnegahban.app.ui.Routes.EXPORT
            DESTINATION_HOME -> com.netnegahban.app.ui.Routes.HOME
            else -> null
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recreate()
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManager.wrap(newBase))
    }

    override fun onStart() {
        super.onStart()
        com.netnegahban.app.crash.AnrWatchdog.start(applicationContext)
    }

    override fun onStop() {
        com.netnegahban.app.crash.AnrWatchdog.stop()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Cold-start law (docs/06): only theme + first composition run before the first frame.
        // Channels, schedules, guardian sync, widgets and tile refresh are deferred to IO.
        lifecycleScope.launch(Dispatchers.IO) {
            val safeMode = com.netnegahban.app.crash.LocalCrashHandler.isSafeMode(applicationContext)
            runCatching { PlanWarningNotifier.ensureChannels(applicationContext) }
            if (!safeMode) {
                runCatching { com.netnegahban.app.service.GuardianNotifier.ensureChannel(applicationContext) }
                runCatching { PlanWarningScheduler.schedule(applicationContext) }
                runCatching { GuardianController.syncEnabled(applicationContext) }
                runCatching { WidgetUpdateScheduler.schedule(applicationContext) }
                runCatching { WidgetUpdateBus.requestRefresh(applicationContext, force = true) }
                runCatching { GuardianTileService.requestSync(applicationContext) }
            }
        }
        enableEdgeToEdge()
        setContent {
            NetNegahbanRoot(
                onLanguageChanged = { recreate() },
                initialDestination = routeForDestination(intent.getStringExtra(EXTRA_DESTINATION)),
            )
        }
    }
}
