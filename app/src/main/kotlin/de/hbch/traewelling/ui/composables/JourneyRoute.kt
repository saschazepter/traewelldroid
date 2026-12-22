package de.hbch.traewelling.ui.composables

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.Layout
import androidx.core.graphics.ColorUtils
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.hbch.traewelling.R
import de.hbch.traewelling.api.models.trip.Stopover
import de.hbch.traewelling.util.colorFromHex
import de.hbch.traewelling.util.getLocalTimeString
import java.time.Duration
import java.time.ZonedDateTime
import kotlin.math.roundToInt

private val OnTimeLight = Color(0xFF147A2E)
private val OnTimeDark = Color(0xFF4ADE80)
private val MinorDelayTimeLight = Color(0xFFC65100)
private val MinorDelayTimeDark = Color(0xFFFFB74D)
private val MinorDelayPillBg = Color(0xFFFFB300)
private val MinorDelayPillFg = Color(0xFF1F1400)
private val MajorDelayTimeDark = Color(0xFFFF6B6B)
private val AlertRedLight = Color(0xFFB71C1C)
private val AlertRedDark = Color(0xFFC62828)
private val EarlyBlueLight = Color(0xFF1565C0)
private val EarlyBlueDark = Color(0xFF64B5F6)
private val EarlyBluePillDark = Color(0xFF1976D2)
private val CancelledTextLight = Color(0xFF5A2E31)
private val CancelledTextDark = Color(0xFFEBC8CA)
private val CancelledTimeLight = Color(0xFFB71C1C)
private val CancelledTimeDark = Color(0xFFFFB4AB)

private val multicolorJourneyIcons = setOf(
    R.drawable.ic_suburban,
    R.drawable.ic_subway,
    R.drawable.ic_tram,
    R.drawable.ic_bus,
)

private fun parseLineColor(lineColorHex: String?): Color? {
    val normalized = lineColorHex?.trim()?.removePrefix("#")?.takeIf { it.isNotEmpty() } ?: return null
    return colorFromHex("#$normalized")
}

fun resolveLineColor(
    lineColorHex: String?,
    surfaceColor: Color,
    fallback: Color,
    minContrast: Double = 4.5
): Color {
    val parsed = parseLineColor(lineColorHex) ?: fallback
    return ensureContrast(color = parsed, against = surfaceColor, minContrast = minContrast)
}

/**
 * Derives a muted tonal surface inspired by [lineColorHex] while keeping clear contrast
 * against both the raw line color and the app's base surface.
 */
