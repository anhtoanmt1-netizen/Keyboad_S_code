package com.inventory.scannerkeyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min

/**
 * Bảng lịch: dương lịch (quốc tế, tuần bắt đầu từ Thứ Hai) kèm ngày âm lịch Việt Nam ngay dưới mỗi ngày.
 * Hiện ngày lễ chính (dương lịch và âm lịch), tuần trăng mùng 1 / rằm, ngày hôm nay. Chạm ngày để xem chi tiết (Can Chi, ngày lễ),
 * vuốt ngang để đổi tháng, nút Chèn để đưa ngày vào ô đang nhập. Mở từ nút Lịch trong thanh nhóm Công cụ.
 */
class CalendarPanel(private val ctx: Context, private val cb: Callbacks) {

    interface Callbacks {
        fun onInsert(text: String)
        fun onBack()
        fun tick()
    }

    companion object {
        private val SOLAR_HOLIDAYS = mapOf(
            "1/1" to "Tết Dương lịch", "14/2" to "Lễ Tình nhân (Valentine)", "8/3" to "Quốc tế Phụ nữ", "30/4" to "Giải phóng miền Nam",
            "1/5" to "Quốc tế Lao động", "1/6" to "Quốc tế Thiếu nhi", "2/9" to "Quốc khánh", "20/10" to "Phụ nữ Việt Nam",
            "20/11" to "Nhà giáo Việt Nam", "24/12" to "Đêm Giáng sinh", "25/12" to "Giáng sinh"
        )
        private val LUNAR_HOLIDAYS = mapOf(
            "1/1" to "Tết Nguyên Đán (mùng 1)", "2/1" to "Tết Nguyên Đán (mùng 2)", "3/1" to "Tết Nguyên Đán (mùng 3)",
            "15/1" to "Tết Nguyên Tiêu", "3/3" to "Tết Hàn Thực", "10/3" to "Giỗ Tổ Hùng Vương", "15/4" to "Lễ Phật Đản",
            "5/5" to "Tết Đoan Ngọ", "15/7" to "Lễ Vu Lan", "15/8" to "Tết Trung Thu", "9/9" to "Tết Trùng Cửu", "23/12" to "Ông Táo chầu trời"
        )
        private val WEEKDAYS = arrayOf("Chủ nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")
        private val WD_SHORT = arrayOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
    }

    private val d = ctx.resources.displayMetrics.density
    private fun dp(v: Int) = (v * d).toInt()
    private var style = PanelStyle()

    val view = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
    private val abc = TextView(ctx)
    private val prev = TextView(ctx)
    private val next = TextView(ctx)
    private val today = TextView(ctx)
    private val title = TextView(ctx)
    private val subtitle = TextView(ctx)
    private val weekdayViews = ArrayList<TextView>()
    private val info = TextView(ctx)
    private val btnSolar = TextView(ctx)
    private val btnBoth = TextView(ctx)
    private val grid = Grid(ctx)

    private var year = 0
    private var month = 0                       // 1..12
    private var sel = intArrayOf(0, 0, 0)       // ngày, tháng, năm đang chọn
    private var lunars: Array<LunarCalendar.Lunar?> = arrayOfNulls(32)
    private var isHoliday = BooleanArray(32)
    private var firstOffset = 0
    private var daysInMonth = 30

