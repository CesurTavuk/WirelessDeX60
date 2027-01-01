package com.cesurtavuk.wirelessdex60

import android.app.Activity
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.graphics.drawable.Icon

class MainActivity : Activity() {
    private val bg = Color.rgb(10, 16, 29)
    private val panel = Color.rgb(22, 32, 51)
    private val accent = Color.rgb(53, 214, 197)
    private val muted = Color.rgb(161, 177, 199)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(24))
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        content.addView(text("WIRELESS  DE X  60", 12, accent, true))
        content.addView(text("Telefonundan büyük ekrana.", 27, Color.WHITE, true).apply {
            setPadding(0, dp(10), 0, dp(5))
        })
        content.addView(text("Masaüstü deneyimi • Miracast bağlantı yardımcısı", 13, muted, false))
        content.addView(space(22))

        val status = card()
        status.addView(text("BAĞLANTI DURUMU", 11, muted, true))
        status.addView(text("Henüz bir ekran bağlanmadı", 17, Color.WHITE, true).apply {
            setPadding(0, dp(8), 0, dp(4))
        })
        status.addView(text("TV'nde Wireless Display / Miracast ekranını aç, ardından aşağıdaki bağlantı ayarını kullan.", 13, muted, false))
        content.addView(status)
        content.addView(space(14))

        content.addView(actionButton("TV'YE BAĞLAN  ↗", accent, bg) { openCastSettings() })
        content.addView(space(10))
        content.addView(actionButton("HIZLI PANEL BUTONUNU EKLE", panel, Color.WHITE) { addQuickTile() })
        content.addView(space(22))

        content.addView(text("MASAÜSTÜ ÖNİZLEMESİ", 11, accent, true))
        val desktop = card()
        desktop.addView(text("Wireless DeX", 18, Color.WHITE, true))
        desktop.addView(text("Çalışma alanı taslağı", 12, muted, false))
        desktop.addView(space(14))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(miniWindow("Dosyalar"), LinearLayout.LayoutParams(0, dp(86), 1f))
        val gap = View(this)
        row.addView(gap, LinearLayout.LayoutParams(dp(10), 1))
        row.addView(miniWindow("Uygulamalar"), LinearLayout.LayoutParams(0, dp(86), 1f))
        desktop.addView(row)
        desktop.addView(space(10))
        desktop.addView(text("Bu bölüm şu an arayüz prototipidir; diğer uygulamaları gerçek serbest pencerelerde açma, Android'in cihaz/üretici masaüstü desteğine bağlıdır.", 12, muted, false))
        content.addView(desktop)
        content.addView(space(22))

        content.addView(text("KUMANDA", 11, accent, true))
        val remote = card()
        remote.addView(text("Telefon dokunmatik yüzey", 16, Color.WHITE, true))
        remote.addView(text("Miracast oturumu algılama ve harici ekran giriş yönlendirmesi sonraki geliştirme aşamasında. Android, normal uygulamalara her cihazda sistem klavye/fare olaylarını başka ekrana yönlendirme izni vermez.", 13, muted, false))
        content.addView(remote)
        content.addView(space(20))
        content.addView(text("Android 14+ • Sürüm 0.1.0 • HD/60 FPS hedefi (cihaza ve TV'ye bağlı)", 11, muted, false))

        setContentView(root)
    }

    private fun openCastSettings() {
        try {
            startActivity(Intent(Settings.ACTION_CAST_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(this, "Bu cihazın kablosuz ekran ayarı sistem menüsünde bulunamadı.", Toast.LENGTH_LONG).show()
        }
    }

    private fun addQuickTile() {
        if (Build.VERSION.SDK_INT >= 33) {
            val manager = getSystemService(StatusBarManager::class.java)
            manager.requestAddTileService(
                ComponentName(this, WirelessDexTileService::class.java),
                "Wireless DeX",
                Icon.createWithResource(this, R.drawable.ic_wd60),
                mainExecutor
            ) { result ->
                val message = when (result) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Hızlı panel butonu eklendi."
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "Buton zaten hızlı panelde."
                    else -> "Ekleme isteği sonuçlandı. Hızlı panelini kontrol et."
                }
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(this, "Hızlı panel butonu için Android 13+ gerekir.", Toast.LENGTH_LONG).show()
        }
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = rounded(panel, 18)
        layoutParams = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun miniWindow(label: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(8), dp(8), dp(8))
        background = rounded(Color.rgb(35, 51, 74), 12)
        addView(text("▰", 20, accent, true))
        addView(text(label, 11, Color.WHITE, true))
    }

    private fun actionButton(label: String, color: Int, textColor: Int, click: () -> Unit): Button =
        Button(this).apply {
            text = label
            setTextColor(textColor)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            background = rounded(color, 14)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener { click() }
            layoutParams = LinearLayout.LayoutParams(-1, dp(54))
        }

    private fun text(value: String, size: Int, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
