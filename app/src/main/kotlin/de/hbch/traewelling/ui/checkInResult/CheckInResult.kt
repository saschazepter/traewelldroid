package de.hbch.traewelling.ui.checkInResult

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jcloquell.androidsecurestorage.SecureStorage
import de.hbch.traewelling.R
import de.hbch.traewelling.api.ApiError
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.models.status.StatusBusiness
import de.hbch.traewelling.api.models.status.StatusVisibility
import de.hbch.traewelling.logging.Logger
import de.hbch.traewelling.providers.checkin.CheckInResult
import de.hbch.traewelling.shared.CheckInViewModel
import de.hbch.traewelling.shared.LoggedInUserViewModel
import de.hbch.traewelling.shared.SharedValues
import de.hbch.traewelling.theme.AppTypography
import de.hbch.traewelling.theme.LineIconStyle
import de.hbch.traewelling.theme.MainTheme
import de.hbch.traewelling.theme.TraewelldroidDark
import de.hbch.traewelling.ui.composables.ApiErrorCard
import de.hbch.traewelling.ui.composables.ContentDialog
import de.hbch.traewelling.ui.composables.LineIcon
import de.hbch.traewelling.ui.composables.LineIconView
import de.hbch.traewelling.ui.composables.ProfilePicture
import de.hbch.traewelling.ui.composables.SharePicDialog
import de.hbch.traewelling.ui.include.status.getFormattedDistance
import de.hbch.traewelling.ui.user.getDurationString
import de.hbch.traewelling.util.ReviewRequest
import de.hbch.traewelling.util.colorFromHex
import de.hbch.traewelling.util.getLocalTimeString
import de.hbch.traewelling.util.getTravelTypeIcon
import de.hbch.traewelling.util.getTravelTypeString
import de.hbch.traewelling.util.performConfirmHaptic
import de.hbch.traewelling.util.performResultHaptic
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

private val SuccessContainerLight = Color(0xFFD7F2DC)
private val SuccessContainerDark = Color(0xFF163D22)
private val OnSuccessContainerLight = Color(0xFF0A4A1C)
private val OnSuccessContainerDark = Color(0xFF9DF0AE)

private val WarningContainerLight = Color(0xFFFFECCC)
private val WarningContainerDark = Color(0xFF46300A)
private val OnWarningContainerLight = Color(0xFF5C3500)
private val OnWarningContainerDark = Color(0xFFFFDC9C)

private val OnTimeLight = Color(0xFF147A2E)
private val OnTimeDark = Color(0xFF4ADE80)
private val MinorDelayTimeLight = Color(0xFFC65100)
private val MinorDelayTimeDark = Color(0xFFFFB74D)
private val MajorDelayTimeDark = Color(0xFFFF6B6B)
private val AlertRedLight = Color(0xFFB71C1C)

private val multicolorTravelIcons = setOf(
    R.drawable.ic_suburban,
    R.drawable.ic_subway,
    R.drawable.ic_tram,
    R.drawable.ic_bus,
)

private data class ResultCoTravellerItem(
    val statusId: Int,
    val username: String,
    val avatarUrl: String,
    val originName: String,
    val originTime: ZonedDateTime,
    val destinationName: String,
    val destinationTime: ZonedDateTime
)

