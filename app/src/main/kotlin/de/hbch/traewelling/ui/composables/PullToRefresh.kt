package de.hbch.traewelling.ui.composables

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun PullToRefreshHapticBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    state: PullToRefreshState = rememberPullToRefreshState(),
    contentAlignment: Alignment = Alignment.TopStart,
    indicator: @Composable BoxScope.() -> Unit = {
        PullToRefreshDefaults.Indicator(
            modifier = Modifier.align(Alignment.TopCenter),
            isRefreshing = isRefreshing,
            state = state,
        )
    },
    enabled: Boolean = true,
    threshold: Dp = PullToRefreshDefaults.PositionalThreshold,
    content: @Composable BoxScope.() -> Unit,
) {
    val isPointerDown = remember { mutableStateOf(false) }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        PullToRefreshHapticFeedback(
            state = state,
            isRefreshing = isRefreshing,
            enabled = enabled,
            isPointerDown = { isPointerDown.value },
        )
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    isPointerDown.value = event.changes.any { it.pressed }
                }
            }
        },
        state = state,
        contentAlignment = contentAlignment,
        indicator = indicator,
        enabled = enabled,
        threshold = threshold,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PullToRefreshPushedBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    state: PullToRefreshState = rememberPullToRefreshState(),
    maxDistance: Dp = PullToRefreshDefaults.IndicatorMaxDistance,
    indicatorBottomPadding: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val indicatorMaxDistance = (maxDistance - indicatorBottomPadding).coerceAtLeast(0.dp)

    PullToRefreshHapticBox(
        modifier = modifier,
        state = state,
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = state,
                isRefreshing = isRefreshing,
                maxDistance = indicatorMaxDistance,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                translationY = state.distanceFraction * maxDistance.roundToPx()
            },
            content = content
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PullToRefreshInlineIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
    maxDistance: Dp = PullToRefreshDefaults.IndicatorMaxDistance,
    indicatorBottomPadding: Dp = 16.dp,
) {
    val indicatorMaxDistance = (maxDistance - indicatorBottomPadding).coerceAtLeast(0.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(maxDistance * state.distanceFraction)
    ) {
        PullToRefreshDefaults.LoadingIndicator(
            state = state,
            isRefreshing = isRefreshing,
            maxDistance = indicatorMaxDistance,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

private data class PullToRefreshHapticSnapshot(
    val thresholdReached: Boolean,
    val isRefreshing: Boolean,
    val isAnimating: Boolean,
    val enabled: Boolean,
    val isPointerDown: Boolean,
)

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
private fun PullToRefreshHapticFeedback(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    enabled: Boolean,
    isPointerDown: () -> Boolean,
) {
    val view = LocalView.current
    val currentIsRefreshing by rememberUpdatedState(isRefreshing)
    val currentEnabled by rememberUpdatedState(enabled)

    LaunchedEffect(state, view) {
        var previousThresholdReached = state.distanceFraction >= 1f
        var thresholdActivatedByUser = false

        snapshotFlow {
            PullToRefreshHapticSnapshot(
                thresholdReached = state.distanceFraction >= 1f,
                isRefreshing = currentIsRefreshing,
                isAnimating = state.isAnimating,
                enabled = currentEnabled,
                isPointerDown = isPointerDown(),
            )
        }.collect { snapshot ->
            val canTriggerHaptic =
                snapshot.enabled &&
                    !snapshot.isRefreshing &&
                    !snapshot.isAnimating &&
                    snapshot.isPointerDown

            if (!canTriggerHaptic) {
                thresholdActivatedByUser = false
                previousThresholdReached = snapshot.thresholdReached
                return@collect
            }

            if (snapshot.thresholdReached != previousThresholdReached) {
                if (snapshot.thresholdReached) {
                    thresholdActivatedByUser = true
                    view.performHapticFeedback(HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE)
                } else if (thresholdActivatedByUser) {
                    thresholdActivatedByUser = false
                    view.performHapticFeedback(HapticFeedbackConstants.GESTURE_THRESHOLD_DEACTIVATE)
                }
                previousThresholdReached = snapshot.thresholdReached
            }
        }
    }
}
