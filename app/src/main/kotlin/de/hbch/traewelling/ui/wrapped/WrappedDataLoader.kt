package de.hbch.traewelling.ui.wrapped

import de.hbch.traewelling.api.TraewellingApi
import de.hbch.traewelling.api.models.statistics.TimeStatistics
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.models.wrapped.DayHighlight
import de.hbch.traewelling.api.models.wrapped.StatisticsOverviewSummary
import de.hbch.traewelling.api.models.wrapped.StatisticsRecords
import de.hbch.traewelling.api.models.wrapped.StreakHighlight
import de.hbch.traewelling.api.models.wrapped.TimeHighlights
import de.hbch.traewelling.api.models.wrapped.WRAPPED_YEAR
import de.hbch.traewelling.api.models.wrapped.WeekdayHighlight
import de.hbch.traewelling.api.models.wrapped.WrappedData
import de.hbch.traewelling.logging.Logger
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import retrofit2.Response
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private inline fun <T> safeApiCall(block: () -> Response<T>): T? =
    runCatching {
        val response = block()
        if (response.isSuccessful) response.body() else null
    }.onFailure {
        Logger.captureException(it)
    }.getOrNull()

private fun <T> runtimeOrNull(value: T?): T? = value

private fun Status?.sanitizeStatus(): Status? {
    val status = this ?: return null
    val journey = runtimeOrNull(status.journey) ?: return null
    val origin = runtimeOrNull(journey.origin) ?: return null
    val destination = runtimeOrNull(journey.destination) ?: return null
    if (runtimeOrNull(origin.departurePlanned) == null ||
        runtimeOrNull(origin.station) == null ||
        runtimeOrNull(destination.station) == null
    ) {
        return null
    }
    return status
}

suspend fun loadWrappedData(traewellingApi: TraewellingApi): WrappedData? = coroutineScope {
    val startDate = LocalDate.of(WRAPPED_YEAR, 1, 1)
    val today = LocalDate.now()
    val endDate = if (today.isBefore(startDate)) startDate else today
    val totalDaysInRange = (ChronoUnit.DAYS.between(startDate, endDate) + 1).toInt().coerceAtLeast(1)

    val fromDate = startDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
    val untilDate = endDate.format(DateTimeFormatter.ISO_LOCAL_DATE)

    val zone = ZoneId.systemDefault()
    val fromDateTime = startDate.atStartOfDay(zone)
    val untilDateTime = endDate.atTime(23, 59, 59).atZone(zone)

    val userDeferred = async {
        safeApiCall { traewellingApi.authService.getLoggedInUser() }?.data
    }
    val overviewDeferred = async {
        safeApiCall { traewellingApi.statisticsService.getStatisticsOverview(fromDate, untilDate) }?.data?.summary
    }
    val favoritesCountDeferred = async {
        safeApiCall { traewellingApi.statisticsService.getStatisticsFavorites(fromDate, untilDate, "count") }?.data
    }
    val favoritesDistanceDeferred = async {
        safeApiCall { traewellingApi.statisticsService.getStatisticsFavorites(fromDate, untilDate, "distance") }?.data
    }
    val favoritesDurationDeferred = async {
        safeApiCall { traewellingApi.statisticsService.getStatisticsFavorites(fromDate, untilDate, "duration") }?.data
    }
    val recordsDeferred = async {
        safeApiCall { traewellingApi.statisticsService.getStatisticsRecords(fromDate, untilDate) }?.data
    }
    val personalStatsDeferred = async {
        safeApiCall { traewellingApi.statisticsService.getPersonalStatistics(fromDateTime, untilDateTime) }?.data
    }
    val eventsDeferred = async {
        safeApiCall { traewellingApi.statisticsService.getStatisticsEvents(fromDate, untilDate) }?.data
    }
    val routeMapDeferred = async {
        safeApiCall { traewellingApi.statisticsService.getRouteMap(fromDateTime, untilDateTime, includeApproximated = true) }
    }

    val user = userDeferred.await()
    val rawOverview = overviewDeferred.await()
    val favCount = favoritesCountDeferred.await()
    val favDistance = favoritesDistanceDeferred.await()
    val favDuration = favoritesDurationDeferred.await()
    val rawRecords = recordsDeferred.await()
    val personalStats = personalStatsDeferred.await()
    val rawEvents = eventsDeferred.await()
    val routeMap = routeMapDeferred.await()

    // If every single statistics endpoint failed (e.g. offline or auth error), report an error
    val anyStatsEndpointSucceeded =
        rawOverview != null ||
            favCount != null ||
            favDistance != null ||
            favDuration != null ||
            rawRecords != null ||
            personalStats != null ||
            rawEvents != null ||
            routeMap != null

    if (!anyStatsEndpointSucceeded) {
        return@coroutineScope null
    }

    val overview: StatisticsOverviewSummary? = rawOverview?.copy(
        longestCheckinByDistance = rawOverview.longestCheckinByDistance.sanitizeStatus(),
        shortestCheckinByDistance = rawOverview.shortestCheckinByDistance.sanitizeStatus(),
        longestCheckinByDuration = rawOverview.longestCheckinByDuration.sanitizeStatus(),
        shortestCheckinByDuration = rawOverview.shortestCheckinByDuration.sanitizeStatus()
    )

    val records: StatisticsRecords? = rawRecords?.copy(
        fastest = rawRecords.fastest.sanitizeStatus(),
        slowest = rawRecords.slowest.sanitizeStatus(),
        mostDelayed = rawRecords.mostDelayed.sanitizeStatus(),
        mostLiked = rawRecords.mostLiked.orEmpty().mapNotNull { it.sanitizeStatus() }
    )

    val topOperatorByDistance = favDistance?.operators.orEmpty()
        .firstOrNull { !it.name.isNullOrBlank() && it.distanceKm > 0f }
    val topOperatorByDuration = favDuration?.operators.orEmpty()
        .firstOrNull { !it.name.isNullOrBlank() && it.durationMinutes > 0 }

    val topLineByDistance = favDistance?.lines.orEmpty()
        .firstOrNull { !it.linename.isNullOrBlank() && it.distanceKm > 0f }
    val topLineByDuration = favDuration?.lines.orEmpty()
        .firstOrNull { !it.linename.isNullOrBlank() && it.durationMinutes > 0 }

    val topStations = (favCount?.stations ?: favDistance?.stations).orEmpty()
        .filter { !it.name.isNullOrBlank() && it.count > 0 }
        .take(5)

    val topRoutes = (favCount?.routes ?: favDistance?.routes).orEmpty()
        .filter { !it.origin.isNullOrBlank() && !it.destination.isNullOrBlank() && it.count > 0 }
        .take(5)

    @Suppress("SENSELESS_COMPARISON")
    val safeCategories = (personalStats?.categories ?: emptyList())
        .filter { it != null && (it.checkInCount > 0 || it.duration > 0) }
        .sortedByDescending { it.duration }

    @Suppress("SENSELESS_COMPARISON")
    val safePurposes = (personalStats?.purposes ?: emptyList())
        .filter { it != null && it.businessType != null && (it.checkInCount > 0 || it.duration > 0) }
        .sortedByDescending { it.duration }

    val timeHighlights = computeTimeHighlights(
        entries = personalStats?.time.orEmpty(),
        startDate = startDate,
        endDate = endDate
    )

    val events = rawEvents.orEmpty()
        .filter { !it.event?.name.isNullOrBlank() && it.count > 0 }
        .sortedByDescending { it.distanceKm }

    val routeMapEntries = routeMap?.data.orEmpty().filter { !it.polyline.isNullOrBlank() }
    val renderableRouteMapEntries = if (hasRenderableRouteMap(routeMapEntries)) routeMapEntries else emptyList()
    val uniqueNetworkDistanceMeters = routeMap?.meta?.distance?.coerceAtLeast(0L) ?: 0L

    WrappedData(
        year = WRAPPED_YEAR,
        totalDaysInRange = totalDaysInRange,
        userDisplayName = user?.name?.takeIf { it.isNotBlank() } ?: "",
        overview = overview,
        topOperatorByDistance = topOperatorByDistance,
        topOperatorByDuration = topOperatorByDuration,
        topLineByDistance = topLineByDistance,
        topLineByDuration = topLineByDuration,
        topStations = topStations,
        topRoutes = topRoutes,
        records = records,
        categories = safeCategories,
        purposes = safePurposes,
        timeHighlights = timeHighlights,
        events = events,
        routeMapEntries = renderableRouteMapEntries,
        uniqueNetworkDistanceMeters = uniqueNetworkDistanceMeters
    )
}

