package com.nexus.aiwidget

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var btnSettings: Button
    private lateinit var btnLaunch: Button
    private lateinit var txtStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        btnSettings = findViewById(R.id.btnOpenSettings)
        btnLaunch = findViewById(R.id.btnLaunchFloating)
        txtStatus = findViewById(R.id.txtWidgetStatus)

        Prefs.init(this)
        updateStatusText()

        btnSettings.setOnClickListener {
            val intent = Intent(this, SettingsActivity::class.java)
            startActivity(intent)
        }

        btnLaunch.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                val intent = android.content.Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:${packageName}"))
                startActivityForResult(intent, 1001)
            } else {
                startWidgetService()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatusText()
    }

    private fun updateStatusText() {
        val enabled = Prefs.isWidgetEnabled()
        val hidden = Prefs.isWidgetHidden()
        val status = when {
            !enabled -> "Status: Widget belum diaktifkan"
            hidden -> "Status: Widget disembunyikan (00)"
            else -> "Status: Widget aktif di latar belakang"
        }
        txtStatus.text = status
    }

    private fun startWidgetService() {
        val intent = Intent(this, FloatingWidgetService::class.java)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        Prefs.setWidgetEnabled(true)
        Prefs.setWidgetHidden(false)
        Toast.makeText(this, "Widget diaktifkan di latar belakang", Toast.LENGTH_SHORT).show()
        updateStatusText()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001) {
            if (Settings.canDrawOverlays(this)) {
                startWidgetService()
            } else {
                Toast.makeText(this, "Izinkan tampilan di atas aplikasi lain untuk mengaktifkan widget", Toast.LENGTH_LONG).show()
            }
        }
    }
}
