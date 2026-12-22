package de.hbch.traewelling.ui.include.status

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import de.hbch.traewelling.R
import de.hbch.traewelling.api.models.event.Event
import de.hbch.traewelling.api.models.station.Station
import de.hbch.traewelling.api.models.status.Journey
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.models.status.StatusBusiness
import de.hbch.traewelling.api.models.status.StatusVisibility
import de.hbch.traewelling.api.models.trip.MotisTravelType
import de.hbch.traewelling.api.models.trip.ProductType
import de.hbch.traewelling.api.models.trip.Stopover
import de.hbch.traewelling.api.models.user.LightUser
import de.hbch.traewelling.shared.LoggedInUserViewModel
import de.hbch.traewelling.shared.SettingsViewModel
import de.hbch.traewelling.theme.HeartRed
import de.hbch.traewelling.theme.MainTheme
import de.hbch.traewelling.theme.StarYellow
import de.hbch.traewelling.ui.composables.ButtonWithIconAndText
import de.hbch.traewelling.ui.composables.ContentDialog
import de.hbch.traewelling.ui.composables.CustomClickableText
import de.hbch.traewelling.ui.composables.JourneyRouteSection
import de.hbch.traewelling.ui.composables.JourneyStationRow
import de.hbch.traewelling.ui.composables.JourneyTravelTypeIcon
import de.hbch.traewelling.ui.composables.LineIcon
import de.hbch.traewelling.ui.composables.LineIconView
import de.hbch.traewelling.ui.composables.ProfilePicture
import de.hbch.traewelling.ui.composables.SharePicDialog
import de.hbch.traewelling.ui.composables.resolveLineColor
import de.hbch.traewelling.ui.composables.resolveLineTintedSurface
import de.hbch.traewelling.ui.report.Report
import de.hbch.traewelling.ui.tag.StatusTags
import de.hbch.traewelling.ui.user.getDurationString
import de.hbch.traewelling.util.calculateProgress
import de.hbch.traewelling.util.getFormattedDistance
import de.hbch.traewelling.util.getLocalDateTimeString
import de.hbch.traewelling.util.getLocalTimeString
import de.hbch.traewelling.util.getTravelTypeIcon
import de.hbch.traewelling.util.getTravelTypeString
import de.hbch.traewelling.util.performResultHaptic
import de.hbch.traewelling.util.performToggleHaptic
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import kotlin.time.Duration.Companion.seconds

private val CardShape = RoundedCornerShape(20.dp)
private const val CollapsedMessageMaxLines = 3

@Composable
fun CheckInCard(
    modifier: Modifier = Modifier,
    checkInCardViewModel: CheckInCardViewModel,
    status: Status?,
    joinConnection: (Status) -> Unit,
    loggedInUserViewModel: LoggedInUserViewModel? = null,
    displayLongDate: Boolean = false,
    displayTagsInCard: Boolean? = null,
    collapseLongMessage: Boolean = true,
    showEventBadge: Boolean = true,
    stationSelected: (Int, ZonedDateTime?) -> Unit = { _, _ -> },
    userSelected: (String, Boolean, Boolean) -> Unit = { _, _, _ -> },
    statusSelected: (Int) -> Unit = { },
    handleEditClicked: (Status) -> Unit = { },
    onDeleted: (Status) -> Unit = { }
) {
    if (status == null) return

    val coroutineScope = rememberCoroutineScope()
    val view = LocalView.current
    val context = LocalContext.current
    val loggedInUser = loggedInUserViewModel?.loggedInUser?.value
    val isOwnStatus = (loggedInUser?.id ?: -1) == status.user.id
    val shouldDisplayTags = displayTagsInCard ?: run {
        val settingsViewModel: SettingsViewModel = viewModel(
            viewModelStoreOwner = context as ViewModelStoreOwner
        )
        val setting by settingsViewModel.displayTagsInCard.observeAsState(initial = true)
        setting
    }

    CheckInCardSurface(
        modifier = modifier,
        status = status,
        isOwnStatus = isOwnStatus,
        loggedInUserMastodonUrl = loggedInUser?.mastodonUrl,
        defaultVisibility = loggedInUserViewModel?.defaultStatusVisibility ?: StatusVisibility.PUBLIC,
        displayLongDate = displayLongDate,
        displayTagsInCard = shouldDisplayTags,
        collapseLongMessage = collapseLongMessage,
        showEventBadge = showEventBadge,
        joinConnection = joinConnection,
        stationSelected = stationSelected,
        userSelected = userSelected,
        statusSelected = statusSelected,
        handleEditClicked = { handleEditClicked(status) },
        handleDeleteClicked = {
            coroutineScope.launch {
                val deleted = checkInCardViewModel.deleteStatus(status.id)
                view.performResultHaptic(deleted)
                if (deleted) {
                    onDeleted(status)
                }
            }
        },
        onToggleFavorite = { liked ->
            val success = if (liked) {
                checkInCardViewModel.createFavorite(status.id)
            } else {
                checkInCardViewModel.deleteFavorite(status.id)
            }
            if (success) {
                view.performToggleHaptic(liked)
            }
            success
        }
    )
}

