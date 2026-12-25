package de.hbch.traewelling.ui.main

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.jcloquell.androidsecurestorage.SecureStorage
import de.c1710.filemojicompat_ui.views.picker.EmojiPackItemAdapter
import de.hbch.traewelling.BuildConfig
import de.hbch.traewelling.R
import de.hbch.traewelling.events.PrivacyPolicyNotAcceptedEvent
import de.hbch.traewelling.events.UnauthorizedEvent
import de.hbch.traewelling.navigation.BOTTOM_NAVIGATION
import de.hbch.traewelling.navigation.CheckIn as CheckInRoute
import de.hbch.traewelling.navigation.ComposeMenuItem
import de.hbch.traewelling.navigation.DailyStatistics as DailyStatisticsRoute
import de.hbch.traewelling.navigation.Dashboard
import de.hbch.traewelling.navigation.Notifications
import de.hbch.traewelling.navigation.PersonalProfile
import de.hbch.traewelling.navigation.SCREENS
import de.hbch.traewelling.navigation.SearchConnection as SearchConnectionRoute
import de.hbch.traewelling.navigation.SelectDestination as SelectDestinationRoute
import de.hbch.traewelling.navigation.StatusDetails
import de.hbch.traewelling.navigation.TraewelldroidNavHost
import de.hbch.traewelling.shared.CheckInViewModel
import de.hbch.traewelling.shared.EventViewModel
import de.hbch.traewelling.shared.FeatureFlags
import de.hbch.traewelling.shared.LoggedInUserViewModel
import de.hbch.traewelling.shared.MastodonEmojis
import de.hbch.traewelling.shared.SettingsViewModel
import de.hbch.traewelling.shared.SharedValues
import de.hbch.traewelling.theme.LocalColorScheme
import de.hbch.traewelling.theme.LocalFont
import de.hbch.traewelling.theme.MainTheme
import de.hbch.traewelling.ui.composables.ApiErrorBanner
import de.hbch.traewelling.ui.composables.ButtonWithIconAndText
import de.hbch.traewelling.ui.composables.ContentDialog
import de.hbch.traewelling.ui.composables.LineIcon
import de.hbch.traewelling.ui.composables.ProfilePicture
import de.hbch.traewelling.ui.checkIn.CheckInTopBarState
import de.hbch.traewelling.ui.searchConnection.StationTopBarState
import de.hbch.traewelling.ui.selectDestination.DestinationTopBarState
import de.hbch.traewelling.ui.statistics.DailyStatisticsTopBarState
import de.hbch.traewelling.ui.user.ProfileTopBarState
import de.hbch.traewelling.ui.include.status.ActiveStatusBar
import de.hbch.traewelling.ui.notifications.NotificationsViewModel
import de.hbch.traewelling.util.openLink
import de.hbch.traewelling.util.performSelectionTickHaptic
import de.hbch.traewelling.util.popBackStackAndNavigate
import de.hbch.traewelling.util.publishStationShortcuts
import io.getunleash.UnleashClient
import io.getunleash.UnleashConfig
import io.getunleash.polling.PollingModes
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import de.hbch.traewelling.util.readOrDownloadCustomEmoji
import de.hbch.traewelling.util.refreshJwt
import de.hbch.traewelling.widget.updateWidgetState
import kotlinx.coroutines.launch
import java.net.URL
import java.time.Duration
import java.time.LocalDateTime

class MainActivity : ComponentActivity()
{
    private val loggedInUserViewModel: LoggedInUserViewModel by viewModels()
    private val eventViewModel: EventViewModel by viewModels()
    private val checkInViewModel: CheckInViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    private lateinit var secureStorage: SecureStorage
    lateinit var emojiPackItemAdapter: EmojiPackItemAdapter

    override fun onStart() {
        super.onStart()
        EventBus.getDefault().register(this)
    }

    override fun onStop() {
        super.onStop()
        EventBus.getDefault().unregister(this)
    }

