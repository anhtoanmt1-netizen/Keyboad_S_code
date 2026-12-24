package com.inventory.scannerkeyboard

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln

/**
 * Thanh gợi ý văn bản: học từ THÓI QUEN gõ của chính người dùng, không dùng mạng.
 *  - Gợi ý từ kế tiếp / hoàn tất từ đang gõ (theo cặp từ hay đi liền nhau và tần suất bạn dùng).
 *  - Gợi ý sửa từ gõ sai / thiếu dấu (khoảng cách chỉnh sửa trên chữ không dấu + những lần bạn đã chọn sửa trước đó).
 * Tiếng Việt viết theo âm tiết cách nhau bằng dấu cách nên mỗi "từ" ở đây là một âm tiết.
 * Dữ liệu chỉ lưu trong bộ nhớ ứng dụng (filesDir/suggest_v1.json), không nằm trong tệp Xuất cài đặt.
 */
object ViText {
    private val MARKS = Regex("\\p{Mn}+")

    /** Chữ thường, bỏ dấu thanh / dấu mũ / dấu móc, đ -> d. */
    fun strip(s: String): String {
        val n = Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return MARKS.replace(n, "").replace('đ', 'd')
    }

    /** Viết hoa giống cách người dùng đang gõ: Hoa chữ đầu hoặc HOA TOÀN BỘ. */
    fun applyCase(w: String, typed: String): String {
        if (typed.isEmpty()) return w
        val letters = typed.filter { it.isLetter() }
        if (letters.length >= 2 && letters.all { it.isUpperCase() }) return w.uppercase(Locale.ROOT)
        if (typed[0].isUpperCase()) return w.replaceFirstChar { it.uppercaseChar() }
        return w
    }
}

/** Ngữ cảnh quanh con trỏ: chữ đang gõ dở, từ đứng trước, và có hợp lệ để gợi ý / học hay không. */
class SuggestCtx(val prefix: String, val prev: String?, val valid: Boolean, val needSpace: Boolean)

/** kind: 0 = chữ đang gõ (giữ nguyên), 1 = sửa lỗi, 2 = gợi ý / hoàn tất / từ kế tiếp. */
class SuggestSlot(val text: String, val kind: Int)

class SuggestStore(private val ctx: Context) {

    companion object {
        const val START = "<s>"                     // "từ" giả đứng trước chữ đầu câu
        private const val FILE = "suggest_v1.json"
        private const val MAX_UNI = 6000
        private const val MAX_NEXT = 24
        private const val MAX_PREV = 2500
        private const val MAX_FIX = 300
        private const val KNOWN_W = 0.9f            // từ đã dùng từ 2 lần trở lên (hoặc có trong bộ khởi đầu) mới coi là "biết"
        private const val OPEN_OK = "([{\"“‘'«-"    // ký tự mở đầu từ hợp lệ: đứng liền trước chữ vẫn gợi ý
        private const val END_PUNCT = ".?!…"
        private const val MID_PUNCT = ",;:"

        fun okWord(w: String) = w.length in 2..24 && w.all { it.isLetter() }

        /** Số từ đã lưu trong tệp (cho màn hình cài đặt); -1 nếu chưa có dữ liệu. */
        fun statWords(c: Context): Int = try {
            val f = File(c.filesDir, FILE)
            if (!f.exists()) -1 else JSONObject(f.readText()).optJSONObject("u")?.length() ?: 0
        } catch (_: Throwable) { -1 }

        fun deleteData(c: Context) { try { File(c.filesDir, FILE).delete() } catch (_: Throwable) { } }

        /** Phân tích đoạn chữ ngay trước con trỏ. */
        fun parseContext(before: CharSequence?): SuggestCtx {
            val s = before?.toString() ?: ""
            var i = s.length
            while (i > 0 && s[i - 1].isLetter()) i--
            val prefix = s.substring(i)
            val rest = s.substring(0, i)
            val last = rest.lastOrNull()
            val attached = last != null && !last.isWhitespace()
            var needSpace = false
            if (attached) {
                val l = last!!
                if (prefix.isNotEmpty()) {
                    if (l !in OPEN_OK) return SuggestCtx(prefix, null, false, false)   // dính vào số, @, dấu chấm...: không phải từ thường
                } else {
                    if (l in OPEN_OK) { /* ngay sau dấu mở: cho gợi ý, không cần thêm dấu cách */ }
                    else if (l in END_PUNCT || l in MID_PUNCT) needSpace = true
                    else return SuggestCtx("", null, false, false)
                }
            }
            val t = rest.trimEnd()
            val ws = rest.substring(t.length)
            if (t.isEmpty() || ws.contains('\n')) return SuggestCtx(prefix, START, true, needSpace)
            var u = t
            if (u.last() in END_PUNCT) return SuggestCtx(prefix, START, true, needSpace)
            if (u.last() in MID_PUNCT) {
                u = u.dropLast(1).trimEnd()
                if (u.isEmpty()) return SuggestCtx(prefix, START, true, needSpace)
            }
            var j = u.length
            while (j > 0 && u[j - 1].isLetter()) j--
            val w = u.substring(j).lowercase(Locale.ROOT)
            val prev = if (w.isNotEmpty() && w.length <= 24) w else null
            return SuggestCtx(prefix, prev, true, needSpace)
        }
    }

