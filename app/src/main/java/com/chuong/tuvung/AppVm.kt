package com.chuong.tuvung

import android.app.Application
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class Screen { HOME, SESSION, DONE, SETTINGS, SPEAK, NEWS, ARTICLE }
enum class Mode { LEARN, REVIEW }

/** Kết quả của một câu trả lời, hiển thị ở màn hình kết quả. */
data class Answer(
    val word: Word,
    val outcome: Outcome,
    val typed: String,
    val newLevel: Int,
    val days: Int,
)

data class HomeStats(
    val due: Int,
    val learned: Int,
    val total: Int,
    val levels: IntArray,
    val next: String?,
)

/** Từ được chạm trong bài đọc. [match] là mục có sẵn trong danh sách (nếu tìm thấy). */
data class WordPick(val token: String, val sentence: String, val chunk: Int, val range: IntRange, val match: Word?)

class AppVm(app: Application) : AndroidViewModel(app), TextToSpeech.OnInitListener {

    val repo = Repo(app)

    var screen by mutableStateOf(Screen.HOME)
    var mode by mutableStateOf(Mode.LEARN)
    var current by mutableStateOf<Word?>(null)
    var input by mutableStateOf("")
    var answer by mutableStateOf<Answer?>(null)

    /** Ô gõ lại đáp án sau khi trả lời sai. */
    var retype by mutableStateOf("")

    /** Trả lời sai thì phải gõ lại đúng đáp án mới được qua câu tiếp theo. */
    fun canContinue(): Boolean {
        val a = answer ?: return false
        if (a.outcome != Outcome.WRONG) return true
        val typed = Grader.norm(retype)
        return a.word.en.any { Grader.norm(it) == typed }
    }

    fun proceed() {
        if (canContinue()) nextWord()
    }

    /** Tăng mỗi khi tiến độ thay đổi để màn hình chính tính lại số liệu. */
    var version by mutableIntStateOf(0)

    // Phiên học / ôn
    var learnedInSession by mutableIntStateOf(0)
    var reviewIndex by mutableIntStateOf(0)
    var reviewTotal by mutableIntStateOf(0)
    var reviewCorrect by mutableIntStateOf(0)
    private var queue = ArrayDeque<Word>()

    // Cài đặt
    var voiceUk by mutableStateOf(repo.voiceUk)
    var autoSpeak by mutableStateOf(repo.autoSpeak)
    var allowTypo by mutableStateOf(repo.allowTypo)

    private var ttsReady = false
    private var ttsWarned = false
    private var tts: TextToSpeech? = TextToSpeech(app, this)

    // ---------- Chấm phát âm ----------

    /** Câu (hoặc từ) đang luyện đọc; null = không luyện gì. */
    var speakTarget by mutableStateOf<String?>(null)
    var listening by mutableStateOf(false)
    var partialHeard by mutableStateOf("")
    var speechResult by mutableStateOf<SpeechScore?>(null)
    var speechError by mutableStateOf<String?>(null)

    /** Từ đang luyện ở màn hình "Luyện phát âm". */
    var practiceWord by mutableStateOf<Word?>(null)

    private val speech = SpeechInput(
        app,
        partialText = { partialHeard = it },
        heard = { list ->
            listening = false
            val target = speakTarget
            if (target != null) speechResult = Pronunciation.score(target, list)
        },
        failed = { msg -> listening = false; speechError = msg },
    )

    /** Bấm micro: bắt đầu nghe [target]; bấm lần nữa khi đang nghe thì dừng và chấm. */
    fun toggleListening(target: String) {
        if (listening) {
            speech.stop()
            return
        }
        if (!speech.isAvailable()) {
            speakTarget = target
            speechResult = null
            speechError = "Điện thoại chưa có dịch vụ nhận dạng giọng nói. Hãy cài hoặc cập nhật app Google."
            return
        }
        tts?.stop()
        speakTarget = target
        speechResult = null
        speechError = null
        partialHeard = ""
        listening = true
        speech.start(if (voiceUk) "en-GB" else "en-US")
    }

    fun permissionDenied(target: String) {
        speakTarget = target
        speechResult = null
        speechError = "Cần cấp quyền micro để luyện phát âm. Vào Cài đặt điện thoại → Ứng dụng → Từ vựng → Quyền."
    }

    fun clearSpeech() {
        if (listening) speech.cancel()
        listening = false
        speakTarget = null
        speechResult = null
        speechError = null
        partialHeard = ""
    }

    fun startPractice() {
        screen = Screen.SPEAK
        nextPractice()
    }