    init {
        val nav = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        fun btn(t: TextView, text: String, w: Int, size: Float = 16f) {
            t.text = text; t.textSize = size; t.gravity = Gravity.CENTER; t.includeFontPadding = false
        }
        btn(abc, "ABC", 0, 14f); btn(prev, "◀", 0); btn(next, "▶", 0); btn(today, "Hôm nay", 0, 13f)
        abc.setOnClickListener { cb.tick(); cb.onBack() }
        prev.setOnClickListener { cb.tick(); shift(-1) }
        next.setOnClickListener { cb.tick(); shift(1) }
        today.setOnClickListener { cb.tick(); goToday() }
        val titleBox = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        title.apply { textSize = 16f; gravity = Gravity.CENTER; includeFontPadding = false; typeface = Typeface.DEFAULT_BOLD }
        subtitle.apply { textSize = 11f; gravity = Gravity.CENTER; includeFontPadding = false }
        titleBox.addView(title, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        titleBox.addView(subtitle, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        nav.addView(abc, LinearLayout.LayoutParams(dp(52), dp(34)).apply { setMargins(dp(6), 0, dp(4), 0) })
        nav.addView(prev, LinearLayout.LayoutParams(dp(38), dp(34)))
        nav.addView(titleBox, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        nav.addView(next, LinearLayout.LayoutParams(dp(38), dp(34)))
        nav.addView(today, LinearLayout.LayoutParams(dp(70), dp(34)).apply { setMargins(dp(4), 0, dp(6), 0) })
        view.addView(nav, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)))

        val wd = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        for (i in 0 until 7) {
            val t = TextView(ctx).apply { text = WD_SHORT[i]; textSize = 11f; gravity = Gravity.CENTER; includeFontPadding = false }
            weekdayViews.add(t)
            wd.addView(t, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        }
        view.addView(wd, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(18)))

        view.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val bottom = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        info.apply { textSize = 12f; includeFontPadding = false; setLineSpacing(0f, 1.05f); maxLines = 4 }
        btn(btnSolar, "Chèn dương", 0, 12f); btn(btnBoth, "Chèn dương + âm", 0, 12f)
        btnSolar.setOnClickListener { cb.tick(); cb.onInsert(fmtSolar()) }
        btnBoth.setOnClickListener { cb.tick(); cb.onInsert(fmtBoth()) }
        val btns = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        btns.addView(btnSolar, LinearLayout.LayoutParams(dp(112), dp(30)).apply { setMargins(0, 0, 0, dp(4)) })
        btns.addView(btnBoth, LinearLayout.LayoutParams(dp(112), dp(30)))
        bottom.addView(info, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(dp(10), 0, dp(6), 0) })
        bottom.addView(btns, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, dp(6), 0) })
        view.addView(bottom, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(70)))
    }

    fun applyStyle(st: PanelStyle) {
        style = st
        val tf = ThemeRender.typeface(ctx, st)
        val keyBg = { GradientDrawable().apply { setColor(st.keyColor); cornerRadius = st.cornerDp * d } }
        for (t in listOf(abc, prev, next, today, btnSolar, btnBoth)) { t.background = keyBg(); t.setTextColor(st.textColor); t.typeface = tf }
        btnBoth.setTextColor(st.accentColor)
        title.setTextColor(st.textColor)
        subtitle.setTextColor(dim(st.textColor, 160))
        info.setTextColor(st.textColor); info.typeface = tf
        weekdayViews.forEachIndexed { i, t -> t.setTextColor(if (i == 6) st.accentColor else dim(st.textColor, 170)); t.typeface = tf }
        grid.tf = tf
        grid.invalidate()
    }

    private fun dim(c: Int, a: Int) = Color.argb(a, Color.red(c), Color.green(c), Color.blue(c))

    /** Mở bảng: về tháng hiện tại, chọn hôm nay. */
    fun onShown() = goToday()

    private fun goToday() {
        val c = Calendar.getInstance()
        sel = intArrayOf(c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR))
        year = sel[2]; month = sel[1]
        loadMonth()
    }

    private fun shift(delta: Int) {
        var m = month + delta
        var y = year
        if (m < 1) { m = 12; y-- } else if (m > 12) { m = 1; y++ }
        year = y; month = m
        // Giữ ngày đang chọn nếu còn trong tháng mới, không thì chọn mùng 1
        val dd = sel[0].coerceAtMost(daysOf(y, m))
        sel = intArrayOf(dd, m, y)
        loadMonth()
    }

    private fun daysOf(y: Int, m: Int): Int = Calendar.getInstance().apply { clear(); set(y, m - 1, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH)

    private fun loadMonth() {
        val c = Calendar.getInstance().apply { clear(); set(year, month - 1, 1) }
        daysInMonth = c.getActualMaximum(Calendar.DAY_OF_MONTH)
        firstOffset = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7           // Thứ Hai = 0 ... Chủ nhật = 6
        lunars = arrayOfNulls(32)
        for (dd in 1..daysInMonth) lunars[dd] = LunarCalendar.solarToLunar(dd, month, year)
        isHoliday = BooleanArray(32)
        for (dd in 1..daysInMonth) isHoliday[dd] = holidaysOf(dd, month, year).isNotEmpty()
        title.text = "Tháng $month / $year"
        val mid = lunars[15]
        subtitle.text = if (mid != null) "Năm ${LunarCalendar.canChiYear(mid.year)} (âm lịch)" else ""
        grid.invalidate()
        refreshInfo()
    }

    private fun holidaysOf(dd: Int, mm: Int, yy: Int): List<String> {
        val out = ArrayList<String>()
        SOLAR_HOLIDAYS["$dd/$mm"]?.let { out.add(it) }
        val l = if (mm == month && yy == year) lunars.getOrNull(dd) else LunarCalendar.solarToLunar(dd, mm, yy)
        if (l != null && !l.leap) {
            LUNAR_HOLIDAYS["${l.day}/${l.month}"]?.let { out.add(it) }
            if (l.day == 1 && l.month != 1) out.add("Mùng 1 âm lịch")
            if (l.day == 15 && l.month != 1 && l.month != 8 && l.month != 7 && l.month != 4) out.add("Rằm")
        }
        // Giao thừa: ngày cuối tháng chạp (ngày kế tiếp là mùng 1 tháng Giêng)
        val c = Calendar.getInstance().apply { clear(); set(yy, mm - 1, dd); add(Calendar.DAY_OF_MONTH, 1) }
        val nl = LunarCalendar.solarToLunar(c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR))
        if (nl.day == 1 && nl.month == 1 && !nl.leap) out.add("Giao thừa")
        return out
    }

    private fun lunarOf(dd: Int, mm: Int, yy: Int) = if (mm == month && yy == year) lunars[dd]!! else LunarCalendar.solarToLunar(dd, mm, yy)

    private fun weekdayName(dd: Int, mm: Int, yy: Int): String {
        val c = Calendar.getInstance().apply { clear(); set(yy, mm - 1, dd) }
        return WEEKDAYS[c.get(Calendar.DAY_OF_WEEK) - 1]
    }

    private fun fmtSolar() = String.format("%02d/%02d/%04d", sel[0], sel[1], sel[2])
    private fun fmtBoth(): String {
        val l = lunarOf(sel[0], sel[1], sel[2])
        return fmtSolar() + " (" + l.day + "/" + l.month + (if (l.leap) " nhuận" else "") + " ÂL)"
    }

    private fun refreshInfo() {
        val dd = sel[0]; val mm = sel[1]; val yy = sel[2]
        val l = lunarOf(dd, mm, yy)
        val jd = LunarCalendar.jdFromDate(dd, mm, yy)
        val hol = holidaysOf(dd, mm, yy)
        val sb = StringBuilder()
        sb.append(weekdayName(dd, mm, yy)).append(", ").append(fmtSolar()).append(" (dương lịch)\n")
        sb.append("Âm lịch: ").append(l.day).append("/").append(l.month).append(if (l.leap) " nhuận" else "").append(" năm ")
            .append(LunarCalendar.canChiYear(l.year)).append("\n")
        sb.append("Ngày ").append(LunarCalendar.canChiDay(jd))
        if (hol.isNotEmpty()) sb.append(" · ").append(hol.joinToString(", "))
        info.text = sb.toString()
    }

    // ------------------------------------------------------------------------------------------------------------ lưới ngày

    private inner class Grid(c: Context) : View(c) {
        var tf: Typeface = Typeface.DEFAULT
        private val pNum = Paint(Paint.ANTI_ALIAS_FLAG)
        private val pLun = Paint(Paint.ANTI_ALIAS_FLAG)
        private val pFill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val pRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f * d }
        private val rect = RectF()
        private val detector = GestureDetector(c, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapUp(e: MotionEvent): Boolean { tap(e.x, e.y); return true }
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (e1 != null && abs(vx) > abs(vy) * 1.4f && abs(vx) > 600f) { cb.tick(); shift(if (vx < 0) 1 else -1); return true }
                return false
            }
        })

        private fun rows() = ceil((firstOffset + daysInMonth) / 7.0).toInt().coerceIn(4, 6)

        private fun tap(x: Float, y: Float) {
            val rows = rows()
            val cw = width / 7f
            val ch = height / rows.toFloat()
            val col = (x / cw).toInt().coerceIn(0, 6)
            val row = (y / ch).toInt().coerceIn(0, rows - 1)
            val day = row * 7 + col - firstOffset + 1
            if (day in 1..daysInMonth) {
                cb.tick()
                sel = intArrayOf(day, month, year)
                invalidate()
                refreshInfo()
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean = detector.onTouchEvent(event)

        override fun onDraw(c: Canvas) {
            val rows = rows()
            val cw = width / 7f
            val ch = height / rows.toFloat()
            val st = style
            val now = Calendar.getInstance()
            val isThisMonth = now.get(Calendar.YEAR) == year && now.get(Calendar.MONTH) + 1 == month
            pNum.typeface = Typeface.create(tf, Typeface.BOLD); pLun.typeface = tf
            pNum.textAlign = Paint.Align.CENTER; pLun.textAlign = Paint.Align.CENTER
            val numSize = min(ch * 0.40f, 17f * d); val lunSize = min(ch * 0.27f, 10.5f * d)
            pNum.textSize = numSize; pLun.textSize = lunSize
            for (day in 1..daysInMonth) {
                val idx = firstOffset + day - 1
                val col = idx % 7
                val row = idx / 7
                val cx = col * cw + cw / 2f
                val top = row * ch
                rect.set(col * cw + 2 * d, top + 2 * d, (col + 1) * cw - 2 * d, top + ch - 2 * d)
                val l = lunars[day]!!
                val chosen = sel[0] == day && sel[1] == month && sel[2] == year
                if (chosen) { pFill.color = dim(st.accentColor, 80); c.drawRoundRect(rect, st.cornerDp * d, st.cornerDp * d, pFill) }
                if (isThisMonth && now.get(Calendar.DAY_OF_MONTH) == day) { pRing.color = st.accentColor; c.drawRoundRect(rect, st.cornerDp * d, st.cornerDp * d, pRing) }
                val holiday = isHoliday[day]
                val sunday = col == 6
                pNum.color = if (sunday || holiday) st.accentColor else st.textColor
                c.drawText(day.toString(), cx, top + ch * 0.50f, pNum)
                val label = if (l.day == 1) "${l.day}/${l.month}${if (l.leap) "n" else ""}" else l.day.toString()
                pLun.color = if (l.day == 1 || l.day == 15) st.accentColor else dim(st.textColor, 150)
                c.drawText(label, cx, top + ch * 0.50f + lunSize + 2f * d, pLun)
                if (holiday) { pFill.color = st.accentColor; c.drawCircle(col * cw + cw - 7 * d, top + 7 * d, 2.2f * d, pFill) }
            }
        }
    }
}