    private val uni = HashMap<String, Float>()
    private val big = HashMap<String, HashMap<String, Float>>()
    private val fix = HashMap<String, HashMap<String, Float>>()
    private val stripped = HashMap<String, String>()
    private var topCache: List<String>? = null
    private var loaded = false
    private var dirty = false
    private var learned = 0
    private var sinceSave = 0

    private val file get() = File(ctx.filesDir, FILE)

    // ------------------------------------------------------------------------------------------------------------ nạp / lưu

    @Synchronized
    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        try {
            if (file.exists()) parse(file.readText()) else seed()
        } catch (_: Throwable) {
            uni.clear(); big.clear(); fix.clear(); stripped.clear()
            seed()
        }
    }

    private fun addUni(w: String, delta: Float) {
        uni[w] = (uni[w] ?: 0f) + delta
        if (!stripped.containsKey(w)) stripped[w] = ViText.strip(w)
    }

    private fun seed() {
        try {
            val words = ArrayList<String>()
            val pairs = ArrayList<Pair<String, String>>()
            ctx.assets.open("vi_seed.txt").bufferedReader().useLines { lines ->
                for (raw in lines) {
                    val l = raw.trim()
                    if (l.isEmpty() || l.startsWith("#")) continue
                    if (l.startsWith(">")) {
                        val p = l.substring(1).trim().split(' ').filter { it.isNotEmpty() }
                        if (p.size == 2) pairs.add(p[0] to p[1])
                    } else if (l.startsWith("^")) {
                        val w = l.substring(1).trim()
                        if (w.isNotEmpty()) pairs.add(START to w)
                    } else if (!l.contains(' ')) words.add(l)
                }
            }
            val n = words.size.coerceAtLeast(1)
            words.forEachIndexed { r, w -> addUni(w, 3.0f - 2.0f * r / n) }   // 3.0 (phổ biến nhất) -> 1.0
            for ((a, b) in pairs) {
                if (!uni.containsKey(b)) addUni(b, 1.0f)
                val m = big.getOrPut(a) { HashMap() }
                m[b] = (m[b] ?: 0f) + 1.2f
            }
        } catch (_: Throwable) { }
        dirty = true
        topCache = null
    }

    private fun parse(text: String) {
        val o = JSONObject(text)
        o.optJSONObject("u")?.let { u -> for (k in u.keys()) addUni(k, u.optDouble(k, 0.0).toFloat()) }
        o.optJSONObject("b")?.let { b ->
            for (p in b.keys()) {
                val src = b.optJSONObject(p) ?: continue
                val m = HashMap<String, Float>()
                for (k in src.keys()) m[k] = src.optDouble(k, 0.0).toFloat()
                if (m.isNotEmpty()) big[p] = m
            }
        }
        o.optJSONObject("f")?.let { f ->
            for (p in f.keys()) {
                val src = f.optJSONObject(p) ?: continue
                val m = HashMap<String, Float>()
                for (k in src.keys()) m[k] = src.optDouble(k, 0.0).toFloat()
                if (m.isNotEmpty()) fix[p] = m
            }
        }
        if (uni.isEmpty()) seed()
    }

    @Synchronized
    fun saveIfDirty() {
        if (!loaded || !dirty) return
        try {
            val o = JSONObject()
            val u = JSONObject(); for ((k, v) in uni) u.put(k, round(v)); o.put("u", u)
            val b = JSONObject()
            for ((p, m) in big) { val mo = JSONObject(); for ((k, v) in m) mo.put(k, round(v)); b.put(p, mo) }
            o.put("b", b)
            val f = JSONObject()
            for ((p, m) in fix) { val mo = JSONObject(); for ((k, v) in m) mo.put(k, round(v)); f.put(p, mo) }
            o.put("f", f)
            val tmp = File(ctx.filesDir, "$FILE.tmp")
            tmp.writeText(o.toString())
            if (!tmp.renameTo(file)) { file.writeText(o.toString()); tmp.delete() }
            dirty = false
            sinceSave = 0
        } catch (_: Throwable) { }
    }

    private fun round(v: Float) = Math.round(v * 100f) / 100.0

    /** Xóa sạch những gì đã học, về lại bộ từ khởi đầu. */
    @Synchronized
    fun reset() {
        loaded = true
        uni.clear(); big.clear(); fix.clear(); stripped.clear(); topCache = null
        learned = 0
        seed()
        saveIfDirty()
    }

    // ------------------------------------------------------------------------------------------------------------ học

    /** Ghi nhận bạn vừa gõ xong từ [word] (sau từ [prev]). Trả về true khi nên lưu ra tệp. */
    @Synchronized
    fun learn(prev: String?, word: String): Boolean {
        ensureLoaded()
        if (!okWord(word)) return false
        val inc = if ((uni[word] ?: 0f) <= 0f) 0.5f else 1f   // từ mới gõ lần đầu: nửa điểm (phòng lỗi gõ sai bị học nhầm)
        addUni(word, inc)
        if (prev != null) {
            val m = big.getOrPut(prev) { HashMap() }
            m[word] = (m[word] ?: 0f) + inc
            if (m.size > MAX_NEXT * 2) trim(m, MAX_NEXT)
            if (big.size > MAX_PREV) trimOuter(big, MAX_PREV - 300)
        }
        if (uni.size > MAX_UNI) pruneUni()
        topCache = null
        dirty = true
        learned++
        sinceSave++
        if (learned % 400 == 0) decay()
        return sinceSave >= 25
    }

    /** Bạn đã chọn sửa [typed] thành [chosen]: lần sau ưu tiên gợi ý đúng như vậy. */
    @Synchronized
    fun learnFix(typed: String, chosen: String) {
        ensureLoaded()
        if (typed == chosen || !okWord(typed) || !okWord(chosen)) return
        val m = fix.getOrPut(typed) { HashMap() }
        m[chosen] = (m[chosen] ?: 0f) + 1f
        if (fix.size > MAX_FIX) trimOuter(fix, MAX_FIX - 50)
        dirty = true
    }

    private fun trim(m: HashMap<String, Float>, keep: Int) {
        val drop = m.entries.sortedBy { it.value }.take(m.size - keep).map { it.key }
        for (k in drop) m.remove(k)
    }

    private fun <V> trimOuter(m: HashMap<String, V>, keep: Int) {
        val drop = m.keys.take(m.size - keep)
        for (k in drop) m.remove(k)
    }

    private fun pruneUni() {
        val drop = uni.entries.sortedBy { it.value }.take(uni.size - (MAX_UNI - 500)).map { it.key }
        for (k in drop) { uni.remove(k); stripped.remove(k) }
    }

    /** Thói quen mới quan trọng hơn thói quen cũ: giảm nhẹ điểm cũ theo thời gian. */
    private fun decay() {
        val it = uni.entries.iterator()
        while (it.hasNext()) { val e = it.next(); e.setValue(e.value * 0.97f); if (e.value < 0.12f) { stripped.remove(e.key); it.remove() } }
        for (m in big.values) { val i2 = m.entries.iterator(); while (i2.hasNext()) { val e = i2.next(); e.setValue(e.value * 0.97f); if (e.value < 0.12f) i2.remove() } }
        big.values.removeAll { it.isEmpty() }
        for (m in fix.values) { val i3 = m.entries.iterator(); while (i3.hasNext()) { val e = i3.next(); e.setValue(e.value * 0.97f); if (e.value < 0.12f) i3.remove() } }
        fix.values.removeAll { it.isEmpty() }
    }

    // ------------------------------------------------------------------------------------------------------------ gợi ý

    @Synchronized
    fun query(c: SuggestCtx): List<SuggestSlot> {
        ensureLoaded()
        if (!c.valid) return emptyList()
        val typed = c.prefix
        val p = typed.lowercase(Locale.ROOT)
        val ps = ViText.strip(p)
        val prev = c.prev
        val nextMap = if (prev != null) big[prev] else null

        fun score(w: String): Float {
            var s = ln(1f + (uni[w] ?: 0f))
            val b = nextMap?.get(w)
            if (b != null) s += 3f * ln(1f + b)
            return s
        }

        // --- Chưa gõ gì: gợi ý từ kế tiếp theo từ đứng trước ---
        if (p.isEmpty()) {
            val sc = HashMap<String, Float>()
            nextMap?.forEach { (w, _) -> if ((uni[w] ?: 0f) >= KNOWN_W) sc[w] = score(w) + 1f }
            if (sc.size < 3) {
                var top = topCache
                if (top == null) { top = uni.entries.filter { it.value >= KNOWN_W }.sortedByDescending { it.value }.take(12).map { it.key }; topCache = top }
                for (w in top) if (sc.size < 6 && !sc.containsKey(w)) sc[w] = score(w) * 0.5f
            }
            return sc.entries.sortedByDescending { it.value }.take(3).map {
                val t = if (prev == START) it.key.replaceFirstChar { ch -> ch.uppercaseChar() } else it.key
                SuggestSlot(t, 2)
            }
        }

        // --- Đang gõ dở một từ ---
        val known = (uni[p] ?: 0f) >= KNOWN_W
        val cand = HashMap<String, Float>()
        val fixes = HashSet<String>()
        var hasCompletion = false
        for ((w, wt) in uni) {
            if (w == p || wt < KNOWN_W) continue
            val ws = stripped[w] ?: continue
            if (ws.startsWith(ps)) {
                hasCompletion = true
                var s = score(w)
                if (w.startsWith(p)) s += 1.5f      // khớp cả dấu thì ưu tiên hơn
                cand[w] = s
            }
        }
        if (!known && p.length >= 2) {
            val maxD = if (ps.length <= 3) 1 else 2
            for ((w, wt) in uni) {
                if (wt < KNOWN_W || cand.containsKey(w)) continue
                val ws = stripped[w] ?: continue
                if (abs(ws.length - ps.length) > maxD) continue
                val d = osa(ps, ws, maxD)
                if (d <= maxD) { cand[w] = score(w) - 1.8f * d; fixes.add(w) }
            }
            // Thói quen sửa lỗi: lần trước bạn đã chọn sửa đúng chữ này thành gì
            fix[p]?.forEach { (w, n) ->
                if ((uni[w] ?: 0f) >= KNOWN_W) { cand[w] = (cand[w] ?: score(w)) + 4f + ln(1f + n); fixes.add(w) }
            }
        }
        val out = ArrayList<SuggestSlot>()
        if (!known && p.length >= 2 && !hasCompletion) out.add(SuggestSlot(typed, 0))   // trông như gõ sai: cho phép giữ nguyên chữ đã gõ
        for (e in cand.entries.sortedByDescending { it.value }) {
            if (out.size >= 3) break
            out.add(SuggestSlot(ViText.applyCase(e.key, typed), if (e.key in fixes && !e.key.let { stripped[it]!!.startsWith(ps) }) 1 else 2))
        }
        return out
    }

    /** Khoảng cách chỉnh sửa (thêm / xóa / thay / đổi chỗ hai ký tự liền nhau); trả max+1 nếu vượt ngưỡng. */
    private fun osa(a: String, b: String, max: Int): Int {
        val n = a.length
        val m = b.length
        if (abs(n - m) > max) return max + 1
        var pp = IntArray(m + 1)
        var p = IntArray(m + 1) { it }
        var c = IntArray(m + 1)
        for (i in 1..n) {
            c[0] = i
            var rowMin = c[0]
            for (j in 1..m) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var v = minOf(p[j] + 1, c[j - 1] + 1, p[j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) v = minOf(v, pp[j - 2] + 1)
                c[j] = v
                if (v < rowMin) rowMin = v
            }
            if (rowMin > max) return max + 1
            val t = pp; pp = p; p = c; c = t
        }
        return p[m]
    }
}
