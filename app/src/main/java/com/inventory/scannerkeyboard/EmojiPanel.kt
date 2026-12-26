package com.inventory.scannerkeyboard

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.LinearLayout
import android.widget.TextView
import java.util.concurrent.Executors

/**
 * Bảng emoji đầy đủ (khoảng 1.900 emoji, 9 nhóm theo chuẩn Unicode) kèm mục "Gần đây". Mở từ nút Emoji trong thanh nhóm Công cụ.
 * Chỉ hiện những emoji máy này vẽ được (bỏ emoji quá mới so với phiên bản Android để không hiện ô vuông).
 * Chạm để chèn vào ô nhập; hàng dưới có phím ABC (về bàn phím chữ) và phím xóa (giữ để xóa liên tục).
 */
class EmojiPanel(private val ctx: Context, private val prefs: Prefs, private val cb: Callbacks) {

    interface Callbacks {
        fun onEmoji(e: String)
        fun onBackspace()
        fun onBack()
        fun tick()      // âm thanh / rung giống phím
    }

    companion object {
        /** Nhóm: khóa trong emoji.txt, biểu tượng ở thanh nhóm. "recent" là mục Gần đây. */
        private val GROUPS = listOf(
            "recent" to "🕘", "smileys_emotion" to "😀", "people_body" to "👋", "animals_nature" to "🐻", "food_drink" to "🍔",
            "activities" to "⚽", "travel_places" to "🚗", "objects" to "💡", "symbols" to "❤", "flags" to "🏳"
        )
        private val DEFAULT_RECENT = listOf("😀", "😂", "❤️", "👍", "🙏", "😊", "🎉", "😍", "😭", "🔥", "✅", "👌")
        @Volatile private var cache: Map<String, List<String>>? = null
    }

    private val d = ctx.resources.displayMetrics.density
    private fun dp(v: Int) = (v * d).toInt()
    private val main = Handler(Looper.getMainLooper())

    val view = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
    private val tabRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
    private val tabs = ArrayList<TextView>()
    private val grid = GridView(ctx)
    private val abc = TextView(ctx)
    private val del = TextView(ctx)
    private val empty = TextView(ctx)
    private var style: PanelStyle = PanelStyle()
    private var cur = 1
    private var data: Map<String, List<String>> = emptyMap()
    private var items: List<String> = emptyList()

    private val adapter = object : BaseAdapter() {
        override fun getCount() = items.size
        override fun getItem(p: Int) = items[p]
        override fun getItemId(p: Int) = p.toLong()
        override fun getView(p: Int, v: View?, parent: ViewGroup?): View {
            val t = (v as? TextView) ?: TextView(ctx).apply {
                textSize = 26f
                gravity = Gravity.CENTER
                includeFontPadding = false
                layoutParams = AbsListViewLayoutParams(dp(46))
            }
            t.text = items[p]
            return t
        }
    }

