package de.hbch.traewelling.ui.statistics

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.gson.Gson
import de.hbch.traewelling.R
import de.hbch.traewelling.api.ApiError
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.statistics.DailyStatistics
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.data.models.TagDefaultValues
import de.hbch.traewelling.shared.LoggedInUserViewModel
import de.hbch.traewelling.shared.SettingsViewModel
import de.hbch.traewelling.theme.MainTheme
import de.hbch.traewelling.theme.PolylineColor
import de.hbch.traewelling.ui.composables.ApiErrorCard
import de.hbch.traewelling.ui.composables.DataLoading
import de.hbch.traewelling.ui.composables.ExpressiveItemEntrance
import de.hbch.traewelling.ui.composables.OpenRailwayMapView
import de.hbch.traewelling.ui.composables.PullToRefreshPushedBox
import de.hbch.traewelling.ui.composables.RoutePolylineLayer
import de.hbch.traewelling.ui.composables.extractPositionsFromGeoJson
import de.hbch.traewelling.ui.composables.toBoundingBox
import de.hbch.traewelling.ui.composables.toInitialCameraPosition
import de.hbch.traewelling.ui.include.status.CheckInCard
import de.hbch.traewelling.ui.include.status.CheckInCardViewModel
import de.hbch.traewelling.ui.user.getDurationString
import de.hbch.traewelling.util.calculateAverageSpeedKmh
import de.hbch.traewelling.util.getFormattedDistance
import de.hbch.traewelling.util.parseLocalDateOrNull
import de.hbch.traewelling.util.performSegmentTickHaptic
import de.hbch.traewelling.util.performToggleHaptic
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.maplibre.compose.camera.CameraAnimation
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.map.MapState
import org.maplibre.compose.util.DpPadding
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

private const val MAX_TRANSFER_GAP_MINUTES = 240L
private const val MAX_TRANSFERS_PER_STATION = 2
private const val MAX_CHECKINS_FOR_TRANSFER_DIVIDERS = 12

private data class TransferHint(
    val stationName: String,
    val gapMinutes: Int
)

private data class DailyContentState(
    val date: LocalDate,
    val statistics: DailyStatistics?,
    val loadError: ApiError?,
    val isLoading: Boolean
)

data class DailyStatisticsTopBarState(
    val ownerKey: String,
    val dateText: String,
    val distanceText: String,
    val collapseProgressProvider: () -> Float,
    val onTapToScrollTop: () -> Unit
)

