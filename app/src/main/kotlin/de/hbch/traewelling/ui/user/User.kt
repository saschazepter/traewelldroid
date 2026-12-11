package de.hbch.traewelling.ui.user

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import de.hbch.traewelling.R
import de.hbch.traewelling.api.models.user.ProfileLink
import de.hbch.traewelling.api.models.user.ProfileLinkType
import de.hbch.traewelling.api.models.user.User
import de.hbch.traewelling.shared.LoggedInUserViewModel
import de.hbch.traewelling.theme.LocalFont
import de.hbch.traewelling.theme.MainTheme
import de.hbch.traewelling.ui.composables.ButtonWithIconAndText
import de.hbch.traewelling.ui.composables.ContentDialog
import de.hbch.traewelling.ui.composables.ProfilePicture
import de.hbch.traewelling.ui.followers.ManageFollowersViewModel
import de.hbch.traewelling.util.openLink
import kotlinx.coroutines.launch
import java.text.NumberFormat

@Composable
fun UserCard(
    modifier: Modifier = Modifier,
    userViewModel: UserStatusViewModel,
    loggedInUserViewModel: LoggedInUserViewModel,
    headerCollapseProgress: Float = 0f,
    onHeaderHeightMeasured: (Int) -> Unit = { }
) {
    val stateUser by userViewModel.user.observeAsState()
    val stateLoggedInUser by loggedInUserViewModel.user.observeAsState()
    val manageFollowersViewModel: ManageFollowersViewModel = viewModel()

    stateUser?.let { displayedUser ->
        stateLoggedInUser?.let { loggedInUser ->
            UserCardContent(
                user = displayedUser,
                loggedInUser = loggedInUser,
                modifier = modifier,
                headerCollapseProgress = headerCollapseProgress,
                onHeaderHeightMeasured = onHeaderHeightMeasured,
                followAction = { userViewModel.handleFollowButton() },
                muteAction = { userViewModel.handleMuteButton() },
                removeFollowerAction = { manageFollowersViewModel.removeFollower(it) }
            )
        }
    }
}

