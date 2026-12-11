package de.hbch.traewelling.ui.selectDestination

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.trip.Trip
import de.hbch.traewelling.api.safeDataApiCall

class SelectDestinationViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    suspend fun getTrip(
        tripId: String,
        lineName: String
    ): ApiResult<Trip> {
        return safeDataApiCall(reportError = false) {
            traewellingApi.travelService.getTrip(tripId, lineName)
        }
    }
}
