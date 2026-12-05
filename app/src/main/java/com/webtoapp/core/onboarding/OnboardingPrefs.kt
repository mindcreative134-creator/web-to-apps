package com.webtoapp.core.onboarding

import android.annotation.SuppressLint
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.onboardingDataStore by preferencesDataStore(name = "onboarding_settings")

@SuppressLint("StaticFieldLeak")
class OnboardingPrefs(private val context: Context) {

    companion object {
        private val COMPLETED_KEY = booleanPreferencesKey("onboarding_completed")
        private val SEEN_HINTS_KEY = stringSetPreferencesKey("seen_route_hints")
        private val GUIDE_HINTS_ENABLED_KEY = booleanPreferencesKey("guide_hints_enabled")

        @Volatile
        private var instance: OnboardingPrefs? = null

        fun getInstance(context: Context): OnboardingPrefs {
            return instance ?: synchronized(this) {
                instance ?: OnboardingPrefs(context.applicationContext).also { instance = it }
            }
        }
    }

    val completedFlow: Flow<Boolean> = context.onboardingDataStore.data.map { prefs ->
        prefs[COMPLETED_KEY] ?: false
    }

    val seenRouteHintsFlow: Flow<Set<String>> = context.onboardingDataStore.data.map { prefs ->
        prefs[SEEN_HINTS_KEY] ?: emptySet()
    }

    val guideHintsEnabledFlow: Flow<Boolean> = context.onboardingDataStore.data.map { prefs ->
        prefs[GUIDE_HINTS_ENABLED_KEY] ?: true
    }

    suspend fun setCompleted(completed: Boolean) {
        context.onboardingDataStore.edit { it[COMPLETED_KEY] = completed }
    }

    suspend fun markHintSeen(routeKey: String) {
        context.onboardingDataStore.edit { prefs ->
            val current = prefs[SEEN_HINTS_KEY] ?: emptySet()
            prefs[SEEN_HINTS_KEY] = current + routeKey
        }
    }

    suspend fun resetAllHints() {
        context.onboardingDataStore.edit { prefs ->
            prefs[SEEN_HINTS_KEY] = emptySet()
            prefs[GUIDE_HINTS_ENABLED_KEY] = true
        }
    }

    suspend fun setGuideHintsEnabled(enabled: Boolean) {
        context.onboardingDataStore.edit { it[GUIDE_HINTS_ENABLED_KEY] = enabled }
    }
}