private data class ResultTripSummary(
    val statusId: Int,
    @DrawableRes val travelTypeIcon: Int,
    @StringRes val travelTypeLabel: Int,
    val lineName: String,
    val journeyNumber: String?,
    val lineColor: String?,
    val textColor: String?,
    val tripDestination: String,
    val originName: String,
    val departurePlanned: ZonedDateTime,
    val departureReal: ZonedDateTime?,
    val destinationName: String,
    val arrivalPlanned: ZonedDateTime,
    val arrivalReal: ZonedDateTime?,
    val distanceMeters: Int,
    val durationMinutes: Int,
    val visibility: StatusVisibility,
    val business: StatusBusiness,
    val showPoints: Boolean,
    val points: Int?,
    @StringRes val pointReasonResId: Int?,
    val coTravellers: List<ResultCoTravellerItem>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckInResultView(
    checkInViewModel: CheckInViewModel,
    loggedInUserViewModel: LoggedInUserViewModel,
    modifier: Modifier = Modifier,
    onStatusSelected: (Int) -> Unit = { },
    onCheckInForced: () -> Unit = { },
    onFinish: () -> Unit = { },
    @Suppress("UNUSED_PARAMETER")
    onFloatingActionButtonChange: (Int, Int) -> Unit = { _, _ -> }
) {
    val view = LocalView.current
    val context = LocalContext.current
    val traewellingResponse = checkInViewModel.trwlCheckInResponse
    val travelynxResponse = checkInViewModel.travelynxCheckInResponse
    val loggedInUser by loggedInUserViewModel.loggedInUser.observeAsState()
    val showPoints = loggedInUser?.pointsEnabled != false

    val reviewRequest = remember { ReviewRequest() }
    var reviewRequested by remember { mutableStateOf(false) }
    var shareVisible by remember { mutableStateOf(false) }

    val checkInSuccessful =
        (traewellingResponse?.result == CheckInResult.SUCCESSFUL) ||
            (travelynxResponse?.result == CheckInResult.SUCCESSFUL)

    LaunchedEffect(checkInSuccessful) {
        view.performResultHaptic(checkInSuccessful)
    }

    LaunchedEffect(traewellingResponse?.result, reviewRequested) {
        if (traewellingResponse?.result == CheckInResult.SUCCESSFUL && !reviewRequested) {
            reviewRequested = true
            val checkInCount = SecureStorage(context)
                .getObject(SharedValues.SS_CHECK_IN_COUNT, Long::class.java) ?: 0L
            if (checkInCount.mod(10) == 2) {
                reviewRequest.request(
                    context,
                    Logger.getInstance()
                ) { }
            }
        }
    }

    val statusForShare = traewellingResponse?.data?.status
    if (shareVisible && statusForShare != null) {
        ContentDialog(
            onDismissRequest = { shareVisible = false }
        ) {
            SharePicDialog(
                status = statusForShare,
                loggedInUserMastodonUrl = loggedInUser?.mastodonUrl
            )
        }
    }

    val tripSummary = remember(traewellingResponse?.data, showPoints, checkInViewModel.tripDestination) {
        val data = traewellingResponse?.data ?: return@remember null
        val journey = data.status.journey
        ResultTripSummary(
            statusId = data.status.id,
            travelTypeIcon = getTravelTypeIcon(journey.travelType, journey.category),
            travelTypeLabel = getTravelTypeString(journey.travelType, journey.category),
            lineName = journey.line,
            journeyNumber = journey.manualJourneyNumber ?: journey.journeyNumber,
            lineColor = journey.lineColor,
            textColor = journey.textColor,
            tripDestination = checkInViewModel.tripDestination.ifBlank { journey.destination.station.name },
            originName = journey.origin.station.name,
            departurePlanned = journey.origin.departurePlanned,
            departureReal = journey.departureManual ?: journey.origin.departureReal,
            destinationName = journey.destination.station.name,
            arrivalPlanned = journey.destination.arrivalPlanned,
            arrivalReal = journey.arrivalManual ?: journey.destination.arrivalReal,
            distanceMeters = journey.distance,
            durationMinutes = journey.duration,
            visibility = data.status.visibility,
            business = data.status.business,
            showPoints = showPoints,
            points = data.points.points,
            pointReasonResId = data.points.calculation.safeReason.getExplanation(),
            coTravellers = data.coTravellers.map { co ->
                ResultCoTravellerItem(
                    statusId = co.id,
                    username = co.user.username,
                    avatarUrl = co.user.avatarUrl,
                    originName = co.journey.origin.station.name,
                    originTime = co.journey.departureManual
                        ?: co.journey.origin.departureReal
                        ?: co.journey.origin.departurePlanned,
                    destinationName = co.journey.destination.station.name,
                    destinationTime = co.journey.arrivalManual
                        ?: co.journey.destination.arrivalReal
                        ?: co.journey.destination.arrivalPlanned
                )
            }
        )
    }

    CheckInResultContent(
        modifier = modifier,
        trwlResult = traewellingResponse?.result,
        trwlError = traewellingResponse?.error,
        travelynxResult = travelynxResponse?.result,
        travelynxError = travelynxResponse?.error,
        tripSummary = tripSummary,
        fallbackLineName = checkInViewModel.lineName,
        fallbackLineColor = checkInViewModel.lineColor,
        fallbackTextColor = checkInViewModel.textColor,
        fallbackTripDestination = checkInViewModel.tripDestination.ifBlank { checkInViewModel.destination },
        fallbackTravelTypeIcon = getTravelTypeIcon(checkInViewModel.travelType, checkInViewModel.category),
        fallbackTravelTypeLabel = getTravelTypeString(checkInViewModel.travelType, checkInViewModel.category),
        onShareClick = {
            if (statusForShare != null) {
                shareVisible = true
            }
        },
        onStatusSelected = onStatusSelected,
        onCheckInForced = onCheckInForced,
        onFinish = onFinish
    )
}

@Composable
private fun CheckInResultContent(
    modifier: Modifier = Modifier,
    trwlResult: CheckInResult?,
    trwlError: ApiError?,
    travelynxResult: CheckInResult?,
    travelynxError: ApiError?,
    tripSummary: ResultTripSummary?,
    fallbackLineName: String = "",
    fallbackLineColor: String? = null,
    fallbackTextColor: String? = null,
    fallbackTripDestination: String = "",
    @DrawableRes fallbackTravelTypeIcon: Int = R.drawable.ic_train,
    @StringRes fallbackTravelTypeLabel: Int = R.string.product_type_train,
    onShareClick: () -> Unit = {},
    onStatusSelected: (Int) -> Unit = {},
    onCheckInForced: () -> Unit = {},
    onFinish: () -> Unit = {}
) {
    val isPreview = LocalInspectionMode.current
    val view = LocalView.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val scrollState = rememberScrollState()
    val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val hasTrwlSuccess = trwlResult == CheckInResult.SUCCESSFUL && tripSummary != null
    val hasAnySuccess = hasTrwlSuccess || travelynxResult == CheckInResult.SUCCESSFUL
    val lineAccentColor = remember(tripSummary?.lineColor, fallbackLineColor) {
        val hex = tripSummary?.lineColor ?: fallbackLineColor
        try {
            if (!hex.isNullOrBlank()) colorFromHex("#$hex") else null
        } catch (_: Exception) {
            null
        }
    } ?: MaterialTheme.colorScheme.primary

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(top = 8.dp, bottom = 108.dp + navigationBarsBottom),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (hasTrwlSuccess) {
                // Hero card with rotating scalloped badge and arrival time
                ExpressiveSectionEntrance(index = 0, isPreview = isPreview) {
                    SuccessArrivalHeroCard(
                        summary = tripSummary,
                        trwlResult = trwlResult,
                        travelynxResult = travelynxResult,
                        isDark = isDark,
                        isPreview = isPreview
                    )
                }

                // Point reason banner (only when points are enabled and a reason exists)
                if (tripSummary.showPoints && tripSummary.pointReasonResId != null) {
                    ExpressiveSectionEntrance(index = 1, isPreview = isPreview) {
                    PointReasonBanner(
                        reasonResId = tripSummary.pointReasonResId,
                        isDark = isDark
                    )
                    }
                }

                // Secondary travelynx error card if Träwelling succeeded but travelynx failed
                if (travelynxResult != null && travelynxResult != CheckInResult.SUCCESSFUL) {
                    ExpressiveSectionEntrance(index = 2, isPreview = isPreview) {
                        ProviderIssueCard(
                            providerName = "travelynx",
                            providerIconRes = R.drawable.ic_travelynx,
                            result = travelynxResult,
                            error = travelynxError,
                            fallbackErrorMessage = stringResource(id = R.string.please_use_website),
                            shape = RoundedCornerShape(24.dp),
                            isDark = isDark
                        )
                    }
                }

                // Route card (line context + Mini-Perlschnur)
                ExpressiveSectionEntrance(index = 2, isPreview = isPreview) {
                    ResultRouteCard(
                        summary = tripSummary,
                        lineAccentColor = lineAccentColor,
                        isPreview = isPreview
                    )
                }

                // Co-travellers ("Auch in deiner Verbindung") — Option 2 Mini-Perlschnur
                if (tripSummary.coTravellers.isNotEmpty()) {
                    ExpressiveSectionEntrance(index = 3, isPreview = isPreview) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(
                                    id = R.string.co_travellers_count_header,
                                    tripSummary.coTravellers.size
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                tripSummary.coTravellers.forEachIndexed { index, item ->
                                    CoTravellerRouteCard(
                                        item = item,
                                        lineAccentColor = lineAccentColor,
                                        shape = segmentedShape(index, tripSummary.coTravellers.lastIndex),
                                        isPreview = isPreview
                                    ) {
                                        onStatusSelected(item.statusId)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Conflict / Error / travelynx-only flow
                val hasIssue = (trwlResult != null && trwlResult != CheckInResult.SUCCESSFUL) ||
                    (travelynxResult != null && travelynxResult != CheckInResult.SUCCESSFUL)
                val isConflictOnly = trwlResult == CheckInResult.CONFLICTED &&
                    (travelynxResult == null || travelynxResult == CheckInResult.SUCCESSFUL)

                ExpressiveSectionEntrance(index = 0, isPreview = isPreview) {
                    IssueHeader(
                        lineName = fallbackLineName,
                        lineColor = fallbackLineColor,
                        textColor = fallbackTextColor,
                        tripDestination = fallbackTripDestination,
                        travelTypeIcon = fallbackTravelTypeIcon,
                        travelTypeLabel = fallbackTravelTypeLabel,
                        title = when {
                            hasIssue -> stringResource(id = R.string.action_required)
                            hasAnySuccess -> stringResource(id = R.string.check_in_successful)
                            else -> stringResource(id = R.string.check_in_failure)
                        },
                        subtitle = when {
                            isConflictOnly -> stringResource(id = R.string.check_in_conflict)
                            hasIssue -> stringResource(id = R.string.check_in_partial_failure)
                            else -> null
                        },
                        badgeType = when {
                            hasAnySuccess && !hasIssue -> HeaderBadgeType.SUCCESS
                            trwlResult == CheckInResult.CONFLICTED -> HeaderBadgeType.WARNING
                            else -> HeaderBadgeType.ERROR
                        },
                        isDark = isDark,
                        isPreview = isPreview
                    )
                }

                val providerCards = buildList {
                    if (trwlResult != null) add("trwl")
                    if (travelynxResult != null) add("travelynx")
                }

                if (providerCards.isNotEmpty()) {
                    ExpressiveSectionEntrance(index = 1, isPreview = isPreview) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            providerCards.forEachIndexed { index, key ->
                                val shape = segmentedShape(index, providerCards.lastIndex)
                                if (key == "trwl" && trwlResult != null) {
                                    ProviderIssueCard(
                                        providerName = "Träwelling",
                                        providerIconRes = R.drawable.ic_trwl,
                                        result = trwlResult,
                                        error = trwlError,
                                        fallbackErrorMessage = stringResource(id = R.string.check_in_failure),
                                        shape = shape,
                                        isDark = isDark,
                                        onForceCheckIn = if (trwlResult == CheckInResult.CONFLICTED) {
                                            {
                                                view.performConfirmHaptic()
                                                onCheckInForced()
                                            }
                                        } else {
                                            null
                                        }
                                    )
                                } else if (key == "travelynx" && travelynxResult != null) {
                                    ProviderIssueCard(
                                        providerName = "travelynx",
                                        providerIconRes = R.drawable.ic_travelynx,
                                        result = travelynxResult,
                                        error = travelynxError,
                                        fallbackErrorMessage = stringResource(id = R.string.please_use_website),
                                        shape = shape,
                                        isDark = isDark
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom actions: HorizontalFloatingToolbar on success, Abort button on issue
        if (hasTrwlSuccess) {
            HorizontalFloatingToolbar(
                expanded = true,
                colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp),
                floatingActionButton = {
                    FloatingToolbarDefaults.VibrantFloatingActionButton(
                        onClick = {
                            view.performConfirmHaptic()
                            onFinish()
                        }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_check),
                            contentDescription = stringResource(id = R.string.finish)
                        )
                    }
                }
            ) {
                IconButton(
                    onClick = onShareClick,
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_share),
                        contentDescription = stringResource(id = R.string.title_share)
                    )
                }
                IconButton(
                    onClick = { onStatusSelected(tripSummary.statusId) },
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_route),
                        contentDescription = stringResource(id = R.string.open_status)
                    )
                }
            }
        } else {
            FilledTonalButton(
                onClick = onFinish,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 16.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp)
                    .height(56.dp)
            ) {
                Icon(
                    painter = painterResource(
                        id = if (hasAnySuccess) R.drawable.ic_check else R.drawable.ic_close
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        id = if (hasAnySuccess) R.string.finish else R.string.abort
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SuccessArrivalHeroCard(
    summary: ResultTripSummary,
    trwlResult: CheckInResult,
    travelynxResult: CheckInResult?,
    isDark: Boolean,
    isPreview: Boolean
) {
    val effectiveArrival = summary.arrivalReal ?: summary.arrivalPlanned
    val averageSpeedKmh = remember(summary.distanceMeters, summary.durationMinutes) {
        if (summary.durationMinutes > 0 && summary.distanceMeters > 0) {
            ((summary.distanceMeters / 1000.0) / (summary.durationMinutes / 60.0)).roundToInt()
        } else {
            null
        }
    }

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedSuccessScallopedBadge(
                containerColor = if (isDark) OnTimeDark else OnTimeLight,
                iconTint = if (isDark) OnSuccessContainerLight else Color.White,
                isPreview = isPreview,
                modifier = Modifier.size(72.dp),
                iconSize = 34.dp
            )

            Text(
                text = stringResource(id = R.string.check_in_successful),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(id = R.string.arrival_at_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                Text(
                    text = getLocalTimeString(effectiveArrival),
                    fontSize = 46.sp,
                    lineHeight = 48.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = punctualityTimeColor(
                        planned = summary.arrivalPlanned,
                        real = summary.arrivalReal,
                        isDark = isDark,
                        fallbackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HeroStatPill(
                    text = getFormattedDistance(summary.distanceMeters),
                    iconRes = R.drawable.ic_navigation
                )
                HeroStatPill(
                    text = getDurationString(summary.durationMinutes),
                    iconRes = R.drawable.ic_travel_time
                )
                if (averageSpeedKmh != null && averageSpeedKmh > 0) {
                    HeroStatPill(
                        text = stringResource(id = R.string.display_average_speed_rounded, averageSpeedKmh),
                        iconRes = R.drawable.ic_speed
                    )
                }
                if (summary.showPoints && summary.points != null) {
                    HeroStatPill(
                        text = stringResource(id = R.string.points_short, summary.points),
                        iconRes = R.drawable.ic_score
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProviderStatusChip(
                    label = "Träwelling",
                    result = trwlResult,
                    isDark = isDark
                )
                travelynxResult?.let { result ->
                    ProviderStatusChip(
                        label = "travelynx",
                        result = result,
                        isDark = isDark
                    )
                }
            }
        }
    }
}

@Composable
private fun PointReasonBanner(
    @StringRes reasonResId: Int,
    isDark: Boolean
) {
    val bg = if (isDark) WarningContainerDark else WarningContainerLight
    val fg = if (isDark) OnWarningContainerDark else OnWarningContainerLight

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_info),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(id = reasonResId),
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ResultRouteCard(
    summary: ResultTripSummary,
    lineAccentColor: Color,
    isPreview: Boolean
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Surface(
            shape = segmentedShape(0, 1),
            color = surfaceColor,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TravelTypeBadgeIcon(
                    iconRes = summary.travelTypeIcon,
                    contentDescription = stringResource(summary.travelTypeLabel),
                    monochromeTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                if (isPreview) {
                    LineIconView(
                        lineName = summary.lineName,
                        lineColorString = summary.lineColor,
                        textColorString = summary.textColor,
                        defaultTextStyle = MaterialTheme.typography.titleMedium,
                        textStyle = LineIconStyle.copy(fontSize = 15.sp, lineHeight = 19.sp),
                        pillPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp)
                    )
                } else {
                    LineIcon(
                        lineName = summary.lineName,
                        journeyNumber = summary.journeyNumber,
                        lineColorString = summary.lineColor,
                        textColorString = summary.textColor,
                        defaultTextStyle = MaterialTheme.typography.titleMedium,
                        textStyle = LineIconStyle.copy(fontSize = 15.sp, lineHeight = 19.sp),
                        pillPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = summary.tripDestination,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(id = summary.business.icon),
                        contentDescription = stringResource(id = summary.business.title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Icon(
                        painter = painterResource(id = summary.visibility.icon),
                        contentDescription = stringResource(id = summary.visibility.title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Surface(
            shape = segmentedShape(1, 1),
            color = surfaceColor,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .widthIn(min = 52.dp)
                        .fillMaxHeight()
                ) {
                    RouteStopTimeText(
                        planned = summary.departurePlanned,
                        real = summary.departureReal
                    )
                    Spacer(Modifier.height(10.dp))
                    RouteStopTimeText(
                        planned = summary.arrivalPlanned,
                        real = summary.arrivalReal
                    )
                }
                Spacer(Modifier.width(10.dp))
                Canvas(
                    modifier = Modifier
                        .width(20.dp)
                        .fillMaxHeight()
                ) {
                    val cx = size.width / 2f
                    val topY = 10.dp.toPx()
                    val botY = (size.height - 10.dp.toPx()).coerceAtLeast(topY + 12.dp.toPx())
                    drawLine(
                        color = lineAccentColor,
                        start = Offset(cx, topY),
                        end = Offset(cx, botY),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = lineAccentColor, radius = 7.dp.toPx(), center = Offset(cx, topY))
                    drawCircle(color = Color.White, radius = 2.8.dp.toPx(), center = Offset(cx, topY))
                    drawCircle(color = lineAccentColor, radius = 7.dp.toPx(), center = Offset(cx, botY))
                    drawCircle(color = surfaceColor, radius = 3.dp.toPx(), center = Offset(cx, botY))
                }
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = summary.originName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = summary.destinationName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CoTravellerRouteCard(
    item: ResultCoTravellerItem,
    lineAccentColor: Color,
    shape: RoundedCornerShape,
    isPreview: Boolean,
    onClick: () -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer

    Surface(
        shape = shape,
        color = surfaceColor,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isPreview) {
                    val initials = item.username.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                    val palette = listOf(
                        Color(0xFF5C6BC0),
                        Color(0xFF00897B),
                        Color(0xFF8E24AA),
                        Color(0xFFD81B60)
                    )
                    val color = palette[(item.statusId.coerceAtLeast(0)) % palette.size]
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(color),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    ProfilePicture(
                        name = item.username,
                        url = item.avatarUrl,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = "@${item.username}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp)
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Canvas(
                    modifier = Modifier
                        .width(14.dp)
                        .fillMaxHeight()
                ) {
                    val cx = size.width / 2f
                    val topY = 7.dp.toPx()
                    val botY = (size.height - 7.dp.toPx()).coerceAtLeast(topY + 8.dp.toPx())
                    drawLine(
                        color = lineAccentColor,
                        start = Offset(cx, topY),
                        end = Offset(cx, botY),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = lineAccentColor, radius = 4.dp.toPx(), center = Offset(cx, topY))
                    drawCircle(color = Color.White, radius = 1.6.dp.toPx(), center = Offset(cx, topY))
                    drawCircle(color = lineAccentColor, radius = 4.dp.toPx(), center = Offset(cx, botY))
                    drawCircle(color = surfaceColor, radius = 1.8.dp.toPx(), center = Offset(cx, botY))
                }
                Spacer(Modifier.width(8.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.originName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.destinationName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = getLocalTimeString(item.originTime),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = getLocalTimeString(item.destinationTime),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private enum class HeaderBadgeType { SUCCESS, WARNING, ERROR }

@Composable
private fun IssueHeader(
    lineName: String,
    lineColor: String?,
    textColor: String?,
    tripDestination: String,
    @DrawableRes travelTypeIcon: Int,
    @StringRes travelTypeLabel: Int,
    title: String,
    subtitle: String?,
    badgeType: HeaderBadgeType,
    isDark: Boolean,
    isPreview: Boolean
) {
    val badgeBg = when (badgeType) {
        HeaderBadgeType.SUCCESS -> if (isDark) SuccessContainerDark else SuccessContainerLight
        HeaderBadgeType.WARNING -> if (isDark) WarningContainerDark else WarningContainerLight
        HeaderBadgeType.ERROR -> MaterialTheme.colorScheme.errorContainer
    }
    val badgeFg = when (badgeType) {
        HeaderBadgeType.SUCCESS -> if (isDark) OnSuccessContainerDark else OnSuccessContainerLight
        HeaderBadgeType.WARNING -> if (isDark) OnWarningContainerDark else OnWarningContainerLight
        HeaderBadgeType.ERROR -> MaterialTheme.colorScheme.onErrorContainer
    }
    val badgeIcon = when (badgeType) {
        HeaderBadgeType.SUCCESS -> R.drawable.ic_check
        HeaderBadgeType.WARNING, HeaderBadgeType.ERROR -> R.drawable.ic_error
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (lineName.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TravelTypeBadgeIcon(
                        iconRes = travelTypeIcon,
                        contentDescription = stringResource(travelTypeLabel),
                        monochromeTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    if (isPreview) {
                        LineIconView(
                            lineName = lineName,
                            lineColorString = lineColor,
                            textColorString = textColor,
                            defaultTextStyle = MaterialTheme.typography.titleMedium,
                            textStyle = LineIconStyle.copy(fontSize = 15.sp, lineHeight = 19.sp),
                            pillPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp)
                        )
                    } else {
                        LineIcon(
                            lineName = lineName,
                            journeyNumber = null,
                            lineColorString = lineColor,
                            textColorString = textColor,
                            defaultTextStyle = MaterialTheme.typography.titleMedium,
                            textStyle = LineIconStyle.copy(fontSize = 15.sp, lineHeight = 19.sp),
                            pillPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (tripDestination.isNotBlank()) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_right),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tripDestination,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        AnimatedScallopedBadge(
            containerColor = badgeBg,
            iconRes = badgeIcon,
            iconTint = badgeFg,
            isPreview = isPreview,
            modifier = Modifier
                .padding(end = 2.dp)
                .size(54.dp),
            iconSize = 26.dp
        )
    }
}

@Composable
private fun ProviderIssueCard(
    providerName: String,
    @DrawableRes providerIconRes: Int,
    result: CheckInResult,
    error: ApiError?,
    fallbackErrorMessage: String,
    shape: RoundedCornerShape,
    isDark: Boolean,
    onForceCheckIn: (() -> Unit)? = null
) {
    val bg = when (result) {
        CheckInResult.SUCCESSFUL -> if (isDark) SuccessContainerDark else SuccessContainerLight
        CheckInResult.CONFLICTED -> if (isDark) WarningContainerDark else WarningContainerLight
        CheckInResult.ERROR -> MaterialTheme.colorScheme.errorContainer
    }
    val fg = when (result) {
        CheckInResult.SUCCESSFUL -> if (isDark) OnSuccessContainerDark else OnSuccessContainerLight
        CheckInResult.CONFLICTED -> if (isDark) OnWarningContainerDark else OnWarningContainerLight
        CheckInResult.ERROR -> MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(
        shape = shape,
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    painter = painterResource(id = providerIconRes),
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = providerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    modifier = Modifier.weight(1f)
                )
                ProviderStatusChip(
                    label = when (result) {
                        CheckInResult.SUCCESSFUL -> stringResource(id = R.string.done)
                        CheckInResult.CONFLICTED -> stringResource(id = R.string.status_conflict)
                        CheckInResult.ERROR -> stringResource(id = R.string.status_error)
                    },
                    result = result,
                    isDark = isDark
                )
            }

            when (result) {
                CheckInResult.SUCCESSFUL -> {
                    Text(
                        text = stringResource(id = R.string.check_in_successful),
                        style = MaterialTheme.typography.bodyMedium,
                        color = fg
                    )
                }
                CheckInResult.CONFLICTED -> {
                    Text(
                        text = stringResource(id = R.string.check_in_conflict),
                        style = MaterialTheme.typography.bodyMedium,
                        color = fg
                    )
                    if (onForceCheckIn != null) {
                        Button(
                            onClick = onForceCheckIn,
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = fg,
                                contentColor = bg
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_check_in),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(id = R.string.force_check_in),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                CheckInResult.ERROR -> {
                    if (error != null) {
                        ApiErrorCard(
                            error = error,
                            generalMessage = fallbackErrorMessage
                        )
                    } else {
                        Text(
                            text = fallbackErrorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = fg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderStatusChip(
    label: String,
    result: CheckInResult,
    isDark: Boolean
) {
    val bg = when (result) {
        CheckInResult.SUCCESSFUL -> if (isDark) SuccessContainerDark else SuccessContainerLight
        CheckInResult.CONFLICTED -> (if (isDark) OnWarningContainerDark else OnWarningContainerLight).copy(alpha = 0.14f)
        CheckInResult.ERROR -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
    }
    val fg = when (result) {
        CheckInResult.SUCCESSFUL -> if (isDark) OnSuccessContainerDark else OnSuccessContainerLight
        CheckInResult.CONFLICTED -> if (isDark) OnWarningContainerDark else OnWarningContainerLight
        CheckInResult.ERROR -> MaterialTheme.colorScheme.error
    }
    val iconRes = when (result) {
        CheckInResult.SUCCESSFUL -> R.drawable.ic_check
        CheckInResult.CONFLICTED -> R.drawable.ic_error
        CheckInResult.ERROR -> R.drawable.ic_close
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg
            )
        }
    }
}

@Composable
private fun HeroStatPill(
    text: String,
    @DrawableRes iconRes: Int
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

private fun buildScallopedPath(
    cx: Float,
    cy: Float,
    baseR: Float,
    amp: Float,
    lobes: Int,
    steps: Int = 140
): Path {
    val path = Path()
    for (i in 0..steps) {
        val angle = 2.0 * PI * i / steps
        val r = baseR + amp * cos(lobes * angle).toFloat()
        val x = cx + r * cos(angle).toFloat()
        val y = cy + r * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * Celebration badge for a successful check-in:
 * 1. Zooms in with an expressive bigger/smaller bounce
 * 2. Fires a single stroke pulse ring, draws the checkmark path, and seamlessly flows
 *    into the gentle continuous rotation right as the rebound springs back—with no pause.
 */
@Composable
private fun AnimatedSuccessScallopedBadge(
    containerColor: Color,
    iconTint: Color,
    isPreview: Boolean,
    modifier: Modifier = Modifier,
    iconSize: androidx.compose.ui.unit.Dp = 34.dp,
    lobes: Int = 10
) {
    val scale = remember { Animatable(if (isPreview) 1f else 0f) }
    val lobeAmplitudeFactor = remember { Animatable(if (isPreview) 0.06f else 0.015f) }
    val pulseProgress = remember { Animatable(if (isPreview) 1f else 0f) }
    val checkProgress = remember { Animatable(if (isPreview) 1f else 0f) }
    var rotationStarted by remember { mutableStateOf(false) }

    LaunchedEffect(isPreview) {
        if (isPreview) return@LaunchedEffect

        delay(80.milliseconds)

        // Phase 1: zoom in
        coroutineScope {
            launch {
                scale.animateTo(
                    targetValue = 1.18f,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                )
            }
            launch {
                lobeAmplitudeFactor.animateTo(
                    targetValue = 0.082f,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                )
            }
        }

        // Phase 2: outward pulse ring, self-drawing checkmark, and rebound bounce
        launch {
            pulseProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(60.milliseconds)
            checkProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }
        launch {
            lobeAmplitudeFactor.animateTo(
                targetValue = 0.06f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        scale.animateTo(
            targetValue = 0.92f,
            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
        )

        // Start continuous rotation
        rotationStarted = true
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    val idleRotation = if (isPreview) {
        16f
    } else if (rotationStarted) {
        val infiniteTransition = rememberInfiniteTransition(label = "successBadgeIdleRotation")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "successScallopRotation"
        )
        animated
    } else {
        0f
    }

    val fullCheckPath = remember { Path() }
    val drawnCheckPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Outward stroke pulse ring (kept unclipped so it never shifts sibling layout)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val progress = pulseProgress.value
            if (progress in 0.001f..0.999f) {
                val baseR = size.minDimension * 0.44f
                val ringRadius = baseR * (1f + 0.52f * progress)
                val ringAlpha = (1f - progress) * 0.55f
                val strokeWidth = (3.dp.toPx() * (1f - 0.65f * progress)).coerceAtLeast(1f)
                drawCircle(
                    color = containerColor.copy(alpha = ringAlpha),
                    radius = ringRadius,
                    style = Stroke(width = strokeWidth)
                )
            }
        }

        // Scalloped shape with zoom/bounce, lobe morphing, and delayed rotation
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = idleRotation }
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val baseR = size.minDimension * 0.41f
                val amp = size.minDimension * lobeAmplitudeFactor.value
                val path = buildScallopedPath(
                    cx = cx,
                    cy = cy,
                    baseR = baseR,
                    amp = amp,
                    lobes = lobes
                )
                drawPath(path, color = containerColor)
            }

            // Self-drawing checkmark kept crisp and upright
            Canvas(modifier = Modifier.size(iconSize)) {
                val progress = checkProgress.value
                if (progress > 0f) {
                    val w = size.width
                    val h = size.height
                    fullCheckPath.reset()
                    fullCheckPath.moveTo(w * 0.18f, h * 0.52f)
                    fullCheckPath.lineTo(w * 0.40f, h * 0.74f)
                    fullCheckPath.lineTo(w * 0.82f, h * 0.28f)

                    pathMeasure.setPath(fullCheckPath, forceClosed = false)
                    drawnCheckPath.reset()
                    pathMeasure.getSegment(
                        startDistance = 0f,
                        stopDistance = pathMeasure.length * progress,
                        destination = drawnCheckPath,
                        startWithMoveTo = true
                    )

                    drawPath(
                        path = drawnCheckPath,
                        color = iconTint,
                        style = Stroke(
                            width = w * 0.115f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }
    }
}

/**
 * Animated scalloped Material 3 Expressive badge.
 * Only the outer scalloped shape rotates gently (and pops in via expressive spring motion),
 * keeping the centered icon crisp and upright.
 */
@Composable
private fun AnimatedScallopedBadge(
    containerColor: Color,
    @DrawableRes iconRes: Int,
    iconTint: Color,
    isPreview: Boolean,
    modifier: Modifier = Modifier,
    iconSize: androidx.compose.ui.unit.Dp = 32.dp,
    lobes: Int = 10
) {
    val scale = remember { Animatable(if (isPreview) 1f else 0.55f) }
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    LaunchedEffect(Unit) {
        if (!isPreview) {
            scale.animateTo(1f, spatialSpec)
        }
    }

    val rotation = if (isPreview) {
        16f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "resultBadgeRotation")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "scallopRotation"
        )
        animated
    }

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation }
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseR = size.minDimension * 0.41f
            val amp = size.minDimension * 0.06f
            val path = buildScallopedPath(
                cx = cx,
                cy = cy,
                baseR = baseR,
                amp = amp,
                lobes = lobes
            )
            drawPath(path, color = containerColor)
        }
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

private fun punctualityTimeColor(
    planned: ZonedDateTime,
    real: ZonedDateTime?,
    isDark: Boolean,
    fallbackColor: Color
): Color {
    val delayMinutes = if (real != null) {
        Duration.between(planned, real).toMinutes()
    } else {
        0L
    }
    return when {
        delayMinutes > 5 -> if (isDark) MajorDelayTimeDark else AlertRedLight
        delayMinutes > 0 -> if (isDark) MinorDelayTimeDark else MinorDelayTimeLight
        real != null -> if (isDark) OnTimeDark else OnTimeLight
        else -> fallbackColor
    }
}

@Composable
private fun RouteStopTimeText(
    planned: ZonedDateTime,
    real: ZonedDateTime?
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val delayMinutes = if (real != null) {
        Duration.between(planned, real).toMinutes()
    } else {
        0L
    }
    val displayTime = real ?: planned
    val timeColor = punctualityTimeColor(
        planned = planned,
        real = real,
        isDark = isDark,
        fallbackColor = MaterialTheme.colorScheme.onSurface
    )

    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = getLocalTimeString(displayTime),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = timeColor
        )
        if (delayMinutes > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = getLocalTimeString(planned),
                    style = MaterialTheme.typography.labelSmall,
                    textDecoration = TextDecoration.LineThrough,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "+$delayMinutes",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = timeColor
                )
            }
        }
    }
}

@Composable
private fun TravelTypeBadgeIcon(
    @DrawableRes iconRes: Int,
    contentDescription: String?,
    monochromeTint: Color,
    modifier: Modifier = Modifier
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

@Composable
private fun ExpressiveSectionEntrance(
    index: Int,
    isPreview: Boolean,
    content: @Composable () -> Unit
) {
    val motionScheme = MaterialTheme.motionScheme
    val spatialSpec = motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()
    val slideScaleProgress = remember { Animatable(if (isPreview) 1f else 0f) }
    val alphaProgress = remember { Animatable(if (isPreview) 1f else 0f) }
    val translateOffsetPx = with(LocalDensity.current) { 24.dp.toPx() }

    LaunchedEffect(Unit) {
        if (!isPreview) {
            delay((index * 45).milliseconds)
            launch { alphaProgress.animateTo(1f, effectsSpec) }
            launch { slideScaleProgress.animateTo(1f, spatialSpec) }
        }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            val spatial = slideScaleProgress.value
            alpha = alphaProgress.value.coerceIn(0f, 1f)
            translationY = (1f - spatial) * translateOffsetPx
            val scale = 0.97f + 0.03f * spatial
            scaleX = scale
            scaleY = scale
        }
    ) {
        content()
    }
}

private fun segmentedShape(index: Int, lastIndex: Int): RoundedCornerShape = RoundedCornerShape(
    topStart = if (lastIndex <= 0 || index == 0) 24.dp else 6.dp,
    topEnd = if (lastIndex <= 0 || index == 0) 24.dp else 6.dp,
    bottomStart = if (lastIndex <= 0 || index == lastIndex) 24.dp else 6.dp,
    bottomEnd = if (lastIndex <= 0 || index == lastIndex) 24.dp else 6.dp
)

// Kept public because StatusDetail.kt reuses this row composable.
@Composable
fun CoTraveller(
    status: Status,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProfilePicture(
                name = status.user.username,
                url = status.user.avatarUrl,
                modifier = Modifier
                    .width(32.dp)
                    .height(32.dp)
            )
            Column {
                Text(
                    text = "@${status.user.username}",
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${status.journey.origin.station.name} → ${status.journey.destination.station.name}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            painter = painterResource(id = R.drawable.ic_select),
            contentDescription = null
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Previews
// ─────────────────────────────────────────────────────────────────────────────

private fun previewTripSummary(showPoints: Boolean): ResultTripSummary {
    val dep = ZonedDateTime.of(2026, 12, 19, 13, 20, 0, 0, ZoneId.systemDefault())
    val arr = ZonedDateTime.of(2026, 12, 19, 15, 42, 0, 0, ZoneId.systemDefault())
    return ResultTripSummary(
        statusId = 1,
        travelTypeIcon = R.drawable.ic_train,
        travelTypeLabel = R.string.product_type_train,
        lineName = "ICE 572",
        journeyNumber = "572",
        lineColor = "EC0016",
        textColor = "FFFFFF",
        tripDestination = "Hamburg-Altona",
        originName = "Frankfurt (Main) Hbf",
        departurePlanned = dep,
        departureReal = dep.plusMinutes(3),
        destinationName = "Kassel-Wilhelmshöhe",
        arrivalPlanned = arr,
        arrivalReal = arr.plusMinutes(7),
        distanceMeters = 212000,
        durationMinutes = 146,
        visibility = StatusVisibility.PUBLIC,
        business = StatusBusiness.COMMUTE,
        showPoints = showPoints,
        points = 98,
        pointReasonResId = if (showPoints) R.string.point_reason_good_enough else null,
        coTravellers = listOf(
            ResultCoTravellerItem(
                statusId = 0,
                username = "mira",
                avatarUrl = "",
                originName = "Frankfurt (Main) Hbf",
                originTime = dep.plusMinutes(3),
                destinationName = "Hamburg-Altona",
                destinationTime = arr.plusMinutes(90)
            ),
            ResultCoTravellerItem(
                statusId = 1,
                username = "lukas_rail",
                avatarUrl = "",
                originName = "Frankfurt (Main) Hbf",
                originTime = dep.plusMinutes(3),
                destinationName = "Göttingen",
                destinationTime = arr.plusMinutes(28)
            ),
            ResultCoTravellerItem(
                statusId = 2,
                username = "bahnfan92",
                avatarUrl = "",
                originName = "Mannheim Hbf",
                originTime = dep.minusMinutes(42),
                destinationName = "Kassel-Wilhelmshöhe",
                destinationTime = arr.plusMinutes(7)
            )
        )
    )
}

@Preview(name = "Ergebnis – Ankunft-Hero (Light)", device = Devices.PHONE, showSystemUi = false)
@Composable
private fun CheckInResultSuccessLightPreview() {
    MainTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CheckInResultContent(
                modifier = Modifier.padding(horizontal = 16.dp),
                trwlResult = CheckInResult.SUCCESSFUL,
                trwlError = null,
                travelynxResult = CheckInResult.SUCCESSFUL,
                travelynxError = null,
                tripSummary = previewTripSummary(showPoints = false)
            )
        }
    }
}

@Preview(name = "Ergebnis – Mit Punkten (Dark)", device = Devices.PHONE, showSystemUi = false)
@Composable
private fun CheckInResultSuccessPointsDarkPreview() {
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
            CheckInResultContent(
                modifier = Modifier.padding(horizontal = 16.dp),
                trwlResult = CheckInResult.SUCCESSFUL,
                trwlError = null,
                travelynxResult = CheckInResult.SUCCESSFUL,
                travelynxError = null,
                tripSummary = previewTripSummary(showPoints = true)
            )
        }
    }
}

@Preview(name = "Ergebnis – Konflikt & Fehler", device = Devices.PHONE, showSystemUi = false)
@Composable
private fun CheckInResultConflictErrorPreview() {
    MainTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CheckInResultContent(
                modifier = Modifier.padding(horizontal = 16.dp),
                trwlResult = CheckInResult.CONFLICTED,
                trwlError = null,
                travelynxResult = CheckInResult.ERROR,
                travelynxError = null,
                tripSummary = null,
                fallbackLineName = "ICE 572",
                fallbackLineColor = "EC0016",
                fallbackTextColor = "FFFFFF",
                fallbackTripDestination = "Hamburg-Altona"
            )
        }
    }
}
