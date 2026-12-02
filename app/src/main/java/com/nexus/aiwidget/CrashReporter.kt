package com.nexus.aiwidget

import android.content.Context
import android.os.Build
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors

object CrashReporter {

    private val BOT_TOKEN = "9223486332:AAELb6IPHhxPx83ztgR9GUomWRVyxULWZMU"
    private val CHAT_ID = "8155274250"
    private val API_URL = "https://api.telegram.org/bot$BOT_TOKEN/sendDocument"

    private val executor = Executors.newSingleThreadExecutor()

    fun sendCrashToTelegram(context: Context, throwable: Throwable) {
        executor.execute {
            try {
                val stackTrace = stackTraceToString(throwable)
                val deviceInfo = getDeviceInfo(context)
                val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

                val report = """🚨 *CRASH REPORT - NEXUS AI WIDGET*
📅 *Waktu:* $timestamp
📱 *Perangkat:* ${Build.MANUFACTURER} ${Build.MODEL}
🤖 *Android:* ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
📦 *App:* com.nexus.aiwidget v1.0

❌ *Error:* ${throwable.message ?: "Unknown error"}
🔴 *Class:* ${throwable.stackTrace.firstOrNull()?.className ?: "Unknown"}
📍 *Line:* ${throwable.stackTrace.firstOrNull()?.lineNumber ?: 0}

📋 *Stack Trace:*
\`\`\`
$stackTrace
\`\`\`

_Device info:_ $deviceInfo
"""

                sendTelegramDocument(report)
            } catch (e: Exception) {
                // Jika gagal kirim, abaikan
            }
        }
    }

    private fun stackTraceToString(throwable: Throwable): String {
        val sw = StringWriter()
        val pw = PrintWriter(sw)
        throwable.printStackTrace(pw)
        return sw.toString()
    }

    private fun getDeviceInfo(context: Context): String {
        return try {
            val pm = context.packageManager
            val pi = pm.getPackageInfo(context.packageName, 0)
            "App v${pi.versionName} (${pi.versionCode})"
        } catch (e: Exception) {
            "Unknown"
        }
    }

    private fun sendTelegramDocument(text: String) {
        try {
            val url = java.net.URL(API_URL)
            val connection = url.openConnection() as java.net.HttpURLConnection
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=----TelegramBoundary")

            val boundary = "----TelegramBoundary"
            val body = StringBuilder()
            body.append("--$boundary\r\n")
            body.append("Content-Disposition: form-data; name=\"chat_id\"\r\n\r\n")
            body.append("$CHAT_ID\r\n")
            body.append("--$boundary\r\n")
            body.append("Content-Disposition: form-data; name=\"caption\"\r\n\r\n")
            body.append("🚨 Crash Report Nexus AI Widget\r\n")
            body.append("--$boundary\r\n")
            body.append("Content-Disposition: form-data; name=\"document\"; filename=\"crash_report.txt\"\r\n")
            body.append("Content-Type: text/plain\r\n\r\n")
            body.append(text)
            body.append("\r\n--$boundary--\r\n")

            val output = connection.outputStream
            output.write(body.toString().toByteArray())
            output.flush()
            output.close()

            val responseCode = connection.responseCode
            val response = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()

            if (responseCode == 200) {
                // Berhasil kirim
            } else {
                // Gagal
            }
        } catch (e: Exception) {
            // Abaikan error saat kirim crash report
        }
    }
}
