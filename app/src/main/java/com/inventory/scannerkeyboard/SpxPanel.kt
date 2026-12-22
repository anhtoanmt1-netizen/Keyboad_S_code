package com.inventory.scannerkeyboard

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Base64
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.io.File

/**
 * Bảng "Scan-Qr-SPX": nhúng nguyên web app SPX Express (assets/spx) vào bàn phím bằng WebView.
 *
 *  - Web app tải từ assets qua https://appassets.androidplatform.net (có thể dùng camera, localStorage, âm thanh, hoạt động offline).
 *  - Bàn phím chính là bộ gõ nên ô nhập của trang không tự mở bàn phím hệ thống: trang báo [Callbacks.onInputActive],
 *    service hiện hàng phím gõ bên dưới WebView rồi gửi từng phím vào trang bằng [insert] / [backspace] / [enter] / [moveCaret].
 *  - Màu sắc và font lấy từ giao diện bảng "Bàn phím" ([pushTheme]).
 *  - Không dùng chung gì với phần quét mã gốc (CameraX / ML Kit): hai tính năng độc lập, đổi qua lại bằng nút SPX ở hàng trên.
 */
class SpxPanel(private val svc: InputMethodService, private val cb: Callbacks) {

    interface Callbacks {
        /** Trang có (hoặc không còn) ô nhập đang chọn: service hiện / ẩn hàng phím gõ. Luôn gọi trên luồng chính. */
        fun onInputActive(active: Boolean)
    }

    companion object {
        const val HOST = "appassets.androidplatform.net"
        const val URL = "https://$HOST/assets/spx/index.html"
        const val FONT_URL = "https://$HOST/assets/fonts/Montserrat.ttf"

        private fun opaque(c: Int) = c or (0xFF shl 24)
        private fun css(c: Int) = String.format("#%06X", c and 0xFFFFFF)
        private fun rgb(c: Int) = "${(c shr 16) and 255},${(c shr 8) and 255},${c and 255}"
        private fun lum(c: Int): Float = (0.299f * ((c shr 16) and 255) + 0.587f * ((c shr 8) and 255) + 0.114f * (c and 255)) / 255f
        private fun mix(a: Int, b: Int, t: Float): Int {
            fun ch(s: Int) = ((((a shr s) and 255) * (1f - t)) + (((b shr s) and 255) * t)).toInt().coerceIn(0, 255)
            return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }
    }

    private val main = Handler(Looper.getMainLooper())

    /** View chứa WebView; service gắn vào panelSpx. */
    val view = FrameLayout(svc)

    private var web: WebView? = null
    private var loaded = false
    private var pendingTheme: String? = null

    var inputActive = false
        private set

    // ------------------------------------------------------------------------------------------------------------ vòng đời

