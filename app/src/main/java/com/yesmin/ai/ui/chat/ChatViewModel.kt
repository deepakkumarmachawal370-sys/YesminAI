package com.yesmin.ai.ui.chat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yesmin.ai.core.ai.ChatMessage
import com.yesmin.ai.core.ai.GeminiException
import com.yesmin.ai.core.ai.GeminiProvider
import com.yesmin.ai.core.ai.Role
import com.yesmin.ai.core.control.DeviceCommands
import com.yesmin.ai.core.data.LocalStore
import com.yesmin.ai.core.data.StoredMessage
import com.yesmin.ai.core.tools.ToolRouter
import com.yesmin.ai.core.tools.WeatherCommand
import com.yesmin.ai.core.tools.WeatherService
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

    private val aiStore = AiSettingsStore(application)
    private val local = LocalStore(application)

    private val _messages = MutableStateFlow<List<ChatUiMessage>>(emptyList())
    val messages: StateFlow<List<ChatUiMessage>> = _messages.asStateFlow()

    private val _sending = MutableStateFlow(false)
    val sending: StateFlow<Boolean> = _sending.asStateFlow()

    private var nextId = 0L
    private var initialHandled = false
    private var conversationId: String = ""

    init {
        val active = local.conversations().firstOrNull { it.id == local.activeConversationId() }
        if (active != null) {
            conversationId = active.id
            _messages.value = active.messages.map { it.toUi() }
        } else {
            conversationId = local.newConversation()
        }
    }

    /** Starts a fresh conversation. The old one stays in history. */
    fun startNewChat() {
        conversationId = local.newConversation()
        _messages.value = emptyList()
    }

    /** Sends the message that came from the Home screen, only once per chat session. */
    fun sendInitialOnce(text: String) {
        if (initialHandled) return
        initialHandled = true
        if (text.isNotBlank()) send(text)
    }

    fun send(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || _sending.value) return

        val app = getApplication<Application>()

        DeviceCommands.tryHandle(app, clean)?.let { reply ->
            recordExchange(clean, reply)
            return
        }
        ToolRouter.handle(app, clean)?.let { reply ->
            recordExchange(clean, reply)
            return
        }

        viewModelScope.launch {
            addMessage(Role.USER, clean)

            val city = WeatherCommand.parse(clean)
            if (city != null) {
                _sending.value = true
                WeatherService.forCity(city)
                    .onSuccess { addMessage(Role.ASSISTANT, it) }
                    .onFailure { addMessage(Role.ASSISTANT, errorText(it), isError = true) }
                _sending.value = false
                return@launch
            }

            val settings = aiStore.settings.first()
            val apiKey = aiStore.readApiKey()

            if (apiKey.isNullOrBlank()) {
                addMessage(Role.ASSISTANT, "Pehle Settings mein Gemini API key save karein.", isError = true)
                return@launch
            }
            if (settings.model.isBlank()) {
                addMessage(Role.ASSISTANT, "Settings mein Gemini model chunein.", isError = true)
                return@launch
            }

            _sending.value = true
            val history = _messages.value
                .filter { !it.isError }
                .takeLast(20)
                .map { ChatMessage(it.role, it.text) }

            val system = settings.systemPrompt + memoryContext()
            GeminiProvider(apiKey, settings.model, settings.temperature)
                .generateReply(history, system)
                .onSuccess { addMessage(Role.ASSISTANT, it) }
                .onFailure { addMessage(Role.ASSISTANT, errorText(it), isError = true) }
            _sending.value = false
        }
    }

    private fun recordExchange(user: String, reply: String) {
        addMessage(Role.USER, user)
        addMessage(Role.ASSISTANT, reply)
    }

    private fun StoredMessage.toUi(): ChatUiMessage =
        ChatUiMessage(nextId++, if (role == "user") Role.USER else Role.ASSISTANT, text)

    private fun addMessage(role: Role, text: String, isError: Boolean = false) {
        _messages.value = _messages.value + ChatUiMessage(nextId++, role, text, isError)
        if (!isError) {
            local.appendMessage(conversationId, if (role == Role.USER) "user" else "assistant", text)
        }
    }

    /** Saved memories are shared with Gemini as context, so replies can feel personal. */
    private fun memoryContext(): String {
        val memories = local.items("memories")
        if (memories.isEmpty()) return ""
        return "\n\nUser ki saved yaadein (sirf zaroorat hone par use karo):\n" +
            memories.joinToString("\n") { "- ${it.text}" }
    }

    private fun errorText(t: Throwable): String =
        if (t is GeminiException) {
            t.message ?: "Gemini mein error aaya."
        } else {
            "Internet ya network mein problem hai. Connection check karein."
        }
}