@Composable
private fun CheckInCardSurface(
    status: Status,
    isOwnStatus: Boolean,
    loggedInUserMastodonUrl: String?,
    defaultVisibility: StatusVisibility,
    displayLongDate: Boolean,
    displayTagsInCard: Boolean,
    joinConnection: (Status) -> Unit,
    stationSelected: (Int, ZonedDateTime?) -> Unit,
    userSelected: (String, Boolean, Boolean) -> Unit,
    statusSelected: (Int) -> Unit,
    handleEditClicked: () -> Unit,
    handleDeleteClicked: () -> Unit,
    onToggleFavorite: suspend (liked: Boolean) -> Boolean,
    modifier: Modifier = Modifier,
    collapseLongMessage: Boolean = true,
    showEventBadge: Boolean = true
) {
    val isPreview = LocalInspectionMode.current
    val baseSurfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val cardSurfaceColor = remember(status.journey.lineColor, baseSurfaceColor, isDark) {
        resolveLineTintedSurface(
            lineColorHex = status.journey.lineColor,
            baseSurface = baseSurfaceColor,
            isDark = isDark
        )
    }
    val cardBorder = remember(cardSurfaceColor, baseSurfaceColor, onSurfaceColor, isDark) {
        if (cardSurfaceColor == baseSurfaceColor) {
            BorderStroke(
                width = 1.dp,
                color = lerp(cardSurfaceColor, onSurfaceColor, if (isDark) 0.12f else 0.08f)
            )
        } else {
            null
        }
    }
    val primaryColor = MaterialTheme.colorScheme.primary
    val progressColor = resolveLineColor(
        lineColorHex = status.journey.lineColor,
        surfaceColor = cardSurfaceColor,
        fallback = primaryColor,
        minContrast = 3.0
    )
    val statusClickedAction: () -> Unit = { statusSelected(status.id) }
    val departurePlanned = status.journey.origin.departurePlanned
    val departureReal = status.journey.departureManual ?: status.journey.origin.departureReal
    val arrivalPlanned = status.journey.destination.arrivalPlanned
    val arrivalReal = status.journey.arrivalManual ?: status.journey.destination.arrivalReal
    val progressStart = departureReal ?: departurePlanned
    val progressEnd = arrivalReal ?: arrivalPlanned

    var progress by remember(status.id) {
        mutableFloatStateOf(calculateProgress(from = progressStart, to = progressEnd))
    }
    val progressAnimation by animateFloatAsState(
        targetValue = progress,
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
        visibilityThreshold = 0.0001f,
        label = "AnimateCheckInCardProgress"
    )
    if (!isPreview) {
        LaunchedEffect(status.id, progressStart, progressEnd) {
            while (true) {
                val updated = calculateProgress(from = progressStart, to = progressEnd)
                progress = updated
                if (updated >= 1f) break
                delay(5.seconds)
            }
        }
    }

    val message = status.getStatusBody(loggedInUserMastodonUrl = loggedInUserMastodonUrl)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = cardSurfaceColor,
        contentColor = onSurfaceColor,
        border = cardBorder,
        onClick = statusClickedAction
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            JourneyRouteSection(
                lineColor = primaryColor,
                surfaceColor = cardSurfaceColor,
                origin = {
                    JourneyStationRow(
                        station = status.journey.origin,
                        timePlanned = departurePlanned,
                        timeReal = departureReal,
                        lineColor = primaryColor,
                        stationSelected = stationSelected
                    )
                },
                middleContent = {
                    CheckInJourneyDetails(
                        messageKey = status.id,
                        productType = status.journey.safeProductType,
                        motisTravelType = status.journey.travelType,
                        line = status.journey.line,
                        journeyNumber = status.journey.manualJourneyNumber ?: status.journey.journeyNumber,
                        distanceMeters = status.journey.distance,
                        durationMinutes = status.journey.duration,
                        statusBusiness = status.business,
                        message = message,
                        collapseLongMessage = collapseLongMessage,
                        lineColorString = status.journey.lineColor,
                        textColorString = status.journey.textColor,
                        quoteTint = primaryColor,
                        userSelected = userSelected,
                        textClicked = statusClickedAction
                    )
                },
                destination = {
                    JourneyStationRow(
                        station = status.journey.destination,
                        timePlanned = arrivalPlanned,
                        timeReal = arrivalReal,
                        lineColor = primaryColor,
                        verticalAlignment = Alignment.Bottom,
                        stationSelected = stationSelected
                    )
                }
            )

            CheckInProgressBar(
                progress = progressAnimation,
                color = progressColor,
                wavy = isOwnStatus,
                modifier = Modifier.fillMaxWidth()
            )

            if (displayTagsInCard && !isPreview) {
                StatusTags(
                    tags = status.tags,
                    statusId = status.id,
                    modifier = Modifier.fillMaxWidth(),
                    isOwnStatus = isOwnStatus,
                    defaultVisibility = defaultVisibility,
                    onTagsChanged = { status.tags = it }
                )
            }

            CheckInCardFooter(
                modifier = Modifier.fillMaxWidth(),
                status = status,
                joinConnection = joinConnection,
                isOwnStatus = isOwnStatus,
                loggedInUserMastodonUrl = loggedInUserMastodonUrl,
                displayLongDate = displayLongDate,
                userSelected = userSelected,
                handleEditClicked = handleEditClicked,
                handleDeleteClicked = handleDeleteClicked,
                onToggleFavorite = onToggleFavorite
            )

            if (showEventBadge) {
                status.event?.name?.takeIf { it.isNotEmpty() }?.let { eventName ->
                    EventBadgeRow(eventName = eventName)
                }
            }
        }
    }
}