@Composable
fun DailyStatistics(
    date: LocalDate,
    loggedInUserViewModel: LoggedInUserViewModel,
    settingsViewModel: SettingsViewModel,
    statusSelectedAction: (Int) -> Unit,
    statusEditAction: (Status) -> Unit,
    modifier: Modifier = Modifier,
    ownerKey: String = "",
    onTopBarDailyStatisticsChange: (DailyStatisticsTopBarState?) -> Unit = { },
    onClearTopBarDailyStatistics: (String) -> Unit = { }
) {
    val viewModel: StatisticsViewModel = viewModel()
    val checkInCardViewModel: CheckInCardViewModel = viewModel()
    val displayTagsInCard by settingsViewModel.displayTagsInCard.observeAsState(true)
    val customTagsEnabled by settingsViewModel.customTagsEnabled.observeAsState(false)
    val tagDefaultValues by settingsViewModel.tagDefaultValues.observeAsState(TagDefaultValues())

    var localDate by rememberSaveable { mutableStateOf(date) }
    var lastNavigationDirection by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var statistics by remember { mutableStateOf<DailyStatistics?>(null) }
    var loadError by remember { mutableStateOf<ApiError?>(null) }
    var retryTrigger by remember { mutableIntStateOf(0) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var datePickerVisible by remember { mutableStateOf(false) }
    var lastKnownRefreshTrigger by remember { mutableIntStateOf(0) }

    val navigateToDate: (LocalDate) -> Unit = { targetDate ->
        if (targetDate != localDate) {
            lastNavigationDirection = if (targetDate.isAfter(localDate)) 1 else -1
            localDate = targetDate
        }
    }

    LaunchedEffect(localDate, retryTrigger) {
        val triggeredByRefresh = retryTrigger != lastKnownRefreshTrigger
        lastKnownRefreshTrigger = retryTrigger
        if (triggeredByRefresh && statistics != null) {
            isRefreshing = true
        } else {
            isLoading = true
            statistics = null
        }
        loadError = null

        when (
            val result = viewModel.getDailyStatistics(
                localDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
            )
        ) {
            is ApiResult.Success -> statistics = result.data
            else -> loadError = result.errorOrNull()
        }
        isLoading = false
        isRefreshing = false
    }

    val hasPolylines = (statistics?.featureCollection?.features?.size ?: 0) > 0
    LaunchedEffect(statistics, hasPolylines) {
        if (statistics != null && !hasPolylines && selectedTab == 1) {
            selectedTab = 0
        }
    }

    val datePickerState = rememberDatePickerState()
    LaunchedEffect(localDate, datePickerVisible) {
        if (datePickerVisible) {
            datePickerState.selectedDateMillis = localDate
                .atTime(12, 0)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }
    }

    if (datePickerVisible) {
        DatePickerDialog(
            onDismissRequest = { datePickerVisible = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerVisible = false
                        val millis = datePickerState.selectedDateMillis ?: Instant.now().toEpochMilli()
                        val selected = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                        navigateToDate(selected)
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
                    Text(text = stringResource(id = R.string.abort))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val motionScheme = MaterialTheme.motionScheme
    val contentState = DailyContentState(
        date = localDate,
        statistics = statistics,
        loadError = loadError,
        isLoading = isLoading
    )

    val showPinnedDateJumpBar = !(selectedTab == 0 && statistics != null && statistics?.statuses?.isNotEmpty() == true)

    LaunchedEffect(ownerKey, showPinnedDateJumpBar) {
        if (ownerKey.isNotBlank() && showPinnedDateJumpBar) {
            onClearTopBarDailyStatistics(ownerKey)
        }
    }

    DisposableEffect(ownerKey) {
        onDispose {
            if (ownerKey.isNotBlank()) {
                onClearTopBarDailyStatistics(ownerKey)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showPinnedDateJumpBar) {
            DateJumpBar(
                currentDate = localDate,
                prevDate = parseLocalDateOrNull(statistics?.prevDate),
                nextDate = parseLocalDateOrNull(statistics?.nextDate),
                onDatePickerClick = { datePickerVisible = true },
                onJumpToDate = navigateToDate
            )
        }

        PullToRefreshPushedBox(
            isRefreshing = isRefreshing,
            onRefresh = { retryTrigger++ },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            AnimatedContent(
                targetState = contentState,
                transitionSpec = {
                    val direction = if (lastNavigationDirection == 0) 0 else lastNavigationDirection
                    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()
                    val spatialSpec = motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
                    if (direction == 0 || targetState.date == initialState.date) {
                        fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec)
                    } else {
                        (slideInHorizontally(spatialSpec) { width -> direction * (width / 6) } + fadeIn(effectsSpec)) togetherWith
                            (slideOutHorizontally(spatialSpec) { width -> -direction * (width / 6) } + fadeOut(effectsSpec))
                    }
                },
                label = "DailyStatisticsContentTransition",
                modifier = Modifier.fillMaxSize()
            ) { state ->
                when {
                    state.isLoading && state.statistics == null -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            DataLoading()
                        }
                    }
                    state.loadError != null && state.statistics == null -> {
                        ApiErrorCard(
                            error = state.loadError,
                            modifier = Modifier.fillMaxWidth(),
                            onRetry = { retryTrigger++ }
                        )
                    }
                    state.statistics != null -> {
                        DailyStatisticsBody(
                            statistics = state.statistics,
                            date = state.date,
                            selectedTab = selectedTab,
                            onSelectedTabChange = { selectedTab = it },
                            loggedInUserViewModel = loggedInUserViewModel,
                            checkInCardViewModel = checkInCardViewModel,
                            displayTagsInCard = displayTagsInCard,
                            customTagsEnabled = customTagsEnabled,
                            tagDefaultValues = tagDefaultValues,
                            statusSelectedAction = statusSelectedAction,
                            statusEditAction = statusEditAction,
                            onDeleted = { retryTrigger++ },
                            onJumpToDate = navigateToDate,
                            onDatePickerClick = { datePickerVisible = true },
                            isCurrentContent = state.date == localDate,
                            ownerKey = ownerKey,
                            onTopBarDailyStatisticsChange = onTopBarDailyStatisticsChange,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DateJumpBar(
    currentDate: LocalDate,
    prevDate: LocalDate?,
    nextDate: LocalDate?,
    onDatePickerClick: () -> Unit,
    onJumpToDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val locale = LocalLocale.current.platformLocale
    val currentShort = remember(currentDate, locale) { formatCompactDate(currentDate, locale) }
    val currentSub = remember(currentDate, locale) { formatWeekdayYear(currentDate, locale) }
    val prevShort = remember(prevDate, currentDate, locale) {
        prevDate?.let { formatJumpDate(it, currentDate, locale) }
    }
    val nextShort = remember(nextDate, currentDate, locale) {
        nextDate?.let { formatJumpDate(it, currentDate, locale) }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalButton(
            onClick = {
                prevDate?.let {
                    view.performSegmentTickHaptic()
                    onJumpToDate(it)
                }
            },
            enabled = prevDate != null,
            shapes = ButtonShapes(
                shape = RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                pressedShape = RoundedCornerShape(12.dp)
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.height(52.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_previous),
                contentDescription = stringResource(id = R.string.daily_stats_previous_day),
                modifier = Modifier.size(18.dp)
            )
            if (prevShort != null) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = prevShort,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        Button(
            onClick = onDatePickerClick,
            shapes = ButtonShapes(
                shape = RoundedCornerShape(6.dp),
                pressedShape = RoundedCornerShape(14.dp)
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_calendar_checked),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = currentShort,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = currentSub,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        FilledTonalButton(
            onClick = {
                nextDate?.let {
                    view.performSegmentTickHaptic()
                    onJumpToDate(it)
                }
            },
            enabled = nextDate != null,
            shapes = ButtonShapes(
                shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 26.dp, bottomEnd = 26.dp),
                pressedShape = RoundedCornerShape(12.dp)
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.height(52.dp)
        ) {
            if (nextShort != null) {
                Text(
                    text = nextShort,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Spacer(Modifier.width(4.dp))
            }
            Icon(
                painter = painterResource(id = R.drawable.ic_next),
                contentDescription = stringResource(id = R.string.daily_stats_next_day),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DailyStatisticsBody(
    statistics: DailyStatistics,
    date: LocalDate,
    selectedTab: Int,
    onSelectedTabChange: (Int) -> Unit,
    loggedInUserViewModel: LoggedInUserViewModel,
    checkInCardViewModel: CheckInCardViewModel,
    displayTagsInCard: Boolean,
    customTagsEnabled: Boolean,
    tagDefaultValues: TagDefaultValues,
    statusSelectedAction: (Int) -> Unit,
    statusEditAction: (Status) -> Unit,
    onDeleted: () -> Unit,
    onJumpToDate: (LocalDate) -> Unit,
    onDatePickerClick: () -> Unit,
    isCurrentContent: Boolean,
    ownerKey: String,
    onTopBarDailyStatisticsChange: (DailyStatisticsTopBarState?) -> Unit,
    modifier: Modifier = Modifier
) {
    val orderedStatuses = remember(statistics.statuses) {
        statistics.statuses.sortedBy {
            it.journey.origin.departureReal ?: it.journey.origin.departurePlanned
        }
    }
    val transferHints = remember(orderedStatuses) {
        computeTransferHints(orderedStatuses)
    }
    val hasPolylines = (statistics.featureCollection?.features?.size ?: 0) > 0
    val isPreview = LocalInspectionMode.current
    val animatedKeys = remember(date) { mutableSetOf<String>() }

    if (orderedStatuses.isEmpty()) {
        DailyStatisticsEmptyState(
            prevDate = parseLocalDateOrNull(statistics.prevDate),
            nextDate = parseLocalDateOrNull(statistics.nextDate),
            currentDate = date,
            onJumpToDate = onJumpToDate,
            modifier = modifier
        )
        return
    }

    if (selectedTab == 0) {
        val listState = rememberLazyListState()
        val coroutineScope = rememberCoroutineScope()
        val density = LocalDensity.current
        val locale = LocalLocale.current.platformLocale
        val today = remember { LocalDate.now() }
        val dateText = remember(date, today, locale) { formatJumpDate(date, today, locale) }
        val distanceText = getFormattedDistance(distance = statistics.distance)
        val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        val defaultDateBarHeightPx = with(density) { 52.dp.roundToPx() }
        val defaultHeroHeightPx = with(density) { 176.dp.roundToPx() }
        val headerGapPx = with(density) { 12.dp.roundToPx() }
        var measuredDateBarHeightPx by remember { mutableIntStateOf(0) }
        var measuredHeroHeightPx by remember { mutableIntStateOf(0) }

        val headerCollapseProgress by remember(
            listState,
            defaultDateBarHeightPx,
            defaultHeroHeightPx,
            headerGapPx
        ) {
            derivedStateOf {
                val dateHeight = (if (measuredDateBarHeightPx > 0) measuredDateBarHeightPx else defaultDateBarHeightPx)
                    .coerceAtLeast(1)
                val heroHeight = (if (measuredHeroHeightPx > 0) measuredHeroHeightPx else defaultHeroHeightPx)
                    .coerceAtLeast(1)
                val totalCollapseRangePx = (dateHeight + headerGapPx + (heroHeight * 0.45f)).coerceAtLeast(1f)

                val visibleItems = listState.layoutInfo.visibleItemsInfo
                val dateItem = visibleItems.firstOrNull { it.key == "header_date_jump_bar" }
                val heroItem = visibleItems.firstOrNull { it.key == "header_summary_hero" }

                val scrolledPx = when {
                    heroItem != null -> (dateHeight + headerGapPx - heroItem.offset).coerceAtLeast(0).toFloat()
                    dateItem != null -> (-dateItem.offset).coerceAtLeast(0).toFloat()
                    listState.layoutInfo.totalItemsCount > 0 && listState.firstVisibleItemIndex > 0 -> totalCollapseRangePx
                    else -> 0f
                }
                (scrolledPx / totalCollapseRangePx).coerceIn(0f, 1f)
            }
        }

        LaunchedEffect(ownerKey, isCurrentContent, dateText, distanceText, listState) {
            if (ownerKey.isNotBlank() && isCurrentContent) {
                onTopBarDailyStatisticsChange(
                    DailyStatisticsTopBarState(
                        ownerKey = ownerKey,
                        dateText = dateText,
                        distanceText = distanceText,
                        collapseProgressProvider = { headerCollapseProgress },
                        onTapToScrollTop = {
                            coroutineScope.launch {
                                listState.animateScrollToItem(0)
                            }
                        }
                    )
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp + navigationBarsBottom)
        ) {
            item(key = "header_date_jump_bar") {
                DateJumpBar(
                    currentDate = date,
                    prevDate = parseLocalDateOrNull(statistics.prevDate),
                    nextDate = parseLocalDateOrNull(statistics.nextDate),
                    onDatePickerClick = onDatePickerClick,
                    onJumpToDate = onJumpToDate,
                    modifier = Modifier
                        .padding(bottom = 2.dp)
                        .onGloballyPositioned { coords ->
                            measuredDateBarHeightPx = coords.size.height
                        }
                )
            }
            item(key = "header_summary_hero") {
                DailySummaryBento(
                    statistics = statistics,
                    statuses = orderedStatuses,
                    modifier = Modifier
                        .padding(bottom = 2.dp)
                        .onGloballyPositioned { coords ->
                            measuredHeroHeightPx = coords.size.height
                        }
                )
            }
            item(key = "header_view_mode_switch") {
                ViewModeSwitch(
                    selectedTab = selectedTab,
                    checkInCount = orderedStatuses.size,
                    mapEnabled = hasPolylines,
                    onSelectedTabChange = onSelectedTabChange,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            itemsIndexed(
                items = orderedStatuses,
                key = { _, status -> status.id }
            ) { index, checkIn ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (index > 0) {
                        transferHints[index]?.let { hint ->
                            TransferHintChip(
                                stationName = hint.stationName,
                                gapMinutes = hint.gapMinutes
                            )
                        }
                    }
                    ExpressiveItemEntrance(
                        itemKey = "$date-${checkIn.id}",
                        index = index,
                        shouldStagger = index < 8,
                        animatedKeys = animatedKeys,
                        isPreview = isPreview
                    ) {
                        CheckInCard(
                            checkInCardViewModel = checkInCardViewModel,
                            status = checkIn,
                            joinConnection = { },
                            loggedInUserViewModel = loggedInUserViewModel,
                            displayTagsInCard = displayTagsInCard,
                            customTagsEnabled = customTagsEnabled,
                            tagDefaultValues = tagDefaultValues,
                            statusSelected = statusSelectedAction,
                            handleEditClicked = statusEditAction,
                            onDeleted = { onDeleted() }
                        )
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompactMapSummaryCard(
                statistics = statistics,
                statuses = orderedStatuses
            )

            ViewModeSwitch(
                selectedTab = selectedTab,
                checkInCount = orderedStatuses.size,
                mapEnabled = hasPolylines,
                onSelectedTabChange = onSelectedTabChange
            )

            DailyStatisticsMapTab(
                statistics = statistics,
                orderedStatuses = orderedStatuses,
                date = date,
                username = loggedInUserViewModel.loggedInUser.value?.username,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
internal fun DailySummaryBento(
    statistics: DailyStatistics,
    statuses: List<Status>,
    modifier: Modifier = Modifier,
    compactForExport: Boolean = false
) {
    val avgSpeedKmh = calculateAverageSpeedKmh(statistics.distance, statistics.duration)
    val outerRadius = if (compactForExport) 20.dp else 24.dp
    val heroPaddingH = if (compactForExport) 16.dp else 18.dp
    val heroPaddingV = if (compactForExport) 12.dp else 14.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(
                topStart = outerRadius,
                topEnd = outerRadius,
                bottomStart = 8.dp,
                bottomEnd = 8.dp
            ),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Column(
                modifier = Modifier.padding(horizontal = heroPaddingH, vertical = heroPaddingV),
                verticalArrangement = Arrangement.spacedBy(if (compactForExport) 8.dp else 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = stringResource(id = R.string.daily_stats_distance),
                            style = if (compactForExport) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            maxLines = 1
                        )
                        Text(
                            text = getFormattedDistance(distance = statistics.distance),
                            style = if (compactForExport) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                    if (avgSpeedKmh != null) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = if (compactForExport) 10.dp else 12.dp,
                                    vertical = if (compactForExport) 6.dp else 7.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_speed),
                                    contentDescription = stringResource(id = R.string.stat_average_speed),
                                    modifier = Modifier.size(if (compactForExport) 14.dp else 16.dp)
                                )
                                Text(
                                    text = stringResource(
                                        id = R.string.daily_stats_avg_speed_badge,
                                        avgSpeedKmh
                                    ),
                                    style = if (compactForExport) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                LineColorProportionBar(
                    statuses = statuses,
                    heightDp = if (compactForExport) 7 else 8
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KpiTile(
                icon = R.drawable.ic_train,
                value = statistics.count.toString(),
                label = stringResource(id = R.string.daily_stats_journeys),
                compact = compactForExport,
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = outerRadius, bottomEnd = 8.dp),
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                icon = R.drawable.ic_travel_time,
                value = getDurationString(duration = statistics.duration),
                label = stringResource(id = R.string.daily_stats_travel_time),
                compact = compactForExport,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1.3f)
            )
            KpiTile(
                icon = R.drawable.ic_score,
                value = statistics.points.toString(),
                label = stringResource(id = R.string.daily_stats_points),
                compact = compactForExport,
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 8.dp, bottomEnd = outerRadius),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CompactMapSummaryCard(
    statistics: DailyStatistics,
    statuses: List<Status>,
    modifier: Modifier = Modifier
) {
    val avgSpeedKmh = calculateAverageSpeedKmh(statistics.distance, statistics.duration)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = getFormattedDistance(distance = statistics.distance),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    if (avgSpeedKmh != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_speed),
                                    contentDescription = stringResource(id = R.string.stat_average_speed),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(
                                        id = R.string.daily_stats_avg_speed_badge,
                                        avgSpeedKmh
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "${getDurationString(statistics.duration)} · ${
                        stringResource(id = R.string.daily_stats_points_short, statistics.points)
                    }",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            LineColorProportionBar(statuses = statuses, heightDp = 6)
        }
    }
}

@Composable
private fun LineColorProportionBar(
    statuses: List<Status>,
    heightDp: Int,
    modifier: Modifier = Modifier
) {
    val fallback = MaterialTheme.colorScheme.primary
    if (statuses.isEmpty()) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(CircleShape),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        statuses.forEach { status ->
            val segmentColor = parseHexColorOrFallback(status.journey.lineColor, fallback)
            Box(
                modifier = Modifier
                    .weight(status.journey.distance.toFloat().coerceAtLeast(1f))
                    .fillMaxHeight()
                    .background(segmentColor)
            )
        }
    }
}

@Composable
private fun KpiTile(
    icon: Int,
    value: String,
    label: String,
    shape: RoundedCornerShape,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 8.dp else 10.dp
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)
            ) {
                Icon(
                    painter = painterResource(id = icon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (compact) 13.dp else 15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ViewModeSwitch(
    selectedTab: Int,
    checkInCount: Int,
    mapEnabled: Boolean,
    onSelectedTabChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        ToggleButton(
            checked = selectedTab == 0,
            onCheckedChange = {
                if (selectedTab != 0) {
                    view.performSegmentTickHaptic()
                    onSelectedTabChange(0)
                }
            },
            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
            modifier = Modifier
                .weight(1f)
                .semantics { role = Role.RadioButton }
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_route),
                contentDescription = null,
                modifier = Modifier.size(ToggleButtonDefaults.IconSize)
            )
            Spacer(Modifier.width(ToggleButtonDefaults.IconSpacing))
            Text(
                text = "${stringResource(id = R.string.check_ins)} ($checkInCount)",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        ToggleButton(
            checked = selectedTab == 1,
            enabled = mapEnabled,
            onCheckedChange = {
                if (selectedTab != 1 && mapEnabled) {
                    view.performSegmentTickHaptic()
                    onSelectedTabChange(1)
                }
            },
            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
            modifier = Modifier
                .weight(1f)
                .semantics { role = Role.RadioButton }
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_map),
                contentDescription = null,
                modifier = Modifier.size(ToggleButtonDefaults.IconSize)
            )
            Spacer(Modifier.width(ToggleButtonDefaults.IconSpacing))
            Text(
                text = stringResource(id = R.string.map_view),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TransferHintChip(
    stationName: String,
    gapMinutes: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        )
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_hourglass),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = stringResource(
                        id = R.string.daily_stats_transfer_at,
                        getDurationString(duration = gapMinutes),
                        stationName
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        )
    }
}

@Composable
private fun DailyStatisticsMapTab(
    statistics: DailyStatistics,
    orderedStatuses: List<Status>,
    date: LocalDate,
    username: String?,
    modifier: Modifier = Modifier
) {
    var map by remember { mutableStateOf<MapState?>(null) }
    var ormEnabled by rememberSaveable { mutableStateOf(true) }
    var exportDialogVisible by remember { mutableStateOf(false) }

    val coords = remember(statistics.featureCollection) {
        val gson = Gson()
        extractPositionsFromGeoJson(gson.toJsonTree(statistics.featureCollection))
    }
    val styledGeoJson = remember(statistics.featureCollection, orderedStatuses) {
        buildStyledDailyGeoJson(statistics.featureCollection, orderedStatuses, PolylineColor)
    }
    val legendItems = remember(orderedStatuses) {
        buildLegendLineItems(orderedStatuses, PolylineColor)
    }

    val coroutineScope = rememberCoroutineScope()
    val view = LocalView.current
    val boundingBox = remember(coords) { coords.toBoundingBox() }

    LaunchedEffect(boundingBox, map) {
        val m = map ?: return@LaunchedEffect
        boundingBox?.let { bbox ->
            snapshotFlow { m.viewport }.first { viewport -> viewport != null }
            m.animateCameraToBounds(
                boundingBox = bbox,
                fit = CameraFit(fitPadding = DpPadding(48.dp, 64.dp, 48.dp, 92.dp)),
                animation = CameraAnimation.Ease { duration = 180.milliseconds }
            )
        }
    }

    val initialCameraPosition = remember(coords) {
        coords.toInitialCameraPosition() ?: CameraPosition()
    }

    if (exportDialogVisible) {
        DailyStatsMapExportDialog(
            statistics = statistics,
            orderedStatuses = orderedStatuses,
            date = date,
            coords = coords,
            styledGeoJson = styledGeoJson,
            initialOrmEnabled = ormEnabled,
            username = username,
            onDismissRequest = { exportDialogVisible = false }
        )
    }

    val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Surface(
        modifier = modifier.padding(bottom = 12.dp + navigationBarsBottom),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            OpenRailwayMapView(
                modifier = Modifier.fillMaxSize(),
                initialCameraPosition = initialCameraPosition,
                ormEnabled = ormEnabled,
                onOrmEnabledChange = { ormEnabled = it },
                showOrmToggle = false,
                overlayPadding = PaddingValues(top = 56.dp, bottom = 78.dp, start = 8.dp, end = 8.dp),
                onMapReady = { map = it }
            ) {
                RoutePolylineLayer(geoJson = styledGeoJson)
            }

            if (legendItems.isNotEmpty()) {
                val visibleItems = legendItems.take(5)
                val remaining = (legendItems.size - visibleItems.size).coerceAtLeast(0)
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        visibleItems.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(item.color)
                                )
                                Text(
                                    text = item.line,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                        if (remaining > 0) {
                            Text(
                                text = "+$remaining",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalFloatingToolbar(
                expanded = true,
                colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                floatingActionButton = {
                    FloatingToolbarDefaults.VibrantFloatingActionButton(
                        onClick = { exportDialogVisible = true }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_share),
                            contentDescription = stringResource(id = R.string.daily_stats_map_export)
                        )
                    }
                }
            ) {
                FilledIconToggleButton(
                    checked = ormEnabled,
                    onCheckedChange = { next ->
                        view.performToggleHaptic(next)
                        ormEnabled = next
                    },
                    colors = IconButtonDefaults.filledIconToggleButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_train),
                        contentDescription = stringResource(id = R.string.daily_stats_export_orm)
                    )
                }
                IconButton(
                    enabled = map != null && boundingBox != null,
                    shapes = IconButtonDefaults.shapes(),
                    onClick = {
                        val m = map ?: return@IconButton
                        val bbox = boundingBox ?: return@IconButton
                        coroutineScope.launch {
                            m.animateCameraToBounds(
                                boundingBox = bbox,
                                fit = CameraFit(fitPadding = DpPadding(48.dp, 64.dp, 48.dp, 92.dp)),
                                animation = CameraAnimation.Ease { duration = 260.milliseconds }
                            )
                        }
                    }
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_fullscreen),
                        contentDescription = stringResource(id = R.string.locate)
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyStatisticsEmptyState(
    prevDate: LocalDate?,
    nextDate: LocalDate?,
    currentDate: LocalDate,
    onJumpToDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalLocale.current.platformLocale
    val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = navigationBarsBottom),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_train),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(id = R.string.daily_stats_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(id = R.string.daily_stats_empty_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (prevDate != null || nextDate != null) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (prevDate != null) {
                            FilledTonalButton(
                                onClick = { onJumpToDate(prevDate) },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_previous),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = formatJumpDate(prevDate, currentDate, locale),
                                    maxLines = 1
                                )
                            }
                        }
                        if (nextDate != null) {
                            Button(
                                onClick = { onJumpToDate(nextDate) },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = formatJumpDate(nextDate, currentDate, locale),
                                    maxLines = 1
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_next),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun computeTransferHints(statuses: List<Status>): Map<Int, TransferHint> {
    if (statuses.size !in 2..MAX_CHECKINS_FOR_TRANSFER_DIVIDERS) {
        return emptyMap()
    }

    val candidates = mutableMapOf<Int, Pair<String, TransferHint>>()
    val stationCounts = mutableMapOf<String, Int>()

    for (i in 1 until statuses.size) {
        val prev = statuses[i - 1]
        val next = statuses[i]

        val prevStation = prev.journey.destination.station
        val nextStation = next.journey.origin.station
        val sameStation = (prevStation.id > 0 && prevStation.id == nextStation.id) ||
            prevStation.name.trim().equals(nextStation.name.trim(), ignoreCase = true)
        if (!sameStation) continue

        val arrival = prev.journey.arrivalManual
            ?: prev.journey.destination.arrivalReal
            ?: prev.journey.destination.arrivalPlanned
        val departure = next.journey.departureManual
            ?: next.journey.origin.departureReal
            ?: next.journey.origin.departurePlanned

        val gapMinutes = Duration.between(arrival, departure).toMinutes()
        if (gapMinutes !in 0L..MAX_TRANSFER_GAP_MINUTES) continue

        val stationKey = if (prevStation.id > 0) "id:${prevStation.id}" else "name:${prevStation.name.trim().lowercase()}"
        stationCounts[stationKey] = (stationCounts[stationKey] ?: 0) + 1
        candidates[i] = stationKey to TransferHint(
            stationName = nextStation.name,
            gapMinutes = gapMinutes.toInt()
        )
    }

    return candidates
        .filter { [_, pair] -> (stationCounts[pair.first] ?: 0) <= MAX_TRANSFERS_PER_STATION }
        .mapValues { [_, pair] -> pair.second }
}

private fun formatCompactDate(date: LocalDate, locale: Locale): String {
    val pattern = DateFormat.getBestDateTimePattern(locale, "dMMM")
    return date.format(DateTimeFormatter.ofPattern(pattern, locale))
}

private fun formatJumpDate(target: LocalDate, reference: LocalDate, locale: Locale): String {
    val skeleton = if (target.year != reference.year) "dMMMyy" else "dMMM"
    val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
    return target.format(DateTimeFormatter.ofPattern(pattern, locale))
}

private fun formatWeekdayYear(date: LocalDate, locale: Locale): String {
    val formatter = DateTimeFormatter.ofPattern("EEEE · yyyy", locale)
    return date.format(formatter)
}

@Preview(name = "DateJumpBar Light")
@Composable
private fun DateJumpBarPreview() {
    MainTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            DateJumpBar(
                currentDate = LocalDate.of(2026, 12, 23),
                prevDate = LocalDate.of(2026, 12, 19),
                nextDate = null,
                onDatePickerClick = {},
                onJumpToDate = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(name = "Empty State Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EmptyStateDarkPreview() {
    MainTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            DailyStatisticsEmptyState(
                prevDate = LocalDate.of(2026, 12, 19),
                nextDate = LocalDate.of(2026, 12, 23),
                currentDate = LocalDate.of(2026, 12, 21),
                onJumpToDate = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(name = "Daily Summary Bento")
@Composable
private fun DailySummaryBentoPreview() {
    MainTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            DailySummaryBento(
                statistics = DailyStatistics(
                    statuses = emptyList(),
                    distance = 292900,
                    duration = 182,
                    points = 96,
                    featureCollection = null,
                    prevDate = "2026-12-19",
                    nextDate = null
                ),
                statuses = emptyList(),
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
