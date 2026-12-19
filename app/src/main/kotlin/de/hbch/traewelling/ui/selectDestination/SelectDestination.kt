package de.hbch.traewelling.ui.selectDestination

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import de.hbch.traewelling.R
import de.hbch.traewelling.api.ApiError
import de.hbch.traewelling.api.ApiErrorType
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.station.Station
import de.hbch.traewelling.api.models.trip.MotisTravelType
import de.hbch.traewelling.api.models.trip.ProductType
import de.hbch.traewelling.api.models.trip.Stopover
import de.hbch.traewelling.api.models.trip.Trip
import de.hbch.traewelling.shared.CheckInViewModel
import de.hbch.traewelling.theme.AppTypography
import de.hbch.traewelling.theme.LineIconStyle
import de.hbch.traewelling.theme.LocalFont
import de.hbch.traewelling.theme.MainTheme
import de.hbch.traewelling.theme.TraewelldroidDark
import de.hbch.traewelling.ui.composables.ApiErrorCard
import de.hbch.traewelling.ui.composables.DataLoading
import de.hbch.traewelling.ui.composables.LineIcon
import de.hbch.traewelling.ui.composables.LineIconView
import de.hbch.traewelling.ui.searchConnection.Platform
import de.hbch.traewelling.util.colorFromHex
import de.hbch.traewelling.util.getLocalTimeString
import de.hbch.traewelling.util.getTravelTypeIcon
import de.hbch.traewelling.util.getTravelTypeString
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.time.Duration.Companion.milliseconds

data class DestinationTopBarState(
    val ownerKey: String,
    val lineName: String,
    val lineColor: String?,
    val destinationName: String,
    val collapseProgressProvider: () -> Float,
    val onTapToScrollTop: () -> Unit
)

@Composable
fun SelectDestination(
    checkInViewModel: CheckInViewModel,
    modifier: Modifier = Modifier,
    editMode: Boolean = false,
    ownerKey: String = "",
    onStationSelected: (Stopover) -> Unit = { },
    onTopBarDestinationChange: (DestinationTopBarState?) -> Unit = { },
    onClearTopBarDestination: (String) -> Unit = { }
) {
    val selectDestinationViewModel: SelectDestinationViewModel = viewModel()
    var trip by remember { mutableStateOf<Trip?>(null) }
    var originIndex by rememberSaveable { mutableIntStateOf(-1) }
    var showEarlierStops by rememberSaveable { mutableStateOf(false) }
    var isSelectingOrigin by rememberSaveable { mutableStateOf(false) }
    var dataLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<ApiError?>(null) }
    var retryTrigger by remember { mutableIntStateOf(0) }

    BackHandler(enabled = isSelectingOrigin) {
        isSelectingOrigin = false
    }

    LaunchedEffect(checkInViewModel.tripId, checkInViewModel.lineName, retryTrigger) {
        if (trip == null) {
            dataLoading = true
            loadError = null
            when (val result = selectDestinationViewModel.getTrip(
                checkInViewModel.tripId,
                checkInViewModel.lineName
            )) {
                is ApiResult.Success -> {
                    dataLoading = false
                    val tripData = result.data
                    val matchedIndex = tripData.stopovers.indexOfFirst {
                        it.station.id == checkInViewModel.originId &&
                            checkInViewModel.departureTime != null &&
                            it.departurePlanned.isEqual(checkInViewModel.departureTime)
                    }.takeIf { it >= 0 }
                        ?: tripData.stopovers.indexOfFirst {
                            it.station.id == checkInViewModel.originId
                        }.takeIf { it >= 0 }
                        ?: 0

                    originIndex = matchedIndex
                    trip = tripData
                }
                else -> {
                    dataLoading = false
                    loadError = result.errorOrNull()
                }
            }
        }
    }

    SelectDestinationContent(
        modifier = modifier,
        trip = trip,
        originIndex = originIndex.coerceAtLeast(0),
        showEarlierStops = showEarlierStops,
        isSelectingOrigin = isSelectingOrigin,
        allowOriginEdit = !editMode,
        isLoading = dataLoading,
        loadError = loadError,
        ownerKey = ownerKey,
        onRetry = {
            trip = null
            retryTrigger++
        },
        onToggleEarlierStops = { showEarlierStops = !showEarlierStops },
        onEnterOriginSelection = {
            showEarlierStops = false
            isSelectingOrigin = true
        },
        onExitOriginSelection = {
            isSelectingOrigin = false
        },
        onOriginSelected = { newIndex, stopover ->
            checkInViewModel.origin = stopover.station.name
            checkInViewModel.originId = stopover.station.id
            checkInViewModel.originEvaIdentifier = stopover.station.evaIdentifier
            checkInViewModel.departureTime = stopover.departurePlanned
            originIndex = newIndex
            showEarlierStops = false
            isSelectingOrigin = false
        },
        onDestinationSelected = { tripStation ->
            checkInViewModel.arrivalTime = tripStation.arrivalPlanned
            checkInViewModel.destination = tripStation.station.name
            checkInViewModel.destinationId = tripStation.station.id
            onStationSelected(tripStation)
        },
        onTopBarDestinationChange = onTopBarDestinationChange,
        onClearTopBarDestination = onClearTopBarDestination
    )
}

private data class KeyedStopover(
    val key: String,
    val originalIndex: Int,
    val stop: Stopover
)

private sealed interface StopBadge {
    data class Boarding(val label: String, val trailingIconRes: Int?) : StopBadge
    data class StationCode(val code: String) : StopBadge
}

private data class StopMetaState(
    val text: String,
    val italic: Boolean
)

