package de.hbch.traewelling.ui.searchConnection

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.hbch.traewelling.R
import de.hbch.traewelling.api.ApiError
import de.hbch.traewelling.api.ApiErrorType
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.station.Station
import de.hbch.traewelling.api.models.trip.Departure
import de.hbch.traewelling.api.models.trip.DeparturePage
import de.hbch.traewelling.api.models.trip.Line
import de.hbch.traewelling.api.models.trip.MotisTravelType
import de.hbch.traewelling.api.models.trip.ProductType
import de.hbch.traewelling.shared.CheckInViewModel
import de.hbch.traewelling.shared.LoggedInUserViewModel
import de.hbch.traewelling.shared.SettingsViewModel
import de.hbch.traewelling.theme.AppTypography
import de.hbch.traewelling.theme.MainTheme
import de.hbch.traewelling.theme.TraewelldroidDark
import de.hbch.traewelling.ui.composables.ApiErrorCard
import de.hbch.traewelling.ui.composables.DataLoading
import de.hbch.traewelling.ui.composables.LineIcon
import de.hbch.traewelling.ui.composables.LineIconView
import de.hbch.traewelling.ui.composables.PullToRefreshHapticBox
import de.hbch.traewelling.ui.composables.PullToRefreshInlineIndicator
import de.hbch.traewelling.ui.search.Search
import de.hbch.traewelling.util.getLastDestination
import de.hbch.traewelling.util.getLocalTimeString
import de.hbch.traewelling.util.getTravelTypeIcon
import de.hbch.traewelling.util.getTravelTypeString
import de.hbch.traewelling.util.openLink
import de.hbch.traewelling.util.performSegmentTickHaptic
import de.hbch.traewelling.util.performToggleHaptic
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.time.Duration.Companion.milliseconds

data class StationTopBarState(
    val ownerKey: String,
    val stationName: String,
    val stationRl100: String?,
    val collapseProgressProvider: () -> Float,
    val onTapToScrollTop: () -> Unit
)

