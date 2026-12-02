package com.nexus.aiwidget

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.google.android.material.textfield.TextInputEditText

class FloatingWidgetService : Service() {

    private lateinit var windowManager: WindowManager
    private var bubbleView: View? = null
    private var panelView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private var isPanelOpen = false
    private var isBubbleVisible = true
    private var hideHandler = Handler()
    private var hideRunnable: Runnable = Runnable { hideBubble() }

    private var inputEditText: TextInputEditText? = null
    private var responseText: TextView? = null
    private var sendButton: Button? = null

    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    private fun showBubble() {
        // Jika widget disembunyikan (hide = 00) atau tidak diaktifkan, jangan tampilkan
        if (!Prefs.isWidgetEnabled() || Prefs.isWidgetHidden()) {
            return
        }

        bubbleView = LayoutInflater.from(this).inflate(R.layout.widget_layout, null, false)
        panelView = bubbleView?.findViewById(R.id.widget_panel)

        bubbleParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        bubbleParams?.gravity = Gravity.TOP or Gravity.LEFT
        bubbleParams?.x = 20
        bubbleParams?.y = 200

        val bubbleFrame = bubbleView?.findViewById<View>(R.id.widget_bubble)
        val panel = bubbleView?.findViewById<View>(R.id.widget_panel)
        val closeBtn = bubbleView?.findViewById<ImageButton>(R.id.widget_close_btn)
        val inputEditText = bubbleView?.findViewById<TextInputEditText>(R.id.widget_input)
        val sendBtn = bubbleView?.findViewById<Button>(R.id.widget_send_btn)
        val responseTv = bubbleView?.findViewById<TextView>(R.id.widget_response)

        this.inputEditText = inputEditText
        this.responseText = responseTv
        this.sendButton = sendBtn

        // Bubble click: toggle panel
        bubbleFrame?.setOnClickListener {
            togglePanel()
        }

        // Close button
        closeBtn?.setOnClickListener {
            collapsePanel()
        }

        // Send button
        sendBtn?.setOnClickListener {
            val query = inputEditText?.text?.toString() ?: ""
            if (query.isNotEmpty()) {
                sendBtn?.isEnabled = false
                responseText?.text = "Memproses..."
                responseText?.visibility = View.VISIBLE
                // TODO: Call AI API with Prefs.getApiKey(), Prefs.getBaseUrl(), Prefs.getModels()
                sendBtn?.isEnabled = true
            }
        }

        // Drag touch listener
        val touchListener = View.OnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    hideHandler.removeCallbacks(hideRunnable)
                }
                MotionEvent.ACTION_UP -> {
                    startHideTimer()
                }
            }
            false
        }
        bubbleFrame?.setOnTouchListener(touchListener)
        panel?.setOnTouchListener(touchListener)

        bubbleView?.let { bv ->
            windowManager.addView(bv, bubbleParams!!)
        }
    }

    private fun togglePanel() {
        if (isPanelOpen) {
            collapsePanel()
        } else {
            expandPanel()
        }
    }

    private fun expandPanel() {
        isPanelOpen = true
        hideHandler.removeCallbacks(hideRunnable)
        bubbleParams?.alpha = 1.0f
        bubbleView?.let { bv ->
            windowManager?.updateViewLayout(bv, bubbleParams!!)
        }

        panelParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        panelParams?.gravity = Gravity.TOP or Gravity.RIGHT
        panelParams?.x = 0
        panelParams?.y = 0
        panelParams?.width = 320
        panelParams?.height = WindowManager.LayoutParams.MATCH_PARENT

        panelView?.alpha = 0f
        panelView?.translationX = 320f
        panelView?.let { pv ->
            windowManager?.addView(pv, panelParams!!)
            pv.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(250)
                .start()
        }
    }

    private fun collapsePanel() {
        isPanelOpen = false
        panelView?.animate()?.alpha(0f)?.translationX(320f)?.setDuration(250)?.withEndAction {
            windowManager?.removeView(panelView)
            startHideTimer()
        }?.start()
    }

    private fun startHideTimer() {
        hideHandler.removeCallbacks(hideRunnable)
        hideRunnable = object : Runnable {
            override fun run() {
                hideBubble()
            }
        }
        hideHandler.postDelayed(hideRunnable, 1000) // 1 second
    }

    private fun hideBubble() {
        isBubbleVisible = false
        bubbleView?.animate()?.alpha(0.2f)?.setDuration(300)?.start()
    }

    fun showBubbleAgain() {
        isBubbleVisible = true
        bubbleView?.animate()?.alpha(1f)?.setDuration(300)?.start()
        hideHandler.removeCallbacks(hideRunnable)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Buat notifikasi foreground service (wajib Android 8+)
        val channelId = "nexus_ai_widget_channel"
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId,
                "Nexus AI Widget",
                android.app.NotificationManager.IMPORTANCE_LOW
            )
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            notificationManager.createNotificationChannel(channel)
        }

        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Nexus AI Widget")
            .setContentText("Widget mengambang aktif di latar belakang")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        startForeground(1, notification)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        hideHandler.removeCallbacks(hideRunnable)
        windowManager?.removeView(bubbleView)
        windowManager?.removeView(panelView)
    }
}