fun resolveLineTintedSurface(
    lineColorHex: String?,
    baseSurface: Color,
    isDark: Boolean
): Color {
    val parsed = parseLineColor(lineColorHex) ?: return baseSurface
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(parsed.toArgb(), hsl)
    val saturation = hsl[1]
    if (saturation < 0.08f) return baseSurface

    val rawLuminance = ColorUtils.calculateLuminance(parsed.toArgb())
    hsl[1] = if (isDark) {
        (saturation * 0.30f).coerceIn(0.10f, 0.24f)
    } else {
        (saturation * 0.35f).coerceIn(0.12f, 0.28f)
    }
    hsl[2] = if (isDark) {
        0.15f
    } else {
        if (rawLuminance > 0.7f) 0.91f else 0.935f
    }
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun ensureContrast(
    color: Color,
    against: Color,
    minContrast: Double
): Color {
    val fg = color.toArgb()
    val bg = against.toArgb()
    if (ColorUtils.calculateContrast(fg, bg) >= minContrast) return color

    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(fg, hsl)
    val darken = ColorUtils.calculateLuminance(bg) > 0.5
    val initialL = hsl[2]
    var low = if (darken) 0f else initialL
    var high = if (darken) initialL else 1f
    var best = color

    repeat(12) {
        val mid = (low + high) / 2f
        hsl[2] = mid
        val candidate = ColorUtils.HSLToColor(hsl)
        if (ColorUtils.calculateContrast(candidate, bg) >= minContrast) {
            best = Color(candidate)
            if (darken) low = mid else high = mid
        } else {
            if (darken) high = mid else low = mid
        }
    }
    return best
}

@Composable
fun JourneyTravelTypeIcon(
    iconRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    monochromeTint: Color = LocalContentColor.current
) {
    if (iconRes in multicolorJourneyIcons) {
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

/**
 * Renders an origin -> (optional middle content) -> destination route with a Canvas-drawn
 * Perlschnur line aligned to the origin and destination station centers in a single layout pass.
 */
@Composable
fun JourneyRouteSection(
    lineColor: Color,
    surfaceColor: Color,
    origin: @Composable () -> Unit,
    destination: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    middleContent: @Composable () -> Unit = {}
) {
    val trackWidth = 14.dp
    val trackGap = 7.dp
    val contentVerticalGap = 10.dp

    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            Box(contentAlignment = Alignment.TopStart) { origin() }
            Box(contentAlignment = Alignment.CenterStart) { middleContent() }
            Box(contentAlignment = Alignment.BottomStart) { destination() }
            PerlschnurCanvas(
                lineColor = lineColor,
                surfaceColor = surfaceColor
            )
        }
    ) { measurables, constraints ->
        val trackWidthPx = trackWidth.roundToPx()
        val trackGapPx = trackGap.roundToPx()
        val gapPx = contentVerticalGap.roundToPx()
        val contentWidth = (constraints.maxWidth - trackWidthPx - trackGapPx).coerceAtLeast(0)
        val contentConstraints = constraints.copy(minWidth = 0, maxWidth = contentWidth)

        val originPlaceable = measurables[0].measure(contentConstraints)
        val middlePlaceable = measurables[1].measure(contentConstraints)
        val destinationPlaceable = measurables[2].measure(contentConstraints)

        val hasMiddle = middlePlaceable.height > 0
        val middleY = originPlaceable.height + if (hasMiddle) gapPx else 0
        val destinationY = middleY + middlePlaceable.height + gapPx
        val totalHeight = destinationY + destinationPlaceable.height

        // Anchor the top dot to origin's first line and bottom dot to destination's bottom line
        val dotRadiusPx = 7.dp.toPx().roundToInt()
        val lineCenterOffsetPx = 12.dp.toPx().roundToInt()
        val topDotY = (originPlaceable.height / 2).coerceIn(dotRadiusPx, lineCenterOffsetPx)
        val bottomDotOffsetFromEnd = (destinationPlaceable.height / 2).coerceIn(dotRadiusPx, lineCenterOffsetPx)
        val bottomDotY = totalHeight - bottomDotOffsetFromEnd
        val trackHeight = ((bottomDotY - topDotY) + (dotRadiusPx * 2)).coerceAtLeast(dotRadiusPx * 2)
        val trackPlaceable = measurables[3].measure(
            Constraints.fixed(width = trackWidthPx, height = trackHeight)
        )

        val contentX = trackWidthPx + trackGapPx

        layout(constraints.maxWidth, totalHeight) {
            trackPlaceable.placeRelative(x = 0, y = topDotY - dotRadiusPx)
            originPlaceable.placeRelative(x = contentX, y = 0)
            if (hasMiddle) {
                middlePlaceable.placeRelative(x = contentX, y = middleY)
            }
            destinationPlaceable.placeRelative(x = contentX, y = destinationY)
        }
    }
}

@Composable
private fun PerlschnurCanvas(
    lineColor: Color,
    surfaceColor: Color
) {
    Canvas(modifier = Modifier) {
        val cx = size.width / 2f
        val dotRadius = 7.dp.toPx()
        val destinationInnerRadius = 3.dp.toPx()
        val strokeWidth = 4.dp.toPx()
        val bottomY = (size.height - dotRadius).coerceAtLeast(dotRadius)

        drawLine(
            color = lineColor,
            start = Offset(cx, dotRadius),
            end = Offset(cx, bottomY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        drawCircle(color = lineColor, radius = dotRadius, center = Offset(cx, dotRadius))

        drawCircle(color = lineColor, radius = dotRadius, center = Offset(cx, bottomY))
        drawCircle(color = surfaceColor, radius = destinationInnerRadius, center = Offset(cx, bottomY))
    }
}

@Composable
fun JourneyStationRow(
    station: Stopover,
    timePlanned: ZonedDateTime,
    timeReal: ZonedDateTime?,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    stationSelected: ((Int, ZonedDateTime?) -> Unit)? = null
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isCancelled = station.isCancelled
    val delayMinutes = timeReal?.let { Duration.between(timePlanned, it).toMinutes() } ?: 0L
    val hasDeviation = delayMinutes != 0L
    val isEarly = delayMinutes < 0L
    val displayedTime = if (isCancelled) timePlanned else (timeReal ?: timePlanned)
    val timeColor = when {
        isCancelled -> if (isDark) CancelledTimeDark else CancelledTimeLight
        delayMinutes > 5L -> if (isDark) MajorDelayTimeDark else AlertRedLight
        delayMinutes > 0L -> if (isDark) MinorDelayTimeDark else MinorDelayTimeLight
        isEarly -> if (isDark) EarlyBlueDark else EarlyBlueLight
        timeReal != null -> if (isDark) OnTimeDark else OnTimeLight
        else -> MaterialTheme.colorScheme.onSurface
    }
    val stationTextStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, lineHeight = 24.sp)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = verticalAlignment
    ) {
        Text(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (stationSelected != null) {
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { stationSelected(station.station.id, null) }
                    } else {
                        Modifier
                    }
                ),
            text = station.station.name,
            style = stationTextStyle,
            fontWeight = FontWeight.SemiBold,
            overflow = TextOverflow.Ellipsis,
            maxLines = 2,
            textDecoration = if (isCancelled) TextDecoration.LineThrough else TextDecoration.None,
            color = when {
                isCancelled -> if (isDark) CancelledTextDark else CancelledTextLight
                stationSelected != null -> lineColor
                else -> MaterialTheme.colorScheme.onSurface
            }
        )

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                modifier = if (stationSelected != null) {
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { stationSelected(station.station.id, displayedTime) }
                } else {
                    Modifier
                },
                text = getLocalTimeString(date = displayedTime),
                color = timeColor,
                style = stationTextStyle,
                fontWeight = FontWeight.Bold,
                textDecoration = if (isCancelled) TextDecoration.LineThrough else TextDecoration.None
            )
            if (isCancelled) {
                Box(
                    modifier = Modifier
                        .background(
                            color = if (isDark) AlertRedDark else AlertRedLight,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.cancelled),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            } else if (hasDeviation) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = getLocalTimeString(date = timePlanned),
                        textDecoration = TextDecoration.LineThrough,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .background(
                                color = when {
                                    isEarly -> if (isDark) EarlyBluePillDark else EarlyBlueLight
                                    delayMinutes > 5L -> if (isDark) AlertRedDark else AlertRedLight
                                    else -> MinorDelayPillBg
                                },
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (isEarly) delayMinutes.toString() else "+$delayMinutes",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                lineHeight = 12.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = if (isEarly || (delayMinutes > 5L)) Color.White else MinorDelayPillFg,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
