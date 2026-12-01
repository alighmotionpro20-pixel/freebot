package com.sigit.modern.vpn_engine

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class RawVpnConfig(
    val id: String,
    val name: String,
    val type: String, // "ssh", "vmess", "vless", "trojan", etc.
    val host: String,
    val port: Int,
    val rawConfig: String // sing-box JSON config string
)

class VpnStateManager(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("NexusVPNPrefs", Context.MODE_PRIVATE)
    private val KEY_CONFIGS = "vpn_configs"
    private val KEY_ACTIVE_CONFIG_ID = "vpn_active_config_id"
    private val KEY_CONNECTION_STATE = "vpn_connection_state"
    private val KEY_CONNECTION_STATUS = "vpn_connection_status"

    enum class State { DISCONNECTED, CONNECTING, CONNECTED, DISCONNECTING, ERROR }

    fun saveRawConfig(id: String, name: String, type: String, host: String, port: Int, rawConfig: String) {
        val configs = loadRawConfigs().toMutableList()
        val index = configs.indexOfFirst { it.id == id }
        val newConfig = RawVpnConfig(id, name, type, host, port, rawConfig)
        if (index >= 0) {
            configs[index] = newConfig
        } else {
            configs.add(newConfig)
        }
        saveRawConfigs(configs)
    }

    fun loadRawConfigs(): List<RawVpnConfig> {
        val json = prefs.getString(KEY_CONFIGS, "[]") ?: "[]"
        val array = JSONArray(json)
        val list = mutableListOf<RawVpnConfig>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(jsonToRawConfig(obj))
        }
        return list
    }

    fun deleteConfig(id: String) {
        val configs = loadRawConfigs().toMutableList()
        configs.removeAll { it.id == id }
        saveRawConfigs(configs)
        if (getActiveConfigId() == id) {
            setActiveConfigId(null)
        }
    }

    fun getRawConfigById(id: String): RawVpnConfig? {
        return loadRawConfigs().find { it.id == id }
    }

    fun setActiveConfigId(id: String?) {
        prefs.edit().putString(KEY_ACTIVE_CONFIG_ID, id).apply()
    }

    fun getActiveConfigId(): String? {
        return prefs.getString(KEY_ACTIVE_CONFIG_ID, null)
    }

    fun getActiveRawConfig(): RawVpnConfig? {
        val id = getActiveConfigId()
        return if (id != null) getRawConfigById(id) else null
    }

    fun setConnectionState(state: State) {
        prefs.edit().putString(KEY_CONNECTION_STATE, state.name).apply()
    }

    fun getConnectionState(): State {
        return State.valueOf(prefs.getString(KEY_CONNECTION_STATE, State.DISCONNECTED.name) ?: State.DISCONNECTED.name)
    }

    fun setConnectionStatus(status: String) {
        prefs.edit().putString(KEY_CONNECTION_STATUS, status).apply()
    }

    fun getConnectionStatus(): String {
        return prefs.getString(KEY_CONNECTION_STATUS, "Terputus") ?: "Terputus"
    }

    fun markConnected(configId: String) {
        val config = getRawConfigById(configId) ?: return
        setConnectionState(State.CONNECTED)
        setConnectionStatus("Tersambung ke ${config.host}:${config.port}")
    }

    fun markDisconnected() {
        val activeId = getActiveConfigId()
        if (activeId != null) {
            val config = getRawConfigById(activeId) ?: return
        }
        setConnectionState(State.DISCONNECTED)
        setConnectionStatus("Terputus")
    }

    fun setConnecting(configId: String) {
        setActiveConfigId(configId)
        setConnectionState(State.CONNECTING)
        setConnectionStatus("Sedang menghubungkan...")
    }

    private fun saveRawConfigs(configs: List<RawVpnConfig>) {
        val array = JSONArray()
        configs.forEach { config ->
            array.put(rawConfigToJson(config))
        }
        prefs.edit().putString(KEY_CONFIGS, array.toString()).apply()
    }

    private fun rawConfigToJson(config: RawVpnConfig): JSONObject {
        return JSONObject().apply {
            put("id", config.id)
            put("name", config.name)
            put("type", config.type)
            put("host", config.host)
            put("port", config.port)
            put("rawConfig", config.rawConfig)
        }
    }

    private fun jsonToRawConfig(obj: JSONObject): RawVpnConfig {
        return RawVpnConfig(
            id = obj.optString("id", java.util.UUID.randomUUID().toString()),
            name = obj.optString("name", "Config"),
            type = obj.optString("type", "ssh"),
            host = obj.optString("host", ""),
            port = obj.optInt("port", 22),
            rawConfig = obj.optString("rawConfig", "")
        )
    }

    companion object {
        fun generateId(): String = java.util.UUID.randomUUID().toString()
    }
}

object VmessParser {
    fun parse(vmessUrl: String): RawVpnConfig? {
        return try {
            val base64Url = vmessUrl.removePrefix("vmess://")
            val decoded = java.util.Base64.getDecoder().decode(base64Url)
            val json = String(decoded)
            val obj = JSONObject(json)

            // Build sing-box outbound config for VMess
            val sbConfig = JSONObject().apply {
                put("type", "vmess")
                put("tag", "proxy")
                put("server", obj.optString("add", ""))
                put("server_port", obj.optInt("port", 443))
                put("uuid", obj.optString("id", null))
                put("alterId", obj.optInt("aid", 0))
                put("cipher", obj.optString("scy", "auto"))
                put("tls", JSONObject().apply {
                    put("enabled", obj.optString("tls", "").equals("tls", ignoreCase = true))
                    put("server_name", obj.optString("sni", null))
                    put("utls", JSONObject().apply {
                        put("enabled", obj.optString("tls", "").equals("tls", ignoreCase = true))
                        put("fingerprint", "chrome")
                    })
                })
                put("transport", JSONObject().apply {
                    val net = obj.optString("net", "tcp")
                    put("type", net)
                    when (net) {
                        "ws" -> {
                            put("path", obj.optString("path", "/"))
                            put("headers", JSONObject().apply {
                                put("Host", obj.optString("host", obj.optString("add", "")))
                            })
                        }
                        "grpc" -> {
                            put("service_name", obj.optString("path", "sing-box"))
                        }
                    }
                })
            }

            RawVpnConfig(
                id = VpnStateManager.generateId(),
                name = obj.optString("ps", "VMess Config"),
                type = "vmess",
                host = obj.optString("add", ""),
                port = obj.optInt("port", 443),
                rawConfig = sbConfig.toString()
            )
        } catch (e: Exception) {
            null
        }
    }
}
