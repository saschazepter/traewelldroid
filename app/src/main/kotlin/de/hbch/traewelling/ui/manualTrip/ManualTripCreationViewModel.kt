package de.hbch.traewelling.ui.manualTrip

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.models.polyline.Feature
import de.hbch.traewelling.api.models.trip.CreateManualTripRequest
import de.hbch.traewelling.api.models.trip.Operator
import de.hbch.traewelling.api.models.trip.PreviewManualTripPolylineRequest
import de.hbch.traewelling.api.models.trip.Trip
import de.hbch.traewelling.api.safeDataApiCall

class ManualTripCreationViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    suspend fun getOperators(query: String): List<Operator>? {
        return safeDataApiCall {
            traewellingApi.checkInService.getOperators(query)
        }.getOrNull()
    }

    suspend fun requestPolylinePreview(
        request: PreviewManualTripPolylineRequest
    ): Feature? {
        return safeDataApiCall {
            traewellingApi.travelService.previewPolylineForManualTrip(request)
        }.getOrNull()
    }

    suspend fun createManualTrip(request: CreateManualTripRequest): Trip? {
        return safeDataApiCall {
            traewellingApi.travelService.createManualTrip(request)
        }.getOrNull()
    }
}
