package de.hbch.traewelling.ui.wrapped

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.hbch.traewelling.R
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.api.models.status.StatusBusiness
import de.hbch.traewelling.api.models.trip.ProductType
import de.hbch.traewelling.api.models.wrapped.WRAPPED_YEAR
import de.hbch.traewelling.api.models.wrapped.WrappedData
import de.hbch.traewelling.data.models.AppPreferences
import de.hbch.traewelling.data.repositories.AppPreferencesRepository
import de.hbch.traewelling.theme.AppTypography
import de.hbch.traewelling.theme.BTModernStandard
import de.hbch.traewelling.theme.LocalColorScheme
import de.hbch.traewelling.theme.LocalFont
import de.hbch.traewelling.theme.getBTModern
import de.hbch.traewelling.ui.composables.ButtonWithIconAndText
import de.hbch.traewelling.ui.composables.DataLoading
import de.hbch.traewelling.ui.composables.OpenRailwayMapView
import de.hbch.traewelling.ui.composables.SharePic
import de.hbch.traewelling.ui.composables.traewelldroidMapBaseStyleUri
import de.hbch.traewelling.util.getFormattedDistance
import de.hbch.traewelling.ui.user.getDurationString
import de.hbch.traewelling.util.getLocalDateString
import de.hbch.traewelling.util.performSegmentTickHaptic
import kotlinx.coroutines.flow.first
import org.maplibre.compose.camera.CameraAnimation
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.map.AndroidRenderMode
import org.maplibre.compose.map.MapState
import org.maplibre.compose.map.MapUiOptions
import org.maplibre.compose.util.DpPadding
import java.time.ZoneId
import java.time.format.TextStyle
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun WrappedTeaser(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val primaryColor = LocalColorScheme.current.primary
    OutlinedCard(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_statistics),
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(32.dp)
                )
                val text = stringResource(R.string.year_is_over, WRAPPED_YEAR)
                Text(
                    text = text,
                    fontFamily = getBTModern(text),
                    style = LocalFont.current.titleMedium,
                    color = primaryColor,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = stringResource(R.string.discover_recap, WRAPPED_YEAR),
                style = LocalFont.current.bodyMedium,
                modifier = Modifier.fillMaxWidth()
            )
            ButtonWithIconAndText(
                stringId = R.string.take_me_back,
                drawableId = R.drawable.ic_arrow_right,
                onClick = {
                    context.startActivity(Intent(context, WrappedActivity::class.java))
                }
            )
        }
    }
}

@Composable
fun WrappedIsBeingPrepared(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DataLoading()
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.wrapped_is_being_prepared),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WrappedError(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.wrapped_load_error),
            style = AppTypography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(text = stringResource(R.string.wrapped_retry))
        }
    }
}