    /** Chọn ngẫu nhiên một từ đã học (có câu ví dụ) để luyện đọc; chưa học từ nào thì chọn bất kỳ. */
    fun nextPractice() {
        clearSpeech()
        val learned = repo.cards.filter { it.value.level >= 1 }.keys.mapNotNull { repo.byId[it] }
            .filter { it.ex.isNotBlank() }
        val pool = learned.ifEmpty { repo.words.filter { it.ex.isNotBlank() } }
        practiceWord = pool.randomOrNull()
    }

    // ---------- Thống kê màn hình chính ----------

    fun stats(): HomeStats {
        val today = repo.today()
        val levels = IntArray(6)
        var due = 0
        var learned = 0
        var nextDay = Long.MAX_VALUE
        var nextCount = 0
        for ((id, c) in repo.cards) {
            if (c.level < 1 || id !in repo.byId) continue
            learned++
            levels[(c.level - 1).coerceAtMost(5)]++
            if (c.due <= today) due++
            else if (c.due < nextDay) { nextDay = c.due; nextCount = 1 }
            else if (c.due == nextDay) nextCount++
        }
        val next = if (nextDay == Long.MAX_VALUE) null else "${dayLabel(nextDay, today)} · $nextCount từ"
        return HomeStats(due, learned, repo.words.size, levels, next)
    }

