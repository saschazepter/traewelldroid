package de.hbch.traewelling.ui.activeCheckins

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.ApiError
import de.hbch.traewelling.api.ApiErrorReporter
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.safeApiCall
import kotlinx.coroutines.launch

class ActiveCheckinsViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    val isRefreshing = MutableLiveData(false)
    val checkIns = mutableStateListOf<Status>()
    val loadError = MutableLiveData<ApiError?>(null)

    init {
        getActiveCheckins()
    }

    fun getActiveCheckins() {
        viewModelScope.launch {
            isRefreshing.postValue(true)
            loadError.postValue(null)
            try {
                when (
                    val result = safeApiCall(reportError = false) {
                        traewellingApi.checkInService.getStatuses()
                    }
                ) {
                    is ApiResult.Success -> {
                        checkIns.clear()
                        checkIns.addAll(result.data.data)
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
}
