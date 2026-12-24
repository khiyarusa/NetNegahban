package com.netnegahban.app.core.data

import android.content.Context
import com.netnegahban.app.core.model.ConnectionSnapshot
import com.netnegahban.app.core.model.Rat
import com.netnegahban.app.core.model.SignalQuality
import com.netnegahban.app.core.model.Transport

data class CachedConnection(
    val transport: Transport,
    val operatorName: String?,
    val rat: Rat,
    val quality: SignalQuality,
    val updatedAtMs: Long,
)

/** Small app-private cache of the last foreground connection snapshot for home-screen widgets. */
object ConnectionSnapshotCache {
    private const val FILE = "netnegahban_connection_cache"
    private const val KEY_TRANSPORT = "transport"
    private const val KEY_OPERATOR = "operator"
    private const val KEY_RAT = "rat"
    private const val KEY_QUALITY = "quality"
    private const val KEY_UPDATED = "updated"

    fun save(context: Context, snapshot: ConnectionSnapshot, nowMs: Long = System.currentTimeMillis()) {
        runCatching {
            context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
                .putString(KEY_TRANSPORT, snapshot.transport.name)
                .putString(KEY_OPERATOR, snapshot.operatorName.orEmpty())
                .putString(KEY_RAT, snapshot.rat.name)
                .putString(KEY_QUALITY, snapshot.quality.name)
                .putLong(KEY_UPDATED, nowMs)
                .apply()
        }
    }

    fun clear(context: Context) {
        runCatching {
            context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().clear().apply()
        }
    }

    fun load(context: Context): CachedConnection? = runCatching {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val updated = prefs.getLong(KEY_UPDATED, 0L)
        if (updated <= 0L) return@runCatching null
        val transport = enumOrNull<Transport>(prefs.getString(KEY_TRANSPORT, null)) ?: Transport.UNKNOWN
        val rat = enumOrNull<Rat>(prefs.getString(KEY_RAT, null)) ?: Rat.UNKNOWN
        val quality = enumOrNull<SignalQuality>(prefs.getString(KEY_QUALITY, null)) ?: SignalQuality.UNKNOWN
        CachedConnection(
            transport = transport,
            operatorName = prefs.getString(KEY_OPERATOR, null)?.takeIf { it.isNotBlank() },
            rat = rat,
            quality = quality,
            updatedAtMs = updated,
        )
    }.getOrNull()

    private inline fun <reified T : Enum<T>> enumOrNull(name: String?): T? =
        name?.let { runCatching { enumValueOf<T>(it) }.getOrNull() }
}
