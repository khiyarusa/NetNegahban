package com.netnegahban.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.netnegahban.app.notify.PlanWarningNotifier
import com.netnegahban.app.notify.PlanWarningScheduler
import com.netnegahban.app.ui.NetNegahbanRoot
import com.netnegahban.app.ui.i18n.LocaleManager

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManager.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PlanWarningNotifier.ensureChannels(applicationContext)
        PlanWarningScheduler.schedule(applicationContext)
        enableEdgeToEdge()
        setContent {
            NetNegahbanRoot(onLanguageChanged = { recreate() })
        }
    }
}
