package de.hbch.traewelling.ui.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import de.hbch.traewelling.R
import de.hbch.traewelling.api.models.notifications.Notification
import de.hbch.traewelling.theme.LocalFont
import de.hbch.traewelling.ui.composables.PullToRefreshPushedBox
import de.hbch.traewelling.util.OnBottomReached
import de.hbch.traewelling.util.getLocalDateTimeString

@Composable
fun Notifications(
    notificationsViewModel: NotificationsViewModel,
    navHostController: NavHostController,
    unreadNotificationsChanged: () -> Unit = { },
) {
    var isLoading by remember { mutableStateOf(false) }
    var hasMore by remember { mutableStateOf(true) }
    var currentPage by remember { mutableIntStateOf(1) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    val notifications = remember { mutableStateListOf<Notification>() }
    val listState = rememberLazyListState()

    LaunchedEffect(currentPage, refreshTrigger) {
        val page = currentPage
        val trigger = refreshTrigger
        if (page == 1) {
            notifications.clear()
        }
        isLoading = true
        notificationsViewModel.getNotifications(
            page = page,
            successfulCallback = { result ->
                if (page == currentPage && trigger == refreshTrigger) {
                    val existingIds = notifications.mapTo(HashSet()) { it.id }
                    val newNotifications = result.data.filter { it.id !in existingIds }
                    hasMore = newNotifications.isNotEmpty()
                    notifications.addAll(newNotifications)
                    isLoading = false
                }
            },
            failureCallback = {
                if (page == currentPage && trigger == refreshTrigger) {
                    hasMore = false
                    isLoading = false
                }
            }
        )
    }

    listState.OnBottomReached {
        if (!isLoading && hasMore && notifications.isNotEmpty()) {
            currentPage++
        }
    }


    PullToRefreshPushedBox(
        isRefreshing = isLoading,
        onRefresh = {
            hasMore = true
            currentPage = 1
            refreshTrigger++
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            state = listState
        ) {
            items(notifications, key = { it.id }) {
                Notification(
                    notification = it,
                    notificationsViewModel = notificationsViewModel,
                    unreadNotificationsChanged = unreadNotificationsChanged,
                    onClick = {
                        it.safeType.getOnClick(it).invoke(navHostController)
                    }
                )
            }
            item {
                Box { }
            }
        }
    }
}

@Composable
private fun Notification(
    notification: Notification,
    notificationsViewModel: NotificationsViewModel,
    modifier: Modifier = Modifier,
    unreadNotificationsChanged: () -> Unit = { },
    onClick: () -> Unit = { }
) {
    var isRead by remember { mutableStateOf(notification.readAt != null) }
    val markAsReadCallback: (Notification) -> Unit = {
        isRead = it.readAt != null
        notification.readAt = it.readAt
        unreadNotificationsChanged()
    }
    val onRead: () -> Unit = {
        if (isRead) {
            notificationsViewModel.markAsUnread(notification.id, markAsReadCallback)
        } else {
            notificationsViewModel.markAsRead(notification.id, markAsReadCallback)
        }
    }
    val onNotificationClick = {
        if (!isRead) {
            notificationsViewModel.markAsRead(notification.id, markAsReadCallback)
        }
        onClick()
    }

    if (isRead) {
        ReadNotification(
            notification = notification,
            modifier = modifier,
            onRead = onRead,
            onClick = onNotificationClick
        )
    } else {
        UnreadNotification(
            notification = notification,
            modifier = modifier,
            onRead = onRead,
            onClick = onNotificationClick
        )
    }
}

@Composable
private fun UnreadNotification(
    notification: Notification,
    modifier: Modifier = Modifier,
    onRead: () -> Unit = { },
    onClick: () -> Unit = { }
) {
    ElevatedCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier.padding(8.dp)
        ) {
            NotificationBody(
                notification = notification,
                isRead = false,
                onRead = onRead
            )
        }
    }
}

@Composable
private fun ReadNotification(
    notification: Notification,
    modifier: Modifier = Modifier,
    onRead: () -> Unit = { },
    onClick: () -> Unit = { }
) {
    Card(
        modifier = modifier,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier.padding(8.dp)
        ) {
            NotificationBody(
                notification = notification,
                isRead = true,
                onRead = onRead
            )
        }
    }
}

@Composable
private fun NotificationBody(
    notification: Notification,
    isRead: Boolean,
    modifier: Modifier = Modifier,
    onRead: () -> Unit = { }
) {
    val context = LocalContext.current
    val headline = notification.safeType.getHeadline(context, notification)
    val body = notification.safeType.getBody(context, notification)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Headline
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                modifier = Modifier.size(32.dp),
                painter = painterResource(id = notification.safeType.icon),
                contentDescription = null
            )
            Text(
                modifier = Modifier.weight(1f),
                text = headline,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            val markReadIcon =
                if (isRead) {
                    R.drawable.ic_mark_as_unread
                } else {
                    R.drawable.ic_mark_as_read
                }
            IconButton(
                onClick = onRead,
                shapes = IconButtonDefaults.shapes()
            ) {
                Icon(
                    painter = painterResource(id = markReadIcon),
                    contentDescription = null
                )
            }
        }
        // Body
        if (body != null) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = body,
                style = LocalFont.current.labelMedium
            )
        }
        // Footer
        Text(
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End,
            text = getLocalDateTimeString(date = notification.safeCreatedAt),
            style = LocalFont.current.labelMedium
        )
    }
}
