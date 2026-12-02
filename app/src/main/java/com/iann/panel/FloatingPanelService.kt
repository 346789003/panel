package com.iann.panel

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.text.TextWatcher
import android.text.Editable

class FloatingPanelService : Service() {
    private lateinit var windowManager: WindowManager
    private var panel: View? = null
    private lateinit var params: WindowManager.LayoutParams
    private val bg = Color.rgb(25, 19, 42)
    private val purple = Color.rgb(190, 160, 255)
    private val savedNotes by lazy { getSharedPreferences("iann_panel", MODE_PRIVATE) }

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
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
                .setContentTitle("IANN AI Panel aktif")
                .setContentText("Panel belajar mengambang sedang berjalan.")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("IANN AI Panel aktif")
                .setContentText("Panel belajar mengambang sedang berjalan.")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build()
        }
        startForeground(7, notification)
    }

    private fun label(text: String, size: Float = 13f): TextView = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(Color.WHITE)
    }

    private fun actionButton(text: String, onClick: () -> Unit): Button = Button(this).apply {
        this.text = text
        textSize = 12f
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun showPanel() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 12)
            setBackgroundColor(bg)
        }

        val header = TextView(this).apply {
            text = "✦ IANN AI PANEL     ⋮"
            textSize = 16f
            setTextColor(purple)
            setPadding(5, 8, 5, 12)
        }

        val subtitle = label("Asisten belajar • ketik pertanyaanmu sendiri", 11f).apply {
            setTextColor(Color.LTGRAY)
            setPadding(5, 0, 5, 10)
        }

        val question = EditText(this).apply {
            hint = "Ketik soal latihan atau materi di sini..."
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setBackgroundColor(Color.rgb(48, 38, 68))
            minLines = 3
            maxLines = 5
            setPadding(10, 10, 10, 10)
            setText(savedNotes.getString("notes", ""))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    savedNotes.edit().putString("notes", s?.toString() ?: "").apply()
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }

        fun sendToAssistant(prefix: String) {
            val typed = question.text.toString().trim()
            if (typed.isEmpty()) {
                Toast.makeText(this, "Tulis pertanyaan atau materi dulu.", Toast.LENGTH_SHORT).show()
                return
            }
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "$prefix\n\n$typed")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(Intent.createChooser(share, "Kirim ke aplikasi AI").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }

        val menu = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        menu.addView(actionButton("✦  Tanya AI tentang latihan") {
            sendToAssistant("Bantu saya memahami dan mengerjakan soal latihan ini. Jelaskan alasan dan langkahnya.")
        })
        menu.addView(actionButton("☷  Penjelasan lengkap") {
            sendToAssistant("Jelaskan materi/soal ini secara lengkap, bertahap, dan mudah dipahami.")
        })
        menu.addView(actionButton("✎  Buat rangkuman") {
            sendToAssistant("Buat rangkuman belajar yang terstruktur dari materi berikut.")
        })
        menu.addView(actionButton("↗  Buka ChatGPT") {
            val open = Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com/"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(open)
        })

        val footer = label("Catatan tersimpan otomatis di perangkat. Panel tidak membaca layar atau mengisi aplikasi lain.", 10f).apply {
            setTextColor(Color.LTGRAY)
            setPadding(5, 8, 5, 8)
        }

        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        controls.addView(actionButton("Ringkas") {
            val expanded = question.visibility == View.VISIBLE
            question.visibility = if (expanded) View.GONE else View.VISIBLE
            menu.visibility = if (expanded) View.GONE else View.VISIBLE
            subtitle.visibility = if (expanded) View.GONE else View.VISIBLE
            footer.visibility = if (expanded) View.GONE else View.VISIBLE
        }, LinearLayout.LayoutParams(0, -2, 1f))
        controls.addView(actionButton("Tutup") { stopSelf() }, LinearLayout.LayoutParams(0, -2, 1f))

        container.addView(header)
        container.addView(subtitle)
        container.addView(question)
        container.addView(menu)
        container.addView(footer)
        container.addView(controls)

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE

        params = WindowManager.LayoutParams(
            (resources.displayMetrics.widthPixels * 0.88f).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 18
            y = 110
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