@Composable
fun SearchConnection(
    loggedInUserViewModel: LoggedInUserViewModel,
    checkInViewModel: CheckInViewModel,
    station: Int,
    currentSearchDate: ZonedDateTime,
    ownerKey: String = "",
    onTripSelected: () -> Unit = { },
    onHomelandSelected: (Station) -> Unit = { },
    onCreateManualTrip: () -> Unit = { },
    onTopBarStationChange: (StationTopBarState?) -> Unit = { },
    onClearTopBarStation: (String) -> Unit = { }
) {
    val viewModel: SearchConnectionViewModel = viewModel()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val recentStations by loggedInUserViewModel.lastVisitedStations.observeAsState()
    val homelandStation by loggedInUserViewModel.home.observeAsState()

    var loadError by remember { mutableStateOf<ApiError?>(null) }
    var retryTrigger by remember { mutableIntStateOf(0) }
    var isRefreshing by remember { mutableStateOf(false) }
    var departurePage by remember { mutableStateOf<DeparturePage?>(null) }
    var stationId by rememberSaveable { mutableIntStateOf(station) }
    val stationMeta by remember { derivedStateOf { departurePage?.meta?.station } }
    val stationName by remember { derivedStateOf { stationMeta?.name ?: "" } }
    val stationRl100 by remember { derivedStateOf { stationMeta?.rl100 } }
    val trips by remember { derivedStateOf { departurePage?.data ?: listOf() } }
    val times by remember { derivedStateOf { departurePage?.meta?.times } }
    val removedCount by remember { derivedStateOf { departurePage?.meta?.removedCount } }
    val isHomelandStation by remember {
        derivedStateOf { homelandStation?.id == stationId }
    }

    var searchDate by rememberSaveable { mutableStateOf(currentSearchDate) }
    var loading by remember { mutableStateOf(false) }
    var selectedFilter by rememberSaveable { mutableStateOf<FilterType?>(null) }

    LaunchedEffect(stationId, searchDate, selectedFilter, retryTrigger) {
        if (!isRefreshing) {
            loading = true
        }
        loadError = null

        when (val result = viewModel.searchConnections(stationId, searchDate, selectedFilter)) {
            is ApiResult.Success -> {
                departurePage = result.data
            }
            else -> {
                departurePage = null
                loadError = result.errorOrNull()
            }
        }
        loading = false
        isRefreshing = false
    }

    SearchConnection(
        modifier = Modifier.fillMaxSize(),
        stationId = stationId,
        stationName = stationName,
        stationRl100 = stationRl100,
        isHomelandStation = isHomelandStation,
        searchTime = searchDate,
        trips = trips,
        isLoading = loading,
        isRefreshing = isRefreshing,
        hasPreviousTime = times?.previous != null,
        hasNextTime = times?.next != null,
        loadError = loadError,
        removedCount = removedCount,
        searchContent = {
            Search(
                homelandStation = homelandStation,
                recentStations = recentStations,
                onStationSelected = { selectedStationId ->
                    stationId = selectedStationId
                },
                queryUsers = false,
                modifier = Modifier.fillMaxWidth()
            )
        },
        onRefresh = {
            isRefreshing = true
            retryTrigger++
        },
        onRetry = { retryTrigger++ },
        onPreviousTime = {
            times?.previous?.let { searchDate = it }
        },
        onNextTime = {
            times?.next?.let { searchDate = it }
        },
        onTripSelection = { trip ->
            checkInViewModel.reset()
            checkInViewModel.lineName =
                trip.line?.name ?: trip.line?.journeyNumber ?: ""
            checkInViewModel.lineId = trip.line?.id
            checkInViewModel.lineColor = trip.line?.lineColor
            checkInViewModel.textColor = trip.line?.textColor
            checkInViewModel.tripId = trip.tripId
            checkInViewModel.originId = trip.station?.id ?: -1
            checkInViewModel.originEvaIdentifier = trip.station?.evaIdentifier
            checkInViewModel.departureTime = trip.plannedDeparture
            checkInViewModel.category =
                trip.line?.safeProductType ?: ProductType.UNKNOWN
            checkInViewModel.origin = trip.station?.name ?: ""

            onTripSelected()
        },
        onTimeSelection = {
            searchDate = it
        },
        onHomelandStationSelection = {
            coroutineScope.launch {
                val s = viewModel.setUserHomelandStation(stationId)
                if (s != null) {
                    loggedInUserViewModel.setHomelandStation(s)
                    onHomelandSelected(s)
                }
            }
        },
        onCreateManualTrip = onCreateManualTrip,
        onRemovedCountClick = {
            context.openLink("https://help.traewelling.de/features/timetable/licensing/")
        },
        appliedFilter = selectedFilter,
        onFilter = {
            selectedFilter = it
        },
        ownerKey = ownerKey,
        onTopBarStationChange = onTopBarStationChange,
        onClearTopBarStation = onClearTopBarStation
    )
}

