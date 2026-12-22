package de.hbch.traewelling.ui.statusDetail

import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.hbch.traewelling.R
import de.hbch.traewelling.api.ApiError
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.models.status.StatusVisibility
import de.hbch.traewelling.api.models.user.User
import de.hbch.traewelling.shared.LoggedInUserViewModel
import de.hbch.traewelling.shared.SettingsViewModel
import de.hbch.traewelling.theme.LocalFont
import de.hbch.traewelling.theme.MainTheme
import de.hbch.traewelling.ui.checkInResult.CoTraveller
import de.hbch.traewelling.ui.composables.ApiErrorCard
import de.hbch.traewelling.ui.composables.ButtonWithIconAndText
import de.hbch.traewelling.ui.composables.DataLoading
import de.hbch.traewelling.ui.composables.OpenRailwayMapView
import de.hbch.traewelling.ui.composables.ProfilePicture
import de.hbch.traewelling.ui.composables.RoutePolylineLayer
import de.hbch.traewelling.ui.composables.extractPositionsFromGeoJson
import de.hbch.traewelling.ui.composables.toBoundingBox
import de.hbch.traewelling.ui.composables.toInitialCameraPosition
import de.hbch.traewelling.ui.include.status.CheckInCard
import de.hbch.traewelling.ui.include.status.CheckInCardViewModel
import de.hbch.traewelling.ui.tag.StatusTags
import de.hbch.traewelling.util.performToggleHaptic
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.maplibre.compose.map.MapState
import java.time.format.DateTimeFormatter
import kotlin.time.Duration.Companion.milliseconds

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
    var mapExpanded by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Status?>(null) }
    var loadError by remember { mutableStateOf<ApiError?>(null) }
    var retryTrigger by remember { mutableIntStateOf(0) }
    val currentStatus = status
    var operator by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val settingsViewModel: SettingsViewModel = viewModel(
        viewModelStoreOwner = LocalContext.current as ViewModelStoreOwner
    )
    val appPreferences by settingsViewModel.appPreferences.collectAsStateWithLifecycle()
    val displayTagsInCard = appPreferences.displayTagsInCard
    var displayMap by remember { mutableStateOf<Boolean?>(null) }
    val scrollState = rememberScrollState()

    LaunchedEffect(statusId, retryTrigger) {
        if (status == null) {
            loadError = null
            when (val result = statusDetailViewModel.getStatusById(statusId)) {
                is ApiResult.Success -> {
                    operator = result.data.journey.operator?.name
                    status = result.data
                    statusLoaded(result.data)
                }
                else -> loadError = result.errorOrNull()
            }
        }
    }

    val error = loadError
    if (error != null && currentStatus == null) {
        ApiErrorCard(
            error = error,
            modifier = modifier,
            onRetry = { retryTrigger++ }
        )
        return
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState, enabled = !mapExpanded),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val mapModifier = Modifier
                .fillMaxWidth()
                .height(if (mapExpanded) fullHeight else fullHeight * 0.5f)
                .animateContentSize()
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                if (currentStatus != null) {
                    StatusDetailMap(
                        modifier = mapModifier.align(Alignment.TopCenter),
                        status = currentStatus,
                        statusDetailViewModel = statusDetailViewModel,
                        mapLoaded = { displayMap = it }
                    )
                    if (displayMap == true) {
                        val view = LocalView.current
                        IconToggleButton(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp),
                            checked = mapExpanded,
                            onCheckedChange = {
                                mapExpanded = it
                                view.performToggleHaptic(it)
                            },
                            shapes = IconButtonDefaults.toggleableShapes(),
                            colors = IconButtonDefaults.filledIconToggleButtonColors()
                        ) {
                            AnimatedContent(mapExpanded, label = "MapExpansionIcon") {
                                val iconSource =
                                    if (it) R.drawable.ic_fullscreen_exit else R.drawable.ic_fullscreen
                                Icon(
                                    painter = painterResource(id = iconSource),
                                    contentDescription = null
                                )
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(!mapExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CheckInCard(
                        checkInCardViewModel = checkInCardViewModel,
                        status = status,
                        joinConnection = joinConnection,
                        loggedInUserViewModel = loggedInUserViewModel,
                        onDeleted = statusDeleted,
                        handleEditClicked = statusEdit,
                        displayLongDate = true,
                        userSelected = userSelected
                    )
                    if (!displayTagsInCard && status != null) {
                        StatusTags(
                            statusId = statusId,
                            modifier = Modifier.fillMaxWidth(),
                            isOwnStatus = (loggedInUserViewModel?.loggedInUser?.value?.id
                                ?: -1) == status?.user?.id,
                            defaultVisibility = loggedInUserViewModel?.defaultStatusVisibility
                                ?: StatusVisibility.PUBLIC,
                            tags = status?.tags ?: listOf(),
                            onTagsChanged = { updatedTags ->
                                status?.tags = updatedTags
                            }
                        )
                    }
                    if (displayMap == false) {
                        Text(
                            text = stringResource(R.string.no_map_for_check_in),
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                    status?.likes?.let {
                        if (it > 0) {
                            StatusLikes(
                                statusId = statusId,
                                likes = it,
                                statusDetailViewModel = statusDetailViewModel,
                                modifier = Modifier.fillMaxWidth(),
                                userSelected = userSelected
                            )
                        }
                    }
                    val dStatus = status
                    if (dStatus != null) {
                        CoTravellers(
                            status = dStatus,
                            modifier = Modifier.fillMaxWidth(),
                            statusSelected = statusSelected
                        )
                    }
                    val journeyNumber =
                        dStatus?.journey?.manualJourneyNumber ?: dStatus?.journey?.journeyNumber
                    if (dStatus != null && journeyNumber != null) {
                        ButtonWithIconAndText(
                            modifier = Modifier.fillMaxWidth(),
                            text = stringResource(id = R.string.open_with_bahnexpert),
                            drawableId = R.drawable.ic_train,
                            onClick = {
                                val intent = CustomTabsIntent.Builder()
                                    .setShowTitle(false)
                                    .build()

                                // Extract the train type, if available (e.g., RE, ICE)
                                val trainType = dStatus.journey.line.takeWhile { it.isLetter() }

                                val isoDate =
                                    DateTimeFormatter.ISO_INSTANT.format(dStatus.journey.origin.departurePlanned)

                                val uri = Uri.Builder()
                                    .scheme("https")
                                    .authority("bahn.expert")
                                    .appendPath("details")
                                    .appendPath(trainType + journeyNumber)
                                    .appendPath(isoDate)
                                    .build()

                                intent.launchUrl(
                                    context,
                                    uri
                                )

                            }
                        )
                    }
                    if (operator != null) {
                        Text(
                            text = operator ?: "",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.End,
                            style = LocalFont.current.labelMedium
                        )
                    }
                    if (status != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            if (status?.isTraewelldroidCheckIn == true) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_logo),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                            }
                            Text(
                                text = stringResource(
                                    id = R.string.checked_in_with,
                                    status?.client?.name ?: "Träwelling"
                                ),
                                style = LocalFont.current.labelMedium,
                                maxLines = 2
                            )
                        }
                    }
                    Text(
                        text = status?.journey?.dataSource?.attribution ?: "",
                        style = LocalFont.current.labelSmall,
                        fontStyle = FontStyle.Italic,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusDetailMap(
    modifier: Modifier = Modifier,
    status: Status,
    statusDetailViewModel: StatusDetailViewModel,
    mapLoaded: (Boolean) -> Unit,
) {
    var featureCollection: de.hbch.traewelling.api.models.polyline.FeatureCollection? by remember { mutableStateOf(null) }
    var mapView: MapState? = remember { null }

    LaunchedEffect(status.id) {
        if (featureCollection == null) {
            statusDetailViewModel.getPolylineForStatus(status.id)?.let {
                featureCollection = it
                mapLoaded(!it.features.isNullOrEmpty())
            }
        }
    }

    val coords = remember(featureCollection) {
        val gson = com.google.gson.Gson()
        extractPositionsFromGeoJson(gson.toJsonTree(featureCollection))
    }

    LaunchedEffect(coords, mapView) {
        val map = mapView ?: return@LaunchedEffect
        coords.toBoundingBox()?.let { bbox ->
            snapshotFlow { map.viewport }
                .first { viewport -> viewport != null }

            map.animateCameraToBounds(
                boundingBox = bbox,
                fit = org.maplibre.compose.camera.CameraFit(
                    fitPadding = org.maplibre.compose.util.DpPadding(72.dp, 72.dp, 72.dp, 72.dp)
                ),
                animation = org.maplibre.compose.camera.CameraAnimation.Ease { duration = 100.milliseconds }
            )
            mapLoaded(true)
        }
    }

    val initialCameraPosition = remember(coords) {
        coords.toInitialCameraPosition() ?: org.maplibre.compose.camera.CameraPosition()
    }

    if (featureCollection?.features?.isNotEmpty() == true) {
        ElevatedCard(
            modifier = modifier
                .fillMaxWidth(),
        ) {
            OpenRailwayMapView(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                initialCameraPosition = initialCameraPosition,
                onMapReady = {
                    mapView = it
                }
            ) {
                RoutePolylineLayer(
                    geoJson = featureCollection,
                    defaultColorHex = status.journey.lineColor
                )
            }
        }
    }
}

@Composable
private fun StatusLikes(
    statusId: Int,
    likes: Int,
    statusDetailViewModel: StatusDetailViewModel,
    modifier: Modifier = Modifier,
    userSelected: (String, Boolean, Boolean) -> Unit = { _, _, _ -> }
) {
    var cardExpanded by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val expandAction: () -> Unit = { cardExpanded = !cardExpanded }
    val likeUsers = remember { mutableStateListOf<User>() }

    LaunchedEffect(cardExpanded) {
        if (cardExpanded && likeUsers.isEmpty()) {
            isLoading = true
            statusDetailViewModel.getLikesForStatus(statusId)?.let {
                likeUsers.clear()
                likeUsers.addAll(it)
            }
            isLoading = false
        }
    }

    ElevatedCard(
        onClick = expandAction,
        modifier = modifier
    ) {
        var contentModifier = Modifier.padding(horizontal = 16.dp)
        if (cardExpanded) {
            contentModifier = contentModifier.padding(bottom = 8.dp)
        }
        Column(
            modifier = contentModifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.likes, likes),
                    style = LocalFont.current.bodyLarge
                )
                IconButton(
                    onClick = expandAction,
                    shapes = IconButtonDefaults.shapes()
                ) {
                    AnimatedContent(cardExpanded, label = "CardExpansionIcon") {
                        val icon =
                            if (it)
                                R.drawable.ic_expand_less
                            else
                                R.drawable.ic_expand_more
                        Icon(
                            painter = painterResource(id = icon),
                            contentDescription = null
                        )
                    }
                }
            }
            AnimatedVisibility(cardExpanded) {
                if (isLoading) {
                    DataLoading()
                } else {
                    if (likeUsers.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            likeUsers.forEach {
                                Liker(
                                    user = it,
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
            .clickable { userSelected(user.username, user.privateProfile, user.following) }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            ProfilePicture(
                user = user,
                modifier = Modifier
                    .width(24.dp)
                    .height(24.dp)
            )
            Text(
                text = "@${user.username}",
                fontWeight = FontWeight.ExtraBold
            )
        }
        Icon(
            painter = painterResource(id = R.drawable.ic_select),
            contentDescription = null
        )
    }
}

@Composable
private fun CoTravellers(
    status: Status,
    modifier: Modifier = Modifier,
    statusSelected: (Int) -> Unit = { }
) {
    val viewModel: StatusDetailViewModel = viewModel()
    val coroutineScope = rememberCoroutineScope()
    var requested by remember { mutableStateOf(false) }
    val coTravellers = remember { mutableStateListOf<Status>() }
    val coTravellerCount by remember { derivedStateOf { coTravellers.size } }

    var cardExpanded by remember { mutableStateOf(false) }
    val expandAction: () -> Unit = { cardExpanded = !cardExpanded }

    LaunchedEffect(requested) {
        if (!requested) {
            requested = true
            coroutineScope.launch {
                val statuses = viewModel.getStatusesForTrip(status.journey.tripId, status.id)
                coTravellers.clear()
                coTravellers.addAll(statuses)
            }
        }
    }

    if (coTravellerCount > 0) {
        ElevatedCard(
            modifier = modifier,
            onClick = expandAction
        ) {
            var contentModifier = Modifier.padding(horizontal = 16.dp)
            if (cardExpanded) {
                contentModifier = contentModifier.padding(bottom = 8.dp)
            }
            Column(
                modifier = contentModifier,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(id = R.string.co_travellers_count, coTravellerCount),
                        style = LocalFont.current.bodyLarge
                    )
                    IconButton(
                        onClick = expandAction,
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        AnimatedContent(cardExpanded, label = "CardExpansionIcon") {
                            val icon =
                                if (it)
                                    R.drawable.ic_expand_less
                                else
                                    R.drawable.ic_expand_more
                            Icon(
                                painter = painterResource(id = icon),
                                contentDescription = null
                            )
                        }
                    }
                }
                AnimatedVisibility(cardExpanded) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.co_traveller_visibility_restriction),
                            modifier = Modifier.padding(bottom = 6.dp),
                            style = LocalFont.current.labelMedium
                        )
                        coTravellers.forEach {
                            CoTraveller(
                                status = it,
                                modifier = Modifier.clickable { statusSelected(it.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}



@Preview
@Composable
private fun StatusDetailPreview() {
    MainTheme {
        StatusDetail(
            modifier = Modifier.fillMaxWidth(),
            statusId = 1117900,
            joinConnection = { }
        )
    }
}
