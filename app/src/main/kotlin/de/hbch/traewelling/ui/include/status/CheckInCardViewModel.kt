package de.hbch.traewelling.ui.include.status

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.safeUnitApiCall

class CheckInCardViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    suspend fun createFavorite(statusId: Int): Boolean {
        return safeUnitApiCall {
            traewellingApi.checkInService.createFavorite(statusId)
        }.isSuccess
    }

    suspend fun deleteFavorite(statusId: Int): Boolean {
        return safeUnitApiCall {
            traewellingApi.checkInService.deleteFavorite(statusId)
        }.isSuccess
    }

    suspend fun deleteStatus(statusId: Int): Boolean {
        return safeUnitApiCall {
            traewellingApi.checkInService.deleteStatus(statusId)
        }.isSuccess
    }
}
