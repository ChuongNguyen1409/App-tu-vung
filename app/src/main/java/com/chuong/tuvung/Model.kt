package com.chuong.tuvung

/**
 * Một mục từ vựng. [en] có thể chứa nhiều đáp án đúng (vd: actor, actress).
 * [ex] là câu ví dụ tiếng Anh, [exVi] là bản dịch tiếng Việt của câu đó.
 * [level] là cấp độ Oxford (A1–C1), có thể rỗng.
 */
data class Word(
    val id: Int,
    val en: List<String>,
    val type: String,
    val vi: String,
    val ex: String = "",
    val exVi: String = "",
    val level: String = "",
)

/**
 * Tiến độ của một từ.
 * level: 0 = bỏ qua (đã biết), 1..6 = cấp ôn tập, 7 = đã thuộc.
 * due: ngày đến hạn ôn (số ngày kể từ 1970-01-01, theo giờ máy).
 */
data class Card(val level: Int, val due: Long)

/** Lịch ôn tập theo đường cong quên lãng. */
object Srs {
    const val SKIPPED = 0
    const val MASTERED = 7
    private val intervals = intArrayOf(1, 3, 7, 14, 30, 60)

    /** Số ngày chờ trước khi ôn lại một từ đang ở [level]. */
    fun daysFor(level: Int): Int = intervals[(level.coerceIn(1, MASTERED) - 1).coerceAtMost(intervals.size - 1)]

    fun levelAfter(current: Int, correct: Boolean): Int =
        if (correct) (current + 1).coerceAtMost(MASTERED) else 1
}

enum class Outcome { EXACT, TYPO, WRONG }

/** Chấm đáp án: không phân biệt hoa/thường, cho phép sai 1 ký tự với từ từ 4 chữ cái. */
object Grader {
    private val spaces = Regex("\\s+")

    private val marks = Regex("\\p{Mn}+")

    /** Chuẩn hóa: chữ thường, bỏ dấu tiếng Việt (nếu lỡ gõ bằng bộ gõ Telex), gộp khoảng trắng. */
    fun norm(s: String): String {
        val noMarks = java.text.Normalizer.normalize(s.replace('đ', 'd').replace('Đ', 'D'), java.text.Normalizer.Form.NFD)
            .replace(marks, "")
        return noMarks.lowercase().replace('’', '\'').replace('`', '\'').replace(spaces, " ").trim().trimEnd('.').trim()
    }

    fun grade(input: String, answers: List<String>, allowTypo: Boolean): Outcome {
        val typed = norm(input)
        if (typed.isEmpty()) return Outcome.WRONG
        val keys = answers.map(::norm)
        if (keys.any { it == typed }) return Outcome.EXACT
        if (allowTypo && keys.any { it.length >= 4 && distance(it, typed) == 1 }) return Outcome.TYPO
        return Outcome.WRONG
    }

    /** Khoảng cách Levenshtein (thêm/bớt/thay 1 ký tự = 1). */
    fun distance(a: String, b: String): Int {
        if (kotlin.math.abs(a.length - b.length) > 1) return 2
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
            }
            val t = prev; prev = cur; cur = t
        }
        return prev[b.length]
    }
}
