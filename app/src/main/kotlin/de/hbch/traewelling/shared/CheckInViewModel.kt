package de.hbch.traewelling.shared

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.AuthManager
import de.hbch.traewelling.api.models.event.Event
import de.hbch.traewelling.api.models.status.TrwlCheckInRequest
import de.hbch.traewelling.api.models.status.TrwlCheckInResponse
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.models.status.StatusBusiness
import de.hbch.traewelling.api.models.status.StatusVisibility
import de.hbch.traewelling.api.models.status.TrwlCheckInUpdateRequest
import de.hbch.traewelling.api.models.trip.MotisTravelType
import de.hbch.traewelling.api.models.trip.ProductType
import de.hbch.traewelling.api.models.user.TrustedUser
import de.hbch.traewelling.api.safeDataApiCall
import de.hbch.traewelling.data.repositories.SecretsRepository
import de.hbch.traewelling.providers.checkin.CheckInResponse
import de.hbch.traewelling.providers.checkin.CheckInResult
import de.hbch.traewelling.providers.checkin.traewelling.TrwlCheckInProvider
import de.hbch.traewelling.providers.checkin.travelynx.TravelynxCheckInProvider
import de.hbch.traewelling.providers.checkin.travelynx.models.TravelynxCheckInRequest
import kotlinx.coroutines.flow.first
import java.time.ZonedDateTime

class CheckInViewModel(application: Application) : AndroidViewModel(application) {
    private var traewellingApi = (application as TraewelldroidApplication).traewellingApi
    private val secretsRepository = SecretsRepository(application)
    val trwlProvider: TrwlCheckInProvider = TrwlCheckInProvider(AuthManager.getInstance(application))
    val travelynxProvider: TravelynxCheckInProvider = TravelynxCheckInProvider()

    var lineName: String = ""
    var lineId: String? = null
    var lineColor: String? = null
    var textColor: String? = null
    var tripId: String = ""
    var originId: Int = 0
    var destinationId: Int = 0
    var origin: String = ""
    var destination: String = ""
    var tripDestination: String = ""
    var originEvaIdentifier: Long? = null
    var destinationEvaIdentifier: Long? = null
    var departureTime: ZonedDateTime? = null
    var departureTimeReal: ZonedDateTime? = null
    var manualDepartureTime: ZonedDateTime? = null
    var arrivalTime: ZonedDateTime? = null
    var arrivalTimeReal: ZonedDateTime? = null
    var manualArrivalTime: ZonedDateTime? = null
    val message = MutableLiveData<String>()
    val toot = MutableLiveData(false)
    val chainToot = MutableLiveData(false)
    val statusVisibility = MutableLiveData(StatusVisibility.PUBLIC)
    val statusBusiness = MutableLiveData(StatusBusiness.PRIVATE)
    val event = MutableLiveData<Event?>()
    var category: ProductType = ProductType.ALL
    var travelType: MotisTravelType? = null
    var trwlCheckInResponse: CheckInResponse<TrwlCheckInResponse>? = null
    var travelynxCheckInResponse: CheckInResponse<Unit>? = null
    var forceCheckIn: Boolean = false
    var editStatusId: Int = 0
    var coTravellers = MutableLiveData(listOf<TrustedUser>())

    init {
        reset()
    }

    fun reset() {
        manualArrivalTime = null
        manualDepartureTime = null
        arrivalTime = null
        arrivalTimeReal = null
        tripId = ""
        lineName = ""
        lineId = null
        lineColor = null
        departureTime = null
        departureTimeReal = null
        message.value = ""
        origin = ""
        destination = ""
        tripDestination = ""
        originId = 0
        destinationId = 0
        originEvaIdentifier = null
        destinationEvaIdentifier = null
        toot.value = false
        chainToot.value = false
        statusVisibility.postValue(StatusVisibility.PUBLIC)
        statusBusiness.postValue(StatusBusiness.PRIVATE)
        event.postValue(null)
        trwlCheckInResponse = null
        travelynxCheckInResponse = null
        forceCheckIn = false
        editStatusId = 0
        category = ProductType.ALL
        travelType = null
        coTravellers.postValue(listOf())
    }

    suspend fun forceCheckIn(
        onCheckedIn: suspend (Boolean) -> Unit = { }
    ) {
        forceCheckIn = true
        checkIn(onCheckedIn = onCheckedIn)
    }

    suspend fun checkIn(
        checkInTrwl: Boolean = true,
        checkInTravelynx: Boolean = false,
        onCheckedIn: suspend (Boolean) -> Unit = { }
    ) {

        if (checkInTrwl) {
            val trwlCheckInRequest = TrwlCheckInRequest(
                message.value ?: "",
                (statusBusiness.value ?: StatusBusiness.PRIVATE).ordinal,
                (statusVisibility.value ?: StatusVisibility.PUBLIC).ordinal,
                event.value?.id,
                toot.value ?: false,
                chainToot.value ?: false,
                tripId,
                lineName,
                originId,
                destinationId,
                departureTime ?: ZonedDateTime.now(),
                arrivalTime ?: ZonedDateTime.now(),
                coTravellers.value?.map { it.user.id } ?: listOf(),
                forceCheckIn
            )
            val result = trwlProvider.checkIn(trwlCheckInRequest)
            trwlCheckInResponse = result
        }

        if (checkInTravelynx) {
            val request = TravelynxCheckInRequest(
                secretsRepository.secretsFlow().first().travelynxToken,
                tripId,
                originEvaIdentifier ?: -1L,
                destinationEvaIdentifier ?: -1L,
                message.value ?: ""
            )
            travelynxCheckInResponse = travelynxProvider.checkIn(request)
        }

        onCheckedIn(trwlCheckInResponse?.result == CheckInResult.SUCCESSFUL)
    }

    suspend fun updateCheckIn(): Status? {
        return safeDataApiCall {
            traewellingApi.checkInService.updateCheckIn(
                editStatusId,
                TrwlCheckInUpdateRequest(
                    message.value,
                    statusBusiness.value?.ordinal ?: error("Invalid data"),
                    statusVisibility.value?.ordinal ?: error("Invalid data"),
                    destinationId,
                    arrivalTime,
                    manualDepartureTime,
                    manualArrivalTime,
                    event.value?.id
                )
            )
        }.getOrNull()?.also { reset() }
    }
}
