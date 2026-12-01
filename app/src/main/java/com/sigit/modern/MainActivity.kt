package com.sigit.modern

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.sigit.modern.vpn_engine.VpnServiceCore
import com.sigit.modern.vpn_engine.VpnStateManager
import com.sigit.modern.vpn_engine.VmessParser
import org.json.JSONArray
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    private var webViewRef: WebView? = null
    private var pendingConfigJson: String? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Handle vmess:// URL from intent
        val intent = intent
        val action = intent.action
        val data = intent.data
        if (Intent.ACTION_VIEW == action && data != null && data.scheme == "vmess") {
            val vmessUrl = data.toString()
            val configId = VmessParser.parse(vmessUrl)?.id
            if (configId != null) {
                // Save config and auto-connect
                val config = VpnStateManager(this).getRawConfigById(configId)
                if (config != null) {
                    pendingConfigJson = config.rawConfig
                    VpnStateManager(this).setConnecting(configId)
                }
            }
        }

        setContent {
            MaterialTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("nexus") },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                ) { padding ->
                    AndroidView(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        factory = { context ->
                            WebView(context).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = true
                                settings.databaseEnabled = true

                                addJavascriptInterface(WebAppInterface(this@MainActivity), "AndroidInterface")

                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        val configs = WebAppInterface(this@MainActivity).getConfigs().toString()
                                        view?.evaluateJavascript("window.loadConfigs('$configs')", null)
                                        // If pending config from vmess://, auto-connect
                                        if (pendingConfigJson != null) {
                                            view?.evaluateJavascript("window.startVpnFromUrl('${pendingConfigJson}')", null)
                                            pendingConfigJson = null
                                        }
                                    }
                                }

                                webViewRef = this

                                val targetFile = findFirstHtmlFile(context)
                                if (targetFile != null) {
                                    loadUrl("file:///android_asset/$targetFile")
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    private fun findFirstHtmlFile(context: Context): String? {
        try {
            val files = context.assets.list("") ?: return null
            if (files.contains("index.html")) return "index.html"
            return files.firstOrNull { it.endsWith(".html", ignoreCase = true) }
        } catch (e: Exception) { return null }
    }

    inner class WebAppInterface(private val context: Context) {
        private val prefs = context.getSharedPreferences("NexusVPNPrefs", Context.MODE_PRIVATE)

        @JavascriptInterface
        fun toast(msg: String) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }

        @JavascriptInterface
        fun saveConfig(jsonStr: String) {
            try {
                val configObj = JSONObject(jsonStr)
                val id = configObj.optString("id", VpnStateManager.generateId())
                val name = configObj.optString("name", "Config")
                val type = configObj.optString("type", "ssh")
                val host = configObj.optString("host", "")
                val port = configObj.optInt("port", 22)
                val username = configObj.optString("username", null)
                val password = configObj.optString("password", null)
                val payload = configObj.optString("payload", null)
                val vmessUrl = configObj.optString("vmessUrl", null)

                // Save raw config as-is for sing-box to interpret later
                VpnStateManager(context).saveRawConfig(id, name, type, host, port, jsonStr)
                Toast.makeText(context, "Config disimpan: $name", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "Gagal simpan config: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        @JavascriptInterface
        fun deleteConfig(id: String) {
            try {
                VpnStateManager(context).deleteConfig(id)
                Toast.makeText(context, "Config dihapus", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        @JavascriptInterface
        fun getConfigs(): String {
            try {
                val configs = VpnStateManager(context).loadRawConfigs()
                val array = JSONArray()
                configs.forEach { config ->
                    array.put(configToJson(config))
                }
                return array.toString()
            } catch (e: Exception) {
                return "[]"
            }
        }

        private fun configToJson(config: com.sigit.modern.vpn_engine.RawVpnConfig): JSONObject {
            return JSONObject().apply {
                put("id", config.id)
                put("name", config.name)
                put("type", config.type)
                put("rawConfig", config.rawConfig)
                put("host", config.host)
                put("port", config.port)
            }
        }

        @JavascriptInterface
        fun parseVmess(vmessUrl: String): String {
            try {
                val config = VmessParser.parse(vmessUrl)
                if (config != null) {
                    VpnStateManager(context).saveRawConfig(
                        config.id,
                        config.name,
                        config.type,
                        config.host,
                        config.port,
                        config.rawConfig
                    )
                    Toast.makeText(context, "VMess config disimpan: ${config.name}", Toast.LENGTH_SHORT).show()
                    return config.id
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            return ""
        }

        @JavascriptInterface
        fun importVmessUrl(vmessUrl: String): String {
            return parseVmess(vmessUrl)
        }

        @JavascriptInterface
        fun startVpn(configId: String) {
            try {
                val config = VpnStateManager(context).getRawConfigById(configId) ?: return
                val configJson = config.rawConfig

                // Always request VPN permission first on new connection
                val permissionIntent = com.sigit.modern.VpnPermissionActivity.createIntent(context, configJson)
                context.startActivity(permissionIntent)
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }

        @JavascriptInterface
        fun stopVpn() {
            try {
                val intent = Intent(context, VpnServiceCore::class.java).apply {
                    action = "STOP"
                }
                context.stopService(intent)
                VpnStateManager(context).markDisconnected()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        @JavascriptInterface
        fun getConnectionState(): String {
            return when (VpnStateManager(context).getConnectionState()) {
                com.sigit.modern.vpn_engine.VpnStateManager.State.CONNECTED -> "connected"
                com.sigit.modern.vpn_engine.VpnStateManager.State.CONNECTING -> "connecting"
                com.sigit.modern.vpn_engine.VpnStateManager.State.DISCONNECTING -> "disconnecting"
                com.sigit.modern.vpn_engine.VpnStateManager.State.ERROR -> "error"
                else -> "disconnected"
            }
        }

        @JavascriptInterface
        fun getConnectionStatus(): String {
            return VpnStateManager(context).getConnectionStatus()
        }
    }
}
