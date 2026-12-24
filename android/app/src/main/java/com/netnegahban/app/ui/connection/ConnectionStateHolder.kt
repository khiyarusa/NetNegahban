package com.netnegahban.app.ui.connection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.netnegahban.app.core.data.ConnectionSnapshotCache
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.platform.ConnectionMonitor

/** Tests/previews override live connection state without radio/platform APIs. */
val LocalConnectionOverride = staticCompositionLocalOf<ConnectionSnapshot?> { null }

@Composable
fun rememberConnectionSnapshot(): ConnectionSnapshot {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(ConnectionSnapshot()) }
    DisposableEffect(context) {
        val monitor = ConnectionMonitor(context.applicationContext)
        monitor.start {
            snapshot = it
            ConnectionSnapshotCache.save(context.applicationContext, it)
        }
        onDispose { monitor.stop() }
    }
    return snapshot
}
