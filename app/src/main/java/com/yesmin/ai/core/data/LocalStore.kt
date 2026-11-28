package com.yesmin.ai.core.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class StoredMessage(val role: String, val text: String)

data class Conversation(
    val id: String,
    val title: String,
    val updated: Long,
    val messages: List<StoredMessage>
)

/** A memory, note, or todo. [done] is used only by todos. */
data class Item(val id: String, val text: String, val ts: Long, val done: Boolean)

/**
 * Private, on-device storage for chats, memories, notes, and todos.
 * Stored as one JSON file in the app's private folder. Nothing is uploaded by this class.
 * Every read and write takes a lock, so several screens can share it safely.
 */
class LocalStore(context: Context) {

    private val file = File(context.filesDir, "yesmin_data.json")

    fun conversations(): List<Conversation> = query { root ->
        root.arr("conversations").objects().map { conv ->
            Conversation(
                id = conv.optString("id"),
                title = conv.optString("title"),
                updated = conv.optLong("updated"),
                messages = conv.arr("messages").objects().map { m ->
                    StoredMessage(m.optString("role"), m.optString("text"))
                }
            )
        }.sortedByDescending { it.updated }
    }

    fun searchConversations(text: String): List<Conversation> =
        conversations().filter { conv ->
            conv.title.contains(text, ignoreCase = true) ||
                conv.messages.any { it.text.contains(text, ignoreCase = true) }
        }

    fun activeConversationId(): String? = query { root ->
        root.optString("activeId").ifBlank { null }
    }

    fun newConversation(): String = update { root ->
        val id = newId()
        root.arr("conversations").put(
            JSONObject()
                .put("id", id)
                .put("title", "")
                .put("updated", now())
                .put("messages", JSONArray())
        )
        val convs = root.arr("conversations")
        if (convs.length() > MAX_CONVERSATIONS) {
            val newest = convs.objects().sortedByDescending { it.optLong("updated") }
                .take(MAX_CONVERSATIONS)
            val kept = JSONArray()
            newest.forEach { kept.put(it) }
            root.put("conversations", kept)
        }
        root.put("activeId", id)
        id
    }

    fun setActive(id: String) {
        update { root -> root.put("activeId", id); Unit }
    }

    fun appendMessage(conversationId: String, role: String, text: String) {
        update { root ->
            val conv = root.arr("conversations").objects()
                .firstOrNull { it.optString("id") == conversationId }
                ?: return@update Unit
            conv.arr("messages").put(JSONObject().put("role", role).put("text", text).put("ts", now()))
            conv.put("updated", now())
            if (conv.optString("title").isBlank() && role == "user") {
                conv.put("title", text.take(40))
            }
            Unit
        }
    }

    fun deleteConversation(id: String) {
        update { root ->
            val kept = JSONArray()
            root.arr("conversations").objects()
                .filter { it.optString("id") != id }
                .forEach { kept.put(it) }
            root.put("conversations", kept)
            if (root.optString("activeId") == id) root.remove("activeId")
            Unit
        }
    }

    fun items(list: String): List<Item> = query { root ->
        root.arr(list).objects().map { obj ->
            Item(
                id = obj.optString("id"),
                text = obj.optString("text"),
                ts = obj.optLong("ts"),
                done = obj.optBoolean("done")
            )
        }.sortedByDescending { it.ts }
    }

    fun addItem(list: String, text: String) {
        update { root ->
            root.arr(list).put(
                JSONObject().put("id", newId()).put("text", text).put("ts", now()).put("done", false)
            )
            Unit
        }
    }

    fun deleteItem(list: String, id: String) {
        update { root ->
            val kept = JSONArray()
            root.arr(list).objects().filter { it.optString("id") != id }.forEach { kept.put(it) }
            root.put(list, kept)
            Unit
        }
    }

    /** Deletes the first item whose text contains [query]. Returns true if one was removed. */
    fun deleteMatching(list: String, query: String): Boolean = update { root ->
        val all = root.arr(list).objects()
        val target = all.firstOrNull { it.optString("text").contains(query, ignoreCase = true) }
            ?: return@update false
        val kept = JSONArray()
        all.filter { it !== target }.forEach { kept.put(it) }
        root.put(list, kept)
        true
    }

    fun setTodoDone(id: String, done: Boolean) {
        update { root ->
            root.arr("todos").objects().firstOrNull { it.optString("id") == id }?.put("done", done)
            Unit
        }
    }

    /** Marks the first unfinished todo containing [query] as done. */
    fun markTodoDone(query: String): Boolean = update { root ->
        val target = root.arr("todos").objects().firstOrNull {
            !it.optBoolean("done") && it.optString("text").contains(query, ignoreCase = true)
        } ?: return@update false
        target.put("done", true)
        true
    }

    fun exportJson(): String = query { it.toString(2) }

    fun clearEverything() {
        synchronized(LOCK) { write(JSONObject()) }
    }

    private fun read(): JSONObject = try {
        JSONObject(file.readText())
    } catch (e: Exception) {
        JSONObject()
    }

    private fun write(root: JSONObject) {
        file.writeText(root.toString())
    }

    private fun <T> query(block: (JSONObject) -> T): T = synchronized(LOCK) {
        block(read())
    }

    private fun <T> update(block: (JSONObject) -> T): T = synchronized(LOCK) {
        val root = read()
        val result = block(root)
        write(root)
        result
    }

    private fun JSONObject.arr(key: String): JSONArray {
        optJSONArray(key)?.let { return it }
        val created = JSONArray()
        put(key, created)
        return created
    }

    private fun JSONArray.objects(): List<JSONObject> =
        (0 until length()).map { getJSONObject(it) }

    private fun newId(): String = UUID.randomUUID().toString().take(8)

    private fun now(): Long = System.currentTimeMillis()

    companion object {
        private val LOCK = Any()
        private const val MAX_CONVERSATIONS = 100
    }
}