@Composable
fun WrappedEmpty(
    year: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.wrapped_no_trips, year),
            style = AppTypography.titleLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WrappedGreeting(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        header = {
            val greeting = stringResource(R.string.wrapped_hey, wrappedData.userDisplayName)
                .replace(" !", "!")
            Text(
                modifier = it,
                text = greeting,
                style = AppTypography.headlineLarge
            )
        },
        status = null,
        showTraewelldroid = false
    ) {
        Text(
            modifier = it,
            text = stringResource(R.string.wrapped_intro, wrappedData.year),
            style = AppTypography.titleLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WrappedTotalJourneys(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    val summary = wrappedData.overview ?: return
    val primaryColor = LocalColorScheme.current.primary
    val primarySpanStyle = SpanStyle(color = primaryColor)
    val btModernStyle = SpanStyle(fontFamily = BTModernStandard)
    val largeSpanStyle = SpanStyle(fontSize = AppTypography.headlineLarge.fontSize)
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        header = {
            val annotatedString = buildAnnotatedString {
                withStyle(primarySpanStyle.merge(btModernStyle)) {
                    append(summary.totalCheckins.toString())
                }
                append(' ')
                append(stringResource(R.string.wrapped_times))
            }
            Text(
                modifier = it,
                text = annotatedString,
                style = AppTypography.headlineLarge
            )
        },
        status = null
    ) {
        val annotatedString = buildAnnotatedString {
            appendLine(stringResource(R.string.wrapped_times_checked_in))
            appendLine()
            withStyle(primarySpanStyle.merge(largeSpanStyle).merge(btModernStyle)) {
                appendLine(getFormattedDistance(summary.totalDistanceMeters))
            }
            appendLine()
            appendLine(stringResource(R.string.and))
            appendLine()
            withStyle(primarySpanStyle.merge(largeSpanStyle).merge(btModernStyle)) {
                appendLine(getDurationString(summary.totalDurationMinutes))
            }
            appendLine()
            append(stringResource(R.string.of_travel))
        }
        Text(
            modifier = it,
            text = annotatedString,
            style = AppTypography.titleLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WrappedExplorerBalance(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    val summary = wrappedData.overview ?: return
    val primaryColor = LocalColorScheme.current.primary
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = null,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_explorer_title),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        Column(
            modifier = it,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = stringResource(
                    R.string.wrapped_explorer_active_days,
                    summary.activeDays,
                    wrappedData.totalDaysInRange
                ),
                style = AppTypography.titleLarge,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ExplorerStatBadge(
                    value = summary.totalStations.toString(),
                    label = stringResource(R.string.wrapped_explorer_stations),
                    accentColor = primaryColor
                )
                ExplorerStatBadge(
                    value = summary.totalLines.toString(),
                    label = stringResource(R.string.wrapped_explorer_lines),
                    accentColor = primaryColor
                )
                ExplorerStatBadge(
                    value = summary.totalOperators.toString(),
                    label = stringResource(R.string.wrapped_explorer_operators),
                    accentColor = primaryColor
                )
            }

            if (summary.meanDistanceMeters > 0) {
                Text(
                    text = stringResource(
                        R.string.wrapped_explorer_mean_distance,
                        getFormattedDistance(summary.meanDistanceMeters)
                    ),
                    style = AppTypography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ExplorerStatBadge(
    value: String,
    label: String,
    accentColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = value,
            style = AppTypography.headlineLarge,
            fontFamily = BTModernStandard,
            color = accentColor
        )
        Text(
            text = label,
            style = AppTypography.titleSmall,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WrappedRouteMap(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    mapExpanded: Boolean,
    onMapExpandedChange: (Boolean) -> Unit,
    onRegisterShareAction: ((suspend () -> ImageBitmap?)?) -> Unit,
    modifier: Modifier = Modifier
) {
    val entries = wrappedData.routeMapEntries
    if (entries.isEmpty()) return

    val context = LocalContext.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val isDark = isSystemInDarkTheme()
    val mapLanguageTag = LocalLocale.current.platformLocale.language
    val primaryColor = LocalColorScheme.current.primary
    val polylineOutlineColor = if (isDark) Color.White else Color.Black

    val appPreferencesRepository = remember(context) { AppPreferencesRepository(context) }
    val appPreferences by appPreferencesRepository.appPreferencesFlow.collectAsStateWithLifecycle(
        AppPreferences()
    )
    val selectedOrmLayer = appPreferences.ormLayer

    val preparedData by produceState<PreparedRouteMapData?>(initialValue = null, entries) {
        value = prepareWrappedRouteMapFiles(context.cacheDir, entries)
    }

    val availableCategories = preparedData?.availableCategories.orEmpty()
    var enabledCategories by remember(availableCategories) { mutableStateOf(availableCategories.toSet()) }
    var ormEnabled by remember { mutableStateOf(true) }
    var mapState by remember { mutableStateOf<MapState?>(null) }
    var hasFittedBounds by remember(preparedData) { mutableStateOf(false) }
    var mapSizePx by remember { mutableStateOf(IntSize.Zero) }
    var isExporting by remember { mutableStateOf(false) }
    var exportedMapSnapshot by remember { mutableStateOf<ImageBitmap?>(null) }

    val textureUiOptions = remember {
        MapUiOptions {
            renderMode = AndroidRenderMode.Texture
        }
    }

    LaunchedEffect(preparedData, mapState) {
        val data = preparedData ?: return@LaunchedEffect
        val map = mapState ?: return@LaunchedEffect
        if (hasFittedBounds) return@LaunchedEffect
        data.boundingBox?.let { bbox ->
            snapshotFlow { map.viewport }
                .first { viewport -> viewport != null }
            map.animateCameraToBounds(
                boundingBox = bbox,
                fit = CameraFit(fitPadding = DpPadding(36.dp, 36.dp, 36.dp, 36.dp)),
                animation = CameraAnimation.Ease { duration = 100.milliseconds }
            )
            hasFittedBounds = true
        }
    }

    val shareAction by rememberUpdatedState<suspend () -> ImageBitmap?> {
        val data = preparedData ?: return@rememberUpdatedState null
        isExporting = true
        try {
            val widthDp = if (mapSizePx.width > 0) with(density) { mapSizePx.width.toDp() } else 320.dp
            val heightDp = if (mapSizePx.height > 0) with(density) { mapSizePx.height.toDp() } else 280.dp
            val snapshotSize = DpSize(
                width = widthDp.coerceAtLeast(64.dp),
                height = heightDp.coerceAtLeast(64.dp)
            )
            val currentCamera = mapState?.cameraPosition ?: data.initialCameraPosition
            val snapshot = captureWrappedMapSnapshot(
                baseStyleUri = traewelldroidMapBaseStyleUri(isDark, mapLanguageTag),
                ormLayer = selectedOrmLayer,
                includeOrm = ormEnabled,
                preparedData = data,
                enabledCategories = enabledCategories,
                outlineColor = polylineOutlineColor,
                cameraPosition = currentCamera,
                size = snapshotSize,
                density = density,
                layoutDirection = layoutDirection
            ) ?: renderFallbackRouteMapBitmap(
                entries = entries,
                enabledCategories = enabledCategories,
                boundingBox = data.boundingBox,
                widthPx = mapSizePx.width.coerceAtLeast(640),
                heightPx = mapSizePx.height.coerceAtLeast(520),
                isDark = isDark
            )
            exportedMapSnapshot = snapshot
            withFrameNanos { }
            withFrameNanos { }
            graphicsLayer.toImageBitmap()
        } finally {
            exportedMapSnapshot = null
            isExporting = false
        }
    }

    DisposableEffect(Unit) {
        onRegisterShareAction { shareAction() }
        onDispose { onRegisterShareAction(null) }
    }

    val uniqueMeters = wrappedData.uniqueNetworkDistanceMeters.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
    val routinePercent = wrappedData.routineSharePercent
    val scrollState = rememberScrollState()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullHeight = maxHeight
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState, enabled = !mapExpanded)
                .padding(bottom = if (mapExpanded) 0.dp else 96.dp),
            contentAlignment = if (mapExpanded) Alignment.TopCenter else Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (mapExpanded) Modifier.height(fullHeight) else Modifier)
                    .drawWithContent {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    }
                    .background(LocalColorScheme.current.surface)
                    .padding(if (mapExpanded) 8.dp else 16.dp)
            ) {
                Column(
                    modifier = if (mapExpanded) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (mapExpanded) 8.dp else 14.dp)
                ) {
                    AnimatedVisibility(visible = !mapExpanded) {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = stringResource(R.string.wrapped_route_map_title, wrappedData.year),
                            style = AppTypography.headlineLarge
                        )
                    }

                    if (mapExpanded && availableCategories.isNotEmpty() && !isExporting) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(availableCategories, key = { it.name }) { category ->
                                RouteCategoryFilterChip(
                                    category = category,
                                    selected = category in enabledCategories,
                                    onToggle = {
                                        enabledCategories = if (category in enabledCategories) {
                                            enabledCategories - category
                                        } else {
                                            enabledCategories + category
                                        }
                                    }
                                )
                            }
                        }
                    }

                    val mapContainerModifier = if (mapExpanded) {
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.15f)
                            .clip(RoundedCornerShape(16.dp))
                    }

                    Box(
                        modifier = mapContainerModifier
                            .onSizeChanged { mapSizePx = it },
                        contentAlignment = Alignment.Center
                    ) {
                        val readyData = preparedData
                        if (readyData == null) {
                            DataLoading()
                        } else {
                            OpenRailwayMapView(
                                modifier = Modifier.fillMaxSize(),
                                initialCameraPosition = readyData.initialCameraPosition,
                                ormEnabled = ormEnabled,
                                onOrmEnabledChange = { ormEnabled = it },
                                showControls = !isExporting,
                                uiOptions = textureUiOptions,
                                onMapReady = { mapState = it },
                                overlayContent = {
                                    IconToggleButton(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp),
                                        checked = mapExpanded,
                                        onCheckedChange = onMapExpandedChange,
                                        shapes = IconButtonDefaults.toggleableShapes(),
                                        colors = IconButtonDefaults.filledIconToggleButtonColors()
                                    ) {
                                        AnimatedContent(mapExpanded, label = "WrappedMapExpansionIcon") { expanded ->
                                            Icon(
                                                painter = painterResource(
                                                    id = if (expanded) R.drawable.ic_fullscreen_exit else R.drawable.ic_fullscreen
                                                ),
                                                contentDescription = stringResource(
                                                    if (expanded) R.string.wrapped_route_map_collapse else R.string.wrapped_route_map_expand
                                                )
                                            )
                                        }
                                    }
                                }
                            ) {
                                WrappedRouteMapLayers(
                                    preparedData = readyData,
                                    enabledCategories = enabledCategories,
                                    outlineColor = polylineOutlineColor
                                )
                            }
                        }

                        exportedMapSnapshot?.let { snapshot ->
                            Image(
                                bitmap = snapshot,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    if (availableCategories.isNotEmpty()) {
                        if (!isExporting) {
                            if (!mapExpanded) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    availableCategories.forEach { category ->
                                        RouteCategoryFilterChip(
                                            category = category,
                                            selected = category in enabledCategories,
                                            onToggle = {
                                                enabledCategories = if (category in enabledCategories) {
                                                    enabledCategories - category
                                                } else {
                                                    enabledCategories + category
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            val activeCategories = availableCategories.filter { it in enabledCategories }
                            if (activeCategories.size > 1) {
                                RouteCategoryStaticLegend(categories = activeCategories)
                            }
                        }
                    }

                    AnimatedVisibility(visible = !mapExpanded) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (uniqueMeters > 0) {
                                Text(
                                    text = stringResource(
                                        R.string.wrapped_route_map_unique,
                                        getFormattedDistance(uniqueMeters)
                                    ),
                                    style = AppTypography.titleLarge,
                                    color = primaryColor,
                                    fontFamily = BTModernStandard,
                                    textAlign = TextAlign.Center
                                )
                            }

                            if (routinePercent != null) {
                                val explorerPercent = (100 - routinePercent).coerceIn(0, 100)
                                Text(
                                    text = stringResource(
                                        R.string.wrapped_route_map_routine,
                                        routinePercent,
                                        explorerPercent
                                    ),
                                    style = AppTypography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (!mapExpanded || isExporting) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_logo),
                                contentDescription = null,
                                tint = primaryColor
                            )
                            Text(
                                text = stringResource(id = R.string.app_name),
                                color = primaryColor,
                                style = AppTypography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteCategoryFilterChip(
    category: ProductType,
    selected: Boolean,
    onToggle: () -> Unit
) {
    val dotColor = category.routeMapColor
    val view = LocalView.current
    FilterChip(
        selected = selected,
        onClick = {
            view.performSegmentTickHaptic()
            onToggle()
        },
        label = {
            Text(
                text = stringResource(id = category.text),
                style = AppTypography.labelMedium
            )
        },
        leadingIcon = {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (selected) dotColor else dotColor.copy(alpha = 0.35f))
            )
        }
    )
}

@Composable
private fun RouteCategoryStaticLegend(
    categories: List<ProductType>
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        categories.forEach { category ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(category.routeMapColor)
                )
                Text(
                    text = stringResource(id = category.text),
                    style = AppTypography.labelSmall
                )
            }
        }
    }
}

@Composable
fun WrappedOperatorDistance(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = null,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_favorite_operator),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        val primaryColor = LocalColorScheme.current.primary
        val primarySpanStyle = SpanStyle(color = primaryColor)
        val largeSpanStyle = SpanStyle(fontSize = AppTypography.headlineLarge.fontSize)
        val centerAlignedStyle = ParagraphStyle(textAlign = TextAlign.Center)

        val annotatedString = buildAnnotatedString {
            appendLine(stringResource(R.string.wrapped_farest_travels))
            appendLine()
            val distanceOperator = wrappedData.topOperatorByDistance?.name ?: stringResource(R.string.unknown)
            withStyle(primarySpanStyle.merge(largeSpanStyle).merge(SpanStyle(fontFamily = getBTModern(distanceOperator)))) {
                withStyle(centerAlignedStyle) {
                    appendLine(distanceOperator)
                }
            }
            appendLine()
            append(stringResource(R.string.wrapped_in_a_total))
            withStyle(primarySpanStyle.merge(largeSpanStyle).merge(SpanStyle(fontFamily = BTModernStandard))) {
                appendLine(" ${getFormattedDistance(wrappedData.topOperatorByDistance?.distanceMeters ?: 0)}")
            }
        }
        Text(
            modifier = it,
            text = annotatedString,
            style = AppTypography.titleLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WrappedOperatorDuration(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = null,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_times_travels),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        val primaryColor = LocalColorScheme.current.primary
        val primarySpanStyle = SpanStyle(color = primaryColor)
        val largeSpanStyle = SpanStyle(fontSize = AppTypography.headlineLarge.fontSize)
        val centerAlignedStyle = ParagraphStyle(textAlign = TextAlign.Center)

        val annotatedString = buildAnnotatedString {
            appendLine(stringResource(R.string.wrapped_longest_travels))
            val durationOperator = wrappedData.topOperatorByDuration?.name ?: stringResource(R.string.unknown)
            withStyle(primarySpanStyle.merge(largeSpanStyle).merge(SpanStyle(fontFamily = getBTModern(durationOperator)))) {
                withStyle(centerAlignedStyle) {
                    append(durationOperator)
                }
            }
            appendLine()
            append(stringResource(R.string.wrapped_in_a_total))
            withStyle(primarySpanStyle.merge(largeSpanStyle).merge(SpanStyle(fontFamily = BTModernStandard))) {
                appendLine(" ${getDurationString(wrappedData.topOperatorByDuration?.durationMinutes ?: 0)}")
            }
            appendLine()
            appendLine(stringResource(R.string.wrapped_like_trains))
        }
        Text(
            modifier = it,
            text = annotatedString,
            style = AppTypography.titleLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WrappedLines(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = null,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_favorite_lines),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        val primaryColor = LocalColorScheme.current.primary
        val primarySpanStyle = SpanStyle(color = primaryColor)

        val annotatedString = buildAnnotatedString {
            val topDistLine = wrappedData.topLineByDistance
            val topDurLine = wrappedData.topLineByDuration
            val distanceLine = topDistLine?.linename
            if (!distanceLine.isNullOrBlank()) {
                appendLine(stringResource(R.string.wrapped_line_distance))
                withStyle(primarySpanStyle.merge(SpanStyle(fontFamily = getBTModern(distanceLine)))) {
                    append(distanceLine)
                }
                val distOperatorName = topDistLine.operator?.name
                if (!distOperatorName.isNullOrBlank()) {
                    append(' ')
                    append(stringResource(R.string.operated_by))
                    append(' ')
                    val distanceOperator = "$distOperatorName (${getFormattedDistance(topDistLine.distanceMeters)})"
                    withStyle(primarySpanStyle.merge(SpanStyle(fontFamily = getBTModern(distanceOperator)))) {
                        appendLine(distanceOperator)
                    }
                } else {
                    withStyle(primarySpanStyle.merge(SpanStyle(fontFamily = BTModernStandard))) {
                        appendLine(" (${getFormattedDistance(topDistLine.distanceMeters)})")
                    }
                }
            }
            val durationLine = topDurLine?.linename
            if (!durationLine.isNullOrBlank()) {
                if (!distanceLine.isNullOrBlank()) {
                    appendLine()
                }
                appendLine(stringResource(R.string.wrapped_line_duration))
                withStyle(primarySpanStyle.merge(SpanStyle(fontFamily = getBTModern(durationLine)))) {
                    append(durationLine)
                }
                val durOperatorName = topDurLine.operator?.name
                if (!durOperatorName.isNullOrBlank()) {
                    append(' ')
                    append(stringResource(R.string.operated_by))
                    append(' ')
                    val durationOperatorText = "$durOperatorName (${getDurationString(topDurLine.durationMinutes)})"
                    withStyle(primarySpanStyle.merge(SpanStyle(fontFamily = getBTModern(durationOperatorText)))) {
                        appendLine(durationOperatorText)
                    }
                } else {
                    withStyle(primarySpanStyle.merge(SpanStyle(fontFamily = BTModernStandard))) {
                        appendLine(" (${getDurationString(topDurLine.durationMinutes)})")
                    }
                }
            }
        }
        Text(
            modifier = it,
            text = annotatedString,
            style = AppTypography.titleLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WrappedFavoriteRoutes(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    val primaryColor = LocalColorScheme.current.primary
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = null,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_favorite_routes_title),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        Column(
            modifier = it,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.wrapped_favorite_routes_subtitle),
                style = AppTypography.titleLarge,
                textAlign = TextAlign.Center
            )
            wrappedData.topRoutes.forEachIndexed { index, route ->
                val origin = route.origin ?: return@forEachIndexed
                val destination = route.destination ?: return@forEachIndexed
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val title = stringResource(
                        R.string.wrapped_route_entry,
                        index + 1,
                        origin,
                        destination,
                        route.count
                    )
                    Text(
                        text = title,
                        style = if (index == 0) AppTypography.titleLarge else AppTypography.titleMedium,
                        color = if (index == 0) primaryColor else LocalColorScheme.current.onSurface,
                        fontFamily = getBTModern(title),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${getFormattedDistance(route.distanceMeters)} · ${getDurationString(route.durationMinutes)}",
                        style = AppTypography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun WrappedTopDestinations(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = null,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_top_destinations),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.wrapped_your_top_destinations),
                style = AppTypography.titleLarge,
                textAlign = TextAlign.Center
            )
            wrappedData.topStations.forEachIndexed { index, destination ->
                val stationName = destination.name ?: return@forEachIndexed
                Text(
                    text = "${index + 1}. $stationName (${destination.count}x)",
                    style = AppTypography.headlineMedium,
                    textAlign = TextAlign.Center,
                    fontFamily = getBTModern(stationName)
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun WrappedTransportPersonality(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val primaryColor = LocalColorScheme.current.primary
    val topCategory = wrappedData.categories.firstOrNull()
    val personalityRes = when (topCategory?.productType) {
        ProductType.NATIONAL_EXPRESS -> R.string.wrapped_personality_ice
        ProductType.NATIONAL -> R.string.wrapped_personality_ic
        ProductType.REGIONAL, ProductType.REGIONAL_EXPRESS -> R.string.wrapped_personality_regional
        ProductType.SUBURBAN -> R.string.wrapped_personality_suburban
        ProductType.SUBWAY -> R.string.wrapped_personality_subway
        ProductType.TRAM -> R.string.wrapped_personality_tram
        ProductType.BUS -> R.string.wrapped_personality_bus
        ProductType.FERRY -> R.string.wrapped_personality_ferry
        ProductType.PLANE -> R.string.wrapped_personality_plane
        else -> R.string.wrapped_personality_default
    }

    val totalPurposeDuration = wrappedData.purposes.sumOf { it.duration }
    val dominantPurpose = wrappedData.purposes.firstOrNull()

    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = null,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_personality_title),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        Column(
            modifier = it,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val personalityTitle = stringResource(personalityRes)
            Text(
                text = personalityTitle,
                style = AppTypography.headlineLarge,
                color = primaryColor,
                fontFamily = getBTModern(personalityTitle),
                textAlign = TextAlign.Center
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                wrappedData.categories.take(3).forEachIndexed { idx, cat ->
                    Text(
                        text = "${idx + 1}. ${cat.getLabel(context)}: ${cat.checkInCount}x (${getDurationString(cat.duration)})",
                        style = AppTypography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (dominantPurpose != null && totalPurposeDuration > 0) {
                val share = ((dominantPurpose.duration.toDouble() / totalPurposeDuration.toDouble()) * 100.0).roundToInt()
                val purposeTextRes = when (dominantPurpose.businessType) {
                    StatusBusiness.PRIVATE -> R.string.wrapped_personality_purpose_private
                    StatusBusiness.COMMUTE -> R.string.wrapped_personality_purpose_commute
                    StatusBusiness.BUSINESS -> R.string.wrapped_personality_purpose_business
                }
                Text(
                    text = stringResource(purposeTextRes, share),
                    style = AppTypography.titleLarge,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun WrappedTimeHighlights(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    val highlights = wrappedData.timeHighlights ?: return
    val primaryColor = LocalColorScheme.current.primary
    val zone = ZoneId.systemDefault()

    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = null,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_time_title),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        Column(
            modifier = it,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            highlights.longestStreak?.let { streak ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.wrapped_time_streak, streak.lengthDays),
                        style = AppTypography.headlineMedium,
                        color = primaryColor,
                        fontFamily = BTModernStandard,
                        textAlign = TextAlign.Center
                    )
                    val streaksToShow = if (streak.lengthDays > 1) {
                        highlights.longestStreaks.take(5)
                    } else if (highlights.longestStreaks.size == 1) {
                        highlights.longestStreaks
                    } else {
                        emptyList()
                    }
                    streaksToShow.forEach { s ->
                        val startText = getLocalDateString(s.startDate.atStartOfDay(zone))
                        val rangeText = if (s.startDate == s.endDate) {
                            startText
                        } else {
                            "$startText – ${getLocalDateString(s.endDate.atStartOfDay(zone))}"
                        }
                        Text(
                            text = rangeText,
                            style = AppTypography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            highlights.busiestDayByCheckins?.let { day ->
                Text(
                    text = stringResource(
                        R.string.wrapped_time_busiest_day,
                        getLocalDateString(day.date.atStartOfDay(zone)),
                        day.checkInCount,
                        getDurationString(day.durationMinutes)
                    ),
                    style = AppTypography.titleLarge,
                    textAlign = TextAlign.Center
                )
            }

            highlights.busiestDayByDuration?.let { day ->
                if (day.date != highlights.busiestDayByCheckins?.date) {
                    Text(
                        text = stringResource(
                            R.string.wrapped_time_longest_day,
                            getLocalDateString(day.date.atStartOfDay(zone)),
                            getDurationString(day.durationMinutes)
                        ),
                        style = AppTypography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }

            highlights.favoriteWeekday?.let { weekday ->
                val locale = LocalLocale.current.platformLocale
                val dayName = weekday.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
                Text(
                    text = stringResource(
                        R.string.wrapped_time_weekday,
                        dayName,
                        weekday.checkInCount
                    ),
                    style = AppTypography.titleLarge,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun WrappedLongestDistanceTrip(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    val status = wrappedData.overview?.longestCheckinByDistance
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = status,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_longest_distance_trip),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        val text = if (status == null) {
            stringResource(R.string.unknown)
        } else {
            stringResource(R.string.wrapped_your_furthest_trip, getLocalDateString(status.journey.origin.departurePlanned))
        }
        Text(
            modifier = it,
            text = text,
            style = AppTypography.titleLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WrappedLongestDurationTrip(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    val status = wrappedData.overview?.longestCheckinByDuration
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = status,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_longest_duration_trip),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        val text = if (status == null) {
            stringResource(R.string.unknown)
        } else {
            stringResource(R.string.wrapped_your_longest_trip, getLocalDateString(status.journey.origin.departurePlanned))
        }
        Text(
            modifier = it,
            text = text,
            style = AppTypography.titleLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WrappedShortestTrip(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    val shortestDist = wrappedData.overview?.shortestCheckinByDistance
    val shortestDur = wrappedData.overview?.shortestCheckinByDuration
    val status = shortestDist ?: shortestDur

    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = status,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_shortest_trip_title),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        Column(
            modifier = it,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val text = if (status == null) {
                stringResource(R.string.unknown)
            } else {
                stringResource(
                    R.string.wrapped_shortest_trip_desc,
                    getLocalDateString(status.journey.origin.departurePlanned)
                )
            }
            Text(
                text = text,
                style = AppTypography.titleLarge,
                textAlign = TextAlign.Center
            )
            if (shortestDur != null && shortestDist != null && shortestDur.id != shortestDist.id) {
                Text(
                    text = stringResource(
                        R.string.wrapped_shortest_duration_extra,
                        getDurationString(shortestDur.journey.duration)
                    ),
                    style = AppTypography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun WrappedFastestTrip(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    val status = wrappedData.records?.fastest
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = status,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_fastest_trip),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        val text = if (status == null) {
            stringResource(R.string.unknown)
        } else {
            stringResource(R.string.wrapped_your_fastest_trip, getLocalDateString(status.journey.origin.departurePlanned))
        }

        Text(
            modifier = it,
            text = text,
            style = AppTypography.titleLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WrappedSlowestTrip(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    val status = wrappedData.records?.slowest
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = status,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_slowest_trip),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        val text = if (status == null) {
            stringResource(R.string.unknown)
        } else {
            stringResource(R.string.wrapped_your_slowest_trip, getLocalDateString(status.journey.origin.departurePlanned))
        }

        Text(
            modifier = it,
            text = text,
            style = AppTypography.titleLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WrappedMostUnpunctualTrip(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    val status = wrappedData.records?.mostDelayed
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = status,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_unpunctual_trip),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        val text = if (status == null) {
            stringResource(R.string.unknown)
        } else {
            stringResource(R.string.wrapped_your_unpunctual_trip, getLocalDateString(status.journey.origin.departurePlanned))
        }

        Text(
            modifier = it,
            text = text,
            style = AppTypography.titleLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WrappedPunctuality(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    val summary = wrappedData.overview ?: return
    val primaryColor = LocalColorScheme.current.primary
    val punctuality = wrappedData.punctualityPercent
    val delayMinutes = summary.totalArrivalDelayMinutes

    val locale = LocalLocale.current.platformLocale
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = null,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_punctuality_title),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        Column(
            modifier = it,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (punctuality != null) {
                val formattedPercent = String.format(locale, "%.1f", punctuality)
                Text(
                    text = "$formattedPercent %",
                    style = AppTypography.displaySmall,
                    fontFamily = BTModernStandard,
                    color = primaryColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.wrapped_punctuality_rate, formattedPercent),
                    style = AppTypography.titleMedium,
                    textAlign = TextAlign.Center
                )
                val reactionRes = when {
                    punctuality >= 90.0 -> R.string.wrapped_punctuality_great
                    punctuality >= 75.0 -> R.string.wrapped_punctuality_ok
                    else -> R.string.wrapped_punctuality_rough
                }
                Text(
                    text = stringResource(reactionRes),
                    style = AppTypography.titleLarge,
                    textAlign = TextAlign.Center
                )
            }

            Text(
                text = stringResource(
                    R.string.wrapped_punctuality_total_delay,
                    getDurationString(delayMinutes.coerceAtLeast(0))
                ),
                style = AppTypography.titleLarge,
                color = primaryColor,
                fontFamily = BTModernStandard,
                textAlign = TextAlign.Center
            )

            val ringbahnText = if (delayMinutes <= 0) {
                stringResource(R.string.wrapped_punctuality_ringbahn_zero)
            } else {
                val formattedRounds = String.format(locale, "%.1f", wrappedData.ringbahnRounds)
                stringResource(R.string.wrapped_punctuality_ringbahn, formattedRounds)
            }
            Text(
                text = ringbahnText,
                style = AppTypography.titleMedium,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun WrappedMostLikedTrip(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    val status = wrappedData.records?.mostLiked?.firstOrNull()
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = status,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_most_liked),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        val text = if (status == null) {
            stringResource(id = R.string.wrapped_no_likes)
        } else {
            stringResource(
                id = R.string.wrapped_your_most_liked_trip,
                status.likes ?: 0,
                getLocalDateString(status.journey.origin.departurePlanned)
            )
        }
        Text(
            modifier = it,
            text = text,
            style = AppTypography.titleLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WrappedEvents(
    graphicsLayer: GraphicsLayer,
    wrappedData: WrappedData,
    modifier: Modifier = Modifier
) {
    val primaryColor = LocalColorScheme.current.primary
    val totalEventDistanceMeters = wrappedData.events.sumOf { it.distanceMeters }

    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        status = null,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_events_title),
                style = AppTypography.headlineLarge
            )
        }
    ) {
        Column(
            modifier = it,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(
                    R.string.wrapped_events_summary,
                    wrappedData.events.size,
                    getFormattedDistance(totalEventDistanceMeters)
                ),
                style = AppTypography.titleLarge,
                textAlign = TextAlign.Center
            )

            wrappedData.events.take(5).forEachIndexed { index, eventStat ->
                val eventName = eventStat.event?.name ?: return@forEachIndexed
                val lineText = stringResource(
                    R.string.wrapped_event_entry,
                    index + 1,
                    eventName,
                    eventStat.count,
                    getFormattedDistance(eventStat.distanceMeters)
                )
                Text(
                    text = lineText,
                    style = if (index == 0) AppTypography.titleLarge else AppTypography.titleMedium,
                    color = if (index == 0) primaryColor else LocalColorScheme.current.onSurface,
                    fontFamily = getBTModern(eventName),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun WrappedThankYou(
    graphicsLayer: GraphicsLayer,
    modifier: Modifier = Modifier,
    year: Int = WRAPPED_YEAR
) {
    WrappedScaffold(
        graphicsLayer = graphicsLayer,
        modifier = modifier,
        header = {
            Text(
                modifier = it,
                text = stringResource(R.string.wrapped_thank_you),
                style = AppTypography.headlineLarge
            )
        },
        status = null,
        showTraewelldroid = false
    ) {
        Text(
            modifier = it,
            text = stringResource(R.string.wrapped_thank_you_description, year + 1),
            style = AppTypography.titleLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WrappedScaffold(
    graphicsLayer: GraphicsLayer,
    modifier: Modifier = Modifier,
    status: Status? = null,
    showTraewelldroid: Boolean = true,
    header: @Composable (Modifier) -> Unit = { },
    content: @Composable (Modifier) -> Unit = { },
) {
    val defaultModifier = Modifier.fillMaxWidth()
    val primaryColor = LocalColorScheme.current.primary

    Box(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 96.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    graphicsLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(graphicsLayer)
                }
                .background(LocalColorScheme.current.surface)
                .padding(16.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Headline
                header(defaultModifier)

                // Description
                content(defaultModifier)

                // Status
                if (status != null) {
                    SharePic(
                        status = status,
                        modifier = defaultModifier
                    )
                }

                if (status == null && showTraewelldroid) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_logo),
                            contentDescription = null,
                            tint = primaryColor
                        )
                        Text(
                            text = stringResource(id = R.string.app_name),
                            color = primaryColor,
                            style = AppTypography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
