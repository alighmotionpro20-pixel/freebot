package com.sigit.modern.vpn_engine

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class VpnConfig(
    val id: String,
    val name: String,
    val type: String, // "ssh" or "vmess"
    val host: String,
    val port: Int,
    val username: String?,
    val password: String?,
    val payload: String?,
    val vmessUrl: String?,
    val uuid: String?,
    val alterId: Int,
    val security: String,
    val network: String,
    val path: String?,
    val hostHeader: String?,
    val tls: Boolean,
    val sni: String?,
    val isConnected: Boolean = false,
    val lastConnected: Long = 0
)

class VpnStateManager(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("NexusVPNPrefs", Context.MODE_PRIVATE)
    private val KEY_CONFIGS = "vpn_configs"
    private val KEY_ACTIVE_CONFIG_ID = "vpn_active_config_id"
    private val KEY_CONNECTION_STATE = "vpn_connection_state"
    private val KEY_CONNECTION_STATUS = "vpn_connection_status"

    enum class State { DISCONNECTED, CONNECTING, CONNECTED, DISCONNECTING, ERROR }

    fun saveConfigs(configs: List<VpnConfig>) {
        val array = JSONArray()
        configs.forEach { config ->
            array.put(configToJson(config))
        }
        prefs.edit().putString(KEY_CONFIGS, array.toString()).apply()
    }

    fun loadConfigs(): List<VpnConfig> {
        val json = prefs.getString(KEY_CONFIGS, "[]") ?: "[]"
        val array = JSONArray(json)
        val list = mutableListOf<VpnConfig>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(jsonToConfig(obj))
        }
        return list
    }

    fun saveConfig(config: VpnConfig) {
        val configs = loadConfigs().toMutableList()
        val index = configs.indexOfFirst { it.id == config.id }
        if (index >= 0) {
            configs[index] = config
        } else {
            configs.add(config)
        }
        saveConfigs(configs)
    }

    fun deleteConfig(id: String) {
        val configs = loadConfigs().toMutableList()
        configs.removeAll { it.id == id }
        saveConfigs(configs)
        if (getActiveConfigId() == id) {
            setActiveConfigId(null)
        }
    }

    fun getConfigById(id: String): VpnConfig? {
        return loadConfigs().find { it.id == id }
    }

    fun setActiveConfigId(id: String?) {
        prefs.edit().putString(KEY_ACTIVE_CONFIG_ID, id).apply()
    }

    fun getActiveConfigId(): String? {
        return prefs.getString(KEY_ACTIVE_CONFIG_ID, null)
    }

    fun getActiveConfig(): VpnConfig? {
        val id = getActiveConfigId()
        return if (id != null) getConfigById(id) else null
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
        val config = getConfigById(configId) ?: return
        saveConfig(config.copy(isConnected = true, lastConnected = System.currentTimeMillis()))
        setConnectionState(State.CONNECTED)
        setConnectionStatus("Tersambung ke ${config.host}:${config.port}")
    }

    fun markDisconnected() {
        val activeId = getActiveConfigId()
        if (activeId != null) {
            val config = getConfigById(activeId) ?: return
            saveConfig(config.copy(isConnected = false))
        }
        setConnectionState(State.DISCONNECTED)
        setConnectionStatus("Terputus")
    }

    fun setConnecting(configId: String) {
        setActiveConfigId(configId)
        setConnectionState(State.CONNECTING)
        setConnectionStatus("Sedang menghubungkan...")
    }

    private fun configToJson(config: VpnConfig): JSONObject {
        return JSONObject().apply {
            put("id", config.id)
            put("name", config.name)
            put("type", config.type)
            put("host", config.host)
            put("port", config.port)
            put("username", config.username)
            put("password", config.password)
            put("payload", config.payload)
            put("vmessUrl", config.vmessUrl)
            put("uuid", config.uuid)
            put("alterId", config.alterId)
            put("security", config.security)
            put("network", config.network)
            put("path", config.path)
            put("hostHeader", config.hostHeader)
            put("tls", config.tls)
            put("sni", config.sni)
            put("isConnected", config.isConnected)
            put("lastConnected", config.lastConnected)
        }
    }

    private fun jsonToConfig(obj: JSONObject): VpnConfig {
        return VpnConfig(
            id = obj.optString("id", java.util.UUID.randomUUID().toString()),
            name = obj.optString("name", "Config"),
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
            sni = obj.optString("sni", null),
            isConnected = obj.optBoolean("isConnected", false),
            lastConnected = obj.optLong("lastConnected", 0)
        )
    }

    companion object {
        fun generateId(): String = java.util.UUID.randomUUID().toString()
    }
}

object VmessParser {
    fun parse(vmessUrl: String): VpnConfig? {
        return try {
            val base64Url = vmessUrl.removePrefix("vmess://")
            val decoded = java.util.Base64.getDecoder().decode(base64Url)
            val json = String(decoded)
            val obj = JSONObject(json)

            VpnConfig(
                id = VpnStateManager.generateId(),
                name = obj.optString("ps", "VMess Config"),
                type = "vmess",
                host = obj.optString("add", ""),
                port = obj.optInt("port", 443),
                username = null,
                password = null,
                payload = null,
                vmessUrl = vmessUrl,
                uuid = obj.optString("id", null),
                alterId = obj.optInt("aid", 0),
                security = obj.optString("scy", "auto"),
                network = obj.optString("net", "tcp"),
                path = obj.optString("path", null),
                hostHeader = obj.optString("host", null),
                tls = obj.optString("tls", "").equals("tls", ignoreCase = true),
                sni = obj.optString("sni", null)
            )
        } catch (e: Exception) {
            null
        }
    }
}
