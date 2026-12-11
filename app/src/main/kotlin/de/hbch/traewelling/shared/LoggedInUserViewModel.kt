package de.hbch.traewelling.shared

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.map
import androidx.lifecycle.viewModelScope
import com.jcloquell.androidsecurestorage.SecureStorage
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.AuthManager
import de.hbch.traewelling.api.WebhookRelayApi
import de.hbch.traewelling.api.models.station.Station
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.models.status.StatusVisibility
import de.hbch.traewelling.api.models.user.User
import de.hbch.traewelling.api.safeDataApiCall
import de.hbch.traewelling.api.safeUnitApiCall
import de.hbch.traewelling.ui.login.LoginActivity
import de.hbch.traewelling.util.removeDynamicShortcuts
import kotlinx.coroutines.launch
import org.unifiedpush.android.connector.UnifiedPush

class LoggedInUserViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    private val _user = MutableLiveData<User?>()

    val user: LiveData<User?> get() = _user

    val username: LiveData<String>
        get() = _user.map { user ->
            user?.username ?: ""
        }
    val home: LiveData<Station?>
        get() = _user.map { user ->
            user?.home
        }

    val defaultStatusVisibility: StatusVisibility
        get() = _user.value?.defaultStatusVisibility ?: StatusVisibility.PUBLIC

    val currentStatus = MutableLiveData<Status?>(null)

    fun setHomelandStation(station: Station) {
        _user.value?.home = station
    }

    val loggedInUser: LiveData<User?> get() = _user

    private val _lastVisitedStations = MutableLiveData<List<Station>?>(null)
    val lastVisitedStations: LiveData<List<Station>?> get() = _lastVisitedStations

    fun getLoggedInUser() {
        viewModelScope.launch {
            when (
                val result = safeDataApiCall(logError = false, reportError = false) {
                    traewellingApi.authService.getLoggedInUser()
                }
            ) {
                is ApiResult.Success -> _user.postValue(result.data)
                is ApiResult.HttpError -> Log.e("UserViewModel", "HTTP ${result.code}: ${result.errorBody}")
                is ApiResult.NetworkError -> Log.e("UserViewModel", result.throwable.stackTraceToString())
            }
        }
    }

    suspend fun logout(): Boolean {
        return safeUnitApiCall(reportError = false) { traewellingApi.authService.logout() }.isSuccess
    }

    fun logoutWithRestart(context: Context) {
        val secureStorage = SecureStorage(context)
        val webhookUserId = secureStorage.getObject(SharedValues.SS_WEBHOOK_USER_ID, String::class.java)
        val webhookId = secureStorage.getObject(SharedValues.SS_TRWL_WEBHOOK_ID, Int::class.java)

        viewModelScope.launch {
            safeUnitApiCall(logError = false, reportError = false) {
                WebhookRelayApi.service.deleteWebhookUser(webhookUserId ?: "")
            }
            safeUnitApiCall(logError = false, reportError = false) {
                traewellingApi.authService.deleteWebhook(webhookId ?: -1)
            }
            logout()
            resetApplication(context)
        }
    }

    fun resetApplication(context: Context) {
        val secureStorage = SecureStorage(context)
        secureStorage.removeObject(SharedValues.SS_UP_ENDPOINT)
        secureStorage.removeObject(SharedValues.SS_WEBHOOK_USER_ID)
        secureStorage.removeObject(SharedValues.SS_JWT)
        secureStorage.removeObject(SharedValues.SS_NOTIFICATIONS_ENABLED)
        secureStorage.removeObject(SharedValues.SS_REFRESH_TOKEN)
        secureStorage.removeObject(SharedValues.SS_TRWL_WEBHOOK_ID)
        AuthManager.getInstance(context).logout()
        UnifiedPush.unregisterApp(context)
        context.removeDynamicShortcuts()
        context.startActivity(Intent(context, LoginActivity::class.java))
        (context as? Activity)?.finish()
    }

    fun getLastVisitedStations() {
        viewModelScope.launch {
            safeDataApiCall(reportError = false) { traewellingApi.authService.getLastVisitedStations() }
                .getOrNull()
                ?.let { _lastVisitedStations.postValue(it) }
        }
    }

    suspend fun updateCurrentStatus() {
        val status = safeDataApiCall(logError = false, reportError = false) {
            traewellingApi.checkInService.getOwnActiveStatus()
        }.getOrNull()
        currentStatus.postValue(status)
    }
}
