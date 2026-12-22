package de.hbch.traewelling.api

import android.content.Context
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import de.hbch.traewelling.BuildConfig
import de.hbch.traewelling.adapters.ZonedDateTimeGsonConverter
import de.hbch.traewelling.adapters.ZonedDateTimeRetrofitConverterFactory
import de.hbch.traewelling.api.interceptors.AuthInterceptor
import de.hbch.traewelling.api.interceptors.ErrorInterceptor
import de.hbch.traewelling.api.interceptors.LogInterceptor
import de.hbch.traewelling.api.interceptors.PrivacyPolicyInterceptor
import de.hbch.traewelling.api.models.Data
import de.hbch.traewelling.api.models.alert.Alert
import de.hbch.traewelling.api.models.event.Event
import de.hbch.traewelling.api.models.notifications.Notification
import de.hbch.traewelling.api.models.notifications.NotificationPage
import de.hbch.traewelling.api.models.polyline.Feature
import de.hbch.traewelling.api.models.polyline.FeatureCollection
import de.hbch.traewelling.api.models.report.Report
import de.hbch.traewelling.api.models.station.Station
import de.hbch.traewelling.api.models.statistics.DailyStatistics
import de.hbch.traewelling.api.models.statistics.PersonalStatistics
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.models.status.StatusPage
import de.hbch.traewelling.api.models.status.StatusV2
import de.hbch.traewelling.api.models.status.Tag
import de.hbch.traewelling.api.models.status.TrwlCheckInUpdateRequest
import de.hbch.traewelling.api.models.trip.CreateManualTripRequest
import de.hbch.traewelling.api.models.trip.Trip
import de.hbch.traewelling.api.models.trip.DeparturePage
import de.hbch.traewelling.api.models.trip.Operator
import de.hbch.traewelling.api.models.trip.PreviewManualTripPolylineRequest
import de.hbch.traewelling.api.models.user.*
import de.hbch.traewelling.api.models.webhook.WebhookUserCreateRequest
import de.hbch.traewelling.api.models.wrapped.EventStatistics
import de.hbch.traewelling.api.models.wrapped.RouteMapResponse
import de.hbch.traewelling.api.models.wrapped.StatisticsFavorites
import de.hbch.traewelling.api.models.wrapped.StatisticsOverviewResponse
import de.hbch.traewelling.api.models.wrapped.StatisticsRecords
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

const val TRWL_BASE_URL = "https://traewelling.de/api/v1/"
const val TRWL_BASE_URL_V2 = "https://traewelling.de/api/v2/"

fun getGson(): Gson = GsonBuilder()
    .setExclusionStrategies(ExcludeAnnotationExclusionStrategy())
    .registerTypeAdapter(ZonedDateTime::class.java, ZonedDateTimeGsonConverter())
    .serializeNulls()
    .create()

val GSON: Gson = getGson()

interface AuthService {
    @POST("auth/logout")
    suspend fun logout(): Response<Unit>

    @GET("auth/user")
    suspend fun getLoggedInUser(): Response<Data<User>>

    @PUT("station/{id}/home")
    suspend fun setUserHomelandStation(
        @Path("id") stationId: Int
    ): Response<Data<Station>>

    @GET("trains/station/history")
    suspend fun getLastVisitedStations(): Response<Data<List<Station>>>

    @DELETE("webhooks/{id}")
    suspend fun deleteWebhook(
        @Path("id") id: Int
    ): Response<Unit>
}

interface StatisticsService {
    @GET("statistics")
    suspend fun getPersonalStatistics(
        @Query("from") from: ZonedDateTime,
        @Query("until") until: ZonedDateTime
    ): Response<Data<PersonalStatistics>>

    @GET("statistics/daily/{date}")
    suspend fun getDailyStatistics(
        @Path("date") date: String,
        @Query("withPolylines") polylines: Boolean,
        @Query("timezone") timezone: String
    ): Response<Data<DailyStatistics>>

    @GET("statistics/overview")
    suspend fun getStatisticsOverview(
        @Query("from") from: String,
        @Query("until") until: String
    ): Response<Data<StatisticsOverviewResponse>>

    @GET("statistics/favorites")
    suspend fun getStatisticsFavorites(
        @Query("from") from: String,
        @Query("until") until: String,
        @Query("order") order: String
    ): Response<Data<StatisticsFavorites>>

    @GET("statistics/records")
    suspend fun getStatisticsRecords(
        @Query("from") from: String,
        @Query("until") until: String
    ): Response<Data<StatisticsRecords>>

    @GET("statistics/events")
    suspend fun getStatisticsEvents(
        @Query("from") from: String,
        @Query("until") until: String
    ): Response<Data<List<EventStatistics>>>

    @GET("route-map")
    suspend fun getRouteMap(
        @Query("from") from: ZonedDateTime,
        @Query("until") until: ZonedDateTime,
        @Query("includeApproximated") includeApproximated: Boolean = true
    ): Response<RouteMapResponse>
}

interface CheckInService {
    @GET("user/statuses/active")
    suspend fun getOwnActiveStatus(): Response<Data<Status>>

