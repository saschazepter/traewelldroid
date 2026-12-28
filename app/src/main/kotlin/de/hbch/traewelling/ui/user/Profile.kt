package de.hbch.traewelling.ui.user

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.data.models.TagDefaultValues
import de.hbch.traewelling.shared.LoggedInUserViewModel
import de.hbch.traewelling.shared.SettingsViewModel
import de.hbch.traewelling.ui.composables.ApiErrorCard
import de.hbch.traewelling.ui.composables.PullToRefreshPushedBox
import de.hbch.traewelling.ui.include.status.CheckInCardViewModel
import de.hbch.traewelling.util.OnBottomReached
import de.hbch.traewelling.util.checkInList
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime

data class ProfileTopBarState(
    val ownerKey: String,
    val name: String,
    val username: String,
    val avatarUrl: String,
    val isPrivate: Boolean,
    val collapseProgressProvider: () -> Float,
    val onTapToScrollTop: () -> Unit
)

@Composable
fun Profile(
    username: String?,
    loggedInUserViewModel: LoggedInUserViewModel,
    joinConnection: (Status) -> Unit,
    ownerKey: String = "",
    isPrivateProfile: Boolean = false,
    isFollowing: Boolean = false,
    stationSelectedAction: (Int, ZonedDateTime?) -> Unit = { _, _ -> },
    statusSelectedAction: (Int) -> Unit = { },
    statusDeletedAction: () -> Unit = { },
    statusEditAction: (Status) -> Unit = { },
    dailyStatisticsSelectedAction: (LocalDate) -> Unit = { },
    userSelectedAction: (String, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onTopBarProfileChange: (ProfileTopBarState?) -> Unit = { },
    onClearTopBarProfile: (String) -> Unit = { }
) {
    val user = username ?: loggedInUserViewModel.loggedInUser.value?.username
    var currentPage by rememberSaveable { mutableIntStateOf(1) }
    val userStatusViewModel: UserStatusViewModel = viewModel()
    val checkInCardViewModel: CheckInCardViewModel = viewModel()
    val settingsViewModel: SettingsViewModel = viewModel()

    val displayTagsInCard by settingsViewModel.displayTagsInCard.observeAsState(true)
    val customTagsEnabled by settingsViewModel.customTagsEnabled.observeAsState(false)
    val tagDefaultValues by settingsViewModel.tagDefaultValues.observeAsState(TagDefaultValues())
    val userState by userStatusViewModel.user.observeAsState()
    val loggedInUserState by loggedInUserViewModel.loggedInUser.observeAsState()

    val refreshing by userStatusViewModel.isRefreshing.observeAsState(false)
    val loadError by userStatusViewModel.loadError.observeAsState()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    var initialized by remember { mutableStateOf(false) }

    val defaultHeaderHeightPx = with(density) { 84.dp.roundToPx() }
    val headerStartOffsetPx = with(density) { 12.dp.roundToPx() }
    var measuredHeaderHeightPx by remember { mutableIntStateOf(0) }

    val headerCollapseProgress by remember(listState, headerStartOffsetPx, defaultHeaderHeightPx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                val range =
                    (if (measuredHeaderHeightPx > 0) measuredHeaderHeightPx else defaultHeaderHeightPx)
                        .coerceAtLeast(1)
                        .toFloat()
                ((listState.firstVisibleItemScrollOffset - headerStartOffsetPx) / range).coerceIn(
                    0f,
                    1f
                )
            }
        }
    }

    LaunchedEffect(ownerKey, userState) {
        val loadedUser = userState
        if (loadedUser != null) {
            onTopBarProfileChange(
                ProfileTopBarState(
                    ownerKey = ownerKey,
                    name = loadedUser.name,
                    username = loadedUser.username,
                    avatarUrl = loadedUser.avatarUrl,
                    isPrivate = loadedUser.privateProfile,
                    collapseProgressProvider = { headerCollapseProgress },
                    onTapToScrollTop = {
                        coroutineScope.launch {
                            listState.animateScrollToItem(0)
                        }
                    }
                )
            )
        } else {
            onClearTopBarProfile(ownerKey)
        }
    }

    DisposableEffect(ownerKey) {
        onDispose {
            onClearTopBarProfile(ownerKey)
        }
    }

    listState.OnBottomReached {
        if (userStatusViewModel.checkIns.isNotEmpty()) {
            userStatusViewModel.loadStatusesForUser(page = ++currentPage)
        }
    }

    LaunchedEffect(Unit) {
        if (!initialized) {
            userStatusViewModel.loadUser(user, (isPrivateProfile && !isFollowing))
            initialized = true
        }
    }

    PullToRefreshPushedBox(
        isRefreshing = refreshing || !initialized,
        onRefresh = {
            currentPage = 1
            userStatusViewModel.loadUser(user, (isPrivateProfile && !isFollowing))
        }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            userScrollEnabled = true,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            state = listState
        ) {
            val error = loadError
            if (error != null && userState == null) {
                item {
                    ApiErrorCard(
                        error = error,
                        onRetry = {
                            currentPage = 1
                            userStatusViewModel.loadUser(user, (isPrivateProfile && !isFollowing))
                        }
                    )
                }
            } else {
                item {
                    UserCard(
                        userViewModel = userStatusViewModel,
                        loggedInUserViewModel = loggedInUserViewModel,
                        headerCollapseProgress = headerCollapseProgress,
                        onHeaderHeightMeasured = { measuredHeaderHeightPx = it }
                    )
                }
            }
            checkInList(
                userStatusViewModel.checkIns,
                checkInCardViewModel,
                loggedInUserViewModel,
                displayTagsInCard,
                customTagsEnabled,
                tagDefaultValues,
                joinConnection,
                stationSelectedAction,
                statusSelectedAction,
                statusEditAction,
                statusDeletedAction,
                showDailyStatisticsLink = userState?.id == loggedInUserState?.id,
                dailyStatisticsSelectedAction = dailyStatisticsSelectedAction,
                userSelectedAction = userSelectedAction
            )
        }
    }
}
