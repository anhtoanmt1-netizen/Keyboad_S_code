package com.inventory.scannerkeyboard

import android.annotation.SuppressLint
import android.Manifest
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
import android.graphics.Outline
import android.util.Size
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.os.SystemClock
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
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
 *  - Quét mã: dùng đúng bộ quét của bàn phím (CameraX + ML Kit, cùng lựa chọn loại mã trong Cài đặt) nên đọc được cả QR lẫn mã vạch;
 *    khung hình camera gốc đặt chồng lên vùng quét của trang, mã đọc được gửi vào trang để xử lý như trước (quét liên tục, Ward chung...).
 */
class SpxActivity : Activity(), LifecycleOwner {

    companion object {
        const val HOST = "appassets.androidplatform.net"
        const val URL = "https://$HOST/assets/spx/index.html"
        const val FONT_URL = "https://$HOST/assets/fonts/Montserrat.ttf"
        private const val REQ_OPEN = 4417
        private const val REQ_SAVE = 4418
        private const val REQ_CAM = 4419
        private const val REQ_SCAN = 4420
    }

    private val main = Handler(Looper.getMainLooper())
    private lateinit var web: WebView
    private lateinit var rootBox: FrameLayout

    // ----- Quét bằng camera gốc (giống phần Quét của bàn phím) -----
    private val registry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = registry
    private val prefs by lazy { Prefs(this) }
    private var scanBox: FrameLayout? = null
    private var previewView: PreviewView? = null
    private var overlay: ScanOverlayView? = null
    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var scanOn = false
    private var scanBinding = false
    private var busyUntil = 0L
    private val lastSeen = HashMap<String, Long>()
    private var pendingRect: FloatArray? = null
    private val analyzerExec: ExecutorService = Executors.newSingleThreadExecutor()
    private val analyzer = BarcodeAnalyzer({ !scanOn || SystemClock.elapsedRealtime() < busyUntil }, { code -> onNativeCode(code) }, { prefs.scanFormats })
    private var fileCb: ValueCallback<Array<Uri>>? = null
    private var camReq: PermissionRequest? = null
    private var saveBytes: ByteArray? = null
    private var saveName = ""

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        registry.currentState = Lifecycle.State.CREATED
        window.statusBarColor = 0xFFEE4E2C.toInt()   // màu cam SPX, khớp đầu trang

        web = WebView(this)
        web.setBackgroundColor(Color.WHITE)
        web.overScrollMode = android.view.View.OVER_SCROLL_NEVER
        rootBox = FrameLayout(this)
        rootBox.addView(web, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(rootBox)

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
        stopNativeScan()                                            // nhả camera gốc
        web.evaluateJavascript("window.SPXN&&SPXN.leave()", null)   // và đóng khung quét của trang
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
        stopNativeScan()
        analyzerExec.shutdown()
        try { analyzer.close() } catch (_: Throwable) { }
        registry.currentState = Lifecycle.State.DESTROYED
        (web.parent as? android.view.ViewGroup)?.removeView(web)
        web.stopLoading()
        web.destroy()
        super.onDestroy()
    }

    // ------------------------------------------------------------------------------------------------------------ quét bằng camera gốc

