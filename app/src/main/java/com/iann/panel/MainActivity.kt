package com.iann.panel

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val requestOverlay = 2041

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(0xFF100B1D.toInt())
        }
        val title = TextView(this).apply {
            text = "IANN FLOATING PANEL"
            textSize = 23f
            setTextColor(0xFFB99AFF.toInt())
            gravity = Gravity.CENTER
        }
        val info = TextView(this).apply {
            text = "Panel catatan belajar yang bisa melayang di atas aplikasi lain. Kamu perlu mengizinkan 'Tampil di atas aplikasi lain' terlebih dahulu."
            textSize = 15f
            setTextColor(0xFFECE6FA.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 22, 0, 24)
        }
        val start = Button(this).apply {
            text = "AKTIFKAN PANEL MELAYANG"
            setOnClickListener { enablePanel() }
        }
        val stop = Button(this).apply {
            text = "MATIKAN PANEL"
            setOnClickListener { stopService(Intent(this@MainActivity, FloatingPanelService::class.java)) }
        }
        root.addView(title)
        root.addView(info)
        root.addView(start)
        root.addView(stop)
        setContentView(root)
    }

    private fun enablePanel() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            startActivityForResult(intent, requestOverlay)
        } else {
            startPanelService()
        }
    }

    @Deprecated("Legacy callback is used for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestOverlay && Settings.canDrawOverlays(this)) startPanelService()
    }

    private fun startPanelService() {
        val intent = Intent(this, FloatingPanelService::class.java)
        startForegroundService(intent)
        finish()
    }
}
