package de.hbch.traewelling.shared

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jcloquell.androidsecurestorage.SecureStorage
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.ApiErrorReporter
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.user.SaveUserSettings
import de.hbch.traewelling.api.models.user.UserSettings
import de.hbch.traewelling.api.safeDataApiCall
import de.hbch.traewelling.data.AppPreferencesRepository
import de.hbch.traewelling.data.model.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi
    private val appPreferencesRepository = AppPreferencesRepository(application)
    val appPreferences: StateFlow<AppPreferences> =
        appPreferencesRepository.appPreferencesFlow.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = AppPreferences.getDefaultInstance()
            )

    val defaultTagValues: LiveData<Map<String, List<String>>>
        field = MutableLiveData<Map<String, List<String>>>(emptyMap())

    val userSettings: LiveData<UserSettings?>
        field = MutableLiveData<UserSettings?>(null)


    fun loadSettings(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            getUserSettings()
        }
    }

    fun updateDisplayTagsInCard(newValue: Boolean) {
        viewModelScope.launch {
            appPreferencesRepository.updateDisplayTagsInCard(newValue)
        }
    }

    fun updateDisplayJourneyNumber(newValue: Boolean) {
        viewModelScope.launch {
            appPreferencesRepository.updateDisplayJourneyNumber(newValue)
        }
    }

    fun updateDisplayDivergentStop(newValue: Boolean) {
        viewModelScope.launch {
            appPreferencesRepository.updateDisplayDivergentStop(newValue)
        }
    }

    fun updateUseSystemFont(newValue: Boolean) {
        viewModelScope.launch {
            appPreferencesRepository.updateUseSystemFont(newValue)
        }
    }

    fun updateCustomTagsEnabled(newValue: Boolean) {
        viewModelScope.launch {
            appPreferencesRepository.updateCustomTagsEnabled(newValue)
        }
    }

    suspend fun loadDefaultTagValues(context: Context, key: String) {
        val values = withContext(Dispatchers.IO) {
            SecureStorage(context).getObject(key, Array<String>::class.java)?.toList()
                ?: emptyList()
        }
        val currentValues = defaultTagValues.value.orEmpty().toMutableMap()
        currentValues[key] = values
        defaultTagValues.postValue(currentValues)
    }

    fun updateDefaultTagValues(context: Context, key: String, values: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            SecureStorage(context).storeObject(key = key, objectToStore = values)
            val currentValues = defaultTagValues.value.orEmpty().toMutableMap()
            currentValues[key] = values
            defaultTagValues.postValue(currentValues)
        }
    }

    suspend fun getUserSettings() {
        val settings = safeDataApiCall(logError = false) {
            traewellingApi.userService.getUserSettings()
        }.getOrNull()
        userSettings.postValue(settings)
    }

    suspend fun saveUserSettings(settings: SaveUserSettings): ApiResult<UserSettings> {
        val result = safeDataApiCall(reportError = false) {
            traewellingApi.userService.saveUserSettings(settings)
        }
        when (result) {
            is ApiResult.Success -> userSettings.postValue(result.data)
            is ApiResult.HttpError -> {
                if (result.code != 422) {
                    result.errorOrNull()?.let(ApiErrorReporter::report)
                }
            }

            is ApiResult.NetworkError -> result.errorOrNull()?.let(ApiErrorReporter::report)
        }
        return result
    }
}
