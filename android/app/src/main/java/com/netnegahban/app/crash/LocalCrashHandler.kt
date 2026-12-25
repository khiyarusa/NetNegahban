package com.netnegahban.app.crash

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import com.netnegahban.app.BuildConfig
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Minimal file-based local crash handler (stage 32). No tracking SDK, no network, no Android Log:
 * a scrubbed report stays in app-private files and the user chooses to share/delete it on the
 * next launch. Re-entrant crashes are ignored so the handler itself cannot loop.
 */
object LocalCrashHandler : Thread.UncaughtExceptionHandler {
    const val MAX_REPORTS = 5
    const val SAFE_MODE_CRASH_COUNT = 3
    const val SAFE_MODE_WINDOW_MS = 10 * 60 * 1000L
    private const val MAX_REPORT_BYTES = 64 * 1024
    private const val PREFS = "netnegahban_crash_meta"

    private val handling = AtomicBoolean(false)
    @Volatile private var previous: Thread.UncaughtExceptionHandler? = null
    @Volatile private var appContext: Context? = null
    @Volatile private var installed = false

    fun install(context: Context) {
        val app = context.applicationContext
        appContext = app
        if (installed) return
        installed = true
        previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(this)
    }

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        val ctx = appContext
        if (ctx != null && handling.compareAndSet(false, true)) {
            runCatching { recordCrash(ctx, thread.name, throwable) }
            runCatching { ctx } // context kept for clarity; no re-entry
        }
        val prev = previous
        if (prev != null) {
            prev.uncaughtException(thread, throwable)
        } else {
            runCatching { android.os.Process.killProcess(android.os.Process.myPid()) }
        }
    }

    fun recordCrash(
        context: Context,
        threadName: String,
        throwable: Throwable,
        nowMs: Long = System.currentTimeMillis(),
    ): File? {
        if (!handling.compareAndSet(false, true)) return null
        return try {
            val dir = File(context.applicationContext.filesDir, "crash").apply { mkdirs() }
            val header = CrashScrubber.describe(
                nowMs = nowMs,
                sdkInt = Build.VERSION.SDK_INT,
                manufacturer = Build.MANUFACTURER ?: "unknown",
                appVersion = BuildConfig.VERSION_NAME,
            )
            val stack = throwable.stackTraceToString().take(MAX_REPORT_BYTES)
            val body = header + "thread=${threadName.take(64)}\n" +
                "exception=${throwable.javaClass.name.take(128)}\n" +
                "message=${CrashScrubber.scrub(throwable.message ?: "").take(1024)}\n" +
                "trace:\n" + CrashScrubber.scrub(stack)
            val file = File(dir, "crash-$nowMs.txt")
            val tmp = File(dir, "crash-$nowMs.tmp")
            tmp.writeText(body)
            if (!tmp.renameTo(file)) {
                file.writeText(body)
                tmp.delete()
            }
            trim(dir, "crash-", MAX_REPORTS)
            val prefs = prefs(context)
            val times = crashTimes(prefs) + nowMs
            val recent = times.filter { nowMs - it <= SAFE_MODE_WINDOW_MS }
            val safe = recent.size >= SAFE_MODE_CRASH_COUNT
            prefs.edit()
                .putString("crash_times", recent.takeLast(SAFE_MODE_CRASH_COUNT * 2).joinToString(","))
                .putBoolean("pending", true)
                .putBoolean("safe_mode", prefs.getBoolean("safe_mode", false) || safe)
                .apply()
            file
        } catch (_: Throwable) {
            null
        } finally {
            handling.set(false)
        }
    }

    fun recordStall(context: Context, elapsedMs: Long, nowMs: Long = System.currentTimeMillis()) {
        runCatching {
            val dir = File(context.applicationContext.filesDir, "anr").apply { mkdirs() }
            val body = CrashScrubber.describe(
                nowMs = nowMs,
                sdkInt = Build.VERSION.SDK_INT,
                manufacturer = Build.MANUFACTURER ?: "unknown",
                appVersion = BuildConfig.VERSION_NAME,
            ) + "main_thread_stall_ms=$elapsedMs\n"
            File(dir, "anr-$nowMs.txt").writeText(CrashScrubber.scrub(body))
            trim(dir, "anr-", 3)
        }
    }

    fun pendingCrash(context: Context): String? {
        val prefs = prefs(context)
        if (!prefs.getBoolean("pending", false)) return null
        val dir = File(context.applicationContext.filesDir, "crash")
        val newest = dir.listFiles { f -> f.name.startsWith("crash-") && f.name.endsWith(".txt") }
            ?.maxByOrNull { it.lastModified() } ?: return null
        return runCatching { CrashScrubber.scrub(newest.readText().take(MAX_REPORT_BYTES)) }.getOrNull()
    }

    fun dismissPending(context: Context) {
        prefs(context).edit().putBoolean("pending", false).apply()
    }

    fun deleteReports(context: Context) {
        val app = context.applicationContext
        runCatching { File(app.filesDir, "crash").listFiles()?.forEach { it.delete() } }
        runCatching { File(app.filesDir, "anr").listFiles()?.forEach { it.delete() } }
        prefs(context).edit()
            .putBoolean("pending", false)
            .putBoolean("safe_mode", false)
            .remove("crash_times")
            .apply()
    }

    fun isSafeMode(context: Context): Boolean = prefs(context).getBoolean("safe_mode", false)

    fun clearSafeMode(context: Context) {
        prefs(context).edit().putBoolean("safe_mode", false).remove("crash_times").apply()
    }

    fun reportFiles(context: Context): List<File> =
        File(context.applicationContext.filesDir, "crash").listFiles()
            ?.filter { it.name.endsWith(".txt") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()

    private fun crashTimes(prefs: SharedPreferences): List<Long> =
        prefs.getString("crash_times", "")
            ?.split(',')
            ?.mapNotNull { it.trim().toLongOrNull() }
            ?: emptyList()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun trim(dir: File, prefix: String, keep: Int) {
        val files = dir.listFiles { f -> f.name.startsWith(prefix) && f.name.endsWith(".txt") }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        files.drop(keep).forEach { it.delete() }
    }
}
