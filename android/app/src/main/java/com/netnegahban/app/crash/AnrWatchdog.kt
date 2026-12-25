package com.netnegahban.app.crash

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Conservative main-thread stall watchdog (stage 32): log-only local ANR record, no crash,
 * no restart. Threshold is 8 s so weak phones never produce false noise; runs only while
 * the activity is started (stopped on onStop).
 */
object AnrWatchdog {
    const val STALL_THRESHOLD_MS = 8_000L
    const val HEARTBEAT_INTERVAL_MS = 2_000L

    private val running = AtomicBoolean(false)
    private val lastBeat = AtomicLong(0)
    private val recordedForStall = AtomicBoolean(false)
    @Volatile private var worker: Thread? = null
    @Volatile private var appContext: Context? = null

    fun shouldRecordStall(elapsedMs: Long, alreadyRecorded: Boolean): Boolean =
        elapsedMs >= STALL_THRESHOLD_MS && !alreadyRecorded

    fun start(context: Context) {
        appContext = context.applicationContext
        if (!running.compareAndSet(false, true)) return
        lastBeat.set(SystemClock.uptimeMillis())
        recordedForStall.set(false)
        val main = Handler(Looper.getMainLooper())
        val beat = Runnable { lastBeat.set(SystemClock.uptimeMillis()) }
        worker = Thread({
            while (running.get()) {
                main.post(beat)
                val elapsed = SystemClock.uptimeMillis() - lastBeat.get()
                if (shouldRecordStall(elapsed, recordedForStall.get())) {
                    recordedForStall.set(true)
                    appContext?.let { LocalCrashHandler.recordStall(it, elapsed) }
                } else if (elapsed < STALL_THRESHOLD_MS / 2) {
                    recordedForStall.set(false)
                }
                runCatching { Thread.sleep(HEARTBEAT_INTERVAL_MS) }
            }
        }, "nn-anr-watchdog").apply {
            isDaemon = true
            priority = Thread.MIN_PRIORITY
            start()
        }
    }

    fun stop() {
        running.set(false)
        worker?.interrupt()
        worker = null
    }
}
