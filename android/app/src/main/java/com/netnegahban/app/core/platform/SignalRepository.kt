package com.netnegahban.app.core.platform

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellInfoWcdma
import android.telephony.TelephonyManager
import com.netnegahban.app.core.model.SignalSampleData

/** Permission-aware mobile signal reader (CellInfo where permitted, level fallback). */
object SignalRepository {
    @SuppressLint("MissingPermission", "NewApi")
    fun read(context: Context): SignalSampleData {
        val tm = context.applicationContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            ?: return SignalSampleData("UNKNOWN", null, null, null, null, null, null)
        val operator = runCatching { tm.networkOperatorName?.takeIf { it.isNotBlank() } }.getOrNull()
        val rat = runCatching {
            when (tm.dataNetworkType) {
                TelephonyManager.NETWORK_TYPE_NR -> "5G"
                TelephonyManager.NETWORK_TYPE_LTE -> "LTE"
                TelephonyManager.NETWORK_TYPE_UMTS, TelephonyManager.NETWORK_TYPE_HSDPA -> "3G"
                TelephonyManager.NETWORK_TYPE_GSM, TelephonyManager.NETWORK_TYPE_EDGE -> "2G"
                else -> "UNKNOWN"
            }
        }.getOrDefault("UNKNOWN")
        val cells = runCatching { tm.allCellInfo }.getOrNull().orEmpty()
        for (cell in cells) {
            when (cell) {
                is CellInfoLte -> if (cell.cellSignalStrength.level > 0) {
                    return SignalSampleData(
                        rat = "LTE",
                        band = null,
                        rsrpDbm = cell.cellSignalStrength.rsrp,
                        rsrqDb = cell.cellSignalStrength.rsrq,
                        sinrDb = cell.cellSignalStrength.rssnr.toFloat(),
                        level = cell.cellSignalStrength.level,
                        operatorName = operator,
                    )
                }
                is CellInfoNr -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val ss = cell.cellSignalStrength as? android.telephony.CellSignalStrengthNr
                    if (ss != null) {
                        return SignalSampleData(
                            rat = "5G",
                            band = null,
                            rsrpDbm = ss.ssRsrp,
                            rsrqDb = ss.ssRsrq,
                            sinrDb = ss.ssSinr.toFloat(),
                            level = ss.level,
                            operatorName = operator,
                        )
                    }
                }
                is CellInfoWcdma -> return SignalSampleData(
                    rat = "3G",
                    band = null,
                    rsrpDbm = null,
                    rsrqDb = null,
                    sinrDb = null,
                    level = cell.cellSignalStrength.level,
                    operatorName = operator,
                )
                is CellInfoGsm -> return SignalSampleData(
                    rat = "2G",
                    band = null,
                    rsrpDbm = null,
                    rsrqDb = null,
                    sinrDb = null,
                    level = cell.cellSignalStrength.level,
                    operatorName = operator,
                )
            }
        }
        return SignalSampleData(rat, null, null, null, null, null, operator)
    }
}