    private fun ensureScanViews(): FrameLayout {
        scanBox?.let { return it }
        val d = resources.displayMetrics.density
        val box = FrameLayout(this)
        box.setBackgroundColor(Color.BLACK)
        box.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) { outline.setRoundRect(0, 0, view.width, view.height, 14f * d) }
        }
        box.clipToOutline = true
        // COMPATIBLE (TextureView) để khung camera xếp chồng đúng thứ tự lên trên WebView
        val pv = PreviewView(this).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE; scaleType = PreviewView.ScaleType.FILL_CENTER; isClickable = false; isFocusable = false }
        val ov = ScanOverlayView(this).apply { isClickable = false; isFocusable = false }
        box.addView(pv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        box.addView(ov, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        box.isClickable = false
        box.isFocusable = false
        box.visibility = View.GONE
        rootBox.addView(box, FrameLayout.LayoutParams(1, 1))
        scanBox = box; previewView = pv; overlay = ov
        return box
    }

    private fun placeScanBox(x: Float, y: Float, w: Float, h: Float) {
        val box = scanBox ?: return
        val d = resources.displayMetrics.density
        val lp = box.layoutParams as FrameLayout.LayoutParams
        lp.gravity = android.view.Gravity.TOP or android.view.Gravity.START
        lp.leftMargin = (x * d).toInt(); lp.topMargin = (y * d).toInt()
        lp.width = (w * d).toInt().coerceAtLeast(1); lp.height = (h * d).toInt().coerceAtLeast(1)
        box.layoutParams = lp
    }

    private fun beginNativeScan(x: Float, y: Float, w: Float, h: Float) {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            pendingRect = floatArrayOf(x, y, w, h)
            requestPermissions(arrayOf(Manifest.permission.CAMERA), REQ_SCAN)
            return
        }
        val box = ensureScanViews()
        placeScanBox(x, y, w, h)
        box.visibility = View.VISIBLE
        scanOn = true
        busyUntil = 0L
        lastSeen.clear()
        bindScanCamera()
    }

    private fun bindScanCamera() {
        val pv = previewView ?: return
        if (scanBinding) return
        scanBinding = true
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            try {
                if (!scanOn) return@addListener
                val p = future.get()
                provider = p
                p.unbindAll()
                // Cùng cấu hình với bàn phím: Preview và phân tích chung độ phân giải 1280x720
                val selector = ResolutionSelector.Builder().setResolutionStrategy(
                    ResolutionStrategy(Size(1280, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)
                ).build()
                val preview = Preview.Builder().setResolutionSelector(selector).build()
                preview.setSurfaceProvider(pv.surfaceProvider)
                val analysis = ImageAnalysis.Builder()
                    .setResolutionSelector(selector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(analyzerExec, analyzer)
                registry.currentState = Lifecycle.State.RESUMED
                val cam = p.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                camera = cam
                overlay?.active = true
                val torch = cam.cameraInfo.hasFlashUnit()
                val maxZoom = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 1f
                web.evaluateJavascript("window.SPXN&&SPXN.setCaps($torch,$maxZoom)", null)
            } catch (e: Exception) {
                toast("Không mở được camera: ${e.message ?: "lỗi không xác định"}")
                stopNativeScan()
                web.evaluateJavascript("window.SPXN&&SPXN.scanFailed()", null)
            } finally {
                scanBinding = false
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun stopNativeScan() {
        scanOn = false
        pendingRect = null
        try { camera?.cameraControl?.enableTorch(false) } catch (_: Throwable) { }
        try { provider?.unbindAll() } catch (_: Throwable) { }
        camera = null
        overlay?.active = false
        scanBox?.visibility = View.GONE
        if (registry.currentState != Lifecycle.State.DESTROYED) registry.currentState = Lifecycle.State.CREATED
    }

    private fun focusNativeAt(cx: Float, cy: Float) {
        val cam = camera ?: return
        val pv = previewView ?: return
        val box = scanBox ?: return
        try {
            val d = resources.displayMetrics.density
            val lp = box.layoutParams as FrameLayout.LayoutParams
            val lx = (cx * d - lp.leftMargin).coerceIn(0f, pv.width.toFloat())
            val ly = (cy * d - lp.topMargin).coerceIn(0f, pv.height.toFloat())
            val point = pv.meteringPointFactory.createPoint(lx, ly)
            cam.cameraControl.startFocusAndMetering(FocusMeteringAction.Builder(point).build())
        } catch (_: Throwable) { }
    }

    /** Nhận được mã từ ML Kit (luồng chính): rung theo cài đặt của bàn phím, báo cho trang xử lý như trước. */
    private fun onNativeCode(code: String) {
        if (!scanOn) return
        val now = SystemClock.elapsedRealtime()
        val last = lastSeen[code]
        if (last != null) lastSeen[code] = now
        if (last != null && now - last < prefs.debounceMs) return      // cùng một mã vẫn còn trong khung: chống trùng giống bàn phím
        if (lastSeen.size > 200) lastSeen.entries.removeAll { now - it.value > 10_000 }
        lastSeen[code] = now
        busyUntil = now + 250                                          // nhịp nghỉ ngắn giữa hai mã khác nhau
        overlay?.flashSuccess()
        if (prefs.vibrate) Haptics.pulse(this, prefs.vibrateMs.coerceIn(0, 2000).toLong())
        web.evaluateJavascript("window.SPXN&&SPXN.onNativeScan(${JSONObject.quote(code)})", null)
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
        if (requestCode == REQ_SCAN) {
            val rect = pendingRect
            pendingRect = null
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED && rect != null) {
                beginNativeScan(rect[0], rect[1], rect[2], rect[3])
            } else {
                toast("Chưa có quyền Camera, không quét được bằng camera.")
                web.evaluateJavascript("window.SPXN&&SPXN.scanFailed()", null)
            }
            return
        }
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
        @JavascriptInterface fun hasNativeScan(): Boolean = true

        /** Đặt khung camera gốc chồng lên vùng quét của trang (toạ độ theo px CSS của trang) và bắt đầu quét. */
        @JavascriptInterface
        fun startScan(x: Float, y: Float, w: Float, h: Float) { main.post { beginNativeScan(x, y, w, h) } }

        @JavascriptInterface
        fun moveScan(x: Float, y: Float, w: Float, h: Float) { main.post { placeScanBox(x, y, w, h) } }

        @JavascriptInterface
        fun stopScan() { main.post { stopNativeScan() } }

        @JavascriptInterface
        fun setTorch(on: Boolean) { main.post { try { camera?.cameraControl?.enableTorch(on) } catch (_: Throwable) { } } }

        @JavascriptInterface
        fun setZoom(z: Float) { main.post { try { camera?.cameraControl?.setZoomRatio(z) } catch (_: Throwable) { } } }

        /** Chạm vào khung quét để lấy nét lại (toạ độ theo px CSS của trang). */
        @JavascriptInterface
        fun focusAt(cx: Float, cy: Float) { main.post { focusNativeAt(cx, cy) } }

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