    // GridView cần AbsListView.LayoutParams; viết gọn để không phải import lẻ ở nhiều chỗ
    @Suppress("FunctionName")
    private fun AbsListViewLayoutParams(h: Int) = android.widget.AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, h)

    init {
        val groupW = 0
        GROUPS.forEachIndexed { i, g ->
            val t = TextView(ctx).apply {
                text = g.second
                textSize = 18f
                gravity = Gravity.CENTER
                includeFontPadding = false
                setOnClickListener { cb.tick(); select(i) }
            }
            tabs.add(t)
            tabRow.addView(t, LinearLayout.LayoutParams(groupW, dp(38), 1f))
        }
        view.addView(tabRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40)))

        grid.numColumns = GridView.AUTO_FIT
        grid.columnWidth = dp(44)
        grid.stretchMode = GridView.STRETCH_COLUMN_WIDTH
        grid.selector = ColorDrawable(Color.TRANSPARENT)
        grid.isVerticalScrollBarEnabled = false
        grid.overScrollMode = View.OVER_SCROLL_NEVER
        grid.adapter = adapter
        grid.setOnItemClickListener { _, _, p, _ -> pick(items[p]) }
        val body = android.widget.FrameLayout(ctx)
        body.addView(grid, android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        empty.apply { text = "Đang tải emoji…"; textSize = 13f; gravity = Gravity.CENTER }
        body.addView(empty, android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        view.addView(body, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val bottom = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        abc.apply { text = "ABC"; textSize = 15f; gravity = Gravity.CENTER; setOnClickListener { cb.tick(); cb.onBack() } }
        del.apply { text = "⌫"; textSize = 20f; gravity = Gravity.CENTER }
        bindRepeat(del)
        val sp = View(ctx)
        bottom.addView(abc, LinearLayout.LayoutParams(dp(72), dp(40)).apply { setMargins(dp(6), dp(2), 0, dp(4)) })
        bottom.addView(sp, LinearLayout.LayoutParams(0, 1, 1f))
        bottom.addView(del, LinearLayout.LayoutParams(dp(72), dp(40)).apply { setMargins(0, dp(2), dp(6), dp(4)) })
        view.addView(bottom, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    /** Giữ phím xóa: xóa một lần rồi lặp lại đều tay. */
    private fun bindRepeat(v: View) {
        val run = object : Runnable {
            override fun run() { cb.onBackspace(); main.postDelayed(this, 55) }
        }
        v.setOnTouchListener { view, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { view.isPressed = true; cb.tick(); cb.onBackspace(); main.postDelayed(run, 380) }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { view.isPressed = false; main.removeCallbacks(run) }
            }
            true
        }
    }

    /** Áp màu sắc, font, bo góc theo giao diện bảng "Bàn phím". */
    fun applyStyle(st: PanelStyle) {
        style = st
        val tf = ThemeRender.typeface(ctx, st)
        val keyBg = { GradientDrawable().apply { setColor(st.keyColor); cornerRadius = st.cornerDp * d } }
        abc.background = keyBg(); abc.setTextColor(st.textColor); abc.typeface = tf
        del.background = keyBg(); del.setTextColor(st.textColor)
        empty.setTextColor(st.textColor)
        refreshTabs()
    }

    private fun refreshTabs() {
        tabs.forEachIndexed { i, t ->
            val sel = i == cur
            t.alpha = if (sel) 1f else 0.55f
            t.background = if (sel) GradientDrawable().apply {
                setColor(Color.argb(70, Color.red(style.accentColor), Color.green(style.accentColor), Color.blue(style.accentColor)))
                cornerRadius = style.cornerDp * d
            } else null
        }
    }

    /** Mở bảng: nạp dữ liệu lần đầu (nền), mặc định vào Gần đây nếu đã dùng, ngược lại vào nhóm mặt cười. */
    fun onShown() {
        if (data.isEmpty()) {
            val c = cache
            if (c != null) { data = c } else {
                empty.visibility = View.VISIBLE
                Executors.newSingleThreadExecutor().execute {
                    val loaded = load()
                    cache = loaded
                    main.post { data = loaded; select(if (recent().isNotEmpty() && prefs.emojiRecent.isNotEmpty()) 0 else 1) }
                }
                select(cur)
                return
            }
        }
        select(if (prefs.emojiRecent.isNotEmpty()) 0 else 1)
    }

    private fun recent(): List<String> = prefs.emojiRecent.ifEmpty { DEFAULT_RECENT }

    private fun select(i: Int) {
        cur = i
        val key = GROUPS[i].first
        items = if (key == "recent") recent() else data[key] ?: emptyList()
        empty.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
        adapter.notifyDataSetChanged()
        grid.setSelection(0)
        refreshTabs()
    }

    private fun pick(e: String) {
        cb.tick()
        cb.onEmoji(e)
        val r = (listOf(e) + prefs.emojiRecent.filter { it != e }).take(40)
        prefs.emojiRecent = r
        if (cur == 0) { items = r; adapter.notifyDataSetChanged() }
    }

    /** Đọc emoji.txt và loại những emoji máy này không vẽ được (tránh ô vuông). */
    private fun load(): Map<String, List<String>> {
        val paint = Paint()
        val out = LinkedHashMap<String, List<String>>()
        try {
            ctx.assets.open("emoji.txt").bufferedReader(Charsets.UTF_8).useLines { lines ->
                for (raw in lines) {
                    if (raw.isBlank() || raw.startsWith("#")) continue
                    val tab = raw.indexOf('\t')
                    if (tab <= 0) continue
                    val key = raw.substring(0, tab)
                    val list = raw.substring(tab + 1).split(' ').filter { it.isNotEmpty() && paint.hasGlyph(it) }
                    out[key] = list
                }
            }
        } catch (_: Throwable) { }
        return out
    }
}
