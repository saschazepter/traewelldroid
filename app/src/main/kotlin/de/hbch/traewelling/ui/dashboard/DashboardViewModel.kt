package de.hbch.traewelling.ui.dashboard

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.ApiError
import de.hbch.traewelling.api.ApiErrorReporter
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.alert.Alert
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.safeApiCall
import de.hbch.traewelling.api.safeDataApiCall
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    val checkIns = mutableStateListOf<Status>()
    val alerts = mutableStateListOf<Alert>()
    var isRefreshing = MutableLiveData(false)
    val loadError = MutableLiveData<ApiError?>(null)

    init {
        loadCheckIns(1)
        loadAlerts()
    }

    fun loadCheckIns(page: Int) {
        viewModelScope.launch {
            isRefreshing.postValue(true)
            loadError.postValue(null)
            try {
                when (
                    val result = safeApiCall(reportError = false) {
                        traewellingApi.checkInService.getPersonalDashboard(page)
                    }
                ) {
                    is ApiResult.Success -> {
                        checkIns.addAll(
                            result.data.data.filter { status -> checkIns.none { status.id == it.id } }
                        )
                    }
                    else -> {
                        result.errorOrNull()?.let { error ->
                            if (checkIns.isEmpty()) {
                                loadError.postValue(error)
                            } else {
                                ApiErrorReporter.report(error)
                            }
                        }
                    }
                }
            } finally {
                isRefreshing.postValue(false)
            }
        }
    }

    fun refresh() {
        checkIns.clear()
        alerts.clear()
        loadError.postValue(null)
        loadCheckIns(1)
        loadAlerts()
    }

    private fun loadAlerts() {
        viewModelScope.launch {
            safeDataApiCall(reportError = false) {
                traewellingApi.notificationService.getAlerts()
            }.getOrNull()?.let { alertList ->
                alerts.clear()
                alerts.addAll(alertList)
            }
        }
    }
}