    @GET("dashboard")
    suspend fun getPersonalDashboard(
        @Query("page") page: Int
    ): Response<StatusPage>

    @GET("statuses")
    suspend fun getStatuses(): Response<StatusPage>

    @GET("status/{id}")
    suspend fun getStatusById(
        @Path("id") id: Int
    ): Response<Data<Status>>

    @GET("status/{id}/likes")
    suspend fun getLikesForStatusById(
        @Path("id") id: Int
    ): Response<Data<List<User>>>

    @GET("trips/{id}/statuses")
    suspend fun getStatusesForTripId(
        @Path("id") id: ULong
    ): Response<Data<List<Status>>>

    @GET("status/{id}/tags")
    suspend fun getTagsForStatusById(
        @Path("id") id: Int
    ): Response<Data<List<Tag>>>

    @POST("status/{id}/tags")
    suspend fun createTagForStatus(
        @Path("id") id: Int,
        @Body tag: Tag
    ): Response<Data<Tag>>

    @PUT("status/{id}/tags/{key}")
    suspend fun updateTagForStatus(
        @Path("id") id: Int,
        @Path("key") key: String,
        @Body tag: Tag
    ): Response<Data<Tag>>

    @DELETE("status/{id}/tags/{key}")
    suspend fun deleteTagForStatus(
        @Path("id") id: Int,
        @Path("key") key: String
    ): Response<Unit>

    @GET("polyline/{ids}")
    suspend fun getPolylinesForStatuses(
        @Path("ids") statusIds: String
    ): Response<Data<FeatureCollection>>

    @GET("user/{username}/statuses")
    suspend fun getStatusesForUser(
        @Path("username") username: String,
        @Query("page") page: Int
    ): Response<StatusPage>

    @DELETE("status/{statusId}")
    suspend fun deleteStatus(
        @Path("statusId") statusId: Int
    ): Response<Unit>

    @PUT("status/{statusId}")
    suspend fun updateCheckIn(
        @Path("statusId") statusId: Int,
        @Body update: TrwlCheckInUpdateRequest
    ): Response<Data<Status>>

    @POST("status/{statusId}/like")
    suspend fun createFavorite(
        @Path("statusId") statusId: Int
    ): Response<Unit>

    @DELETE("status/{statusId}/like")
    suspend fun deleteFavorite(
        @Path("statusId") statusId: Int
    ): Response<Unit>

    @GET("events")
    suspend fun getEvents(
        @Query("timestamp") timestamp: ZonedDateTime = ZonedDateTime.now(),
        @Query("upcoming") upcoming: Boolean = false
    ): Response<Data<List<Event>>>

    @GET("operators")
    suspend fun getOperators(
        @Query("query") query: String = ""
    ): Response<Data<List<Operator>>>
}

interface TravelService {
    @GET("trains/trip")
    suspend fun getTrip(
        @Query("hafasTripId") tripId: String,
        @Query("lineName") lineName: String
    ): Response<Data<Trip>>

    @POST("trips")
    suspend fun createManualTrip(
        @Body request: CreateManualTripRequest
    ): Response<Data<Trip>>

    @POST("trips/route-preview")
    suspend fun previewPolylineForManualTrip(
        @Body request: PreviewManualTripPolylineRequest
    ): Response<Data<Feature>>

    @GET("trains/station/nearby")
    suspend fun getNearbyStation(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double
    ): Response<Data<Station>>

    @GET("station/{id}/departures")
    suspend fun getDeparturesAtStation(
        @Path("id") stationId: Int,
        @Query("when") time: ZonedDateTime,
        @Query("travelType") filter: String
    ): Response<DeparturePage>

    @GET("trains/station/autocomplete/{station}")
    suspend fun autoCompleteStationSearch(
        @Path("station", encoded = false) station: String
    ): Response<Data<List<Station>>>
}

interface NotificationService {
    @GET("notifications/unread/count")
    suspend fun getUnreadNotificationsCount(): Response<Data<Int>>

    @GET("notifications")
    suspend fun getNotifications(
        @Query("page") page: Int
    ): Response<NotificationPage>

    @PUT("notifications/read/{id}")
    suspend fun markAsRead(
        @Path("id") id: String
    ): Response<Data<Notification>>

    @PUT("notifications/unread/{id}")
    suspend fun markAsUnread(
        @Path("id") id: String
    ): Response<Data<Notification>>

    @PUT("notifications/read/all")
    suspend fun markAllAsRead(): Response<Unit>

    @GET("alerts")
    suspend fun getAlerts(): Response<Data<List<Alert>>>
}

interface UserService {
    @GET("user/search/{query}")
    suspend fun searchUsers(
        @Path("query") query: String,
        @Query("page") page: Int = 1
    ): Response<Data<List<User>>>

    @GET("user/{username}")
    suspend fun getUser(
        @Path("username") username: String
    ): Response<Data<User>>

    @POST("user/{userId}/follow")
    suspend fun followUser(
        @Path("userId") userId: Int
    ): Response<Unit>

    @DELETE("user/{userId}/follow")
    suspend fun unfollowUser(
        @Path("userId") userId: Int
    ): Response<Unit>

