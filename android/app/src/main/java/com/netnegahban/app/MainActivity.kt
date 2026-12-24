package com.netnegahban.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.netnegahban.app.service.GuardianController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.netnegahban.app.notify.PlanWarningNotifier
import com.netnegahban.app.notify.PlanWarningScheduler
import com.netnegahban.app.ui.NetNegahbanRoot
import com.netnegahban.app.ui.i18n.LocaleManager

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_DESTINATION = "destination"
        const val DESTINATION_USAGE = "usage"
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recreate()
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManager.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PlanWarningNotifier.ensureChannels(applicationContext)
        com.netnegahban.app.service.GuardianNotifier.ensureChannel(applicationContext)
        PlanWarningScheduler.schedule(applicationContext)
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { GuardianController.syncEnabled(applicationContext) }
        }
        enableEdgeToEdge()
        setContent {
            NetNegahbanRoot(
                onLanguageChanged = { recreate() },
                initialDestination = if (intent.getStringExtra(EXTRA_DESTINATION) == DESTINATION_USAGE) {
                    com.netnegahban.app.ui.Routes.USAGE
                } else {
                    null
                },
            )
        }
    }
}
