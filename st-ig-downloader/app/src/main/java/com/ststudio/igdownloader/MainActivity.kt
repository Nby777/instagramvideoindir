package com.ststudio.igdownloader

import android.app.Activity
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {

    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var bar: ProgressBar
    private lateinit var btn: Button

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = ScrollView(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF833AB4.toInt(), 0xFFFD1D1D.toInt(), 0xFFFCB045.toInt())
            )
            isFillViewport = true
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(56), dp(24), dp(24))
        }
        root.addView(col, ViewGroup.LayoutParams(-1, -2))

        col.addView(TextView(this).apply {
            text = "IG Video İndirici"; textSize = 30f; setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        })
        col.addView(TextView(this).apply {
            text = "Videoyu yüklendiği kalitede kaydet"; textSize = 14f
            setTextColor(0xCCFFFFFF.toInt()); gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(28))
        })

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, 24)
            setPadding(dp(20), dp(20), dp(20), dp(20))
            elevation = dp(8).toFloat()
        }
        input = EditText(this).apply {
            hint = "Instagram video bağlantısı"; inputType = InputType.TYPE_TEXT_VARIATION_URI
            background = rounded(0xFFF2F2F7.toInt(), 14)
            setPadding(dp(14), dp(14), dp(14), dp(14)); textSize = 15f
            setSingleLine(true)
        }
        card.addView(input, LinearLayout.LayoutParams(-1, -2))

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val paste = Button(this).apply {
            text = "Panodan yapıştır"; isAllCaps = false; setTextColor(0xFF833AB4.toInt())
            background = rounded(0xFFF3E9FA.toInt(), 14)
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val t = cm.primaryClip?.getItemAt(0)?.text?.toString()
                if (!t.isNullOrBlank()) input.setText(t)
            }
        }
        val clear = Button(this).apply {
            text = "Panoyu temizle"; isAllCaps = false; setTextColor(0xFFD32F2F.toInt())
            background = rounded(0xFFFDECEA.toInt(), 14)
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.clearPrimaryClip()
                input.setText("")
                status.text = "Pano ve bağlantı alanı temizlendi."
            }
        }
        row.addView(paste, LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(6) })
        row.addView(clear, LinearLayout.LayoutParams(0, dp(48), 1f).apply { leftMargin = dp(6) })
        card.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })

        btn = Button(this).apply {
            text = "İndir"; isAllCaps = false; textSize = 17f; setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xFF833AB4.toInt(), 0xFFFD1D1D.toInt())
            ).apply { cornerRadius = dp(14).toFloat() }
            setOnClickListener { startDownload() }
        }
        card.addView(btn, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(12) })

        bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; visibility = ProgressBar.GONE
        }
        card.addView(bar, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })

        status = TextView(this).apply {
            textSize = 14f; setTextColor(0xFF444444.toInt()); setPadding(0, dp(10), 0, 0)
        }
        card.addView(status)
        col.addView(card, LinearLayout.LayoutParams(-1, -2))

        col.addView(TextView(this).apply {
            text = "Geliştirici: ST Studio"; textSize = 13f
            setTextColor(0xCCFFFFFF.toInt()); gravity = Gravity.CENTER
            setPadding(0, dp(32), 0, 0)
        })
        setContentView(root)

        if (intent?.action == "android.intent.action.SEND") {
            intent.getStringExtra("android.intent.extra.TEXT")?.let { input.setText(it) }
        }
    }

    private fun ui(block: () -> Unit) = runOnUiThread(block)

    private fun startDownload() {
        val raw = input.text.toString().trim()
        val link = extractLink(raw) ?: raw
        if (!link.contains("instagram.com")) {
            status.text = "Geçerli bir Instagram bağlantısı gir."; return
        }
        btn.isEnabled = false; bar.progress = 0; bar.visibility = ProgressBar.VISIBLE
        status.text = "Video aranıyor..."
        Thread {
            try {
                val videoUrl = findVideoUrl(link)
                    ?: throw Exception("Video bulunamadı. Gönderi herkese açık olmalı; Instagram bazı gönderiler için giriş istiyor olabilir.")
                ui { status.text = "İndiriliyor..." }
                save(videoUrl)
                ui { status.text = "Bitti! Galeri > Movies > ST Studio klasöründe." }
            } catch (e: Exception) {
                ui { status.text = "Hata: ${e.message}" }
            } finally {
                ui { btn.isEnabled = true }
            }
        }.start()
    }

    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty(
            "User-Agent",
            "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
        )
        c.setRequestProperty("Accept-Language", "en-US,en;q=0.9")
        c.connectTimeout = 15000; c.readTimeout = 30000
        c.instanceFollowRedirects = true
        return c
    }

    private fun unescape(s: String) = s
        .replace("\\\\u0026", "&").replace("\\u0026", "&")
        .replace("\\\\/", "/").replace("\\/", "/").replace("&amp;", "&")

    private fun extractLink(text: String): String? =
        Regex("https?://\\S*instagram\\.com/\\S+").find(text)?.value

    private fun shortcode(link: String): String? =
        Regex("instagram\\.com/(?:[\\w.]+/)?(?:reel|reels|p|tv)/([A-Za-z0-9_-]+)")
            .find(link)?.groupValues?.get(1)

    private fun fetch(url: String): String? = try {
        val c = open(url)
        if (c.responseCode != 200) null else c.inputStream.bufferedReader().readText()
    } catch (e: Exception) { null }

    private fun parseVideo(html: String): String? {
        Regex("video_url\\\\*\"\\s*:\\s*\\\\*\"(https:.+?)\\\\*\"").find(html)
            ?.let { return unescape(it.groupValues[1]) }
        Regex("property=\"og:video(?::secure_url)?\"\\s+content=\"([^\"]+)\"").find(html)
            ?.let { return unescape(it.groupValues[1]) }
        Regex("<video[^>]+src=\"([^\"]+)\"").find(html)
            ?.let { return unescape(it.groupValues[1]) }
        return null
    }

    private fun findVideoUrl(link: String): String? {
        val code = shortcode(link)
        val urls = mutableListOf<String>()
        if (code != null) {
            urls += "https://www.instagram.com/p/$code/embed/captioned/"
            urls += "https://www.instagram.com/reel/$code/embed/"
        }
        urls += link
        for (u in urls) {
            fetch(u)?.let { parseVideo(it) }?.let { return it }
        }
        return null
    }

    private fun save(videoUrl: String) {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "ST_${System.currentTimeMillis()}.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/ST Studio")
        }
        val uri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw Exception("Dosya oluşturulamadı.")
        val c = open(videoUrl)
        val total = c.contentLength.toLong()
        c.inputStream.use { ins ->
            contentResolver.openOutputStream(uri)!!.use { out ->
                val buf = ByteArray(32 * 1024)
                var done = 0L
                while (true) {
                    val n = ins.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n); done += n
                    if (total > 0) ui { bar.progress = (done * 100 / total).toInt() }
                }
            }
        }
        ui { bar.progress = 100 }
    }
}
