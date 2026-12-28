package de.hbch.traewelling.ui.statistics

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.jcloquell.androidsecurestorage.SecureStorage
import de.hbch.traewelling.R
import de.hbch.traewelling.api.models.polyline.FeatureCollection
import de.hbch.traewelling.api.models.statistics.DailyStatistics
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.shared.SharedValues
import de.hbch.traewelling.theme.DarkColorScheme
import de.hbch.traewelling.theme.LightColorScheme
import de.hbch.traewelling.theme.LocalFont
import de.hbch.traewelling.theme.PolylineColor
import de.hbch.traewelling.ui.composables.ContentDialog
import de.hbch.traewelling.ui.composables.OPEN_RAILWAY_MAP_ATTRIBUTION_HTML
import de.hbch.traewelling.ui.composables.OpenRailwayMapLayer
import de.hbch.traewelling.ui.composables.RoutePolylineLayer
import de.hbch.traewelling.ui.composables.SwitchWithIconAndText
import de.hbch.traewelling.ui.composables.openRailwayMapTileUrl
import de.hbch.traewelling.ui.composables.toBoundingBox
import de.hbch.traewelling.ui.composables.traewelldroidMapBaseStyleUri
import de.hbch.traewelling.util.getFormattedDistance
import de.hbch.traewelling.util.getLongLocalDateString
import de.hbch.traewelling.util.shareImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.layers.RasterLayer
import org.maplibre.compose.map.DefaultMapRuntime
import org.maplibre.compose.sources.rememberRasterTileSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.sin

internal data class LegendLineItem(
    val line: String,
    val color: Color
)

internal fun parseHexColorOrFallback(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    val normalized = if (hex.startsWith("#")) hex else "#$hex"
    return runCatching { Color(normalized.toColorInt()) }.getOrDefault(fallback)
}

internal fun buildLegendLineItems(
    statuses: List<Status>,
    fallbackColor: Color
): List<LegendLineItem> {
    val seen = mutableSetOf<String>()
    val result = mutableListOf<LegendLineItem>()
    for (status in statuses) {
        val line = status.journey.line.ifBlank { continue }
        val color = parseHexColorOrFallback(status.journey.lineColor, fallbackColor)
        val key = "$line-${color.toArgb()}"
        if (seen.add(key)) {
            result.add(LegendLineItem(line = line, color = color))
        }
    }
    return result
}