@OptIn(
    ExperimentalMaterial3Api::class
)
@Composable
private fun UserCardContent(
    user: User,
    loggedInUser: User,
    modifier: Modifier = Modifier,
    headerCollapseProgress: Float = 0f,
    onHeaderHeightMeasured: (Int) -> Unit = { },
    followAction: () -> Unit = { },
    muteAction: () -> Unit = { },
    removeFollowerAction: suspend (Int) -> Boolean = { false }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var unfollowDialogVisible by remember { mutableStateOf(false) }
    var followedBy by remember(user.id, user.followedBy) { mutableStateOf(user.followedBy) }

    val isOwnProfile = loggedInUser.id == user.id
    val profileLinks = remember(user.profileLinks, user.mastodonUrl) { user.resolvedProfileLinks }
    val showPoints = user.pointsEnabled != false
    val numberFormat = remember { NumberFormat.getIntegerInstance() }

    if (unfollowDialogVisible) {
        var isRemoving by remember { mutableStateOf(false) }
        ContentDialog(
            onDismissRequest = { unfollowDialogVisible = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.remove_follower),
                    style = LocalFont.current.titleLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    ButtonWithIconAndText(
                        stringId = R.string.remove,
                        drawableId = R.drawable.ic_person_remove,
                        isLoading = isRemoving,
                        onClick = {
                            try {
                                isRemoving = true
                                coroutineScope.launch {
                                    val response = removeFollowerAction(user.id)
                                    if (response) {
                                        isRemoving = false
                                        followedBy = false
                                        unfollowDialogVisible = false
                                    }
                                }
                            } catch (_: Exception) { }
                        }
                    )
                }
            }
        }
    }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        if (coordinates.size.height > 0) {
                            onHeaderHeightMeasured(coordinates.size.height)
                        }
                    }
                    .graphicsLayer {
                        val clamped = headerCollapseProgress.coerceIn(0f, 1f)
                        alpha = 1f - (clamped * 0.85f)
                        val scale = 1f - (clamped * 0.06f)
                        scaleX = scale
                        scaleY = scale
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    modifier = Modifier.size(76.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    )
                ) {
                    ProfilePicture(
                        user = user,
                        modifier = Modifier.size(76.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = user.name,
                            style = LocalFont.current.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (user.privateProfile) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_lock),
                                contentDescription = stringResource(id = R.string.private_profile),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "@${user.username}",
                        style = LocalFont.current.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!isOwnProfile && followedBy) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shadowElevation = 1.dp
                        ) {
                            Text(
                                text = stringResource(id = R.string.follows_you),
                                style = LocalFont.current.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clickable(role = Role.Button) { unfollowDialogVisible = true }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (!user.bio.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                ) {
                    Text(
                        text = user.bio.trim(),
                        style = LocalFont.current.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            if (profileLinks.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    profileLinks.forEach { link ->
                        ProfileLinkPill(
                            link = link,
                            onClick = { context.openLink(link.url) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile(
                        iconRes = R.drawable.ic_navigation,
                        labelRes = R.string.stat_distance,
                        value = stringResource(
                            id = R.string.format_distance_kilometers,
                            numberFormat.format(user.distance / 1000)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (showPoints) {
                        StatTile(
                            iconRes = R.drawable.ic_score,
                            labelRes = R.string.stat_points,
                            value = stringResource(id = R.string.display_points, user.points),
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        StatTile(
                            iconRes = R.drawable.ic_speed,
                            labelRes = R.string.stat_average_speed,
                            value = stringResource(
                                id = R.string.display_average_speed,
                                user.averageSpeed
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile(
                        iconRes = R.drawable.ic_travel_time,
                        labelRes = R.string.travel_time,
                        value = getDurationString(user.duration),
                        modifier = Modifier.weight(1f)
                    )
                    if (showPoints) {
                        StatTile(
                            iconRes = R.drawable.ic_speed,
                            labelRes = R.string.stat_average_speed,
                            value = stringResource(
                                id = R.string.display_average_speed,
                                user.averageSpeed
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (!isOwnProfile) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FollowButton(
                        user = user,
                        onClick = followAction,
                        modifier = Modifier.weight(1f)
                    )
                    MuteButton(
                        user = user,
                        onClick = muteAction
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileLinkPill(
    link: ProfileLink,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isWebsite = (link.type == ProfileLinkType.WEBSITE) || (link.type == ProfileLinkType.UNKNOWN)
    val containerColor = if (isWebsite) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = if (isWebsite) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    val label = if (isWebsite) {
        link.displayHost()
    } else {
        stringResource(id = link.type.labelRes)
    }

    Surface(
        modifier = modifier.heightIn(min = 36.dp),
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(id = link.type.iconRes),
                contentDescription = stringResource(id = link.type.labelRes),
                modifier = Modifier.size(16.dp),
                tint = contentColor
            )
            Text(
                text = label,
                style = LocalFont.current.labelMedium,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatTile(
    @DrawableRes iconRes: Int,
    @StringRes labelRes: Int,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(id = labelRes),
                    style = LocalFont.current.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = LocalFont.current.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FollowButton(
    user: User,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconDrawable =
        if (user.following) {
            R.drawable.ic_person_remove
        } else if (user.followRequestPending) {
            R.drawable.ic_hourglass
        } else {
            R.drawable.ic_add_person
        }

    val buttonText =
        if (user.following) {
            R.string.unfollow
        } else if (user.followRequestPending) {
            R.string.request_follow_pending
        } else if (user.privateProfile) {
            R.string.request_follow
        } else {
            R.string.follow
        }

    if (user.following || user.followRequestPending) {
        FilledTonalButton(
            onClick = onClick,
            shapes = ButtonDefaults.shapes(),
            modifier = modifier
        ) {
            Icon(
                painter = painterResource(id = iconDrawable),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(id = buttonText),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    } else {
        Button(
            onClick = onClick,
            shapes = ButtonDefaults.shapes(),
            modifier = modifier
        ) {
            Icon(
                painter = painterResource(id = iconDrawable),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(id = buttonText),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MuteButton(
    user: User,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconDrawable =
        if (user.muted)
            R.drawable.ic_unmute
        else
            R.drawable.ic_mute

    val buttonText =
        if (user.muted)
            R.string.unmute
        else
            R.string.mute

    OutlinedButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier
    ) {
        Icon(
            painter = painterResource(id = iconDrawable),
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(id = buttonText),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun getDurationString(
    duration: Int
): String {
    val minutes = duration % 60
    var hours = duration / 60
    val days = hours / 24
    hours -= days * 24

    return if (days > 0) {
        stringResource(id = R.string.display_travel_time_days_hours_minutes, days, hours, minutes)
    } else {
        if (hours == 0) {
            stringResource(R.string.display_travel_time_minutes, minutes)
        } else {
            stringResource(id = R.string.display_travel_time_hours_minutes, hours, minutes)
        }
    }
}

@Preview(name = "Own Profile")
@Composable
private fun UserCardOwnPreview() {
    val user1 = User(
        id = 0,
        name = "Hildegard Test",
        username = "hildetest",
        avatarUrl = "urlurl",
        distance = 12345678,
        duration = 10240,
        points = 4711,
        mastodonUrl = "https://social.traewelling.org/@hildetest",
        privateProfile = false,
        home = null,
        language = null,
        following = false,
        followRequestPending = false,
        muted = false,
        bio = "Unterwegs mit ICE, Regionalbahn und Straßenbahn quer durch Europa.",
        defaultStatusVisibility = null,
        followedBy = false,
        pointsEnabled = true,
        profileLinks = listOf(
            ProfileLink("website", "https://traewelling.de"),
            ProfileLink("github", "https://github.com/Traewelling"),
            ProfileLink("bluesky", "https://bsky.app/profile/traewelling.de")
        )
    )

    MainTheme {
        UserCardContent(
            user = user1,
            loggedInUser = user1,
            modifier = Modifier.padding(8.dp)
        )
    }
}

@Preview(name = "Other Profile")
@Composable
private fun UserCardOtherPreview() {
    val user1 = User(
        id = 0,
        name = "Hildegard Test",
        username = "hildetest",
        avatarUrl = "urlurl",
        distance = 12345678,
        duration = 10240,
        points = 4711,
        mastodonUrl = null,
        privateProfile = false,
        home = null,
        language = null,
        following = false,
        followRequestPending = false,
        muted = false,
        bio = null,
        defaultStatusVisibility = null,
        followedBy = false
    )
    val user2 = User(
        id = 1,
        name = "Sebastian Sepp",
        username = "sebblsepp",
        avatarUrl = "urlurl",
        distance = 567890,
        duration = 456,
        points = 42,
        mastodonUrl = null,
        privateProfile = true,
        home = null,
        language = null,
        following = false,
        followRequestPending = false,
        muted = false,
        bio = null,
        defaultStatusVisibility = null,
        followedBy = true,
        pointsEnabled = false,
        profileLinks = listOf(
            ProfileLink("instagram", "https://instagram.com/example"),
            ProfileLink("tiktok", "https://tiktok.com/@example")
        )
    )

    MainTheme {
        UserCardContent(
            user = user2,
            loggedInUser = user1,
            modifier = Modifier.padding(8.dp)
        )
    }
}
