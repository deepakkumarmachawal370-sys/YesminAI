package com.yesmin.ai.core.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Wraps Android's TextToSpeech engine. The voice quality and gender depend on
 * the TTS engine installed on the phone, so we list what is available and let
 * the user choose.
 */
class VoiceOutput(context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null
    private var onFinished: (() -> Unit)? = null

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    init {
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post { finishCurrent() }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post { finishCurrent() }
                    }
                })
                _ready.value = true
            }
        }
    }

    private fun finishCurrent() {
        val callback = onFinished
        onFinished = null
        callback?.invoke()
    }

    /** Speaks text. [onFinished] runs when speech ends normally (not when stopped). */
    fun speak(text: String, onFinished: () -> Unit) {
        val tts = engine
        if (tts == null || !_ready.value) {
            onFinished()
            return
        }
        this.onFinished = onFinished
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "yesmin-${System.nanoTime()}")
    }

    /** Stops speaking. The finish callback is dropped, so nothing restarts automatically. */
    fun stop() {
        onFinished = null
        engine?.stop()
    }

    fun applySettings(rate: Float, pitch: Float, languageTag: String, voiceName: String?) {
        val tts = engine ?: return
        tts.setSpeechRate(rate)
        tts.setPitch(pitch)

        val result = tts.setLanguage(Locale.forLanguageTag(languageTag))
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale("en", "IN"))
        }

        if (voiceName != null) {
            tts.voices?.firstOrNull { it.name == voiceName }?.let { tts.voice = it }
        }
    }

    /** Offline voices for the given language, sorted by name. */
    fun availableVoices(languageTag: String): List<Voice> {
        val tts = engine ?: return emptyList()
        val language = Locale.forLanguageTag(languageTag).language
        return tts.voices.orEmpty()
            .filter { it.locale.language == language && !it.isNetworkConnectionRequired }
            .sortedBy { it.name }
    }

    fun shutdown() {
        onFinished = null
        engine?.stop()
        engine?.shutdown()
        engine = null
    }
}