private fun computeTimeHighlights(
    entries: List<TimeStatistics>,
    startDate: LocalDate,
    endDate: LocalDate
): TimeHighlights? {
    val perDay = mutableMapOf<LocalDate, Pair<Int, Int>>()
    for (entry in entries) {
        val date = entry.toLocalDate() ?: continue
        if (date.isBefore(startDate) || date.isAfter(endDate)) continue
        if (entry.checkInCount <= 0 && entry.duration <= 0) continue
        val prev = perDay[date]
        perDay[date] = if (prev == null) {
            entry.checkInCount to entry.duration
        } else {
            (prev.first + entry.checkInCount) to (prev.second + entry.duration)
        }
    }

    if (perDay.isEmpty()) return null

    val dayHighlights = perDay.entries
        .map { (date, pair) -> DayHighlight(date, pair.first, pair.second) }
        .sortedBy { it.date }

    val busiestByCheckins = dayHighlights.maxWithOrNull(
        compareBy<DayHighlight> { it.checkInCount }.thenBy { it.durationMinutes }
    )
    val busiestByDuration = dayHighlights.maxByOrNull { it.durationMinutes }

    // Longest consecutive active day streak(s)
    val allStreaks = mutableListOf<StreakHighlight>()
    var curLen = 1
    var curStart = dayHighlights.first().date
    var prevDate = dayHighlights.first().date

    for (i in 1 until dayHighlights.size) {
        val d = dayHighlights[i].date
        if (prevDate.plusDays(1) == d) {
            curLen++
        } else {
            allStreaks.add(StreakHighlight(curLen, curStart, prevDate))
            curLen = 1
            curStart = d
        }
        prevDate = d
    }
    allStreaks.add(StreakHighlight(curLen, curStart, prevDate))

    val bestLen = allStreaks.maxOf { it.lengthDays }
    val longestStreaks = allStreaks.filter { it.lengthDays == bestLen }

    // Favorite weekday
    val favoriteWeekday = dayHighlights
        .groupBy { it.date.dayOfWeek }
        .map { (dow, list) ->
            WeekdayHighlight(
                dayOfWeek = dow,
                checkInCount = list.sumOf { it.checkInCount },
                durationMinutes = list.sumOf { it.durationMinutes }
            )
        }
        .maxWithOrNull(
            compareBy<WeekdayHighlight> { it.checkInCount }.thenBy { it.durationMinutes }
        )

    return TimeHighlights(
        busiestDayByCheckins = busiestByCheckins,
        busiestDayByDuration = busiestByDuration,
        longestStreaks = longestStreaks,
        favoriteWeekday = favoriteWeekday
    )
}