@Composable
private fun CheckInProgressBar(
    progress: Float,
    color: Color,
    wavy: Boolean,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    if (wavy && (progress > 0f) && (progress < 1f)) {
        LinearWavyProgressIndicator(
            progress = { progress },
            modifier = modifier.padding(top = 2.dp),
            color = color,
            trackColor = trackColor,
            waveSpeed = 10.dp
        )
    } else {
        LinearProgressIndicator(
            progress = { progress },
            modifier = modifier.padding(top = 2.dp),
            color = color,
            trackColor = trackColor,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun CheckInJourneyDetails(
    messageKey: Int,
    productType: ProductType,
    motisTravelType: MotisTravelType?,
    line: String,
    journeyNumber: String?,
    distanceMeters: Int,
    durationMinutes: Int,
    statusBusiness: StatusBusiness,
    message: Pair<AnnotatedString, Map<String, androidx.compose.foundation.text.InlineTextContent>>,
    quoteTint: Color,
    modifier: Modifier = Modifier,
    collapseLongMessage: Boolean = true,
    lineColorString: String? = null,
    textColorString: String? = null,
    userSelected: (String, Boolean, Boolean) -> Unit = { _, _, _ -> },
    textClicked: () -> Unit = { }
) {
    val isPreview = LocalInspectionMode.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            JourneyTravelTypeIcon(
                iconRes = getTravelTypeIcon(motisTravelType, productType),
                contentDescription = stringResource(id = getTravelTypeString(motisTravelType, productType)),
                monochromeTint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            if (isPreview) {
                LineIconView(
                    lineName = line,
                    lineColorString = lineColorString,
                    textColorString = textColorString,
                    pillPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp)
                )
            } else {
                LineIcon(
                    lineName = line,
                    journeyNumber = journeyNumber,
                    lineColorString = lineColorString,
                    textColorString = textColorString,
                    pillPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp)
                )
            }
            Text(
                text = "${getFormattedDistance(distanceMeters)} · ${getDurationString(duration = durationMinutes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                painter = painterResource(id = statusBusiness.icon),
                contentDescription = stringResource(id = statusBusiness.title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }

        if (message.first.isNotEmpty()) {
            var isExpanded by rememberSaveable(messageKey, collapseLongMessage) {
                mutableStateOf(!collapseLongMessage)
            }
            var hasOverflow by remember(messageKey, message.first, collapseLongMessage) {
                mutableStateOf(false)
            }
            val showToggle = collapseLongMessage && (hasOverflow || isExpanded)

            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_quote),
                    contentDescription = null,
                    tint = quoteTint.copy(alpha = 0.8f),
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CustomClickableText(
                        modifier = Modifier.fillMaxWidth(),
                        text = message.first,
                        maxLines = if (collapseLongMessage && !isExpanded) CollapsedMessageMaxLines else Int.MAX_VALUE,
                        overflow = if (collapseLongMessage && !isExpanded) TextOverflow.Ellipsis else TextOverflow.Clip,
                        onTextLayout = { result ->
                            if (collapseLongMessage && !isExpanded) {
                                hasOverflow = result.hasVisualOverflow
                            }
                        },
                        onClick = { offset ->
                            val mention = message.first
                                .getStringAnnotations(tag = "userMention", start = offset, end = offset)
                                .firstOrNull()
                            if (mention != null) {
                                userSelected(mention.item, false, false)
                            } else {
                                textClicked()
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(color = LocalContentColor.current),
                        inlineContent = message.second
                    )
                    if (showToggle) {
                        Surface(
                            shape = CircleShape,
                            color = quoteTint.copy(alpha = 0.14f),
                            contentColor = quoteTint,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { isExpanded = !isExpanded }
                        ) {
                            Text(
                                text = stringResource(
                                    id = if (isExpanded) R.string.show_less else R.string.show_more
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckInCardFooter(
    status: Status,
    joinConnection: (Status) -> Unit,
    isOwnStatus: Boolean,
    loggedInUserMastodonUrl: String?,
    displayLongDate: Boolean,
    userSelected: (String, Boolean, Boolean) -> Unit,
    handleEditClicked: () -> Unit,
    handleDeleteClicked: () -> Unit,
    onToggleFavorite: suspend (liked: Boolean) -> Boolean,
    modifier: Modifier = Modifier
) {
    var likedState by remember(status.id, status.liked) { mutableStateOf(status.liked ?: false) }
    var likeCountState by remember(status.id, status.likes) { mutableIntStateOf(status.likes ?: 0) }
    var reportFormVisible by remember { mutableStateOf(false) }
    var deleteDialogVisible by remember { mutableStateOf(false) }
    var shareVisible by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    if (reportFormVisible) {
        ContentDialog(onDismissRequest = { reportFormVisible = false }) {
            Report(
                statusId = status.id,
                modifier = Modifier.padding(16.dp)
            )
        }
    }

    if (deleteDialogVisible) {
        AlertDialog(
            onDismissRequest = { deleteDialogVisible = false },
            confirmButton = {
                ButtonWithIconAndText(
                    stringId = R.string.ok,
                    drawableId = R.drawable.ic_delete,
                    onClick = {
                        handleDeleteClicked()
                        deleteDialogVisible = false
                    }
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteDialogVisible = false },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(text = stringResource(id = R.string.abort))
                }
            },
            icon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_delete),
                    contentDescription = null
                )
            },
            text = { Text(text = stringResource(id = R.string.delete_status)) },
            title = { Text(text = stringResource(id = R.string.delete)) }
        )
    }

    if (shareVisible) {
        ContentDialog(onDismissRequest = { shareVisible = false }) {
            SharePicDialog(
                status = status,
                loggedInUserMastodonUrl = loggedInUserMastodonUrl
            )
        }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (status.liked != null && status.likes != null && status.likeable == true) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        val nextLiked = !likedState
                        coroutineScope.launch {
                            if (onToggleFavorite(nextLiked)) {
                                val nextCount = if (nextLiked) likeCountState + 1 else (likeCountState - 1).coerceAtLeast(0)
                                status.liked = nextLiked
                                status.likes = nextCount
                                likedState = nextLiked
                                likeCountState = nextCount
                            }
                        }
                    }
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AnimatedContent(
                    targetState = likedState,
                    label = "FavoriteAnimation"
                ) { liked ->
                    val color = if (status.isTraewelldroidCheckIn) HeartRed else StarYellow
                    val icon = when (status.isTraewelldroidCheckIn) {
                        true -> if (liked) R.drawable.ic_heart_filled else R.drawable.ic_heart
                        false -> if (liked) R.drawable.ic_faved else R.drawable.ic_not_faved
                    }
                    Icon(
                        painter = painterResource(id = icon),
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = likeCountState.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        val dateString = if (displayLongDate) {
            getLocalDateTimeString(date = status.createdAt)
        } else {
            getLocalTimeString(date = status.createdAt)
        }

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(CircleShape)
                    .clickable { userSelected(status.user.username, false, false) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ProfilePicture(
                    name = status.user.username,
                    url = status.user.avatarUrl,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(
                        id = R.string.check_in_user_time,
                        status.user.username,
                        dateString
                    ),
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(16.dp),
                painter = painterResource(id = status.visibility.icon),
                contentDescription = stringResource(id = status.visibility.title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_more),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if (isOwnStatus) {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.title_share)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_share),
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                shareVisible = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.title_edit)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_edit),
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                handleEditClicked()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.delete)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_delete),
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                deleteDialogVisible = true
                            }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.title_also_check_in)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_also_check_in),
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                joinConnection(status)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.title_report)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_report),
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                reportFormVisible = true
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EventBadgeRow(eventName: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_calendar),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = eventName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun previewStatus(
    body: String? = "Wagen 24 hat heute endlich funktionierendes WLAN und freien Fensterplatz!",
    line: String = "ICE 613",
    lineColor: String = "D32F2F",
    textColor: String? = "FFFFFF",
    productType: ProductType = ProductType.NATIONAL_EXPRESS,
    travelType: MotisTravelType = MotisTravelType.RAIL,
    originName: String = "Stuttgart Hbf",
    destinationName: String = "München Hbf",
    active: Boolean = true,
    departureDelayMinutes: Long = 0L,
    delayMinutes: Long = 8L,
    destinationCancelled: Boolean = false,
    withEvent: Boolean = true
): Status {
    val now = ZonedDateTime.now()
    val depPlanned = if (active) now.minusMinutes(45) else now.minusHours(3)
    val arrPlanned = if (active) now.plusMinutes(58) else now.minusMinutes(77)
    val origin = Station(1, originName, 48.78, 9.18, null, null)
    val destination = Station(2, destinationName, 48.14, 11.56, null, null)
    val depReal = depPlanned.plusMinutes(departureDelayMinutes)
    val stopOrigin = Stopover(origin, depPlanned, depReal, "12", "12", depPlanned, depReal, "12", "12", "12", false)
    val stopDest = Stopover(
        destination,
        arrPlanned,
        if (destinationCancelled) null else arrPlanned.plusMinutes(delayMinutes),
        "21",
        if (destinationCancelled) null else "24",
        arrPlanned,
        if (destinationCancelled) null else arrPlanned.plusMinutes(delayMinutes),
        "21",
        if (destinationCancelled) null else "24",
        if (destinationCancelled) null else "24",
        destinationCancelled
    )
    return Status(
        id = 1,
        body = body,
        createdAt = depPlanned,
        visibility = StatusVisibility.PUBLIC,
        business = StatusBusiness.COMMUTE,
        likes = 12,
        liked = true,
        likeable = true,
        journey = Journey(
            tripId = 1uL,
            hafasTripId = "hafas-1",
            category = productType,
            travelType = travelType,
            line = line,
            journeyNumber = "613",
            manualJourneyNumber = null,
            distance = 212000,
            points = 42,
            duration = 103,
            origin = stopOrigin,
            destination = stopDest,
            departureManual = null,
            arrivalManual = null,
            operator = null,
            lineId = "613",
            lineColor = lineColor,
            textColor = textColor,
            dataSource = null
        ),
        event = if (withEvent) Event(1, "39C3", "39c3", "#39c3", "ccc", "https://events.ccc.de", depPlanned, arrPlanned, null) else null,
        client = null,
        mentions = emptyList(),
        user = LightUser(1, "Mira", "mira", "", null),
        tags = emptyList()
    )
}

@Preview(name = "CheckInCard Active Light")
@Composable
private fun CheckInCardActiveLightPreview() {
    MainTheme(dynamicColor = false) {
        CheckInCardSurface(
            modifier = Modifier.padding(12.dp),
            status = previewStatus(departureDelayMinutes = -2L),
            isOwnStatus = false,
            loggedInUserMastodonUrl = null,
            defaultVisibility = StatusVisibility.PUBLIC,
            displayLongDate = false,
            displayTagsInCard = false,
            joinConnection = {},
            stationSelected = { _, _ -> },
            userSelected = { _, _, _ -> },
            statusSelected = {},
            handleEditClicked = {},
            handleDeleteClicked = {},
            onToggleFavorite = { true }
        )
    }
}

@Preview(name = "CheckInCard Active Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CheckInCardActiveDarkPreview() {
    MainTheme(dynamicColor = false) {
        CheckInCardSurface(
            modifier = Modifier.padding(12.dp),
            status = previewStatus(departureDelayMinutes = -2L),
            isOwnStatus = true,
            loggedInUserMastodonUrl = null,
            defaultVisibility = StatusVisibility.PUBLIC,
            displayLongDate = false,
            displayTagsInCard = false,
            joinConnection = {},
            stationSelected = { _, _ -> },
            userSelected = { _, _, _ -> },
            statusSelected = {},
            handleEditClicked = {},
            handleDeleteClicked = {},
            onToggleFavorite = { true }
        )
    }
}

@Preview(name = "CheckInCard Cancelled Stop")
@Composable
private fun CheckInCardCancelledPreview() {
    MainTheme(dynamicColor = false) {
        CheckInCardSurface(
            modifier = Modifier.padding(12.dp),
            status = previewStatus(
                body = "Zug endet leider vorzeitig.",
                active = true,
                destinationCancelled = true,
                withEvent = false
            ),
            isOwnStatus = false,
            loggedInUserMastodonUrl = null,
            defaultVisibility = StatusVisibility.PUBLIC,
            displayLongDate = false,
            displayTagsInCard = false,
            joinConnection = {},
            stationSelected = { _, _ -> },
            userSelected = { _, _, _ -> },
            statusSelected = {},
            handleEditClicked = {},
            handleDeleteClicked = {},
            onToggleFavorite = { true }
        )
    }
}

@Preview(name = "CheckInCard Yellow Line Contrast")
@Composable
private fun CheckInCardYellowContrastPreview() {
    MainTheme(dynamicColor = false) {
        CheckInCardSurface(
            modifier = Modifier.padding(12.dp),
            status = previewStatus(
                body = null,
                line = "S7",
                lineColor = "FFFF00",
                textColor = null,
                productType = ProductType.SUBURBAN,
                travelType = MotisTravelType.SUBURBAN,
                originName = "Baden-Baden",
                destinationName = "Karlsruhe Albtalbahnhof",
                active = false,
                delayMinutes = 0L,
                withEvent = false
            ),
            isOwnStatus = false,
            loggedInUserMastodonUrl = null,
            defaultVisibility = StatusVisibility.PUBLIC,
            displayLongDate = false,
            displayTagsInCard = false,
            joinConnection = {},
            stationSelected = { _, _ -> },
            userSelected = { _, _, _ -> },
            statusSelected = {},
            handleEditClicked = {},
            handleDeleteClicked = {},
            onToggleFavorite = { true }
        )
    }
}

@Preview(name = "CheckInCard Completed Minimal")
@Composable
private fun CheckInCardCompletedMinimalPreview() {
    MainTheme(dynamicColor = false) {
        CheckInCardSurface(
            modifier = Modifier.padding(12.dp),
            status = previewStatus(
                body = null,
                line = "S1",
                lineColor = "1B7F32",
                productType = ProductType.SUBURBAN,
                travelType = MotisTravelType.SUBURBAN,
                originName = "Frankfurt (Main) Hauptbahnhof",
                destinationName = "Kassel-Wilhelmshöhe",
                active = false,
                delayMinutes = 0L,
                withEvent = false
            ),
            isOwnStatus = false,
            loggedInUserMastodonUrl = null,
            defaultVisibility = StatusVisibility.PUBLIC,
            displayLongDate = false,
            displayTagsInCard = false,
            joinConnection = {},
            stationSelected = { _, _ -> },
            userSelected = { _, _, _ -> },
            statusSelected = {},
            handleEditClicked = {},
            handleDeleteClicked = {},
            onToggleFavorite = { true }
        )
    }
}

@Preview(name = "CheckInCard Long Message")
@Composable
private fun CheckInCardLongMessagePreview() {
    MainTheme(dynamicColor = false) {
        CheckInCardSurface(
            modifier = Modifier.padding(12.dp),
            status = previewStatus(
                body = "Wagen 24 hat heute endlich funktionierendes WLAN, freien Fensterplatz und eine ruhige Atmosphäre. " +
                    "Außerdem gab es pünktlich in Ulm einen Kaffee im Bordbistro, und die Klimaanlage funktioniert " +
                    "ausnahmsweise ganz angenehm auf der gesamten Strecke bis München Hauptbahnhof.",
                withEvent = false
            ),
            isOwnStatus = false,
            loggedInUserMastodonUrl = null,
            defaultVisibility = StatusVisibility.PUBLIC,
            displayLongDate = false,
            displayTagsInCard = false,
            joinConnection = {},
            stationSelected = { _, _ -> },
            userSelected = { _, _, _ -> },
            statusSelected = {},
            handleEditClicked = {},
            handleDeleteClicked = {},
            onToggleFavorite = { true }
        )
    }
}
