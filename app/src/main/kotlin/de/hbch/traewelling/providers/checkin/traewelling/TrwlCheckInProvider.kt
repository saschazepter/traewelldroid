package de.hbch.traewelling.providers.checkin.traewelling

import de.hbch.traewelling.adapters.ZonedDateTimeRetrofitConverterFactory
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.AuthManager
import de.hbch.traewelling.api.GSON
import de.hbch.traewelling.api.TRWL_BASE_URL
import de.hbch.traewelling.api.interceptors.AuthInterceptor
import de.hbch.traewelling.api.interceptors.ErrorInterceptor
import de.hbch.traewelling.api.models.Data
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.models.status.TrwlCheckInRequest
import de.hbch.traewelling.api.models.status.TrwlCheckInResponse
import de.hbch.traewelling.api.models.status.TrwlCheckInUpdateRequest
import de.hbch.traewelling.api.safeDataApiCall
import de.hbch.traewelling.providers.checkin.CheckInProvider
import de.hbch.traewelling.providers.checkin.CheckInRequest
import de.hbch.traewelling.providers.checkin.CheckInResponse
import de.hbch.traewelling.providers.checkin.CheckInResult
import de.hbch.traewelling.providers.checkin.CheckInUpdateRequest
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

class TrwlCheckInProvider(authManager: AuthManager) : CheckInProvider<TrwlCheckInResponse>() {
    private interface CheckInService {
        @POST("trains/checkin")
        suspend fun checkIn(
            @Body checkIn: TrwlCheckInRequest
        ): Response<Data<TrwlCheckInResponse>>

        @PUT("status/{statusId}")
        suspend fun update(
            @Path("statusId") statusId: Int,
            @Body updateRequest: TrwlCheckInUpdateRequest
        ): Response<Data<Status>>
    }

    override val client = httpClientBuilder
        .addInterceptor(AuthInterceptor(authManager))
        .addInterceptor(ErrorInterceptor())
        .build()
    override val retrofit: Retrofit = Retrofit.Builder()
        .addConverterFactory(ZonedDateTimeRetrofitConverterFactory.create())
        .addConverterFactory(GsonConverterFactory.create(GSON))
        .baseUrl(TRWL_BASE_URL)
        .client(client)
        .build()
    private val service: CheckInService by lazy {
        retrofit.create(CheckInService::class.java)
    }

    override suspend fun checkIn(request: CheckInRequest): CheckInResponse<TrwlCheckInResponse> {
        if (request is TrwlCheckInRequest) {
            return when (val result = safeDataApiCall(reportError = false) { service.checkIn(request) }) {
                is ApiResult.Success -> CheckInResponse(
                    data = result.data,
                    result = CheckInResult.SUCCESSFUL,
                )
                is ApiResult.HttpError -> {
                    if (result.code == 409) {
                        CheckInResponse(
                            data = null,
                            result = CheckInResult.CONFLICTED,
                        )
                    } else {
                        CheckInResponse(
                            data = null,
                            result = CheckInResult.ERROR,
                            error = result.errorOrNull(),
                        )
                    }
                }
                is ApiResult.NetworkError -> CheckInResponse(
                    data = null,
                    result = CheckInResult.ERROR,
                    error = result.errorOrNull(),
                )
            }
        }
        error("WTF u doin?")
    }

    override suspend fun update(request: CheckInUpdateRequest): CheckInResponse<TrwlCheckInResponse> {
        if (request is TrwlCheckInUpdateRequest) {
            return when (val result = safeDataApiCall(reportError = false) { service.update(0, request) }) {
                is ApiResult.Success -> CheckInResponse(
                    data = null,
                    result = CheckInResult.SUCCESSFUL,
                )
                is ApiResult.HttpError -> CheckInResponse(
                    data = null,
                    result = CheckInResult.SUCCESSFUL,
                )
                is ApiResult.NetworkError -> CheckInResponse(
                    data = null,
                    result = CheckInResult.ERROR,
                    error = result.errorOrNull(),
                )
            }
        } else {
            error("WTF u doin?")
        }
    }
}
