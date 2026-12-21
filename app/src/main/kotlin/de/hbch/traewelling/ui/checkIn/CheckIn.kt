package de.hbch.traewelling.ui.checkIn

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.jcloquell.androidsecurestorage.SecureStorage
import de.hbch.traewelling.R
import de.hbch.traewelling.api.models.event.Event
import de.hbch.traewelling.api.models.mastodon.CustomEmoji
import de.hbch.traewelling.api.models.status.StatusBusiness
import de.hbch.traewelling.api.models.status.StatusVisibility
import de.hbch.traewelling.api.models.user.TrustedUser
import de.hbch.traewelling.api.models.user.User
import de.hbch.traewelling.shared.BottomSearchViewModel
import de.hbch.traewelling.shared.CheckInViewModel
import de.hbch.traewelling.shared.EventViewModel
import de.hbch.traewelling.shared.LoggedInUserViewModel
import de.hbch.traewelling.shared.MastodonEmojis
import de.hbch.traewelling.shared.SharedValues
import de.hbch.traewelling.theme.LineIconStyle
import de.hbch.traewelling.theme.LocalFont
import de.hbch.traewelling.theme.MainTheme
import de.hbch.traewelling.ui.composables.DataLoading
import de.hbch.traewelling.ui.composables.LineIcon
import de.hbch.traewelling.ui.composables.LineIconView
import de.hbch.traewelling.ui.composables.ProfilePicture
import de.hbch.traewelling.ui.user.TrustedUsersViewModel
import de.hbch.traewelling.util.checkAnyUsernames
import de.hbch.traewelling.util.checkCustomEmojis
import de.hbch.traewelling.util.colorFromHex
import de.hbch.traewelling.util.getLocalDateString
import de.hbch.traewelling.util.getLocalTimeString
import de.hbch.traewelling.util.getTravelTypeIcon
import de.hbch.traewelling.util.getTravelTypeString
import de.hbch.traewelling.util.performConfirmHaptic
import de.hbch.traewelling.util.performSegmentTickHaptic
import de.hbch.traewelling.util.performToggleHaptic
import de.hbch.traewelling.util.useDebounce
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.URL
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

data class CheckInTopBarState(
    val ownerKey: String,
    val lineName: String,
    val lineColor: String?,
    val title: String,
    val collapseProgressProvider: () -> Float,
    val onTapToScrollTop: () -> Unit
)

private val multicolorTravelIcons = setOf(
    R.drawable.ic_suburban,
    R.drawable.ic_subway,
    R.drawable.ic_tram,
    R.drawable.ic_bus
)

