package de.hbch.traewelling.shared

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.ApiErrorReporter
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.user.SaveUserSettings
import de.hbch.traewelling.api.models.user.UserSettings
import de.hbch.traewelling.api.safeDataApiCall
import de.hbch.traewelling.data.AppPreferencesRepository
import de.hbch.traewelling.data.models.AppPreferences
import de.hbch.traewelling.data.models.TagDefaultValues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi
    private val appPreferencesRepository = AppPreferencesRepository(application)
    val appPreferences: StateFlow<AppPreferences> =
        appPreferencesRepository.appPreferencesFlow.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = AppPreferences.getDefaultInstance()
            )

    val displayTagsInCard = appPreferences.map { it.displayTagsInCard }.asLiveData()
    val displayJourneyNumber = appPreferences.map { it.displayJourneyNumber }.asLiveData()
    val displayDivergentStop = appPreferences.map { it.displayDivergentStop }.asLiveData()
    val useSystemFont = appPreferences.map { it.useSystemFont }.asLiveData()
    val customTagsEnabled = appPreferences.map { it.customTagsEnabled }.asLiveData()

    val tagDefaultValues: LiveData<TagDefaultValues> =
        appPreferencesRepository.tagDefaultValuesFlow.asLiveData()

    val userSettings: LiveData<UserSettings?>
        field = MutableLiveData<UserSettings?>(null)


    fun loadSettings() {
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

    fun updateTagDefaultValues(field: TagDefaultValues.Field, values: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            appPreferencesRepository.updateTagDefaultValues(field, values)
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
