package com.iann.panel

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class FloatingPanelService : Service() {
    private lateinit var windowManager: WindowManager
    private var panel: View? = null
    private lateinit var params: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        showPanel()
    }

    private fun startAsForeground() {
        val channelId = "iann_floating_panel"
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "Floating study panel", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification: Notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
                .setContentTitle("IANN Floating Panel aktif")
                .setContentText("Panel catatan belajar sedang berjalan.")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("IANN Floating Panel aktif")
                .setContentText("Panel catatan belajar sedang berjalan.")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build()
        }
        startForeground(7, notification)
    }

    private fun showPanel() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 12)
            setBackgroundColor(Color.rgb(28, 20, 48))
        }
        val header = TextView(this).apply {
            text = "IANN PANEL  •  geser di sini"
            textSize = 14f
            setTextColor(Color.rgb(215, 195, 255))
            setPadding(4, 4, 4, 12)
        }
        val notes = EditText(this).apply {
            hint = "Tulis catatan atau pertanyaan belajar..."
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setBackgroundColor(Color.rgb(48, 38, 68))
            minLines = 3
            maxLines = 6
            setPadding(10, 10, 10, 10)
        }
        val helper = TextView(this).apply {
            text = "Gunakan untuk catatan dan memahami materi. Tidak membaca layar aplikasi lain."
            textSize = 11f
            setTextColor(Color.LTGRAY)
            setPadding(2, 8, 2, 8)
        }
        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val hide = Button(this).apply {
            text = "TUTUP"
            setOnClickListener { stopSelf() }
        }
        val minimize = Button(this).apply {
            text = "MINIM"
            setOnClickListener {
                notes.visibility = if (notes.visibility == View.GONE) View.VISIBLE else View.GONE
                helper.visibility = if (helper.visibility == View.GONE) View.VISIBLE else View.GONE
            }
        }
        buttons.addView(minimize, LinearLayout.LayoutParams(0, -2, 1f))
        buttons.addView(hide, LinearLayout.LayoutParams(0, -2, 1f))
        container.addView(header)
        container.addView(notes)
        container.addView(helper)
        container.addView(buttons)

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE

        params = WindowManager.LayoutParams(
            (resources.displayMetrics.widthPixels * 0.84f).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 20
            y = 120
        }

        header.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f
            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = params.x
                        startY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = startX + (event.rawX - touchX).toInt()
                        params.y = startY + (event.rawY - touchY).toInt()
                        windowManager.updateViewLayout(container, params)
                        return true
                    }
                }
                return false
            }
        })

        panel = container
        windowManager.addView(container, params)
    }

    override fun onDestroy() {
        panel?.let { if (::windowManager.isInitialized) windowManager.removeView(it) }
        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
