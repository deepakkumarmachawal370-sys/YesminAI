package com.yesmin.ai.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yesmin.ai.core.ai.GeminiException
import com.yesmin.ai.core.ai.GeminiProvider
import com.yesmin.ai.data.prefs.AiSettings
import com.yesmin.ai.data.prefs.AiSettingsStore
import com.yesmin.ai.data.prefs.DEFAULT_SYSTEM_PROMPT
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GeminiSettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val store = AiSettingsStore(application)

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
            store.saveApiKey(clean)
            _status.value = "API key encrypted karke save ho gayi."
        }
    }

    fun clearApiKey() {
        viewModelScope.launch {
            store.clearApiKey()
            _models.value = emptyList()
            _status.value = "API key hata di gayi."
        }
    }

    fun loadModels() {
        viewModelScope.launch {
            val key = store.readApiKey()
            if (key.isNullOrBlank()) {
                _status.value = "Pehle API key save karein."
                return@launch
            }
            _busy.value = true
            _status.value = "Models load ho rahe hain..."
            val result = GeminiProvider(key, "", 0.7f).listModels()
            result
                .onSuccess { list ->
                    _models.value = list
                    _status.value = if (list.isEmpty()) {
                        "Koi Gemini model nahi mila."
                    } else {
                        "${list.size} models mile. Ek chunein."
                    }
                }
                .onFailure { _status.value = errorText(it) }
            _busy.value = false
        }
    }

    fun testConnection() {
        viewModelScope.launch {
            val key = store.readApiKey()
            val current = settings.value
            if (key.isNullOrBlank()) {
                _status.value = "Pehle API key save karein."
                return@launch
            }
            if (current.model.isBlank()) {
                _status.value = "Pehle model chunein."
                return@launch
            }
            _busy.value = true
            _status.value = "Connection check ho raha hai..."
            val result = GeminiProvider(key, current.model, current.temperature).testConnection()
            _status.value = result.fold(
                onSuccess = { "Connection OK. ${current.model} se response mil gaya." },
                onFailure = { errorText(it) }
            )
            _busy.value = false
        }
    }

    fun selectModel(model: String) {
        viewModelScope.launch {
            store.setModel(model)
            _status.value = "Model set: $model"
        }
    }

    fun setTemperature(value: Float) {
        viewModelScope.launch { store.setTemperature(value) }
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
}
