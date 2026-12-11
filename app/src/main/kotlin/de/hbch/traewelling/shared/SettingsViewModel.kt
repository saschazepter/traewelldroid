package de.hbch.traewelling.shared

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.jcloquell.androidsecurestorage.SecureStorage
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.ApiErrorReporter
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.user.SaveUserSettings
import de.hbch.traewelling.api.models.user.UserSettings
import de.hbch.traewelling.api.safeDataApiCall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi
    val defaultTagValues: LiveData<Map<String, List<String>>>
        field = MutableLiveData<Map<String, List<String>>>(emptyMap())

    val displayTagsInCard: LiveData<Boolean>
        field = MutableLiveData(true)

    val displayJourneyNumber: LiveData<Boolean>
        field = MutableLiveData(true)

    val displayDivergentStop: LiveData<Boolean>
        field = MutableLiveData(true)

    val userSettings: LiveData<UserSettings?>
        field = MutableLiveData<UserSettings?>(null)

    val useSystemFont: LiveData<Boolean>
        field = MutableLiveData(false)

    val customTagsEnabled: LiveData<Boolean>
        field = MutableLiveData(false)

    fun loadSettings(context: Context) {
        val secureStorage = SecureStorage(context)

        displayTagsInCard.postValue(
            secureStorage.getObject(SharedValues.SS_DISPLAY_TAGS_IN_CARD, Boolean::class.java)
                ?: true
        )
        displayJourneyNumber.postValue(
            secureStorage.getObject(SharedValues.SS_DISPLAY_JOURNEY_NUMBER, Boolean::class.java)
                ?: true
        )
        displayDivergentStop.postValue(
            secureStorage.getObject(SharedValues.SS_DISPLAY_DIVERGENT_STOP, Boolean::class.java)
                ?: true
        )
        useSystemFont.postValue(
            secureStorage.getObject(SharedValues.SS_USE_SYSTEM_FONT, Boolean::class.java) ?: false
        )
        customTagsEnabled.postValue(
            secureStorage.getObject(SharedValues.SS_CUSTOM_TAGS_ENABLED, Boolean::class.java)
                ?: false
        )

        viewModelScope.launch(Dispatchers.IO) {
            getUserSettings()
        }
    }

    fun updateDisplayTagsInCard(context: Context, state: Boolean) {
        val secureStorage = SecureStorage(context)
        secureStorage.storeObject(SharedValues.SS_DISPLAY_TAGS_IN_CARD, state)
        displayTagsInCard.postValue(state)
    }

    fun updateDisplayJourneyNumber(context: Context, state: Boolean) {
        val secureStorage = SecureStorage(context)
        secureStorage.storeObject(SharedValues.SS_DISPLAY_JOURNEY_NUMBER, state)
        displayJourneyNumber.postValue(state)
    }

    fun updateDisplayDivergentStop(context: Context, state: Boolean) {
        val secureStorage = SecureStorage(context)
        secureStorage.storeObject(SharedValues.SS_DISPLAY_DIVERGENT_STOP, state)
        displayDivergentStop.postValue(state)
    }

    fun updateUseSystemFont(context: Context, state: Boolean) {
        val secureStorage = SecureStorage(context)
        secureStorage.storeObject(SharedValues.SS_USE_SYSTEM_FONT, state)
        useSystemFont.postValue(state)
    }

    fun updateCustomTagsEnabled(context: Context, state: Boolean) {
        val secureStorage = SecureStorage(context)
        secureStorage.storeObject(SharedValues.SS_CUSTOM_TAGS_ENABLED, state)
        customTagsEnabled.postValue(state)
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
