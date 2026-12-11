package de.hbch.traewelling.ui.statistics

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.ApiError
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.statistics.DailyStatistics
import de.hbch.traewelling.api.models.statistics.PersonalStatistics
import de.hbch.traewelling.api.safeDataApiCall
import de.hbch.traewelling.events.UnauthorizedEvent
import kotlinx.coroutines.launch
import org.greenrobot.eventbus.EventBus
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone

class StatisticsViewModel(application: Application) : AndroidViewModel(application) {
    private val traewellingApi = (application as TraewelldroidApplication).traewellingApi

    val dateRange = MutableLiveData<Pair<LocalDate, LocalDate>>()
    val statistics = MutableLiveData<PersonalStatistics?>()
    val loadError = MutableLiveData<ApiError?>(null)

    init {
        dateRange.postValue(initDateRange())
    }

    private fun initDateRange(): Pair<LocalDate, LocalDate> {
        val startDate = LocalDate.now().withDayOfMonth(1)
        val endDate = LocalDate.now()

        return Pair(startDate, endDate)
    }

    fun getPersonalStatisticsForSelectedTimeRange() {
        val range = dateRange.value ?: initDateRange()
        dateRange.postValue(range)

        val from = range.first.atStartOfDay(ZoneId.systemDefault())
        val until = range.second.atStartOfDay(ZoneId.systemDefault()).withHour(23).withMinute(59).withSecond(59)

        viewModelScope.launch {
            loadError.postValue(null)
            when (
                val result = safeDataApiCall(reportError = false) {
                    traewellingApi.statisticsService.getPersonalStatistics(from, until)
                }
            ) {
                is ApiResult.Success -> statistics.postValue(result.data)
                is ApiResult.HttpError -> {
                    if (result.code == 403) {
                        EventBus.getDefault().post(UnauthorizedEvent())
                    } else {
                        loadError.postValue(result.errorOrNull())
                    }
                }
                is ApiResult.NetworkError -> loadError.postValue(result.errorOrNull())
            }
        }
    }

    suspend fun getDailyStatistics(date: String): ApiResult<DailyStatistics> {
        return safeDataApiCall(reportError = false) {
            traewellingApi.statisticsService.getDailyStatistics(
                date = date,
                polylines = true,
                timezone = TimeZone.getDefault().id
            )
        }
    }
}
