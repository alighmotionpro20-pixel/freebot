package com.nexus.aiwidget

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText

class SettingsActivity : AppCompatActivity() {

    private lateinit var etApiKey: TextInputEditText
    private lateinit var etBaseUrl: TextInputEditText
    private lateinit var etModels: TextInputEditText
    private lateinit var btnSave: android.widget.Button
    private lateinit var btnLaunch: android.widget.Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        etApiKey = findViewById(R.id.etApiKey)
        etBaseUrl = findViewById(R.id.etBaseUrl)
        etModels = findViewById(R.id.etModels)
        btnSave = findViewById(R.id.btnSave)
        btnLaunch = findViewById(R.id.btnLaunchWidget)

        // Load existing values
        Prefs.init(this)
        etApiKey.setText(Prefs.getApiKey() ?: "")
        etBaseUrl.setText(Prefs.getBaseUrl() ?: "")
        etModels.setText(Prefs.getModels() ?: "")

        btnSave.setOnClickListener {
            val apiKey = etApiKey.text.toString().trim()
            val baseUrl = etBaseUrl.text.toString().trim()
            val models = etModels.text.toString().trim()

            Prefs.saveApiKey(apiKey)
            Prefs.saveBaseUrl(baseUrl)
            Prefs.saveModels(models)

            Toast.makeText(this, "Pengaturan disimpan", Toast.LENGTH_SHORT).show()
        }

        btnLaunch.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                val intent = android.content.Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:${packageName}"))
                startActivityForResult(intent, 1001)
            } else {
                startFloatingWidget()
            }
        }
    }

    private fun startFloatingWidget() {
        val intent = Intent(this, FloatingWidgetService::class.java)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        Prefs.setWidgetEnabled(true)
        Toast.makeText(this, "Widget diaktifkan", Toast.LENGTH_SHORT).show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001) {
            if (Settings.canDrawOverlays(this)) {
                startFloatingWidget()
            } else {
                Toast.makeText(this, "Izinkan tampilan di atas aplikasi lain untuk mengaktifkan widget", Toast.LENGTH_LONG).show()
            }
        }
    }
}
