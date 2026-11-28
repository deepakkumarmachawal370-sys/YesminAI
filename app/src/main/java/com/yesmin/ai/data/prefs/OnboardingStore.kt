package com.yesmin.ai.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.yesminDataStore by preferencesDataStore(name = "yesmin_prefs")

class OnboardingStore(private val context: Context) {

    private val onboardingKey = booleanPreferencesKey("onboarding_done")

    val onboardingDone: Flow<Boolean> =
        context.yesminDataStore.data.map { prefs -> prefs[onboardingKey] ?: false }

    suspend fun setOnboardingDone(done: Boolean) {
        context.yesminDataStore.edit { prefs -> prefs[onboardingKey] = done }
    }
}
