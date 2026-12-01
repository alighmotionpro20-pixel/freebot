package com.sigit.modern.vpn_engine

import android.content.Context
import android.net.VpnService
import android.os.Handler
import android.os.Looper
import com.jcraft.jsch.ChannelDirectTCPIP
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.InetSocketAddress

class SshTunnel(
    private val context: Context,
    private val host: String,
    private val port: Int,
    private val username: String,
    private val password: String?,
    private val payload: String?,
    private val logCallback: ((String, String) -> Unit) = { _, _ -> }
) {
    private var session: Session? = null
    private var tunnelThread: Thread? = null
    private var isRunning = false
    private var tunInput: FileInputStream? = null
    private var tunOutput: FileOutputStream? = null

    private fun log(msg: String, type: String = "info") {
        logCallback(msg, type)
    }

    fun connectSession(): Boolean {
        return try {
            log("[SSH] Menghubungkan ke $host:$port...", "info")
            val jsch = JSch()
            session = jsch.getSession(username, host, port)
            session?.setPassword(password)
            val config = java.util.Properties()
            config["StrictHostKeyChecking"] = "no"
            config["ConnectionAttempts"] = "3"
            session?.setConfig(config)
            session?.connect(30000)
            log("[SSH] Autentikasi berhasil.", "ok")
            true
        } catch (e: Exception) {
            log("[SSH] Gagal: ${e.message}", "err")
            false
        }
    }

    fun startForwarding(tunFd: android.os.ParcelFileDescriptor) {
        isRunning = true
        tunInput = FileInputStream(tunFd.fileDescriptor)
        tunOutput = FileOutputStream(tunFd.fileDescriptor)

        tunnelThread = Thread {
            try {
                val buffer = ByteArray(65535)
                while (isRunning && session != null && session!!.isConnected) {
                    val length = tunInput!!.read(buffer)
                    if (length > 0) {
                        // Forward packet through SSH direct-tcpip channel
                        forwardPacket(buffer, length)
                    }
                }
            } catch (e: Exception) {
                if (isRunning) {
                    log("[TUN] Error: ${e.message}", "err")
                }
            }
        }
        tunnelThread?.start()
    }

    internal fun forwardPacket(packet: ByteArray, length: Int) {
        try {
            // Open a direct-tcpip channel through SSH to forward traffic
            val channel = session!!.openChannel("direct-tcpip") as ChannelDirectTCPIP
            channel.setHost("1.1.1.1")
            channel.setPort(53)
            channel.connect(10000)

            val output = channel.getOutputStream()
            val input = channel.getInputStream()

            // Send packet to tunnel
            output.write(packet, 0, length)
            output.flush()

            // Read response
            val response = ByteArray(65535)
            val respLen = input.read(response)
            if (respLen > 0) {
                tunOutput!!.write(response, 0, respLen)
                tunOutput!!.flush()
            }

            channel.disconnect()
        } catch (e: Exception) {
            log("[FORWARD] Gagal: ${e.message}", "err")
        }
    }

    fun disconnect() {
        isRunning = false
        tunnelThread?.interrupt()
        tunnelThread = null
        try { tunInput?.close() } catch (e: Exception) {}
        try { tunOutput?.close() } catch (e: Exception) {}
        try { session?.disconnect() } catch (e: Exception) {}
        session = null
        log("[SSH] Terputus.", "info")
    }

    fun isSessionConnected(): Boolean {
        return session != null && session!!.isConnected
    }
}
