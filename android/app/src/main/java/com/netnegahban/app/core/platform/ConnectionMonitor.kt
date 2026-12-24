package com.netnegahban.app.core.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.telephony.CellSignalStrengthGsm
import android.telephony.CellSignalStrengthLte
import android.telephony.CellSignalStrengthNr
import android.telephony.CellSignalStrengthWcdma
import android.telephony.PhoneStateListener
import android.telephony.SignalStrength
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import com.netnegahban.app.core.ffi.ConnectionBridge
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.Rat
import com.netnegahban.app.core.model.Transport

/** Pure mapping of Android capability flags for unit tests. */
data class TransportFlags(
    val transport: Transport,
    val metered: Boolean,
    val vpn: Boolean,
    val captivePortal: Boolean,
    val validated: Boolean,
)

object ConnectionEventMapper {
    fun fromFlags(
        hasWifi: Boolean,
        hasCellular: Boolean,
        hasEthernet: Boolean,
        hasVpn: Boolean,
        notMetered: Boolean,
        captivePortal: Boolean,
        validated: Boolean,
    ): TransportFlags {
        val transport = when {
            hasWifi -> Transport.WIFI
            hasCellular -> Transport.MOBILE
            hasEthernet -> Transport.ETHERNET
            else -> Transport.UNKNOWN
        }
        return TransportFlags(
            transport = transport,
            metered = !notMetered,
            vpn = hasVpn,
            captivePortal = captivePortal,
            validated = validated,
        )
    }

    fun ratFromNetworkType(networkType: Int): Rat = when (networkType) {
        TelephonyManager.NETWORK_TYPE_LTE -> Rat.LTE_4G
        TelephonyManager.NETWORK_TYPE_NR -> Rat.NR_5G
        TelephonyManager.NETWORK_TYPE_UMTS,
        TelephonyManager.NETWORK_TYPE_HSDPA,
        TelephonyManager.NETWORK_TYPE_HSUPA,
        TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_HSPAP,
        TelephonyManager.NETWORK_TYPE_EVDO_0,
        TelephonyManager.NETWORK_TYPE_EVDO_A,
        TelephonyManager.NETWORK_TYPE_EVDO_B,
        -> Rat.UMTS_3G
        TelephonyManager.NETWORK_TYPE_GPRS,
        TelephonyManager.NETWORK_TYPE_EDGE,
        TelephonyManager.NETWORK_TYPE_GSM,
        TelephonyManager.NETWORK_TYPE_CDMA,
        TelephonyManager.NETWORK_TYPE_1xRTT,
        TelephonyManager.NETWORK_TYPE_IDEN,
        -> Rat.GSM_2G
        else -> Rat.UNKNOWN
    }
}

/**
 * Event-driven connection monitor: registered only while a screen observes it, no polling,
 * no wakelocks. Platform signals are mapped to Rust reducer events (hysteresis in Rust).
 */
