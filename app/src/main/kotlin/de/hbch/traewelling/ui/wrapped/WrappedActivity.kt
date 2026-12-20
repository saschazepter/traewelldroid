package de.hbch.traewelling.ui.wrapped

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import de.hbch.traewelling.R
import de.hbch.traewelling.TraewelldroidApplication
import de.hbch.traewelling.api.models.wrapped.WRAPPED_YEAR
import de.hbch.traewelling.api.models.wrapped.WrappedData
import de.hbch.traewelling.theme.AppTypography
import de.hbch.traewelling.theme.MainTheme
import de.hbch.traewelling.util.performSelectionTickHaptic
import de.hbch.traewelling.util.shareImage
import kotlinx.coroutines.launch

private enum class WrappedSlide(val shareable: Boolean = true) {
    GREETING(shareable = false),
    TOTAL_JOURNEYS,
    EXPLORER_BALANCE,
    ROUTE_MAP,
    OPERATOR_DISTANCE,
    OPERATOR_DURATION,
    FAVORITE_LINES,
    FAVORITE_ROUTES,
    TOP_DESTINATIONS,
    TRANSPORT_PERSONALITY,
    TIME_HIGHLIGHTS,
    LONGEST_DISTANCE_TRIP,
    LONGEST_DURATION_TRIP,
    SHORTEST_TRIP,
    FASTEST_TRIP,
    SLOWEST_TRIP,
    MOST_UNPUNCTUAL_TRIP,
    PUNCTUALITY,
    MOST_LIKED_TRIP,
    EVENTS,
    THANK_YOU(shareable = false)
}

private fun buildWrappedSlides(data: WrappedData): List<WrappedSlide> {
    val overview = data.overview
    val records = data.records

    val statSlides = buildList {
        if (overview != null && overview.totalCheckins > 0) {
            add(WrappedSlide.TOTAL_JOURNEYS)
        }
        if (
            overview != null &&
            (overview.activeDays > 0 || overview.totalStations > 0 || overview.totalLines > 0 || overview.totalOperators > 0)
        ) {
            add(WrappedSlide.EXPLORER_BALANCE)
        }
        if (data.routeMapEntries.isNotEmpty()) {
            add(WrappedSlide.ROUTE_MAP)
        }
        if (data.topOperatorByDistance != null) {
            add(WrappedSlide.OPERATOR_DISTANCE)
        }
        if (data.topOperatorByDuration != null) {
            add(WrappedSlide.OPERATOR_DURATION)
        }
        if (data.topLineByDistance != null || data.topLineByDuration != null) {
            add(WrappedSlide.FAVORITE_LINES)
        }
        if (data.topRoutes.isNotEmpty()) {
            add(WrappedSlide.FAVORITE_ROUTES)
        }
        if (data.topStations.isNotEmpty()) {
            add(WrappedSlide.TOP_DESTINATIONS)
        }
        if (data.categories.isNotEmpty() || data.purposes.isNotEmpty()) {
            add(WrappedSlide.TRANSPORT_PERSONALITY)
        }
        if (data.timeHighlights != null) {
            add(WrappedSlide.TIME_HIGHLIGHTS)
        }
        if (overview?.longestCheckinByDistance != null) {
            add(WrappedSlide.LONGEST_DISTANCE_TRIP)
        }
        if (overview?.longestCheckinByDuration != null) {
            add(WrappedSlide.LONGEST_DURATION_TRIP)
        }
        if (overview?.shortestCheckinByDistance != null || overview?.shortestCheckinByDuration != null) {
            add(WrappedSlide.SHORTEST_TRIP)
        }
        if (records?.fastest != null) {
            add(WrappedSlide.FASTEST_TRIP)
        }
        if (records?.slowest != null) {
            add(WrappedSlide.SLOWEST_TRIP)
        }
        if (records?.mostDelayed != null) {
            add(WrappedSlide.MOST_UNPUNCTUAL_TRIP)
        }
        if (overview != null && (data.punctualityPercent != null || overview.totalArrivalDelayMinutes > 0)) {
            add(WrappedSlide.PUNCTUALITY)
        }
        if (records != null) {
            add(WrappedSlide.MOST_LIKED_TRIP)
        }
        if (data.events.isNotEmpty()) {
            add(WrappedSlide.EVENTS)
        }
    }

    if (statSlides.isEmpty()) return emptyList()

    return buildList {
        add(WrappedSlide.GREETING)
        addAll(statSlides)
        add(WrappedSlide.THANK_YOU)
    }
}

class WrappedActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val traewellingApi = (application as TraewelldroidApplication).traewellingApi

        setContent {
            MainTheme {
                val coroutineScope = rememberCoroutineScope()
                val graphicsLayer = rememberGraphicsLayer()

                var loadAttempt by remember { mutableIntStateOf(0) }
                var initialized by remember { mutableStateOf(false) }
                var currentStep by remember { mutableIntStateOf(0) }
                var wrappedData by remember { mutableStateOf<WrappedData?>(null) }
                var isMapExpanded by remember { mutableStateOf(false) }
                var isSharing by remember { mutableStateOf(false) }
                var customShareAction by remember { mutableStateOf<(suspend () -> ImageBitmap?)?>(null) }

                var lastDragAmount by remember { mutableFloatStateOf(0f) }

                LaunchedEffect(loadAttempt) {
                    initialized = false
                    currentStep = 0
                    isMapExpanded = false
                    wrappedData = loadWrappedData(traewellingApi)
                    initialized = true
                }

                val view = LocalView.current
                var previousStep by remember { mutableIntStateOf(currentStep) }

                LaunchedEffect(currentStep) {
                    isMapExpanded = false
                    if (initialized && currentStep != previousStep) {
                        view.performSelectionTickHaptic()
                    }
                    previousStep = currentStep
                }

                BackHandler(enabled = isMapExpanded) {
                    isMapExpanded = false
                }

                val slides = remember(wrappedData) {
                    wrappedData?.let(::buildWrappedSlides) ?: emptyList()
                }

                val currentSlide = slides.getOrNull(currentStep)
                val allowSlideSwipe = currentSlide != WrappedSlide.ROUTE_MAP && !isMapExpanded

                val triggerShare: () -> Unit = {
                    if (!isSharing) {
                        coroutineScope.launch {
                            isSharing = true
                            try {
                                val bitmap = if (currentSlide == WrappedSlide.ROUTE_MAP && customShareAction != null) {
                                    customShareAction?.invoke()
                                } else {
                                    graphicsLayer.toImageBitmap()
                                }
                                if (bitmap != null) {
                                    shareImage("", bitmap)
                                }
                            } finally {
                                isSharing = false
                            }
                        }
                    }
                }

                Scaffold(
                    floatingActionButtonPosition = FabPosition.Center,
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(stringResource(R.string.wrapped_title))
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = {
                                        if (isMapExpanded) {
                                            isMapExpanded = false
                                        } else {
                                            finish()
                                        }
                                    },
                                    shapes = IconButtonDefaults.shapes()
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_close),
                                        contentDescription = null
                                    )
                                }
                            }
                        )
                    },
                    content = { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (allowSlideSwipe) {
                                        Modifier.pointerInput(slides.size) {
                                            detectHorizontalDragGestures(
                                                onDragEnd = {
                                                    if (slides.isEmpty()) return@detectHorizontalDragGestures
                                                    if (lastDragAmount < 0 && currentStep < slides.lastIndex) {
                                                        currentStep++
                                                    } else if (lastDragAmount > 0 && currentStep > 0) {
                                                        currentStep--
                                                    }
                                                }
                                            ) { _, dragAmount ->
                                                lastDragAmount = dragAmount
                                            }
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(innerPadding)
                        ) {
                            val wrappedModifier = Modifier.fillMaxSize()
                            when {
                                !initialized -> {
                                    WrappedIsBeingPrepared(modifier = wrappedModifier)
                                }
                                wrappedData == null -> {
                                    WrappedError(
                                        onRetry = { loadAttempt++ },
                                        modifier = wrappedModifier
                                    )
                                }
                                slides.isEmpty() -> {
                                    WrappedEmpty(
                                        year = wrappedData?.year ?: WRAPPED_YEAR,
                                        modifier = wrappedModifier
                                    )
                                }
                                else -> {
                                    val data = wrappedData!!
                                    when (currentSlide) {
                                        WrappedSlide.GREETING -> WrappedGreeting(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.TOTAL_JOURNEYS -> WrappedTotalJourneys(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.EXPLORER_BALANCE -> WrappedExplorerBalance(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.ROUTE_MAP -> WrappedRouteMap(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            mapExpanded = isMapExpanded,
                                            onMapExpandedChange = { isMapExpanded = it },
                                            onRegisterShareAction = { customShareAction = it },
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.OPERATOR_DISTANCE -> WrappedOperatorDistance(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.OPERATOR_DURATION -> WrappedOperatorDuration(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.FAVORITE_LINES -> WrappedLines(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.FAVORITE_ROUTES -> WrappedFavoriteRoutes(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.TOP_DESTINATIONS -> WrappedTopDestinations(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.TRANSPORT_PERSONALITY -> WrappedTransportPersonality(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.TIME_HIGHLIGHTS -> WrappedTimeHighlights(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.LONGEST_DISTANCE_TRIP -> WrappedLongestDistanceTrip(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.LONGEST_DURATION_TRIP -> WrappedLongestDurationTrip(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.SHORTEST_TRIP -> WrappedShortestTrip(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.FASTEST_TRIP -> WrappedFastestTrip(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.SLOWEST_TRIP -> WrappedSlowestTrip(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.MOST_UNPUNCTUAL_TRIP -> WrappedMostUnpunctualTrip(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.PUNCTUALITY -> WrappedPunctuality(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.MOST_LIKED_TRIP -> WrappedMostLikedTrip(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.EVENTS -> WrappedEvents(
                                            graphicsLayer = graphicsLayer,
                                            wrappedData = data,
                                            modifier = wrappedModifier
                                        )
                                        WrappedSlide.THANK_YOU -> WrappedThankYou(
                                            graphicsLayer = graphicsLayer,
                                            modifier = wrappedModifier,
                                            year = data.year
                                        )
                                        null -> Unit
                                    }
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        AnimatedVisibility(
                            visible = initialized && slides.isNotEmpty(),
                            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                        ) {
                            val vibrantColors = FloatingToolbarDefaults.vibrantFloatingToolbarColors()
                            val isShareable = currentSlide?.shareable == true
                            // Half of (ToolbarToFabGap 8.dp + standard FAB width 56.dp) to center the pill smoothly when FAB is hidden
                            val centerOffsetX by animateDpAsState(
                                targetValue = if (isShareable) 0.dp else 32.dp,
                                animationSpec = FloatingToolbarDefaults.animationSpec(),
                                label = "FloatingToolbarCenterOffset"
                            )

                            HorizontalFloatingToolbar(
                                expanded = !isMapExpanded,
                                modifier = Modifier.offset { IntOffset(centerOffsetX.roundToPx(), 0) },
                                colors = vibrantColors,
                                floatingActionButton = {
                                    AnimatedVisibility(
                                        visible = isShareable,
                                        enter = scaleIn(animationSpec = FloatingToolbarDefaults.animationSpec()) + fadeIn(),
                                        exit = scaleOut(animationSpec = FloatingToolbarDefaults.animationSpec()) + fadeOut()
                                    ) {
                                        FloatingToolbarDefaults.VibrantFloatingActionButton(
                                            onClick = triggerShare
                                        ) {
                                            if (isSharing) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(20.dp),
                                                    strokeWidth = 2.dp,
                                                    color = LocalContentColor.current
                                                )
                                            } else {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_share),
                                                    contentDescription = stringResource(id = R.string.title_share)
                                                )
                                            }
                                        }
                                    }
                                }
                            ) {
                                IconButton(
                                    onClick = {
                                        if (currentStep > 0) currentStep--
                                    },
                                    shapes = IconButtonDefaults.shapes(),
                                    enabled = currentStep > 0
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_previous),
                                        contentDescription = null
                                    )
                                }
                                Text(
                                    text = "${currentStep + 1} / ${slides.size}",
                                    modifier = Modifier
                                        .align(Alignment.CenterVertically)
                                        .widthIn(min = 60.dp)
                                        .padding(horizontal = 8.dp),
                                    style = AppTypography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                                IconButton(
                                    onClick = {
                                        if (currentStep < slides.lastIndex) currentStep++
                                    },
                                    shapes = IconButtonDefaults.shapes(),
                                    enabled = currentStep < slides.lastIndex
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_next),
                                        contentDescription = null
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}
