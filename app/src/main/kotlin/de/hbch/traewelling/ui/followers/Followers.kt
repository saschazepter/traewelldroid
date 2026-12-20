package de.hbch.traewelling.ui.followers

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import de.hbch.traewelling.R
import de.hbch.traewelling.api.models.user.User
import de.hbch.traewelling.theme.AppTypography
import de.hbch.traewelling.ui.composables.ProfilePicture
import de.hbch.traewelling.ui.composables.PullToRefreshPushedBox
import de.hbch.traewelling.util.performResultHaptic
import de.hbch.traewelling.util.performSegmentTickHaptic
import kotlinx.coroutines.launch

@Composable
fun ManageFollowers(
    snackbarHostState: SnackbarHostState,
    showFollowRequests: Boolean,
    modifier: Modifier = Modifier,
    userSelectedAction: (String, Boolean, Boolean) -> Unit = { _, _, _ -> }
) {
    val manageFollowersViewModel: ManageFollowersViewModel = viewModel()
    val pagerState = rememberPagerState(
        initialPage = if (showFollowRequests) 2 else 0,
        pageCount = { 3 }
    )
    val coroutineScope = rememberCoroutineScope()
    val view = LocalView.current
    Column(
        modifier = modifier.fillMaxSize()
    ) {
        PrimaryScrollableTabRow(selectedTabIndex = pagerState.currentPage, edgePadding = 0.dp) {
            Tab(
                selected = pagerState.currentPage == 0,
                onClick = {
                    if (pagerState.currentPage != 0) {
                        view.performSegmentTickHaptic()
                    }
                    coroutineScope.launch { pagerState.animateScrollToPage(0) }
                },
                text = {
                    Text(text = stringResource(id = R.string.followers))
                }
            )
            Tab(
                selected = pagerState.currentPage == 1,
                onClick = {
                    if (pagerState.currentPage != 1) {
                        view.performSegmentTickHaptic()
                    }
                    coroutineScope.launch { pagerState.animateScrollToPage(1) }
                },
                text = {
                    Text(text = stringResource(id = R.string.followings))
                }
            )
            Tab(
                selected = pagerState.currentPage == 2,
                onClick = {
                    if (pagerState.currentPage != 2) {
                        view.performSegmentTickHaptic()
                    }
                    coroutineScope.launch { pagerState.animateScrollToPage(2) }
                },
                text = {
                    Text(text = stringResource(id = R.string.follow_requests))
                }
            )
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                0 -> Followers(
                    snackbarHostState = snackbarHostState,
                    state = manageFollowersViewModel.followersState,
                    viewModel = manageFollowersViewModel,
                    isActive = pagerState.currentPage == 0,
                    onUserSelected = {
                        userSelectedAction(
                            it.username,
                            it.privateProfile,
                            it.following
                        )
                    },
                    removeAction = { manageFollowersViewModel.removeFollower(it) },
                    removeSuccessString = R.string.remove_follower_success,
                    removeErrorString = R.string.remove_follower_error,
                    requireRemovalConfirmation = true
                )

                1 -> Followers(
                    snackbarHostState = snackbarHostState,
                    state = manageFollowersViewModel.followingsState,
                    viewModel = manageFollowersViewModel,
                    isActive = pagerState.currentPage == 1,
                    onUserSelected = {
                        userSelectedAction(
                            it.username,
                            it.privateProfile,
                            it.following
                        )
                    },
                    removeAction = { manageFollowersViewModel.unfollowUser(it) },
                    removeSuccessString = R.string.remove_following_success,
                    removeErrorString = R.string.remove_follower_error
                )

                2 -> FollowRequests(
                    snackbarHostState = snackbarHostState,
                    viewModel = manageFollowersViewModel,
                    isActive = pagerState.currentPage == 2,
                    onUserSelected = {
                        userSelectedAction(
                            it.username,
                            it.privateProfile,
                            it.following
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun LoadFollowers(
    state: FollowersListState,
    columnState: LazyListState,
    isActive: Boolean,
    onActivate: () -> Unit,
    onLoadMore: () -> Unit
) {
    val shouldLoadMore by remember(columnState) {
        derivedStateOf {
            val lastVisibleItem = columnState.layoutInfo.visibleItemsInfo.lastOrNull()
            lastVisibleItem != null && lastVisibleItem.index == columnState.layoutInfo.totalItemsCount - 1
        }
    }

    LaunchedEffect(isActive) {
        if (isActive) {
            onActivate()
        }
    }

    LaunchedEffect(shouldLoadMore, state.isLoading, state.hasMore, state.users.size, isActive) {
        if (isActive && shouldLoadMore && !state.isLoading && state.hasMore) {
            onLoadMore()
        }
    }
}

@Composable
private fun Followers(
    snackbarHostState: SnackbarHostState,
    state: FollowersListState,
    viewModel: ManageFollowersViewModel,
    isActive: Boolean,
    onUserSelected: (User) -> Unit,
    removeAction: suspend (Int) -> Boolean,
    @StringRes removeSuccessString: Int,
    @StringRes removeErrorString: Int,
    modifier: Modifier = Modifier,
    requireRemovalConfirmation: Boolean = false
) {
    val coroutineScope = rememberCoroutineScope()
    val view = LocalView.current
    val columnState = rememberLazyListState()
    LoadFollowers(
        state = state,
        columnState = columnState,
        isActive = isActive,
        onActivate = { viewModel.loadInitial(state) },
        onLoadMore = { viewModel.loadNextPage(state) }
    )

    PullToRefreshPushedBox(
        modifier = Modifier.fillMaxSize(),
        isRefreshing = state.isLoading,
        onRefresh = { viewModel.refresh(state) }
    ) {
        LazyColumn(
            state = columnState,
            modifier = modifier
                .fillMaxSize()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.users, key = { it.id }) { user ->
                val removeSuccessMessage = stringResource(removeSuccessString, user.username)
                val removeErrorMessage = stringResource(removeErrorString, user.username)
                var isRemoving by remember { mutableStateOf(false) }
                var removalConfirmationVisible by remember { mutableStateOf(false) }

                fun removeUser() {
                    isRemoving = true
                    coroutineScope.launch {
                        val success = removeAction(user.id)
                        view.performResultHaptic(success)
                        val message = if (success) removeSuccessMessage else removeErrorMessage
                        isRemoving = false
                        snackbarHostState.showSnackbar(
                            message,
                            duration = SnackbarDuration.Short
                        )
                    }
                }

                UserRow(
                    user = user,
                    onUserSelected = onUserSelected
                ) {
                    IconButton(
                        onClick = {
                            if (requireRemovalConfirmation) {
                                removalConfirmationVisible = true
                            } else {
                                removeUser()
                            }
                        },
                        shapes = IconButtonDefaults.shapes(),
                        enabled = !isRemoving
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_person_remove),
                            contentDescription = stringResource(R.string.remove)
                        )
                    }
                }

                if (removalConfirmationVisible) {
                    AlertDialog(
                        onDismissRequest = { removalConfirmationVisible = false },
                        title = {
                            Text(text = stringResource(R.string.remove_follower))
                        },
                        text = {
                            Text(
                                text = stringResource(
                                    R.string.remove_follower_confirmation,
                                    user.username
                                )
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    removalConfirmationVisible = false
                                    removeUser()
                                }
                            ) {
                                Text(text = stringResource(R.string.remove))
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { removalConfirmationVisible = false }
                            ) {
                                Text(text = stringResource(R.string.abort))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FollowRequests(
    snackbarHostState: SnackbarHostState,
    viewModel: ManageFollowersViewModel,
    isActive: Boolean,
    onUserSelected: (User) -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val view = LocalView.current
    val errorOccurredMessage = stringResource(R.string.error_occurred)
    val requestAcceptedMessage = stringResource(R.string.follow_request_accepted)
    val requestDeclinedMessage = stringResource(R.string.follow_request_declined)
    val columnState = rememberLazyListState()
    val state = viewModel.followRequestsState
    LoadFollowers(
        state = state,
        columnState = columnState,
        isActive = isActive,
        onActivate = { viewModel.loadInitial(state) },
        onLoadMore = { viewModel.loadNextPage(state) }
    )

    PullToRefreshPushedBox(
        modifier = Modifier.fillMaxSize(),
        isRefreshing = state.isLoading,
        onRefresh = { viewModel.refresh(state) }
    ) {
        LazyColumn(
            state = columnState,
            modifier = modifier
                .fillMaxSize()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.users, key = { it.id }) { user ->
                var isRemoving by remember { mutableStateOf(false) }
                UserRow(
                    user = user,
                    onUserSelected = onUserSelected
                ) {
                    IconButton(
                        onClick = {
                            isRemoving = true
                            coroutineScope.launch {
                                val success = viewModel.acceptFollowRequest(user.id)
                                view.performResultHaptic(success)
                                val message =
                                    if (success) requestAcceptedMessage else errorOccurredMessage
                                isRemoving = false
                                snackbarHostState.showSnackbar(
                                    message,
                                    duration = SnackbarDuration.Short
                                )
                            }
                        },
                        shapes = IconButtonDefaults.shapes(),
                        enabled = !isRemoving
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_check),
                            contentDescription = stringResource(R.string.accept)
                        )
                    }
                    IconButton(
                        onClick = {
                            isRemoving = true
                            coroutineScope.launch {
                                val success = viewModel.declineFollowRequest(user.id)
                                view.performResultHaptic(success)
                                val message =
                                    if (success) requestDeclinedMessage else errorOccurredMessage
                                isRemoving = false
                                snackbarHostState.showSnackbar(
                                    message,
                                    duration = SnackbarDuration.Short
                                )
                            }
                        },
                        shapes = IconButtonDefaults.shapes(),
                        enabled = !isRemoving
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_remove),
                            contentDescription = stringResource(R.string.remove)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserRow(
    user: User,
    onUserSelected: (User) -> Unit,
    modifier: Modifier = Modifier,
    additionalActions: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onUserSelected(user) }
            .padding(4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .padding(end = 8.dp)
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfilePicture(
                user = user,
                modifier = Modifier.size(48.dp)
            )
            Column {
                Text(
                    text = user.name,
                    style = AppTypography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "(@${user.username})",
                    style = AppTypography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        additionalActions()
    }
}
