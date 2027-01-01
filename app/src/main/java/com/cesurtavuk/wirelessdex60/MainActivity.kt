package com.cesurtavuk.wirelessdex60

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.*
import android.graphics.Color
import android.view.Gravity

class MainActivity : Activity() {
    private lateinit var address: EditText
    private lateinit var status: TextView
    private val requestCapture = 71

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
        root.addView(text("Telefon ekranını RX alıcısına aktar", 14f, 0xFFB4C2D8.toInt()))
        address = EditText(this).apply {
            hint = "Alıcı IP adresi (ör. 192.168.1.20)"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(0xFF8B9AB3.toInt())
        }
        root.addView(address, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 28 })
        val start = Button(this).apply {
            text = "EKRAN PAYLAŞIMINI BAŞLAT"
            setOnClickListener {
                if (address.text.toString().trim().isEmpty()) {
                    address.error = "Önce alıcı IP adresini gir"
                    return@setOnClickListener
                }
                val manager = getSystemService(MediaProjectionManager::class.java)
                startActivityForResult(manager.createScreenCaptureIntent(), requestCapture)
            }
        }
        root.addView(start, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 16 })
        root.addView(text("Wi-Fi veya USB üzerinden IP bağlantısı gerekir. USB-C kablo tek başına görüntü girişi değildir.", 12f, 0xFFFFC36B.toInt()),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = 22 })
        status = text("Hazır • Alıcı uygulamasında sunucuyu başlat", 13f, 0xFF70E0C0.toInt())
        root.addView(status, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 16 })
        setContentView(root)
    }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != requestCapture || resultCode != RESULT_OK || data == null) return
        val service = Intent(this, ScreenStreamService::class.java).apply {
            putExtra("resultCode", resultCode)
            putExtra("projectionData", data)
            putExtra("host", address.text.toString().trim())
        }
        startForegroundService(service)
        status.text = "Ekran aktarımı başlatılıyor…"
    }
}
