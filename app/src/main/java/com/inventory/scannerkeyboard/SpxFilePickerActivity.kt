package com.inventory.scannerkeyboard

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.webkit.ValueCallback
import android.widget.Toast
import java.io.File

/**
 * Bàn phím (InputMethodService) không thể tự mở bộ chọn file, nên khi web app SPX bấm "Chọn file Excel / CSV"
 * thì [SpxPanel] mở Activity trong suốt này: nó mở bộ chọn file của Android, chép file được chọn vào thư mục cache
 * của ứng dụng rồi trả đường dẫn về cho WebView.
 */
class SpxFilePickerActivity : Activity() {

    companion object {
        const val EXTRA_TYPES = "types"
        private const val REQ = 4417

        /** Callback đang chờ của WebView (chỉ có một lần chọn tại một thời điểm). */
        @Volatile
        var pending: ValueCallback<Array<Uri>>? = null

        fun cancelPending() {
            pending?.onReceiveValue(null)
            pending = null
        }
    }

    private var finishedWithResult = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) { finish(); return }
        val accept = intent.getStringArrayExtra(EXTRA_TYPES)?.flatMap { it.split(',') }?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
        val mimes = accept.filter { it.contains('/') }.toTypedArray()
        val open = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            if (mimes.isNotEmpty()) putExtra(Intent.EXTRA_MIME_TYPES, mimes)
        }
        try {
            startActivityForResult(open, REQ)
        } catch (_: Throwable) {
            Toast.makeText(this, "Không mở được bộ chọn file.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val cb = pending
        pending = null
        finishedWithResult = true
        if (requestCode != REQ || resultCode != RESULT_OK || data?.data == null) {
            cb?.onReceiveValue(null)
            finish()
            return
        }
        val src = data.data!!
        val out: Uri? = try {
            val dir = File(cacheDir, "spx_in").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
            var name = "spx_data"
            contentResolver.query(src, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0)?.let { name = it }
            }
            val safe = name.replace(Regex("[^A-Za-z0-9._ \\-]"), "_").take(80).ifBlank { "spx_data" }
            val f = File(dir, safe)
            contentResolver.openInputStream(src)?.use { ins -> f.outputStream().use { ins.copyTo(it) } } ?: throw IllegalStateException("không đọc được file")
            Uri.fromFile(f)
        } catch (t: Throwable) {
            Toast.makeText(this, "Không đọc được file: ${t.message ?: "lỗi"}", Toast.LENGTH_LONG).show()
            null
        }
        cb?.onReceiveValue(if (out != null) arrayOf(out) else null)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!finishedWithResult) cancelPending()
    }
}
