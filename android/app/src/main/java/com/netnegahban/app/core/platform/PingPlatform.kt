package com.netnegahban.app.core.platform

import android.content.Context
import android.net.ConnectivityManager
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

/** Local gateway discovery for the "home gateway" ping preset; no location or permission. */
object PingPlatform {
    fun localGatewayHost(context: Context): String? = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
        val network = cm.activeNetwork ?: return null
        val props = cm.getLinkProperties(network) ?: return null
        for (route in props.routes) {
            if (!route.isDefaultRoute) continue
            val address: InetAddress? = route.gateway
            if (address is Inet4Address || address is Inet6Address) {
                val host = address.hostAddress ?: continue
                if (!address.isLoopbackAddress && !address.isAnyLocalAddress) return host
            }
        }
        null
    }.getOrNull()
}