    @Suppress("unused")
    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onUnauthorizedEvent(unauthorizedEvent: UnauthorizedEvent) {
        refreshJwt(
            onTokenReceived = { },
            onError = {
                loggedInUserViewModel.resetApplication(this)
            }
        )
    }

    private var onPrivacyPolicyNotAccepted: () -> Unit = { }

    @Suppress("unused")
    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onPrivacyPolicyNotAcceptedEvent(event: PrivacyPolicyNotAcceptedEvent) {
        onPrivacyPolicyNotAccepted()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        initUnleash()
        secureStorage = SecureStorage(this)
        emojiPackItemAdapter = EmojiPackItemAdapter.get(this)
        SharedValues.TRAVELYNX_TOKEN = secureStorage.getObject(SharedValues.SS_TRAVELYNX_TOKEN, String::class.java) ?: ""

        settingsViewModel.loadSettings(this)

        enableEdgeToEdge(
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            val navController = rememberNavController()

            loggedInUserViewModel.getLoggedInUser()
            loggedInUserViewModel.getLastVisitedStations()

            MainTheme {
                TraewelldroidApp(
                    navController = navController,
                    loggedInUserViewModel = loggedInUserViewModel,
                    eventViewModel = eventViewModel,
                    checkInViewModel = checkInViewModel,
                    onPrivacyPolicyNotAcceptedInit = {
                        onPrivacyPolicyNotAccepted = it
                    }
                )
            }
        }
        super.onCreate(savedInstanceState)
    }

    private fun initUnleash() {
        val url = BuildConfig.UNLEASH_URL
        val key = BuildConfig.UNLEASH_KEY
        val flags = FeatureFlags.getInstance()
        if (url.isNotBlank() && key.isNotBlank() && !flags.isInitialized) {
            val config = UnleashConfig.newBuilder()
                .proxyUrl(url)
                .clientKey(key)
                .pollingMode(
                    PollingModes.manuallyStartPolling(5 * 60) {
                        flags.flagsUpdated()
                    }
                )
                .httpClientConnectionTimeout(5000)
                .httpClientReadTimeout(5000)
                .build()
            val client = UnleashClient(config)
            client.addTogglesErroredListener { e ->
                Log.w("Unleash", "Failed to fetch feature flags", e)
            }
            flags.init(client)
        }
    }
}

