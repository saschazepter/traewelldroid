package de.hbch.traewelling.ui.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.hbch.traewelling.R
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.ui.tag.StatusTag
import de.hbch.traewelling.ui.user.getDurationString
import de.hbch.traewelling.util.getFormattedDistance
import de.hbch.traewelling.util.shareStatus
import kotlinx.coroutines.launch

@Composable
fun SharePicDialog(
    status: Status,
    loggedInUserMastodonUrl: String? = null,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()
    val context = LocalContext.current

    var shareImage by remember { mutableStateOf(true) }
    var shareTags by remember { mutableStateOf(true) }

    Column(
        modifier = modifier.padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(id = R.string.title_share),
            style = MaterialTheme.typography.titleLarge
        )
        SwitchWithIconAndText(
            checked = shareImage,
            onCheckedChange = {
                shareImage = it
            },
            drawableId = R.drawable.ic_image,
            stringId = R.string.share_as_image
        )
        if (shareImage) {
            SwitchWithIconAndText(
                checked = shareTags,
                onCheckedChange = {
                    shareTags = it
                },
                drawableId = R.drawable.ic_tag,
                stringId = R.string.share_tags_on_image
            )
            Box(
                modifier = Modifier
                    .drawWithContent {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    }
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                SharePic(
                    status = status,
                    loggedInUserMastodonUrl = loggedInUserMastodonUrl,
                    shareTags = shareTags,
                    modifier = Modifier.padding(4.dp)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            ButtonWithIconAndText(
                stringId = R.string.title_share,
                drawableId = R.drawable.ic_share,
                onClick = {
                    coroutineScope.launch {
                        var bitmap: ImageBitmap? = null
                        if (shareImage) {
                            bitmap = graphicsLayer.toImageBitmap()
                        }
                        context.shareStatus(status, bitmap)
                    }
                }
            )
        }
    }
}

@Composable
fun SharePic(
    status: Status,
    modifier: Modifier = Modifier,
    loggedInUserMastodonUrl: String? = null,
    shareTags: Boolean = true
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val primaryColor = MaterialTheme.colorScheme.primary
    val message = status.getStatusBody(
        loggedInUserMastodonUrl = loggedInUserMastodonUrl
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
    ) {
        JourneyRouteSection(
            lineColor = primaryColor,
            surfaceColor = surfaceColor,
            origin = {
                JourneyStationRow(
                    station = status.journey.origin,
                    timePlanned = status.journey.origin.departurePlanned,
                    timeReal = status.journey.departureManual ?: status.journey.origin.departureReal
                )
            },
            middleContent = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        JourneyTravelTypeIcon(
                            iconRes = status.journey.icon,
                            contentDescription = stringResource(id = status.journey.text),
                            monochromeTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        LineIconView(
                            lineName = status.journey.line,
                            lineColorString = status.journey.lineColor,
                            textColorString = status.journey.textColor
                        )
                        Text(
                            text = "${getFormattedDistance(status.journey.distance)} · ${getDurationString(duration = status.journey.duration)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (message.first.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_quote),
                                contentDescription = null,
                                tint = primaryColor.copy(alpha = 0.8f),
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            CustomClickableText(
                                modifier = Modifier.weight(1f),
                                text = message.first,
                                style = MaterialTheme.typography.bodyMedium.copy(color = LocalContentColor.current),
                                inlineContent = message.second
                            )
                        }
                    }
                }
            },
            destination = {
                JourneyStationRow(
                    station = status.journey.destination,
                    timePlanned = status.journey.destination.arrivalPlanned,
                    timeReal = status.journey.arrivalManual ?: status.journey.destination.arrivalReal,
                    verticalAlignment = Alignment.Bottom
                )
            }
        )
        if (shareTags) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy((-12).dp)
            ) {
                status.tags
                    .forEach {
                        StatusTag(tag = it)
                    }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfilePicture(
                    name = status.user.name,
                    url = status.user.avatarUrl,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = status.user.name
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_logo),
                    contentDescription = null,
                    tint = primaryColor
                )
                Text(
                    text = stringResource(id = R.string.app_name),
                    color = primaryColor,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
