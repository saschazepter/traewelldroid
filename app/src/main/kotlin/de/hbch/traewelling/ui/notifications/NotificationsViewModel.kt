package de.hbch.traewelling.ui.notifications

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.notifications.Notification
import de.hbch.traewelling.api.models.notifications.NotificationPage
import de.hbch.traewelling.api.safeApiCall
import de.hbch.traewelling.api.safeDataApiCall
import de.hbch.traewelling.api.safeUnitApiCall

class NotificationsViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    suspend fun getUnreadNotificationCount(): Int? {
        return safeDataApiCall(reportError = false) {
            traewellingApi.notificationService.getUnreadNotificationsCount()
        }.getOrNull()
    }

    suspend fun getNotifications(page: Int): ApiResult<NotificationPage> {
        return safeApiCall(reportError = false) {
            traewellingApi.notificationService.getNotifications(page)
        }
    }

    suspend fun markAsRead(id: String): Notification? {
        return safeDataApiCall {
            traewellingApi.notificationService.markAsRead(id)
        }.getOrNull()
    }

    suspend fun markAsUnread(id: String): Notification? {
        return safeDataApiCall {
            traewellingApi.notificationService.markAsUnread(id)
        }.getOrNull()
    }

    suspend fun markAllAsRead(): Boolean {
        return safeUnitApiCall {
            traewellingApi.notificationService.markAllAsRead()
        }.isSuccess
    }
}
