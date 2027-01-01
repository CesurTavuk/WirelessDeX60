package com.cesurtavuk.wirelessdex60

import android.app.Activity
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val bg = Color.rgb(8, 12, 22)
    private val panel = Color.rgb(17, 25, 41)
    private val white = Color.rgb(244, 247, 252)
    private val muted = Color.rgb(145, 160, 183)
    private val mint = Color.rgb(91, 226, 207)
    private val blue = Color.rgb(105, 151, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }
        val scroll = ScrollView(this)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(28))
        }
        scroll.addView(page)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(label("WIRELESS DE X", mint, 11))
        brand.addView(TextView(this).apply {
            text = "60"
            textSize = 28f
            setTextColor(white)
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
        })
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(pill("BETA  •  0.2", blue))
        page.addView(header)
        page.addView(space(18))

        page.addView(TextView(this).apply {
            text = "Büyük ekrana\nözgürce geç."
            textSize = 31f
            setTextColor(white)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setLineSpacing(dp(1).toFloat(), 1f)
        })
        page.addView(space(7))
        page.addView(body("Telefonunu TV ekranında daha geniş bir çalışma alanına dönüştür.", 14))
        page.addView(space(20))

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(24, 67, 78), Color.rgb(24, 39, 68), Color.rgb(28, 31, 55))
            ).apply { cornerRadius = dp(24).toFloat() }
        }
        val heroHead = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        heroHead.addView(label("EKRAN BAĞLANTISI", Color.rgb(185, 242, 232), 10), LinearLayout.LayoutParams(0, -2, 1f))
        heroHead.addView(pill("●  HAZIR", mint))
        hero.addView(heroHead)
        hero.addView(space(18))
        hero.addView(TextView(this).apply {
            text = "Henüz TV bağlı değil"
            textSize = 20f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
        })
        hero.addView(space(6))
        hero.addView(body("TV'de Wireless Display / Miracast ekranını aç. Ardından telefonunun kablosuz ekran listesinden TV'ni seç.", 13))
        hero.addView(space(18))
        hero.addView(actionButton("TV'YE BAĞLAN  ↗", mint, Color.rgb(7, 23, 28)) { openCastSettings() })
        page.addView(hero)
        page.addView(space(16))

        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        stats.addView(statCard("GÖRÜNTÜ", "HD hedef", "TV'ye bağlı"), LinearLayout.LayoutParams(0, -2, 1f))
        stats.addView(View(this), LinearLayout.LayoutParams(dp(10), 1))
        stats.addView(statCard("AKICILIK", "60 FPS", "Cihaza bağlı"), LinearLayout.LayoutParams(0, -2, 1f))
        page.addView(stats)
        page.addView(space(24))

        sectionTitle(page, "MASAÜSTÜ", "Çalışma alanı")
        val desktop = card()
        val desktopHead = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        desktopHead.addView(label("WD  /  DESKTOP", mint, 10), LinearLayout.LayoutParams(0, -2, 1f))
        desktopHead.addView(label("ÖNİZLEME", muted, 9))
        desktop.addView(desktopHead)
        desktop.addView(space(14))
        val mock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(10))
            background = rounded(Color.rgb(10, 17, 29), 15)
        }
        val mockBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        mockBar.addView(label("◉  WIRELESS DESK", white, 9), LinearLayout.LayoutParams(0, -2, 1f))
        mockBar.addView(label("•••", muted, 12))
        mock.addView(mockBar)
        mock.addView(space(12))
        val tiles = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tiles.addView(windowTile("▦", "Dosyalar", blue), LinearLayout.LayoutParams(0, dp(88), 1f))
        tiles.addView(View(this), LinearLayout.LayoutParams(dp(8), 1))
        tiles.addView(windowTile("⌘", "Uygulamalar", mint), LinearLayout.LayoutParams(0, dp(88), 1f))
        tiles.addView(View(this), LinearLayout.LayoutParams(dp(8), 1))
        tiles.addView(windowTile("⚙", "Ayarlar", Color.rgb(255, 190, 112)), LinearLayout.LayoutParams(0, dp(88), 1f))
        mock.addView(tiles)
        mock.addView(space(10))
        mock.addView(TextView(this).apply {
            text = "●     ▦     ◉     ⚙     ━━━━━━━━━"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(muted)
        })
        desktop.addView(mock)
        desktop.addView(space(10))
        desktop.addView(body("Bu alan masaüstü tasarım önizlemesidir. Gerçek çoklu pencere desteği Android sürümüne ve üreticiye bağlıdır.", 11))
        page.addView(desktop)
        page.addView(space(24))

        sectionTitle(page, "KUMANDA", "Telefon kontrol paneli")
        val control = card()
        control.addView(TextView(this).apply {
            text = "Dokunmatik yüzey"
            textSize = 16f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
        })
        control.addView(space(5))
        control.addView(body("Miracast bağlantısı sırasında TV'deki masaüstünü kontrol etme hedefi. Android, üçüncü parti uygulamalara her cihazda sistem genelindeki fare ve klavye olaylarını başka ekrana yönlendirme izni vermez.", 12))
        control.addView(space(14))
        control.addView(TextView(this).apply {
            text = "Dokunmatik alan\n\nKaydırma ve tıklama alanı"
            gravity = Gravity.CENTER
            textSize = 13f
            setTextColor(muted)
            background = rounded(Color.rgb(10, 17, 30), 16)
            setPadding(dp(12), dp(22), dp(12), dp(22))
        }, LinearLayout.LayoutParams(-1, dp(112)))
        page.addView(control)
        page.addView(space(18))
        page.addView(actionButton("HIZLI PANEL'E EKLE", Color.rgb(23, 34, 54), white) { addQuickTile() })
        page.addView(space(16))
        page.addView(TextView(this).apply {
            text = "ANDROID 14+   •   WIRELESS DE X 60\nBağlantı ve performans cihaza göre değişebilir."
            textSize = 10f
            gravity = Gravity.CENTER
            setTextColor(muted)
            setLineSpacing(dp(3).toFloat(), 1f)
        })
        setContentView(root)
    }

    private fun sectionTitle(parent: LinearLayout, eyebrow: String, title: String) {
        parent.addView(label(eyebrow, mint, 10))
        parent.addView(TextView(this).apply {
            text = title
            textSize = 20f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, dp(12))
        })
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = rounded(panel, 20)
    }

    private fun statCard(title: String, value: String, note: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(14), dp(10), dp(14))
        background = rounded(panel, 17)
        addView(label(title, muted, 9))
        addView(TextView(this@MainActivity).apply {
            text = value; textSize = 18f; setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(7), 0, dp(3))
        })
        addView(label(note, muted, 10))
    }

    private fun windowTile(symbol: String, title: String, color: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        background = rounded(Color.rgb(25, 37, 57), 11)
        addView(TextView(this@MainActivity).apply {
            text = symbol; textSize = 22f; setTextColor(color); gravity = Gravity.CENTER
        })
        addView(TextView(this@MainActivity).apply {
            text = title; textSize = 9f; setTextColor(white); gravity = Gravity.CENTER
        })
    }

    private fun pill(value: String, color: Int) = TextView(this).apply {
        text = value; textSize = 9f; typeface = Typeface.DEFAULT_BOLD
        setTextColor(color); gravity = Gravity.CENTER
        setPadding(dp(10), dp(7), dp(10), dp(7))
        background = GradientDrawable().apply {
            setColor(Color.argb(30, Color.red(color), Color.green(color), Color.blue(color)))
            cornerRadius = dp(30).toFloat()
            setStroke(dp(1), Color.argb(80, Color.red(color), Color.green(color), Color.blue(color)))
        }
    }

    private fun label(value: String, color: Int, size: Int) = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(color); typeface = Typeface.DEFAULT_BOLD
    }

    private fun body(value: String, size: Int) = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(muted)
        setLineSpacing(dp(3).toFloat(), 1f)
    }

    private fun actionButton(title: String, color: Int, textColor: Int, click: () -> Unit) = Button(this).apply {
        text = title; setTextColor(textColor); textSize = 12f
        typeface = Typeface.DEFAULT_BOLD; isAllCaps = false
        background = rounded(color, 14); setPadding(dp(12), dp(7), dp(12), dp(7))
        stateListAnimator = null; setOnClickListener { click() }
        minHeight = dp(48)
        layoutParams = LinearLayout.LayoutParams(-1, dp(52))
    }

    private fun openCastSettings() {
        for (intent in listOf(Intent(Settings.ACTION_CAST_SETTINGS), Intent(Settings.ACTION_WIRELESS_SETTINGS))) {
            try { startActivity(intent); return } catch (_: Exception) { }
        }
        Toast.makeText(this, "Kablosuz ekran ayarını Ayarlar bölümünden aç.", Toast.LENGTH_LONG).show()
    }

    private fun addQuickTile() {
        if (Build.VERSION.SDK_INT >= 33) {
            val manager = getSystemService(StatusBarManager::class.java)
            manager.requestAddTileService(
                ComponentName(this, WirelessDexTileService::class.java),
                "Wireless DeX 60",
                Icon.createWithResource(this, R.drawable.ic_wd60),
                mainExecutor
            ) { result ->
                val message = when (result) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Hızlı panel kısayolu eklendi."
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "Kısayol zaten ekli."
                    else -> "İsteği tamamlandı. Hızlı paneli kontrol et."
                }
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        } else Toast.makeText(this, "Hızlı panel kısayolu için Android 13+ gerekir.", Toast.LENGTH_LONG).show()
    }

    private fun space(height: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(height)) }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
