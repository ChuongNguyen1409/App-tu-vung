package com.chuong.tuvung

/** Một từ trong câu mẫu và việc máy có nghe ra từ đó hay không. */
data class WordMark(val text: String, val ok: Boolean)

/** Kết quả chấm một lần đọc. */
data class SpeechScore(val score: Int, val marks: List<WordMark>, val heard: String)

/**
 * Chấm phát âm dựa trên nhận dạng giọng nói: so câu máy nghe được với câu mẫu,
 * từ nào khớp là đọc rõ. Không phụ thuộc Android để có thể kiểm thử riêng.
 */
object Pronunciation {

    private val contractions = mapOf(
        "i'm" to "i am", "you're" to "you are", "he's" to "he is", "she's" to "she is", "it's" to "it is",
        "we're" to "we are", "they're" to "they are", "i've" to "i have", "you've" to "you have",
        "we've" to "we have", "they've" to "they have", "i'll" to "i will", "you'll" to "you will",
        "he'll" to "he will", "she'll" to "she will", "we'll" to "we will", "they'll" to "they will",
        "it'll" to "it will", "i'd" to "i would", "you'd" to "you would", "he'd" to "he would",
        "she'd" to "she would", "we'd" to "we would", "they'd" to "they would", "don't" to "do not",
        "doesn't" to "does not", "didn't" to "did not", "can't" to "can not", "cannot" to "can not",
        "won't" to "will not", "isn't" to "is not", "aren't" to "are not", "wasn't" to "was not",
        "weren't" to "were not", "haven't" to "have not", "hasn't" to "has not", "hadn't" to "had not",
        "couldn't" to "could not", "shouldn't" to "should not", "wouldn't" to "would not",
        "mustn't" to "must not", "let's" to "let us", "that's" to "that is", "there's" to "there is",
        "what's" to "what is", "where's" to "where is", "who's" to "who is", "how's" to "how is",
        "here's" to "here is",
    )

    private val edge = Regex("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}]+$")
    private val digit = Regex("\\d")

    /** Tách một cụm chữ thành các từ đã chuẩn hóa (chữ thường, mở rộng viết tắt, bỏ dấu nháy). */
    fun normalize(token: String): List<String> {
        val t = token.lowercase().replace('’', '\'').replace('‘', '\'').replace(edge, "")
        if (t.isEmpty()) return emptyList()
        val expanded = contractions[t] ?: t
        return expanded.split(' ', '-', '/')
            .map { it.replace("'", "").replace(edge, "") }
            .filter { it.isNotEmpty() }
    }

    /** Chấm câu mẫu [target] với các phương án máy nghe được [hypotheses] (phương án đầu là tốt nhất). */
    fun score(target: String, hypotheses: List<String>): SpeechScore {
        val display = target.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        // Danh sách từ chuẩn hóa, mỗi từ nhớ thuộc về từ hiển thị nào
        val flat = ArrayList<String>(); val owner = ArrayList<Int>()
        display.forEachIndexed { i, d -> normalize(d).forEach { flat.add(it); owner.add(i) } }
        // Từ có chữ số (năm, giá tiền…) dễ bị nhận dạng thành chữ, nên không chấm
        val skip = BooleanArray(flat.size) { digit.containsMatchIn(flat[it]) }
        val scorable = skip.count { !it }

        var best = SpeechScore(0, display.map { WordMark(it, false) }, hypotheses.firstOrNull().orEmpty())
        var bestValue = -1.0
        hypotheses.take(5).forEachIndexed { hi, hyp ->
            val h = hyp.split(Regex("\\s+")).flatMap { normalize(it) }
            val matched = lcsMatches(flat, h)
            for (k in flat.indices) if (skip[k]) matched[k] = true
            val acc = if (scorable == 0) 1.0 else flat.indices.count { !skip[it] && matched[it] }.toDouble() / scorable
            val value = acc * (if (hi == 0) 1.0 else 0.85) // phương án phụ được tính thấp hơn
            if (value > bestValue) {
                bestValue = value
                val ok = BooleanArray(display.size) { true }
                for (k in flat.indices) if (!matched[k]) ok[owner[k]] = false
                // Từ hiển thị chỉ có dấu câu (vd "–") thì coi như đúng
                best = SpeechScore(
                    score = Math.round(value * 100).toInt(),
                    marks = display.mapIndexed { i, d -> WordMark(d, ok[i]) },
                    heard = hyp,
                )
            }
        }
        return best
    }

    /** Đánh dấu những từ của [a] nằm trong dãy con chung dài nhất với [b]. */
    private fun lcsMatches(a: List<String>, b: List<String>): BooleanArray {
        val n = a.size; val m = b.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) for (j in m - 1 downTo 0) {
            dp[i][j] = if (a[i] == b[j]) dp[i + 1][j + 1] + 1 else maxOf(dp[i + 1][j], dp[i][j + 1])
        }
        val res = BooleanArray(n)
        var i = 0; var j = 0
        while (i < n && j < m) {
            when {
                a[i] == b[j] -> { res[i] = true; i++; j++ }
                dp[i + 1][j] >= dp[i][j + 1] -> i++
                else -> j++
            }
        }
        return res
    }

    /** Lời nhận xét ngắn theo điểm. */
    fun verdict(score: Int): String = when {
        score >= 90 -> "Rất tốt"
        score >= 70 -> "Khá tốt"
        score >= 40 -> "Cần luyện thêm"
        else -> "Chưa nghe rõ, thử lại nhé"
    }
}
