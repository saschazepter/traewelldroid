package de.hbch.traewelling.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import de.hbch.traewelling.data.model.AppPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_preferences")

private val DISPLAY_TAGS_IN_CARD = booleanPreferencesKey("display_tags_in_card")
private val DISPLAY_JOURNEY_NUMBER = booleanPreferencesKey("display_journey_number")
private val DISPLAY_DIVERGENT_STOP = booleanPreferencesKey("display_divergent_stop")
private val USE_SYSTEM_FONT = booleanPreferencesKey("use_system_font")
private val CUSTOM_TAGS_ENABLED = booleanPreferencesKey("custom_tags_enabled")


class AppPreferencesRepository(private val context: Context) {
    val appPreferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { preferences ->
        AppPreferences(
            displayTagsInCard = preferences[DISPLAY_TAGS_IN_CARD] ?: true,
            displayJourneyNumber = preferences[DISPLAY_JOURNEY_NUMBER] ?: true,
            displayDivergentStop = preferences[DISPLAY_DIVERGENT_STOP] ?: true,
            useSystemFont = preferences[USE_SYSTEM_FONT] ?: false,
            customTagsEnabled = preferences[CUSTOM_TAGS_ENABLED] ?: false
        )
    }

    suspend fun updateDisplayTagsInCard(newValue: Boolean) = update(DISPLAY_TAGS_IN_CARD, newValue)

    suspend fun updateDisplayJourneyNumber(newValue: Boolean) = update(DISPLAY_JOURNEY_NUMBER, newValue)

    suspend fun updateDisplayDivergentStop(newValue: Boolean) = update(DISPLAY_DIVERGENT_STOP, newValue)

    suspend fun updateUseSystemFont(newValue: Boolean) = update(USE_SYSTEM_FONT, newValue)

    suspend fun updateCustomTagsEnabled(newValue: Boolean) = update(CUSTOM_TAGS_ENABLED, newValue)

    private suspend fun update(key: Preferences.Key<Boolean>, newValue: Boolean) {
        context.dataStore.edit { it[key] = newValue }
    }


}