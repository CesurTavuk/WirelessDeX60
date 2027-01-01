package com.cesurtavuk.wirelessdex60

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.*
import android.graphics.Color
import android.view.Gravity
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner

class MainActivity : Activity() {
    private lateinit var address: EditText
    private lateinit var status: TextView
    private lateinit var quality: Spinner
    private val requestCapture = 71
    private val handler = Handler(Looper.getMainLooper())
    private val statusPoll = object : Runnable {
        override fun run() {
            if (::status.isInitialized) {
                val prefs = getSharedPreferences("rx_stream", MODE_PRIVATE)
                val message = prefs.getString("status", null)
                if (!message.isNullOrBlank()) status.text = message
            }
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 28, 28, 28)
            setBackgroundColor(Color.rgb(9, 15, 29))
        }
        fun text(value: String, size: Float, color: Int = Color.WHITE) =
            TextView(this).apply { text = value; textSize = size; setTextColor(color) }
        root.addView(text("RX • SCREEN SENDER", 25f))
        root.addView(text("Redmi telefonundan tabletine ekran aktarımı", 14f, 0xFFB4C2D8.toInt()))

        val adbTitle = text("ADB HAZIRLIĞI", 17f)
        root.addView(adbTitle, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 26 })
        root.addView(text("USB veya Kablosuz hata ayıklama ayarlarını açabilirsin. Görüntü aktarımı aynı Wi-Fi ağı üzerinden yapılır.", 13f, 0xFFB4C2D8.toInt()))
        val settings = Button(this).apply {
            text = "GELİŞTİRİCİ SEÇENEKLERİNİ AÇ"
            setOnClickListener {
                try { startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
                catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
            }
        }
        root.addView(settings, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 })

        quality = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("1080p • 60 FPS", "720p • 60 FPS"))
            setSelection(0)
        }
        root.addView(quality, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14 })

        address = EditText(this).apply {
            hint = "Tablet IP adresi (ör. 192.168.68.100)"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(0xFF8B9AB3.toInt())
            setText(getPreferences(MODE_PRIVATE).getString("tablet_ip", ""))
        }
        root.addView(address, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 18 })
        val start = Button(this).apply {
            text = "EKRAN PAYLAŞIMINI BAŞLAT"
            setOnClickListener {
                val host = address.text.toString().trim()
                if (host.isEmpty()) {
                    address.error = "Önce tabletin IP adresini gir"
                    return@setOnClickListener
                }
                getPreferences(MODE_PRIVATE).edit().putString("tablet_ip", host).apply()
                getSharedPreferences("rx_stream", MODE_PRIVATE).edit()
                    .putString("status", "İzin bekleniyor…").apply()
                val manager = getSystemService(MediaProjectionManager::class.java)
                startActivityForResult(manager.createScreenCaptureIntent(), requestCapture)
            }
        }
        root.addView(start, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12 })
        root.addView(text("Tablet RX uygulamasında 'Dinleniyor' yazmalı. Telefon ve tablet aynı Wi-Fi ağında olmalı.", 12f, 0xFFFFC36B.toInt()),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 })
        status = text("Hazır • Önce tablette RX alıcısını başlat", 13f, 0xFF70E0C0.toInt())
        root.addView(status, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14 })
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(statusPoll)
        handler.post(statusPoll)
    }

    override fun onPause() {
        handler.removeCallbacks(statusPoll)
        super.onPause()
    }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != requestCapture) return
        if (resultCode != RESULT_OK || data == null) {
            getSharedPreferences("rx_stream", MODE_PRIVATE).edit()
                .putString("status", "Ekran yakalama izni verilmedi. Tekrar dene.").apply()
            return
        }
        val service = Intent(this, ScreenStreamService::class.java).apply {
            putExtra("resultCode", resultCode)
            putExtra("projectionData", data)
            putExtra("host", address.text.toString().trim())
            putExtra("width", if (quality.selectedItemPosition == 0) 1920 else 1280)
            putExtra("height", if (quality.selectedItemPosition == 0) 1080 else 720)
            putExtra("fps", 60)
        }
        startForegroundService(service)
        status.text = "Bağlanıyor: ${address.text.toString().trim()}:5000"
    }
}
