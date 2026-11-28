package com.yesmin.ai.ui.voice

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yesmin.ai.core.ai.ChatMessage
import com.yesmin.ai.core.ai.GeminiException
import com.yesmin.ai.core.ai.GeminiProvider
import com.yesmin.ai.core.ai.Role
import com.yesmin.ai.core.voice.SpeechInput
import com.yesmin.ai.core.control.DeviceCommands
import com.yesmin.ai.core.tools.ToolRouter
import com.yesmin.ai.core.voice.VoiceOutput
import com.yesmin.ai.data.prefs.AiSettingsStore
import com.yesmin.ai.data.prefs.VoiceSettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class VoiceState { IDLE, LISTENING, THINKING, SPEAKING }

data class VoiceUiState(
    val state: VoiceState = VoiceState.IDLE,
    val lastUser: String = "",
    val lastReply: String = "",
    val partial: String = "",
    val status: String = "",
    val continuous: Boolean = false,
    val ttsReady: Boolean = false,
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val languageTag: String = "hi-IN",
    val voiceName: String? = null,
    val voices: List<String> = emptyList()
)

private const val VOICE_RULE =
    "\n\nVoice mein jawab do: 2-3 chhote vakya, bina markdown, bina list ke."

class VoiceViewModel(application: Application) : AndroidViewModel(application) {

    private val aiStore = AiSettingsStore(application)
    private val voiceStore = VoiceSettingsStore(application)
    private val tts = VoiceOutput(application)
    private val stt = SpeechInput(application)

    private val history = mutableListOf<ChatMessage>()

    private val _ui = MutableStateFlow(VoiceUiState())
    val ui: StateFlow<VoiceUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            combine(tts.ready, voiceStore.settings) { ready, s -> ready to s }
                .collect { (ready, s) ->
                    if (ready) tts.applySettings(s.speechRate, s.pitch, s.languageTag, s.voiceName)
                    _ui.update {
                        it.copy(
                            ttsReady = ready,
                            speechRate = s.speechRate,
                            pitch = s.pitch,
                            languageTag = s.languageTag,
                            voiceName = s.voiceName,
                            voices = if (ready) {
                                tts.availableVoices(s.languageTag).map { v -> v.name }
                            } else {
                                emptyList()
                            }
                        )
                    }
                }
        }

        stt.partialListener = { text -> _ui.update { it.copy(partial = text) } }
        stt.resultListener = { text -> onUserSpoke(text) }
        stt.errorListener = { msg ->
            _ui.update { it.copy(state = VoiceState.IDLE, partial = "", status = msg) }
        }
    }

    /** Starts listening. Stops any speech first, so the user can interrupt YESMIN. */
    fun startListening() {
        if (_ui.value.state == VoiceState.THINKING) return

        if (!stt.isAvailable()) {
            _ui.update { it.copy(status = "Is phone par speech recognition available nahi hai.") }
            return
        }

        tts.stop()
        _ui.update { it.copy(state = VoiceState.LISTENING, partial = "", status = "") }
        stt.start(_ui.value.languageTag)
    }

    /** Stops listening. Any text already heard is still sent to Gemini. */
    fun stopListening() {
        stt.stop()
        _ui.update { it.copy(state = VoiceState.IDLE, partial = "") }
    }

    /** Stops YESMIN from speaking. Continuous mode will not restart listening. */
    fun interruptSpeaking() {
        tts.stop()
        _ui.update { it.copy(state = VoiceState.IDLE) }
    }

    fun setContinuous(enabled: Boolean) {
        _ui.update { it.copy(continuous = enabled) }
        if (enabled && _ui.value.state == VoiceState.IDLE) startListening()
    }

    fun setRate(value: Float) {
        viewModelScope.launch { voiceStore.setRate(value) }
    }

    fun setPitch(value: Float) {
        viewModelScope.launch { voiceStore.setPitch(value) }
    }

    fun setLanguage(tag: String) {
        viewModelScope.launch { voiceStore.setLanguage(tag) }
    }

    fun setVoice(name: String?) {
        viewModelScope.launch { voiceStore.setVoice(name) }
    }

    private fun onUserSpoke(text: String) {
        _ui.update { it.copy(state = VoiceState.THINKING, lastUser = text, partial = "", status = "") }

        val deviceReply = DeviceCommands.tryHandle(getApplication<Application>(), text)
        if (deviceReply != null) {
            speakReply(deviceReply)
            return
        }

        val toolReply = ToolRouter.handle(getApplication<Application>(), text)
        if (toolReply != null) {
            speakReply(toolReply)
            return
        }

        viewModelScope.launch {
            val settings = aiStore.settings.first()
            val apiKey = aiStore.readApiKey()

            if (apiKey.isNullOrBlank()) {
                fail("Pehle Settings mein Gemini API key save karein.")
                return@launch
            }
            if (settings.model.isBlank()) {
                fail("Settings mein Gemini model chunein.")
                return@launch
            }

            history += ChatMessage(Role.USER, text)
            val provider = GeminiProvider(apiKey, settings.model, settings.temperature)
            provider.generateReply(history.toList(), settings.systemPrompt + VOICE_RULE)
                .onSuccess { reply ->
                    history += ChatMessage(Role.ASSISTANT, reply)
                    speakReply(reply)
                }
                .onFailure { fail(errorText(it)) }
        }
    }

    private fun speakReply(reply: String) {
        if (!_ui.value.ttsReady) {
            _ui.update {
                it.copy(
                    state = VoiceState.IDLE,
                    lastReply = reply,
                    status = "Text-to-speech abhi ready nahi hai. Jawab text mein dekh sakte hain."
                )
            }
            return
        }

        _ui.update { it.copy(state = VoiceState.SPEAKING, lastReply = reply) }
        tts.speak(cleanForSpeech(reply)) { onSpeechFinished() }
    }

    private fun onSpeechFinished() {
        _ui.update { it.copy(state = VoiceState.IDLE) }
        if (_ui.value.continuous) startListening()
    }

    private fun fail(message: String) {
        _ui.update { it.copy(state = VoiceState.IDLE, partial = "", status = message) }
    }

    private fun cleanForSpeech(text: String): String =
        text.replace(Regex("[*_#`>~]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(800)

    private fun errorText(t: Throwable): String =
        if (t is GeminiException) {
            t.message ?: "Gemini mein error aaya."
        } else {
            "Internet ya network mein problem hai. Connection check karein."
        }

    override fun onCleared() {
        tts.shutdown()
        stt.release()
        super.onCleared()
    }
}