@SuppressLint("RestrictedApi")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TraewelldroidApp(
    navController: NavHostController,
    loggedInUserViewModel: LoggedInUserViewModel,
    eventViewModel: EventViewModel,
    checkInViewModel: CheckInViewModel,
    onPrivacyPolicyNotAcceptedInit: (() -> Unit) -> Unit
) {
    val context = LocalContext.current
    val currentBackStack by navController.currentBackStackEntryAsState()
    val currentDestination = currentBackStack?.destination
    val currentScreen = SCREENS.find { currentDestination?.route?.contains(it::class.qualifiedName ?: "unknown") == true } ?: Dashboard
    val loggedInUser by loggedInUserViewModel.loggedInUser.observeAsState()
    val lastVisitedStations by loggedInUserViewModel.lastVisitedStations.observeAsState()
    val homelandStation by loggedInUserViewModel.home.observeAsState()
    val currentStatus by loggedInUserViewModel.currentStatus.observeAsState()

    var privacyPolicyDialogVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onPrivacyPolicyNotAcceptedInit {
            privacyPolicyDialogVisible = true
        }
    }

    LaunchedEffect(lastVisitedStations, homelandStation) {
        context.publishStationShortcuts(homelandStation, lastVisitedStations)
        context.updateWidgetState(homelandStation, lastVisitedStations)
    }

    LaunchedEffect(loggedInUser) {
        val user = loggedInUser
        if (user?.mastodonUrl != null) {
            val host = URL(user.mastodonUrl).host
            MastodonEmojis.getInstance(context).emojis[host] = context.readOrDownloadCustomEmoji(host)
        }
    }

    val appBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(appBarState)
    val appBarNestedScrollConnection = remember(scrollBehavior, appBarState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                scrollBehavior.nestedScrollConnection.onPreScroll(available, source)

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (available.y > 0f) {
                    appBarState.contentOffset = 0f
                    return Offset.Zero
                }
                val adjustedY = if (appBarState.contentOffset + consumed.y > 0f) {
                    -appBarState.contentOffset
                } else {
                    consumed.y
                }
                if (adjustedY == 0f) return Offset.Zero
                return scrollBehavior.nestedScrollConnection.onPostScroll(
                    consumed = consumed.copy(y = adjustedY),
                    available = available,
                    source = source,
                )
            }

            override suspend fun onPreFling(available: Velocity): Velocity =
                scrollBehavior.nestedScrollConnection.onPreFling(available)

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (available.y > 0f) {
                    appBarState.contentOffset = 0f
                }
                return scrollBehavior.nestedScrollConnection.onPostFling(consumed, available)
            }
        }
    }

    val menuItems = remember { mutableStateListOf<ComposeMenuItem>() }
    val menuItemsChanged: (List<ComposeMenuItem>) -> Unit = {
        menuItems.clear()
        menuItems.addAll(it)
    }

    var fabVisible by remember { mutableStateOf(false) }
    var fabIcon by remember { mutableStateOf<Int?>(null) }
    var fabLabel by remember { mutableStateOf<Int?>(null) }
    var fabListener by remember { mutableStateOf({ }) }
    var noticeDialogVisible by remember { mutableStateOf(false) }
    var unreadNotificationCount by remember { mutableIntStateOf(0) }
    val notificationsViewModel: NotificationsViewModel = viewModel()
    val coroutineScope = rememberCoroutineScope()
    val onNotificationCountChanged: () -> Unit = {
        coroutineScope.launch {
            notificationsViewModel.getUnreadNotificationCount()?.let {
                unreadNotificationCount = it
            }
        }
    }
    var lastNotificationRequest by remember { mutableStateOf<LocalDateTime>(LocalDateTime.MIN) }

    val snackbarHostState = remember { SnackbarHostState() }
    var topBarProfileState by remember { mutableStateOf<ProfileTopBarState?>(null) }
    var topBarStationState by remember { mutableStateOf<StationTopBarState?>(null) }
    var topBarDestinationState by remember { mutableStateOf<DestinationTopBarState?>(null) }
    var topBarCheckInState by remember { mutableStateOf<CheckInTopBarState?>(null) }
    var topBarDailyStatisticsState by remember { mutableStateOf<DailyStatisticsTopBarState?>(null) }
    val density = LocalDensity.current

    LaunchedEffect(currentBackStack?.id) {
        appBarState.contentOffset = 0f
        appBarState.heightOffset = 0f
        if (currentScreen !is PersonalProfile) {
            topBarProfileState = null
        }
        if (currentScreen !is SearchConnectionRoute) {
            topBarStationState = null
        }
        if (currentScreen !is SelectDestinationRoute) {
            topBarDestinationState = null
        }
        if (currentScreen !is CheckInRoute) {
            topBarCheckInState = null
        }
        if (currentScreen !is DailyStatisticsRoute) {
            topBarDailyStatisticsState = null
        }
    }

    val activeCollapseProgressProvider: (() -> Float)? = when {
        currentScreen is PersonalProfile -> topBarProfileState?.collapseProgressProvider
        currentScreen is SearchConnectionRoute -> topBarStationState?.collapseProgressProvider
        currentScreen is SelectDestinationRoute -> topBarDestinationState?.collapseProgressProvider
        currentScreen is CheckInRoute -> topBarCheckInState?.collapseProgressProvider
        currentScreen is DailyStatisticsRoute -> topBarDailyStatisticsState?.collapseProgressProvider
        else -> null
    }
    LaunchedEffect(activeCollapseProgressProvider) {
        val provider = activeCollapseProgressProvider ?: return@LaunchedEffect
        snapshotFlow { provider() <= 0f }
            .collect { isAtTop ->
                if (isAtTop) {
                    appBarState.contentOffset = 0f
                }
            }
    }

    navController.addOnDestinationChangedListener { _, _, _ ->
        val lastRequest = lastNotificationRequest
        val duration = Duration.between(lastRequest, LocalDateTime.now())
        if (duration.toMinutes() > 0) {
            onNotificationCountChanged()
            lastNotificationRequest = LocalDateTime.now()
        }
    }
    Box {
        Scaffold(
            modifier = Modifier.nestedScroll(appBarNestedScrollConnection),
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        val profileHeader = topBarProfileState
                        val stationHeader = topBarStationState
                        val destinationHeader = topBarDestinationState
                        val checkInHeader = topBarCheckInState
                        val dailyStatisticsHeader = topBarDailyStatisticsState
                        if (currentDestination?.route == Dashboard::class.qualifiedName) {
                            Icon(
                                modifier = Modifier.size(64.dp),
                                painter = painterResource(id = R.drawable.ic_logo),
                                contentDescription = null,
                                tint = LocalColorScheme.current.primary
                            )
                        } else if (currentScreen is PersonalProfile && profileHeader != null) {
                            val slideDistancePx = with(density) { 14.dp.toPx() }
                            val isDockedClickable by remember(profileHeader) {
                                derivedStateOf { profileHeader.collapseProgressProvider() > 0.5f }
                            }
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(id = currentScreen.label),
                                    modifier = Modifier.graphicsLayer {
                                        val progress = profileHeader.collapseProgressProvider()
                                        alpha = (1f - progress * 1.4f).coerceIn(0f, 1f)
                                        translationY = -slideDistancePx * progress
                                    }
                                )
                                Row(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            val progress = profileHeader.collapseProgressProvider()
                                            alpha = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                            translationY = slideDistancePx * (1f - progress)
                                            val scale = 0.92f + 0.08f * progress
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                        .clickable(
                                            enabled = isDockedClickable,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = profileHeader.onTapToScrollTop
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ProfilePicture(
                                        name = profileHeader.name,
                                        url = profileHeader.avatarUrl,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = profileHeader.name,
                                                style = LocalFont.current.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (profileHeader.isPrivate) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_lock),
                                                    contentDescription = stringResource(id = R.string.private_profile),
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = "@${profileHeader.username}",
                                            style = LocalFont.current.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } else if (currentScreen is SearchConnectionRoute && stationHeader != null) {
                            val slideDistancePx = with(density) { 14.dp.toPx() }
                            val isDockedClickable by remember(stationHeader) {
                                derivedStateOf { stationHeader.collapseProgressProvider() > 0.5f }
                            }
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(id = currentScreen.label),
                                    modifier = Modifier.graphicsLayer {
                                        val progress = stationHeader.collapseProgressProvider()
                                        alpha = (1f - progress * 1.4f).coerceIn(0f, 1f)
                                        translationY = -slideDistancePx * progress
                                    }
                                )
                                Row(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            val progress = stationHeader.collapseProgressProvider()
                                            alpha = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                            translationY = slideDistancePx * (1f - progress)
                                            val scale = 0.92f + 0.08f * progress
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                        .clickable(
                                            enabled = isDockedClickable,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = stationHeader.onTapToScrollTop
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stationHeader.stationName,
                                        style = LocalFont.current.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (!stationHeader.stationRl100.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = stationHeader.stationRl100,
                                                style = LocalFont.current.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (currentScreen is SelectDestinationRoute && destinationHeader != null) {
                            val slideDistancePx = with(density) { 14.dp.toPx() }
                            val isDockedClickable by remember(destinationHeader) {
                                derivedStateOf { destinationHeader.collapseProgressProvider() > 0.5f }
                            }
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(id = currentScreen.label),
                                    modifier = Modifier.graphicsLayer {
                                        val progress = destinationHeader.collapseProgressProvider()
                                        alpha = (1f - progress * 1.4f).coerceIn(0f, 1f)
                                        translationY = -slideDistancePx * progress
                                    }
                                )
                                Row(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            val progress = destinationHeader.collapseProgressProvider()
                                            alpha = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                            translationY = slideDistancePx * (1f - progress)
                                            val scale = 0.92f + 0.08f * progress
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                        .clickable(
                                            enabled = isDockedClickable,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = destinationHeader.onTapToScrollTop
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LineIcon(
                                        lineName = destinationHeader.lineName,
                                        journeyNumber = null,
                                        lineColorString = destinationHeader.lineColor,
                                        maxWidth = 144.dp
                                    )
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_arrow_right),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = destinationHeader.destinationName,
                                        style = LocalFont.current.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                            }
                        } else if (currentScreen is CheckInRoute && checkInHeader != null) {
                            val slideDistancePx = with(density) { 14.dp.toPx() }
                            val isDockedClickable by remember(checkInHeader) {
                                derivedStateOf { checkInHeader.collapseProgressProvider() > 0.5f }
                            }
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(id = currentScreen.label),
                                    modifier = Modifier.graphicsLayer {
                                        val progress = checkInHeader.collapseProgressProvider()
                                        alpha = (1f - progress * 1.4f).coerceIn(0f, 1f)
                                        translationY = -slideDistancePx * progress
                                    }
                                )
                                Row(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            val progress = checkInHeader.collapseProgressProvider()
                                            alpha = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                            translationY = slideDistancePx * (1f - progress)
                                            val scale = 0.92f + 0.08f * progress
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                        .clickable(
                                            enabled = isDockedClickable,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = checkInHeader.onTapToScrollTop
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LineIcon(
                                        lineName = checkInHeader.lineName,
                                        journeyNumber = null,
                                        lineColorString = checkInHeader.lineColor,
                                        maxWidth = 144.dp
                                    )
                                    Text(
                                        text = checkInHeader.title,
                                        style = LocalFont.current.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                            }
                        } else if (currentScreen is DailyStatisticsRoute && dailyStatisticsHeader != null) {
                            val slideDistancePx = with(density) { 14.dp.toPx() }
                            val isDockedClickable by remember(dailyStatisticsHeader) {
                                derivedStateOf { dailyStatisticsHeader.collapseProgressProvider() > 0.5f }
                            }
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(id = currentScreen.label),
                                    modifier = Modifier.graphicsLayer {
                                        val progress = dailyStatisticsHeader.collapseProgressProvider()
                                        alpha = (1f - progress * 1.4f).coerceIn(0f, 1f)
                                        translationY = -slideDistancePx * progress
                                    }
                                )
                                Row(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            val progress = dailyStatisticsHeader.collapseProgressProvider()
                                            alpha = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                            translationY = slideDistancePx * (1f - progress)
                                            val scale = 0.92f + 0.08f * progress
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                        .clickable(
                                            enabled = isDockedClickable,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = dailyStatisticsHeader.onTapToScrollTop
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = dailyStatisticsHeader.dateText,
                                        style = LocalFont.current.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = dailyStatisticsHeader.distanceText,
                                            style = LocalFont.current.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = stringResource(id = currentScreen.label)
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        if (navController.previousBackStackEntry != null) {
                            IconButton(
                                onClick = {
                                    navController.popBackStack()
                                },
                                shapes = androidx.compose.material3.IconButtonDefaults.shapes()
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_arrow_left),
                                    contentDescription = null
                                )
                            }
                        }
                    },
                    actions = {
                        if (menuItems.isNotEmpty()) {
                            if (menuItems.size <= 2) {
                                menuItems.forEach { item ->
                                    IconButton(
                                        onClick = item.onClick,
                                        shapes = androidx.compose.material3.IconButtonDefaults.shapes()
                                    ) {
                                        Icon(
                                            painter = painterResource(id = item.icon),
                                            contentDescription = stringResource(id = item.label)
                                        )
                                    }
                                }
                            } else {
                                var menuExpanded by remember { mutableStateOf(false) }
                                Box {
                                    IconButton(
                                        onClick = { menuExpanded = true },
                                        shapes = androidx.compose.material3.IconButtonDefaults.shapes()
                                    ) {
                                        Icon(
                                            painterResource(id = R.drawable.ic_more),
                                            contentDescription = null
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false }
                                    ) {
                                        menuItems.forEach { menuItem ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = stringResource(id = menuItem.label)
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        painter = painterResource(id = menuItem.icon),
                                                        contentDescription = null
                                                    )
                                                },
                                                onClick = menuItem.onClick
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (currentDestination?.route == Dashboard::class.qualifiedName) {
                            Image(
                                painter = painterResource(id = R.drawable.intersex_inclusive_pride_flag),
                                contentDescription = null,
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        noticeDialogVisible = true
                                    }
                                    .height(24.dp)
                                    .padding(end = 16.dp)
                            )
                        }
                    },
                    colors = if (currentScreen is StatusDetails) {
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = androidx.compose.ui.graphics.Color.Transparent,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    } else {
                        TopAppBarDefaults.topAppBarColors()
                    }
                )
            },
            bottomBar = {
                AnimatedVisibility(
                    visible = navController.previousBackStackEntry == null,
                    enter = slideInVertically(initialOffsetY = { it }),
                    exit = slideOutVertically(targetOffsetY = { it })
                ) {
                    Column {
                        AnimatedVisibility(visible = currentStatus != null) {
                            BottomAppBar(
                                windowInsets = WindowInsets(
                                    bottom = 0.dp,
                                    left = 0.dp,
                                    right = 0.dp,
                                    top = 0.dp
                                )
                            ) {
                                ActiveStatusBar(
                                    status = currentStatus,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.CenterVertically)
                                        .clickable {
                                            navController.navigate(
                                                StatusDetails(currentStatus!!.id)
                                            )
                                        }
                                )
                            }
                        }
                        val view = LocalView.current
                        NavigationBar {
                            BOTTOM_NAVIGATION.forEach { destination ->
                                val isSelected = currentDestination?.route?.contains(
                                    destination::class.qualifiedName ?: "unknown"
                                ) == true
                                NavigationBarItem(
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (destination == Notifications && unreadNotificationCount > 0) {
                                                    Badge {
                                                        Text(
                                                            text = unreadNotificationCount.toString()
                                                        )
                                                    }
                                                }
                                            }
                                        ) {
                                            val user = loggedInUser
                                            if (
                                                destination is PersonalProfile &&
                                                user != null
                                            ) {
                                                AsyncImage(
                                                    model = user.avatarUrl,
                                                    contentDescription = user.name,
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape),
                                                    placeholder = painterResource(id = destination.icon)
                                                )
                                            } else {
                                                Icon(
                                                    painter = painterResource(id = destination.icon),
                                                    contentDescription = null
                                                )
                                            }
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(id = destination.label),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    selected = isSelected,
                                    onClick = {
                                        if (!isSelected) {
                                            view.performSelectionTickHaptic()
                                        }
                                        navController.popBackStackAndNavigate(destination)
                                        appBarState.contentOffset = 0f
                                    }
                                )
                            }
                        }
                    }
                }
            },
            floatingActionButton = {
                if (fabVisible) {
                    val icon = fabIcon
                    val label = fabLabel
                    if (icon != null && label != null) {
                        ExtendedFloatingActionButton(onClick = fabListener) {
                            Icon(
                                painter = painterResource(id = icon),
                                contentDescription = null
                            )
                            Text(
                                modifier = Modifier.padding(start = 4.dp),
                                text = stringResource(id = label)
                            )
                        }
                    }
                }
            },
            snackbarHost = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ApiErrorBanner()
                    SnackbarHost(hostState = snackbarHostState)
                }
            }
        ) { innerPadding ->
            val layoutDirection = LocalLayoutDirection.current
            val navHostPadding = when (currentScreen) {
                is StatusDetails -> PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = 0.dp,
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    bottom = 0.dp
                )
                is SearchConnectionRoute,
                is SelectDestinationRoute,
                is CheckInRoute,
                is DailyStatisticsRoute -> PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    bottom = 0.dp
                )
                else -> innerPadding
            }
            TraewelldroidNavHost(
                navController = navController,
                loggedInUserViewModel = loggedInUserViewModel,
                eventViewModel = eventViewModel,
                checkInViewModel = checkInViewModel,
                notificationsViewModel = notificationsViewModel,
                snackbarHostState = snackbarHostState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(navHostPadding),
                onMenuChange = menuItemsChanged,
                onFloatingActionButtonChange = { icon, label, listener ->
                    fabIcon = icon
                    fabLabel = label
                    fabListener = listener
                    fabVisible = true
                },
                onResetFloatingActionButton = {
                    fabVisible = false
                    fabIcon = null
                    fabLabel = null
                    fabListener = { }
                },
                onNotificationCountChange = onNotificationCountChanged,
                onTopBarProfileChange = { topBarProfileState = it },
                onClearTopBarProfile = { ownerKey ->
                    if (topBarProfileState?.ownerKey == ownerKey) {
                        topBarProfileState = null
                    }
                },
                onTopBarStationChange = { topBarStationState = it },
                onClearTopBarStation = { ownerKey ->
                    if (topBarStationState?.ownerKey == ownerKey) {
                        topBarStationState = null
                    }
                },
                onTopBarDestinationChange = { topBarDestinationState = it },
                onClearTopBarDestination = { ownerKey ->
                    if (topBarDestinationState?.ownerKey == ownerKey) {
                        topBarDestinationState = null
                    }
                },
                onTopBarCheckInChange = { topBarCheckInState = it },
                onClearTopBarCheckIn = { ownerKey ->
                    if (topBarCheckInState?.ownerKey == ownerKey) {
                        topBarCheckInState = null
                    }
                },
                onTopBarDailyStatisticsChange = { topBarDailyStatisticsState = it },
                onClearTopBarDailyStatistics = { ownerKey ->
                    if (topBarDailyStatisticsState?.ownerKey == ownerKey) {
                        topBarDailyStatisticsState = null
                    }
                },
                onTopBarResetColor = {
                    appBarState.contentOffset = 0f
                }
            )

            if (noticeDialogVisible) {
                ContentDialog(
                    onDismissRequest = {
                        noticeDialogVisible = false
                    }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.intersex_inclusive_pride_flag),
                            contentDescription = null
                        )

                        Text(
                            text = "${stringResource(R.string.pride)} \uD83C\uDFF3\uFE0F\u200D\uD83C\uDF08 \uD83C\uDFF3\uFE0F\u200D⚧\uFE0F",
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "${stringResource(R.string.contributors_thanks)} ❤",
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            if (privacyPolicyDialogVisible) {
                ContentDialog(
                    onDismissRequest = {
                        privacyPolicyDialogVisible = false
                    }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.privacy_policy_title),
                            style = LocalFont.current.titleLarge,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.privacy_policy_not_accepted),
                            textAlign = TextAlign.Justify,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ButtonWithIconAndText(
                            text = stringResource(R.string.traewelling_de),
                            drawableId = R.drawable.ic_arrow_right,
                            onClick = {
                                context.openLink("https://traewelling.de")
                            }
                        )
                    }
                }
            }
        }
    }
}
