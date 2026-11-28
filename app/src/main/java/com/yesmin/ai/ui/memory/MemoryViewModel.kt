package com.yesmin.ai.ui.memory

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.yesmin.ai.core.data.Conversation
import com.yesmin.ai.core.data.Item
import com.yesmin.ai.core.data.LocalStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MemoryViewModel(application: Application) : AndroidViewModel(application) {

    private val local = LocalStore(application)

    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private val _memories = MutableStateFlow<List<Item>>(emptyList())
    val memories: StateFlow<List<Item>> = _memories.asStateFlow()

    private val _notes = MutableStateFlow<List<Item>>(emptyList())
    val notes: StateFlow<List<Item>> = _notes.asStateFlow()

    private val _todos = MutableStateFlow<List<Item>>(emptyList())
    val todos: StateFlow<List<Item>> = _todos.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _results = MutableStateFlow<List<Conversation>>(emptyList())
    val results: StateFlow<List<Conversation>> = _results.asStateFlow()

    private val _status = MutableStateFlow("")
    val status: StateFlow<String> = _status.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        _conversations.value = local.conversations()
        _memories.value = local.items("memories")
        _notes.value = local.items("notes")
        _todos.value = local.items("todos")
        search(_query.value)
    }

    fun search(text: String) {
        _query.value = text
        _results.value = if (text.isBlank()) emptyList() else local.searchConversations(text.trim())
    }

    fun openConversation(id: String) {
        local.setActive(id)
    }

    fun deleteConversation(id: String) {
        local.deleteConversation(id)
        _status.value = "Chat delete ho gayi."
        reload()
    }

    fun deleteMemory(id: String) {
        local.deleteItem("memories", id)
        reload()
    }

    fun deleteNote(id: String) {
        local.deleteItem("notes", id)
        reload()
    }

    fun deleteTodo(id: String) {
        local.deleteItem("todos", id)
        reload()
    }

    fun toggleTodo(item: Item) {
        local.setTodoDone(item.id, !item.done)
        reload()
    }

    fun clearAll() {
        local.clearEverything()
        _status.value = "Sab kuch hata diya gaya."
        reload()
    }

    fun exportText(): String = local.exportJson()
}
