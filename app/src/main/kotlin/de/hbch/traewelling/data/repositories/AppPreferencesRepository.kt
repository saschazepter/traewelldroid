package de.hbch.traewelling.data.repositories

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import de.hbch.traewelling.data.models.AppPreferences
import de.hbch.traewelling.data.models.TagDefaultValues
import de.hbch.traewelling.ui.composables.OpenRailwayMapLayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

val Context.appPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "app_preferences",
    produceMigrations = { context -> listOf(AppPreferencesSecureStorageMigration(context)) },
)

internal val DISPLAY_TAGS_IN_CARD = booleanPreferencesKey("display_tags_in_card")
internal val DISPLAY_JOURNEY_NUMBER = booleanPreferencesKey("display_journey_number")
internal val DISPLAY_DIVERGENT_STOP = booleanPreferencesKey("display_divergent_stop")
internal val USE_SYSTEM_FONT = booleanPreferencesKey("use_system_font")
internal val CUSTOM_TAGS_ENABLED = booleanPreferencesKey("custom_tags_enabled")
internal val TAG_DEFAULT_VALUES = stringPreferencesKey("tag_default_values")
internal val HASHTAG = stringPreferencesKey("hashtag")
internal val ORM_LAYER = stringPreferencesKey("orm_layer")
internal val TRAVELYNX_AUTO_CHECKIN = booleanPreferencesKey("travelynx_auto_checkin")
internal val TRWL_AUTO_LOGIN = booleanPreferencesKey("trwl_auto_login")

class AppPreferencesRepository(private val context: Context) {
    val appPreferencesFlow: Flow<AppPreferences> = context.appPreferencesDataStore.data.map { preferences ->
        AppPreferences(
            displayTagsInCard = preferences[DISPLAY_TAGS_IN_CARD] ?: true,
            displayJourneyNumber = preferences[DISPLAY_JOURNEY_NUMBER] ?: true,
            displayDivergentStop = preferences[DISPLAY_DIVERGENT_STOP] ?: true,
            useSystemFont = preferences[USE_SYSTEM_FONT] ?: false,
            customTagsEnabled = preferences[CUSTOM_TAGS_ENABLED] ?: false,
            hashtag = preferences[HASHTAG] ?: "",
            ormLayer = preferences[ORM_LAYER]?.let { name ->
                OpenRailwayMapLayer.entries.firstOrNull { it.name == name }
            } ?: OpenRailwayMapLayer.STANDARD,
            travelynxAutoCheckin = preferences[TRAVELYNX_AUTO_CHECKIN] ?: false,
            trwlAutoLogin = preferences[TRWL_AUTO_LOGIN] ?: true,
        )
    }

    val tagDefaultValuesFlow: Flow<TagDefaultValues> = context.appPreferencesDataStore.data.map { preferences ->
        preferences[TAG_DEFAULT_VALUES]?.let { Json.decodeFromString<TagDefaultValues>(it) }
            ?: TagDefaultValues()
    }

    suspend fun updateDisplayTagsInCard(newValue: Boolean) = update(DISPLAY_TAGS_IN_CARD, newValue)

    suspend fun updateDisplayJourneyNumber(newValue: Boolean) =
        update(DISPLAY_JOURNEY_NUMBER, newValue)

    suspend fun updateDisplayDivergentStop(newValue: Boolean) =
        update(DISPLAY_DIVERGENT_STOP, newValue)

    suspend fun updateUseSystemFont(newValue: Boolean) = update(USE_SYSTEM_FONT, newValue)

    suspend fun updateCustomTagsEnabled(newValue: Boolean) = update(CUSTOM_TAGS_ENABLED, newValue)
    suspend fun updateHashtag(newValue: String) = update(HASHTAG, newValue)
    suspend fun updateOrmLayer(newValue: OpenRailwayMapLayer) =
        update(ORM_LAYER, newValue.name)

    suspend fun updateTravelynxAutoCheckin(newValue: Boolean) =
        update(TRAVELYNX_AUTO_CHECKIN, newValue)

    suspend fun updateTrwlAutoLogin(newValue: Boolean) = update(TRWL_AUTO_LOGIN, newValue)
    suspend fun updateTagDefaultValues(
        field: TagDefaultValues.Field, values: List<String>
    ) {
        context.appPreferencesDataStore.edit { preferences ->
            val current =
                preferences[TAG_DEFAULT_VALUES]?.let { Json.decodeFromString<TagDefaultValues>(it) }
                    ?: TagDefaultValues()
            val updated = current.withValues(field, values)
            preferences[TAG_DEFAULT_VALUES] = Json.encodeToString(updated)
        }
    }

    private suspend fun update(key: Preferences.Key<Boolean>, newValue: Boolean) {
        context.appPreferencesDataStore.edit { it[key] = newValue }
    }

    private suspend fun update(key: Preferences.Key<String>, newValue: String) {
        context.appPreferencesDataStore.edit { it[key] = newValue }
    }


}