package de.hbch.traewelling.ui.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import de.hbch.traewelling.R
import de.hbch.traewelling.api.ApiError
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.polyline.FeatureCollection
import de.hbch.traewelling.api.models.statistics.DailyStatistics
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.shared.LoggedInUserViewModel
import de.hbch.traewelling.theme.LocalFont
import de.hbch.traewelling.theme.MainTheme
import de.hbch.traewelling.theme.PolylineColor
import de.hbch.traewelling.ui.composables.ApiErrorCard
import de.hbch.traewelling.ui.composables.ButtonWithIconAndText
import de.hbch.traewelling.ui.composables.DataLoading
import de.hbch.traewelling.ui.composables.OpenRailwayMapView
import de.hbch.traewelling.ui.composables.RoutePolylineLayer
import de.hbch.traewelling.ui.composables.OutlinedButtonWithIconAndText
import de.hbch.traewelling.ui.include.status.CheckInCard
import de.hbch.traewelling.ui.include.status.CheckInCardViewModel
import de.hbch.traewelling.util.getFormattedDistance
import de.hbch.traewelling.ui.user.getDurationString
import de.hbch.traewelling.util.getLongLocalDateString
import de.hbch.traewelling.util.performSegmentTickHaptic
import androidx.compose.runtime.snapshotFlow
import de.hbch.traewelling.shared.SettingsViewModel
import de.hbch.traewelling.ui.composables.extractPositionsFromGeoJson
import de.hbch.traewelling.ui.composables.toBoundingBox
import de.hbch.traewelling.ui.composables.toInitialCameraPosition
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun DailyStatistics(
    date: LocalDate,
    loggedInUserViewModel: LoggedInUserViewModel,
    statusSelectedAction: (Int) -> Unit,
    statusEditAction: (Status) -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: StatisticsViewModel = viewModel()
    var isLoading by remember { mutableStateOf(false) }
    var statistics by remember { mutableStateOf<DailyStatistics?>(null) }
    var loadError by remember { mutableStateOf<ApiError?>(null) }
    var retryTrigger by remember { mutableIntStateOf(0) }

    var localDate by rememberSaveable { mutableStateOf(date) }

    LaunchedEffect(localDate, retryTrigger) {
        statistics = null
        loadError = null
        isLoading = true
        when (
            val result = viewModel.getDailyStatistics(
                localDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
            )
        ) {
            is ApiResult.Success -> statistics = result.data
            else -> loadError = result.errorOrNull()
        }
        isLoading = false
    }

    statistics?.let {
        DailyStatisticsView(
            statistics = it,
            loggedInUserViewModel = loggedInUserViewModel,
            date = localDate,
            modifier = modifier,
            statusSelectedAction = statusSelectedAction,
            statusEditAction = statusEditAction,
            dateSelectedAction = { date ->
                localDate = date
            }
        )
    }
    loadError?.let { error ->
        ApiErrorCard(
            error = error,
            modifier = modifier,
            onRetry = { retryTrigger++ }
        )
    }
    if (isLoading) {
        DataLoading()
    }
}

