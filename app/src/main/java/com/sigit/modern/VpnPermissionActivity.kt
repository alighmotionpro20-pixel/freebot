package com.sigit.modern

import android.app.Activity
import android.content.Intent
import android.content.IntentSender
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.sigit.modern.vpn_engine.VpnServiceCore
import com.sigit.modern.vpn_engine.VpnStateManager

class VpnPermissionActivity : ComponentActivity() {

    private lateinit var btnRequest: Button
    private lateinit var tvStatus: TextView
    private var pendingConfigJson: String? = null

    private val requestVpnPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                proceedToVpn()
            } else {
                Toast.makeText(this, "Izin VPN ditolak, aplikasi tidak dapat berjalan", Toast.LENGTH_LONG).show()
                tvStatus.text = "Izin VPN ditolak"
                btnRequest.text = "Coba Lagi"
                btnRequest.setOnClickListener { requestVpnPermission() }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vpn_permission)

        btnRequest = findViewById(R.id.btnRequestPermission)
        tvStatus = findViewById(R.id.tvStatus)

        // Get pending config from intent
        pendingConfigJson = intent.getStringExtra("CONFIG_JSON")

        btnRequest.setOnClickListener {
            requestVpnPermission()
        }

        updateStatus()
    }

    private fun updateStatus() {
        val prepared = android.net.VpnService.prepare(this)
        if (prepared == null) {
            tvStatus.text = "Izin VPN sudah diberikan"
            btnRequest.text = "Lanjutkan ke VPN"
            btnRequest.setOnClickListener {
                proceedToVpn()
            }
        } else {
            tvStatus.text = "Memerlukan izin VPN untuk berjalan"
            btnRequest.text = "Berikan Izin VPN"
        }
    }

    private fun requestVpnPermission() {
        val intent = android.net.VpnService.prepare(this)
        if (intent != null) {
            try {
                requestVpnPermissionLauncher.launch(IntentSender(intent))
            } catch (e: Exception) {
                e.printStackTrace()
                // Fallback: coba langsung startActivityForResult
                try {
                    startActivityForResult(intent, 1001)
                } catch (e2: Exception) {
                    e2.printStackTrace()
                    onActivityResult(1001, Activity.RESULT_OK, null)
                }
            }
        } else {
            onActivityResult(1001, Activity.RESULT_OK, null)
        }
    }

    private fun proceedToVpn() {
        pendingConfigJson?.let { config ->
            val serviceIntent = Intent(this, VpnServiceCore::class.java).apply {
                action = "START"
                putExtra("CONFIG_JSON", config)
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
            VpnStateManager(this).setConnecting(
                org.json.JSONObject(config).optString("id", "")
            )
            finish()
        } ?: run {
            Toast.makeText(this, "Tidak ada konfigurasi VPN", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001) {
            if (resultCode == Activity.RESULT_OK) {
                proceedToVpn()
            } else {
                Toast.makeText(this, "Izin VPN ditolak, aplikasi tidak dapat berjalan", Toast.LENGTH_LONG).show()
                tvStatus.text = "Izin VPN ditolak"
                btnRequest.text = "Coba Lagi"
                btnRequest.setOnClickListener { requestVpnPermission() }
            }
        }
    }

    companion object {
        fun createIntent(context: android.content.Context, configJson: String): Intent {
            return Intent(context, VpnPermissionActivity::class.java).apply {
                putExtra("CONFIG_JSON", configJson)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }
    }
}
