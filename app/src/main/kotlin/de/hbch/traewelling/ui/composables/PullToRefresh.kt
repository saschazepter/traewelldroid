package de.hbch.traewelling.ui.composables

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
    PullToRefreshBox(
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
