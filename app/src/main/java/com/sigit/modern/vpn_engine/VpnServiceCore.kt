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

class VpnServiceCore : android.net.VpnService() {

    private var wakeLock: PowerManager.WakeLock? = null
    private var vpnInterface: ParcelFileDescriptor? = null
    private var tunnelThread: Thread? = null
    private var sshTunnel: SshTunnel? = null
    private var isRunning = false
    private var currentConfig: VpnConfig? = null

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
            val org.json.JSONObject(configJson).let { obj ->
                val config = VpnConfig(
                    id = obj.optString("id", ""),
                    name = obj.optString("name", "VPN Config"),
                    type = obj.optString("type", "ssh"),
                    host = obj.optString("host", ""),
                    port = obj.optInt("port", 22),
                    username = obj.optString("username", null),
                    password = obj.optString("password", null),
                    payload = obj.optString("payload", null),
                    vmessUrl = obj.optString("vmessUrl", null),
                    uuid = obj.optString("uuid", null),
                    alterId = obj.optInt("alterId", 0),
                    security = obj.optString("security", "auto"),
                    network = obj.optString("network", "tcp"),
                    path = obj.optString("path", null),
                    hostHeader = obj.optString("hostHeader", null),
                    tls = obj.optBoolean("tls", false),
                    sni = obj.optString("sni", null)
                )
                currentConfig = config
                establishVpn(config)
            }
        } catch (e: Exception) {
            updateNotification("Gagal memulai VPN", android.R.drawable.ic_dialog_alert)
            e.printStackTrace()
            stopSelf()
        }
    }

    private fun establishVpn(config: VpnConfig) {
        isRunning = true

        // Acquire wake lock for background operation
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NexusVPN::WakeLock")
        wakeLock?.acquire()

        // Start foreground service with notification
        startForeground(1, buildNotification("Menghubungkan ke ${config.host}...", android.R.drawable.ic_menu_compass))

        // Build and establish TUN interface
        val builder = Builder()
        builder.setSession("Nexus VPN")
        builder.addAddress("10.8.0.2", 32)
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

        // Update state
        VpnStateManager(this).setConnecting(config.id)

        // Start tunnel thread
        tunnelThread = Thread {
            try {
                runTunnel(config)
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

    private fun runTunnel(config: VpnConfig) {
        val tunInput = java.io.FileInputStream(vpnInterface!!.fileDescriptor)
        val tunOutput = java.io.FileOutputStream(vpnInterface!!.fileDescriptor)

        // Establish SSH tunnel
        sshTunnel = SshTunnel(
            this,
            config.host,
            config.port,
            config.username ?: "user",
            config.password,
            config.payload,
            { msg, type ->
                handler.post {
                    updateStatus(msg)
                    if (type == "ok") {
                        updateNotification("Tersambung", android.R.drawable.ic_media_play)
                        VpnStateManager(this@VpnServiceCore).markConnected(config.id)
                    } else if (type == "err") {
                        updateNotification("Error: $msg", android.R.drawable.ic_dialog_alert)
                    }
                }
            }
        )

        if (!sshTunnel!!.connectSession()) {
            handler.post {
                updateNotification("Gagal konek SSH ke ${config.host}", android.R.drawable.ic_dialog_alert)
                VpnStateManager(this@VpnServiceCore).markDisconnected()
                stopSelf()
            }
            return
        }

        handler.post {
            updateNotification("Tersambung ke ${config.host}", android.R.drawable.ic_media_play)
            VpnStateManager(this@VpnServiceCore).markConnected(config.id)
        }

        // Main tunnel loop - forward packets between TUN and SSH
        val buffer = ByteArray(65535)
        while (isRunning && sshTunnel!!.isSessionConnected()) {
            try {
                val length = tunInput.read(buffer)
                if (length > 0) {
                    val packet = buffer.copyOfRange(0, length)
                    sshTunnel!!.forwardPacket(packet, length)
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
        sshTunnel?.disconnect()
        sshTunnel = null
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
