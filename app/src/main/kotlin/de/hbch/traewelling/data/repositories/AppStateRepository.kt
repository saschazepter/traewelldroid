package de.hbch.traewelling.data.repositories

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import de.hbch.traewelling.data.models.AppState
import de.hbch.traewelling.widget.models.WidgetStationsState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

val Context.appStateDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "app_state",
    produceMigrations = { context -> listOf(AppStateSecureStorageMigration(context)) },
)

internal val CHECK_IN_COUNT = intPreferencesKey("check_in_count")
internal val WIDGET_STATION_STATE = stringPreferencesKey("widget_station_state")

class AppStateRepository(private val context: Context) {
    val appStateFlow: Flow<AppState> = context.appStateDataStore.data.map { preferences ->
        AppState(
            checkInCount = preferences[CHECK_IN_COUNT] ?: 0,
            widgetStationState = preferences[WIDGET_STATION_STATE]?.let {
                Json.decodeFromString<WidgetStationsState>(it)
            } ?: WidgetStationsState(emptyList()),
        )
    }


    suspend fun incrementCheckInCount() {
        context.appStateDataStore.edit { preferences ->
            preferences[CHECK_IN_COUNT] = (preferences[CHECK_IN_COUNT] ?: 0) + 1
        }
    }

    suspend fun updateWidgetStationState(newValue: WidgetStationsState) {
        context.appStateDataStore.edit { preferences ->
            preferences[WIDGET_STATION_STATE] = Json.encodeToString(newValue)
        }
    }

}