package com.cesurtavuk.wirelessdex60

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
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
        root.addView(text("Redmi telefonundan tabletine ekran aktarımı", 14f, 0xFFB4C2D8.toInt()))

        val adbTitle = text("ADB HAZIRLIĞI", 17f)
        root.addView(adbTitle, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 26 })
        root.addView(text("USB hata ayıklama veya Kablosuz hata ayıklama ayarlarını aç. Eşleştirme/izin işlemini Android sistem ekranında tamamla.", 13f, 0xFFB4C2D8.toInt()))
        val settings = Button(this).apply {
            text = "GELİŞTİRİCİ SEÇENEKLERİNİ AÇ"
            setOnClickListener {
                try { startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
                catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
            }
        }
        root.addView(settings, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 })

        address = EditText(this).apply {
            hint = "Tablet IP adresi (ör. 192.168.1.20)"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(0xFF8B9AB3.toInt())
        }
        root.addView(address, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 18 })
        val start = Button(this).apply {
            text = "EKRAN PAYLAŞIMINI BAŞLAT"
            setOnClickListener {
                if (address.text.toString().trim().isEmpty()) {
                    address.error = "Önce tabletin aktarım IP adresini gir"
                    return@setOnClickListener
                }
                val manager = getSystemService(MediaProjectionManager::class.java)
                startActivityForResult(manager.createScreenCaptureIntent(), requestCapture)
            }
        }
        root.addView(start, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12 })
        root.addView(text("Bilgi: ADB hata ayıklama cihazı eşleştirmek/yönetmek içindir. Video akışı ayrı, şifreli ağ aktarımı üzerinden kurulmalıdır. USB hata ayıklama tek başına USB kablosunu görüntü kablosuna dönüştürmez.", 12f, 0xFFFFC36B.toInt()),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 })
        status = text("Hazır • Önce tablette RX alıcısını başlat", 13f, 0xFF70E0C0.toInt())
        root.addView(status, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14 })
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