    fun attachTo(host: ViewGroup) {
        (view.parent as? ViewGroup)?.removeView(view)
        host.addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    /** Bảng SPX được mở. */
    fun onShown(style: PanelStyle) {
        val w = ensureWeb()
        pushTheme(style)
        w.onResume()
        w.resumeTimers()
        // WebView nằm trong cửa sổ bàn phím (không bao giờ có "focus cửa sổ" thật): báo cho Chromium biết để trang hoạt động như đang được chạm
        w.onWindowFocusChanged(true)
        w.requestFocus()
    }

    /** Rời bảng SPX hoặc ẩn bàn phím: tắt camera của trang, thu bàn phím, tạm dừng WebView. */
    fun onHidden() {
        val w = web ?: return
        w.evaluateJavascript("window.SPXN&&SPXN.leave()", null)
        setInputActive(false)
        w.onPause()
    }

    fun release() {
        SpxFilePickerActivity.cancelPending()
        web?.let {
            (it.parent as? ViewGroup)?.removeView(it)
            it.stopLoading()
            it.destroy()
        }
        web = null
        loaded = false
        (view.parent as? ViewGroup)?.removeView(view)
    }

    // ------------------------------------------------------------------------------------------------------------ gửi phím vào trang

    fun insert(text: String) = js("SPXN.key(${JSONObject.quote(text)})")
    fun backspace() = js("SPXN.backspace()")
    fun enter() = js("SPXN.enter()")
    fun moveCaret(dir: Int) = js("SPXN.move($dir)")
    fun relayout() = js("SPXN.relayout()")
    fun closeInput() = js("SPXN.closeInput()")

    private fun js(code: String) {
        web?.evaluateJavascript("window.SPXN&&$code", null)
    }

    // ------------------------------------------------------------------------------------------------------------ giao diện

    /** Đồng bộ màu sắc và font từ giao diện bảng "Bàn phím" sang trang. */
    fun pushTheme(st: PanelStyle) {
        val json = buildTheme(st).toString()
        pendingTheme = json
        if (loaded) pushPending()
        web?.setBackgroundColor(opaque(st.bgColor1))
    }

    private fun pushPending() {
        val j = pendingTheme ?: return
        web?.evaluateJavascript("window.SPXN&&SPXN.setTheme($j)", null)
    }

    private fun buildTheme(st: PanelStyle): JSONObject {
        val bg = opaque(st.bgColor1)
        val card = opaque(st.keyColor)
        val text = opaque(st.textColor)
        val brand = opaque(st.accentColor)
        val dark = lum(bg) < 0.5f
        val muted = mix(text, bg, 0.45f)
        val line = mix(card, text, 0.20f)
        val input = if (dark) mix(bg, card, 0.40f) else mix(card, text, 0.06f)
        val navy = if (dark) mix(card, bg, 0.40f) else text
        val hasFont = try { svc.assets.list("fonts")?.contains("Montserrat.ttf") == true } catch (_: Throwable) { false }
        val fontCss = when (st.fontFamily) {
            0 -> if (hasFont) "\"SpxKb\",\"Montserrat\",system-ui,sans-serif" else "system-ui,sans-serif"
            1 -> "sans-serif"
            2 -> "serif"
            3 -> "monospace"
            4 -> "\"sans-serif-condensed\",sans-serif"
            5 -> "casual,\"Comic Sans MS\",cursive"
            else -> "cursive"
        }
        return JSONObject().apply {
            put("dark", dark)
            put("bg", css(bg)); put("card", css(card)); put("cardRgb", rgb(card))
            put("text", css(text)); put("muted", css(muted)); put("line", css(line)); put("input", css(input))
            put("brand", css(brand)); put("brandRgb", rgb(brand))
            put("brand2", css(mix(brand, 0xFFFFFFFF.toInt(), 0.22f)))
            put("brand3", css(mix(brand, 0xFF000000.toInt(), 0.25f)))
            put("navy", css(navy)); put("navyRgb", rgb(navy))
            put("t1", "linear-gradient(135deg,${css(mix(card, brand, 0.10f))},${css(card)})")
            put("t2b", css(mix(card, brand, 0.30f)))
            put("radius", (st.cornerDp * 2 + 7).coerceIn(6, 28))
            put("fontCss", fontCss)
            if (hasFont) put("fontUrl", FONT_URL)
        }
    }

    // ------------------------------------------------------------------------------------------------------------ WebView

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    private fun ensureWeb(): WebView {
        web?.let { return it }
        val w = WebView(svc)
        w.layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        w.overScrollMode = View.OVER_SCROLL_NEVER
        w.isFocusable = true
        w.isFocusableInTouchMode = true
        w.isLongClickable = false
        w.setOnLongClickListener { true }   // tắt menu chọn chữ hệ thống (không dùng được trong cửa sổ bàn phím)

        w.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            textZoom = 100
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            cacheMode = WebSettings.LOAD_DEFAULT
        }

        val loader = WebViewAssetLoader.Builder()
            .setDomain(HOST)
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(svc))
            .build()