internal fun buildStyledDailyGeoJson(
    featureCollection: FeatureCollection?,
    statuses: List<Status>,
    fallbackColor: Color
): JsonElement? {
    if (featureCollection == null) return null
    val fallbackHex = String.format("#%06X", 0xFFFFFF and fallbackColor.toArgb())
    val gson = Gson()
    val jsonElement = gson.toJsonTree(featureCollection)
    if (jsonElement is JsonObject) {
        jsonElement.getAsJsonArray("features")?.forEach { feature ->
            if (feature is JsonObject) {
                var props = feature.getAsJsonObject("properties")
                if (props == null) {
                    props = JsonObject()
                    feature.add("properties", props)
                }
                val statusId = if (props.has("statusId") && !props["statusId"].isJsonNull) {
                    props["statusId"].asInt
                } else {
                    null
                }
                val status = statuses.firstOrNull { it.id == statusId }
                val statusLineColor = status?.journey?.lineColor
                val hex = statusLineColor?.let {
                    if (it.startsWith("#")) it else "#$it"
                } ?: fallbackHex
                props.addProperty("lineColor", hex)
            }
        }
    }
    return jsonElement
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DailyStatsMapExportDialog(
    statistics: DailyStatistics,
    orderedStatuses: List<Status>,
    date: LocalDate,
    coords: List<Position>,
    styledGeoJson: JsonElement?,
    initialOrmEnabled: Boolean,
    username: String?,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()
    val isSystemDark = isSystemInDarkTheme()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val languageTag = LocalLocale.current.platformLocale.language

    val selectedOrmLayer = remember {
        SecureStorage(context).getObject(SharedValues.SS_ORM_LAYER, OpenRailwayMapLayer::class.java)
            ?: OpenRailwayMapLayer.STANDARD
    }

    var includeOrm by remember { mutableStateOf(initialOrmEnabled) }
    var showLegend by remember { mutableStateOf(true) }
    var showUsername by remember { mutableStateOf(!username.isNullOrBlank()) }
    var useDarkTheme by remember { mutableStateOf(isSystemDark) }

    var mapSnapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var isRenderingMap by remember { mutableStateOf(true) }
    var mapError by remember { mutableStateOf(false) }

    val exportColorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDarkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val boundingBox = remember(coords) { coords.toBoundingBox(marginDegrees = 0.0) }
    val snapshotDpSize = remember { DpSize(width = 360.dp, height = 220.dp) }
    val snapshotCamera = remember(boundingBox, snapshotDpSize) {
        boundingBox?.toFittedCameraPosition(snapshotDpSize, paddingFraction = 0.16)
            ?: CameraPosition()
    }
    val baseStyleUri = remember(useDarkTheme, languageTag) {
        traewelldroidMapBaseStyleUri(isDark = useDarkTheme, languageTag = languageTag)
    }
    val outlineColor = if (useDarkTheme) Color.White else Color.Black
    val legendItems = remember(orderedStatuses) {
        buildLegendLineItems(orderedStatuses, PolylineColor)
    }

    LaunchedEffect(styledGeoJson, baseStyleUri, includeOrm, selectedOrmLayer, snapshotCamera, outlineColor) {
        isRenderingMap = true
        mapError = false
        val result = captureDailyStatsMapSnapshot(
            baseStyleUri = baseStyleUri,
            ormLayer = selectedOrmLayer,
            includeOrm = includeOrm,
            styledGeoJson = styledGeoJson,
            outlineColor = outlineColor,
            cameraPosition = snapshotCamera,
            size = snapshotDpSize,
            density = Density(density = (density.density * 1.5f).coerceIn(2f, 3f)),
            layoutDirection = layoutDirection
        )
        mapSnapshot = result
        mapError = result == null
        isRenderingMap = false
    }

    val shareTitle = stringResource(id = R.string.daily_overview)
    val dateLabel = remember(date) {
        getLongLocalDateString(date.atStartOfDay(ZoneId.systemDefault()))
    }
    val formattedDistance = getFormattedDistance(statistics.distance)
    val shareText = "$shareTitle · $dateLabel · $formattedDistance"

    ContentDialog(
        modifier = Modifier.padding(horizontal = 16.dp),
        onDismissRequest = onDismissRequest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.daily_stats_map_export_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismissRequest) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = stringResource(id = R.string.dismiss)
                    )
                }
            }

            // Export card preview & capture container (4:5 portrait)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    }
            ) {
                MaterialExpressiveTheme(
                    colorScheme = exportColorScheme,
                    motionScheme = MotionScheme.expressive(),
                    typography = LocalFont.current
                ) {
                    DailyStatsExportCard(
                        statistics = statistics,
                        orderedStatuses = orderedStatuses,
                        dateLabel = dateLabel,
                        username = if (showUsername) username else null,
                        legendItems = legendItems,
                        showLegend = showLegend,
                        mapSnapshot = mapSnapshot,
                        isRenderingMap = isRenderingMap,
                        mapError = mapError,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 5f)
                    )
                }
            }

            // Options
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SwitchWithIconAndText(
                    checked = includeOrm,
                    onCheckedChange = { includeOrm = it },
                    drawableId = R.drawable.ic_map,
                    stringId = R.string.daily_stats_export_orm
                )
                SwitchWithIconAndText(
                    checked = showLegend,
                    onCheckedChange = { showLegend = it },
                    drawableId = R.drawable.ic_route,
                    stringId = R.string.daily_stats_export_legend
                )
                if (!username.isNullOrBlank()) {
                    SwitchWithIconAndText(
                        checked = showUsername,
                        onCheckedChange = { showUsername = it },
                        drawableId = R.drawable.ic_person,
                        stringId = R.string.daily_stats_export_username
                    )
                }
                SwitchWithIconAndText(
                    checked = useDarkTheme,
                    onCheckedChange = { useDarkTheme = it },
                    drawableId = R.drawable.ic_settings,
                    stringId = R.string.daily_stats_export_dark
                )
            }

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    FilledTonalButton(
                        enabled = !isRenderingMap && mapSnapshot != null,
                        shapes = ButtonDefaults.shapes(),
                        onClick = {
                            coroutineScope.launch {
                                val bitmap = graphicsLayer.toImageBitmap()
                                val saved = saveImageToGallery(
                                    context = context,
                                    imageBitmap = bitmap,
                                    fileName = "traewelldroid_$date.png"
                                )
                                Toast.makeText(
                                    context,
                                    if (saved) R.string.daily_stats_export_saved else R.string.daily_stats_export_save_failed,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_image),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(text = stringResource(id = R.string.daily_stats_export_save))
                    }
                }
                Button(
                    enabled = !isRenderingMap && mapSnapshot != null,
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        coroutineScope.launch {
                            val bitmap = graphicsLayer.toImageBitmap()
                            context.shareImage(
                                shareText = shareText,
                                imageBitmap = bitmap
                            )
                        }
                    }
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_share),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(text = stringResource(id = R.string.title_share))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DailyStatsExportCard(
    statistics: DailyStatistics,
    orderedStatuses: List<Status>,
    dateLabel: String,
    username: String?,
    legendItems: List<LegendLineItem>,
    showLegend: Boolean,
    mapSnapshot: ImageBitmap?,
    isRenderingMap: Boolean,
    mapError: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_train),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(id = R.string.daily_overview),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!username.isNullOrBlank()) {
                    Text(
                        text = "@$username",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Statistik-Hero + 3 Bento KPI tiles
            DailySummaryBento(
                statistics = statistics,
                statuses = orderedStatuses,
                compactForExport = true
            )

            // Map snapshot
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        mapSnapshot != null -> {
                            Image(
                                bitmap = mapSnapshot,
                                contentDescription = stringResource(id = R.string.map_view),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        isRenderingMap -> {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ContainedLoadingIndicator()
                                Text(
                                    text = stringResource(id = R.string.daily_stats_export_rendering),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        mapError -> {
                            Text(
                                text = stringResource(id = R.string.daily_stats_export_error),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(16.dp)
                            )
                        }
                    }

                    if (showLegend && legendItems.isNotEmpty() && mapSnapshot != null) {
                        val visibleItems = legendItems.take(5)
                        val remaining = (legendItems.size - visibleItems.size).coerceAtLeast(0)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            FlowRow(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                visibleItems.forEach { item ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(item.color)
                                        )
                                        Text(
                                            text = item.line,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (remaining > 0) {
                                    Text(
                                        text = "+$remaining",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.daily_stats_map_attribution),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            // Footer
            val firstStation = orderedStatuses.firstOrNull()?.journey?.origin?.station?.name
            val lastStation = orderedStatuses.lastOrNull()?.journey?.destination?.station?.name
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (!firstStation.isNullOrBlank() && !lastStation.isNullOrBlank()) {
                        "$firstStation → $lastStation"
                    } else {
                        pluralStringResource(
                            id = R.plurals.daily_stats_routes,
                            count = orderedStatuses.size,
                            orderedStatuses.size
                        )
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_logo),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(id = R.string.app_name),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private suspend fun captureDailyStatsMapSnapshot(
    baseStyleUri: String,
    ormLayer: OpenRailwayMapLayer,
    includeOrm: Boolean,
    styledGeoJson: JsonElement?,
    outlineColor: Color,
    cameraPosition: CameraPosition,
    size: DpSize,
    density: Density,
    layoutDirection: LayoutDirection
): ImageBitmap? {
    if (styledGeoJson == null) return null

    suspend fun attempt(withOrm: Boolean): ImageBitmap {
        val snapshotter = DefaultMapRuntime.instance.createSnapshotter(
            baseStyle = BaseStyle.Uri(baseStyleUri)
        ) {
            if (withOrm) {
                val ormSource = rememberRasterTileSource(
                    tiles = listOf(openRailwayMapTileUrl(ormLayer)),
                    tileSize = 256
                ) {
                    attributionHtml = OPEN_RAILWAY_MAP_ATTRIBUTION_HTML
                }
                RasterLayer(
                    id = "orm-layer",
                    source = ormSource,
                    visible = true
                )
            }
            RoutePolylineLayer(
                geoJson = styledGeoJson,
                outlineColor = outlineColor,
                lineWidth = 3.5.dp,
                outlineWidth = 1.25.dp
            )
        }
        return try {
            snapshotter.capture(size = size) {
                this.cameraPosition = cameraPosition
                this.density = density
                this.layoutDirection = layoutDirection
            }
        } finally {
            snapshotter.close()
            try {
                snapshotter.awaitClosed()
            } catch (_: Exception) {
            }
        }
    }

    return runCatching {
        attempt(withOrm = includeOrm)
    }.recoverCatching { firstError ->
        Log.w("DailyStatsExport", "MapLibre snapshot with ORM=$includeOrm failed: ${firstError.message}")
        if (includeOrm) {
            attempt(withOrm = false)
        } else {
            throw firstError
        }
    }.onFailure { error ->
        Log.e("DailyStatsExport", "MapLibre snapshot failed: ${error.message}")
    }.getOrNull()
}

private fun BoundingBox.toFittedCameraPosition(
    size: DpSize,
    paddingFraction: Double = 0.16
): CameraPosition {
    val centerLat = (south + north) / 2.0
    val centerLng = (west + east) / 2.0

    fun latToMercatorY(lat: Double): Double {
        val clamped = lat.coerceIn(-85.05112878, 85.05112878)
        val sinLat = sin(clamped * PI / 180.0)
        return 0.5 - ln((1.0 + sinLat) / (1.0 - sinLat)) / (4.0 * PI)
    }

    val worldFractionX = ((east - west) / 360.0).coerceAtLeast(1e-5)
    val worldFractionY = (latToMercatorY(south) - latToMercatorY(north)).let { kotlin.math.abs(it) }.coerceAtLeast(1e-5)

    val usableScale = (1.0 - paddingFraction * 2.0).coerceIn(0.2, 0.95)
    val widthPx = size.width.value.toDouble() * usableScale
    val heightPx = size.height.value.toDouble() * usableScale

    val zoomX = ln(widthPx / (512.0 * worldFractionX)) / ln(2.0)
    val zoomY = ln(heightPx / (512.0 * worldFractionY)) / ln(2.0)
    val zoom = minOf(zoomX, zoomY).coerceIn(2.0, 15.5)

    return CameraPosition(
        center = Position(longitude = centerLng, latitude = centerLat),
        zoom = zoom
    )
}

private suspend fun saveImageToGallery(
    context: Context,
    imageBitmap: ImageBitmap,
    fileName: String
): Boolean = withContext(Dispatchers.IO) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext false
    runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Träwelldroid")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext false
        resolver.openOutputStream(uri)?.use { stream ->
            if (!imageBitmap.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 95, stream)) {
                resolver.delete(uri, null, null)
                return@withContext false
            }
        } ?: run {
            resolver.delete(uri, null, null)
            return@withContext false
        }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        true
    }.getOrDefault(false)
}
