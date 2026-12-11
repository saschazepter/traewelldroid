package de.hbch.traewelling.ui.user

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.ApiError
import de.hbch.traewelling.api.ApiErrorReporter
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.models.user.User
import de.hbch.traewelling.api.safeApiCall
import de.hbch.traewelling.api.safeDataApiCall
import de.hbch.traewelling.api.safeUnitApiCall
import kotlinx.coroutines.launch

class UserStatusViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    val checkIns = mutableStateListOf<Status>()
    val user = MutableLiveData<User?>(null)
    var isRefreshing = MutableLiveData(false)
    val loadError = MutableLiveData<ApiError?>(null)

    fun loadUser(
        username: String?,
        searchRequired: Boolean = false
    ) {
        if (username == null) return
        if (searchRequired) {
            searchForUser(username)
            return
        }
        viewModelScope.launch {
            isRefreshing.postValue(true)
            loadError.postValue(null)
            var delegatedToSearch = false
            try {
                when (
                    val result = safeDataApiCall(reportError = false) {
                        traewellingApi.userService.getUser(username)
                    }
                ) {
                    is ApiResult.Success -> {
                        user.postValue(result.data)
                        resetStatusesForUser(result.data.username)
                    }
                    is ApiResult.HttpError -> {
                        if (result.code == 403) {
                            delegatedToSearch = true
                            searchForUser(username)
                        } else {
                            handleLoadError(result.errorOrNull())
                        }
                    }
                    is ApiResult.NetworkError -> handleLoadError(result.errorOrNull())
                }
            } finally {
                if (!delegatedToSearch) {
                    isRefreshing.postValue(false)
                }
            }
        }
    }

    fun searchForUser(username: String) {
        viewModelScope.launch {
            isRefreshing.postValue(true)
            loadError.postValue(null)
            try {
                when (
                    val result = safeDataApiCall(reportError = false) {
                        traewellingApi.userService.searchUsers(username)
                    }
                ) {
                    is ApiResult.Success -> {
                        val respUsers = result.data
                        if (respUsers.isNotEmpty() && respUsers[0].username == username) {
                            user.postValue(respUsers[0])
                        }
                    }
                    else -> handleLoadError(result.errorOrNull())
                }
            } finally {
                isRefreshing.postValue(false)
            }
        }
    }

    private fun handleLoadError(error: ApiError?) {
        error ?: return
        if (user.value == null) {
            loadError.postValue(error)
        } else {
            ApiErrorReporter.report(error)
        }
    }

    fun loadStatusesForUser(
        username: String = user.value?.username ?: "",
        page: Int = 1
    ) {
        viewModelScope.launch {
            isRefreshing.postValue(true)
            try {
                safeApiCall {
                    traewellingApi.checkInService.getStatusesForUser(username, page)
                }.getOrNull()?.let { statusPage ->
                    checkIns.addAll(statusPage.data)
                }
            } finally {
                isRefreshing.postValue(false)
            }
        }
    }

    fun resetStatusesForUser(
        username: String? = user.value?.username ?: "",
    ) {
        if (username != null) {
            checkIns.clear()
            loadStatusesForUser(username, 1)
        }
    }

    fun handleFollowButton() {
        user.value?.let { userValue ->
            if (userValue.following)
                unfollowUser(userValue.id)
            else
                followUser(userValue.id)
        }
    }

    fun handleMuteButton() {
        user.value?.let { userValue ->
            if (userValue.muted)
                unmuteUser(userValue.id)
            else
                muteUser(userValue.id)
        }
    }

    private fun followUser(userId: Int) {
        viewModelScope.launch {
            if (safeUnitApiCall { traewellingApi.userService.followUser(userId) }.isSuccess) {
                user.postValue(user.value?.let {
                    val hasPrivateProfile = it.privateProfile
                    it.copy(following = !hasPrivateProfile, followRequestPending = hasPrivateProfile)
                })
            }
        }
    }

    private fun unfollowUser(userId: Int) {
        viewModelScope.launch {
            if (safeUnitApiCall { traewellingApi.userService.unfollowUser(userId) }.isSuccess) {
                user.postValue(user.value?.copy(following = false))
            }
        }
    }

    private fun muteUser(userId: Int) {
        viewModelScope.launch {
            if (safeUnitApiCall { traewellingApi.userService.muteUser(userId) }.isSuccess) {
                user.postValue(user.value?.copy(muted = true))
            }
        }
    }

    private fun unmuteUser(userId: Int) {
        viewModelScope.launch {
            if (safeUnitApiCall { traewellingApi.userService.unmuteUser(userId) }.isSuccess) {
                user.postValue(user.value?.copy(muted = false))
            }
        }
    }
}
