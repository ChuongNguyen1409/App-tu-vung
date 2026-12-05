package com.chuong.tuvung

/*
 * Phần xử lý tin tức thuần Kotlin (không phụ thuộc Android) để dễ kiểm thử:
 * đọc RSS/Atom, chuyển HTML thành đoạn văn, tách câu, chia cụm để đọc, tra từ.
 */

enum class Topic(val label: String) { TECH("Công nghệ"), CYCLING("Xe đạp") }

data class Source(
    val name: String,
    val topic: Topic,
    val url: String,
    /** Ghi chú giấy phép hiển thị dưới bài. */
    val license: String,
)

val SOURCES = listOf(
    Source("The Conversation", Topic.TECH, "https://theconversation.com/us/technology/articles.atom", "CC BY-ND 4.0 · đăng lại nguyên văn"),
    Source("Global Voices", Topic.TECH, "https://globalvoices.org/-/topics/technology/feed/", "CC BY 3.0"),
    Source("NASA", Topic.TECH, "https://www.nasa.gov/feed/", "Không giữ bản quyền (NASA)"),
    Source("Cyclingnews", Topic.CYCLING, "https://www.cyclingnews.com/feeds.xml", "© Cyclingnews · chỉ đọc cá nhân qua RSS"),
    Source("The Inner Ring", Topic.CYCLING, "https://inrng.com/feed/", "© The Inner Ring · chỉ đọc cá nhân qua RSS"),
)

data class Article(
    val id: String,
    val source: String,
    val topic: Topic,
    val title: String,
    val link: String,
    val author: String,
    /** Thời điểm đăng, epoch millis (0 nếu không rõ). */
    val date: Long,
    val paragraphs: List<String>,
) {
    val words: Int get() = paragraphs.sumOf { TextKit.wordCount(it) }
}

// ---------------------------------------------------------------- RSS / Atom

