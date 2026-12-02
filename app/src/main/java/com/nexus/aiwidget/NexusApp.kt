package com.nexus.aiwidget

import android.app.Application
import android.content.Context
import android.os.Looper
import com.google.android.material.textfield.TextInputEditText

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

        // Tangkap uncaught exceptions di main thread
        Looper.getMainLooper().messageLogging = object : android.os.MessageLogger {
            override fun println(x: Int, y: String, z: Throwable?) {
                if (z != null) {
                    CrashReporter.sendCrashToTelegram(this@NexusApp, z)
                }
            }
        }
    }
}