private const val MAX_STATUS_LENGTH = 280

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckIn(
    modifier: Modifier = Modifier,
    checkInViewModel: CheckInViewModel,
    loggedInUserViewModel: LoggedInUserViewModel,
    eventViewModel: EventViewModel,
    checkInAction: (Boolean, Boolean) -> Unit = { _, _ -> },
    initText: String = "",
    isEditMode: Boolean = false,
    changeDestinationAction: () -> Unit = { },
    ownerKey: String = "",
    onTopBarCheckInChange: (CheckInTopBarState?) -> Unit = { },
    onClearTopBarCheckIn: (String) -> Unit = { }
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val secureStorage = remember { SecureStorage(context) }
    val loggedInUser by loggedInUserViewModel.loggedInUser.observeAsState()

    val mastodonEmojis = remember { MastodonEmojis.getInstance(context) }
    val instanceEmojis by remember {
        derivedStateOf {
            if (loggedInUser?.mastodonUrl?.isNotBlank() == true) {
                runCatching {
                    mastodonEmojis.emojis[URL(loggedInUser?.mastodonUrl).host] ?: listOf()
                }.getOrDefault(listOf())
            } else {
                listOf()
            }
        }
    }
    val bottomSearchViewModel: BottomSearchViewModel = viewModel()

    // Preserve silent auto-check-in preference without exposing travelynx UI controls
    val travelynxAutoCheckIn = remember {
        secureStorage.getObject(SharedValues.SS_TRAVELYNX_AUTO_CHECKIN, Boolean::class.java) ?: false
    }

    var visibilitySheetVisible by remember { mutableStateOf(false) }
    var eventSheetVisible by remember { mutableStateOf(false) }
    var coTravellerSheetVisible by remember { mutableStateOf(false) }
    var isCheckingIn by remember { mutableStateOf(false) }

    val statusTextState = rememberTextFieldState(initialText = initText)
    LaunchedEffect(statusTextState) {
        snapshotFlow { statusTextState.text.toString() }
            .collect { checkInViewModel.message.postValue(it) }
    }
    val userSearchQuery by remember {
        derivedStateOf {
            val currentText = statusTextState.text.toString()
            val matches = currentText.checkAnyUsernames()
            matches.firstOrNull {
                it.range.contains(statusTextState.selection.min - 1) ||
                    it.range.contains(statusTextState.selection.max + 1)
            }?.value?.replace("@", "")
        }
    }
    val customEmojiQuery by remember {
        derivedStateOf {
            val currentText = statusTextState.text.toString()
            val matches = currentText.checkCustomEmojis()
            matches.firstOrNull {
                it.range.contains(statusTextState.selection.min - 1) ||
                    it.range.contains(statusTextState.selection.max + 1)
            }?.value?.replace(":", "")
        }
    }

    val userResults = remember { mutableStateListOf<User>() }
    val customEmojiResults = remember { mutableStateListOf<CustomEmoji>() }
    var usersQuerying by remember { mutableStateOf(false) }
    var displayUserResults by remember { mutableStateOf(false) }

    userSearchQuery.useDebounce(
        onChange = { query ->
            if (query == null) {
                usersQuerying = false
                displayUserResults = false
            } else {
                usersQuerying = true
                displayUserResults = true
                coroutineScope.launch {
                    val users = bottomSearchViewModel.searchUsers(query)
                    usersQuerying = false
                    userResults.clear()
                    userResults.addAll(users)
                }
            }
        },
        delayMillis = 500L
    )
    customEmojiQuery.useDebounce(
        onChange = { query ->
            customEmojiResults.clear()
            if (query != null) {
                coroutineScope.launch {
                    customEmojiResults.addAll(
                        instanceEmojis.filter { it.shortcode.contains(query, ignoreCase = true) }
                    )
                }
            }
        },
        delayMillis = 250L
    )

    val selectedVisibility by checkInViewModel.statusVisibility.observeAsState(StatusVisibility.PUBLIC)
    val selectedBusiness by checkInViewModel.statusBusiness.observeAsState(StatusBusiness.PRIVATE)
    val activeEvents = remember { mutableStateListOf<Event>() }
    val selectedEvent by checkInViewModel.event.observeAsState()
    val selectedCoTravellers by checkInViewModel.coTravellers.observeAsState(emptyList())
    val shareOnMastodon by checkInViewModel.toot.observeAsState(false)
    val chainToot by checkInViewModel.chainToot.observeAsState(false)
    var manualDepartureTime by remember { mutableStateOf(checkInViewModel.manualDepartureTime) }
    var manualArrivalTime by remember { mutableStateOf(checkInViewModel.manualArrivalTime) }

    LaunchedEffect(checkInViewModel.departureTime) {
        val departureTime = checkInViewModel.departureTime ?: return@LaunchedEffect
        val events = eventViewModel.getEvents(departureTime)
        if (events != null) {
            activeEvents.clear()
            activeEvents.addAll(events)
        }
    }

    val sheetTopInsetModifier = Modifier.windowInsetsPadding(
        WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
    )

    val sheetEnabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)

    if (visibilitySheetVisible) {
        ModalBottomSheet(
            onDismissRequest = { visibilitySheetVisible = false },
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = sheetEnabledValues
            ),
            modifier = sheetTopInsetModifier,
            contentWindowInsets = { WindowInsets(0) }
        ) {
            SelectStatusVisibilitySheet(
                selectedVisibility = selectedVisibility,
                onVisibilitySelected = {
                    visibilitySheetVisible = false
                    checkInViewModel.statusVisibility.postValue(it)
                }
            )
        }
    }

    if (eventSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = { eventSheetVisible = false },
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = sheetEnabledValues
            ),
            modifier = sheetTopInsetModifier,
            contentWindowInsets = { WindowInsets(0) }
        ) {
            SelectEventSheet(
                activeEvents = activeEvents,
                selectedEvent = selectedEvent,
                onEventSelected = {
                    checkInViewModel.event.postValue(it)
                    eventSheetVisible = false
                }
            )
        }
    }

    if (coTravellerSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = { coTravellerSheetVisible = false },
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = sheetEnabledValues
            ),
            modifier = sheetTopInsetModifier,
            contentWindowInsets = { WindowInsets(0) }
        ) {
            SelectCoTravellersSheet(
                initialSelection = selectedCoTravellers,
                onUsersSelected = {
                    checkInViewModel.coTravellers.postValue(it)
                    coTravellerSheetVisible = false
                }
            )
        }
    }

    val currentDateTime = remember { ZonedDateTime.now() }
    val showManualDeparture = isEditMode &&
        checkInViewModel.departureTime != null &&
        currentDateTime.isAfter(checkInViewModel.departureTime!!.minusMinutes(30))
    val showManualArrival = isEditMode &&
        checkInViewModel.arrivalTime != null &&
        currentDateTime.isAfter(checkInViewModel.arrivalTime!!.minusMinutes(30))

    CheckInContent(
        modifier = modifier,
        travelTypeIcon = getTravelTypeIcon(checkInViewModel.travelType, checkInViewModel.category),
        travelTypeLabel = getTravelTypeString(checkInViewModel.travelType, checkInViewModel.category),
        lineName = checkInViewModel.lineName,
        lineColor = checkInViewModel.lineColor,
        textColor = checkInViewModel.textColor,
        origin = checkInViewModel.origin,
        destination = checkInViewModel.destination,
        tripDestination = checkInViewModel.tripDestination.ifBlank { checkInViewModel.destination },
        departureTime = checkInViewModel.departureTime,
        departureTimeReal = checkInViewModel.departureTimeReal,
        arrivalTime = checkInViewModel.arrivalTime,
        arrivalTimeReal = checkInViewModel.arrivalTimeReal,
        statusTextState = statusTextState,
        displayUserResults = displayUserResults,
        usersQuerying = usersQuerying,
        userResults = userResults,
        onUserSuggestionClick = { user ->
            val currentText = statusTextState.text.toString()
            val firstMatch = currentText.checkAnyUsernames().firstOrNull {
                it.range.contains(statusTextState.selection.min - 1) ||
                    it.range.contains(statusTextState.selection.max + 1)
            }
            if (firstMatch != null) {
                val replacement = "@${user.username} "
                val newLength = currentText.length - (firstMatch.range.last - firstMatch.range.first + 1) + replacement.length
                if (newLength <= MAX_STATUS_LENGTH) {
                    statusTextState.edit {
                        replace(firstMatch.range.first, firstMatch.range.last + 1, replacement)
                        selection = TextRange(firstMatch.range.first + replacement.length)
                    }
                }
            }
        },
        customEmojiResults = customEmojiResults,
        onEmojiSuggestionClick = { emoji ->
            val currentText = statusTextState.text.toString()
            val firstMatch = currentText.checkCustomEmojis().firstOrNull {
                it.range.contains(statusTextState.selection.min - 1) ||
                    it.range.contains(statusTextState.selection.max + 1)
            }
            if (firstMatch != null) {
                val replacement = ":${emoji.shortcode}: "
                val newLength = currentText.length - (firstMatch.range.last - firstMatch.range.first + 1) + replacement.length
                if (newLength <= MAX_STATUS_LENGTH) {
                    statusTextState.edit {
                        replace(firstMatch.range.first, firstMatch.range.last + 1, replacement)
                        selection = TextRange(firstMatch.range.first + replacement.length)
                    }
                }
            }
        },
        selectedBusiness = selectedBusiness,
        onBusinessSelected = { checkInViewModel.statusBusiness.postValue(it) },
        selectedVisibility = selectedVisibility,
        onVisibilityClick = { visibilitySheetVisible = true },
        selectedCoTravellers = selectedCoTravellers,
        onCoTravellersClick = { coTravellerSheetVisible = true },
        showEventsRow = activeEvents.isNotEmpty() || selectedEvent != null,
        selectedEvent = selectedEvent,
        onEventClick = { eventSheetVisible = true },
        hasMastodon = !loggedInUser?.mastodonUrl.isNullOrEmpty(),
        shareOnMastodon = shareOnMastodon,
        onShareOnMastodonChange = { enabled ->
            checkInViewModel.toot.postValue(enabled)
            if (!enabled) {
                checkInViewModel.chainToot.postValue(false)
            }
        },
        chainToot = chainToot,
        onChainTootChange = { enabled ->
            checkInViewModel.chainToot.postValue(enabled)
        },
        isEditMode = isEditMode,
        onChangeDestinationClick = changeDestinationAction,
        showManualDeparture = showManualDeparture,
        manualDepartureTime = manualDepartureTime,
        onManualDepartureTimeChange = {
            manualDepartureTime = it
            checkInViewModel.manualDepartureTime = it
        },
        showManualArrival = showManualArrival,
        manualArrivalTime = manualArrivalTime,
        onManualArrivalTimeChange = {
            manualArrivalTime = it
            checkInViewModel.manualArrivalTime = it
        },
        isCheckingIn = isCheckingIn,
        onSubmitClick = {
            checkInViewModel.message.value = statusTextState.text.toString()
            isCheckingIn = true
            checkInAction(true, travelynxAutoCheckIn)
        },
        ownerKey = ownerKey,
        onTopBarCheckInChange = onTopBarCheckInChange,
        onClearTopBarCheckIn = onClearTopBarCheckIn
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckInContent(
    @DrawableRes travelTypeIcon: Int,
    @StringRes travelTypeLabel: Int,
    lineName: String,
    lineColor: String?,
    textColor: String?,
    origin: String,
    destination: String,
    tripDestination: String,
    departureTime: ZonedDateTime?,
    departureTimeReal: ZonedDateTime?,
    arrivalTime: ZonedDateTime?,
    arrivalTimeReal: ZonedDateTime?,
    statusTextState: TextFieldState,
    displayUserResults: Boolean,
    usersQuerying: Boolean,
    userResults: List<User>,
    onUserSuggestionClick: (User) -> Unit,
    customEmojiResults: List<CustomEmoji>,
    onEmojiSuggestionClick: (CustomEmoji) -> Unit,
    selectedBusiness: StatusBusiness,
    onBusinessSelected: (StatusBusiness) -> Unit,
    selectedVisibility: StatusVisibility,
    onVisibilityClick: () -> Unit,
    selectedCoTravellers: List<TrustedUser>,
    onCoTravellersClick: () -> Unit,
    showEventsRow: Boolean,
    selectedEvent: Event?,
    onEventClick: () -> Unit,
    hasMastodon: Boolean,
    shareOnMastodon: Boolean,
    onShareOnMastodonChange: (Boolean) -> Unit,
    chainToot: Boolean,
    onChainTootChange: (Boolean) -> Unit,
    isEditMode: Boolean,
    onChangeDestinationClick: () -> Unit,
    showManualDeparture: Boolean,
    manualDepartureTime: ZonedDateTime?,
    onManualDepartureTimeChange: (ZonedDateTime?) -> Unit,
    showManualArrival: Boolean,
    manualArrivalTime: ZonedDateTime?,
    onManualArrivalTimeChange: (ZonedDateTime?) -> Unit,
    isCheckingIn: Boolean,
    onSubmitClick: () -> Unit,
    modifier: Modifier = Modifier,
    ownerKey: String = "",
    onTopBarCheckInChange: (CheckInTopBarState?) -> Unit = { },
    onClearTopBarCheckIn: (String) -> Unit = { }
) {
    val isPreview = LocalInspectionMode.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    val lineAccentColor = remember(lineColor, MaterialTheme.colorScheme.primary) {
        val raw = lineColor?.trim()
        if (!raw.isNullOrEmpty()) {
            runCatching { colorFromHex(if (raw.startsWith("#")) raw else "#$raw") }.getOrNull()
        } else {
            null
        }
    } ?: MaterialTheme.colorScheme.primary

    val titleText = stringResource(
        if (isEditMode) R.string.title_edit_check_in else R.string.title_create_check_in
    )

    val defaultHeaderHeightPx = with(density) { 64.dp.roundToPx() }
    var measuredHeaderHeightPx by remember { mutableIntStateOf(0) }
    val headerCollapseProgress by remember(scrollState, defaultHeaderHeightPx) {
        derivedStateOf {
            val range = (if (measuredHeaderHeightPx > 0) measuredHeaderHeightPx else defaultHeaderHeightPx)
                .coerceAtLeast(1)
                .toFloat()
            (scrollState.value / range).coerceIn(0f, 1f)
        }
    }

    LaunchedEffect(ownerKey, lineName, lineColor, titleText) {
        if (ownerKey.isNotBlank() && lineName.isNotBlank()) {
            onTopBarCheckInChange(
                CheckInTopBarState(
                    ownerKey = ownerKey,
                    lineName = lineName,
                    lineColor = lineColor,
                    title = titleText,
                    collapseProgressProvider = { headerCollapseProgress },
                    onTapToScrollTop = {
                        coroutineScope.launch {
                            scrollState.animateScrollTo(0)
                        }
                    }
                )
            )
        } else if (ownerKey.isNotBlank()) {
            onClearTopBarCheckIn(ownerKey)
        }
    }

    DisposableEffect(ownerKey) {
        onDispose {
            if (ownerKey.isNotBlank()) {
                onClearTopBarCheckIn(ownerKey)
            }
        }
    }

    val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val effectiveDeparture = departureTimeReal ?: departureTime
    val effectiveArrival = arrivalTimeReal ?: arrivalTime
    val durationText = if (effectiveDeparture != null && effectiveArrival != null) {
        formatTripDuration(effectiveDeparture, effectiveArrival)
    } else {
        null
    }

    val subtitleParts = buildList {
        effectiveDeparture?.let { add(formatShortDate(it)) }
        when {
            effectiveDeparture != null && effectiveArrival != null -> {
                add("${getLocalTimeString(effectiveDeparture)} – ${getLocalTimeString(effectiveArrival)}")
            }
            effectiveDeparture != null -> add(getLocalTimeString(effectiveDeparture))
            effectiveArrival != null -> add(getLocalTimeString(effectiveArrival))
        }
        durationText?.let { add(it) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(top = 8.dp, bottom = 104.dp + navigationBarsBottom)
        ) {
            // Canvas-first Header (mirrors SearchConnection & SelectDestination)
            Column(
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
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val lineBadgeTextStyle = LineIconStyle.copy(fontSize = 16.sp, lineHeight = 20.sp)
                val lineBadgePadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TravelTypeBadgeIcon(
                        iconRes = travelTypeIcon,
                        contentDescription = stringResource(travelTypeLabel),
                        monochromeTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    if (isPreview) {
                        LineIconView(
                            lineName = lineName,
                            lineColorString = lineColor,
                            textColorString = textColor,
                            defaultTextStyle = LocalFont.current.titleMedium,
                            textStyle = lineBadgeTextStyle,
                            pillPadding = lineBadgePadding
                        )
                    } else {
                        LineIcon(
                            lineName = lineName,
                            journeyNumber = null,
                            lineColorString = lineColor,
                            textColorString = textColor,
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
                        text = tripDestination,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, lineHeight = 24.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (subtitleParts.isNotEmpty()) {
                    Text(
                        text = subtitleParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Group 1: Mini-Perlschnur + Borderless Status Composer
            ExpressiveSectionEntrance(index = 0, isPreview = isPreview) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Surface(
                        shape = segmentedShape(0, 1),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MiniPerlschnurRoute(
                            lineColor = lineAccentColor,
                            origin = origin,
                            originTimePlanned = departureTime,
                            originTimeReal = departureTimeReal,
                            destination = destination,
                            destTimePlanned = arrivalTime,
                            destTimeReal = arrivalTimeReal,
                            duration = durationText,
                            showEditDestination = isEditMode,
                            onEditDestinationClick = onChangeDestinationClick
                        )
                    }

                    Surface(
                        shape = segmentedShape(1, 1),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                focusRequester.requestFocus()
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BasicTextField(
                                state = statusTextState,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                inputTransformation = InputTransformation.maxLengthReject(MAX_STATUS_LENGTH),
                                lineLimits = TextFieldLineLimits.MultiLine(
                                    minHeightInLines = 2,
                                    maxHeightInLines = 8
                                ),
                                decorator = { innerTextField ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(min = 48.dp)
                                    ) {
                                        if (statusTextState.text.isEmpty()) {
                                            Text(
                                                text = stringResource(id = R.string.check_in_message_placeholder),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                            )

                            AnimatedVisibility(displayUserResults) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (usersQuerying) {
                                        Text(
                                            text = stringResource(id = R.string.data_loading),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else if (userResults.isEmpty()) {
                                        Text(
                                            text = stringResource(id = R.string.no_results_found),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        userResults.forEach { user ->
                                            AssistChip(
                                                onClick = { onUserSuggestionClick(user) },
                                                label = { Text(text = "@${user.username}") },
                                                leadingIcon = {
                                                    ProfilePicture(
                                                        user = user,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(customEmojiResults.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    customEmojiResults.forEach { emoji ->
                                        AssistChip(
                                            onClick = { onEmojiSuggestionClick(emoji) },
                                            label = { Text(text = emoji.shortcode) },
                                            leadingIcon = {
                                                AsyncImage(
                                                    model = emoji.url,
                                                    contentDescription = emoji.shortcode,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val tooltipState = rememberTooltipState(isPersistent = false)
                                val hintTitle = stringResource(
                                    id = if (hasMastodon) {
                                        R.string.check_in_message_hint_title
                                    } else {
                                        R.string.check_in_message_hint_title_mentions_only
                                    }
                                )
                                val hintText = stringResource(
                                    id = if (hasMastodon) {
                                        R.string.check_in_message_formatting_hint
                                    } else {
                                        R.string.check_in_message_mentions_hint
                                    }
                                )
                                TooltipBox(
                                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                        TooltipAnchorPosition.Above,
                                        4.dp
                                    ),
                                    tooltip = {
                                        RichTooltip(
                                            title = { Text(text = hintTitle) }
                                        ) {
                                            Text(text = hintText)
                                        }
                                    },
                                    state = tooltipState
                                ) {
                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                tooltipState.show()
                                            }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_info),
                                            contentDescription = hintTitle,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                val currentLength = statusTextState.text.length
                                val remainingCritical = currentLength >= MAX_STATUS_LENGTH - 20
                                Text(
                                    text = "$currentLength / $MAX_STATUS_LENGTH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (remainingCritical) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Fahrttyp: Connected ToggleButton group (1-tap, no dialog)
            ExpressiveSectionEntrance(index = 1, isPreview = isPreview) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    val entries = StatusBusiness.entries
                    entries.forEachIndexed { index, business ->
                        val isSelected = selectedBusiness == business
                        ToggleButton(
                            checked = isSelected,
                            onCheckedChange = {
                                if (!isSelected) {
                                    view.performSegmentTickHaptic()
                                    onBusinessSelected(business)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = business.icon),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(id = business.title),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Group 2: Segmented metadata rows (Visibility, Co-travellers, Event)
            ExpressiveSectionEntrance(index = 2, isPreview = isPreview) {
                val showCoTravellersRow = !isEditMode
                val rows = buildList {
                    add("visibility")
                    if (showCoTravellersRow) add("co_travellers")
                    if (showEventsRow) add("event")
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    rows.forEachIndexed { index, rowId ->
                        val shape = segmentedShape(index, rows.lastIndex)
                        when (rowId) {
                            "visibility" -> {
                                OptionNavigationRow(
                                    iconRes = selectedVisibility.icon,
                                    title = stringResource(id = R.string.visibility),
                                    value = stringResource(id = selectedVisibility.title),
                                    shape = shape,
                                    onClick = onVisibilityClick
                                )
                            }
                            "co_travellers" -> {
                                Surface(
                                    shape = shape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onCoTravellersClick)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = 16.dp,
                                            vertical = if (selectedCoTravellers.isNotEmpty()) 12.dp else 14.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_also_check_in),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = stringResource(id = R.string.co_travellers_label),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selectedCoTravellers.isEmpty()) {
                                            Text(
                                                text = stringResource(id = R.string.add),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            CoTravellerAvatarStack(
                                                travellers = selectedCoTravellers,
                                                ringColor = MaterialTheme.colorScheme.surfaceContainer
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
                            }
                            "event" -> {
                                OptionNavigationRow(
                                    iconRes = if (selectedEvent == null) {
                                        R.drawable.ic_calendar
                                    } else {
                                        R.drawable.ic_calendar_checked
                                    },
                                    title = stringResource(id = R.string.event_label),
                                    value = selectedEvent?.name ?: stringResource(id = R.string.none),
                                    shape = shape,
                                    onClick = onEventClick
                                )
                            }
                        }
                    }
                }
            }

            // Group 3: Mastodon + Chain-Toot (only in create mode if Mastodon is linked)
            if (!isEditMode && hasMastodon) {
                Spacer(Modifier.height(14.dp))
                ExpressiveSectionEntrance(index = 3, isPreview = isPreview) {
                    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.Dp>()
                    val mainBottomRadius by animateDpAsState(
                        targetValue = if (shareOnMastodon) 6.dp else 24.dp,
                        animationSpec = spatialSpec,
                        label = "mastodonMainBottomRadius"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 24.dp,
                                topEnd = 24.dp,
                                bottomStart = mainBottomRadius,
                                bottomEnd = mainBottomRadius
                            ),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val next = !shareOnMastodon
                                    view.performToggleHaptic(next)
                                    onShareOnMastodonChange(next)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_mastodon),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(id = R.string.send_toot_title),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(id = R.string.send_toot_subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = shareOnMastodon,
                                    onCheckedChange = {
                                        view.performToggleHaptic(it)
                                        onShareOnMastodonChange(it)
                                    }
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = shareOnMastodon,
                            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                                expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
                            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                                shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec())
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 6.dp,
                                    topEnd = 6.dp,
                                    bottomStart = 24.dp,
                                    bottomEnd = 24.dp
                                ),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = !chainToot
                                        view.performToggleHaptic(next)
                                        onChainTootChange(next)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_chain),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(id = R.string.chain_toot_title),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(id = R.string.chain_toot_subtitle),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = chainToot,
                                        onCheckedChange = {
                                            view.performToggleHaptic(it)
                                            onChainTootChange(it)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Group 4: Manual time overrides (only in edit mode when within time window)
            if (isEditMode && (showManualDeparture || showManualArrival)) {
                Spacer(Modifier.height(14.dp))
                ExpressiveSectionEntrance(index = 3, isPreview = isPreview) {
                    val timeRows = buildList {
                        if (showManualDeparture) add("departure")
                        if (showManualArrival) add("arrival")
                    }
                    Column {
                        Text(
                            text = stringResource(id = R.string.override_times),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            timeRows.forEachIndexed { index, id ->
                                val shape = segmentedShape(index, timeRows.lastIndex)
                                if (id == "departure") {
                                    TimeOverrideRow(
                                        label = stringResource(id = R.string.departure),
                                        plannedTime = departureTime,
                                        manualTime = manualDepartureTime,
                                        shape = shape,
                                        onTimeChange = onManualDepartureTimeChange
                                    )
                                } else {
                                    TimeOverrideRow(
                                        label = stringResource(id = R.string.arrival),
                                        plannedTime = arrivalTime,
                                        manualTime = manualArrivalTime,
                                        shape = shape,
                                        onTimeChange = onManualArrivalTimeChange
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating centered Expressive primary CTA
        Button(
            onClick = {
                view.performConfirmHaptic()
                onSubmitClick()
            },
            enabled = !isCheckingIn,
            shapes = ButtonDefaults.shapes(),
            elevation = ButtonDefaults.elevatedButtonElevation(defaultElevation = 6.dp),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 16.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
                .height(56.dp)
        ) {
            if (isCheckingIn) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Icon(
                    painter = painterResource(
                        id = if (isEditMode) R.drawable.ic_check else R.drawable.ic_check_in
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(
                    id = if (isEditMode) R.string.save else R.string.check_in
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private val OnTimeLight = Color(0xFF147A2E)
private val OnTimeDark = Color(0xFF4ADE80)
private val MinorDelayTimeLight = Color(0xFFC65100)
private val MinorDelayTimeDark = Color(0xFFFFB74D)
private val MajorDelayTimeDark = Color(0xFFFF6B6B)
private val AlertRedLight = Color(0xFFB71C1C)

@Composable
private fun RouteStopTimeText(
    planned: ZonedDateTime?,
    real: ZonedDateTime?
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val displayTime = real ?: planned ?: return
    val delayMinutes = if (planned != null && real != null) {
        Duration.between(planned, real).toMinutes()
    } else {
        null
    }
    val timeColor = when {
        delayMinutes == null -> MaterialTheme.colorScheme.onSurface
        delayMinutes > 5 -> if (isDark) MajorDelayTimeDark else AlertRedLight
        delayMinutes > 0 -> if (isDark) MinorDelayTimeDark else MinorDelayTimeLight
        else -> if (isDark) OnTimeDark else OnTimeLight
    }

    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = getLocalTimeString(displayTime),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = timeColor,
            maxLines = 1,
            softWrap = false
        )
        if (delayMinutes != null && delayMinutes != 0L && planned != null) {
            val delta = if (delayMinutes > 0) "+$delayMinutes" else delayMinutes.toString()
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = getLocalTimeString(planned),
                    style = MaterialTheme.typography.labelSmall,
                    textDecoration = TextDecoration.LineThrough,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = delta,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = timeColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun MiniPerlschnurRoute(
    lineColor: Color,
    origin: String,
    originTimePlanned: ZonedDateTime?,
    originTimeReal: ZonedDateTime?,
    destination: String,
    destTimePlanned: ZonedDateTime?,
    destTimeReal: ZonedDateTime?,
    duration: String?,
    showEditDestination: Boolean,
    onEditDestinationClick: () -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer
    val showOrigin = origin.isNotBlank()
    val hasTimes = originTimePlanned != null || originTimeReal != null ||
        destTimePlanned != null || destTimeReal != null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasTimes) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = if (showOrigin) Arrangement.SpaceBetween else Arrangement.Center,
                    modifier = Modifier
                        .widthIn(min = 48.dp)
                        .fillMaxHeight()
                ) {
                    if (showOrigin) {
                        RouteStopTimeText(
                            planned = originTimePlanned,
                            real = originTimeReal
                        )
                    }
                    RouteStopTimeText(
                        planned = destTimePlanned,
                        real = destTimeReal
                    )
                }
                Spacer(Modifier.width(10.dp))
            }

            Canvas(
                modifier = Modifier
                    .width(20.dp)
                    .fillMaxHeight()
            ) {
                val cx = size.width / 2f
                if (showOrigin) {
                    val topY = 10.dp.toPx()
                    val botY = (size.height - 10.dp.toPx()).coerceAtLeast(topY + 12.dp.toPx())
                    drawLine(
                        color = lineColor,
                        start = Offset(cx, topY),
                        end = Offset(cx, botY),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = lineColor, radius = 7.dp.toPx(), center = Offset(cx, topY))
                    drawCircle(color = Color.White, radius = 2.8.dp.toPx(), center = Offset(cx, topY))
                    drawCircle(color = lineColor, radius = 7.dp.toPx(), center = Offset(cx, botY))
                    drawCircle(color = surfaceColor, radius = 3.dp.toPx(), center = Offset(cx, botY))
                } else {
                    val cy = size.height / 2f
                    drawCircle(color = lineColor, radius = 7.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = surfaceColor, radius = 3.dp.toPx(), center = Offset(cx, cy))
                }
            }
            Spacer(Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showOrigin) {
                    Text(
                        text = origin,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!duration.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = duration,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = destination,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showEditDestination) {
            Spacer(Modifier.width(8.dp))
            FilledTonalIconButton(onClick = onEditDestinationClick) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_edit),
                    contentDescription = stringResource(id = R.string.change_destination),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun OptionNavigationRow(
    @DrawableRes iconRes: Int,
    title: String,
    value: String,
    shape: RoundedCornerShape,
    onClick: () -> Unit
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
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
    }
}

@Composable
private fun CoTravellerAvatarStack(
    travellers: List<TrustedUser>,
    ringColor: Color
) {
    val visible = travellers.take(3)
    val overflow = travellers.size - visible.size
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .height(24.dp)
                .width(((visible.size - 1) * 16 + 24).dp)
        ) {
            visible.forEachIndexed { index, trustedUser ->
                Box(
                    modifier = Modifier
                        .padding(start = (index * 16).dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, ringColor, CircleShape)
                ) {
                    ProfilePicture(
                        name = trustedUser.user.name,
                        url = trustedUser.user.avatarUrl,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        if (overflow > 0) {
            Text(
                text = "+$overflow",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TimeOverrideRow(
    label: String,
    plannedTime: ZonedDateTime?,
    manualTime: ZonedDateTime?,
    shape: RoundedCornerShape,
    onTimeChange: (ZonedDateTime?) -> Unit
) {
    val initial = manualTime ?: plannedTime ?: ZonedDateTime.now()
    var datePickerVisible by remember { mutableStateOf(false) }
    var timePickerVisible by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initial.toInstant().toEpochMilli()
    )
    val timePickerState = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute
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
                Row {
                    if (manualTime != null) {
                        TextButton(
                            onClick = {
                                onTimeChange(null)
                                datePickerVisible = false
                            },
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(text = stringResource(id = R.string.reset_time))
                        }
                    }
                    TextButton(
                        onClick = { datePickerVisible = false },
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text(text = stringResource(id = android.R.string.cancel))
                    }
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
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val selected = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.systemDefault())
                                .withHour(timePickerState.hour)
                                .withMinute(timePickerState.minute)
                                .withSecond(0)
                                .withNano(0)
                            onTimeChange(selected)
                        }
                        timePickerVisible = false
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

    val valueText = when {
        manualTime != null && plannedTime != null -> {
            val deltaMinutes = Duration.between(plannedTime, manualTime).toMinutes()
            val formatted = getLocalTimeString(manualTime)
            when {
                deltaMinutes > 0 -> "$formatted (+$deltaMinutes)"
                deltaMinutes < 0 -> "$formatted ($deltaMinutes)"
                else -> formatted
            }
        }
        manualTime != null -> getLocalTimeString(manualTime)
        plannedTime != null -> stringResource(
            id = R.string.planned_time,
            getLocalTimeString(plannedTime)
        )
        else -> stringResource(id = R.string.add)
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                datePickerState.selectedDateMillis = (manualTime ?: plannedTime ?: ZonedDateTime.now())
                    .toInstant()
                    .toEpochMilli()
                datePickerVisible = true
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_time),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (manualTime != null) FontWeight.Bold else FontWeight.Normal,
                color = if (manualTime != null) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_edit),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SelectStatusVisibilitySheet(
    selectedVisibility: StatusVisibility,
    onVisibilitySelected: (StatusVisibility) -> Unit
) {
    val entries = StatusVisibility.entries
    val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp + navigationBarsBottom),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = stringResource(id = R.string.title_select_visibility),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
        )
        entries.forEachIndexed { index, visibility ->
            val isSelected = visibility == selectedVisibility
            Surface(
                shape = segmentedShape(index, entries.lastIndex),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onVisibilitySelected(visibility) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = visibility.icon),
                        contentDescription = null,
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(id = visibility.title),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_check),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectEventSheet(
    activeEvents: List<Event>,
    selectedEvent: Event?,
    onEventSelected: (Event?) -> Unit
) {
    val events: List<Event?> = listOf(null) + activeEvents
    val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp + navigationBarsBottom),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = stringResource(id = R.string.title_select_event),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )
        Text(
            text = stringResource(id = R.string.hint_event_missing),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
        )
        events.forEachIndexed { index, event ->
            val isSelected = event?.id == selectedEvent?.id
            Surface(
                shape = segmentedShape(index, events.lastIndex),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEventSelected(event) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (event == null) R.drawable.ic_remove else R.drawable.ic_calendar
                        ),
                        contentDescription = null,
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = event?.name ?: stringResource(id = R.string.reset_selection),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (event == null) {
                                stringResource(R.string.no_event_check_in)
                            } else {
                                stringResource(
                                    id = R.string.date_range,
                                    getLocalDateString(event.begin),
                                    getLocalDateString(event.end)
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    if (isSelected) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_check),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectCoTravellersSheet(
    initialSelection: List<TrustedUser>,
    onUsersSelected: (List<TrustedUser>) -> Unit
) {
    val viewModel: TrustedUsersViewModel = viewModel()
    val trustingPersons = remember { mutableStateListOf<TrustedUser>() }
    val selectedIds = remember {
        mutableStateListOf<Int>().apply {
            addAll(initialSelection.map { it.user.id })
        }
    }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isLoading = true
        val trusting = viewModel.getTrustingUsers()
        if (trusting != null) {
            trustingPersons.clear()
            trustingPersons.addAll(trusting)
        }
        isLoading = false
    }

    val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Pinned header with always-visible confirm action
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.select_co_travellers),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(id = R.string.only_check_in_persons),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isLoading && trustingPersons.isNotEmpty()) {
                Button(
                    onClick = {
                        onUsersSelected(trustingPersons.filter { it.user.id in selectedIds })
                    },
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (selectedIds.isEmpty()) {
                            stringResource(id = R.string.done)
                        } else {
                            "${stringResource(id = R.string.done)} (${selectedIds.size})"
                        },
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (isLoading) {
            DataLoading()
            Spacer(Modifier.height(16.dp + navigationBarsBottom))
        } else if (trustingPersons.isEmpty()) {
            Text(
                text = stringResource(id = R.string.no_person_allowed_check_in),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp + navigationBarsBottom))
        } else {
            val view = LocalView.current
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp + navigationBarsBottom),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                trustingPersons.forEachIndexed { index, user ->
                    val checked = user.user.id in selectedIds
                    val toggle: (Boolean) -> Unit = { next ->
                        view.performToggleHaptic(next)
                        if (next) {
                            if (user.user.id !in selectedIds) selectedIds.add(user.user.id)
                        } else {
                            selectedIds.remove(user.user.id)
                        }
                    }
                    Surface(
                        shape = segmentedShape(index, trustingPersons.lastIndex),
                        color = if (checked) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { toggle(!checked) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = toggle
                            )
                            ProfilePicture(
                                name = user.user.name,
                                url = user.user.avatarUrl,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "@${user.user.username}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (checked) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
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

@Composable
private fun formatTripDuration(start: ZonedDateTime, end: ZonedDateTime): String? {
    val minutes = Duration.between(start, end).toMinutes()
    if (minutes <= 0) return null
    val hours = (minutes / 60).toInt()
    val remMinutes = (minutes % 60).toInt()
    return when {
        hours > 0 && remMinutes > 0 -> stringResource(R.string.duration_hours_minutes, hours, remMinutes)
        hours > 0 -> stringResource(R.string.duration_hours, hours)
        else -> stringResource(R.string.duration_minutes, remMinutes)
    }
}

private fun formatShortDate(date: ZonedDateTime): String {
    val formatter = DateTimeFormatter.ofPattern("EEE, d. MMM", Locale.getDefault())
    return date.format(formatter)
}

@Preview(name = "Check-In erstellen (Light)", device = Devices.PHONE, showSystemUi = false)
@Composable
private fun CheckInCreateLightPreview() {
    val dep = ZonedDateTime.of(2026, 12, 19, 13, 20, 0, 0, ZoneId.systemDefault())
    val arr = ZonedDateTime.of(2026, 12, 19, 15, 42, 0, 0, ZoneId.systemDefault())
    MainTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CheckInContent(
                modifier = Modifier.padding(horizontal = 16.dp),
                travelTypeIcon = R.drawable.ic_train,
                travelTypeLabel = R.string.product_type_train,
                lineName = "ICE 572",
                lineColor = "EC0016",
                textColor = "FFFFFF",
                origin = "Frankfurt (Main) Hbf",
                destination = "Kassel-Wilhelmshöhe",
                tripDestination = "Hamburg-Altona",
                departureTime = dep,
                departureTimeReal = dep.plusMinutes(3),
                arrivalTime = arr,
                arrivalTimeReal = arr.plusMinutes(7),
                statusTextState = rememberTextFieldState(),
                displayUserResults = false,
                usersQuerying = false,
                userResults = emptyList(),
                onUserSuggestionClick = {},
                customEmojiResults = emptyList(),
                onEmojiSuggestionClick = {},
                selectedBusiness = StatusBusiness.PRIVATE,
                onBusinessSelected = {},
                selectedVisibility = StatusVisibility.PUBLIC,
                onVisibilityClick = {},
                selectedCoTravellers = emptyList(),
                onCoTravellersClick = {},
                showEventsRow = true,
                selectedEvent = Event(
                    id = 1,
                    name = "Glühweinbahn Tram 88 Schöneiche/Rüdersdorf (4. Advent)",
                    slug = "gluehweinbahn",
                    hashtag = "glühweinbahn",
                    host = "tram88",
                    url = "",
                    begin = dep,
                    end = arr,
                    station = null
                ),
                onEventClick = {},
                hasMastodon = true,
                shareOnMastodon = true,
                onShareOnMastodonChange = {},
                chainToot = true,
                onChainTootChange = {},
                isEditMode = false,
                onChangeDestinationClick = {},
                showManualDeparture = false,
                manualDepartureTime = null,
                onManualDepartureTimeChange = {},
                showManualArrival = false,
                manualArrivalTime = null,
                onManualArrivalTimeChange = {},
                isCheckingIn = false,
                onSubmitClick = {}
            )
        }
    }
}

@Preview(
    name = "Check-In erstellen (Dark)",
    device = Devices.PHONE,
    showSystemUi = false,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun CheckInCreateDarkPreview() {
    CheckInCreateLightPreview()
}

@Preview(name = "Check-In bearbeiten", device = Devices.PHONE, showSystemUi = false)
@Composable
private fun CheckInEditPreview() {
    val dep = ZonedDateTime.of(2026, 12, 19, 13, 20, 0, 0, ZoneId.systemDefault())
    val arr = ZonedDateTime.of(2026, 12, 19, 15, 42, 0, 0, ZoneId.systemDefault())
    MainTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CheckInContent(
                modifier = Modifier.padding(horizontal = 16.dp),
                travelTypeIcon = R.drawable.ic_train,
                travelTypeLabel = R.string.product_type_train,
                lineName = "ICE 572",
                lineColor = "EC0016",
                textColor = "FFFFFF",
                origin = "Frankfurt (Main) Hbf",
                destination = "Kassel-Wilhelmshöhe",
                tripDestination = "Hamburg-Altona",
                departureTime = dep,
                departureTimeReal = null,
                arrivalTime = arr,
                arrivalTimeReal = null,
                statusTextState = rememberTextFieldState("Endlich unterwegs Richtung Kassel!"),
                displayUserResults = false,
                usersQuerying = false,
                userResults = emptyList(),
                onUserSuggestionClick = {},
                customEmojiResults = emptyList(),
                onEmojiSuggestionClick = {},
                selectedBusiness = StatusBusiness.BUSINESS,
                onBusinessSelected = {},
                selectedVisibility = StatusVisibility.PUBLIC,
                onVisibilityClick = {},
                selectedCoTravellers = emptyList(),
                onCoTravellersClick = {},
                showEventsRow = true,
                selectedEvent = null,
                onEventClick = {},
                hasMastodon = true,
                shareOnMastodon = false,
                onShareOnMastodonChange = {},
                chainToot = false,
                onChainTootChange = {},
                isEditMode = true,
                onChangeDestinationClick = {},
                showManualDeparture = true,
                manualDepartureTime = null,
                onManualDepartureTimeChange = {},
                showManualArrival = true,
                manualArrivalTime = arr.plusMinutes(6),
                onManualArrivalTimeChange = {},
                isCheckingIn = false,
                onSubmitClick = {}
            )
        }
    }
}
