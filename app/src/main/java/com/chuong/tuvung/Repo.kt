package com.chuong.tuvung

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

/** Đọc danh sách từ (assets/words.json) và lưu tiến độ học vào bộ nhớ trong của app. */
class Repo(private val context: Context) {

    companion object { const val CUSTOM_BASE = 100000 }

    private val base: List<Word> by lazy { loadWords() }

    /** Từ bạn tự thêm từ bài đọc (lưu chung với tiến độ, nên sao lưu/khôi phục luôn). */
    private val custom = mutableListOf<Word>()
    private var allCache: List<Word>? = null
    private var idCache: Map<Int, Word>? = null

    val words: List<Word> get() = allCache ?: (base + custom).also { allCache = it }
    val byId: Map<Int, Word> get() = idCache ?: words.associateBy { it.id }.also { idCache = it }

    private val file = File(context.filesDir, "progress.json")
    val cards: MutableMap<Int, Card> = loadCards()

    /** Thêm một từ tự tạo và đưa vào ôn ngay hôm nay. */
    fun addCustom(en: String, vi: String, type: String, ex: String): Word {
        val id = maxOf(CUSTOM_BASE, (custom.maxOfOrNull { it.id } ?: CUSTOM_BASE)) + 1
        val w = Word(id = id, en = listOf(en), type = type, vi = vi, ex = ex)
        custom += w
        allCache = null; idCache = null
        set(id, Card(1, today()))
        return w
    }

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    var voiceUk: Boolean
        get() = prefs.getBoolean("voiceUk", false)
        set(v) = prefs.edit().putBoolean("voiceUk", v).apply()
    var autoSpeak: Boolean
        get() = prefs.getBoolean("autoSpeak", true)
        set(v) = prefs.edit().putBoolean("autoSpeak", v).apply()
    var allowTypo: Boolean
        get() = prefs.getBoolean("allowTypo", true)
        set(v) = prefs.edit().putBoolean("allowTypo", v).apply()

    fun today(): Long = LocalDate.now().toEpochDay()

    private fun loadWords(): List<Word> {
        val text = context.assets.open("words.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val arr = JSONArray(text)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val en = o.getJSONArray("en")
            Word(
                id = o.getInt("id"),
                en = List(en.length()) { en.getString(it) },
                type = o.optString("type"),
                vi = o.getString("vi"),
                ex = o.optString("ex"),
                exVi = o.optString("exVi"),
                level = o.optString("level"),
            )
        }
    }

    private fun loadCards(): MutableMap<Int, Card> =
        try {
            if (file.exists()) parse(file.readText()) else mutableMapOf()
        } catch (e: Exception) {
            mutableMapOf()
        }

    fun set(id: Int, card: Card) {
        cards[id] = card
        save()
    }

    fun save() {
        val tmp = File(context.filesDir, "progress.tmp")
        tmp.writeText(toJson())
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText()); tmp.delete()
        }
    }

    fun toJson(): String {
        val items = JSONObject()
        for ((id, c) in cards) items.put(id.toString(), JSONObject().put("l", c.level).put("d", c.due))
        val extra = JSONArray()
        for (w in custom) extra.put(
            JSONObject().put("id", w.id).put("en", JSONArray(w.en)).put("type", w.type).put("vi", w.vi).put("ex", w.ex)
        )
        return JSONObject().put("app", "tuvung").put("v", 1).put("items", items).put("custom", extra).toString()
    }

    /** Thay toàn bộ tiến độ bằng nội dung file sao lưu. Trả về số từ đã nhập. */
    fun importJson(text: String): Int {
        val parsed = parse(text)
        cards.clear(); cards.putAll(parsed); save()
        return parsed.size
    }

    fun reset() {
        cards.clear(); custom.clear(); allCache = null; idCache = null; save()
    }

    /** Đọc tiến độ; đồng thời nạp lại danh sách từ tự thêm (nếu có). */
    private fun parse(text: String): MutableMap<Int, Card> {
        val root = JSONObject(text)
        require(root.optString("app") == "tuvung") { "Không phải file sao lưu của app" }
        val extra = root.optJSONArray("custom")
        custom.clear()
        if (extra != null) for (i in 0 until extra.length()) {
            val o = extra.getJSONObject(i)
            val en = o.getJSONArray("en")
            custom += Word(
                id = o.getInt("id"), en = List(en.length()) { en.getString(it) },
                type = o.optString("type"), vi = o.getString("vi"), ex = o.optString("ex"),
            )
        }
        allCache = null; idCache = null
        val items = root.getJSONObject("items")
        val map = mutableMapOf<Int, Card>()
        for (key in items.keys()) {
            val o = items.getJSONObject(key)
            map[key.toInt()] = Card(o.getInt("l"), o.getLong("d"))
        }
        return map
    }
}
