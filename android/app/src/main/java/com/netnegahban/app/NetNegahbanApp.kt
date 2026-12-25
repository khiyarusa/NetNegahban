package com.netnegahban.app

import android.app.Application
import com.netnegahban.app.crash.LocalCrashHandler

/** Installs the minimal local crash handler before any activity starts. */
class NetNegahbanApp : Application() {
    override fun onCreate() {
        super.onCreate()
        LocalCrashHandler.install(this)
    }
}
