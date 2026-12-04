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
import retrofit2.Call
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

const val TRWL_BASE_URL = "https://traewelling.de/api/v1/"

fun getGson(): Gson = GsonBuilder()
    .setExclusionStrategies(ExcludeAnnotationExclusionStrategy())
    .registerTypeAdapter(ZonedDateTime::class.java, ZonedDateTimeGsonConverter())
    .serializeNulls()
    .create()

val GSON: Gson = getGson()

interface AuthService {
    @POST("auth/logout")
    fun logout(): Call<Unit>

    @GET("auth/user")
    suspend fun getLoggedInUser(): Response<Data<User>>

    @PUT("station/{id}/home")
    suspend fun setUserHomelandStation(
        @Path("id") stationId: Int
    ): Data<Station>

    @GET("trains/station/history")
    fun getLastVisitedStations(): Call<Data<List<Station>>>

    @DELETE("webhooks/{id}")
    fun deleteWebhook(
        @Path("id") id: Int
    ): Call<Unit>
}

interface StatisticsService {
    @GET("statistics")
    suspend fun getPersonalStatistics(
        @Query("from") from: ZonedDateTime,
        @Query("until") until: ZonedDateTime
    ): Response<Data<PersonalStatistics>>

    @GET("statistics/daily/{date}?withPolylines=true")
    fun getDailyStatistics(
        @Path("date") date: String,
        @Query("withPolylines") polylines: Boolean,
        @Query("timezone") timezone: String
    ): Call<Data<DailyStatistics>>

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
    fun getPersonalDashboard(
        @Query("page") page: Int
    ): Call<StatusPage>

    @GET("statuses")
    fun getStatuses(): Call<StatusPage>

    @GET("status/{id}")
    fun getStatusById(
        @Path("id") id: Int
    ): Call<Data<Status>>

    @GET("status/{id}/likes")
    fun getLikesForStatusById(
        @Path("id") id: Int
    ): Call<Data<List<User>>>

    @GET("trips/{id}/statuses")
    suspend fun getStatusesForTripId(
        @Path("id") id: ULong
    ): Response<Data<List<Status>>>

    @GET("status/{id}/tags")
    fun getTagsForStatusById(
        @Path("id") id: Int
    ): Call<Data<List<Tag>>>

    @POST("status/{id}/tags")
    fun createTagForStatus(
        @Path("id") id: Int,
        @Body tag: Tag
    ): Call<Data<Tag>>

    @PUT("status/{id}/tags/{key}")
    fun updateTagForStatus(
        @Path("id") id: Int,
        @Path("key") key: String,
        @Body tag: Tag
    ): Call<Data<Tag>>

    @DELETE("status/{id}/tags/{key}")
    fun deleteTagForStatus(
        @Path("id") id: Int,
        @Path("key") key: String
    ): Call<Any>

    @GET("polyline/{ids}")
    fun getPolylinesForStatuses(
        @Path("ids") statusIds: String
    ): Call<Data<FeatureCollection>>

    @GET("user/{username}/statuses")
    fun getStatusesForUser(
        @Path("username") username: String,
        @Query("page") page: Int
    ): Call<StatusPage>

    @DELETE("status/{statusId}")
    fun deleteStatus(
        @Path("statusId") statusId: Int
    ): Call<Any>

    @PUT("status/{statusId}")
    fun updateCheckIn(
        @Path("statusId") statusId: Int,
        @Body update: TrwlCheckInUpdateRequest
    ): Call<Data<Status>>

    @POST("status/{statusId}/like")
    fun createFavorite(
        @Path("statusId") statusId: Int
    ): Call<Unit>

    @DELETE("status/{statusId}/like")
    fun deleteFavorite(
        @Path("statusId") statusId: Int
    ): Call<Unit>

    @GET("events")
    suspend fun getEvents(
        @Query("timestamp") timestamp: ZonedDateTime = ZonedDateTime.now(),
        @Query("upcoming") upcoming: Boolean = false
    ): Data<List<Event>>

    @GET("operators")
    suspend fun getOperators(
        @Query("query") query: String = ""
    ): Response<Data<List<Operator>>>
}

interface TravelService {
    @GET("trains/trip")
    fun getTrip(
        @Query("hafasTripId") tripId: String,
        @Query("lineName") lineName: String
    ): Call<Data<Trip>>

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
    ): Data<Station>

    @GET("station/{id}/departures")
    suspend fun getDeparturesAtStation(
        @Path("id") stationId: Int,
        @Query("when") time: ZonedDateTime,
        @Query("travelType") filter: String
    ): Response<DeparturePage>

    @GET("trains/station/autocomplete/{station}")
    suspend fun autoCompleteStationSearch(
        @Path("station", encoded = false) station: String
    ): Data<List<Station>>
}

interface NotificationService {
    @GET("notifications/unread/count")
    fun getUnreadNotificationsCount(): Call<Data<Int>>

    @GET("notifications")
    fun getNotifications(
        @Query("page") page: Int
    ): Call<NotificationPage>

    @PUT("notifications/read/{id}")
    fun markAsRead(
        @Path("id") id: String
    ): Call<Data<Notification>>

    @PUT("notifications/unread/{id}")
    fun markAsUnread(
        @Path("id") id: String
    ): Call<Data<Notification>>

    @PUT("notifications/read/all")
    fun markAllAsRead(): Call<Unit>

    @GET("alerts")
    suspend fun getAlerts(): Response<Data<List<Alert>>>
}

interface UserService {
    @GET("user/search/{query}")
    suspend fun searchUsers(
        @Path("query") query: String,
        @Query("page") page: Int = 1
    ): Data<List<User>>

    @GET("user/{username}")
    fun getUser(
        @Path("username") username: String
    ): Call<Data<User>>

    @POST("user/{userId}/follow")
    fun followUser(
        @Path("userId") userId: Int
    ): Call<Data<Unit>>

    @DELETE("user/{userId}/follow")
    fun unfollowUser(
        @Path("userId") userId: Int
    ): Call<Data<Unit>>

    @POST("user/{id}/mute")
    fun muteUser(
        @Path("id") userId: Int
    ): Call<Data<Unit>>

    @DELETE("user/{id}/mute")
    fun unmuteUser(
        @Path("id") userId: Int
    ): Call<Data<Unit>>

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

    @DELETE("user/{userId}/follow")
    suspend fun removeFollowing(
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
    fun createWebhookUser(
        @Body webhookUser: WebhookUserCreateRequest
    ): Call<String>

    @DELETE("webhookUser/{id}")
    fun deleteWebhookUser(
        @Path("id") id: String
    ): Call<Unit>
}

interface ReportService {
    @POST("reports")
    suspend fun createReport(
        @Body report: Report
    ): Response<Unit>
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
