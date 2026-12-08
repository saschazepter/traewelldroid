package de.hbch.traewelling.ui.followers

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.models.user.User
import kotlinx.coroutines.launch

class ManageFollowersViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    val followersState = FollowersListState(::getFollowers)
    val followingsState = FollowersListState(::getFollowings)
    val followRequestsState = FollowersListState(::getFollowRequests)

    fun loadInitial(state: FollowersListState) {
        if (!state.hasLoaded && !state.isLoading) {
            loadPage(state, 1)
        }
    }

    fun loadNextPage(state: FollowersListState) {
        if (state.hasLoaded && !state.isLoading && state.hasMore) {
            loadPage(state, state.currentPage + 1)
        }
    }

    fun refresh(state: FollowersListState) {
        if (state.isLoading) {
            state.refreshPending = true
        } else {
            loadPage(state, 1)
        }
    }

    private fun loadPage(state: FollowersListState, page: Int) {
        state.isLoading = true
        if (page == 1) {
            state.clearUsers()
            state.hasMore = true
        }

        viewModelScope.launch {
            try {
                val nextPage = state.loadPage(page)
                val existingIds = state.users.mapTo(HashSet()) { it.id }
                val newUsers = nextPage.filter { it.id !in existingIds }
                state.hasMore = newUsers.isNotEmpty()
                state.addUsers(newUsers)
                state.currentPage = page
                state.hasLoaded = true
            } finally {
                state.isLoading = false
                if (state.refreshPending) {
                    state.refreshPending = false
                    loadPage(state, 1)
                }
            }
        }
    }

    suspend fun getFollowers(page: Int = 1): List<User> {
        val users = try {
            val response = traewellingApi.userService.getFollowers(page)
            response.body()?.data ?: listOf()
        } catch (_: Exception) {
            listOf()
        }

        return users
    }

    suspend fun removeFollower(userId: Int): Boolean {
        val success = try {
            val response = traewellingApi.userService.removeFollower(userId)
            response.isSuccessful
        } catch (ex: Exception) {
            Log.e("Error", ex.message ?: "")
            false
        }
        if (success) {
            followersState.removeUser(userId)
        }
        return success
    }

    suspend fun getFollowings(page: Int = 1): List<User> {
        val users = try {
            val response = traewellingApi.userService.getFollowings(page)
            response.body()?.data ?: listOf()
        } catch (_: Exception) {
            listOf()
        }

        return users
    }

    suspend fun unfollowUser(userId: Int): Boolean {
        val success = try {
            val response = traewellingApi.userService.removeFollowing(userId)
            response.isSuccessful
        } catch (ex: Exception) {
            Log.e("Error", ex.message ?: "")
            false
        }
        if (success) {
            followingsState.removeUser(userId)
        }
        return success
    }

    suspend fun getFollowRequests(page: Int = 1): List<User> {
        return try {
            val response = traewellingApi.userService.getFollowRequests(page)
            response.body()?.data ?: listOf()
        } catch (_: Exception) {
            listOf()
        }
    }

    suspend fun acceptFollowRequest(userId: Int): Boolean {
        val success = try {
            val response = traewellingApi.userService.acceptFollowRequest(userId)
            response.isSuccessful
        } catch (ex: Exception) {
            Log.e("Error", ex.message ?: "")
            false
        }
        if (success) {
            followRequestsState.removeUser(userId)
            followersState.hasLoaded = false
        }
        return success
    }

    suspend fun declineFollowRequest(userId: Int): Boolean {
        val success = try {
            val response = traewellingApi.userService.declineFollowRequest(userId)
            response.isSuccessful
        } catch (ex: Exception) {
            Log.e("Error", ex.message ?: "")
            false
        }
        if (success) {
            followRequestsState.removeUser(userId)
        }
        return success
    }
}

class FollowersListState internal constructor(
    internal val loadPage: suspend (Int) -> List<User>
) {
    val users: List<User>
        field = mutableStateListOf<User>()

    internal fun clearUsers() {
        users.clear()
    }

    internal fun addUsers(users: List<User>) {
        this.users.addAll(users)
    }

    internal fun removeUser(userId: Int) {
        users.removeAll { it.id == userId }
    }

    var isLoading by mutableStateOf(false)
        internal set
    var hasMore by mutableStateOf(true)
        internal set
    internal var hasLoaded = false
    internal var currentPage = 0
    internal var refreshPending = false
}
