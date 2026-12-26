package com.inventory.scannerkeyboard

import android.content.Context

/** Cài đặt dùng chung giữa màn hình cài đặt (MainActivity) và bàn phím (Service). */
class Prefs(context: Context) {
    companion object {
        const val NAME = "scanner_prefs"
        const val DEFAULT_KEY_ROW_DP = 54
        const val DEFAULT_SCAN_ACTION = "com.inventory.scannerkeyboard.SCAN"
        const val DEFAULT_SCAN_EXTRA = "com.symbol.datawedge.data_string"   // khóa dữ liệu mặc định của DataWedge (Zebra)
    }

    private val sp = context.applicationContext
        .getSharedPreferences(NAME, Context.MODE_PRIVATE)

    private fun getI(k: String, d: Int) = sp.getInt(k, d)
    /** Chiều cao của bảng [kind] (0 Scan, 1 Bàn phím, 2 Clipboard) chưa từng được lưu (cài mới / khôi phục mặc định). */
    fun heightUnset(kind: Int): Boolean = !sp.contains(when (kind) { 0 -> "camHeight"; 1 -> "keyRowDp"; else -> "clipHeightDp" })

    /** Xóa chiều cao hàng phím đã lưu để quay về mặc định (1250px tổng). */
    fun resetKeyRow() { sp.edit().remove("keyRowDp").apply() }

    private fun putI(k: String, v: Int) = sp.edit().putInt(k, v).apply()
    private fun getB(k: String, d: Boolean) = sp.getBoolean(k, d)
    private fun putB(k: String, v: Boolean) = sp.edit().putBoolean(k, v).apply()

    /** Chống quét trùng: cùng mã chỉ nhận lại sau khi vắng mặt lâu hơn giá trị này (ms). */
    var debounceMs: Int get() = getI("debounce", 800); set(v) = putI("debounce", v)

    /** Độ nhạy: thời gian chờ SAU khi rung xong rồi mới quét mã tiếp (ms). */
    var scanDelayMs: Int get() = getI("scanDelay", 200); set(v) = putI("scanDelay", v)

    /** Độ dài nhịp rung khi quét thành công (ms). */
    var vibrateMs: Int get() = getI("vibrateMs", 80); set(v) = putI("vibrateMs", v)

    /** Độ trễ giữa lúc chèn mã và lúc gửi Enter (ms). */
    var enterDelayMs: Int get() = getI("enterDelay", 40); set(v) = putI("enterDelay", v)

    var sendEnter: Boolean get() = getB("sendEnter", true); set(v) = putB("sendEnter", v)

    // ----- Cách gửi mã quét vào ứng dụng bên dưới -----
    /** 0 = phím như súng scan (keyboard wedge), 1 = Intent / Broadcast (kiểu DataWedge), 2 = văn bản chèn một lần (chế độ cũ). */
    var scanOutput: Int get() = getI("scanOutput", 0).coerceIn(0, 2); set(v) = putI("scanOutput", v)
    /** Phím kết thúc mã khi bật "Tự động gửi Enter": 0 = Enter, 1 = Tab (tắt công tắc = không gửi phím nào). */
    var scanEndKey: Int get() = getI("scanEndKey", 0).coerceIn(0, 1); set(v) = putI("scanEndKey", v)
    var scanIntentAction: String
        get() = (sp.getString("scanIntentAction", "") ?: "").ifBlank { DEFAULT_SCAN_ACTION }
        set(v) { sp.edit().putString("scanIntentAction", v).apply() }
    var scanIntentExtra: String
        get() = (sp.getString("scanIntentExtra", "") ?: "").ifBlank { DEFAULT_SCAN_EXTRA }
        set(v) { sp.edit().putString("scanIntentExtra", v).apply() }
    var scanIntentPkg: String
        get() = sp.getString("scanIntentPkg", "") ?: ""
        set(v) { sp.edit().putString("scanIntentPkg", v).apply() }
    var beep: Boolean get() = getB("beep", true); set(v) = putB("beep", v)
    var vibrate: Boolean get() = getB("vibrate", true); set(v) = putB("vibrate", v)
    var autoStart: Boolean get() = getB("autoStart", true); set(v) = putB("autoStart", v)

    /** Các loại mã được phép quét (bit theo [ScanFormats.ALL]); mặc định QR, Code 128 và Aztec. */
    var scanFormats: Int
        get() = getI("scanFormats", ScanFormats.DEFAULT_MASK).and(ScanFormats.ALL_MASK).let { if (it == 0) ScanFormats.ALL_MASK else it }
        set(v) = putI("scanFormats", v.and(ScanFormats.ALL_MASK).let { if (it == 0) ScanFormats.ALL_MASK else it })

