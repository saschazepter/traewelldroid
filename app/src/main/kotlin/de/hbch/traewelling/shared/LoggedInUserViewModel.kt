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
import de.hbch.traewelling.data.repositories.SecretsRepository
import de.hbch.traewelling.ui.login.LoginActivity
import de.hbch.traewelling.util.removeDynamicShortcuts
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.unifiedpush.android.connector.UnifiedPush

class LoggedInUserViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    val user: LiveData<User?> get() = loggedInUser

    val username: LiveData<String>
        get() = loggedInUser.map { user ->
            user?.username ?: ""
        }
    val home: LiveData<Station?>
        get() = loggedInUser.map { user ->
            user?.home
        }

    val defaultStatusVisibility: StatusVisibility
        get() = loggedInUser.value?.defaultStatusVisibility ?: StatusVisibility.PUBLIC

    val currentStatus = MutableLiveData<Status?>(null)

    fun setHomelandStation(station: Station) {
        loggedInUser.value?.home = station
    }

    val loggedInUser: LiveData<User?>
        field = MutableLiveData<User?>()

    val lastVisitedStations: LiveData<List<Station>?>
        field = MutableLiveData<List<Station>?>(null)

    fun getLoggedInUser() {
        viewModelScope.launch {
            when (
                val result = safeDataApiCall(logError = false, reportError = false) {
                    traewellingApi.authService.getLoggedInUser()
                }
            ) {
                is ApiResult.Success -> loggedInUser.postValue(result.data)
                is ApiResult.HttpError -> Log.e(
                    "UserViewModel",
                    "HTTP ${result.code}: ${result.errorBody}"
                )

                is ApiResult.NetworkError -> Log.e(
                    "UserViewModel",
                    result.throwable.stackTraceToString()
                )
            }
        }
    }

    suspend fun logout(): Boolean {
        return safeUnitApiCall(reportError = false) { traewellingApi.authService.logout() }.isSuccess
    }

    suspend fun logoutWithRestart(context: Context) {
        val secretsRepository = SecretsRepository(context)
        val secrets = secretsRepository.secretsFlow().first()
        val webhookUserId = secrets.webhookUserId
        val webhookId = secrets.trwlWebhookId

        safeUnitApiCall(logError = false, reportError = false) {
            WebhookRelayApi.service.deleteWebhookUser(webhookUserId)
        }
        safeUnitApiCall(logError = false, reportError = false) {
            traewellingApi.authService.deleteWebhook(webhookId)
        }
        logout()
        resetApplication(context)

    }

    suspend fun resetApplication(context: Context) {
        val secretsRepository = SecretsRepository(context)
        secretsRepository.resetApplication()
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
                ?.let { lastVisitedStations.postValue(it) }
        }
    }

    suspend fun updateCurrentStatus() {
        val status = safeDataApiCall(logError = false, reportError = false) {
            traewellingApi.checkInService.getOwnActiveStatus()
        }.getOrNull()
        currentStatus.postValue(status)
    }
}
