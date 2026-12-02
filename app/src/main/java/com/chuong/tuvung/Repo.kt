package com.chuong.tuvung

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

/** Đọc danh sách từ (assets/words.json) và lưu tiến độ học vào bộ nhớ trong của app. */
class Repo(private val context: Context) {

    val words: List<Word> by lazy { loadWords() }
    val byId: Map<Int, Word> by lazy { words.associateBy { it.id } }

    private val file = File(context.filesDir, "progress.json")
    val cards: MutableMap<Int, Card> = loadCards()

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
            if (file.exists()) parseCards(file.readText()) else mutableMapOf()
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
        return JSONObject().put("app", "tuvung").put("v", 1).put("items", items).toString()
    }

    /** Thay toàn bộ tiến độ bằng nội dung file sao lưu. Trả về số từ đã nhập. */
    fun importJson(text: String): Int {
        val parsed = parseCards(text)
        cards.clear(); cards.putAll(parsed); save()
        return parsed.size
    }

    fun reset() {
        cards.clear(); save()
    }

    private fun parseCards(text: String): MutableMap<Int, Card> {
        val root = JSONObject(text)
        require(root.optString("app") == "tuvung") { "Không phải file sao lưu của app" }
        val items = root.getJSONObject("items")
        val map = mutableMapOf<Int, Card>()
        for (key in items.keys()) {
            val o = items.getJSONObject(key)
            map[key.toInt()] = Card(o.getInt("l"), o.getLong("d"))
        }
        return map
    }
}
