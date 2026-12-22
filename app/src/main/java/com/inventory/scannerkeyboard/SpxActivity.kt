package com.inventory.scannerkeyboard

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.io.File

/**
 * Scan-Qr-SPX: màn hình RIÊNG BIỆT (như một ứng dụng toàn màn hình), tách hẳn khỏi bàn phím.
 * Nút SPX trên bàn phím chỉ là đường dẫn mở màn hình này.
 *
 *  - Chạy nguyên web app SPX Express (assets/spx) trong WebView, offline, camera / localStorage / âm thanh đầy đủ.
 *  - Là một cửa sổ thật nên ô nhập trong trang dùng bàn phím hệ thống như bình thường (kể cả bàn phím này, có Telex).
 *  - "Xong & xuất Excel" mở bảng chọn vị trí lưu file của Android (ACTION_CREATE_DOCUMENT); chia sẻ dùng bảng chia sẻ Android.
 *  - Chọn file DATA (Excel / CSV) bằng bộ chọn file của Android.
 *  - Màu sắc giữ nguyên như trang gốc; chỉ font chữ đồng bộ theo giao diện bảng "Bàn phím" (tắt được trong Cài đặt của trang).
 */
class SpxActivity : Activity() {

    companion object {
        const val HOST = "appassets.androidplatform.net"
        const val URL = "https://$HOST/assets/spx/index.html"
        const val FONT_URL = "https://$HOST/assets/fonts/Montserrat.ttf"
        private const val REQ_OPEN = 4417
        private const val REQ_SAVE = 4418
        private const val REQ_CAM = 4419
    }

    private val main = Handler(Looper.getMainLooper())
    private lateinit var web: WebView
    private var fileCb: ValueCallback<Array<Uri>>? = null
    private var camReq: PermissionRequest? = null
    private var saveBytes: ByteArray? = null
    private var saveName = ""

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFFEE4E2C.toInt()   // màu cam SPX, khớp đầu trang

        web = WebView(this)
        web.setBackgroundColor(Color.WHITE)
        web.overScrollMode = android.view.View.OVER_SCROLL_NEVER
        setContentView(web)

        web.settings.apply {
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
        }

