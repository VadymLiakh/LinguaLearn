package ua.kpi.lingualearn.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

/**
 * Обгортка над вбудованим синтезатором мовлення Android (TextToSpeech).
 * Працює офлайн, якщо на пристрої встановлені голосові дані потрібної мови.
 */
class TtsManager(context: Context) : TextToSpeech.OnInitListener {

    private val tts = TextToSpeech(context.applicationContext, this)
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready

    var speechRate: Float = 1.0f

    override fun onInit(status: Int) {
        _ready.value = status == TextToSpeech.SUCCESS
    }

    /** Повертає false, якщо мова не підтримується рушієм TTS. */
    fun speak(text: String, langCode: String): Boolean {
        if (!_ready.value || text.isBlank()) return false
        val result = tts.setLanguage(localeFor(langCode))
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) return false
        tts.setSpeechRate(speechRate)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "utt-${text.hashCode()}")
        return true
    }

    fun shutdown() = tts.shutdown()

    companion object {
        fun localeFor(code: String): Locale = when (code) {
            "en" -> Locale.US
            "de" -> Locale.GERMANY
            "es" -> Locale("es", "ES")
            "uk" -> Locale("uk", "UA")
            else -> Locale(code)
        }

        /** Мовний тег для розпізнавання мовлення (RecognizerIntent.EXTRA_LANGUAGE). */
        fun recognizerTag(code: String): String = when (code) {
            "en" -> "en-US"
            "de" -> "de-DE"
            "es" -> "es-ES"
            "uk" -> "uk-UA"
            else -> code
        }
    }
}
