package de.hbch.traewelling.ui.searchConnection

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.station.Station
import de.hbch.traewelling.api.models.trip.DeparturePage
import de.hbch.traewelling.api.safeApiCall
import de.hbch.traewelling.api.safeDataApiCall
import java.time.ZonedDateTime

class SearchConnectionViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    suspend fun searchConnections(
        stationId: Int,
        departureTime: ZonedDateTime,
        filterType: FilterType?
    ): ApiResult<DeparturePage> {
        return safeApiCall(reportError = false) {
            traewellingApi
                .travelService
                .getDeparturesAtStation(
                    stationId,
                    departureTime,
                    filterType?.filterQuery ?: ""
                )
        }
    }

    suspend fun setUserHomelandStation(
        stationId: Int
    ): Station? {
        return safeDataApiCall(logError = false) {
            traewellingApi.authService.setUserHomelandStation(stationId)
        }.getOrNull()
    }
}