class ConnectionMonitor(
    private val context: Context,
    private val bridge: ConnectionBridge = ConnectionBridge(),
) {
    private val handler = Handler(Looper.getMainLooper())
    private var listener: ((ConnectionSnapshot) -> Unit)? = null
    private val connectivity by lazy {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    private val telephony by lazy {
        context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    }
    private var registered = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshNetwork()
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) =
            handleCapabilities(capabilities)
        override fun onLost(network: Network) {
            emit(bridge.applyTransport(Transport.NONE, false, false, false, false))
        }
    }

    private val airplaneReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val enabled = Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.AIRPLANE_MODE_ON,
                0,
            ) == 1
            emit(bridge.applyAirplaneMode(enabled))
            if (!enabled) refreshNetwork()
        }
    }

    @Suppress("DEPRECATION")
    private val legacyPhoneListener = object : PhoneStateListener() {
        override fun onSignalStrengthsChanged(signalStrength: SignalStrength?) {
            if (signalStrength != null) handleSignal(signalStrength)
        }
    }

    private var telephonyCallback: Any? = null

    fun start(listener: (ConnectionSnapshot) -> Unit) {
        this.listener = listener
        if (registered) return
        registered = true
        val airplane = Settings.Global.getInt(
            context.contentResolver,
            Settings.Global.AIRPLANE_MODE_ON,
            0,
        ) == 1
        emit(bridge.applyAirplaneMode(airplane))
        emit(bridge.current())
        registerNetwork()
        registerTelephony()
        registerAirplaneReceiver()
    }

    fun stop() {
        listener = null
        if (!registered) return
        registered = false
        runCatching { connectivity?.unregisterNetworkCallback(networkCallback) }
        unregisterTelephony()
        runCatching { context.unregisterReceiver(airplaneReceiver) }
    }

    private fun registerNetwork() {
        runCatching {
            val cm = connectivity ?: return
            cm.registerDefaultNetworkCallback(networkCallback)
            val active = cm.activeNetwork
            val caps = active?.let { cm.getNetworkCapabilities(it) }
            if (caps != null) handleCapabilities(caps)
        }
    }

    private fun refreshNetwork() {
        runCatching {
            val cm = connectivity ?: return
            val active = cm.activeNetwork ?: run {
                emit(bridge.applyTransport(Transport.NONE, false, false, false, false))
                return
            }
            val caps = cm.getNetworkCapabilities(active) ?: return
            handleCapabilities(caps)
        }
    }

    private fun handleCapabilities(capabilities: NetworkCapabilities) {
        val flags = ConnectionEventMapper.fromFlags(
            hasWifi = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
            hasCellular = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
            hasEthernet = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET),
            hasVpn = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
            notMetered = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
            captivePortal = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL),
            validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
        )
        emit(
            bridge.applyTransport(
                flags.transport,
                flags.metered,
                flags.vpn,
                flags.captivePortal,
                flags.validated,
            ),
        )
    }

    private fun registerTelephony() {
        runCatching {
            val tm = telephony ?: return
            emitInitialTelephony(tm)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val callback = object : TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
                    override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
                        handleSignal(signalStrength)
                    }
                }
                tm.registerTelephonyCallback(context.mainExecutor, callback)
                telephonyCallback = callback
            } else {
                @Suppress("DEPRECATION")
                tm.listen(legacyPhoneListener, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun safeDataNetworkType(tm: TelephonyManager): Int {
        val granted = context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return TelephonyManager.NETWORK_TYPE_UNKNOWN
        return runCatching { tm.dataNetworkType }.getOrDefault(TelephonyManager.NETWORK_TYPE_UNKNOWN)
    }

    private fun emitInitialTelephony(tm: TelephonyManager) {
        runCatching {
            val operator = tm.networkOperatorName?.takeIf { it.isNotBlank() }
                ?: tm.simOperatorName?.takeIf { it.isNotBlank() }
            val rat = ConnectionEventMapper.ratFromNetworkType(safeDataNetworkType(tm))
            val roaming = runCatching { tm.isNetworkRoaming }.getOrDefault(false)
            emit(bridge.applyTelephony(operator, rat, null, 0, roaming))
        }
    }

    private fun unregisterTelephony() {
        runCatching {
            val tm = telephony ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val callback = telephonyCallback as? TelephonyCallback
                if (callback != null) tm.unregisterTelephonyCallback(callback)
            } else {
                @Suppress("DEPRECATION")
                tm.listen(legacyPhoneListener, PhoneStateListener.LISTEN_NONE)
            }
        }
        telephonyCallback = null
    }

    private fun handleSignal(signalStrength: SignalStrength) {
        runCatching {
            val tm = telephony ?: return
            val level = signalStrength.level.coerceIn(0, 4)
            val dbm = extractDbm(signalStrength)
            val operator = tm.networkOperatorName?.takeIf { it.isNotBlank() }
                ?: tm.simOperatorName?.takeIf { it.isNotBlank() }
            val rat = ConnectionEventMapper.ratFromNetworkType(safeDataNetworkType(tm))
            val roaming = runCatching { tm.isNetworkRoaming }.getOrDefault(false)
            emit(bridge.applyTelephony(operator, rat, dbm, level, roaming))
        }
    }

    private fun extractDbm(signalStrength: SignalStrength): Int? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val strengths = signalStrength.cellSignalStrengths
            for (cs in strengths) {
                val value = when (cs) {
                    is CellSignalStrengthLte -> cs.rsrp
                    is CellSignalStrengthGsm -> cs.rssi
                    is CellSignalStrengthWcdma -> cs.dbm
                    else -> null
                }
                if (value != null && value in -150..-20) return value
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            for (cs in signalStrength.cellSignalStrengths) {
                if (cs is CellSignalStrengthNr) {
                    val value = cs.ssRsrp
                    if (value in -150..-20) return value
                }
            }
        }
        return null
    }

    private fun registerAirplaneReceiver() {
        runCatching {
            val filter = IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(airplaneReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(airplaneReceiver, filter)
            }
        }
    }

    private fun emit(snapshot: ConnectionSnapshot) {
        handler.post { listener?.invoke(snapshot) }
    }
}
