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
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import org.json.JSONObject
import java.math.BigInteger
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {

    private lateinit var mainRoot: ScrollView
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var bar: ProgressBar
    private lateinit var btn: Button
    private lateinit var loginBtn: Button
    private var inLogin = false
    private var resText = ""

    private val UA = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
    private val prefs by lazy { getSharedPreferences("st", Context.MODE_PRIVATE) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mainRoot = ScrollView(this).apply {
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
        mainRoot.addView(col, ViewGroup.LayoutParams(-1, -2))

        col.addView(TextView(this).apply {
            text = "IG Video İndirici"; textSize = 30f; setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        })
        col.addView(TextView(this).apply {
            text = "Videoyu en yüksek kalitede kaydet"; textSize = 14f
            setTextColor(0xCCFFFFFF.toInt()); gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(28))
        })

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, 24)
            setPadding(dp(20), dp(20), dp(20), dp(20))
            elevation = dp(8).toFloat()
        }

        loginBtn = Button(this).apply {
            isAllCaps = false; setTextColor(0xFF833AB4.toInt()); textSize = 14f
            background = rounded(0xFFF3E9FA.toInt(), 14)
            setOnClickListener { showLogin() }
        }
        card.addView(loginBtn, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(12) })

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
        setContentView(mainRoot)
        updateLoginBtn()

        if (intent?.action == "android.intent.action.SEND") {
            intent.getStringExtra("android.intent.extra.TEXT")?.let { input.setText(it) }
        }
    }

    private fun updateLoginBtn() {
        loginBtn.text = if (prefs.getString("cookie", null) != null)
            "Instagram bağlı ✓ (yeniden giriş için dokun)" else "Instagram hesabını bağla"
    }

    // ---------- Instagram girişi (uygulama içi) ----------
    private fun showLogin() {
        inLogin = true
        val lay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE)
        }
        val web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.userAgentString = UA
            webViewClient = WebViewClient()
            loadUrl("https://www.instagram.com/accounts/login/")
        }
        lay.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        val save = Button(this).apply {
            text = "Giriş yaptım, kaydet"; isAllCaps = false; setTextColor(Color.WHITE)
            background = rounded(0xFF833AB4.toInt(), 0)
            setOnClickListener {
                val ck = CookieManager.getInstance().getCookie("https://www.instagram.com") ?: ""
                if (ck.contains("sessionid=")) {
                    prefs.edit().putString("cookie", ck).apply()
                    CookieManager.getInstance().flush()
                    closeLogin()
                    status.text = "Instagram hesabı bağlandı. Şimdi linki yapıştırıp indirebilirsin."
                } else {
                    Toast.makeText(this@MainActivity, "Henüz giriş yapılmamış görünüyor.", Toast.LENGTH_LONG).show()
                }
            }
        }
        lay.addView(save, LinearLayout.LayoutParams(-1, dp(56)))
        setContentView(lay)
    }

    private fun closeLogin() {
        inLogin = false
        setContentView(mainRoot)
        updateLoginBtn()
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (inLogin) closeLogin() else super.onBackPressed()
    }

    // ---------- İndirme ----------
    private fun ui(block: () -> Unit) = runOnUiThread(block)

    private fun startDownload() {
        val raw = input.text.toString().trim()
        val link = extractLink(raw) ?: raw
        if (!link.contains("instagram.com")) {
            status.text = "Geçerli bir Instagram bağlantısı gir."; return
        }
        btn.isEnabled = false; bar.progress = 0; bar.visibility = ProgressBar.VISIBLE
        status.text = "Video aranıyor..."
        resText = ""
        Thread {
            try {
                val cookie = prefs.getString("cookie", null)
                val code = shortcode(link)
                var url: String? = null
                var err: String? = null
                if (cookie != null && code != null) {
                    try { url = apiVideoUrl(code, cookie) } catch (e: Exception) { err = e.message }
                }
                if (url == null) url = findVideoUrl(link)
                if (url == null) throw Exception(
                    err ?: if (cookie == null)
                        "Önce yukarıdaki \"Instagram hesabını bağla\" düğmesiyle giriş yapmalısın."
                    else "Video bulunamadı."
                )
                ui { status.text = "İndiriliyor... $resText" }
                save(url)
                ui { status.text = "Bitti! $resText\nGaleri > Movies > ST Studio klasöründe." }
            } catch (e: Exception) {
                ui { status.text = "Hata: ${e.message}" }
            } finally {
                ui { btn.isEnabled = true }
            }
        }.start()
    }

    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", UA)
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

    private fun mediaId(code: String): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
        var id = BigInteger.ZERO
        for (ch in code) {
            id = id.multiply(BigInteger.valueOf(64)).add(BigInteger.valueOf(alphabet.indexOf(ch).toLong()))
        }
        return id.toString()
    }

    private fun bestVideo(item: JSONObject): String? {
        val vv = item.optJSONArray("video_versions")
        if (vv != null && vv.length() > 0) {
            var best: JSONObject? = null
            var bestArea = -1L
            for (i in 0 until vv.length()) {
                val o = vv.getJSONObject(i)
                val a = o.optLong("width") * o.optLong("height")
                if (a > bestArea) { bestArea = a; best = o }
            }
            best?.let {
                resText = "(${it.optInt("width")}x${it.optInt("height")})"
                return it.optString("url")
            }
        }
        val car = item.optJSONArray("carousel_media")
        if (car != null) {
            for (i in 0 until car.length()) bestVideo(car.getJSONObject(i))?.let { return it }
        }
        return null
    }

    private fun apiVideoUrl(code: String, cookie: String): String? {
        val csrf = Regex("csrftoken=([^;]+)").find(cookie)?.groupValues?.get(1) ?: ""
        val c = open("https://www.instagram.com/api/v1/media/${mediaId(code)}/info/")
        c.setRequestProperty("Cookie", cookie)
        c.setRequestProperty("X-IG-App-ID", "936619743392459")
        c.setRequestProperty("X-CSRFToken", csrf)
        c.setRequestProperty("X-Requested-With", "XMLHttpRequest")
        c.setRequestProperty("Referer", "https://www.instagram.com/")
        c.setRequestProperty("Accept", "*/*")
        val code2 = c.responseCode
        if (code2 == 401 || code2 == 403) {
            throw Exception("Instagram oturumu geçersiz veya engellendi ($code2). Hesabı yeniden bağla.")
        }
        if (code2 != 200) throw Exception("Instagram yanıtı: $code2")
        val json = JSONObject(c.inputStream.bufferedReader().readText())
        val items = json.optJSONArray("items") ?: return null
        if (items.length() == 0) return null
        return bestVideo(items.getJSONObject(0))
    }

    // Girişsiz yedek yöntem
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