        w.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (request.url.host == HOST) return false
                openExternal(request.url)   // liên kết ngoài (vd: hồ sơ Seatalk) mở bằng ứng dụng khác, không điều hướng trong bàn phím
                return true
            }

            override fun onPageFinished(view: WebView, url: String?) {
                loaded = true
                pushPending()
            }
        }

        w.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                main.post {
                    val granted = svc.checkSelfPermission(android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    val res = request.resources.filter { it == PermissionRequest.RESOURCE_VIDEO_CAPTURE }
                    if (granted && res.isNotEmpty()) request.grant(res.toTypedArray())
                    else {
                        request.deny()
                        if (!granted) toast("Chưa có quyền Camera. Mở ứng dụng Keyboard Scan - SPX để cấp quyền.")
                    }
                }
            }

            override fun onShowFileChooser(webView: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                SpxFilePickerActivity.cancelPending()
                SpxFilePickerActivity.pending = callback
                try {
                    val types: Array<String> = params.acceptTypes ?: emptyArray()
                    val i = Intent(svc, SpxFilePickerActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        .putExtra(SpxFilePickerActivity.EXTRA_TYPES, types)
                    svc.startActivity(i)
                } catch (_: Throwable) {
                    SpxFilePickerActivity.cancelPending()
                    toast("Không mở được bộ chọn file.")
                }
                return true
            }
        }

        w.addJavascriptInterface(Bridge(), "SpxNative")
        view.addView(w)
        web = w
        w.loadUrl(URL)
        return w
    }

    private fun openExternal(uri: Uri) {
        try {
            svc.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) { toast("Không mở được liên kết.") }
    }

    private fun toast(msg: String) {
        main.post { Toast.makeText(svc, msg, Toast.LENGTH_LONG).show() }
    }

    private fun setInputActive(a: Boolean) {
        if (inputActive == a) return
        inputActive = a
        cb.onInputActive(a)
    }

    // ------------------------------------------------------------------------------------------------------------ cầu nối JS (chạy trên luồng nền của WebView)

    private inner class Bridge {
        @JavascriptInterface
        fun onInput(active: Boolean, @Suppress("UNUSED_PARAMETER") type: String?) {
            main.post { setInputActive(active) }
        }

        @JavascriptInterface
        fun copyText(text: String?): Boolean {
            if (text == null) return false
            main.post {
                try {
                    val cm = svc.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("SPX", text))
                } catch (_: Throwable) { }
            }
            return true
        }

        @JavascriptInterface
        fun readClipboard(): String {
            return try {
                val cm = svc.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(svc)?.toString() ?: ""
            } catch (_: Throwable) { "" }
        }

        /** mode = "share": mở bảng chia sẻ của Android; mode = "save": lưu vào thư mục Tải xuống. */
        @JavascriptInterface
        fun saveFile(name: String?, mime: String?, base64: String?, mode: String?) {
            try {
                val bytes = Base64.decode(base64 ?: "", Base64.DEFAULT)
                val safe = (name ?: "spx.xlsx").replace(Regex("[^A-Za-z0-9._ \\-]"), "_").take(80).ifBlank { "spx.xlsx" }
                val type = if (mime.isNullOrBlank()) "application/octet-stream" else mime
                if (mode == "share") shareBytes(safe, type, bytes) else saveBytes(safe, type, bytes)
            } catch (t: Throwable) {
                toast("Không lưu được file: ${t.message ?: "lỗi"}")
            }
        }
    }

    private fun shareBytes(name: String, mime: String, bytes: ByteArray) {
        val dir = File(svc.cacheDir, "export").apply { mkdirs() }
        val f = File(dir, name)
        f.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(svc, svc.packageName + ".clipfiles", f)
        main.post {
            try {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(send, "Chia sẻ file").apply {
                    clipData = ClipData.newRawUri("", uri)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                svc.startActivity(chooser)
            } catch (_: Throwable) { toast("Không mở được bảng chia sẻ.") }
        }
    }

    private fun saveBytes(name: String, mime: String, bytes: ByteArray) {
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = svc.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("không tạo được file")
            svc.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: throw IllegalStateException("không ghi được file")
            toast("Đã lưu vào Tải xuống: $name")
        } else {
            val dir = svc.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: svc.cacheDir
            dir.mkdirs()
            File(dir, name).writeBytes(bytes)
            toast("Đã lưu: ${File(dir, name).absolutePath}")
        }
    }
}
