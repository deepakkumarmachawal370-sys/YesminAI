package com.yesmin.ai.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.yesmin.ai.core.security.KeystoreCrypto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

const val DEFAULT_SYSTEM_PROMPT =
    "Tum YESMIN ho, ek friendly, caring aur thodi playful female AI assistant. " +
        "User ki language (Hindi, Hinglish ya English) mein naturally baat karo. " +
        "Jawab chhote aur saaf rakho. Kisi bhi sensitive kaam se pehle user se confirm karo."

private val Context.aiDataStore by preferencesDataStore(name = "yesmin_ai_settings")

/** Settings shown in the UI. The API key itself is never included here. */
data class AiSettings(
    val hasApiKey: Boolean = false,
    val model: String = "",
    val temperature: Float = 0.7f,
    val systemPrompt: String = DEFAULT_SYSTEM_PROMPT
)

class AiSettingsStore(private val context: Context) {

    private val apiKeyKey = stringPreferencesKey("gemini_api_key_enc")
    private val modelKey = stringPreferencesKey("gemini_model")
    private val temperatureKey = floatPreferencesKey("temperature")
    private val systemPromptKey = stringPreferencesKey("system_prompt")

    val settings: Flow<AiSettings> = context.aiDataStore.data.map { prefs ->
        AiSettings(
            hasApiKey = !prefs[apiKeyKey].isNullOrBlank(),
            model = prefs[modelKey] ?: "",
            temperature = prefs[temperatureKey] ?: 0.7f,
            systemPrompt = prefs[systemPromptKey] ?: DEFAULT_SYSTEM_PROMPT
        )
    }

    suspend fun saveApiKey(key: String) {
        val encrypted = KeystoreCrypto.encrypt(key)
        context.aiDataStore.edit { prefs -> prefs[apiKeyKey] = encrypted }
    }

    suspend fun clearApiKey() {
        context.aiDataStore.edit { prefs -> prefs.remove(apiKeyKey) }
    }

    /** Decrypts the API key only when it is needed for a network call. */
    suspend fun readApiKey(): String? {
        val encrypted = context.aiDataStore.data.first()[apiKeyKey] ?: return null
        return runCatching { KeystoreCrypto.decrypt(encrypted) }.getOrNull()
    }

    suspend fun setModel(model: String) {
        context.aiDataStore.edit { prefs -> prefs[modelKey] = model }
    }

    suspend fun setTemperature(value: Float) {
        context.aiDataStore.edit { prefs -> prefs[temperatureKey] = value }
    }

    suspend fun setSystemPrompt(prompt: String) {
        context.aiDataStore.edit { prefs -> prefs[systemPromptKey] = prompt }
    }
}
