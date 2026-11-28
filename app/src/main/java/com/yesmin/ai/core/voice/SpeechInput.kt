package com.yesmin.ai.core.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Wraps Android's SpeechRecognizer. Must be used from the main thread.
 * Recognition quality depends on the phone's speech service.
 */
class SpeechInput(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null

    var partialListener: ((String) -> Unit)? = null
    var resultListener: ((String) -> Unit)? = null
    var errorListener: ((String) -> Unit)? = null

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun start(languageTag: String) {
        val rec = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also {
            it.setRecognitionListener(listener)
            recognizer = it
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        rec.startListening(intent)
    }

    fun stop() {
        recognizer?.stopListening()
    }

    fun release() {
        recognizer?.destroy()
        recognizer = null
    }

    private fun firstMatch(bundle: Bundle?): String =
        bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            val text = firstMatch(partialResults)
            if (text.isNotBlank()) partialListener?.invoke(text)
        }

        override fun onResults(results: Bundle?) {
            val text = firstMatch(results)
            if (text.isNotBlank()) {
                resultListener?.invoke(text)
            } else {
                errorListener?.invoke("Kuch sunai nahi diya. Phir se bolein.")
            }
        }

        override fun onError(error: Int) {
            errorListener?.invoke(errorText(error))
        }
    }

    private fun errorText(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            "Kuch sunai nahi diya. Phir se bolein."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
            "Mic permission nahi hai. Permission dein."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Speech ke liye internet ya network ki problem hai."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
            "Speech recognizer abhi busy hai. Thodi der baad try karein."
        else -> "Speech recognition mein error aaya (code $code)."
    }
}
