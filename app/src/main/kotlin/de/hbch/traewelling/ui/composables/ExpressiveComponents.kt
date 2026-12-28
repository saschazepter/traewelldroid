package de.hbch.traewelling.ui.composables

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.hbch.traewelling.R
import de.hbch.traewelling.theme.AlertRedDark
import de.hbch.traewelling.theme.AlertRedLight
import de.hbch.traewelling.theme.CancelledTimeDark
import de.hbch.traewelling.theme.CancelledTimeLight
import de.hbch.traewelling.theme.OnTimePillBgDark
import de.hbch.traewelling.theme.OnTimePillBgLight
import de.hbch.traewelling.theme.delayPillColors
import de.hbch.traewelling.theme.delayTimeColor
import de.hbch.traewelling.util.getLocalTimeString
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.ZonedDateTime
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 7.dp, vertical = 3.dp),
    textStyle: TextStyle = MaterialTheme.typography.labelSmall,
    fontWeight: FontWeight = FontWeight.SemiBold
) {
    Box(
        modifier = modifier
            .background(containerColor, shape)
            .padding(contentPadding)
    ) {
        Text(
            text = text,
            style = textStyle,
            fontWeight = fontWeight,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
fun RealtimeStatusTimeBlock(
    planned: ZonedDateTime,
    real: ZonedDateTime?,
    isCancelled: Boolean,
    modifier: Modifier = Modifier,
    overrideText: String? = null
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val delayMinutes = real?.let { Duration.between(planned, it).toMinutes() } ?: 0L

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isCancelled) {
            Text(
                text = getLocalTimeString(date = planned),
                style = MaterialTheme.typography.titleMedium,
                textDecoration = TextDecoration.LineThrough,
                color = if (isDark) CancelledTimeDark else CancelledTimeLight
            )
            StatusPill(
                text = stringResource(id = R.string.cancelled),
                containerColor = if (isDark) AlertRedDark else AlertRedLight,
                contentColor = Color.White
            )
        } else {
            Text(
                text = overrideText ?: getLocalTimeString(real ?: planned),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = delayTimeColor(
                    delayMinutes = delayMinutes,
                    hasRealTime = real != null,
                    isDark = isDark,
                    fallbackColor = MaterialTheme.colorScheme.onSurface
                )
            )
            if (delayMinutes > 0L) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = getLocalTimeString(date = planned),
                        style = MaterialTheme.typography.labelSmall,
                        textDecoration = TextDecoration.LineThrough,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val pillColors = delayPillColors(delayMinutes = delayMinutes, isDark = isDark)
                    StatusPill(
                        text = "+$delayMinutes",
                        containerColor = pillColors.containerColor,
                        contentColor = pillColors.contentColor
                    )
                }
            } else if (real != null) {
                StatusPill(
                    text = stringResource(id = R.string.on_time),
                    containerColor = if (isDark) OnTimePillBgDark else OnTimePillBgLight,
                    contentColor = Color.White
                )
            }
        }
    }
}

fun segmentedShape(
    index: Int,
    lastIndex: Int,
    outerRadius: Dp = 24.dp,
    innerRadius: Dp = 6.dp
): RoundedCornerShape = RoundedCornerShape(
    topStart = if ((lastIndex <= 0) || (index == 0)) outerRadius else innerRadius,
    topEnd = if ((lastIndex <= 0) || (index == 0)) outerRadius else innerRadius,
    bottomStart = if ((lastIndex <= 0) || (index == lastIndex)) outerRadius else innerRadius,
    bottomEnd = if ((lastIndex <= 0) || (index == lastIndex)) outerRadius else innerRadius
)

@Composable
fun ExpressiveSectionEntrance(
    index: Int,
    isPreview: Boolean,
    translateOffset: Dp = 24.dp,
    staggerMs: Long = 45L,
    maxStaggerIndex: Int = Int.MAX_VALUE,
    initialScale: Float = 0.97f,
    content: @Composable () -> Unit
) {
    val motionScheme = MaterialTheme.motionScheme
    val spatialSpec = motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()
    val slideScaleProgress = remember { Animatable(if (isPreview) 1f else 0f) }
    val alphaProgress = remember { Animatable(if (isPreview) 1f else 0f) }
    val translateOffsetPx = with(LocalDensity.current) { translateOffset.toPx() }
    val effectiveIndex = if (maxStaggerIndex == Int.MAX_VALUE) index else index.coerceAtMost(maxStaggerIndex)

    LaunchedEffect(Unit) {
        if (!isPreview) {
            delay((effectiveIndex * staggerMs).milliseconds)
            launch { alphaProgress.animateTo(1f, effectsSpec) }
            launch { slideScaleProgress.animateTo(1f, spatialSpec) }
        }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            val spatial = slideScaleProgress.value
            alpha = alphaProgress.value.coerceIn(0f, 1f)
            translationY = (1f - spatial) * translateOffsetPx
            val scale = initialScale + (1f - initialScale) * spatial
            scaleX = scale
            scaleY = scale
        }
    ) {
        content()
    }
}

@Composable
fun ExpressiveItemEntrance(
    itemKey: String,
    index: Int,
    shouldStagger: Boolean,
    animatedKeys: MutableSet<String>,
    isPreview: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val motionScheme = MaterialTheme.motionScheme
    val spatialSpec = motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()
    val shouldAnimate = remember(itemKey) {
        !isPreview && shouldStagger && itemKey !in animatedKeys
    }
    val slideScaleProgress = remember(itemKey) {
        Animatable(if (shouldAnimate) 0f else 1f)
    }
    val alphaProgress = remember(itemKey) {
        Animatable(if (shouldAnimate) 0f else 1f)
    }
    val translateOffsetPx = with(LocalDensity.current) { 28.dp.toPx() }

    LaunchedEffect(itemKey) {
        animatedKeys.add(itemKey)
        if (shouldAnimate) {
            delay((index.coerceAtMost(8) * 35L).milliseconds)
            launch { alphaProgress.animateTo(1f, effectsSpec) }
            launch { slideScaleProgress.animateTo(1f, spatialSpec) }
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            val spatial = slideScaleProgress.value
            alpha = alphaProgress.value.coerceIn(0f, 1f)
            translationY = (1f - spatial) * translateOffsetPx
            val scale = 0.96f + 0.04f * spatial
            scaleX = scale
            scaleY = scale
        }
    ) {
        content()
    }
}
