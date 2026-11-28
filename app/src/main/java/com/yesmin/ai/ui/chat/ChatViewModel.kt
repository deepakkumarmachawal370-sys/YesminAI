package com.yesmin.ai.ui.chat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yesmin.ai.core.ai.ChatMessage
import com.yesmin.ai.core.ai.GeminiException
import com.yesmin.ai.core.ai.GeminiProvider
import com.yesmin.ai.core.ai.Role
import com.yesmin.ai.core.control.DeviceCommands
import com.yesmin.ai.data.prefs.AiSettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class ChatUiMessage(
    val id: Long,
    val role: Role,
    val text: String,
    val isError: Boolean = false
)

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val store = AiSettingsStore(application)

    private val _messages = MutableStateFlow<List<ChatUiMessage>>(emptyList())
    val messages: StateFlow<List<ChatUiMessage>> = _messages.asStateFlow()

    private val _sending = MutableStateFlow(false)
    val sending: StateFlow<Boolean> = _sending.asStateFlow()

    private var nextId = 0L
    private var initialHandled = false

    /** Sends the message that came from the Home screen, only once per chat session. */
    fun sendInitialOnce(text: String) {
        if (initialHandled) return
        initialHandled = true
        if (text.isNotBlank()) send(text)
    }

    fun send(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || _sending.value) return

        val deviceReply = DeviceCommands.tryHandle(getApplication<Application>(), clean)
        if (deviceReply != null) {
            addMessage(Role.USER, clean)
            addMessage(Role.ASSISTANT, deviceReply)
            return
        }

        viewModelScope.launch {
            val settings = store.settings.first()
            val apiKey = store.readApiKey()

            if (apiKey.isNullOrBlank()) {
                addMessage(Role.ASSISTANT, "Pehle Settings mein Gemini API key save karein.", isError = true)
                return@launch
            }
            if (settings.model.isBlank()) {
                addMessage(Role.ASSISTANT, "Settings mein Gemini model chunein.", isError = true)
                return@launch
            }

            addMessage(Role.USER, clean)
            _sending.value = true

            val history = _messages.value
                .filter { !it.isError }
                .map { ChatMessage(it.role, it.text) }

            val provider = GeminiProvider(apiKey, settings.model, settings.temperature)
            provider.generateReply(history, settings.systemPrompt)
                .onSuccess { addMessage(Role.ASSISTANT, it) }
                .onFailure { addMessage(Role.ASSISTANT, errorText(it), isError = true) }

            _sending.value = false
        }
    }

    private fun errorText(t: Throwable): String =
        if (t is GeminiException) {
            t.message ?: "Gemini mein error aaya."
        } else {
            "Internet ya network mein problem hai. Connection check karein."
        }

    private fun addMessage(role: Role, text: String, isError: Boolean = false) {
        _messages.value = _messages.value + ChatUiMessage(nextId++, role, text, isError)
    }
}