    @POST("user/{id}/mute")
    suspend fun muteUser(
        @Path("id") userId: Int
    ): Response<Unit>

    @DELETE("user/{id}/mute")
    suspend fun unmuteUser(
        @Path("id") userId: Int
    ): Response<Unit>

    @GET("settings/profile")
    suspend fun getUserSettings(): Response<Data<UserSettings>>

    @PUT("settings/profile")
    suspend fun saveUserSettings(
        @Body settings: SaveUserSettings
    ): Response<Data<UserSettings>>

    @GET("user/self/followers")
    suspend fun getFollowers(
        @Query("page") page: Int
    ): Response<Data<List<User>>>

    @DELETE("user/self/followers/{userId}")
    suspend fun removeFollower(
        @Path("userId") userId: Int
    ): Response<Unit>

    @GET("user/self/followings")
    suspend fun getFollowings(
        @Query("page") page: Int
    ): Response<Data<List<User>>>

    @GET("user/self/follow-requests")
    suspend fun getFollowRequests(
        @Query("page") page: Int
    ): Response<Data<List<User>>>

    @PUT("user/self/follow-requests/{userId}")
    suspend fun acceptFollowRequest(
        @Path("userId") userId: Int
    ): Response<Unit>

    @DELETE("user/self/follow-requests/{userId}")
    suspend fun declineFollowRequest(
        @Path("userId") userId: Int
    ): Response<Unit>

    @GET("user/self/trusted")
    suspend fun getTrustedUsers(): Response<Data<List<TrustedUser>>>

    @GET("user/self/trusted-by")
    suspend fun getTrustingUsers(): Response<Data<List<TrustedUser>>>

    @POST("user/self/trusted")
    suspend fun trustUser(
        @Body user: CreateTrustedUser
    ): Response<Unit>

    @DELETE("user/self/trusted/{userId}")
    suspend fun removeTrustedUser(
        @Path("userId") userId: Int
    ): Response<Unit>
}

interface WebhookRelayService {
    @POST("webhookUser")
    suspend fun createWebhookUser(
        @Body webhookUser: WebhookUserCreateRequest
    ): Response<String>

    @DELETE("webhookUser/{id}")
    suspend fun deleteWebhookUser(
        @Path("id") id: String
    ): Response<Unit>
}

interface ReportService {
    @POST("reports")
    suspend fun createReport(
        @Body report: Report
    ): Response<Unit>
}

interface StatusV2Service {
    @GET("statuses/{uuid}")
    suspend fun getStatusByUuid(
        @Path("uuid") uuid: String,
        @Query("withIdentifiers") withIdentifiers: Boolean = true
    ): Response<Data<StatusV2>>
}

class TraewellingApi(context: Context) {
    private val httpClient = OkHttpClient.Builder().readTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(LogInterceptor())
        .addInterceptor(AuthInterceptor(AuthManager.getInstance(context)))
        .addInterceptor(PrivacyPolicyInterceptor())
        .addInterceptor(ErrorInterceptor())
        .build()

    private val trwlRetrofit =
        Retrofit.Builder()
            .addConverterFactory(ZonedDateTimeRetrofitConverterFactory.create())
            .addConverterFactory(GsonConverterFactory.create(GSON))
            .baseUrl(TRWL_BASE_URL)
            .client(httpClient)
            .build()

    private val trwlRetrofitV2 =
        Retrofit.Builder()
            .addConverterFactory(ZonedDateTimeRetrofitConverterFactory.create())
            .addConverterFactory(GsonConverterFactory.create(GSON))
            .baseUrl(TRWL_BASE_URL_V2)
            .client(httpClient)
            .build()


    val userService: UserService by lazy {
        trwlRetrofit.create(UserService::class.java)
    }
    val authService: AuthService by lazy {
        trwlRetrofit.create(AuthService::class.java)
    }
    val statisticsService: StatisticsService by lazy {
        trwlRetrofit.create(StatisticsService::class.java)
    }
    val checkInService: CheckInService by lazy {
        trwlRetrofit.create(CheckInService::class.java)
    }
    val statusV2Service: StatusV2Service by lazy {
        trwlRetrofitV2.create(StatusV2Service::class.java)
    }
    val travelService: TravelService by lazy {
        trwlRetrofit.create(TravelService::class.java)
    }
    val notificationService: NotificationService by lazy {
        trwlRetrofit.create(NotificationService::class.java)
    }
    val reportService: ReportService by lazy {
        trwlRetrofit.create(ReportService::class.java)
    }
}

object WebhookRelayApi {
    val service: WebhookRelayService by lazy {
        val httpClient = OkHttpClient.Builder().readTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(LogInterceptor())
            .addInterceptor(ErrorInterceptor())
            .build()

        val webhookRelayRetrofit =
            Retrofit.Builder()
                .baseUrl("${BuildConfig.WEBHOOK_URL}/api/")
                .client(httpClient)
                .addConverterFactory(GsonConverterFactory.create(GSON))
                .build()
        webhookRelayRetrofit.create(WebhookRelayService::class.java)
    }
}
