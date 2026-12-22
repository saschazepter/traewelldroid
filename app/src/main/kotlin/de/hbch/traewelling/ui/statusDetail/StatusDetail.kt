package de.hbch.traewelling.ui.statusDetail

import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.gson.Gson
import de.hbch.traewelling.R
import de.hbch.traewelling.api.ApiError
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.event.Event
import de.hbch.traewelling.api.models.polyline.FeatureCollection
import de.hbch.traewelling.api.models.status.EventV2
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.models.status.StatusModerationV2
import de.hbch.traewelling.api.models.status.StatusV2
import de.hbch.traewelling.api.models.status.StatusVisibility
import de.hbch.traewelling.api.models.trip.Stopover
import de.hbch.traewelling.api.models.trip.Trip
import de.hbch.traewelling.api.models.user.User
import de.hbch.traewelling.shared.LoggedInUserViewModel
import de.hbch.traewelling.shared.SettingsViewModel
import de.hbch.traewelling.theme.HeartRed
import de.hbch.traewelling.theme.MainTheme
import de.hbch.traewelling.theme.StarYellow
import de.hbch.traewelling.ui.checkInResult.CoTraveller
import de.hbch.traewelling.ui.composables.ApiErrorCard
import de.hbch.traewelling.ui.composables.ContentDialog
import de.hbch.traewelling.ui.composables.OpenRailwayMapView
import de.hbch.traewelling.ui.composables.ProfilePicture
import de.hbch.traewelling.ui.composables.PullToRefreshHapticBox
import de.hbch.traewelling.ui.composables.RoutePolylineLayer
import de.hbch.traewelling.ui.composables.SharePicDialog
import de.hbch.traewelling.ui.composables.extractPositionsFromGeoJson
import de.hbch.traewelling.ui.composables.resolveLineColor
import de.hbch.traewelling.ui.composables.toBoundingBox
import de.hbch.traewelling.ui.composables.toInitialCameraPosition
import de.hbch.traewelling.ui.include.status.CheckInCard
import de.hbch.traewelling.ui.include.status.CheckInCardViewModel
import de.hbch.traewelling.ui.searchConnection.Platform
import de.hbch.traewelling.ui.tag.StatusTags
import de.hbch.traewelling.util.getLocalDateString
import de.hbch.traewelling.util.getLocalTimeString
import de.hbch.traewelling.util.performToggleHaptic
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.maplibre.compose.camera.CameraAnimation
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.map.MapState
import org.maplibre.compose.util.DpPadding
import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

private val WarningBgLight = Color(0xFFFFECCC)
private val WarningBgDark = Color(0xFF46300A)
private val WarningFgLight = Color(0xFF5C3500)
private val WarningFgDark = Color(0xFFFFDC9C)

private val OnTimeLight = Color(0xFF147A2E)
private val OnTimeDark = Color(0xFF4ADE80)
private val MinorDelayLight = Color(0xFFC65100)
private val MinorDelayDark = Color(0xFFFFB74D)
private val MinorDelayPillBg = Color(0xFFFFB300)
private val MinorDelayPillFg = Color(0xFF1F1400)
private val AlertRedLight = Color(0xFFB71C1C)
private val AlertRedDark = Color(0xFFC62828)
private val AlertRedTextDark = Color(0xFFFF6B6B)
private val EarlyBlueLight = Color(0xFF1565C0)
private val EarlyBlueDark = Color(0xFF64B5F6)
private val CancelledTextLight = Color(0xFF5A2E31)
private val CancelledTextDark = Color(0xFFEBC8CA)

