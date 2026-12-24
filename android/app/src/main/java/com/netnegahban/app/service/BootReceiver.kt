package com.netnegahban.app.service

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.netnegahban.app.notify.PlanWarningScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                GuardianController.syncEnabled(context.applicationContext, fromBoot = true)
                PlanWarningScheduler.schedule(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }
}

object OemGuidance {
    fun brand(manufacturer: String): String = when (manufacturer.lowercase()) {
        "xiaomi", "redmi", "poco" -> "xiaomi"
        "samsung" -> "samsung"
        "huawei", "honor" -> "huawei"
        else -> "generic"
    }

    /** Vendor autostart/battery screens; falls back to the app's system details page. */
    fun openBatterySettings(context: Context): Boolean {
        val brand = brand(android.os.Build.MANUFACTURER)
        val candidates = when (brand) {
            "xiaomi" -> listOf(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity",
                ),
            )
            "samsung" -> listOf(
                ComponentName(
                    "com.samsung.android.lool",
                    "com.samsung.android.sm.ui.battery.BatteryActivity",
                ),
            )
            "huawei" -> listOf(
                ComponentName(
                    "com.huawei.systemmanager",
                    "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
                ),
            )
            else -> emptyList()
        }
        for (component in candidates) {
            val vendorIntent = Intent().setComponent(component).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val opened = runCatching {
                if (vendorIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(vendorIntent)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (opened) return true
        }
        return runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
            true
        }.getOrDefault(false)
    }
}
