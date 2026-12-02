package com.nexus.aiwidget

import android.app.Application

class NexusApp : Application() {

    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)

        // Install crash handler yang kirim log ke Telegram
        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            CrashReporter.sendCrashToTelegram(this, throwable)
            // Tetap tampilkan crash dialog sistem
            System.exit(1)
        }
    }
}