    var keepScreenOn: Boolean get() = getB("keepOn", true); set(v) = putB("keepOn", v)
    var dimScreen: Boolean get() = getB("dim", false); set(v) = putB("dim", v)
    var dimPercent: Int get() = getI("dimPercent", 50); set(v) = putI("dimPercent", v)

    /** Khóa chiều cao: mỗi bảng một khóa riêng. Khóa thì thanh kéo / ô nhập px không đổi được chiều cao bảng đó. */
    var lockScanHeight: Boolean get() = getB("lockScanH", false); set(v) = putB("lockScanH", v)
    var lockKbHeight: Boolean get() = getB("lockKbH", false); set(v) = putB("lockKbH", v)
    var lockClipHeight: Boolean get() = getB("lockClipH", false); set(v) = putB("lockClipH", v)
    var suggestOn: Boolean get() = getB("suggestOn", true); set(v) = putB("suggestOn", v)           // thanh gợi ý văn bản
    var clipChip: Boolean get() = getB("clipChip", true); set(v) = putB("clipChip", v)               // hiện nội dung vừa sao chép trên thanh gợi ý
    /** Emoji dùng gần đây (mới nhất đứng đầu), cách nhau bằng dấu cách. */
    var emojiRecent: List<String>
        get() = (sp.getString("emojiRecent", "") ?: "").split(' ').filter { it.isNotEmpty() }
        set(v) { sp.edit().putString("emojiRecent", v.joinToString(" ")).apply() }
    var suggestReset: Int get() = getI("suggestReset", 0); set(v) = putI("suggestReset", v)         // tăng lên mỗi lần xóa dữ liệu đã học

    /** Thu gọn / mở rộng hai mục trong Cài đặt: "Loại mã được quét" và "Âm thanh gõ phím". */
    var collapseFormats: Boolean get() = getB("colFormats", false); set(v) = putB("colFormats", v)
    var collapseSound: Boolean get() = getB("colSound", false); set(v) = putB("colSound", v)

    /** Chiều cao khung camera (dp). */
    var cameraHeightDp: Int get() = getI("camHeight", 214); set(v) = putI("camHeight", v)

    /** Tự tắt camera nếu quá số giây này không quét được mã nào (0 = không bao giờ). */
    var idleOffSec: Int get() = getI("idleOff", 0); set(v) = putI("idleOff", v)

    /** Chiều cao mỗi hàng phím của bàn phím gõ (dp). Kéo thanh trên cùng ở chế độ GÕ PHÍM để đổi. */
    var keyRowDp: Int get() = getI("keyRowDp", DEFAULT_KEY_ROW_DP); set(v) = putI("keyRowDp", v)

    /** Âm thanh khi gõ phím. */
    var keySound: Boolean get() = getB("keySound", true); set(v) = putB("keySound", v)
    var keySoundType: Int get() = getI("keySoundType", 3); set(v) = putI("keySoundType", v)
    var keySoundVolume: Int get() = getI("keySoundVol", 30); set(v) = putI("keySoundVol", v)

    /** Rung nhẹ khi chạm / gõ phím (Haptic Feedback) và cường độ rung 1..100. */
    var keyHaptic: Boolean get() = getB("keyHaptic", true); set(v) = putB("keyHaptic", v)
    var keyHapticStrength: Int get() = getI("keyHapticStrength", 40); set(v) = putI("keyHapticStrength", v)

    /** Chiều cao vùng danh sách Clipboard (dp). Kéo thanh trên cùng ở bảng Clipboard để đổi. */
    var clipHeightDp: Int get() = getI("clipHeightDp", 225); set(v) = putI("clipHeightDp", v)

    /** Bố cục các nút ở hàng dưới của bảng Scan (JSON, xem ScanLayout). Rỗng = mặc định. */
    var scanLayoutJson: String get() = sp.getString("scanLayout", "") ?: ""; set(v) { sp.edit().putString("scanLayout", v).apply() }

    /** Tùy chọn cho nhà phát triển: đã mở khóa chưa (nhấn 5 lần vào logo SPX ở màn hình cài đặt). */
    var devUnlocked: Boolean get() = getB("devUnlocked", false); set(v) = putB("devUnlocked", v)

    /** Kiểu chữ và hiệu ứng của dòng "Created by" (JSON, xem CreditView). Rỗng = mặc định. */
    var creditJson: String
        get() = sp.getString("credit", "") ?: ""
        // commit() (ghi đồng bộ): nội dung đã tùy chỉnh phải xuống bộ nhớ ngay, không mất nếu tiến trình bị hệ thống dừng ngay sau đó.
        set(v) { sp.edit().putString("credit", v).commit() }
}