@Composable
fun SelectDestinationContent(
    trip: Trip?,
    originIndex: Int,
    showEarlierStops: Boolean,
    allowOriginEdit: Boolean,
    isLoading: Boolean,
    loadError: ApiError?,
    onRetry: () -> Unit,
    onToggleEarlierStops: () -> Unit,
    onOriginSelected: (Int, Stopover) -> Unit,
    onDestinationSelected: (Stopover) -> Unit,
    modifier: Modifier = Modifier,
    ownerKey: String = "",
    isSelectingOrigin: Boolean = false,
    onEnterOriginSelection: () -> Unit = { },
    onExitOriginSelection: () -> Unit = { },
    onTopBarDestinationChange: (DestinationTopBarState?) -> Unit = { },
    onClearTopBarDestination: (String) -> Unit = { }
) {
    val isPreview = LocalInspectionMode.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val motionScheme = MaterialTheme.motionScheme
    val placementSpec = motionScheme.defaultSpatialSpec<IntOffset>()
    val fadeInSpec = motionScheme.defaultEffectsSpec<Float>()
    val fadeOutSpec = motionScheme.fastEffectsSpec<Float>()
    val colorSpec = motionScheme.defaultEffectsSpec<Color>()
    val sizeSpatialSpec = motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntSize>()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val defaultHeaderHeightPx = with(density) { 88.dp.roundToPx() }
    var measuredHeaderHeightPx by remember { mutableIntStateOf(0) }

    val headerCollapseProgress by remember(listState, defaultHeaderHeightPx) {
        derivedStateOf {
            val headerItem = listState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.key == "header" }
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

    LaunchedEffect(ownerKey, trip) {
        if (trip != null) {
            onTopBarDestinationChange(
                DestinationTopBarState(
                    ownerKey = ownerKey,
                    lineName = trip.lineName,
                    lineColor = trip.lineColor,
                    destinationName = trip.destination.name,
                    collapseProgressProvider = { headerCollapseProgress },
                    onTapToScrollTop = {
                        coroutineScope.launch {
                            listState.animateScrollToItem(0)
                        }
                    }
                )
            )
        } else {
            onClearTopBarDestination(ownerKey)
        }
    }

    DisposableEffect(ownerKey) {
        onDispose {
            onClearTopBarDestination(ownerKey)
        }
    }

    val allStops = trip?.stopovers.orEmpty()
    val safeOriginIndex = originIndex.coerceIn(0, (allStops.lastIndex - 1).coerceAtLeast(0))
    val originStop = allStops.getOrNull(safeOriginIndex)
    val earlierCount = if (allowOriginEdit) safeOriginIndex else 0
    val destinationCount = if (allStops.isNotEmpty() && safeOriginIndex < allStops.lastIndex) {
        allStops.lastIndex - safeOriginIndex
    } else {
        0
    }
    val activeOriginSelection = allowOriginEdit && isSelectingOrigin && allStops.size > 1

    val keyedStops = remember(allStops) {
        if (allStops.isEmpty()) {
            emptyList()
        } else {
            val counts = HashMap<String, Int>(allStops.size)
            allStops.mapIndexed { index, stop ->
                val baseKey = "stop_${stop.station.id}_${stop.departurePlanned}_${stop.arrivalPlanned}"
                val count = counts.getOrDefault(baseKey, 0)
                counts[baseKey] = count + 1
                val uniqueKey = if (count == 0) baseKey else "${baseKey}_$count"
                KeyedStopover(key = uniqueKey, originalIndex = index, stop = stop)
            }
        }
    }

    val hasStops = !isLoading && loadError == null && keyedStops.isNotEmpty()
    val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val navigationBarsBottomPx = with(density) { navigationBarsBottom.toPx() }
    val scrollBottomMarginPx = with(density) { (24.dp + navigationBarsBottom).toPx() }
    val currentNavigationBarsBottomPx by rememberUpdatedState(navigationBarsBottomPx)
    val currentScrollBottomMarginPx by rememberUpdatedState(scrollBottomMarginPx)
    val scrollSpec = remember { tween<Float>(durationMillis = 260, easing = FastOutSlowInEasing) }
    val estimatedStopHeightPx = with(density) { 78.dp.toPx() }
    val currentShowEarlierStops by rememberUpdatedState(showEarlierStops)
    val currentOriginIndex by rememberUpdatedState(safeOriginIndex)
    val currentAllStopsSize by rememberUpdatedState(allStops.size)
    val currentKeyedStops by rememberUpdatedState(keyedStops)
    val currentEarlierCount by rememberUpdatedState(earlierCount)
    val currentHasStops by rememberUpdatedState(hasStops)
    val currentActiveOriginSelection by rememberUpdatedState(activeOriginSelection)
    var expandScrollRequestId by remember { mutableIntStateOf(0) }

    LaunchedEffect(expandScrollRequestId, showEarlierStops) {
        if (
            expandScrollRequestId == 0 ||
            !showEarlierStops ||
            isPreview ||
            !currentHasStops ||
            currentActiveOriginSelection ||
            currentEarlierCount <= 0
        ) {
            return@LaunchedEffect
        }

        val targetOriginIndex = currentOriginIndex
        val originKey = currentKeyedStops.getOrNull(targetOriginIndex)?.key ?: return@LaunchedEffect
        val originItemIndex = 2 + targetOriginIndex
        val expectedItemCount = 2 + currentAllStopsSize

        // Wait until LazyColumn has actually measured the expanded list with the origin at its new index
        val layoutInfo = snapshotFlow { listState.layoutInfo }
            .first { info ->
                if (info.totalItemsCount < expectedItemCount) return@first false
                if (info.viewportEndOffset - info.viewportStartOffset <= 0) return@first false
                val visible = info.visibleItemsInfo.firstOrNull { it.key == originKey }
                visible == null || visible.index == originItemIndex
            }

        val viewportStart = layoutInfo.viewportStartOffset
        val viewportEnd = layoutInfo.viewportEndOffset
        val navBottomPx = currentNavigationBarsBottomPx
        val bottomMarginPx = currentScrollBottomMarginPx
        val safeViewportEnd = viewportEnd - navBottomPx
        val viewportHeight = (safeViewportEnd - viewportStart).coerceAtLeast(1f)
        val visibleOrigin = layoutInfo.visibleItemsInfo.firstOrNull { it.key == originKey }

        if (visibleOrigin != null) {
            val originBottom = visibleOrigin.offset + visibleOrigin.size
            if (originBottom > safeViewportEnd) {
                val delta = (originBottom - viewportEnd + bottomMarginPx).coerceAtLeast(0f)
                listState.animateScrollBy(delta, scrollSpec)
            }
        } else {
            val firstVisibleIndex = layoutInfo.visibleItemsInfo.firstOrNull()?.index ?: 0
            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            if (originItemIndex > lastVisibleIndex) {
                val stopHeights = layoutInfo.visibleItemsInfo
                    .filter { it.index >= 2 && it.size > 0 }
                    .map { it.size }
                val avgStopHeight = if (stopHeights.isNotEmpty()) {
                    stopHeights.average().toFloat()
                } else {
                    estimatedStopHeightPx
                }
                val visibleStopsFit = ((viewportHeight - with(density) { 24.dp.toPx() }) / avgStopHeight.coerceAtLeast(1f))
                    .toInt()
                    .coerceAtLeast(2)
                val targetTopIndex = (originItemIndex - (visibleStopsFit - 1)).coerceAtLeast(1)
                listState.animateScrollToItem(targetTopIndex)

                // Fine-adjust if multi-line station rows kept the origin clipped below the safe viewport
                withFrameNanos { }
                val updatedInfo = listState.layoutInfo
                val updatedNavBottomPx = currentNavigationBarsBottomPx
                val updatedBottomMarginPx = currentScrollBottomMarginPx
                val updatedSafeEnd = updatedInfo.viewportEndOffset - updatedNavBottomPx
                val updatedOrigin = updatedInfo.visibleItemsInfo.firstOrNull { it.key == originKey }
                if (updatedOrigin != null) {
                    val originBottom = updatedOrigin.offset + updatedOrigin.size
                    if (originBottom > updatedSafeEnd) {
                        val delta = (originBottom - updatedInfo.viewportEndOffset + updatedBottomMarginPx)
                            .coerceAtLeast(0f)
                        listState.animateScrollBy(delta, scrollSpec)
                    }
                } else if (originItemIndex > (updatedInfo.visibleItemsInfo.lastOrNull()?.index ?: -1)) {
                    listState.animateScrollToItem(originItemIndex)
                }
            } else if (originItemIndex < firstVisibleIndex) {
                listState.animateScrollToItem(originItemIndex)
            }
        }
    }

    val entranceKey = trip?.id
    val animatedKeys = remember(entranceKey) { mutableSetOf<String>() }
    var initialEntranceActive by remember(entranceKey) { mutableStateOf(true) }

    LaunchedEffect(entranceKey, hasStops) {
        if (hasStops && initialEntranceActive) {
            delay(600.milliseconds)
            initialEntranceActive = false
        }
    }

    LaunchedEffect(entranceKey, listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            initialEntranceActive = false
        }
    }

    val lineAccentColor = remember(trip?.lineColor, MaterialTheme.colorScheme.primary) {
        val raw = trip?.lineColor?.trim()
        if (!raw.isNullOrEmpty()) {
            colorFromHex(if (raw.startsWith("#")) raw else "#$raw")
        } else {
            null
        }
    } ?: MaterialTheme.colorScheme.primary

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp + navigationBarsBottom),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (loadError != null) {
            item(key = "error") {
                ApiErrorCard(
                    error = loadError,
                    generalMessage = if (loadError.type == ApiErrorType.SERVER_ERROR) {
                        stringResource(R.string.timetable_api_error)
                    } else {
                        null
                    },
                    onRetry = onRetry,
                    modifier = Modifier.animateItem(
                        fadeInSpec = fadeInSpec,
                        placementSpec = placementSpec,
                        fadeOutSpec = fadeOutSpec
                    )
                )
            }
        } else if (isLoading || trip == null) {
            item(key = "loading") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(
                            fadeInSpec = fadeInSpec,
                            placementSpec = placementSpec,
                            fadeOutSpec = fadeOutSpec
                        )
                ) {
                    DataLoading()
                }
            }
        } else {
            val canTapOriginToEdit = allowOriginEdit && allStops.size > 2
            val showAllStops = activeOriginSelection || (showEarlierStops && earlierCount > 0)
            val displayedStops = if (showAllStops) {
                keyedStops
            } else {
                keyedStops.drop(safeOriginIndex)
            }

            // Canvas header matching SearchConnection
            item(key = "header") {
                DestinationHeader(
                    trip = trip,
                    originStop = originStop,
                    destinationCount = destinationCount,
                    showEarlierStops = showEarlierStops && earlierCount > 0,
                    isSelectingOrigin = activeOriginSelection,
                    isPreview = isPreview,
                    modifier = Modifier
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
                        }
                        .animateItem(
                            fadeInSpec = fadeInSpec,
                            placementSpec = placementSpec,
                            fadeOutSpec = fadeOutSpec
                        )
                )
            }

            // Unified action bar for smooth cross-fade between earlier-stops chip and origin-mode controls
            if (activeOriginSelection || earlierCount > 0) {
                item(key = "action_bar") {
                    AnimatedContent(
                        targetState = activeOriginSelection,
                        transitionSpec = {
                            (fadeIn(fadeInSpec) + scaleIn(
                                initialScale = 0.96f,
                                animationSpec = motionScheme.fastSpatialSpec()
                            )) togetherWith (fadeOut(fadeOutSpec) + scaleOut(
                                targetScale = 0.96f,
                                animationSpec = motionScheme.fastSpatialSpec()
                            )) using SizeTransform(clip = false) { _, _ -> sizeSpatialSpec }
                        },
                        label = "destinationActionBar",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .animateItem(
                                fadeInSpec = fadeInSpec,
                                placementSpec = placementSpec,
                                fadeOutSpec = fadeOutSpec
                            )
                    ) { inOriginMode ->
                        if (inOriginMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_edit),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.departure_times_active),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(role = Role.Button, onClick = onExitOriginSelection)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_close),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = stringResource(id = android.R.string.cancel),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(role = Role.Button) {
                                            if (!currentShowEarlierStops) {
                                                expandScrollRequestId++
                                            }
                                            onToggleEarlierStops()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(
                                                id = if (showEarlierStops) {
                                                    R.drawable.ic_expand_less
                                                } else {
                                                    R.drawable.ic_expand_more
                                                }
                                            ),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (showEarlierStops) {
                                                stringResource(R.string.hide_earlier_stops)
                                            } else {
                                                pluralStringResource(
                                                    R.plurals.show_earlier_stops,
                                                    earlierCount,
                                                    earlierCount
                                                )
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Unified stopover list so every stop keeps its exact key across mode/origin/expand changes
            itemsIndexed(
                items = displayedStops,
                key = { _, item -> item.key }
            ) { listIndex, keyedStop ->
                val index = keyedStop.originalIndex
                val stop = keyedStop.stop
                val isCurrentOrigin = index == safeOriginIndex
                val isFinal = index == allStops.lastIndex
                val isEarlier = index < safeOriginIndex
                val isCancelled = stop.isCancelled

                val targetCardColor = when {
                    isCancelled -> if (isDark) CancelledCardDark else CancelledCardLight
                    isCurrentOrigin -> MaterialTheme.colorScheme.primaryContainer
                    isFinal && activeOriginSelection -> MaterialTheme.colorScheme.surfaceContainerLow
                    isEarlier && !activeOriginSelection -> MaterialTheme.colorScheme.surfaceContainerLow
                    else -> MaterialTheme.colorScheme.surfaceContainer
                }
                val animatedCardColor by animateColorAsState(
                    targetValue = targetCardColor,
                    animationSpec = colorSpec,
                    label = "stopCardColor"
                )

                val itemShape = rememberSegmentedStopShape(
                    topRadius = when {
                        isCurrentOrigin -> 18.dp
                        displayedStops.lastIndex <= 0 || listIndex == 0 -> 24.dp
                        else -> 6.dp
                    },
                    bottomRadius = when {
                        isCurrentOrigin -> 18.dp
                        displayedStops.lastIndex <= 0 || listIndex == displayedStops.lastIndex -> 24.dp
                        else -> 6.dp
                    }
                )

                val isClickable = when {
                    activeOriginSelection -> !isFinal
                    isCurrentOrigin -> canTapOriginToEdit
                    else -> true
                }

                val role = when {
                    isCurrentOrigin -> StopoverTrackRole.ORIGIN
                    isFinal -> StopoverTrackRole.FINAL
                    isEarlier && !activeOriginSelection -> StopoverTrackRole.BEFORE
                    else -> StopoverTrackRole.AFTER
                }

                val useDepartureTimes = activeOriginSelection || isEarlier || isCurrentOrigin
                val plannedTime = if (useDepartureTimes) stop.departurePlanned else stop.arrivalPlanned
                val realTime = if (useDepartureTimes) stop.departureReal else stop.arrivalReal
                val platformPlanned = when {
                    activeOriginSelection && isFinal -> null
                    useDepartureTimes -> stop.departurePlatformPlanned ?: stop.platform
                    else -> stop.arrivalPlatformPlanned ?: stop.platform
                }
                val platformReal = when {
                    activeOriginSelection && isFinal -> null
                    useDepartureTimes -> stop.departurePlatformReal
                    else -> stop.arrivalPlatformReal
                }
                val showTime = !(activeOriginSelection && isFinal)
                val timePrefix = if (showTime && (activeOriginSelection || isCurrentOrigin)) {
                    stringResource(
                        R.string.departure_prefix,
                        getLocalTimeString(realTime ?: plannedTime)
                    )
                } else {
                    null
                }

                val metaText = if (activeOriginSelection) {
                    when {
                        isFinal -> stringResource(R.string.final_stop_no_boarding)
                        isCurrentOrigin -> stringResource(R.string.current_boarding_station)
                        else -> null
                    }
                } else {
                    when {
                        isEarlier -> stringResource(R.string.tap_to_board_here)
                        isCurrentOrigin -> stringResource(
                            if (canTapOriginToEdit) R.string.tap_to_change_boarding else R.string.departure
                        )
                        else -> {
                            val durationText = originStop?.let {
                                formatTripDuration(it.departurePlanned, stop.arrivalPlanned)
                            }
                            when {
                                isFinal && durationText != null -> stringResource(
                                    R.string.final_stop_with_duration,
                                    durationText
                                )
                                isFinal -> stringResource(R.string.final_stop)
                                else -> durationText
                            }
                        }
                    }
                }

                val metaItalic = !activeOriginSelection && isEarlier

                val showRl100 = if (activeOriginSelection) {
                    !isCurrentOrigin && !isFinal
                } else {
                    !isCurrentOrigin
                }

                val badgeText = when {
                    isCurrentOrigin && activeOriginSelection -> stringResource(R.string.current_boarding)
                    isCurrentOrigin -> stringResource(R.string.boarding_station)
                    else -> null
                }

                val badgeTrailingIconRes = if (isCurrentOrigin && !activeOriginSelection && canTapOriginToEdit) {
                    R.drawable.ic_edit
                } else {
                    null
                }

                val rowAlpha = when {
                    activeOriginSelection && isFinal -> 0.55f
                    !activeOriginSelection && isEarlier -> 0.8f
                    else -> 1f
                }

                ExpressiveStopoverEntrance(
                    itemKey = keyedStop.key,
                    index = listIndex,
                    shouldStagger = initialEntranceActive,
                    animatedKeys = animatedKeys,
                    isPreview = isPreview,
                    modifier = Modifier.animateItem(
                        fadeInSpec = fadeInSpec,
                        placementSpec = placementSpec,
                        fadeOutSpec = fadeOutSpec
                    )
                ) {
                    Surface(
                        shape = itemShape,
                        color = animatedCardColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isClickable) {
                                when {
                                    activeOriginSelection && isCurrentOrigin -> onExitOriginSelection()
                                    activeOriginSelection || isEarlier -> onOriginSelected(index, stop)
                                    isCurrentOrigin -> onEnterOriginSelection()
                                    else -> onDestinationSelected(stop)
                                }
                            }
                    ) {
                        StopoverRow(
                            stop = stop,
                            role = role,
                            lineColor = lineAccentColor,
                            cardColor = animatedCardColor,
                            isTripStart = index == 0,
                            hasTopContinuation = when {
                                activeOriginSelection || isEarlier -> index > 0
                                isCurrentOrigin -> earlierCount > 0
                                else -> true
                            },
                            plannedTime = plannedTime,
                            realTime = realTime,
                            platformPlanned = platformPlanned,
                            platformReal = platformReal,
                            timePrefix = timePrefix,
                            metaText = metaText,
                            metaItalic = metaItalic,
                            showRl100 = showRl100,
                            badgeText = badgeText,
                            badgeTrailingIconRes = badgeTrailingIconRes,
                            showTime = showTime,
                            rowAlpha = rowAlpha,
                            dashedTopOverride = if (activeOriginSelection) index <= safeOriginIndex else null,
                            dashedBottomOverride = if (activeOriginSelection) index < safeOriginIndex else null
                        )
                    }
                }
            }

            val attribution = trip.dataSource?.attribution
            if (!attribution.isNullOrBlank()) {
                item(key = "attribution") {
                    Column(
                        modifier = Modifier.animateItem(
                            fadeInSpec = fadeInSpec,
                            placementSpec = placementSpec,
                            fadeOutSpec = fadeOutSpec
                        )
                    ) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = attribution,
                            fontStyle = FontStyle.Italic,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationHeader(
    trip: Trip,
    originStop: Stopover?,
    destinationCount: Int,
    showEarlierStops: Boolean,
    isSelectingOrigin: Boolean,
    isPreview: Boolean,
    modifier: Modifier = Modifier
) {
    val motionScheme = MaterialTheme.motionScheme
    val fadeInSpec = motionScheme.defaultEffectsSpec<Float>()
    val fadeOutSpec = motionScheme.fastEffectsSpec<Float>()
    val slideSpec = motionScheme.fastSpatialSpec<IntOffset>()
    val sizeSpec = motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntSize>()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val lineBadgeTextStyle = LineIconStyle.copy(fontSize = 16.sp, lineHeight = 20.sp)
        val lineBadgePadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TravelTypeBadgeIcon(
                iconRes = getTravelTypeIcon(trip.travelType, trip.category),
                contentDescription = stringResource(getTravelTypeString(trip.travelType, trip.category)),
                monochromeTint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            if (isPreview) {
                LineIconView(
                    lineName = trip.lineName,
                    lineColorString = trip.lineColor,
                    defaultTextStyle = LocalFont.current.titleMedium,
                    textStyle = lineBadgeTextStyle,
                    pillPadding = lineBadgePadding
                )
            } else {
                LineIcon(
                    lineName = trip.lineName,
                    journeyNumber = null,
                    lineColorString = trip.lineColor,
                    defaultTextStyle = LocalFont.current.titleMedium,
                    textStyle = lineBadgeTextStyle,
                    pillPadding = lineBadgePadding
                )
            }
            Icon(
                painter = painterResource(id = R.drawable.ic_arrow_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = trip.destination.name,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, lineHeight = 24.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1
            )
        }
        AnimatedContent(
            targetState = isSelectingOrigin,
            transitionSpec = {
                (fadeIn(fadeInSpec) + slideInVertically(slideSpec) { it / 3 }) togetherWith
                    (fadeOut(fadeOutSpec) + slideOutVertically(slideSpec) { -it / 3 }) using
                    SizeTransform(clip = false) { _, _ -> sizeSpec }
            },
            label = "destinationHeaderTitle"
        ) { inOriginMode ->
            Text(
                text = stringResource(
                    if (inOriginMode) R.string.title_select_origin else R.string.title_select_destination
                ),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        val subtitle = when {
            isSelectingOrigin -> stringResource(R.string.select_origin_hint)
            showEarlierStops -> stringResource(R.string.tap_earlier_stop_hint)
            originStop != null -> {
                val originLabel = originStop.station.rl100?.takeIf { it.isNotBlank() }?.let { rl ->
                    "${originStop.station.name} ($rl)"
                } ?: originStop.station.name
                stringResource(
                    R.string.select_destination_subtitle,
                    originLabel,
                    getLocalTimeString(originStop.departureReal ?: originStop.departurePlanned),
                    pluralStringResource(R.plurals.stops_count, destinationCount, destinationCount)
                )
            }
            else -> ""
        }
        AnimatedContent(
            targetState = subtitle,
            transitionSpec = {
                fadeIn(fadeInSpec) togetherWith fadeOut(fadeOutSpec) using
                    SizeTransform(clip = false) { _, _ -> sizeSpec }
            },
            label = "destinationHeaderSubtitle"
        ) { text ->
            if (text.isNotBlank()) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private enum class StopoverTrackRole {
    BEFORE,
    ORIGIN,
    AFTER,
    FINAL
}

@Composable
private fun StopoverRow(
    stop: Stopover,
    role: StopoverTrackRole,
    lineColor: Color,
    cardColor: Color,
    isTripStart: Boolean,
    hasTopContinuation: Boolean,
    plannedTime: ZonedDateTime,
    realTime: ZonedDateTime?,
    platformPlanned: String?,
    platformReal: String?,
    timePrefix: String?,
    metaText: String?,
    metaItalic: Boolean,
    showRl100: Boolean,
    badgeText: String? = null,
    badgeTrailingIconRes: Int? = null,
    showTime: Boolean = true,
    rowAlpha: Float? = null,
    dashedTopOverride: Boolean? = null,
    dashedBottomOverride: Boolean? = null
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val motionScheme = MaterialTheme.motionScheme
    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()
    val fadeOutSpec = motionScheme.fastEffectsSpec<Float>()
    val fastSpatialSpec = motionScheme.fastSpatialSpec<androidx.compose.ui.unit.IntSize>()
    val isCancelled = stop.isCancelled
    val isOrigin = role == StopoverTrackRole.ORIGIN
    val isFinal = role == StopoverTrackRole.FINAL
    val isBefore = role == StopoverTrackRole.BEFORE
    val hasPlatform = !(platformReal ?: platformPlanned).isNullOrBlank()
    val animatedRowAlpha by animateFloatAsState(
        targetValue = rowAlpha ?: if (isBefore) 0.8f else 1f,
        animationSpec = effectsSpec,
        label = "stopRowAlpha"
    )
    val animatedNameColor by animateColorAsState(
        targetValue = when {
            isCancelled -> if (isDark) CancelledTextDark else CancelledTextLight
            isOrigin -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "stopNameColor"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 14.dp)
            .alpha(animatedRowAlpha),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PerlschnurTrack(
            color = lineColor,
            role = role,
            isTripStart = isTripStart,
            hasTopContinuation = hasTopContinuation,
            isCancelled = isCancelled,
            surfaceColor = cardColor,
            dashedTopOverride = dashedTopOverride,
            dashedBottomOverride = dashedBottomOverride
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stop.station.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isOrigin || isFinal) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (isCancelled) TextDecoration.LineThrough else TextDecoration.None,
                    color = animatedNameColor,
                    modifier = Modifier.weight(1f, fill = false)
                )
                val badgeTarget = when {
                    badgeText != null -> StopBadge.Boarding(badgeText, badgeTrailingIconRes)
                    showRl100 && !stop.station.rl100.isNullOrBlank() -> StopBadge.StationCode(stop.station.rl100!!)
                    else -> null
                }
                AnimatedContent(
                    targetState = badgeTarget,
                    transitionSpec = {
                        (fadeIn(effectsSpec) + scaleIn(
                            initialScale = 0.9f,
                            animationSpec = motionScheme.fastSpatialSpec()
                        )) togetherWith (fadeOut(fadeOutSpec) + scaleOut(
                            targetScale = 0.9f,
                            animationSpec = motionScheme.fastSpatialSpec()
                        )) using SizeTransform(clip = false) { _, _ -> fastSpatialSpec }
                    },
                    label = "stopBadge"
                ) { badgeState ->
                    when (badgeState) {
                        is StopBadge.Boarding -> {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = badgeState.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    badgeState.trailingIconRes?.let { iconRes ->
                                        Icon(
                                            painter = painterResource(id = iconRes),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }
                        }
                        is StopBadge.StationCode -> {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                            ) {
                                Text(
                                    text = badgeState.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        null -> Unit
                    }
                }
            }
            if (hasPlatform || !metaText.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Platform(
                        planned = platformPlanned,
                        real = platformReal,
                        isCancelled = isCancelled
                    )
                    AnimatedContent(
                        targetState = StopMetaState(text = metaText.orEmpty(), italic = metaItalic),
                        transitionSpec = {
                            fadeIn(effectsSpec) togetherWith fadeOut(fadeOutSpec)
                        },
                        label = "stopMetaText"
                    ) { metaState ->
                        if (metaState.text.isNotBlank()) {
                            Text(
                                text = metaState.text,
                                style = MaterialTheme.typography.labelSmall,
                                fontStyle = if (metaState.italic) FontStyle.Italic else FontStyle.Normal,
                                color = if (isOrigin) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = showTime,
            enter = fadeIn(effectsSpec) + expandHorizontally(fastSpatialSpec),
            exit = fadeOut(fadeOutSpec) + shrinkHorizontally(fastSpatialSpec)
        ) {
            Box(modifier = Modifier.padding(vertical = 12.dp)) {
                StopoverTimeBlock(
                    planned = plannedTime,
                    real = realTime,
                    isCancelled = isCancelled,
                    overrideText = timePrefix
                )
            }
        }
    }
}

@Composable
private fun PerlschnurTrack(
    color: Color,
    role: StopoverTrackRole,
    isTripStart: Boolean,
    hasTopContinuation: Boolean,
    isCancelled: Boolean,
    surfaceColor: Color,
    modifier: Modifier = Modifier,
    dashedTopOverride: Boolean? = null,
    dashedBottomOverride: Boolean? = null
) {
    val activeColor = when {
        isCancelled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        role == StopoverTrackRole.BEFORE -> color.copy(alpha = 0.4f)
        else -> color
    }
    Canvas(
        modifier = modifier
            .width(24.dp)
            .fillMaxHeight()
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val strokeWidth = 4.dp.toPx()

        if (!isTripStart && hasTopContinuation) {
            val isDashed = dashedTopOverride ?: (role == StopoverTrackRole.BEFORE || role == StopoverTrackRole.ORIGIN)
            drawLine(
                color = if (isDashed) color.copy(alpha = 0.35f) else color,
                start = Offset(cx, 0f),
                end = Offset(cx, cy),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
                pathEffect = if (isDashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) else null
            )
        }
        if (role != StopoverTrackRole.FINAL) {
            val isDashed = dashedBottomOverride ?: (role == StopoverTrackRole.BEFORE)
            drawLine(
                color = if (isDashed) color.copy(alpha = 0.35f) else color,
                start = Offset(cx, cy),
                end = Offset(cx, size.height),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
                pathEffect = if (isDashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) else null
            )
        }

        when (role) {
            StopoverTrackRole.ORIGIN -> {
                drawCircle(color = color, radius = 8.5.dp.toPx(), center = Offset(cx, cy))
                drawCircle(color = Color.White, radius = 3.2.dp.toPx(), center = Offset(cx, cy))
            }
            StopoverTrackRole.FINAL -> {
                drawCircle(color = activeColor, radius = 8.dp.toPx(), center = Offset(cx, cy))
                drawCircle(color = surfaceColor, radius = 3.5.dp.toPx(), center = Offset(cx, cy))
            }
            StopoverTrackRole.BEFORE -> {
                drawCircle(color = surfaceColor, radius = 5.dp.toPx(), center = Offset(cx, cy))
                drawCircle(
                    color = activeColor,
                    radius = 5.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            StopoverTrackRole.AFTER -> {
                if (isCancelled) {
                    drawCircle(
                        color = activeColor,
                        radius = 5.5.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx())
                    )
                } else {
                    drawCircle(color = surfaceColor, radius = 6.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(
                        color = activeColor,
                        radius = 6.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun StopoverTimeBlock(
    planned: ZonedDateTime,
    real: ZonedDateTime?,
    isCancelled: Boolean,
    overrideText: String? = null
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val delayMinutes = real?.let { Duration.between(planned, it).toMinutes() } ?: 0L

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isCancelled) {
            Text(
                text = getLocalTimeString(date = planned),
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
                text = overrideText ?: getLocalTimeString(real ?: planned),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = when {
                    delayMinutes > 5 -> if (isDark) MajorDelayTimeDark else AlertRedLight
                    delayMinutes > 0 -> if (isDark) MinorDelayTimeDark else MinorDelayTimeLight
                    real != null -> if (isDark) OnTimeDark else OnTimeLight
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            if (delayMinutes > 0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = getLocalTimeString(date = planned),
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
                        contentColor = if (delayMinutes > 5) Color.White else MinorDelayPillFg
                    )
                }
            } else if (real != null) {
                StatusPill(
                    text = stringResource(id = R.string.on_time),
                    containerColor = if (isDark) OnTimePillBgDark else OnTimePillBgLight,
                    contentColor = Color.White
                )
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

@Composable
private fun formatTripDuration(from: ZonedDateTime, to: ZonedDateTime): String {
    val minutes = Duration.between(from, to).toMinutes().coerceAtLeast(0)
    val hours = (minutes / 60).toInt()
    val remainingMinutes = (minutes % 60).toInt()
    return when {
        hours > 0 && remainingMinutes > 0 -> stringResource(
            R.string.duration_hours_minutes,
            hours,
            remainingMinutes
        )
        hours > 0 -> stringResource(R.string.duration_hours, hours)
        else -> stringResource(R.string.duration_minutes, remainingMinutes)
    }
}

@Composable
private fun ExpressiveStopoverEntrance(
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
            delay((index.coerceAtMost(8) * 35L).milliseconds)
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
private fun rememberSegmentedStopShape(topRadius: Dp, bottomRadius: Dp): Shape {
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val animatedTop by animateDpAsState(
        targetValue = topRadius,
        animationSpec = spatialSpec,
        label = "stopTopRadius"
    )
    val animatedBottom by animateDpAsState(
        targetValue = bottomRadius,
        animationSpec = spatialSpec,
        label = "stopBottomRadius"
    )
    return RoundedCornerShape(
        topStart = animatedTop,
        topEnd = animatedTop,
        bottomStart = animatedBottom,
        bottomEnd = animatedBottom
    )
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

@Composable
fun FromToTextRow(
    modifier: Modifier = Modifier,
    icon: Int,
    text: Int,
    lineName: String,
    lineColor: String?,
    destination: String
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            modifier = Modifier.size(24.dp),
            painter = painterResource(id = icon),
            contentDescription = stringResource(id = text)
        )

        LineIcon(
            lineName = lineName,
            modifier = Modifier.padding(start = 4.dp),
            defaultTextStyle = LocalFont.current.titleLarge,
            journeyNumber = null,
            lineColorString = lineColor
        )
        Icon(
            painter = painterResource(id = R.drawable.ic_arrow_right),
            contentDescription = null,
            modifier = Modifier.padding(start = 8.dp)
        )
        Text(
            modifier = Modifier.padding(start = 8.dp),
            text = destination,
            style = LocalFont.current.titleLarge,
            overflow = TextOverflow.Ellipsis,
            maxLines = 2
        )
    }
}

private fun previewTrip(): Trip {
    val base = ZonedDateTime.of(2026, 12, 19, 13, 20, 0, 0, ZoneId.systemDefault())
    fun station(id: Int, name: String, rl100: String) = Station(
        id = id,
        name = name,
        latitude = 0.0,
        longitude = 0.0,
        areas = null,
        identifiers = listOf(
            de.hbch.traewelling.api.models.station.StationIdentifier(
                identifier = rl100,
                type = de.hbch.traewelling.api.models.station.StationIdentifierType.DE_RL100
            )
        )
    )
    val origin = station(1, "Frankfurt(Main) Hbf", "FF")
    val destination = station(8, "München Hbf", "MH")
    return Trip(
        id = 613,
        category = ProductType.NATIONAL_EXPRESS,
        travelType = MotisTravelType.RAIL,
        lineName = "ICE 613",
        origin = origin,
        destination = destination,
        stopovers = listOf(
            Stopover(origin, base, base, "7", "7", base, base, "7", "7", "7", false),
            Stopover(station(2, "Mannheim Hbf", "RM"), base.plusMinutes(37), base.plusMinutes(39), "3", "3", base.plusMinutes(39), base.plusMinutes(41), "3", "3", "3", false),
            Stopover(station(3, "Stuttgart Hbf", "TS"), base.plusMinutes(99), base.plusMinutes(99), "12", "12", base.plusMinutes(105), base.plusMinutes(105), "12", "12", "12", false),
            Stopover(station(4, "Ulm Hbf", "TU"), base.plusMinutes(152), base.plusMinutes(152), "1", "1", base.plusMinutes(154), base.plusMinutes(154), "1", "1", "1", false),
            Stopover(station(5, "Günzburg", "MGZ"), base.plusMinutes(168), base.plusMinutes(171), "2", "2", base.plusMinutes(170), base.plusMinutes(173), "2", "2", "2", false),
            Stopover(station(6, "Augsburg Hbf", "MA"), base.plusMinutes(193), base.plusMinutes(201), "4", "7", base.plusMinutes(195), base.plusMinutes(203), "4", "7", "7", false),
            Stopover(station(7, "München-Pasing", "MP"), base.plusMinutes(222), null, "8", null, base.plusMinutes(224), null, "8", null, "8", true),
            Stopover(destination, base.plusMinutes(233), base.plusMinutes(240), "21", "21", base.plusMinutes(233), base.plusMinutes(240), "21", "21", "21", false)
        ),
        lineId = "613",
        lineColor = "C62828",
        dataSource = null
    )
}

@Preview(name = "Zielwahl (eingeklappt)", widthDp = 390, heightDp = 780, locale = "de-rDE")
@Composable
private fun SelectDestinationCollapsedPreview() {
    MainTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SelectDestinationContent(
                modifier = Modifier.padding(horizontal = 16.dp),
                trip = previewTrip(),
                originIndex = 2,
                showEarlierStops = false,
                allowOriginEdit = true,
                isLoading = false,
                loadError = null,
                onRetry = {},
                onToggleEarlierStops = {},
                onOriginSelected = { _, _ -> },
                onDestinationSelected = {}
            )
        }
    }
}

@Preview(name = "Zielwahl (frühere Halte offen)", widthDp = 390, heightDp = 860, locale = "de-rDE")
@Composable
private fun SelectDestinationExpandedPreview() {
    MainTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SelectDestinationContent(
                modifier = Modifier.padding(horizontal = 16.dp),
                trip = previewTrip(),
                originIndex = 2,
                showEarlierStops = true,
                allowOriginEdit = true,
                isLoading = false,
                loadError = null,
                onRetry = {},
                onToggleEarlierStops = {},
                onOriginSelected = { _, _ -> },
                onDestinationSelected = {}
            )
        }
    }
}

@Preview(name = "Zielwahl (Einstieg wählen)", widthDp = 390, heightDp = 860, locale = "de-rDE")
@Composable
private fun SelectDestinationOriginModePreview() {
    MainTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SelectDestinationContent(
                modifier = Modifier.padding(horizontal = 16.dp),
                trip = previewTrip(),
                originIndex = 2,
                showEarlierStops = false,
                isSelectingOrigin = true,
                allowOriginEdit = true,
                isLoading = false,
                loadError = null,
                onRetry = {},
                onToggleEarlierStops = {},
                onOriginSelected = { _, _ -> },
                onDestinationSelected = {}
            )
        }
    }
}

@Preview(name = "Zielwahl (Dark)", widthDp = 390, heightDp = 780, locale = "de-rDE")
@Composable
private fun SelectDestinationDarkPreview() {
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
            SelectDestinationContent(
                modifier = Modifier.padding(horizontal = 16.dp),
                trip = previewTrip(),
                originIndex = 2,
                showEarlierStops = false,
                allowOriginEdit = true,
                isLoading = false,
                loadError = null,
                onRetry = {},
                onToggleEarlierStops = {},
                onOriginSelected = { _, _ -> },
                onDestinationSelected = {}
            )
        }
    }
}
