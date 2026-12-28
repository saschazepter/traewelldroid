package de.hbch.traewelling.ui.statusDetail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.polyline.FeatureCollection
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.models.status.StatusV2
import de.hbch.traewelling.api.models.trip.Trip
import de.hbch.traewelling.api.models.user.User
import de.hbch.traewelling.api.safeDataApiCall

class StatusDetailViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    suspend fun getStatusById(statusId: Int): ApiResult<Status> {
        return safeDataApiCall(reportError = false) {
            traewellingApi.checkInService.getStatusById(statusId)
        }
    }

    suspend fun getStatusV2ByUuid(uuid: String): StatusV2? {
        if (uuid.isBlank()) return null
        return safeDataApiCall(logError = false, reportError = false) {
            traewellingApi.statusV2Service.getStatusByUuid(uuid = uuid, withIdentifiers = true)
        }.getOrNull()
    }

    suspend fun getPolylineForStatus(statusId: Int): FeatureCollection? {
        return safeDataApiCall(reportError = false) {
            traewellingApi.checkInService.getPolylinesForStatuses(listOf(statusId).joinToString(","))
        }.getOrNull()
    }

    suspend fun getLikesForStatus(statusId: Int): List<User>? {
        return safeDataApiCall(logError = false, reportError = false) {
            traewellingApi.checkInService.getLikesForStatusById(statusId)
        }.getOrNull()
    }

    suspend fun getStatusesForTrip(
        tripId: ULong,
        currentStatusId: Int
    ): List<Status> {
        val statusesInTrip = safeDataApiCall(logError = false, reportError = false) {
            traewellingApi.checkInService.getStatusesForTripId(tripId)
        }.getOrNull()
        return statusesInTrip?.filter { it.id != currentStatusId } ?: emptyList()
    }

    suspend fun getTripForStatus(
        hafasTripId: String,
        lineName: String
    ): Trip? {
        if (hafasTripId.isBlank() || lineName.isBlank()) return null
        return safeDataApiCall(logError = false, reportError = false) {
            traewellingApi.travelService.getTrip(hafasTripId, lineName)
        }.getOrNull()
    }
}
