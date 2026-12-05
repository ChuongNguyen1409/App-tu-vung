package com.chuong.tuvung

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Nghe giọng đọc bằng dịch vụ nhận dạng giọng nói có sẵn của Android.
 * Phải gọi trên luồng chính (main thread).
 */
class SpeechInput(
    private val context: Context,
    private val partialText: (String) -> Unit,
    private val heard: (List<String>) -> Unit,
    private val failed: (String) -> Unit,
) {
    private var recognizer: SpeechRecognizer? = null
    private val main = Handler(Looper.getMainLooper())
    private var lastIntent: Intent? = null
    private var session = 0
    private var retried = false
    private var finished = false

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    /**
     * Dùng lại một bộ nhận dạng duy nhất. Trước đây mỗi lần bấm lại hủy bộ cũ rồi tạo bộ mới ngay,
     * làm dịch vụ ngắt kết nối cả bộ mới (lỗi 11) — cứ một lần lỗi, một lần được.
     */
    fun start(languageTag: String) {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        lastIntent = intent
        retried = false
        main.removeCallbacksAndMessages(null)
        begin(intent)
    }

    private fun begin(intent: Intent) {
        session++
        finished = false
        val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also { recognizer = it }
        r.setRecognitionListener(Listener(session))
        r.startListening(intent)
    }

    /** Dừng nghe và chấm phần đã nói. */
    fun stop() {
        recognizer?.stopListening()
    }

    /** Hủy hẳn, không chấm. */
    fun cancel() {
        main.removeCallbacksAndMessages(null)
        session++
        recognizer?.cancel()
    }

    fun destroy() {
        main.removeCallbacksAndMessages(null)
        session++
        recognizer?.destroy()
        recognizer = null
    }

    private inner class Listener(private val id: Int) : RecognitionListener {
        private fun live() = id == session && !finished

        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            if (!live()) return
            val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!text.isNullOrBlank()) partialText(text)
        }

        override fun onResults(results: Bundle?) {
            if (!live()) return
            finished = true
            val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            if (list.isEmpty()) failed(message(SpeechRecognizer.ERROR_NO_MATCH)) else heard(list)
        }

        override fun onError(error: Int) {
            if (!live()) return
            finished = true
            // Mất kết nối / lỗi phía dịch vụ: tạo lại bộ nhận dạng và tự thử lại một lần, người dùng không cần bấm lại.
            val recoverable = error == 11 || error == SpeechRecognizer.ERROR_CLIENT ||
                error == SpeechRecognizer.ERROR_SERVER || error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
            val intent = lastIntent
            if (recoverable && !retried && intent != null) {
                retried = true
                recognizer?.destroy()
                recognizer = null
                session++
                main.postDelayed({ begin(intent) }, 400)
                return
            }
            if (recoverable) { recognizer?.destroy(); recognizer = null }
            failed(message(error))
        }
    }

    private fun message(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            "Không nghe rõ. Bấm micro và đọc lại nhé."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
            "Chưa cấp quyền micro cho app."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Lỗi mạng. Hãy bật mạng, hoặc tải gói nhận dạng tiếng Anh ngoại tuyến trong cài đặt Google."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
            "Bộ nhận dạng đang bận, thử lại sau giây lát."
        SpeechRecognizer.ERROR_AUDIO ->
            "Không thu được âm thanh từ micro."
        12, 13 -> // ERROR_LANGUAGE_NOT_SUPPORTED, ERROR_LANGUAGE_UNAVAILABLE (Android 12+)
            "Thiếu gói nhận dạng tiếng Anh. Mở app Google → Cài đặt → Giọng nói để tải tiếng Anh."
        11, SpeechRecognizer.ERROR_CLIENT, SpeechRecognizer.ERROR_SERVER ->
            "Dịch vụ nhận dạng giọng nói bị ngắt. Bấm micro để thử lại."
        else -> "Lỗi nhận dạng giọng nói (mã $code). Thử lại nhé."
    }
}
