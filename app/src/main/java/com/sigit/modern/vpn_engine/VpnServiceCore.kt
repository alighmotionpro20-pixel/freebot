package com.sigit.modern.vpn_engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.sigit.modern.R
import libdarktunnel.Ia
import libdarktunnel.Ib
import libdarktunnel.Libdarktunnel
import libdarktunnel.Ca
import libdarktunnel.Ma
import libdarktunnel.Rb

class VpnServiceCore : android.net.VpnService() {

    private var wakeLock: PowerManager.WakeLock? = null
    private var vpnInterface: ParcelFileDescriptor? = null
    private var tunnelThread: Thread? = null
    private var isRunning = false
    private var currentConfigJson: String? = null
    private var caInstance: Ca? = null
    private var maInstance: Ma? = null

    private val handler by lazy { android.os.Handler(Looper.getMainLooper()) }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val configJson = intent?.getStringExtra("CONFIG_JSON") ?: ""
        val action = intent?.action ?: "START"

        when (action) {
            "START" -> {
                if (configJson.isNotEmpty()) {
                    startVpnWithConfig(configJson)
                } else {
                    stopSelf()
                }
            }
            "STOP" -> {
                stopVpn()
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startVpnWithConfig(configJson: String) {
        try {
            currentConfigJson = configJson
            establishVpn(configJson)
        } catch (e: Exception) {
            updateNotification("Gagal memulai VPN", android.R.drawable.ic_dialog_alert)
            e.printStackTrace()
            stopSelf()
        }
    }

    private fun establishVpn(configJson: String) {
        isRunning = true

        // Acquire wake lock for background operation
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NexusVPN::WakeLock")
        wakeLock?.acquire()

        // Start foreground service with notification
        startForeground(1, buildNotification("Menghubungkan via Dark Tunnel...", android.R.drawable.ic_menu_compass))

        // Build and establish TUN interface via Android VpnService.Builder
        val builder = Builder()
        builder.setSession("Nexus VPN")
        builder.addAddress("26.26.26.2", 32)
        builder.addRoute("0.0.0.0", 0)
        builder.addRoute("::", 0)
        builder.setMtu(1500)
        builder.addDnsServer("1.1.1.1")
        builder.addDnsServer("8.8.8.8")

        vpnInterface = builder.establish()

        if (vpnInterface == null) {
            updateNotification("Gagal membuat antarmuka VPN", android.R.drawable.ic_dialog_alert)
            stopSelf()
            return
        }

        // Extract outbound tag from config for state tracking
        val outboundTag = try {
            org.json.JSONObject(configJson).optJSONArray("outbounds")?.optJSONObject(0)?.optString("tag", "proxy") ?: "proxy"
        } catch (e: Exception) {
            "proxy"
        }

        // Initialize libdarktunnel (Go core via JNI)
        try {
            val filesDir = applicationContext.filesDir.absolutePath
            val appVersion = "1.0.0"
            Libdarktunnel.r(32L, filesDir, appVersion)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Create Ca config object from JSON
        try {
            caInstance = Libdarktunnel.newCa(configJson)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Update state
        VpnStateManager(this).setConnecting(outboundTag)

        // Start tunnel thread
        tunnelThread = Thread {
            try {
                runTunnel(configJson)
            } catch (e: Exception) {
                e.printStackTrace()
                handler.post {
                    updateNotification("VPN Error: ${e.message}", android.R.drawable.ic_dialog_alert)
                    VpnStateManager(this@VpnServiceCore).markDisconnected()
                    stopSelf()
                }
            }
        }
        tunnelThread?.start()
    }

    private fun runTunnel(configJson: String) {
        val tunInput = java.io.FileInputStream(vpnInterface!!.fileDescriptor)
        val tunOutput = java.io.FileOutputStream(vpnInterface!!.fileDescriptor)

        // Create callback implementations for Go callbacks
        val callbackIa = object : Ia {
            override fun a(msg: String) {
                handler.post {
                    updateStatus(msg)
                    updateNotification("Tersambung", android.R.drawable.ic_media_play)
                    VpnStateManager(this@VpnServiceCore).markConnected(currentConfigJson ?: "")
                }
            }

            override fun b(msg: String) {
                handler.post {
                    updateStatus(msg)
                }
            }

            override fun c(msg: String) {
                handler.post {
                    updateStatus(msg)
                    if (msg.contains("error", ignoreCase = true) || msg.contains("fail", ignoreCase = true)) {
                        updateNotification("Error: $msg", android.R.drawable.ic_dialog_alert)
                        VpnStateManager(this@VpnServiceCore).markDisconnected()
                    }
                }
            }
        }

        val callbackIb = object : Ib {
            override fun a(bytes: Long) {
                handler.post {
                    updateStatus("Transfer: $bytes bytes")
                }
            }

            override fun b() {
                handler.post {
                    updateStatus("Tunnel connection closed")
                }
            }
        }

        // Create Ma tunnel manager via libdarktunnel JNI
        var maInstance: Ma? = null
        try {
            val tunFd = vpnInterface!!.fileDescriptor
            val fdField = java.io.FileDescriptor::class.java.getDeclaredField("fd")
            fdField.isAccessible = true
            val tunFdLong = fdField.getInt(tunFd).toLong()
            maInstance = Libdarktunnel.newMa(
                callbackIa,
                callbackIb,
                tunFdLong,
                configJson,
                1500L,
                0L,
                "SOCKS5"
            )
            this.maInstance = maInstance
        } catch (e: Exception) {
            e.printStackTrace()
            handler.post {
                updateNotification("Gagal membuat tunnel manager: ${e.message}", android.R.drawable.ic_dialog_alert)
                VpnStateManager(this@VpnServiceCore).markDisconnected()
                stopSelf()
            }
            return
        }

        // Start tunnel via Ma.start()
        try {
            maInstance!!.start(configJson)
            handler.post {
                updateNotification("Tersambung via Dark Tunnel", android.R.drawable.ic_media_play)
                VpnStateManager(this@VpnServiceCore).markConnected(currentConfigJson ?: "")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            handler.post {
                updateNotification("Gagal memulai tunnel: ${e.message}", android.R.drawable.ic_dialog_alert)
                VpnStateManager(this@VpnServiceCore).markDisconnected()
                stopSelf()
            }
            return
        }

        // Main tunnel loop - keep TUN interface alive
        val buffer = ByteArray(65535)
        while (isRunning) {
            try {
                val length = tunInput.read(buffer)
                if (length > 0) {
                    tunOutput.write(buffer, 0, length)
                    tunOutput.flush()
                }
            } catch (e: Exception) {
                if (isRunning) {
                    e.printStackTrace()
                    handler.post {
                        updateNotification("Tunnel Error: ${e.message}", android.R.drawable.ic_dialog_alert)
                    }
                    break
                }
            }
        }

        // Cleanup
        handler.post {
            VpnStateManager(this@VpnServiceCore).markDisconnected()
            updateNotification("Terputus", android.R.drawable.ic_media_pause)
        }
    }

    private fun stopVpn() {
        isRunning = false
        tunnelThread?.interrupt()
        tunnelThread = null

        try {
            maInstance?.stop()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        maInstance = null
        caInstance = null

        try { vpnInterface?.close() } catch (e: Exception) {}
        vpnInterface = null
        try { wakeLock?.release() } catch (e: Exception) {}
        wakeLock = null
        VpnStateManager(this).markDisconnected()
    }

    private fun updateNotification(status: String, icon: Int) {
        val notification = buildNotification(status, icon)
        startForeground(1, notification)
    }

    private fun updateStatus(status: String) {
        VpnStateManager(this).setConnectionStatus(status)
    }

    private fun buildNotification(status: String, icon: Int): Notification {
        val channelId = "vpn_channel"
        val context = this

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Nexus VPN Service",
                NotificationManager.IMPORTANCE_LOW
            )
            channel.description = "VPN tunnel background service"
            channel.lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }

        val stopIntent = Intent(this, VpnServiceCore::class.java).apply {
            action = "STOP"
        }
        val stopPending = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Nexus VPN")
            .setContentText(status)
            .setSmallIcon(icon)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(stopPending)
            .build()
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