@Composable
private fun DailyStatisticsView(
    statistics: DailyStatistics,
    loggedInUserViewModel: LoggedInUserViewModel,
    date: LocalDate,
    modifier: Modifier = Modifier,
    statusSelectedAction: (Int) -> Unit = { },
    statusEditAction: (Status) -> Unit = { },
    dateSelectedAction: (LocalDate) -> Unit = { }
) {
    val checkInCardViewModel: CheckInCardViewModel = viewModel()
    val settingsViewModel: SettingsViewModel = viewModel()
    val checkIns = remember { mutableStateListOf<Status>().also {
        it.addAll(statistics.statuses)
    } }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    var datePickerVisible by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()
    val ms = date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    datePickerState.selectedDateMillis = ms

    if (datePickerVisible) {
        DatePickerDialog(
            onDismissRequest = { datePickerVisible = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerVisible = false
                        val millis = datePickerState.selectedDateMillis ?: Instant.now().toEpochMilli()
                        val zdt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
                        dateSelectedAction(
                            LocalDate.from(zdt.toLocalDate())
                        )
                    },
                    shapes = androidx.compose.material3.ButtonDefaults.shapes(),
                    enabled = datePickerState.selectedDateMillis != null
                ) {
                    Text(
                        text = stringResource(id = R.string.ok)
                    )
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    var columnModifier = modifier
    if (selectedTab == 0)
        columnModifier = columnModifier.verticalScroll(rememberScrollState())

    Column(
        modifier = columnModifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ButtonWithIconAndText(
            text = getLongLocalDateString(date.atStartOfDay(ZoneId.systemDefault())),
            drawableId = R.drawable.ic_calendar_checked,
            onClick = {
                datePickerVisible = true
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButtonWithIconAndText(
                text = stringResource(id = R.string.previous),
                drawableId = R.drawable.ic_previous,
                onClick = {
                    dateSelectedAction(date.minusDays(1))
                }
            )
            if (date != LocalDate.now()) {
                OutlinedButtonWithIconAndText(
                    text = stringResource(id = R.string.next),
                    drawableId = R.drawable.ic_next,
                    drawableOnStart = false,
                    onClick = {
                        dateSelectedAction(date.plusDays(1))
                    }
                )
            }
        }

        val view = LocalView.current
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = {
                    if (selectedTab != 0) {
                        view.performSegmentTickHaptic()
                    }
                    selectedTab = 0
                },
                text = {
                    Text(
                        text = stringResource(id = R.string.check_ins)
                    )
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = {
                    if (selectedTab != 1) {
                        view.performSegmentTickHaptic()
                    }
                    selectedTab = 1
                },
                text = {
                    Text(
                        text = stringResource(id = R.string.map_view)
                    )
                },
                enabled = (statistics.featureCollection?.features?.size?.compareTo(0) ?: -1) > 0
            )
        }
        if (selectedTab == 0) {
            FlowRow(
                maxItemsInEachRow = 2,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Fact(
                    icon = R.drawable.ic_train,
                    text = pluralStringResource(
                        id = R.plurals.journeys,
                        count = statistics.count,
                        statistics.count
                    )
                )
                Fact(
                    icon = R.drawable.ic_score,
                    text = stringResource(id = R.string.display_points, statistics.points),
                    iconEnd = true
                )
                Fact(
                    icon = R.drawable.ic_travel_time,
                    text = getDurationString(duration = statistics.duration)
                )
                Fact(
                    icon = R.drawable.ic_navigation,
                    text = getFormattedDistance(distance = statistics.distance),
                    iconEnd = true
                )
            }
            checkIns.forEach { checkIn ->
                CheckInCard(
                    checkInCardViewModel = checkInCardViewModel,
                    status = checkIn,
                    joinConnection = { },
                    loggedInUserViewModel = loggedInUserViewModel,
                    settingsViewModel = settingsViewModel,
                    statusSelected = statusSelectedAction,
                    handleEditClicked = statusEditAction
                )
            }
        } else {
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
            ) {
                var map: org.maplibre.compose.map.MapState? = remember { null }

                val coords = remember(statistics.featureCollection) {
                    val gson = com.google.gson.Gson()
                    extractPositionsFromGeoJson(gson.toJsonTree(statistics.featureCollection))
                }

                LaunchedEffect(coords, map) {
                    val m = map ?: return@LaunchedEffect
                    coords.toBoundingBox()?.let { bbox ->
                        snapshotFlow { m.viewport }
                            .first { viewport -> viewport != null }

                        m.animateCameraToBounds(
                            boundingBox = bbox,
                            fit = org.maplibre.compose.camera.CameraFit(
                                fitPadding = org.maplibre.compose.util.DpPadding(72.dp, 72.dp, 72.dp, 72.dp)
                            ),
                            animation = org.maplibre.compose.camera.CameraAnimation.Ease { duration = 100.milliseconds }
                        )
                    }
                }
                val initialCameraPosition = remember(coords) {
                    coords.toInitialCameraPosition() ?: org.maplibre.compose.camera.CameraPosition()
                }

                OpenRailwayMapView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    initialCameraPosition = initialCameraPosition,
                    onMapReady = {
                        map = it
                    }
                ) {
                    val styledGeoJson = remember(statistics.featureCollection, checkIns) {
                        val fallbackHex = String.format("#%06X", 0xFFFFFF and PolylineColor.toArgb())
                        val gson = com.google.gson.Gson()
                        val jsonElement = gson.toJsonTree(statistics.featureCollection)
                        if (jsonElement is com.google.gson.JsonObject) {
                            jsonElement.getAsJsonArray("features")?.forEach { f ->
                                if (f is com.google.gson.JsonObject) {
                                    var props = f.getAsJsonObject("properties")
                                    if (props == null) {
                                        props = com.google.gson.JsonObject()
                                        f.add("properties", props)
                                    }
                                    val statusId = if (props.has("statusId") && !props.get("statusId").isJsonNull) props.get("statusId").asInt else null
                                    val status = checkIns.firstOrNull { it.id == statusId }
                                    val statusLineColor = status?.journey?.lineColor
                                    val hex = statusLineColor?.let { if (it.startsWith("#")) it else "#$it" } ?: fallbackHex
                                    props.addProperty("lineColor", hex)
                                }
                            }
                        }
                        jsonElement
                    }
                    RoutePolylineLayer(geoJson = styledGeoJson)
                }
            }
        }
        Box { }
    }
}

@Composable
private fun Fact(
    icon: Int,
    text: String,
    iconEnd: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        if (!iconEnd) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                modifier = Modifier.padding(end = 12.dp)
            )
        }
        Text(
            text = text,
            style = LocalFont.current.titleLarge
        )
        if (iconEnd) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

@Preview
@Composable
private fun DailyStatisticsPreview() {
    val statistics = DailyStatistics(
        listOf(),
        4711,
        815,
        42,
        FeatureCollection(null, null)
    )
    val loggedInUserViewModel = viewModel<LoggedInUserViewModel>()
    MainTheme {
        DailyStatisticsView(
            statistics = statistics,
            loggedInUserViewModel = loggedInUserViewModel,
            modifier = Modifier.fillMaxWidth(),
            date = LocalDate.now()
        )
    }
}
