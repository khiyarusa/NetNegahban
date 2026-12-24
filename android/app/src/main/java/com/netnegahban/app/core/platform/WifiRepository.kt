package com.netnegahban.app.core.platform

import android.annotation.SuppressLint
import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.WifiNetworkData
import com.netnegahban.app.core.model.WifiSnapshot

/** Permission-aware Wi-Fi scan/connection reader; scan throttling is surfaced honestly. */
object WifiRepository {
    @SuppressLint("MissingPermission")
    fun snapshot(context: Context, allowScan: Boolean = true): WifiSnapshot? {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: return null
        val granted = PermissionPlatform.hasLocationPermission(context)
        val currentInfo = runCatching { wm.connectionInfo }.getOrNull()
        val currentSsid = currentInfo?.ssid?.trim('"')?.takeIf { it.isNotBlank() && it != "<unknown ssid>" }
        val currentRssi = currentInfo?.rssi?.takeIf { it in -120..0 }
        if (!granted && allowScan) {
            val networks = listOfNotNull(
                currentSsid?.let { ssid ->
                    val ch = frequencyToChannel(currentInfo.frequency)
                    WifiNetworkData(
                        id = "own",
                        ssid = ssid,
                        hidden = false,
                        channel = ch,
                        frequencyMhz = currentInfo.frequency,
                        signalDbm = currentRssi ?: -80,
                        widthMhz = 20,
                        security = "WPA2",
                        own = true,
                    )
                },
            )
            val analysis = CoreFacade.analyzeWifiChannels(networks) ?: return null
            return WifiSnapshot(networks, analysis, System.currentTimeMillis(), currentSsid, currentRssi, throttled = false)
        }
        var throttled = false
        if (allowScan) {
            val started = runCatching { wm.startScan() }.getOrDefault(false)
            if (!started) throttled = true
        }
        val results = runCatching { wm.scanResults }.getOrDefault(emptyList())
        val networks = results.mapIndexed { idx, r ->
            val ssid = r.SSID?.trim('"').orEmpty()
            val hidden = ssid.isBlank() || ssid == "<unknown ssid>"
            val freq = r.frequency
            val ch = frequencyToChannel(freq)
            val sec = when {
                r.capabilities.contains("WPA3", ignoreCase = true) -> "WPA3"
                r.capabilities.contains("WPA2", ignoreCase = true) -> "WPA2"
                r.capabilities.contains("WPA", ignoreCase = true) -> "WPA"
                r.capabilities.contains("WEP", ignoreCase = true) -> "WEP"
                else -> "OPEN"
            }
            WifiNetworkData(
                id = "${r.BSSID ?: "bssid-$idx"}-$idx",
                ssid = if (hidden) "" else ssid,
                hidden = hidden,
                channel = ch,
                frequencyMhz = freq,
                signalDbm = r.level,
                widthMhz = if (freq >= 4900) 20 else 20,
                security = sec,
                own = currentSsid != null && ssid == currentSsid,
            )
        }.sortedByDescending { it.own }
        val analysis = CoreFacade.analyzeWifiChannels(networks) ?: return null
        return WifiSnapshot(networks, analysis, System.currentTimeMillis(), currentSsid, currentRssi, throttled)
    }

    fun currentRssi(context: Context): Int? {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return null
        return runCatching { wm.connectionInfo?.rssi }.getOrNull()?.takeIf { it in -120..0 }
    }

    fun frequencyToChannel(freq: Int): Int = when {
        freq == 2484 -> 14
        freq in 2412..2472 -> (freq - 2407) / 5
        freq in 5955..7115 -> (freq - 5950) / 5
        freq in 5180..5885 -> (freq - 5000) / 5
        else -> 0
    }
}
