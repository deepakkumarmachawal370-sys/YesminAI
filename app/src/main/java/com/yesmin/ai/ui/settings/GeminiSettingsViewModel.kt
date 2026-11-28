
package com.yesmin.ai.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yesmin.ai.core.ai.GeminiException
import com.yesmin.ai.core.ai.GeminiProvider
import com.yesmin.ai.core.voice.VoiceOutput
import com.yesmin.ai.data.prefs.AiSettings
import com.yesmin.ai.data.prefs.AiSettingsStore
import com.yesmin.ai.data.prefs.DEFAULT_SYSTEM_PROMPT
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class GeminiSettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val store = AiSettingsStore(application)
    private val voiceOutput = VoiceOutput(application.applicationContext)

    val settings: StateFlow<AiSettings> =
        store.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AiSettings())

    private val _models = MutableStateFlow<List<String>>(emptyList())
    val models: StateFlow<List<String>> = _models.asStateFlow()

    private val _status = MutableStateFlow("")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun saveApiKey(key: String) {
        viewModelScope.launch {
            val clean = key.trim()
            if (clean.isEmpty()) {
                _status.value = "API key khaali hai."
                return@launch
            }

            runCatching { store.saveApiKey(clean) }
                .onSuccess {
                    _status.value = "API key encrypted karke save ho gayi."
                }
                .onFailure {
                    _status.value = "API key save nahi hui. Dobara try karein."
                }
        }
    }

    fun clearApiKey() {
        viewModelScope.launch {
            runCatching { store.clearApiKey() }
                .onSuccess {
                    _models.value = emptyList()
                    _status.value = "API key hata di gayi."
                }
                .onFailure {
                    _status.value = "API key remove nahi hui."
                }
        }
    }

    fun loadModels() {
        viewModelScope.launch {
            if (_busy.value) return@launch

            val key = store.readApiKey()
            if (key.isNullOrBlank()) {
                _status.value = "Pehle API key save karein."
                return@launch
            }

            _busy.value = true
            _status.value = "Gemini models load ho rahe hain..."

            try {
                GeminiProvider(key, "", 0.7f).listModels()
                    .onSuccess { list ->
                        _models.value = list
                        _status.value = if (list.isEmpty()) {
                            "Is API key ke liye koi text-generation Gemini model nahi mila."
                        } else {
                            "${list.size} models mile. Ek chunein."
                        }
                    }
                    .onFailure {
                        _status.value = errorText(it)
                    }
            } catch (e: Exception) {
                _status.value = errorText(e)
            } finally {
                _busy.value = false
            }
        }
    }

    fun testConnection() {
        viewModelScope.launch {
            if (_busy.value) return@launch

            val key = store.readApiKey()
            val current = settings.value

            if (key.isNullOrBlank()) {
                announce(
                    "Pehle Settings mein Gemini API key save karein.",
                    false
                )
                return@launch
            }

            if (current.model.isBlank()) {
                announce(
                    "Pehle Available models se ek Gemini model chunein.",
                    false
                )
                return@launch
            }

            _busy.value = true
            _status.value = "Gemini se asli API response check ho raha hai..."

            try {
                val result = GeminiProvider(
                    key,
                    current.model,
                    current.temperature
                ).testConnection()

                result.fold(
                    onSuccess = {
                        announce(
                            "Connection OK! ${current.model} se asli response mil gaya.",
                            true
                        )
                    },
                    onFailure = {
                        announce(errorText(it), false)
                    }
                )
            } catch (e: Exception) {
                announce(errorText(e), false)
            } finally {
                _busy.value = false
            }
        }
    }

    private suspend fun announce(message: String, connected: Boolean) {
        _status.value = message

        val spokenMessage = if (connected) {
            "OK! Gemini connected hai. Main ready hoon."
        } else {
            "Gemini connection nahi hua. Settings mein dikhaya gaya error check karein."
        }

        // TTS engine ko initialize hone ke liye maximum 3 seconds dein.
        withTimeoutOrNull(3000) {
            voiceOutput.ready.first { it }
        }

        voiceOutput.speak(spokenMessage) {}
    }

    fun selectModel(model: String) {
        viewModelScope.launch {
            store.setModel(model.removePrefix("models/"))
            _status.value = "Model set: ${model.removePrefix("models/")}"
        }
    }

    fun setTemperature(value: Float) {
        viewModelScope.launch {
            store.setTemperature(value)
        }
    }

    fun saveSystemPrompt(prompt: String) {
        viewModelScope.launch {
            store.setSystemPrompt(prompt.ifBlank { DEFAULT_SYSTEM_PROMPT })
            _status.value = "System prompt save ho gaya."
        }
    }

    private fun errorText(t: Throwable): String =
        if (t is GeminiException) {
            t.message ?: "Gemini mein error aaya."
        } else {
            "Internet ya network mein problem hai. Connection check karein."
        }

    override fun onCleared() {
        voiceOutput.shutdown()
        super.onCleared()
    }
}