        val loader = WebViewAssetLoader.Builder()
            .setDomain(HOST)
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (request.url.host == HOST) return false
                try { startActivity(Intent(Intent.ACTION_VIEW, request.url)) } catch (_: Throwable) { toast("Không mở được liên kết.") }
                return true
            }

            override fun onPageFinished(view: WebView, url: String?) {
                view.evaluateJavascript("window.SPXN&&SPXN.setTheme(${fontJson()})", null)
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread {
                    if (!request.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)) { request.deny(); return@runOnUiThread }
                    if (checkSelfPermission(android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
                    } else {
                        camReq?.deny()
                        camReq = request
                        requestPermissions(arrayOf(android.Manifest.permission.CAMERA), REQ_CAM)
                    }
                }
            }

            override fun onShowFileChooser(webView: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                fileCb?.onReceiveValue(null)
                fileCb = callback
                val types: Array<String> = params.acceptTypes ?: emptyArray()
                val mimes = types.flatMap { it.split(',') }.map { it.trim() }.filter { it.contains('/') }.toTypedArray()
                val open = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    if (mimes.isNotEmpty()) putExtra(Intent.EXTRA_MIME_TYPES, mimes)
                }
                try {
                    startActivityForResult(open, REQ_OPEN)
                } catch (_: Throwable) {
                    fileCb = null
                    callback.onReceiveValue(null)
                    toast("Không mở được bộ chọn file.")
                }
                return true
            }

            override fun onJsAlert(view: WebView, url: String?, message: String?, result: JsResult): Boolean {
                AlertDialog.Builder(this@SpxActivity).setMessage(message ?: "")
                    .setPositiveButton("OK") { _, _ -> result.confirm() }
                    .setOnCancelListener { result.cancel() }.show()
                return true
            }

            override fun onJsConfirm(view: WebView, url: String?, message: String?, result: JsResult): Boolean {
                AlertDialog.Builder(this@SpxActivity).setMessage(message ?: "")
                    .setPositiveButton("OK") { _, _ -> result.confirm() }
                    .setNegativeButton("Hủy") { _, _ -> result.cancel() }
                    .setOnCancelListener { result.cancel() }.show()
                return true
            }
        }

        web.addJavascriptInterface(Bridge(), "SpxNative")
        web.loadUrl(URL)
    }

    // ------------------------------------------------------------------------------------------------------------ vòng đời

    override fun onResume() {
        super.onResume()
        web.onResume()
    }

    override fun onPause() {
        web.evaluateJavascript("window.SPXN&&SPXN.leave()", null)   // nhả camera của trang
        web.onPause()
        super.onPause()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Nút Back: đóng lớp phủ đang mở của trang (quét, cài đặt, bảng xuất...) trước, hết lớp phủ mới thoát
        web.evaluateJavascript("(window.SPXN&&SPXN.back)?SPXN.back():false") { r ->
            if (r != "true") closeToKeyboard()
        }
    }

    override fun onDestroy() {
        fileCb?.onReceiveValue(null); fileCb = null
        camReq?.deny(); camReq = null
        (web.parent as? android.view.ViewGroup)?.removeView(web)
        web.stopLoading()
        web.destroy()
        super.onDestroy()
    }

    // ------------------------------------------------------------------------------------------------------------ thu về bàn phím

    private var closing = false

    /** Thu bảng SPX về bàn phím: hoạt ảnh co lại xuống đáy màn hình, rồi hiện lại bàn phím cho ứng dụng bên dưới. */
    private fun closeToKeyboard() {
        if (closing) return
        closing = true
        web.evaluateJavascript("window.SPXN&&SPXN.leave()", null)
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.spx_hold, R.anim.spx_close)
        ScannerKeyboardService.reshow()
    }

    // ------------------------------------------------------------------------------------------------------------ kết quả từ Android

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQ_OPEN -> {
                val cb = fileCb
                fileCb = null
                val src = data?.data
                if (resultCode != RESULT_OK || src == null) { cb?.onReceiveValue(null); return }
                val out: Uri? = try {
                    val dir = File(cacheDir, "spx_in").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
                    var name = "spx_data"
                    contentResolver.query(src, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) c.getString(0)?.let { name = it }
                    }
                    val f = File(dir, safeName(name, "spx_data"))
                    contentResolver.openInputStream(src)?.use { ins -> f.outputStream().use { ins.copyTo(it) } }
                        ?: throw IllegalStateException("không đọc được file")
                    Uri.fromFile(f)
                } catch (t: Throwable) {
                    toast("Không đọc được file: ${t.message ?: "lỗi"}")
                    null
                }
                cb?.onReceiveValue(if (out != null) arrayOf(out) else null)
            }
            REQ_SAVE -> {
                val bytes = saveBytes
                saveBytes = null
                val uri = data?.data
                if (resultCode != RESULT_OK || uri == null || bytes == null) { toast("Đã hủy lưu file."); return }
                try {
                    contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: throw IllegalStateException("không ghi được file")
                    toast("Đã lưu file: $saveName")
                } catch (t: Throwable) {
                    toast("Không lưu được file: ${t.message ?: "lỗi"}")
                }
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_CAM) return
        val r = camReq
        camReq = null
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            r?.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
        } else {
            r?.deny()
            toast("Chưa có quyền Camera, không quét được bằng camera.")
        }
    }

    // ------------------------------------------------------------------------------------------------------------ cầu nối JS (luồng nền của WebView)

    private inner class Bridge {
        /** Nút "Thu về bàn phím" trên đầu trang. */
        @JavascriptInterface
        fun closeToKeyboard() {
            main.post { this@SpxActivity.closeToKeyboard() }
        }

        @JavascriptInterface
        fun copyText(text: String?): Boolean {
            if (text == null) return false
            main.post {
                try {
                    (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("SPX", text))
                } catch (_: Throwable) { }
            }
            return true
        }

        /** mode = "save": mở bảng chọn vị trí lưu của Android; mode = "share": mở bảng chia sẻ của Android. */
        @JavascriptInterface
        fun saveFile(name: String?, mime: String?, base64: String?, mode: String?) {
            try {
                val bytes = Base64.decode(base64 ?: "", Base64.DEFAULT)
                val safe = safeName(name ?: "spx.xlsx", "spx.xlsx")
                val type = if (mime.isNullOrBlank()) "application/octet-stream" else mime
                if (mode == "share") shareBytes(safe, type, bytes) else askWhereToSave(safe, type, bytes)
            } catch (t: Throwable) {
                toast("Không lưu được file: ${t.message ?: "lỗi"}")
            }
        }
    }

    private fun askWhereToSave(name: String, mime: String, bytes: ByteArray) {
        runOnUiThread {
            saveBytes = bytes
            saveName = name
            val i = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = mime
                putExtra(Intent.EXTRA_TITLE, name)
            }
            try {
                startActivityForResult(i, REQ_SAVE)
            } catch (_: Throwable) {
                saveBytes = null
                toast("Không mở được bảng chọn vị trí lưu.")
            }
        }
    }

    private fun shareBytes(name: String, mime: String, bytes: ByteArray) {
        val dir = File(cacheDir, "export").apply { mkdirs() }
        val f = File(dir, name)
        f.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(this, "$packageName.clipfiles", f)
        runOnUiThread {
            try {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(send, "Chia sẻ file").apply {
                    clipData = ClipData.newRawUri("", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(chooser)
            } catch (_: Throwable) { toast("Không mở được bảng chia sẻ.") }
        }
    }

    // ------------------------------------------------------------------------------------------------------------ tiện ích

    private fun safeName(name: String, fallback: String): String =
        name.replace(Regex("[^A-Za-z0-9._ \\-]"), "_").take(80).ifBlank { fallback }

    private fun toast(msg: String) {
        main.post { Toast.makeText(this, msg, Toast.LENGTH_LONG).show() }
    }

    /** Chỉ font chữ (màu sắc giữ nguyên như trang gốc): lấy từ giao diện bảng "Bàn phím". */
    private fun fontJson(): String {
        val st = try { ThemeStore.parseOrDefault(ThemeStore.raw(this)).current()?.kb } catch (_: Throwable) { null } ?: PanelStyle()
        val hasFont = try { assets.list("fonts")?.contains("Montserrat.ttf") == true } catch (_: Throwable) { false }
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
            put("fontCss", fontCss)
            if (hasFont) put("fontUrl", FONT_URL)
        }.toString()
    }
}