@Composable
fun SearchConnection(
    modifier: Modifier = Modifier,
    stationId: Int? = null,
    stationName: String = "",
    stationRl100: String? = null,
    isHomelandStation: Boolean = false,
    searchTime: ZonedDateTime = ZonedDateTime.now(),
    trips: List<Departure>? = null,
    isLoading: Boolean = false,
    isRefreshing: Boolean = false,
    hasPreviousTime: Boolean = true,
    hasNextTime: Boolean = true,
    loadError: ApiError? = null,
    removedCount: Int? = null,
    searchContent: (@Composable () -> Unit)? = null,
    ownerKey: String = "",
    onRefresh: () -> Unit = { },
    onRetry: () -> Unit = { },
    onPreviousTime: () -> Unit = { },
    onNextTime: () -> Unit = { },
    appliedFilter: FilterType? = null,
    onFilter: (FilterType?) -> Unit = { },
    onTripSelection: (Departure) -> Unit = { },
    onHomelandStationSelection: () -> Unit = { },
    onTimeSelection: (ZonedDateTime) -> Unit = { },
    onCreateManualTrip: () -> Unit = { },
    onRemovedCountClick: () -> Unit = { },
    onTopBarStationChange: (StationTopBarState?) -> Unit = { },
    onClearTopBarStation: (String) -> Unit = { }
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val displayDivergentStop = if (isPreview) {
        true
    } else {
        val settingsViewModel: SettingsViewModel = viewModel(
            viewModelStoreOwner = context as ViewModelStoreOwner
        )
        val appPreferences by settingsViewModel.appPreferences.collectAsStateWithLifecycle()
        appPreferences.displayDivergentStop
    }

    var datePickerVisible by remember { mutableStateOf(false) }
    var timePickerVisible by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = searchTime.toInstant().toEpochMilli()
    )
    val timePickerState = rememberTimePickerState(
        initialHour = searchTime.hour,
        initialMinute = searchTime.minute
    )

    if (datePickerVisible) {
        DatePickerDialog(
            onDismissRequest = { datePickerVisible = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerVisible = false
                        timePickerVisible = true
                    },
                    shapes = ButtonDefaults.shapes(),
                    enabled = datePickerState.selectedDateMillis != null
                ) {
                    Text(text = stringResource(id = R.string.ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { datePickerVisible = false },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(text = stringResource(id = android.R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (timePickerVisible) {
        DatePickerDialog(
            onDismissRequest = { timePickerVisible = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        timePickerVisible = false

                        val selectedDate = datePickerState.selectedDateMillis
                        if (selectedDate != null) {
                            val dateTime = Instant
                                .ofEpochMilli(selectedDate)
                                .atZone(ZoneId.systemDefault())
                                .withHour(timePickerState.hour)
                                .withMinute(timePickerState.minute)

                            onTimeSelection(dateTime)
                        }
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(text = stringResource(id = R.string.ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { timePickerVisible = false },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(text = stringResource(id = android.R.string.cancel))
                }
            }
        ) {
            TimePicker(
                state = timePickerState,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    val pullRefreshState = rememberPullToRefreshState()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val view = LocalView.current

    val defaultHeaderHeightPx = with(density) { 56.dp.roundToPx() }
    var measuredHeaderHeightPx by remember { mutableIntStateOf(0) }

    val headerCollapseProgress by remember(listState, defaultHeaderHeightPx) {
        derivedStateOf {
            val headerItem = listState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.key == "station_header" }
            if (headerItem == null) {
                val hasItems = listState.layoutInfo.totalItemsCount > 0
                if (hasItems && listState.firstVisibleItemIndex > 0) 1f else 0f
            } else {
                val scrolledPastPx = (-headerItem.offset).coerceAtLeast(0)
                val range = (if (measuredHeaderHeightPx > 0) measuredHeaderHeightPx else defaultHeaderHeightPx)
                    .coerceAtLeast(1)
                    .toFloat()
                (scrolledPastPx / range).coerceIn(0f, 1f)
            }
        }
    }

    LaunchedEffect(ownerKey, stationName, stationRl100) {
        if (stationName.isNotBlank()) {
            onTopBarStationChange(
                StationTopBarState(
                    ownerKey = ownerKey,
                    stationName = stationName,
                    stationRl100 = stationRl100,
                    collapseProgressProvider = { headerCollapseProgress },
                    onTapToScrollTop = {
                        coroutineScope.launch {
                            listState.animateScrollToItem(0)
                        }
                    }
                )
            )
        } else {
            onClearTopBarStation(ownerKey)
        }
    }

    DisposableEffect(ownerKey) {
        onDispose {
            onClearTopBarStation(ownerKey)
        }
    }

    val hasTrips = !isLoading && loadError == null && !trips.isNullOrEmpty()
    val motionScheme = MaterialTheme.motionScheme
    val placementSpec = motionScheme.defaultSpatialSpec<IntOffset>()
    val fadeInSpec = motionScheme.defaultEffectsSpec<Float>()
    val fadeOutSpec = motionScheme.fastEffectsSpec<Float>()
    val keyedTrips = remember(trips) {
        if (trips.isNullOrEmpty()) {
            emptyList()
        } else {
            val counts = HashMap<String, Int>(trips.size)
            trips.map { trip ->
                val baseKey = "${trip.tripId}_${trip.plannedDeparture}_${trip.station?.id}"
                val count = counts.getOrDefault(baseKey, 0)
                counts[baseKey] = count + 1
                val uniqueKey = if (count == 0) baseKey else "${baseKey}_$count"
                uniqueKey to trip
            }
        }
    }
    val entranceKey = Triple(stationId, searchTime, appliedFilter)
    val animatedKeys = remember(entranceKey) { mutableSetOf<String>() }
    var initialEntranceActive by remember(entranceKey) { mutableStateOf(true) }

    LaunchedEffect(entranceKey, hasTrips) {
        if (hasTrips && initialEntranceActive) {
            delay(600.milliseconds)
            initialEntranceActive = false
        }
    }

    LaunchedEffect(entranceKey, listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            initialEntranceActive = false
        }
    }

    Box(modifier = modifier) {
        PullToRefreshHapticBox(
            modifier = Modifier.fillMaxSize(),
            state = pullRefreshState,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            indicator = {}
        ) {
            val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp + navigationBarsBottom),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (searchContent != null) {
                    item(key = "search_bar") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            searchContent()
                            PullToRefreshInlineIndicator(
                                state = pullRefreshState,
                                isRefreshing = isRefreshing,
                                maxDistance = 64.dp,
                                indicatorBottomPadding = 0.dp
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                } else {
                    item(key = "refresh_indicator") {
                        PullToRefreshInlineIndicator(
                            state = pullRefreshState,
                            isRefreshing = isRefreshing,
                            maxDistance = 64.dp,
                            indicatorBottomPadding = 0.dp
                        )
                    }
                }

                // Station header directly on canvas
                item(key = "station_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coordinates ->
                                if (coordinates.size.height > 0) {
                                    measuredHeaderHeightPx = coordinates.size.height
                                }
                            }
                            .graphicsLayer {
                                val clamped = headerCollapseProgress.coerceIn(0f, 1f)
                                alpha = 1f - (clamped * 0.85f)
                                val scale = 1f - (clamped * 0.04f)
                                scaleX = scale
                                scaleY = scale
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stationName.ifBlank {
                                        stringResource(id = R.string.departures_at, "")
                                    },
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (!stationRl100.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = stationRl100,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = stringResource(
                                    id = R.string.departures_from_time,
                                    getLocalTimeString(searchTime)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledIconToggleButton(
                            checked = isHomelandStation,
                            onCheckedChange = {
                                view.performToggleHaptic(!isHomelandStation)
                                onHomelandStationSelection()
                            },
                            shapes = IconButtonDefaults.toggleableShapes()
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_home),
                                contentDescription = stringResource(id = R.string.set_homeland)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // Single-row scrollable Connected ToggleButtons
                item(key = "filter_bar") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        val filters = FilterType.entries
                        filters.forEachIndexed { index, filter ->
                            val isSelected = appliedFilter == filter
                            ToggleButton(
                                checked = isSelected,
                                onCheckedChange = {
                                    view.performSegmentTickHaptic()
                                    onFilter(if (isSelected) null else filter)
                                },
                                shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    filters.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                if (isSelected) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_check),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    TravelTypeBadgeIcon(
                                        iconRes = filter.iconRes,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(id = filter.stringId),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }

                if (loadError != null) {
                    item(key = "error_card") {
                        ApiErrorCard(
                            error = loadError,
                            generalMessage = if (loadError.type == ApiErrorType.SERVER_ERROR) {
                                stringResource(R.string.timetable_api_error)
                            } else {
                                null
                            },
                            onRetry = onRetry
                        )
                    }
                } else if (isLoading) {
                    item(key = "loading") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DataLoading()
                        }
                    }
                } else if (trips.isNullOrEmpty()) {
                    item(key = "empty") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(id = R.string.no_departures),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 28.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = keyedTrips,
                        key = { _, [itemKey, _] -> itemKey }
                    ) { index, [itemKey, trip] ->
                        val shape = rememberSegmentedItemShape(index, keyedTrips.lastIndex)
                        val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

                        ExpressiveDepartureEntrance(
                            itemKey = itemKey,
                            index = index,
                            shouldStagger = initialEntranceActive,
                            animatedKeys = animatedKeys,
                            isPreview = isPreview,
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(
                                    fadeInSpec = fadeInSpec,
                                    placementSpec = placementSpec,
                                    fadeOutSpec = fadeOutSpec
                                )
                        ) {
                            Surface(
                                shape = shape,
                                color = if (trip.isCancelled) {
                                    if (isDark) CancelledCardDark else CancelledCardLight
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onTripSelection(trip) }
                            ) {
                                ConnectionListItem(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    productType = trip.line?.safeProductType ?: ProductType.UNKNOWN,
                                    travelType = trip.line?.travelType,
                                    departurePlanned = trip.plannedDeparture ?: ZonedDateTime.now(),
                                    departureReal = trip.departure,
                                    isCancelled = trip.isCancelled,
                                    destination = getLastDestination(trip),
                                    departureStation =
                                        if (!trip.station?.name.isNullOrBlank() && stationId != null && trip.station.id != stationId && displayDivergentStop)
                                            trip.station.name
                                        else
                                            null,
                                    line = trip.line,
                                    platformPlanned = trip.plannedPlatform,
                                    platformReal = trip.platform
                                )
                            }
                        }
                    }

                    if (removedCount != null && removedCount > 0) {
                        item(key = "removed_notice") {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = pluralStringResource(
                                    R.plurals.removed_departures,
                                    removedCount,
                                    removedCount
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onRemovedCountClick() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Centered HorizontalFloatingToolbar for pagination, time picker, and manual trip creation
        HorizontalFloatingToolbar(
            expanded = true,
            colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            floatingActionButton = {
                FloatingToolbarDefaults.VibrantFloatingActionButton(
                    onClick = onCreateManualTrip
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_add),
                        contentDescription = stringResource(id = R.string.create_manual_trip)
                    )
                }
            }
        ) {
            ToolbarDirectionButton(
                iconRes = R.drawable.ic_previous,
                label = stringResource(id = R.string.earlier),
                enabled = hasPreviousTime && !isLoading,
                onClick = onPreviousTime
            )
            FilledTonalButton(
                onClick = {
                    datePickerState.selectedDateMillis = searchTime.toInstant().toEpochMilli()
                    datePickerVisible = true
                },
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_time),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = getLocalTimeString(searchTime),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            ToolbarDirectionButton(
                iconRes = R.drawable.ic_next,
                label = stringResource(id = R.string.later),
                enabled = hasNextTime && !isLoading,
                onClick = onNextTime
            )
        }
    }
}

@Composable
private fun ToolbarDirectionButton(
    iconRes: Int,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (enabled) {
        LocalContentColor.current
    } else {
        LocalContentColor.current.copy(alpha = 0.38f)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .widthIn(min = 52.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = tint,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun ExpressiveDepartureEntrance(
    itemKey: String,
    index: Int,
    shouldStagger: Boolean,
    animatedKeys: MutableSet<String>,
    isPreview: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val motionScheme = MaterialTheme.motionScheme
    val spatialSpec = motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()
    val shouldAnimate = remember(itemKey) {
        !isPreview && shouldStagger && itemKey !in animatedKeys
    }
    val slideScaleProgress = remember(itemKey) {
        Animatable(if (shouldAnimate) 0f else 1f)
    }
    val alphaProgress = remember(itemKey) {
        Animatable(if (shouldAnimate) 0f else 1f)
    }
    val translateOffsetPx = with(LocalDensity.current) { 28.dp.toPx() }

    LaunchedEffect(itemKey) {
        animatedKeys.add(itemKey)
        if (shouldAnimate) {
            delay((index.coerceAtMost(8) * 35).milliseconds)
            launch {
                alphaProgress.animateTo(1f, effectsSpec)
            }
            launch {
                slideScaleProgress.animateTo(1f, spatialSpec)
            }
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            val spatial = slideScaleProgress.value
            val alphaValue = alphaProgress.value.coerceIn(0f, 1f)
            alpha = alphaValue
            translationY = (1f - spatial) * translateOffsetPx
            val scale = 0.96f + 0.04f * spatial
            scaleX = scale
            scaleY = scale
        }
    ) {
        content()
    }
}

@Composable
private fun rememberSegmentedItemShape(index: Int, lastIndex: Int): Shape {
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.Dp>()
    val topRadius by animateDpAsState(
        targetValue = if (lastIndex <= 0 || index == 0) 24.dp else 6.dp,
        animationSpec = spatialSpec,
        label = "segmentedTopRadius"
    )
    val bottomRadius by animateDpAsState(
        targetValue = if (lastIndex <= 0 || index == lastIndex) 24.dp else 6.dp,
        animationSpec = spatialSpec,
        label = "segmentedBottomRadius"
    )
    return RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius
    )
}

private fun segmentedItemShape(index: Int): Shape = when (index) {
    0 -> RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 24.dp,
        bottomStart = 6.dp,
        bottomEnd = 6.dp
    )
    1 -> RoundedCornerShape(
        topStart = 6.dp,
        topEnd = 6.dp,
        bottomStart = 24.dp,
        bottomEnd = 24.dp
    )
    else -> RoundedCornerShape(6.dp)
}

@Composable
fun ConnectionListItem(
    productType: ProductType,
    travelType: MotisTravelType?,
    departurePlanned: ZonedDateTime,
    departureReal: ZonedDateTime?,
    isCancelled: Boolean,
    destination: String,
    departureStation: String?,
    line: Line?,
    platformPlanned: String?,
    platformReal: String?,
    modifier: Modifier = Modifier
) {
    val isPreview = LocalInspectionMode.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val delayMinutes = if (departureReal != null) {
        Duration.between(departurePlanned, departureReal).toMinutes()
    } else {
        0L
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: travel icon + line badge + platform, destination, optional divergent stop
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TravelTypeBadgeIcon(
                    iconRes = getTravelTypeIcon(travelType, productType),
                    contentDescription = stringResource(getTravelTypeString(travelType, productType)),
                    monochromeTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                if (isPreview) {
                    LineIconView(
                        lineName = line?.name ?: "",
                        lineColorString = line?.lineColor,
                        textColorString = line?.textColor
                    )
                } else {
                    LineIcon(
                        lineName = line?.name ?: "",
                        journeyNumber = line?.journeyNumber,
                        lineColorString = line?.lineColor,
                        textColorString = line?.textColor
                    )
                }
                Platform(
                    planned = platformPlanned,
                    real = platformReal,
                    isCancelled = isCancelled
                )
            }
            Text(
                text = destination,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textDecoration = if (isCancelled) TextDecoration.LineThrough else TextDecoration.None,
                color = if (isCancelled) {
                    if (isDark) CancelledTextDark else CancelledTextLight
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            if (departureStation != null) {
                Text(
                    text = stringResource(id = R.string.from_station, departureStation),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Right: time + status pill
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isCancelled) {
                Text(
                    text = getLocalTimeString(date = departurePlanned),
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = TextDecoration.LineThrough,
                    color = if (isDark) CancelledTimeDark else CancelledTimeLight
                )
                StatusPill(
                    text = stringResource(id = R.string.cancelled),
                    containerColor = if (isDark) AlertRedDark else AlertRedLight,
                    contentColor = Color.White
                )
            } else {
                Text(
                    text = getLocalTimeString(departureReal ?: departurePlanned),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        delayMinutes > 5 -> if (isDark) MajorDelayTimeDark else AlertRedLight
                        delayMinutes > 0 -> if (isDark) MinorDelayTimeDark else MinorDelayTimeLight
                        departureReal != null -> if (isDark) OnTimeDark else OnTimeLight
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                if (delayMinutes > 0) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = getLocalTimeString(date = departurePlanned),
                            style = MaterialTheme.typography.labelSmall,
                            textDecoration = TextDecoration.LineThrough,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StatusPill(
                            text = "+$delayMinutes",
                            containerColor = if (delayMinutes > 5) {
                                if (isDark) AlertRedDark else AlertRedLight
                            } else {
                                MinorDelayPillBg
                            },
                            contentColor = if (delayMinutes > 5) {
                                Color.White
                            } else {
                                MinorDelayPillFg
                            }
                        )
                    }
                } else if (departureReal != null) {
                    StatusPill(
                        text = stringResource(id = R.string.on_time),
                        containerColor = if (isDark) OnTimePillBgDark else OnTimePillBgLight,
                        contentColor = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(containerColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1
        )
    }
}

private val PlatformBlueLight = Color(0xFF003B7E)
private val PlatformBlueDark = Color(0xFF0D47A1)
private val OnTimeLight = Color(0xFF147A2E)
private val OnTimeDark = Color(0xFF4ADE80)
private val OnTimePillBgLight = Color(0xFF1B7F32)
private val OnTimePillBgDark = Color(0xFF2E7D32)
private val MinorDelayTimeLight = Color(0xFFC65100)
private val MinorDelayTimeDark = Color(0xFFFFB74D)
private val MinorDelayPillBg = Color(0xFFFFB300)
private val MinorDelayPillFg = Color(0xFF1F1400)
private val MajorDelayTimeDark = Color(0xFFFF6B6B)
private val AlertRedLight = Color(0xFFB71C1C)
private val AlertRedDark = Color(0xFFC62828)
private val CancelledCardLight = Color(0xFFFFE4E6)
private val CancelledCardDark = Color(0xFF3F1D20)
private val CancelledTextLight = Color(0xFF5A2E31)
private val CancelledTextDark = Color(0xFFEBC8CA)
private val CancelledTimeLight = Color(0xFFB71C1C)
private val CancelledTimeDark = Color(0xFFFFB4AB)
private val CancelledPlatformBgLight = Color(0xFFE5CFD1)
private val CancelledPlatformBgDark = Color(0xFF5E3135)
private val CancelledPlatformFgLight = Color(0xFF4A1F23)
private val CancelledPlatformFgDark = Color(0xFFFFCDD2)

@Composable
fun Platform(
    planned: String?,
    real: String?,
    isCancelled: Boolean = false
) {
    val label = real ?: planned
    if (!label.isNullOrBlank()) {
        val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        val changed = real != null && planned != null && real != planned
        val containerColor = when {
            isCancelled -> if (isDark) CancelledPlatformBgDark else CancelledPlatformBgLight
            changed -> if (isDark) AlertRedDark else AlertRedLight
            else -> if (isDark) PlatformBlueDark else PlatformBlueLight
        }
        val contentColor = when {
            isCancelled -> if (isDark) CancelledPlatformFgDark else CancelledPlatformFgLight
            else -> Color.White
        }
        Box(
            modifier = Modifier
                .background(
                    color = containerColor,
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(vertical = 3.dp, horizontal = 7.dp)
        ) {
            Text(
                text = stringResource(
                    id = R.string.platform,
                    label
                ),
                color = contentColor,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                textDecoration = if (isCancelled) TextDecoration.LineThrough else TextDecoration.None
            )
        }
    }
}

private val multicolorTravelIcons = setOf(
    R.drawable.ic_suburban,
    R.drawable.ic_subway,
    R.drawable.ic_tram,
    R.drawable.ic_bus
)

@Composable
private fun TravelTypeBadgeIcon(
    iconRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    monochromeTint: Color = LocalContentColor.current
) {
    if (iconRes in multicolorTravelIcons) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            modifier = modifier
        )
    } else {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            tint = monochromeTint,
            modifier = modifier
        )
    }
}

enum class FilterType {
    EXPRESS {
        override val stringId = R.string.product_type_express
        override val filterQuery = "express"
        override val iconRes = R.drawable.ic_train
    },
    REGIONAL {
        override val stringId = R.string.product_type_regional
        override val filterQuery = "regional"
        override val iconRes = R.drawable.ic_train
    },
    SUBURBAN {
        override val stringId = R.string.product_type_suburban
        override val filterQuery = "suburban"
        override val iconRes = R.drawable.ic_suburban
    },
    SUBWAY {
        override val stringId = R.string.product_type_subway
        override val filterQuery = "subway"
        override val iconRes = R.drawable.ic_subway
    },
    TRAM {
        override val stringId = R.string.product_type_tram
        override val filterQuery = "tram"
        override val iconRes = R.drawable.ic_tram
    },
    BUS {
        override val stringId = R.string.product_type_bus
        override val filterQuery = "bus"
        override val iconRes = R.drawable.ic_bus
    },
    FERRY {
        override val stringId = R.string.product_type_ferry
        override val filterQuery = "ferry"
        override val iconRes = R.drawable.ic_ferry
    };

    abstract val stringId: Int
    abstract val filterQuery: String
    abstract val iconRes: Int
}

private fun previewDepartures(): List<Departure> {
    val base = ZonedDateTime.of(2026, 12, 19, 15, 2, 0, 0, ZoneId.systemDefault())
    return listOf(
        Departure(
            tripId = "1",
            plannedDeparture = base.plusMinutes(3),
            departure = base.plusMinutes(3),
            plannedPlatform = "12",
            platform = "12",
            direction = "München Hbf",
            line = Line("line", "ice-613", "613", "ICE 613", ProductType.NATIONAL_EXPRESS, MotisTravelType.RAIL, "C62828", "FFFFFF"),
            station = null,
            isCancelled = false
        ),
        Departure(
            tripId = "2",
            plannedDeparture = base,
            departure = base.plusMinutes(7),
            plannedPlatform = "102",
            platform = "101",
            direction = "Herrenberg über S-Vaihingen",
            line = Line("line", "s1", null, "S1", ProductType.SUBURBAN, MotisTravelType.SUBURBAN, "43A047", "FFFFFF"),
            station = null,
            isCancelled = false
        ),
        Departure(
            tripId = "3",
            plannedDeparture = base.plusMinutes(9),
            departure = base.plusMinutes(11),
            plannedPlatform = "8",
            platform = "8",
            direction = "Friedrichshafen Hafen",
            line = Line("line", "re5", "4219", "RE 5", ProductType.REGIONAL, MotisTravelType.RAIL, "1E88E5", "FFFFFF"),
            station = null,
            isCancelled = false
        ),
        Departure(
            tripId = "4",
            plannedDeparture = base.plusMinutes(16),
            departure = null,
            plannedPlatform = "5",
            platform = null,
            direction = "Tübingen Hbf",
            line = Line("line", "mex12", null, "MEX 12", ProductType.REGIONAL_EXPRESS, MotisTravelType.RAIL, "5E35B1", "FFFFFF"),
            station = null,
            isCancelled = true
        ),
        Departure(
            tripId = "5",
            plannedDeparture = base.plusMinutes(24),
            departure = base.plusMinutes(37),
            plannedPlatform = "14",
            platform = "16",
            direction = "Oberstdorf",
            line = Line("line", "ic2012", "2012", "IC 2012", ProductType.NATIONAL, MotisTravelType.RAIL, "FB8C00", "000000"),
            station = null,
            isCancelled = false
        )
    )
}

@Preview(name = "Abfahrtssuche (Light)", widthDp = 390, heightDp = 820)
@Composable
fun SearchConnectionPreview() {
    MainTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SearchConnection(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                stationName = "Stuttgart Hbf",
                stationRl100 = "TS",
                searchTime = ZonedDateTime.of(2026, 12, 19, 15, 2, 0, 0, ZoneId.systemDefault()),
                trips = previewDepartures(),
                removedCount = 2
            )
        }
    }
}

@Preview(name = "Abfahrtssuche (Dark)", widthDp = 390, heightDp = 820)
@Composable
fun SearchConnectionDarkPreview() {
    MaterialExpressiveTheme(
        colorScheme = darkColorScheme(
            primary = TraewelldroidDark,
            secondary = TraewelldroidDark,
            tertiary = TraewelldroidDark
        ),
        motionScheme = MotionScheme.expressive(),
        typography = AppTypography
    ) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SearchConnection(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                stationName = "Stuttgart Hbf",
                stationRl100 = "TS",
                isHomelandStation = true,
                searchTime = ZonedDateTime.of(2026, 12, 19, 15, 2, 0, 0, ZoneId.systemDefault()),
                trips = previewDepartures(),
                appliedFilter = FilterType.REGIONAL
            )
        }
    }
}

@Preview
@Composable
fun ConnectionListItemPreview() {
    val now = ZonedDateTime.now()
    MainTheme(dynamicColor = false) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Surface(
                shape = segmentedItemShape(0),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                ConnectionListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    productType = ProductType.BUS,
                    travelType = MotisTravelType.BUS,
                    departurePlanned = now,
                    departureReal = now.plusMinutes(4),
                    isCancelled = false,
                    destination = "Memmingen",
                    departureStation = null,
                    line = null,
                    platformPlanned = "2",
                    platformReal = "3 Süd"
                )
            }
            Surface(
                shape = segmentedItemShape(1),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
            ) {
                ConnectionListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    productType = ProductType.TRAM,
                    travelType = MotisTravelType.TRAM,
                    departurePlanned = now,
                    departureReal = now,
                    isCancelled = true,
                    destination = "S-Vaihingen über Dachswald, Panoramabahn etc pp",
                    departureStation = "Hauptbahnhof, Arnulf-Klett-Platz, einmal über den Fernwanderweg",
                    line = null,
                    platformPlanned = "2",
                    platformReal = "2"
                )
            }
        }
    }
}
