package com.chuong.tuvung

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Tải tin từ các nguồn RSS và lưu lại để đọc khi không có mạng. Gọi [refresh] trên luồng nền. */
class NewsRepo(context: Context) {
    private val file = File(context.filesDir, "news.json")

    var articles: List<Article> = emptyList(); private set
    var fetchedAt: Long = 0L; private set
    val read: MutableSet<String> = mutableSetOf()

    init {
        try { if (file.exists()) load(file.readText()) } catch (_: Exception) { }
    }

    fun isStale(now: Long = System.currentTimeMillis()) = articles.isEmpty() || now - fetchedAt > 3 * 3600_000L

    /** Tải lại mọi nguồn. Trả về tên các nguồn bị lỗi. Giữ bài cũ của nguồn lỗi. */
    fun refresh(): List<String> {
        val failed = mutableListOf<String>()
        val fresh = mutableListOf<Article>()
        for (src in SOURCES) {
            try {
                fresh += FeedParser.parse(download(src.url), src)
            } catch (e: Exception) {
                failed += src.name
                fresh += articles.filter { it.source == src.name }
            }
        }
        articles = fresh.distinctBy { it.id }.sortedByDescending { it.date }
        fetchedAt = System.currentTimeMillis()
        read.retainAll(articles.map { it.id }.toSet())
        save()
        return failed
    }

    fun markRead(id: String) {
        if (read.add(id)) save()
    }

    private fun download(url: String): String {
        var target = URL(url)
        repeat(4) {
            val c = target.openConnection() as HttpURLConnection
            c.connectTimeout = 15_000
            c.readTimeout = 20_000
            c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) TuVung/1.0 RSS reader")
            c.setRequestProperty("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, */*")
            try {
                val code = c.responseCode
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location") ?: error("redirect")
                    target = URL(target, loc)
                    return@repeat
                }
                if (code != 200) error("HTTP $code")
                return c.inputStream.use { it.readBytes() }.toString(Charsets.UTF_8)
            } finally {
                c.disconnect()
            }
        }
        error("too many redirects")
    }

    private fun save() {
        val arr = JSONArray()
        for (a in articles) arr.put(
            JSONObject().put("id", a.id).put("source", a.source).put("topic", a.topic.name)
                .put("title", a.title).put("link", a.link).put("author", a.author).put("date", a.date)
                .put("paras", JSONArray(a.paragraphs))
        )
        val root = JSONObject().put("fetchedAt", fetchedAt).put("articles", arr).put("read", JSONArray(read.toList()))
        val tmp = File(file.parentFile, "news.tmp")
        tmp.writeText(root.toString())
        if (!tmp.renameTo(file)) { file.writeText(tmp.readText()); tmp.delete() }
    }

    private fun load(text: String) {
        val root = JSONObject(text)
        fetchedAt = root.optLong("fetchedAt")
        val arr = root.getJSONArray("articles")
        articles = List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val p = o.getJSONArray("paras")
            Article(
                id = o.getString("id"), source = o.getString("source"),
                topic = runCatching { Topic.valueOf(o.getString("topic")) }.getOrDefault(Topic.TECH),
                title = o.getString("title"), link = o.getString("link"), author = o.optString("author"),
                date = o.optLong("date"), paragraphs = List(p.length()) { p.getString(it) },
            )
        }
        val r = root.optJSONArray("read")
        if (r != null) for (i in 0 until r.length()) read += r.getString(i)
    }
}
