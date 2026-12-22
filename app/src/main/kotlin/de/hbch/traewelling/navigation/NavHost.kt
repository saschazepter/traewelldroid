package de.hbch.traewelling.navigation

import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ShortcutManager
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDeepLink
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.jcloquell.androidsecurestorage.SecureStorage
import de.hbch.traewelling.R
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.models.trip.ProductType
import de.hbch.traewelling.api.models.trip.Trip
import de.hbch.traewelling.shared.CheckInViewModel
import de.hbch.traewelling.shared.EventViewModel
import de.hbch.traewelling.shared.LoggedInUserViewModel
import de.hbch.traewelling.shared.SettingsViewModel
import de.hbch.traewelling.shared.SharedValues
import de.hbch.traewelling.ui.activeCheckins.EnRoute
import de.hbch.traewelling.ui.checkIn.CheckIn
import de.hbch.traewelling.ui.checkIn.CheckInTopBarState
import de.hbch.traewelling.ui.checkInResult.CheckInResultView
import de.hbch.traewelling.ui.dashboard.Dashboard
import de.hbch.traewelling.ui.followers.ManageFollowers
import de.hbch.traewelling.ui.info.InfoActivity
import de.hbch.traewelling.ui.main.MainActivity
import de.hbch.traewelling.ui.manualTrip.ManualTripCreation
import de.hbch.traewelling.ui.notifications.Notifications
import de.hbch.traewelling.ui.notifications.NotificationsViewModel
import de.hbch.traewelling.ui.searchConnection.SearchConnection
import de.hbch.traewelling.ui.searchConnection.StationTopBarState
import de.hbch.traewelling.ui.selectDestination.DestinationTopBarState
import de.hbch.traewelling.ui.selectDestination.SelectDestination
import de.hbch.traewelling.ui.settings.Settings
import de.hbch.traewelling.ui.statistics.DailyStatistics
import de.hbch.traewelling.ui.statistics.Statistics
import de.hbch.traewelling.ui.statusDetail.StatusDetail
import de.hbch.traewelling.ui.user.EditProfile
import de.hbch.traewelling.ui.user.Profile
import de.hbch.traewelling.ui.user.ProfileTopBarState
import de.hbch.traewelling.ui.user.TrustedUsers
import de.hbch.traewelling.util.HOME
import de.hbch.traewelling.util.popBackStackAndNavigate
import de.hbch.traewelling.util.shareStatus
import de.hbch.traewelling.util.toShortcut
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@Composable
fun TraewelldroidNavHost(
    navController: NavHostController,
    loggedInUserViewModel: LoggedInUserViewModel,
    eventViewModel: EventViewModel,
    checkInViewModel: CheckInViewModel,
    notificationsViewModel: NotificationsViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER")
    onFloatingActionButtonChange: (Int, Int, () -> Unit) -> Unit = { _, _, _ -> },
    onResetFloatingActionButton: () -> Unit = { },
    onMenuChange: (List<ComposeMenuItem>) -> Unit = { },
    onNotificationCountChange: () -> Unit = { },
    onTopBarProfileChange: (ProfileTopBarState?) -> Unit = { },
    onClearTopBarProfile: (String) -> Unit = { },
    onTopBarStationChange: (StationTopBarState?) -> Unit = { },
    onClearTopBarStation: (String) -> Unit = { },
    onTopBarDestinationChange: (DestinationTopBarState?) -> Unit = { },
    onClearTopBarDestination: (String) -> Unit = { },
    onTopBarCheckInChange: (CheckInTopBarState?) -> Unit = { },
    onClearTopBarCheckIn: (String) -> Unit = { }
) {
    val context = LocalContext.current
    val settingsViewModel: SettingsViewModel = viewModel()
    val secureStorage = SecureStorage(context)

    val navToSearchConnections: (Int, ZonedDateTime?) -> Unit = { station, date ->
        val formattedDate =
            if (date == null)
                ""
            else 
                DateTimeFormatter.ISO_DATE_TIME.format(date)

        navController.navigate(
            SearchConnection(station, formattedDate)
        )
    }
    val navToStatusDetails: (Int) -> Unit = { statusId ->
        navController.navigate(
            StatusDetails(statusId)
        )
    }
    val navToUserProfile: (String, Boolean, Boolean) -> Unit = { username, isPrivateProfile, isFollowing ->
        navController.navigate(
            PersonalProfile(username, isPrivateProfile, isFollowing)
        )
    }

    val navToEditCheckIn: (Status) -> Unit = {
        checkInViewModel.lineName = it.journey.line
        checkInViewModel.lineId = it.journey.lineId
        checkInViewModel.lineColor = it.journey.lineColor
        checkInViewModel.textColor = it.journey.textColor
        checkInViewModel.message.postValue(it.body)
        checkInViewModel.statusVisibility.postValue(it.visibility)
        checkInViewModel.statusBusiness.postValue(it.business)
        checkInViewModel.origin = it.journey.origin.station.name
        checkInViewModel.destination = it.journey.destination.station.name
        checkInViewModel.tripDestination = it.journey.destination.station.name
        checkInViewModel.destinationId = it.journey.destination.station.id
        checkInViewModel.departureTime = it.journey.origin.departurePlanned
        checkInViewModel.departureTimeReal = it.journey.origin.departureReal
        checkInViewModel.manualDepartureTime = it.journey.departureManual
        checkInViewModel.arrivalTime = it.journey.destination.arrivalPlanned
        checkInViewModel.arrivalTimeReal = it.journey.destination.arrivalReal
        checkInViewModel.manualArrivalTime = it.journey.arrivalManual
        checkInViewModel.originId = it.journey.origin.station.id
        checkInViewModel.tripId = it.journey.hafasTripId
        checkInViewModel.editStatusId = it.id
        checkInViewModel.category = it.journey.safeProductType
        checkInViewModel.travelType = it.journey.travelType
        checkInViewModel.event.postValue(it.event)

        navController.navigate(
            CheckIn(true)
        )
    }

    val navToJoinConnection: (Status) -> Unit = { status ->
        checkInViewModel.reset()
        checkInViewModel.lineName = status.journey.line
        checkInViewModel.lineId = status.journey.lineId
        checkInViewModel.lineColor = status.journey.lineColor
        checkInViewModel.textColor = status.journey.textColor
        checkInViewModel.tripId = status.journey.hafasTripId
        checkInViewModel.origin = status.journey.origin.station.name
        checkInViewModel.originId = status.journey.origin.station.id
        checkInViewModel.departureTime = status.journey.origin.departurePlanned
        checkInViewModel.departureTimeReal = status.journey.origin.departureReal
        checkInViewModel.destinationId = status.journey.destination.station.id
        checkInViewModel.arrivalTime = status.journey.destination.arrivalPlanned
        checkInViewModel.arrivalTimeReal = status.journey.destination.arrivalReal
        checkInViewModel.category = status.journey.safeProductType
        checkInViewModel.travelType = status.journey.travelType
        checkInViewModel.destination = status.journey.destination.station.name
        checkInViewModel.tripDestination = status.journey.destination.station.name
        checkInViewModel.event.postValue(status.event)

        navController.navigate(
            CheckIn()
        )
    }

    val navToSelectDestination: (Trip) -> Unit = { trip ->
        checkInViewModel.reset()
        checkInViewModel.lineName = trip.lineName
        checkInViewModel.lineId = trip.lineId
        checkInViewModel.lineColor = trip.lineColor
        checkInViewModel.textColor = null
        checkInViewModel.tripId = trip.id.toString()
        checkInViewModel.originId = trip.origin.id
        checkInViewModel.originEvaIdentifier = trip.origin.evaIdentifier
        val firstStop = trip.stopovers.first()
        checkInViewModel.departureTime = firstStop.departurePlanned
        checkInViewModel.departureTimeReal = firstStop.departureReal
        checkInViewModel.category = trip.category ?: ProductType.UNKNOWN
        checkInViewModel.travelType = trip.travelType
        checkInViewModel.origin = trip.origin.name
        checkInViewModel.tripDestination = trip.destination.name

        navController.navigate(
            SelectDestination(false)
        )
    }

    NavHost(
        navController = navController,
        startDestination = Dashboard,
        popExitTransition = {
            scaleOut(
                targetScale = 0.9f,
                transformOrigin = TransformOrigin(pivotFractionX = 0.5f, pivotFractionY = 0.5f)
            )
        },
        popEnterTransition = {
            EnterTransition.None
        },
        modifier = modifier
    ) {
        screenComposable<Dashboard> {
            var initialized by remember { mutableStateOf(false) }
            if (!initialized) {
                onMenuChange(listOf())
                initialized = true
            }

            Dashboard(
                loggedInUserViewModel = loggedInUserViewModel,
                searchConnectionsAction = navToSearchConnections,
                statusSelectedAction = navToStatusDetails,
                userSelectedAction = navToUserProfile,
                statusEditAction = navToEditCheckIn,
                joinConnection = navToJoinConnection
            )
            onResetFloatingActionButton()
        }

        screenComposable<EnRoute> {
            var initialized by remember { mutableStateOf(false) }
            if (!initialized) {
                onMenuChange(listOf())
                initialized = true
            }
            EnRoute(
                loggedInUserViewModel = loggedInUserViewModel,
                statusSelectedAction = navToStatusDetails,
                userSelectedAction = navToUserProfile,
                statusEditAction = navToEditCheckIn,
                joinConnection = navToJoinConnection
            )
        }
        screenComposable<Notifications> {
            var initialized by remember { mutableStateOf(false) }
            val coroutineScope = rememberCoroutineScope()
            if (!initialized) {
                onMenuChange(listOf(
                    ComposeMenuItem(
                        R.string.mark_all_as_read,
                        R.drawable.ic_mark_all_as_read
                    ) {
                        coroutineScope.launch {
                            if (notificationsViewModel.markAllAsRead()) {
                                onNotificationCountChange()
                                navController.popBackStack()
                                navController.navigate(Notifications) {
                                    navController.graph.startDestinationRoute?.let { screenRoute ->
                                        popUpTo(screenRoute) {
                                            inclusive = true
                                        }
                                    }
                                    launchSingleTop = true
                                }
                            }
                        }
                    }
                ))
                initialized = true
            }
            Notifications(
                notificationsViewModel = notificationsViewModel,
                navHostController = navController,
                unreadNotificationsChanged = onNotificationCountChange
            )
        }
        screenComposable<Statistics> {
            var initialized by remember { mutableStateOf(false) }
            if (!initialized) {
                onMenuChange(listOf())
                initialized = true
            }
            Statistics(
                modifier = Modifier.padding(bottom = 8.dp)
            )
            onResetFloatingActionButton()
        }
        screenComposable<PersonalProfile>(
            deepLinks = PersonalProfile.deepLinks.toNavDeepLinks()
        ) {
            val profile: PersonalProfile = it.toRoute()
            var initialized by remember { mutableStateOf(false) }
            if (!initialized) {
                val menuItems = mutableListOf<ComposeMenuItem>()
                if (profile.username == null) {
                    menuItems.addAll(
                        listOf(
                            ComposeMenuItem(
                                R.string.information,
                                R.drawable.ic_privacy
                            ) {
                                context.startActivity(Intent(context, InfoActivity::class.java))
                            },
                            ComposeMenuItem(
                                R.string.settings,
                                R.drawable.ic_settings
                            ) {
                                navController.navigate(Settings) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    )
                }
                onMenuChange(menuItems)
                initialized = true
            }

            Profile(
                username = profile.username,
                ownerKey = it.id,
                isPrivateProfile = profile.isPrivateProfile,
                isFollowing = profile.isFollowing,
                loggedInUserViewModel = loggedInUserViewModel,
                stationSelectedAction = navToSearchConnections,
                statusSelectedAction = navToStatusDetails,
                statusEditAction = navToEditCheckIn,
                dailyStatisticsSelectedAction = { date ->
                    val formatted = DateTimeFormatter.ISO_DATE.format(date)
                    navController.navigate(DailyStatistics(formatted))
                },
                userSelectedAction = navToUserProfile,
                joinConnection = navToJoinConnection,
                onTopBarProfileChange = onTopBarProfileChange,
                onClearTopBarProfile = onClearTopBarProfile
            )

            onResetFloatingActionButton()
        }
        screenComposable<ProfileEdit> {
            EditProfile(
                snackbarHostState = snackbarHostState,
                manageTrustedUsers = {
                    navController.navigate(TrustedUsers) {
                        launchSingleTop = true
                    }
                }
            )
        }
        screenComposable<ManageFollowers>(deepLinks = ManageFollowers.deepLinks.toNavDeepLinks()) {
            val data: ManageFollowers = it.toRoute()
            ManageFollowers(
                snackbarHostState = snackbarHostState,
                showFollowRequests = data.followRequests,
                userSelectedAction = navToUserProfile
            )
        }
        screenComposable<TrustedUsers> {
            TrustedUsers()
        }
        screenComposable<DailyStatistics>(
            deepLinks = DailyStatistics.deepLinks.toNavDeepLinks()
        ) {
            var initialized by remember { mutableStateOf(false) }
            if (!initialized) {
                onMenuChange(listOf())
                initialized = true
            }
            val data: DailyStatistics = it.toRoute()
            val date = data.date
            var localDate = LocalDate.now()
            if (date.isNotEmpty()) {
                localDate = LocalDate.from(DateTimeFormatter.ISO_DATE.parse(date))
            }
            DailyStatistics(
                date = localDate,
                loggedInUserViewModel = loggedInUserViewModel,
                statusSelectedAction = navToStatusDetails,
                statusEditAction = navToEditCheckIn
            )
            onResetFloatingActionButton()
        }
        screenComposable<Settings> {
            var initialized by remember { mutableStateOf(false) }
            if (!initialized) {
                onMenuChange(listOf())
                initialized = true
            }
            Settings(
                snackbarHostState = snackbarHostState,
                loggedInUserViewModel = loggedInUserViewModel,
                emojiPackItemAdapter = (context as? MainActivity)?.emojiPackItemAdapter,
                editProfile = {
                    navController.navigate(ProfileEdit) {
                        launchSingleTop = true
                    }
                },
                manageFollowerAction = {
                    navController.navigate(ManageFollowers()) {
                        launchSingleTop = true
                    }
                }
            )
            onResetFloatingActionButton()
        }
        screenComposable<StatusDetails>(
            deepLinks = StatusDetails.deepLinks.toNavDeepLinks()
        ) {
            val statusDetails: StatusDetails = it.toRoute()
            val statusId = statusDetails.statusId
            if (statusId == 0) {
                navController.popBackStack()
                return@screenComposable
            }
            var initialized by remember { mutableStateOf(false) }
            if (!initialized) {
                onMenuChange(listOf())
                initialized = true
            }

            StatusDetail(
                statusId = statusId,
                joinConnection = navToJoinConnection,
                loggedInUserViewModel = loggedInUserViewModel,
                statusLoaded = { status ->
                    val menuItems = mutableListOf<ComposeMenuItem>()
                    if (loggedInUserViewModel.loggedInUser.value != null) {
                        if (status.user.id == loggedInUserViewModel.loggedInUser.value?.id) {
                            menuItems.add(
                                ComposeMenuItem(
                                    R.string.title_share,
                                    R.drawable.ic_share
                                ) {
                                    context.shareStatus(status)
                                }
                            )
                        } else {
                            menuItems.add(
                                ComposeMenuItem(
                                    R.string.title_also_check_in,
                                    R.drawable.ic_also_check_in
                                ) {
                                    navToJoinConnection(status)
                                }
                            )
                        }
                    }
                    onMenuChange(menuItems)
                    onResetFloatingActionButton()
                },
                statusEdit = navToEditCheckIn,
                statusDeleted = {
                    navController.popBackStack()
                },
                userSelected = navToUserProfile,
                statusSelected = navToStatusDetails
            )
        }
        screenComposable<SearchConnection>(
            deepLinks = SearchConnection.deepLinks.toNavDeepLinks()
        ) {
            val data: SearchConnection = it.toRoute()
            // if specific date is passed, take it. if not, search from now -5min
            var zonedDateTime = ZonedDateTime.now().minusMinutes(5)
            val searchDate = data.date
            if (!searchDate.isNullOrEmpty()) {
                zonedDateTime = ZonedDateTime.from(DateTimeFormatter.ISO_DATE_TIME.parse(searchDate))
            }

            var initialized by remember { mutableStateOf(false) }
            if (!initialized) {
                onMenuChange(listOf())
                initialized = true
            }

            SearchConnection(
                loggedInUserViewModel = loggedInUserViewModel,
                station = data.station,
                currentSearchDate = zonedDateTime,
                checkInViewModel = checkInViewModel,
                ownerKey = it.id,
                onTripSelected = {
                    navController.navigate(
                        SelectDestination(false)
                    )
                },
                onHomelandSelected = { station ->
                    val shortcutManager: ShortcutManager?
                        = context.getSystemService(ShortcutManager::class.java)
                    if (shortcutManager != null) {
                        val shortcut = station.toShortcut(context, HOME, true)
                        val intent = shortcutManager.createShortcutResultIntent(shortcut)
                        val successCallback = PendingIntent.getBroadcast(
                            context,
                            0,
                            intent,
                            PendingIntent.FLAG_IMMUTABLE
                        )
                        shortcutManager.requestPinShortcut(shortcut, successCallback.intentSender)
                    }
                },
                onCreateManualTrip = {
                    navController.navigate(ManualTripCreation)
                },
                onTopBarStationChange = onTopBarStationChange,
                onClearTopBarStation = onClearTopBarStation
            )
            onResetFloatingActionButton()
        }
        screenComposable<ManualTripCreation> {
            ManualTripCreation(
                onTripCreated = navToSelectDestination
            )
        }
        screenComposable<SelectDestination> {
            val data: SelectDestination = it.toRoute()
            val editMode = data.editMode
            var initialized by remember { mutableStateOf(false) }
            if (!initialized) {
                onMenuChange(listOf())
                initialized = true
            }
            SelectDestination(
                checkInViewModel = checkInViewModel,
                editMode = editMode,
                ownerKey = it.id,
                onStationSelected = {
                    navController.navigate(
                        CheckIn(editMode)
                    ) {
                        if (editMode){
                            popUpTo<SelectDestination> {
                                inclusive = true
                            }
                        }
                        launchSingleTop = true
                    }
                },
                onTopBarDestinationChange = onTopBarDestinationChange,
                onClearTopBarDestination = onClearTopBarDestination
            )
            onResetFloatingActionButton()
        }
        screenComposable<CheckIn> {
            val data: CheckIn = it.toRoute()
            val editMode = data.editMode
            val initText =
                if (editMode) {
                    checkInViewModel.message.value ?: ""
                } else {
                    // Only set default visibility when a new check-in is created!
                    checkInViewModel.statusVisibility.postValue(
                        loggedInUserViewModel.defaultStatusVisibility
                    )

                    val hashtag by settingsViewModel.hashtag.observeAsState()
                    if (hashtag == null || hashtag == "")
                        ""
                    else
                        "\n#$hashtag"
                }
            var initialized by remember { mutableStateOf(false) }
            if (!initialized) {
                onMenuChange(listOf())
                initialized = true
            }

            val coroutineScope = rememberCoroutineScope()

            CheckIn(
                checkInViewModel = checkInViewModel,
                loggedInUserViewModel = loggedInUserViewModel,
                eventViewModel = eventViewModel,
                initText = initText,
                checkInAction = { trwl, travelynx ->
                    if (editMode) {
                        coroutineScope.launch {
                            val status = checkInViewModel.updateCheckIn()
                            if (status != null) {
                                loggedInUserViewModel.getLastVisitedStations()
                                launch { loggedInUserViewModel.updateCurrentStatus() }
                                navController.navigate(
                                    StatusDetails(status.id)
                                ) {
                                    popUpTo<CheckIn> {
                                        inclusive = true
                                    }
                                    launchSingleTop = true
                                }
                            }
                        }
                    } else {
                        val checkInCount = secureStorage.getObject(SharedValues.SS_CHECK_IN_COUNT, Long::class.java) ?: 0L

                        coroutineScope.launch {
                            checkInViewModel.checkIn(trwl, travelynx) { succeeded ->
                                if (succeeded) {
                                    loggedInUserViewModel.getLastVisitedStations()
                                    coroutineScope.launch { loggedInUserViewModel.updateCurrentStatus() }
                                    secureStorage.storeObject(
                                        SharedValues.SS_CHECK_IN_COUNT,
                                        checkInCount + 1
                                    )
                                    navController.popBackStackAndNavigate(Dashboard, popUpToInclusive = true)
                                }
                                navController.navigate(CheckInResult) {
                                    launchSingleTop = true
                                }
                            }
                        }
                    }
                },
                isEditMode = editMode,
                changeDestinationAction = {
                    navController.navigate(
                        SelectDestination(true)
                    ) {
                        launchSingleTop = true
                    }
                },
                ownerKey = it.id,
                onTopBarCheckInChange = onTopBarCheckInChange,
                onClearTopBarCheckIn = onClearTopBarCheckIn
            )
            onResetFloatingActionButton()
        }
        screenComposable<CheckInResult> {
            var initialized by remember { mutableStateOf(false) }
            if (!initialized) {
                onMenuChange(listOf())
                initialized = true
            }
            val coroutineScope = rememberCoroutineScope()

            CheckInResultView(
                checkInViewModel = checkInViewModel,
                loggedInUserViewModel = loggedInUserViewModel,
                onStatusSelected = navToStatusDetails,
                onFinish = {
                    checkInViewModel.reset()
                    navController.popBackStackAndNavigate(Dashboard)
                },
                onCheckInForced = {
                    coroutineScope.launch {
                        checkInViewModel.forceCheckIn {
                            loggedInUserViewModel.getLastVisitedStations()
                            coroutineScope.launch { loggedInUserViewModel.updateCurrentStatus() }
                            navController.popBackStackAndNavigate(Dashboard, popUpToInclusive = true)
                            navController.navigate(
                                CheckInResult
                            ) {
                                launchSingleTop = true
                            }
                        }
                    }
                }
            )
            onResetFloatingActionButton()
        }
    }
}

private inline fun <reified T : Any> NavGraphBuilder.screenComposable(
    deepLinks: List<NavDeepLink> = emptyList(),
    noinline content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit
) {
    composable<T>(deepLinks = deepLinks) { backStackEntry ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
        ) {
            content(backStackEntry)
        }
    }
}
