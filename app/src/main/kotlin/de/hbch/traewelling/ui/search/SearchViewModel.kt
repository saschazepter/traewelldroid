package de.hbch.traewelling.ui.search

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.ApiError
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.station.Station
import de.hbch.traewelling.api.models.user.User
import de.hbch.traewelling.api.safeDataApiCall

class SearchViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    val searchError = MutableLiveData<ApiError?>(null)

    fun clearSearchError() {
        searchError.postValue(null)
    }

    suspend fun searchUsers(
        query: String,
        page: Int = 1
    ): List<User>? {
        val result = safeDataApiCall(logError = false, reportError = false) {
            traewellingApi.userService.searchUsers(query, page)
        }
        return when (result) {
            is ApiResult.Success -> {
                searchError.postValue(null)
                result.data
            }
            else -> {
                searchError.postValue(result.errorOrNull())
                null
            }
        }
    }

    suspend fun searchStations(
        query: String
    ): List<Station>? {
        val result = safeDataApiCall(logError = false, reportError = false) {
            traewellingApi.travelService.autoCompleteStationSearch(query)
        }
        return when (result) {
            is ApiResult.Success -> {
                searchError.postValue(null)
                result.data.sortedWith(compareBy(nullsLast()) { it.rl100 })
            }
            else -> {
                searchError.postValue(result.errorOrNull())
                null
            }
        }
    }

    suspend fun searchNearbyStation(
        location: Location
    ): Station? {
        return safeDataApiCall(logError = false) {
            traewellingApi.travelService.getNearbyStation(location.latitude, location.longitude)
        }.getOrNull()
    }
}
