package com.yesmin.ai.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.voiceDataStore by preferencesDataStore(name = "yesmin_voice_settings")

data class VoiceSettings(
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val languageTag: String = "hi-IN",
    val voiceName: String? = null
)

class VoiceSettingsStore(private val context: Context) {

    private val rateKey = floatPreferencesKey("speech_rate")
    private val pitchKey = floatPreferencesKey("pitch")
    private val languageKey = stringPreferencesKey("language_tag")
    private val voiceKey = stringPreferencesKey("voice_name")

    val settings: Flow<VoiceSettings> = context.voiceDataStore.data.map { prefs ->
        VoiceSettings(
            speechRate = prefs[rateKey] ?: 1.0f,
            pitch = prefs[pitchKey] ?: 1.0f,
            languageTag = prefs[languageKey] ?: "hi-IN",
            voiceName = prefs[voiceKey]
        )
    }

    suspend fun setRate(value: Float) {
        context.voiceDataStore.edit { it[rateKey] = value }
    }

    suspend fun setPitch(value: Float) {
        context.voiceDataStore.edit { it[pitchKey] = value }
    }

    suspend fun setLanguage(tag: String) {
        context.voiceDataStore.edit { it[languageKey] = tag }
    }

    suspend fun setVoice(name: String?) {
        context.voiceDataStore.edit { prefs ->
            if (name == null) prefs.remove(voiceKey) else prefs[voiceKey] = name
        }
    }
}
