package de.hbch.traewelling.ui.login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import de.hbch.traewelling.api.WebhookRelayApi
import de.hbch.traewelling.api.models.webhook.WebhookUserCreateRequest
import de.hbch.traewelling.api.safeApiCall

class LoginViewModel(application: Application) : AndroidViewModel(application) {
    suspend fun createWebhookUser(
        webhookUserCreateRequest: WebhookUserCreateRequest
    ): String? {
        return safeApiCall(reportError = false) {
            WebhookRelayApi.service.createWebhookUser(webhookUserCreateRequest)
        }.getOrNull()
    }
}