private fun segmentedShape(index: Int, lastIndex: Int): RoundedCornerShape = RoundedCornerShape(
    topStart = if ((lastIndex <= 0) || (index == 0)) 20.dp else 6.dp,
    topEnd = if ((lastIndex <= 0) || (index == 0)) 20.dp else 6.dp,
    bottomStart = if ((lastIndex <= 0) || (index == lastIndex)) 20.dp else 6.dp,
    bottomEnd = if ((lastIndex <= 0) || (index == lastIndex)) 20.dp else 6.dp,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatusDetail(
    statusId: Int,
    joinConnection: (Status) -> Unit,
    modifier: Modifier = Modifier,
    statusLoaded: (Status) -> Unit = { },
    statusDeleted: (Status) -> Unit = { },
    statusEdit: (Status) -> Unit = { },
    loggedInUserViewModel: LoggedInUserViewModel? = null,
    userSelected: (String, Boolean, Boolean) -> Unit = { _, _, _ -> },
    statusSelected: (Int) -> Unit = { }
) {
    val statusDetailViewModel: StatusDetailViewModel = viewModel()
    val checkInCardViewModel: CheckInCardViewModel = viewModel()
    val context = LocalContext.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val settingsViewModel: SettingsViewModel = viewModel(
        viewModelStoreOwner = context as ViewModelStoreOwner
    )
    val displayTagsInCard by settingsViewModel.displayTagsInCard.observeAsState(true)
    val loggedInUser = loggedInUserViewModel?.loggedInUser?.value
    val scrollState = rememberScrollState()
    val pullRefreshState = rememberPullToRefreshState()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topBarInset = statusBarTop + 64.dp
    val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var mapExpanded by remember { mutableStateOf(false) }
    var shareDialogVisible by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Status?>(null) }
    var statusV2 by remember { mutableStateOf<StatusV2?>(null) }
    var featureCollection by remember { mutableStateOf<FeatureCollection?>(null) }
    var displayMap by remember { mutableStateOf<Boolean?>(null) }
    var trip by remember { mutableStateOf<Trip?>(null) }
    var likeUsers by remember { mutableStateOf<List<User>>(emptyList()) }
    var coTravellers by remember { mutableStateOf<List<Status>>(emptyList()) }
    var loadError by remember { mutableStateOf<ApiError?>(null) }
    var isInitialLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var retryTrigger by remember { mutableIntStateOf(0) }

    suspend fun loadAll(isPullRefresh: Boolean) {
        if (isPullRefresh) {
            isRefreshing = true
        } else {
            isInitialLoading = true
            loadError = null
        }

        try {
            when (val result = statusDetailViewModel.getStatusById(statusId)) {
                is ApiResult.Success -> {
                    val loadedStatus = result.data
                    loadError = null
                    status = loadedStatus
                    statusLoaded(loadedStatus)

                    // Eagerly fetch v2 status and all secondary sections in parallel
                    coroutineScope {
                        val statusV2Deferred = async {
                            loadedStatus.uuid?.let { uuid ->
                                statusDetailViewModel.getStatusV2ByUuid(uuid)
                            }
                        }
                        val polylineDeferred = async {
                            statusDetailViewModel.getPolylineForStatus(loadedStatus.id)
                        }
                        val tripDeferred = async {
                            statusDetailViewModel.getTripForStatus(
                                hafasTripId = loadedStatus.journey.hafasTripId,
                                lineName = loadedStatus.journey.line
                            )
                        }
                        val likesDeferred = async {
                            if ((loadedStatus.likes ?: 0) > 0) {
                                statusDetailViewModel.getLikesForStatus(loadedStatus.id).orEmpty()
                            } else {
                                emptyList()
                            }
                        }
                        val coTravellersDeferred = async {
                            statusDetailViewModel.getStatusesForTrip(
                                tripId = loadedStatus.journey.tripId,
                                currentStatusId = loadedStatus.id
                            )
                        }

                        val fetchedStatusV2 = statusV2Deferred.await()
                        val fetchedPolyline = polylineDeferred.await()
                        val fetchedTrip = tripDeferred.await()
                        val fetchedLikes = likesDeferred.await()
                        val fetchedCoTravellers = coTravellersDeferred.await()

                        statusV2 = fetchedStatusV2
                        featureCollection = fetchedPolyline
                        displayMap = fetchedPolyline?.features?.isNotEmpty() == true
                        trip = fetchedTrip
                        likeUsers = fetchedLikes
                        coTravellers = fetchedCoTravellers
                    }
                }
                else -> {
                    if (status == null) {
                        loadError = result.errorOrNull()
                    }
                }
            }
        } finally {
            isInitialLoading = false
            isRefreshing = false
        }
    }

    LaunchedEffect(statusId, retryTrigger) {
        loadAll(isPullRefresh = false)
    }

    val currentStatus = status
    val error = loadError
    val contentReady = !isInitialLoading && currentStatus != null
    val isPreview = LocalInspectionMode.current
    val motionScheme = MaterialTheme.motionScheme
    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()

    if (error != null && currentStatus == null) {
        ApiErrorCard(
            error = error,
            modifier = modifier
                .padding(top = topBarInset, start = 16.dp, end = 16.dp),
            onRetry = { retryTrigger++ }
        )
        return
    }

    val isOwnStatus = currentStatus != null && (loggedInUser?.id ?: -1) == currentStatus.user.id
    val journeyNumber = currentStatus?.journey?.manualJourneyNumber ?: currentStatus?.journey?.journeyNumber

    if (shareDialogVisible && currentStatus != null && isOwnStatus) {
        ContentDialog(onDismissRequest = { shareDialogVisible = false }) {
            SharePicDialog(
                status = currentStatus,
                loggedInUserMastodonUrl = loggedInUser?.mastodonUrl
            )
        }
    }

    val indicatorActive = isInitialLoading || isRefreshing

    PullToRefreshHapticBox(
        isRefreshing = indicatorActive,
        onRefresh = {
            if (!indicatorActive) {
                coroutineScope.launch {
                    loadAll(isPullRefresh = true)
                }
            }
        },
        state = pullRefreshState,
        enabled = !mapExpanded && !isInitialLoading,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pullRefreshState,
                isRefreshing = indicatorActive,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topBarInset)
            )
        },
        modifier = modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val fullHeight = maxHeight
            val mapHeight = if (mapExpanded) fullHeight else maxOf(340.dp + topBarInset, fullHeight * 0.44f)
            val mapOverlayPadding = PaddingValues(
                start = 8.dp,
                top = topBarInset + 4.dp,
                end = 8.dp,
                bottom = if (mapExpanded) 8.dp + navigationBarsBottom else 28.dp
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState, enabled = !mapExpanded && contentReady)
            ) {
                if (!contentReady) {
                    Spacer(modifier = Modifier.height(topBarInset))
                    return@Column
                }

                // Edge-to-edge Map Hero under Status Bar & TopAppBar, or padded fallback
                when {
                    (displayMap == true) && (featureCollection != null) -> {
                    val mapAlpha = remember { Animatable(if (isPreview) 1f else 0f) }
                    LaunchedEffect(Unit) {
                        if (!isPreview) mapAlpha.animateTo(1f, effectsSpec)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(mapHeight)
                            .animateContentSize()
                            .graphicsLayer { alpha = mapAlpha.value.coerceIn(0f, 1f) }
                    ) {
                            StatusDetailMap(
                                featureCollection = featureCollection,
                                defaultColorHex = currentStatus.journey.lineColor,
                                topFitPadding = topBarInset + 20.dp,
                                bottomFitPadding = if (mapExpanded) 56.dp + navigationBarsBottom else 68.dp,
                                overlayPadding = mapOverlayPadding,
                                overlayContent = {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(4.dp)
                                            .size(40.dp),
                                        shape = CircleShape,
                                        color = if (mapExpanded) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                        contentColor = if (mapExpanded) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        shadowElevation = 4.dp,
                                        border = if (mapExpanded) {
                                            null
                                        } else {
                                            androidx.compose.foundation.BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                            )
                                        },
                                        onClick = {
                                            val next = !mapExpanded
                                            mapExpanded = next
                                            view.performToggleHaptic(next)
                                        }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            AnimatedContent(mapExpanded, label = "MapExpansionIcon") { expanded ->
                                                Icon(
                                                    painter = painterResource(
                                                        id = if (expanded) R.drawable.ic_fullscreen_exit else R.drawable.ic_fullscreen
                                                    ),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            // Strong top scrim for crisp Status Bar icons & transparent TopAppBar legibility
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(topBarInset + 40.dp)
                                    .align(Alignment.TopCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                                            0.55f to MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                            0.82f to MaterialTheme.colorScheme.background.copy(alpha = 0.28f),
                                            1.0f to Color.Transparent
                                        )
                                    )
                            )
                            // Rounded sheet cap overlapping the bottom of the edge-to-edge map
                            if (!mapExpanded) {
                                Surface(
                                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(24.dp)
                                        .align(Alignment.BottomCenter)
                                ) {}
                            }
                        }
                    }
                    displayMap == false -> {
                        ExpressiveDetailSectionEntrance(index = 0, isPreview = isPreview) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = topBarInset + 8.dp, bottom = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_map),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(id = R.string.no_map_for_check_in),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        Spacer(modifier = Modifier.height(topBarInset))
                    }
                }

                AnimatedVisibility(visible = !mapExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        var sectionIndex = 1

                        // V2 Moderation notice (only present for the status owner)
                        val moderation = statusV2?.moderation
                        if (moderation != null && moderation.hasActiveNotice) {
                            ExpressiveDetailSectionEntrance(index = sectionIndex++, isPreview = isPreview) {
                                ModerationNoticeBanner(
                                    moderation = moderation,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // V2 Created-by hint (when status was created by another account)
                        val currentV2 = statusV2
                        if (currentV2 != null && currentV2.isCreatedByOtherUser) {
                            val creator = currentV2.createdBy
                            if (creator != null) {
                                ExpressiveDetailSectionEntrance(index = sectionIndex++, isPreview = isPreview) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_person),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = stringResource(id = R.string.created_by_user, creator.username),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Existing CheckInCard reused cleanly (event shown in standalone card below)
                        ExpressiveDetailSectionEntrance(index = sectionIndex++, isPreview = isPreview) {
                            CheckInCard(
                                checkInCardViewModel = checkInCardViewModel,
                                status = currentStatus,
                                joinConnection = joinConnection,
                                loggedInUserViewModel = loggedInUserViewModel,
                                onDeleted = statusDeleted,
                                handleEditClicked = statusEdit,
                                displayLongDate = true,
                                collapseLongMessage = false,
                                showEventBadge = false,
                                userSelected = userSelected
                            )
                        }

                        if (!displayTagsInCard) {
                            ExpressiveDetailSectionEntrance(index = sectionIndex++, isPreview = isPreview) {
                                StatusTags(
                                    statusId = statusId,
                                    modifier = Modifier.fillMaxWidth(),
                                    isOwnStatus = isOwnStatus,
                                    defaultVisibility = loggedInUserViewModel?.defaultStatusVisibility
                                        ?: StatusVisibility.PUBLIC,
                                    tags = currentStatus.tags,
                                    onTagsChanged = { updatedTags ->
                                        currentStatus.tags = updatedTags
                                    }
                                )
                            }
                        }

                        // Expandable Itinerary with intermediate stops (preloaded eagerly, enriched with v2)
                        ExpressiveDetailSectionEntrance(index = sectionIndex++, isPreview = isPreview) {
                            val currentTrip = trip
                            val effectiveDistance = statusV2?.distance ?: currentStatus.journey.distance
                            val effectiveDuration = statusV2?.duration ?: currentStatus.journey.duration
                            val effectivePoints = statusV2?.points ?: currentStatus.journey.points
                            if (currentTrip != null && currentTrip.stopovers.size >= 2) {
                                TripItineraryCard(
                                    status = currentStatus,
                                    statusV2 = statusV2,
                                    trip = currentTrip,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                CompactStatsCard(
                                    distanceMeters = effectiveDistance,
                                    durationMinutes = effectiveDuration,
                                    points = effectivePoints,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Standalone Event Card (prefers v2 event when available)
                        val eventV2 = statusV2?.event?.takeIf { it.name.isNotBlank() }
                        val eventV1 = currentStatus.event?.takeIf { it.name.isNotBlank() }
                        if (eventV2 != null) {
                            ExpressiveDetailSectionEntrance(index = sectionIndex++, isPreview = isPreview) {
                                EventDetailV2Card(
                                    event = eventV2,
                                    onClick = {
                                        eventV2.url?.takeIf { it.isNotBlank() }?.let { url ->
                                            openExternalUrl(context, url)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else if (eventV1 != null) {
                            ExpressiveDetailSectionEntrance(index = sectionIndex++, isPreview = isPreview) {
                                EventDetailCard(
                                    event = eventV1,
                                    onClick = {
                                        eventV1.url?.takeIf { it.isNotBlank() }?.let { url ->
                                            openExternalUrl(context, url)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Social Segmented Group: Likes + Co-travellers (both preloaded eagerly)
                        val totalLikes = statusV2?.likes?.count ?: currentStatus.likes ?: 0
                        val showLikes = totalLikes > 0
                        val showCoTravellers = coTravellers.isNotEmpty()
                        if (showLikes || showCoTravellers) {
                            ExpressiveDetailSectionEntrance(index = sectionIndex++, isPreview = isPreview) {
                                val totalRows = (if (showLikes) 1 else 0) + (if (showCoTravellers) 1 else 0)
                                var rowIndex = 0
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (showLikes) {
                                        StatusLikes(
                                            likes = totalLikes,
                                            likeUsers = likeUsers,
                                            isTraewelldroidCheckIn = statusV2?.isTraewelldroidCheckIn
                                                ?: currentStatus.isTraewelldroidCheckIn,
                                            shape = segmentedShape(rowIndex++, totalRows - 1),
                                            userSelected = userSelected,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (showCoTravellers) {
                                        CoTravellers(
                                            coTravellers = coTravellers,
                                            shape = segmentedShape(rowIndex, totalRows - 1),
                                            statusSelected = statusSelected,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        // Expandable Metadata Footer Card (enriched with v2 & Träwelldroid icon)
                        ExpressiveDetailSectionEntrance(index = sectionIndex, isPreview = isPreview) {
                            MetadataFooterCard(
                                status = currentStatus,
                                statusV2 = statusV2,
                                trip = trip,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(88.dp + navigationBarsBottom))
                    }
                }
            }

            // Floating Expressive Action Toolbar (slides in once data is ready)
            AnimatedVisibility(
                visible = contentReady && !mapExpanded,
                enter = fadeIn(effectsSpec) + slideInVertically { it / 2 },
                exit = fadeOut(motionScheme.fastEffectsSpec()),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp + navigationBarsBottom)
            ) {
                if (currentStatus != null) {
                    val transitousTripId = statusV2?.trip?.sourceTripId?.takeIf { it.isNotBlank() }
                        ?: currentStatus.journey.hafasTripId.takeIf { it.isNotBlank() }
                    FloatingActionToolbar(
                        isOwnStatus = isOwnStatus,
                        showBahnExpert = journeyNumber != null,
                        showTransitous = transitousTripId != null,
                        onBahnExpertClick = {
                            if (journeyNumber != null) {
                                val trainType = currentStatus.journey.line.takeWhile { it.isLetter() }
                                val isoDate = DateTimeFormatter.ISO_INSTANT.format(
                                    currentStatus.journey.origin.departurePlanned
                                )
                                val uri = Uri.Builder()
                                    .scheme("https")
                                    .authority("bahn.expert")
                                    .appendPath("details")
                                    .appendPath(trainType + journeyNumber)
                                    .appendPath(isoDate)
                                    .build()
                                openExternalUrl(context, uri.toString())
                            }
                        },
                        onTransitousClick = {
                            if (transitousTripId != null) {
                                val uri = Uri.Builder()
                                    .scheme("https")
                                    .authority("api.transitous.org")
                                    .appendQueryParameter("tripId", transitousTripId)
                                    .build()
                                openExternalUrl(context, uri.toString())
                            }
                        },
                        onPrimaryActionClick = {
                            if (isOwnStatus) {
                                statusEdit(currentStatus)
                            } else {
                                joinConnection(currentStatus)
                            }
                        },
                        onShareClick = {
                            shareDialogVisible = true
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusDetailMap(
    featureCollection: FeatureCollection?,
    defaultColorHex: String?,
    topFitPadding: androidx.compose.ui.unit.Dp,
    bottomFitPadding: androidx.compose.ui.unit.Dp,
    overlayPadding: PaddingValues,
    overlayContent: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
    modifier: Modifier = Modifier
) {
    var mapView by remember { mutableStateOf<MapState?>(null) }

    val coords = remember(featureCollection) {
        val gson = Gson()
        extractPositionsFromGeoJson(gson.toJsonTree(featureCollection))
    }

    LaunchedEffect(coords, mapView, topFitPadding, bottomFitPadding) {
        val map = mapView ?: return@LaunchedEffect
        coords.toBoundingBox()?.let { bbox ->
            snapshotFlow { map.viewport }
                .first { viewport -> viewport != null }

            map.animateCameraToBounds(
                boundingBox = bbox,
                fit = CameraFit(
                    fitPadding = DpPadding(
                        left = 40.dp,
                        top = topFitPadding,
                        right = 40.dp,
                        bottom = bottomFitPadding
                    )
                ),
                animation = CameraAnimation.Ease { duration = 120.milliseconds }
            )
        }
    }

    val initialCameraPosition = remember(coords) {
        coords.toInitialCameraPosition() ?: CameraPosition()
    }

    Surface(
        shape = RectangleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        OpenRailwayMapView(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            initialCameraPosition = initialCameraPosition,
            overlayPadding = overlayPadding,
            onMapReady = { mapView = it },
            overlayContent = overlayContent
        ) {
            RoutePolylineLayer(
                geoJson = featureCollection,
                defaultColorHex = defaultColorHex
            )
        }
    }
}

@Composable
private fun ModerationNoticeBanner(
    moderation: StatusModerationV2,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val bgColor = if (isDark) WarningBgDark else WarningBgLight
    val fgColor = if (isDark) WarningFgDark else WarningFgLight
    val flags = buildList {
        if (moderation.lockVisibility) add(stringResource(id = R.string.moderation_visibility_locked))
        if (moderation.hideBody) add(stringResource(id = R.string.moderation_body_hidden))
    }
    val title = if (flags.isNotEmpty()) {
        "${stringResource(id = R.string.moderation_notice_title)} · ${flags.joinToString(" · ")}"
    } else {
        stringResource(id = R.string.moderation_notice_title)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_lock),
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = fgColor
                )
                moderation.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = fgColor
                    )
                }
            }
        }
    }
}

@Composable
private fun TripItineraryCard(
    status: Status,
    statusV2: StatusV2?,
    trip: Trip,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    val accent = resolveLineColor(
        lineColorHex = status.journey.lineColor,
        surfaceColor = containerColor,
        fallback = MaterialTheme.colorScheme.primary,
        minContrast = 3.5
    )
    val mutedLine = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)

    val allStops = trip.stopovers
    val originIndex = remember(allStops, status.journey.origin) {
        allStops.indexOfFirst {
            it.station.id == status.journey.origin.station.id &&
                it.departurePlanned.toInstant() == status.journey.origin.departurePlanned.toInstant()
        }.takeIf { it >= 0 }
            ?: allStops.indexOfFirst { it.station.id == status.journey.origin.station.id }
    }
    val destIndex = remember(allStops, status.journey.destination, originIndex) {
        allStops.indexOfFirst {
            it.station.id == status.journey.destination.station.id &&
                it.arrivalPlanned.toInstant() == status.journey.destination.arrivalPlanned.toInstant()
        }.takeIf { it >= 0 }
            ?: allStops.subList(originIndex.coerceAtLeast(0), allStops.size)
                .indexOfFirst { it.station.id == status.journey.destination.station.id }
                .takeIf { it >= 0 }
                ?.plus(originIndex.coerceAtLeast(0))
            ?: allStops.lastIndex
    }
    val safeOrigin = originIndex.coerceIn(0, allStops.lastIndex)
    val safeDest = destIndex.coerceIn(safeOrigin, allStops.lastIndex)
    val segmentStops = remember(allStops, safeOrigin, safeDest) {
        allStops.subList(safeOrigin, safeDest + 1)
    }
    val earlierStops = remember(allStops, safeOrigin) {
        if (safeOrigin > 0) allStops.subList(0, safeOrigin) else emptyList()
    }
    val laterStops = remember(allStops, safeDest) {
        if (safeDest < allStops.lastIndex) allStops.subList(safeDest + 1, allStops.size) else emptyList()
    }
    val intermediateStops = remember(segmentStops) {
        if (segmentStops.size > 2) segmentStops.subList(1, segmentStops.lastIndex) else emptyList()
    }
    val avgSpeedKmh = remember(status.journey.distance, status.journey.duration, statusV2?.distance, statusV2?.duration) {
        calculateAverageSpeedKmh(
            distanceMeters = statusV2?.distance ?: status.journey.distance,
            durationMinutes = statusV2?.duration ?: status.journey.duration
        )
    }
    val fullOriginName = statusV2?.trip?.origin?.name?.takeIf { it.isNotBlank() } ?: trip.origin.name
    val fullDestName = statusV2?.trip?.destination?.name?.takeIf { it.isNotBlank() } ?: trip.destination.name
    val effectivePoints = statusV2?.points ?: status.journey.points

    var expanded by remember { mutableStateOf(false) }
    var showEarlier by remember { mutableStateOf(false) }
    var showLater by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        expanded = !expanded
                        view.performToggleHaptic(expanded)
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_route),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier
                            .padding(7.dp)
                            .size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.trip_itinerary),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (!expanded) {
                            val countLabel = if (intermediateStops.isEmpty()) {
                                stringResource(id = R.string.itinerary_direct)
                            } else {
                                pluralStringResource(
                                    id = R.plurals.itinerary_intermediate_count,
                                    count = intermediateStops.size,
                                    intermediateStops.size
                                )
                            }
                            Text(
                                text = "· $countLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = stringResource(
                            id = R.string.itinerary_full_route,
                            fullOriginName,
                            fullDestName
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!expanded && avgSpeedKmh != null && avgSpeedKmh > 0) {
                    Text(
                        text = stringResource(id = R.string.display_average_speed_rounded, avgSpeedKmh),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AnimatedContent(expanded, label = "ItineraryChevron") { isExpanded ->
                    Icon(
                        painter = painterResource(
                            id = if (isExpanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more
                        ),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Earlier stops toggle & list
                    if (earlierStops.isNotEmpty()) {
                        ItineraryToggleRow(
                            text = if (showEarlier) {
                                stringResource(id = R.string.hide_earlier_stops)
                            } else {
                                pluralStringResource(
                                    id = R.plurals.itinerary_show_earlier_from,
                                    count = earlierStops.size,
                                    earlierStops.size,
                                    trip.origin.name
                                )
                            },
                            expanded = showEarlier,
                            lineColor = mutedLine,
                            onClick = { showEarlier = !showEarlier }
                        )
                        AnimatedVisibility(showEarlier) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                earlierStops.forEachIndexed { idx, stop ->
                                    ItineraryStopRow(
                                        stop = stop,
                                        isOrigin = false,
                                        isDestination = false,
                                        isOutsideSegment = true,
                                        hasTopContinuation = idx > 0,
                                        hasBottomContinuation = true,
                                        accentColor = accent,
                                        mutedColor = mutedLine,
                                        containerColor = containerColor,
                                        useDepartureTime = true,
                                        isDark = isDark
                                    )
                                }
                            }
                        }
                    }

                    // Active journey segment stops
                    segmentStops.forEachIndexed { index, stop ->
                        val isOrigin = index == 0
                        val isDestination = index == segmentStops.lastIndex
                        val rl100Override = when {
                            isOrigin -> statusV2?.origin?.station?.rl100
                            isDestination -> statusV2?.destination?.station?.rl100
                            else -> null
                        }
                        ItineraryStopRow(
                            stop = stop,
                            isOrigin = isOrigin,
                            isDestination = isDestination,
                            isOutsideSegment = false,
                            hasTopContinuation = !isOrigin || earlierStops.isNotEmpty(),
                            hasBottomContinuation = !isDestination || laterStops.isNotEmpty(),
                            accentColor = accent,
                            mutedColor = mutedLine,
                            containerColor = containerColor,
                            useDepartureTime = !isDestination,
                            isDark = isDark,
                            rl100Override = rl100Override
                        )
                    }

                    // Later stops toggle & list
                    if (laterStops.isNotEmpty()) {
                        AnimatedVisibility(showLater) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                laterStops.forEachIndexed { idx, stop ->
                                    ItineraryStopRow(
                                        stop = stop,
                                        isOrigin = false,
                                        isDestination = false,
                                        isOutsideSegment = true,
                                        hasTopContinuation = true,
                                        hasBottomContinuation = idx < laterStops.lastIndex,
                                        accentColor = accent,
                                        mutedColor = mutedLine,
                                        containerColor = containerColor,
                                        useDepartureTime = false,
                                        isDark = isDark
                                    )
                                }
                            }
                        }
                        ItineraryToggleRow(
                            text = if (showLater) {
                                stringResource(id = R.string.itinerary_hide_later_stops)
                            } else {
                                pluralStringResource(
                                    id = R.plurals.itinerary_show_later_to,
                                    count = laterStops.size,
                                    laterStops.size,
                                    trip.destination.name
                                )
                            },
                            expanded = showLater,
                            lineColor = mutedLine,
                            onClick = { showLater = !showLater }
                        )
                    }

                    // KPI footer inside expanded itinerary
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (avgSpeedKmh != null && avgSpeedKmh > 0) {
                            CompactKpiPill(
                                iconRes = R.drawable.ic_speed,
                                text = stringResource(id = R.string.display_average_speed_rounded, avgSpeedKmh)
                            )
                        }
                        if (effectivePoints > 0) {
                            CompactKpiPill(
                                iconRes = R.drawable.ic_score,
                                text = stringResource(id = R.string.points_short, effectivePoints)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = stringResource(
                                id = R.string.itinerary_stops_fraction,
                                segmentStops.size,
                                allStops.size
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStatsCard(
    distanceMeters: Int,
    durationMinutes: Int,
    points: Int,
    modifier: Modifier = Modifier
) {
    val avgSpeedKmh = remember(distanceMeters, durationMinutes) {
        calculateAverageSpeedKmh(distanceMeters, durationMinutes)
    }
    if ((avgSpeedKmh == null || avgSpeedKmh <= 0) && points <= 0) return

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (avgSpeedKmh != null && avgSpeedKmh > 0) {
                CompactKpiPill(
                    iconRes = R.drawable.ic_speed,
                    text = stringResource(id = R.string.display_average_speed_rounded, avgSpeedKmh)
                )
            }
            if (points > 0) {
                CompactKpiPill(
                    iconRes = R.drawable.ic_score,
                    text = stringResource(id = R.string.points_short, points)
                )
            }
        }
    }
}

@Composable
private fun CompactKpiPill(
    iconRes: Int,
    text: String
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ItineraryToggleRow(
    text: String,
    expanded: Boolean,
    lineColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .alpha(0.85f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(modifier = Modifier.width(16.dp).fillMaxHeight()) {
            val cx = size.width / 2f
            drawLine(
                color = lineColor,
                start = Offset(cx, 0f),
                end = Offset(cx, size.height),
                strokeWidth = 2.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(
                    id = if (expanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more
                ),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ItineraryStopRow(
    stop: Stopover,
    isOrigin: Boolean,
    isDestination: Boolean,
    isOutsideSegment: Boolean,
    hasTopContinuation: Boolean,
    hasBottomContinuation: Boolean,
    accentColor: Color,
    mutedColor: Color,
    containerColor: Color,
    useDepartureTime: Boolean,
    isDark: Boolean,
    rl100Override: String? = null
) {
    val isEndpoint = isOrigin || isDestination
    val isCancelled = stop.isCancelled
    val plannedTime = if (useDepartureTime) stop.departurePlanned else stop.arrivalPlanned
    val realTime = if (useDepartureTime) stop.departureReal else stop.arrivalReal
    val platformPlanned = if (useDepartureTime) {
        stop.departurePlatformPlanned ?: stop.platform
    } else {
        stop.arrivalPlatformPlanned ?: stop.platform
    }
    val platformReal = if (useDepartureTime) stop.departurePlatformReal else stop.arrivalPlatformReal
    val delayMinutes = realTime?.let { Duration.between(plannedTime, it).toMinutes() } ?: 0L
    val isEarly = delayMinutes < 0L
    val displayedTime = if (isCancelled) plannedTime else (realTime ?: plannedTime)
    val now = remember { java.time.ZonedDateTime.now() }
    val isPassed = !isOutsideSegment && !displayedTime.isAfter(now)

    val timeColor = when {
        isCancelled -> if (isDark) AlertRedTextDark else AlertRedLight
        isOutsideSegment -> MaterialTheme.colorScheme.onSurfaceVariant
        delayMinutes > 5L -> if (isDark) AlertRedTextDark else AlertRedLight
        delayMinutes > 0L -> if (isDark) MinorDelayDark else MinorDelayLight
        isEarly -> if (isDark) EarlyBlueDark else EarlyBlueLight
        realTime != null -> if (isDark) OnTimeDark else OnTimeLight
        else -> MaterialTheme.colorScheme.onSurface
    }
    val nameColor = when {
        isCancelled -> if (isDark) CancelledTextDark else CancelledTextLight
        isOutsideSegment -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 14.dp)
            .alpha(if (isOutsideSegment) 0.72f else 1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(
            modifier = Modifier
                .width(16.dp)
                .fillMaxHeight()
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

            if (hasTopContinuation) {
                if (isOutsideSegment || isOrigin) {
                    drawLine(
                        color = mutedColor,
                        start = Offset(cx, 0f),
                        end = Offset(cx, cy),
                        strokeWidth = 2.5.dp.toPx(),
                        pathEffect = dashEffect
                    )
                } else {
                    drawLine(
                        color = if (isPassed) accentColor else accentColor.copy(alpha = 0.45f),
                        start = Offset(cx, 0f),
                        end = Offset(cx, cy),
                        strokeWidth = 3.5.dp.toPx()
                    )
                }
            }

            if (hasBottomContinuation) {
                if (isOutsideSegment || isDestination) {
                    drawLine(
                        color = mutedColor,
                        start = Offset(cx, cy),
                        end = Offset(cx, size.height),
                        strokeWidth = 2.5.dp.toPx(),
                        pathEffect = dashEffect
                    )
                } else {
                    drawLine(
                        color = if (isPassed) accentColor else accentColor.copy(alpha = 0.45f),
                        start = Offset(cx, cy),
                        end = Offset(cx, size.height),
                        strokeWidth = 3.5.dp.toPx()
                    )
                }
            }

            val dotColor = if (isOutsideSegment) mutedColor else accentColor
            val radius = when {
                isEndpoint -> 6.5.dp.toPx()
                isOutsideSegment -> 3.5.dp.toPx()
                else -> 4.5.dp.toPx()
            }
            drawCircle(color = dotColor, radius = radius, center = Offset(cx, cy))
            if (isDestination || (!isPassed && !isOrigin && !isOutsideSegment)) {
                drawCircle(color = containerColor, radius = radius * 0.45f, center = Offset(cx, cy))
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stop.station.name,
                    style = if (isEndpoint) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isEndpoint) FontWeight.Bold else FontWeight.Medium,
                    color = nameColor,
                    textDecoration = if (isCancelled) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                (rl100Override?.takeIf { it.isNotBlank() } ?: stop.station.rl100?.takeIf { it.isNotBlank() })?.let { rl100 ->
                    StopoverChip(label = rl100, isPrimary = false)
                }
                if (isOrigin) {
                    StopoverChip(label = stringResource(id = R.string.boarding_station), isPrimary = true)
                }
                if (isDestination) {
                    StopoverChip(label = stringResource(id = R.string.itinerary_alighting), isPrimary = true)
                }
            }
            Platform(
                planned = platformPlanned,
                real = platformReal,
                isCancelled = isCancelled
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = getLocalTimeString(displayedTime),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isEndpoint) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = timeColor,
                textDecoration = if (isCancelled) TextDecoration.LineThrough else TextDecoration.None
            )
            if (isCancelled) {
                Box(
                    modifier = Modifier
                        .background(
                            color = if (isDark) AlertRedDark else AlertRedLight,
                            shape = RoundedCornerShape(5.dp)
                        )
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.cancelled),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            } else if (delayMinutes != 0L && !isOutsideSegment) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = getLocalTimeString(plannedTime),
                        style = MaterialTheme.typography.labelSmall,
                        textDecoration = TextDecoration.LineThrough,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .background(
                                color = when {
                                    isEarly -> if (isDark) EarlyBlueDark else EarlyBlueLight
                                    delayMinutes > 5L -> if (isDark) AlertRedDark else AlertRedLight
                                    else -> MinorDelayPillBg
                                },
                                shape = RoundedCornerShape(5.dp)
                            )
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (isEarly) delayMinutes.toString() else "+$delayMinutes",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp),
                            fontWeight = FontWeight.Bold,
                            color = if (isEarly || delayMinutes > 5L) Color.White else MinorDelayPillFg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StopoverChip(label: String, isPrimary: Boolean) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        val baseStyle = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.sp,
            lineHeight = 12.sp
        )
        Text(
            text = label,
            style = if (isPrimary) baseStyle else baseStyle.copy(fontFamily = FontFamily.Monospace),
            fontWeight = FontWeight.Bold,
            color = if (isPrimary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
        )
    }
}

@Composable
private fun EventDetailV2Card(
    event: EventV2,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasUrl = !event.url.isNullOrBlank()
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val subtitleParts = remember(event) {
        buildList {
            event.hashtag?.takeIf { it.isNotBlank() }?.let { tag ->
                add(if (tag.startsWith("#")) tag else "#$tag")
            }
            val startStr = event.begin?.let { runCatching { LocalDate.parse(it).format(dateFormatter) }.getOrNull() ?: it }
            val endStr = event.end?.let { runCatching { LocalDate.parse(it).format(dateFormatter) }.getOrNull() ?: it }
            if (startStr != null) {
                add(if (endStr == null || startStr == endStr) startStr else "$startStr – $endStr")
            }
            val placeOrHost = event.station?.name?.takeIf { it.isNotBlank() }
                ?: event.host?.takeIf { it.isNotBlank() }
            if (placeOrHost != null) add(placeOrHost)
        }
    }

    EventCardSurface(
        title = event.name,
        subtitle = subtitleParts.joinToString(" · "),
        hasUrl = hasUrl,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
private fun EventDetailCard(
    event: Event,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasUrl = !event.url.isNullOrBlank()
    val subtitleParts = remember(event) {
        buildList {
            event.hashtag?.takeIf { it.isNotBlank() }?.let { tag ->
                add(if (tag.startsWith("#")) tag else "#$tag")
            }
            val startDate = getLocalDateString(event.begin)
            val endDate = getLocalDateString(event.end)
            add(if (startDate == endDate) startDate else "$startDate – $endDate")
            val placeOrHost = event.station?.name?.takeIf { it.isNotBlank() }
                ?: event.host?.takeIf { it.isNotBlank() }
            if (placeOrHost != null) add(placeOrHost)
        }
    }

    EventCardSurface(
        title = event.name,
        subtitle = subtitleParts.joinToString(" · "),
        hasUrl = hasUrl,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
private fun EventCardSurface(
    title: String,
    subtitle: String,
    hasUrl: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (hasUrl) Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick) else Modifier
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondary
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_calendar),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (hasUrl) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusLikes(
    likes: Int,
    likeUsers: List<User>,
    isTraewelldroidCheckIn: Boolean,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    userSelected: (String, Boolean, Boolean) -> Unit = { _, _, _ -> }
) {
    val view = LocalView.current
    var cardExpanded by remember { mutableStateOf(false) }
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer

    Surface(
        shape = shape,
        color = surfaceColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = likeUsers.isNotEmpty()) {
                        cardExpanded = !cardExpanded
                        view.performToggleHaptic(cardExpanded)
                    }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    painter = painterResource(
                        id = if (isTraewelldroidCheckIn) R.drawable.ic_heart_filled else R.drawable.ic_faved
                    ),
                    contentDescription = null,
                    tint = if (isTraewelldroidCheckIn) HeartRed else StarYellow,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(id = R.string.likes, likes),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (!cardExpanded && likeUsers.isNotEmpty()) {
                    UserAvatarStack(
                        entries = likeUsers.take(3).map { it.username to it.avatarUrl },
                        extraCount = (likes - likeUsers.take(3).size).coerceAtLeast(0),
                        borderColor = surfaceColor
                    )
                }
                if (likeUsers.isNotEmpty()) {
                    AnimatedContent(cardExpanded, label = "LikesChevron") { expanded ->
                        Icon(
                            painter = painterResource(
                                id = if (expanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more
                            ),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            AnimatedVisibility(cardExpanded && likeUsers.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        likeUsers.forEach { user ->
                            Liker(
                                user = user,
                                modifier = Modifier.fillMaxWidth(),
                                userSelected = userSelected
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Liker(
    user: User,
    modifier: Modifier = Modifier,
    userSelected: (String, Boolean, Boolean) -> Unit = { _, _, _ -> }
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { userSelected(user.username, user.privateProfile, user.following) }
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            ProfilePicture(
                user = user,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = "@${user.username}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            painter = painterResource(id = R.drawable.ic_arrow_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun CoTravellers(
    coTravellers: List<Status>,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    statusSelected: (Int) -> Unit = { }
) {
    val view = LocalView.current
    var cardExpanded by remember { mutableStateOf(false) }
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer
    val subtitle = remember(coTravellers) {
        val destinations = coTravellers.map { it.journey.destination.station.name }.distinct()
        val firstOrigin = coTravellers.firstOrNull()?.journey?.origin?.station?.name
        if (firstOrigin != null && destinations.isNotEmpty()) {
            "$firstOrigin → ${destinations.take(2).joinToString(" / ")}"
        } else {
            ""
        }
    }

    Surface(
        shape = shape,
        color = surfaceColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        cardExpanded = !cardExpanded
                        view.performToggleHaptic(cardExpanded)
                    }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_group),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.co_travellers_count, coTravellers.size),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!cardExpanded) {
                    UserAvatarStack(
                        entries = coTravellers.take(3).map { it.user.username to it.user.avatarUrl },
                        extraCount = (coTravellers.size - 3).coerceAtLeast(0),
                        borderColor = surfaceColor
                    )
                }
                AnimatedContent(cardExpanded, label = "CoTravellersChevron") { expanded ->
                    Icon(
                        painter = painterResource(
                            id = if (expanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more
                        ),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            AnimatedVisibility(cardExpanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.co_traveller_visibility_restriction),
                            modifier = Modifier.padding(bottom = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        coTravellers.forEach { travellerStatus ->
                            CoTraveller(
                                status = travellerStatus,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { statusSelected(travellerStatus.id) }
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserAvatarStack(
    entries: List<Pair<String, String?>>,
    extraCount: Int,
    borderColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((-6).dp)
    ) {
        entries.forEach { entry ->
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, borderColor, CircleShape)
            ) {
                ProfilePicture(
                    name = entry.first,
                    url = entry.second.orEmpty(),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        if (extraCount > 0) {
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "+$extraCount",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MetadataFooterCard(
    status: Status,
    statusV2: StatusV2?,
    trip: Trip?,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var expanded by remember { mutableStateOf(false) }
    val operatorName = statusV2?.trip?.operator?.name?.takeIf { it.isNotBlank() }
        ?: status.journey.operator?.name?.takeIf { it.isNotBlank() }
    val clientName = statusV2?.client?.name?.takeIf { it.isNotBlank() }
        ?: status.client?.name?.takeIf { it.isNotBlank() }
        ?: "Träwelling"
    val isTraewelldroidCheckIn = statusV2?.isTraewelldroidCheckIn ?: status.isTraewelldroidCheckIn
    val dataSource = statusV2?.trip?.dataSource ?: status.journey.dataSource ?: trip?.dataSource
    val feedName = statusV2?.trip?.feed?.takeIf { it.isNotBlank() }
        ?: dataSource?.id?.takeIf { it.isNotBlank() }
    val routeId = statusV2?.trip?.routeId?.takeIf { it.isNotBlank() }
    val sourceTripId = statusV2?.trip?.sourceTripId?.takeIf { it.isNotBlank() }
    val summary = remember(operatorName, clientName) {
        listOfNotNull(
            operatorName,
            clientName
        ).joinToString(" · ")
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        expanded = !expanded
                        view.performToggleHaptic(expanded)
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isTraewelldroidCheckIn) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_logo),
                            contentDescription = "Träwelldroid",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(16.dp)
                        )
                    }
                } else {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_info),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                AnimatedContent(expanded, label = "MetadataChevron") { isExpanded ->
                    Icon(
                        painter = painterResource(
                            id = if (isExpanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more
                        ),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (operatorName != null) {
                            MetadataDetailRow(
                                label = stringResource(id = R.string.metadata_operator),
                                value = operatorName
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(id = R.string.metadata_checked_in_with),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isTraewelldroidCheckIn) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_logo),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = clientName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        if (feedName != null) {
                            MetadataDetailRow(
                                label = stringResource(id = R.string.metadata_data_source),
                                value = feedName,
                                monospace = true
                            )
                        }
                        if (routeId != null) {
                            MetadataDetailRow(
                                label = stringResource(id = R.string.metadata_route_id),
                                value = routeId,
                                monospace = true
                            )
                        }
                        if (sourceTripId != null) {
                            MetadataDetailRow(
                                label = stringResource(id = R.string.metadata_source_trip_id),
                                value = sourceTripId,
                                monospace = true
                            )
                        }
                        dataSource?.attribution?.takeIf { it.isNotBlank() }?.let { attribution ->
                            Text(
                                text = attribution,
                                style = MaterialTheme.typography.labelSmall,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetadataDetailRow(
    label: String,
    value: String,
    monospace: Boolean = false
) {
    val valueStyle = if (monospace) {
        MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace)
    } else {
        MaterialTheme.typography.labelMedium
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = valueStyle,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun FloatingActionToolbar(
    isOwnStatus: Boolean,
    showBahnExpert: Boolean,
    showTransitous: Boolean,
    onBahnExpertClick: () -> Unit,
    onTransitousClick: () -> Unit,
    onPrimaryActionClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBahnExpert && showTransitous) {
                val density = LocalDensity.current
                val gapPx = with(density) { 12.dp.roundToPx() }
                val edgeMarginPx = with(density) { 12.dp.roundToPx() }
                val popupPositionProvider = remember(gapPx, edgeMarginPx) {
                    object : PopupPositionProvider {
                        override fun calculatePosition(
                            anchorBounds: IntRect,
                            windowSize: IntSize,
                            layoutDirection: LayoutDirection,
                            popupContentSize: IntSize
                        ): IntOffset {
                            val centeredX = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
                            val maxX = (windowSize.width - popupContentSize.width - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                            val x = centeredX.coerceIn(edgeMarginPx, maxX)
                            val y = (anchorBounds.top - popupContentSize.height - gapPx).coerceAtLeast(edgeMarginPx)
                            return IntOffset(x, y)
                        }
                    }
                }
                SplitButtonLayout(
                    leadingButton = {
                        SplitButtonDefaults.TonalLeadingButton(
                            onClick = onBahnExpertClick,
                            contentPadding = PaddingValues(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_train),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(id = R.string.bahn_expert_short))
                        }
                    },
                    trailingButton = {
                        Box {
                            SplitButtonDefaults.TonalTrailingButton(
                                checked = menuExpanded,
                                onCheckedChange = { menuExpanded = it },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                val rotation by animateFloatAsState(
                                    targetValue = if (menuExpanded) 180f else 0f,
                                    label = "SplitButtonArrowRotation"
                                )
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_expand_more),
                                    contentDescription = stringResource(id = R.string.open_with_transitous),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .graphicsLayer { rotationZ = rotation }
                                )
                            }
                            if (menuExpanded) {
                                Popup(
                                    popupPositionProvider = popupPositionProvider,
                                    onDismissRequest = { menuExpanded = false },
                                    properties = PopupProperties(focusable = true)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        shadowElevation = 6.dp,
                                        onClick = {
                                            menuExpanded = false
                                            onTransitousClick()
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_route),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = stringResource(id = R.string.transitous_short),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                )
            } else if (showBahnExpert) {
                FilledTonalButton(
                    onClick = onBahnExpertClick,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_train),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(id = R.string.bahn_expert_short))
                }
            } else if (showTransitous) {
                FilledTonalButton(
                    onClick = onTransitousClick,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_route),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(id = R.string.transitous_short))
                }
            }
            FilledIconButton(
                onClick = onPrimaryActionClick,
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    painter = painterResource(
                        id = if (isOwnStatus) R.drawable.ic_edit else R.drawable.ic_also_check_in
                    ),
                    contentDescription = stringResource(
                        id = if (isOwnStatus) R.string.title_edit else R.string.title_also_check_in
                    ),
                    modifier = Modifier.size(20.dp)
                )
            }
            if (isOwnStatus) {
                FilledTonalIconButton(
                    onClick = onShareClick,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_share),
                        contentDescription = stringResource(id = R.string.title_share),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressiveDetailSectionEntrance(
    index: Int,
    isPreview: Boolean,
    content: @Composable () -> Unit
) {
    val motionScheme = MaterialTheme.motionScheme
    val spatialSpec = motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()
    val slideScaleProgress = remember { Animatable(if (isPreview) 1f else 0f) }
    val alphaProgress = remember { Animatable(if (isPreview) 1f else 0f) }
    val translateOffsetPx = with(LocalDensity.current) { 28.dp.toPx() }

    LaunchedEffect(Unit) {
        if (!isPreview) {
            delay((index.coerceAtMost(8) * 35).milliseconds)
            launch { alphaProgress.animateTo(1f, effectsSpec) }
            launch { slideScaleProgress.animateTo(1f, spatialSpec) }
        }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            val spatial = slideScaleProgress.value
            alpha = alphaProgress.value.coerceIn(0f, 1f)
            translationY = (1f - spatial) * translateOffsetPx
            val scale = 0.96f + 0.04f * spatial
            scaleX = scale
            scaleY = scale
        }
    ) {
        content()
    }
}

private fun calculateAverageSpeedKmh(distanceMeters: Int, durationMinutes: Int): Int? {
    if (distanceMeters <= 0 || durationMinutes <= 0) return null
    return ((distanceMeters / 1000.0) / (durationMinutes / 60.0)).roundToInt()
}

private fun openExternalUrl(context: Context, url: String) {
    val intent = CustomTabsIntent.Builder()
        .setShowTitle(false)
        .build()
    intent.launchUrl(context, url.toUri())
}

@Preview(name = "StatusDetail Light", locale = "de-rDE")
@Preview(name = "StatusDetail Dark", locale = "de-rDE", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun StatusDetailPreview() {
    MainTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            StatusDetail(
                modifier = Modifier.fillMaxWidth(),
                statusId = 1117900,
                joinConnection = { }
            )
        }
    }
}
