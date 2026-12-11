package de.hbch.traewelling.ui.user

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.models.user.CreateTrustedUser
import de.hbch.traewelling.api.models.user.TrustedUser
import de.hbch.traewelling.api.safeDataApiCall
import de.hbch.traewelling.api.safeUnitApiCall
import java.time.ZonedDateTime

class TrustedUsersViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    suspend fun getTrustedUsers(): List<TrustedUser>? {
        return safeDataApiCall(logError = false) {
            traewellingApi.userService.getTrustedUsers()
        }.getOrNull()
    }

    suspend fun addTrustedUser(userId: Int, expiresAt: ZonedDateTime?): Boolean {
        return safeUnitApiCall(logError = false) {
            traewellingApi.userService.trustUser(CreateTrustedUser(userId, expiresAt))
        }.isSuccess
    }

    suspend fun removeTrustedUser(userId: Int): Boolean {
        return safeUnitApiCall(logError = false) {
            traewellingApi.userService.removeTrustedUser(userId)
        }.isSuccess
    }

    suspend fun getTrustingUsers(): List<TrustedUser>? {
        return safeDataApiCall(logError = false) {
            traewellingApi.userService.getTrustingUsers()
        }.getOrNull()
    }
}