    private fun dayLabel(day: Long, today: Long): String = when (day - today) {
        1L -> "ngày mai"
        else -> LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("dd/MM"))
    }

    fun daysText(days: Int): String = if (days == 1) "ngày mai" else "sau $days ngày"

    // ---------- Học từ mới ----------

    fun startLearn() {
        mode = Mode.LEARN
        learnedInSession = 0
        queue = ArrayDeque(repo.words.filter { it.id !in repo.cards }.shuffled())
        screen = Screen.SESSION
        nextWord()
    }

    // ---------- Ôn tập ----------

    fun startReview() {
        val today = repo.today()
        val due = repo.cards.filter { it.value.level >= 1 && it.value.due <= today }
            .keys.mapNotNull { repo.byId[it] }.shuffled()
        mode = Mode.REVIEW
        queue = ArrayDeque(due)
        reviewTotal = due.size
        reviewIndex = 0
        reviewCorrect = 0
        screen = Screen.SESSION
        nextWord()
    }

    // ---------- Trả lời ----------

    fun check() {
        val w = current ?: return
        if (input.isBlank() || answer != null) return
        grade(w, Grader.grade(input, w.en, allowTypo))
    }

    fun dontKnow() {
        val w = current ?: return
        if (answer != null) return
        grade(w, Outcome.WRONG)
    }

    private fun grade(w: Word, outcome: Outcome) {
        val correct = outcome != Outcome.WRONG
        val newLevel = if (mode == Mode.LEARN) 1 else Srs.levelAfter(repo.cards[w.id]?.level ?: 1, correct)
        val days = Srs.daysFor(newLevel)
        repo.set(w.id, Card(newLevel, repo.today() + days))
        if (mode == Mode.LEARN) learnedInSession++ else {
            reviewIndex++
            if (correct) reviewCorrect++
        }
        answer = Answer(w, outcome, input.trim(), newLevel, days)
        version++
        if (autoSpeak) speak(w)
    }

    /** Bỏ qua từ đã biết: không bao giờ hỏi lại. */
    fun skip() {
        val w = current ?: return
        repo.set(w.id, Card(Srs.SKIPPED, 0))
        version++
        nextWord()
    }

    fun nextWord() {
        clearSpeech()
        answer = null
        input = ""
        retype = ""
        val w = queue.removeFirstOrNull()
        current = w
        if (w == null && mode == Mode.REVIEW && reviewTotal > 0) screen = Screen.DONE
    }

    // ---------- Tin hôm nay ----------

    private val news = NewsRepo(app)
    var newsList by mutableStateOf(news.articles)
    var readIds by mutableStateOf(news.read.toSet())
    var newsLoading by mutableStateOf(false)
    var newsMessage by mutableStateOf<String?>(null)
    var newsTopic by mutableStateOf<Topic?>(null)
    var article by mutableStateOf<Article?>(null)
    var chunks by mutableStateOf<List<String>>(emptyList())
    var chunkIndex by mutableIntStateOf(0)
    var pick by mutableStateOf<WordPick?>(null)
    private var vocab: Vocab? = null

    fun openNews() {
        clearSpeech()
        pick = null
        screen = Screen.NEWS
        if (news.isStale()) refreshNews()
    }

    fun refreshNews() {
        if (newsLoading) return
        newsLoading = true
        newsMessage = null
        viewModelScope.launch {
            val failed = withContext(Dispatchers.IO) {
                runCatching { news.refresh() }.getOrElse { SOURCES.map { it.name } }
            }
            newsLoading = false
            newsList = news.articles
            readIds = news.read.toSet()
            newsMessage = when {
                failed.isEmpty() -> null
                failed.size == SOURCES.size -> "Không tải được tin. Kiểm tra mạng rồi bấm tải lại."
                else -> "Chưa tải được: " + failed.joinToString(", ")
            }
        }
    }

    fun openArticle(a: Article) {
        clearSpeech()
        pick = null
        article = a
        chunks = TextKit.chunks(a.paragraphs)
        chunkIndex = 0
        news.markRead(a.id)
        readIds = news.read.toSet()
        screen = Screen.ARTICLE
    }

    fun moveChunk(delta: Int) {
        clearSpeech()
        pick = null
        chunkIndex = (chunkIndex + delta).coerceIn(0, (chunks.size - 1).coerceAtLeast(0))
    }

    fun backToNews() {
        clearSpeech()
        pick = null
        screen = Screen.NEWS
    }

    fun speakText(text: String) = say(text, "t${text.hashCode()}")

    fun pickWord(chunkText: String, range: IntRange) {
        val token = chunkText.substring(range.first, range.last + 1)
        val v = vocab ?: Vocab(repo.words).also { vocab = it }
        pick = WordPick(token, TextKit.sentenceAt(chunkText, range.first), chunkIndex, range, v.lookup(token))
    }

    fun cardOf(w: Word): Card? = repo.cards[w.id]

    /** Đưa từ có sẵn vào lượt ôn hôm nay (từ mới thì bắt đầu ở Cấp 1). */
    fun queueToday(w: Word) {
        val level = repo.cards[w.id]?.level?.takeIf { it >= 1 } ?: 1
        repo.set(w.id, Card(level, repo.today()))
        version++
        pick = null
        toast("Đã đưa “${w.en.first()}” vào ôn hôm nay")
    }

    fun addCustomWord(en: String, vi: String, type: String, example: String) {
        val w = repo.addCustom(en.trim().lowercase(), vi.trim(), type.trim(), example.trim())
        vocab = null
        version++
        pick = null
        toast("Đã thêm “${w.en.first()}” vào ôn hôm nay")
    }

    fun goHome() {
        clearSpeech()
        pick = null
        answer = null
        current = null
        input = ""
        screen = Screen.HOME
        version++
    }

    // ---------- Đọc phát âm ----------

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) applyVoice()
    }

    private fun applyVoice() {
        val r = tts?.setLanguage(if (voiceUk) Locale.UK else Locale.US) ?: return
        if ((r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) && !ttsWarned) {
            ttsWarned = true
            toast("Thiếu giọng đọc tiếng Anh. Vào Cài đặt điện thoại → Đầu ra văn bản thành lời nói để tải.")
        }
    }

    /** Đọc từ vựng. */
    fun speak(w: Word) = say(w.en.joinToString(", "), "w${w.id}")

    /** Đọc câu ví dụ. */
    fun speakExample(w: Word) {
        if (w.ex.isNotBlank()) say(w.ex, "e${w.id}")
    }

    private fun say(text: String, id: String) {
        if (!ttsReady) {
            if (!ttsWarned) { ttsWarned = true; toast("Chưa sẵn sàng đọc phát âm") }
            return
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    // ---------- Cài đặt ----------

    fun changeVoice(uk: Boolean) { voiceUk = uk; repo.voiceUk = uk; if (ttsReady) applyVoice() }
    fun changeAutoSpeak(v: Boolean) { autoSpeak = v; repo.autoSpeak = v }
    fun changeAllowTypo(v: Boolean) { allowTypo = v; repo.allowTypo = v }

    fun exportTo(uri: Uri) {
        try {
            getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use {
                it.write(repo.toJson().toByteArray(Charsets.UTF_8))
            }
            toast("Đã xuất file sao lưu")
        } catch (e: Exception) {
            toast("Không xuất được: ${e.message}")
        }
    }

    fun importFrom(uri: Uri) {
        try {
            val text = getApplication<Application>().contentResolver.openInputStream(uri)!!
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val n = repo.importJson(text)
            version++
            toast("Đã nhập $n từ")
        } catch (e: Exception) {
            toast("File không hợp lệ")
        }
    }

    fun resetAll() {
        repo.reset()
        version++
        toast("Đã xóa toàn bộ tiến độ")
    }

    private fun toast(msg: String) =
        Toast.makeText(getApplication(), msg, Toast.LENGTH_LONG).show()

    override fun onCleared() {
        speech.destroy()
        tts?.shutdown()
        tts = null
    }
}
