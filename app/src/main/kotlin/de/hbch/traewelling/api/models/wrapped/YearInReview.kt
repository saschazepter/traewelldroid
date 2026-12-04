package de.hbch.traewelling.api.models.wrapped

import com.google.gson.annotations.SerializedName
import de.hbch.traewelling.api.models.statistics.CategoryStatistics
import de.hbch.traewelling.api.models.statistics.PurposeStatistics
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.models.trip.ProductType
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

const val WRAPPED_YEAR = 2026

data class StatisticsOverviewResponse(
    val summary: StatisticsOverviewSummary? = null
)

data class StatisticsOverviewSummary(
    @SerializedName("total_checkins") val totalCheckins: Int = 0,
    @SerializedName("active_days") val activeDays: Int = 0,
    @SerializedName("total_distance_km") val totalDistanceKm: Float = 0f,
    @SerializedName("mean_distance_km") val meanDistanceKm: Float = 0f,
    val totalDurationMinutes: Int = 0,
    val totalArrivalDelayMinutes: Int = 0,
    val totalPunctualArrivals: Int = 0,
    val totalArrivalsWithActualTime: Int = 0,
    val totalOperators: Int = 0,
    val totalOperatorsWithoutWikidata: Int = 0,
    val totalLines: Int = 0,
    val totalStations: Int = 0,
    val totalEvents: Int = 0,
    @SerializedName("longest_checkin_by_distance") val longestCheckinByDistance: Status? = null,
    @SerializedName("shortest_checkin_by_distance") val shortestCheckinByDistance: Status? = null,
    @SerializedName("longest_checkin_by_duration") val longestCheckinByDuration: Status? = null,
    @SerializedName("shortest_checkin_by_duration") val shortestCheckinByDuration: Status? = null
) {
    val totalDistanceMeters: Int get() = (totalDistanceKm * 1000f).roundToInt()
    val meanDistanceMeters: Int get() = (meanDistanceKm * 1000f).roundToInt()
}

data class StatisticsFavorites(
    val stations: List<FavoriteStation>? = null,
    val lines: List<FavoriteLine>? = null,
    val routes: List<FavoriteRoute>? = null,
    val operators: List<FavoriteOperator>? = null
)

data class FavoriteStation(
    @SerializedName("station_id") val stationId: Int = 0,
    val name: String? = null,
    val count: Int = 0
)

data class FavoriteLineOperator(
    val name: String? = null
)

data class FavoriteLine(
    val linename: String? = null,
    val number: String? = null,
    val operator: FavoriteLineOperator? = null,
    val count: Int = 0,
    @SerializedName("distance_km") val distanceKm: Float = 0f,
    val durationMinutes: Int = 0
) {
    val distanceMeters: Int get() = (distanceKm * 1000f).roundToInt()
}

data class FavoriteRoute(
    @SerializedName("origin_id") val originId: Int = 0,
    val origin: String? = null,
    @SerializedName("destination_id") val destinationId: Int = 0,
    val destination: String? = null,
    val count: Int = 0,
    @SerializedName("distance_km") val distanceKm: Float = 0f,
    val durationMinutes: Int = 0
) {
    val distanceMeters: Int get() = (distanceKm * 1000f).roundToInt()
}

data class FavoriteOperator(
    val operatorId: String? = null,
    val name: String? = null,
    val wikidataId: String? = null,
    val count: Int = 0,
    val distanceKm: Float = 0f,
    val durationMinutes: Int = 0
) {
    val distanceMeters: Int get() = (distanceKm * 1000f).roundToInt()
}

data class StatisticsRecords(
    val fastest: Status? = null,
    val slowest: Status? = null,
    val mostDelayed: Status? = null,
    val mostLiked: List<Status>? = null
)

data class EventStatistics(
    val event: EventSummary? = null,
    val count: Int = 0,
    val distanceKm: Float = 0f,
    val durationMinutes: Int = 0
) {
    val distanceMeters: Int get() = (distanceKm * 1000f).roundToInt()
}

data class EventSummary(
    val id: Int = 0,
    val name: String? = null,
    val slug: String? = null,
    val hashtag: String? = null,
    val host: String? = null,
    val url: String? = null,
    val begin: String? = null,
    val end: String? = null
)

data class RouteMapResponse(
    val data: List<RouteMapEntry>? = null,
    val meta: RouteMapMeta? = null
)

data class RouteMapEntry(
    val routeSegmentId: String? = null,
    val fromStation: String? = null,
    val toStation: String? = null,
    val polyline: String? = null,
    val polylinePrecision: Int = 5,
    val distance: Int? = null,
    val pathType: String? = null,
    val categories: List<ProductType>? = null,
    val approximated: Boolean = false
)

data class RouteMapMeta(
    val count: Int = 0,
    val approximatedCount: Int = 0,
    val distance: Long = 0L
)

data class DayHighlight(
    val date: LocalDate,
    val checkInCount: Int,
    val durationMinutes: Int
)

data class StreakHighlight(
    val lengthDays: Int,
    val startDate: LocalDate,
    val endDate: LocalDate
)

data class WeekdayHighlight(
    val dayOfWeek: DayOfWeek,
    val checkInCount: Int,
    val durationMinutes: Int
)

data class TimeHighlights(
    val busiestDayByCheckins: DayHighlight?,
    val busiestDayByDuration: DayHighlight?,
    val longestStreaks: List<StreakHighlight> = emptyList(),
    val favoriteWeekday: WeekdayHighlight?
) {
    val longestStreak: StreakHighlight? get() = longestStreaks.firstOrNull()
}

data class WrappedData(
    val year: Int = WRAPPED_YEAR,
    val totalDaysInRange: Int,
    val userDisplayName: String,
    val overview: StatisticsOverviewSummary?,
    val topOperatorByDistance: FavoriteOperator?,
    val topOperatorByDuration: FavoriteOperator?,
    val topLineByDistance: FavoriteLine?,
    val topLineByDuration: FavoriteLine?,
    val topStations: List<FavoriteStation>,
    val topRoutes: List<FavoriteRoute>,
    val records: StatisticsRecords?,
    val categories: List<CategoryStatistics>,
    val purposes: List<PurposeStatistics>,
    val timeHighlights: TimeHighlights?,
    val events: List<EventStatistics>,
    val routeMapEntries: List<RouteMapEntry>,
    val uniqueNetworkDistanceMeters: Long
) {
    val punctualityPercent: Double?
        get() {
            val summary = overview ?: return null
            return if (summary.totalArrivalsWithActualTime > 0) {
                (summary.totalPunctualArrivals.toDouble() / summary.totalArrivalsWithActualTime.toDouble()) * 100.0
            } else {
                null
            }
        }

    /**
     * A full circle on the Berlin Ringbahn (S41 / S42) takes 60 minutes.
     */
    val ringbahnRounds: Double
        get() = (overview?.totalArrivalDelayMinutes ?: 0) / 60.0

    val routineSharePercent: Int?
        get() {
            val totalMeters = overview?.totalDistanceMeters?.toLong() ?: 0L
            val uniqueMeters = uniqueNetworkDistanceMeters
            if (totalMeters <= 0L || uniqueMeters <= 0L) return null
            val uniqueRatio = (uniqueMeters.toDouble() / totalMeters.toDouble()).coerceIn(0.0, 1.0)
            return ((1.0 - uniqueRatio) * 100.0).roundToInt()
        }
}