object FeedParser {
    private val itemRe = Regex("<(item|entry)\\b[^>]*>(.*?)</\\1>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

    fun parse(xml: String, src: Source, max: Int = 12): List<Article> =
        itemRe.findAll(xml).mapNotNull { m -> item(m.groupValues[2], src) }.take(max).toList()

    private fun item(x: String, src: Source): Article? {
        val title = TextKit.decode(TextKit.stripTags(tag(x, "title") ?: return null)).trim()
        val link = tag(x, "link")?.trim()?.takeIf { it.startsWith("http") }
            ?: Regex("<link\\b[^>]*rel=\"alternate\"[^>]*href=\"([^\"]+)\"", RegexOption.IGNORE_CASE).find(x)?.groupValues?.get(1)
            ?: Regex("<link\\b[^>]*href=\"([^\"]+)\"", RegexOption.IGNORE_CASE).find(x)?.groupValues?.get(1)
            ?: return null
        val author = (tag(x, "dc:creator") ?: tag(x, "name") ?: tag(x, "author") ?: "")
            .let { TextKit.decode(TextKit.stripTags(it)).trim() }
        val date = TextKit.parseDate(tag(x, "pubDate") ?: tag(x, "published") ?: tag(x, "updated") ?: tag(x, "dc:date") ?: "")
        val full = tag(x, "content:encoded") ?: tag(x, "content") ?: ""
        val summary = tag(x, "description") ?: tag(x, "summary") ?: ""
        var paras = TextKit.paragraphs(full)
        if (paras.sumOf { TextKit.wordCount(it) } < 40) {
            val s = TextKit.paragraphs(summary)
            if (s.sumOf { TextKit.wordCount(it) } > paras.sumOf { TextKit.wordCount(it) }) paras = s
        }
        if (paras.isEmpty()) return null
        return Article(
            id = Integer.toHexString(link.hashCode()), source = src.name, topic = src.topic,
            title = title, link = TextKit.decode(link), author = author.take(80), date = date, paragraphs = paras,
        )
    }

    /** Nội dung của thẻ đầu tiên tên [name] (bỏ CDATA). */
    fun tag(x: String, name: String): String? {
        val re = Regex("<${Regex.escape(name)}(\\s[^>]*)?>(.*?)</${Regex.escape(name)}>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val m = re.find(x) ?: return null
        var v = m.groupValues[2].trim()
        if (v.startsWith("<![CDATA[")) v = v.removePrefix("<![CDATA[").substringBeforeLast("]]>")
        else if (m.groupValues[1].contains("html", true) || v.contains("&lt;")) v = TextKit.decode(v)
        return v
    }
}

// ---------------------------------------------------------------- Văn bản

object TextKit {
    private val dropBlocks = Regex(
        "<(script|style|figure|figcaption|iframe|noscript|aside|nav|form|button|svg|table)\\b.*?</\\1>",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
    )
    private val blockEnd = Regex("</(p|h[1-6]|li|div|blockquote|section)>|<br\\s*/?>", RegexOption.IGNORE_CASE)
    private val junk = listOf(
        "read more", "appeared first on", "sign up", "newsletter", "subscribe", "click here",
        "(image credit", "getty images", "related:", "share this", "follow us", "all rights reserved",
        "this article is republished", "continue reading", "view this post", "advertisement",
        "share on", "copy link", "you may also like", "affiliate", "this story by",
    )

    fun paragraphs(html: String): List<String> {
        if (html.isBlank()) return emptyList()
        val cleaned = dropBlocks.replace(html, " ")
        return blockEnd.split(cleaned)
            .map { clean(decode(stripTags(it))) }
            .filter { p ->
                val l = p.lowercase()
                wordCount(p) >= 6 && junk.none { l.contains(it) } && p.count { it.isLetter() } > p.length / 2
            }
            .distinct()
            .take(80)
    }

    fun stripTags(s: String) = s.replace(Regex("<[^>]*>"), " ")

    fun clean(s: String) = s.replace(' ', ' ').replace(Regex("\\s+"), " ").trim()

    private val named = mapOf(
        "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ",
        "rsquo" to "’", "lsquo" to "‘", "rdquo" to "”", "ldquo" to "“", "ndash" to "–", "mdash" to "—",
        "hellip" to "…", "eacute" to "é", "egrave" to "è", "aacute" to "á", "agrave" to "à", "ccedil" to "ç",
        "ouml" to "ö", "uuml" to "ü", "auml" to "ä", "oacute" to "ó", "iacute" to "í", "ntilde" to "ñ",
        "copy" to "©", "reg" to "®", "trade" to "™", "euro" to "€", "pound" to "£", "deg" to "°",
        "times" to "×", "middot" to "·", "bull" to "•", "laquo" to "«", "raquo" to "»", "shy" to "",
    )

    fun decode(s: String): String = Regex("&(#x?[0-9a-fA-F]+|[a-zA-Z]+);").replace(s) { m ->
        val k = m.groupValues[1]
        when {
            k.startsWith("#x") || k.startsWith("#X") -> k.drop(2).toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: m.value
            k.startsWith("#") -> k.drop(1).toIntOrNull()?.let { String(Character.toChars(it)) } ?: m.value
            else -> named[k] ?: m.value
        }
    }

    fun wordCount(s: String) = s.split(' ').count { w -> w.any { it.isLetterOrDigit() } }

    private val abbrev = setOf(
        "mr", "mrs", "ms", "dr", "prof", "st", "jr", "sr", "vs", "etc", "no", "inc", "ltd", "co", "corp",
        "u.s", "u.k", "e.g", "i.e", "a.m", "p.m", "jan", "feb", "mar", "apr", "jun", "jul", "aug", "sep",
        "sept", "oct", "nov", "dec", "mt", "gen", "gov", "sen", "rep", "fig", "approx", "est",
    )

    /** Tách câu, tránh cắt ở chữ viết tắt (Mr., U.S., e.g.) và tên viết tắt (J. R.). */
    fun sentences(p: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        val tokens = p.split(' ').filter { it.isNotEmpty() }
        for ((i, t) in tokens.withIndex()) {
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(t)
            val next = tokens.getOrNull(i + 1) ?: continue
            val core = t.trimEnd('"', '”', '’', '\'', ')')
            if (!(core.endsWith('.') || core.endsWith('!') || core.endsWith('?') || core.endsWith('…'))) continue
            val bare = core.trimEnd('.', '!', '?', '…').trimStart('(', '"', '“').lowercase()
            if (core.endsWith('.') && (bare in abbrev || (bare.length == 1 && bare[0].isLetter()))) continue
            val n = next.trimStart('"', '“', '‘', '(', '\'')
            if (n.isEmpty() || !(n[0].isUpperCase() || n[0].isDigit())) continue
            out += sb.toString(); sb.clear()
        }
        if (sb.isNotBlank()) out += sb.toString()
        return out
    }

    /** Gom câu thành cụm khoảng 2–3 câu (tối đa ~35 từ) để đọc một hơi. */
    fun chunks(paragraphs: List<String>, maxWords: Int = 35): List<String> {
        val out = mutableListOf<String>()
        for (p in paragraphs) {
            var cur = mutableListOf<String>()
            var words = 0
            for (s in sentences(p)) {
                val w = wordCount(s)
                if (cur.isNotEmpty() && (words + w > maxWords || cur.size >= 3)) {
                    out += cur.joinToString(" "); cur = mutableListOf(); words = 0
                }
                cur += s; words += w
            }
            if (cur.isNotEmpty()) out += cur.joinToString(" ")
        }
        return out
    }

    /** Vị trí từ (start, end) chứa ký tự [offset] trong [text], hoặc null. */
    fun wordAt(text: String, offset: Int): IntRange? {
        if (text.isEmpty()) return null
        val o = offset.coerceIn(0, text.length - 1)
        fun isW(i: Int) = i in text.indices && (text[i].isLetter() || (text[i] in "'’-" && i > 0 && i + 1 < text.length && text[i - 1].isLetter() && text[i + 1].isLetter()))
        var s = if (isW(o)) o else if (isW(o - 1)) o - 1 else return null
        while (isW(s - 1)) s--
        var e = s
        while (isW(e + 1)) e++
        return s..e
    }

    /** Câu chứa vị trí [offset]. */
    fun sentenceAt(text: String, offset: Int): String {
        var pos = 0
        for (s in sentences(text)) {
            val i = text.indexOf(s, pos)
            if (i >= 0 && offset in i until i + s.length) return s
            if (i >= 0) pos = i + s.length
        }
        return text
    }

    private val months = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")

    /** Đọc ngày kiểu RFC 822 (RSS) hoặc ISO 8601 (Atom) → epoch millis (tính theo UTC, đủ để sắp xếp). */
    fun parseDate(s: String): Long {
        val t = s.trim()
        Regex("(\\d{4})-(\\d{2})-(\\d{2})(?:[T ](\\d{2}):(\\d{2})(?::(\\d{2}))?)?").find(t)?.let { m ->
            val g = m.groupValues
            return millis(g[1].toInt(), g[2].toInt(), g[3].toInt(), g[4].toIntOrNull() ?: 0, g[5].toIntOrNull() ?: 0, g[6].toIntOrNull() ?: 0)
        }
        Regex("(\\d{1,2}) ([A-Za-z]{3})[a-z]* (\\d{4})(?: (\\d{2}):(\\d{2})(?::(\\d{2}))?)?").find(t)?.let { m ->
            val g = m.groupValues
            val mon = months.indexOf(g[2].lowercase()) + 1
            if (mon > 0) return millis(g[3].toInt(), mon, g[1].toInt(), g[4].toIntOrNull() ?: 0, g[5].toIntOrNull() ?: 0, g[6].toIntOrNull() ?: 0)
        }
        return 0L
    }

    private fun millis(y: Int, mo: Int, d: Int, h: Int, mi: Int, s: Int): Long {
        // Số ngày kể từ 1970-01-01 (thuật toán days_from_civil).
        val yy = if (mo <= 2) y - 1 else y
        val era = (if (yy >= 0) yy else yy - 399) / 400
        val yoe = yy - era * 400
        val mp = (mo + 9) % 12
        val doy = (153 * mp + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        val days = era * 146097L + doe - 719468
        return ((days * 24 + h) * 60 + mi) * 60_000L + s * 1000L
    }
}

// ---------------------------------------------------------------- Tra từ trong danh sách

object Lemma {
    private val irregular = mapOf(
        "went" to "go", "gone" to "go", "goes" to "go", "was" to "be", "were" to "be", "is" to "be", "are" to "be", "been" to "be", "am" to "be",
        "has" to "have", "had" to "have", "did" to "do", "done" to "do", "does" to "do",
        "better" to "good", "best" to "good", "worse" to "bad", "worst" to "bad", "further" to "far", "farther" to "far",
        "children" to "child", "men" to "man", "women" to "woman", "feet" to "foot", "teeth" to "tooth", "mice" to "mouse",
        "saw" to "see", "seen" to "see", "made" to "make", "took" to "take", "taken" to "take", "ran" to "run",
        "came" to "come", "got" to "get", "gotten" to "get", "said" to "say", "bought" to "buy", "brought" to "bring",
        "thought" to "think", "felt" to "feel", "left" to "leave", "kept" to "keep", "told" to "tell", "found" to "find",
        "gave" to "give", "given" to "give", "knew" to "know", "known" to "know", "began" to "begin", "begun" to "begin",
        "wrote" to "write", "written" to "write", "rode" to "ride", "ridden" to "ride", "won" to "win", "lost" to "lose",
        "built" to "build", "held" to "hold", "led" to "lead", "met" to "meet", "paid" to "pay", "sent" to "send",
        "spent" to "spend", "stood" to "stand", "understood" to "understand", "chose" to "choose", "chosen" to "choose",
        "broke" to "break", "broken" to "break", "drove" to "drive", "driven" to "drive", "fell" to "fall", "fallen" to "fall",
        "flew" to "fly", "flown" to "fly", "grew" to "grow", "grown" to "grow", "spoke" to "speak", "spoken" to "speak",
        "stole" to "steal", "stolen" to "steal", "swam" to "swim", "threw" to "throw", "thrown" to "throw", "wore" to "wear",
        "worn" to "wear", "woke" to "wake", "beaten" to "beat", "ate" to "eat", "eaten" to "eat", "shown" to "show",
        "forgot" to "forget", "forgotten" to "forget", "sold" to "sell", "taught" to "teach", "caught" to "catch",
        "fought" to "fight", "sought" to "seek", "slept" to "sleep", "sat" to "sit", "meant" to "mean", "heard" to "hear",
        "lay" to "lie", "laid" to "lay", "rose" to "rise", "risen" to "rise", "hung" to "hang", "struck" to "strike",
        "data" to "data", "media" to "media", "people" to "people", "lives" to "life", "wives" to "wife", "knives" to "knife",
    )

    /** Các dạng gốc có thể có của [token] (đã viết thường), theo thứ tự ưu tiên. */
    fun candidates(token: String): List<String> {
        val t = token.lowercase().replace('’', '\'').removeSuffix("'s").removeSuffix("'").trim('-')
        val out = linkedSetOf(t)
        irregular[t]?.let { out += it }
        fun undouble(s: String) = if (s.length >= 3 && s[s.length - 1] == s[s.length - 2] && s.last() !in "aeiouslz") s.dropLast(1) else null
        if (t.endsWith("ies") && t.length > 4) out += t.dropLast(3) + "y"
        if (t.endsWith("es") && t.length > 3) out += t.dropLast(2)
        if (t.endsWith("s") && !t.endsWith("ss") && t.length > 3) out += t.dropLast(1)
        if (t.endsWith("ied") && t.length > 4) out += t.dropLast(3) + "y"
        if (t.endsWith("ed") && t.length > 3) {
            val b = t.dropLast(2); out += b; out += b + "e"; out += t.dropLast(1); undouble(b)?.let { out += it }
        }
        if (t.endsWith("ing") && t.length > 5) {
            val b = t.dropLast(3); out += b; out += b + "e"; undouble(b)?.let { out += it }
        }
        if (t.endsWith("ily") && t.length > 5) out += t.dropLast(3) + "y"
        if (t.endsWith("ly") && t.length > 4) { out += t.dropLast(2); out += t.dropLast(2) + "le" }
        if (t.endsWith("ier") && t.length > 4) out += t.dropLast(3) + "y"
        if (t.endsWith("iest") && t.length > 5) out += t.dropLast(4) + "y"
        if (t.endsWith("er") && t.length > 4) { val b = t.dropLast(2); out += b; out += b + "e"; undouble(b)?.let { out += it } }
        if (t.endsWith("est") && t.length > 5) { val b = t.dropLast(3); out += b; out += b + "e"; undouble(b)?.let { out += it } }
        return out.toList()
    }
}

/** Tra nhanh một từ trong bài đọc ra mục từ vựng (chỉ mục một từ). */
class Vocab(words: List<Word>) {
    private val map: Map<String, Word> = buildMap {
        // Ưu tiên mục có cấp độ Oxford, rồi id nhỏ.
        for (w in words.sortedWith(compareBy<Word>({ it.level.isBlank() }, { it.id }))) {
            for (e in w.en) {
                val k = e.lowercase().trim()
                if (k.isNotEmpty() && ' ' !in k && k !in this) put(k, w)
            }
        }
    }

    fun lookup(token: String): Word? = Lemma.candidates(token).firstNotNullOfOrNull { map[it] }
}
