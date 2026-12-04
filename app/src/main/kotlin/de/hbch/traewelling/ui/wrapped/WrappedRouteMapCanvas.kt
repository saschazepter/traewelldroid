package de.hbch.traewelling.ui.wrapped

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import de.hbch.traewelling.api.models.trip.ProductType
import de.hbch.traewelling.api.models.wrapped.RouteMapEntry
import de.hbch.traewelling.ui.composables.OPEN_RAILWAY_MAP_ATTRIBUTION_HTML
import de.hbch.traewelling.ui.composables.OpenRailwayMapLayer
import de.hbch.traewelling.ui.composables.openRailwayMapTileUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.layers.RasterLayer
import org.maplibre.compose.map.DefaultMapRuntime
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.sources.rememberRasterTileSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.tan

internal data class PreparedCategoryLayerData(
    val category: ProductType,
    val mainGeoJsonUri: String?,
    val approxGeoJsonUri: String?
)

internal data class PreparedRouteMapData(
    val boundingBox: BoundingBox?,
    val initialCameraPosition: CameraPosition,
    val availableCategories: List<ProductType>,
    val categoryLayers: List<PreparedCategoryLayerData>
)

internal val ROUTE_MAP_CATEGORY_ORDER: List<ProductType> = listOf(
    ProductType.NATIONAL_EXPRESS,
    ProductType.NATIONAL,
    ProductType.REGIONAL_EXPRESS,
    ProductType.REGIONAL,
    ProductType.SUBURBAN,
    ProductType.SUBWAY,
    ProductType.TRAM,
    ProductType.BUS,
    ProductType.FERRY,
    ProductType.PLANE,
    ProductType.TAXI,
    ProductType.FREIGHT_TRAIN,
    ProductType.UNKNOWN
)

fun hasRenderableRouteMap(entries: List<RouteMapEntry>): Boolean =
    entries.any { entry ->
        val encoded = entry.polyline
        !encoded.isNullOrBlank() && hasAtLeastTwoPolylinePoints(encoded, entry.polylinePrecision)
    }

private class MultiLineGeoJsonWriter(val file: File) : AutoCloseable {
    private val writer = BufferedWriter(
        OutputStreamWriter(FileOutputStream(file), StandardCharsets.UTF_8),
        16 * 1024
    )
    var hasLines = false
        private set

    init {
        writer.write("""{"type":"Feature","geometry":{"type":"MultiLineString","coordinates":[""")
    }

    fun writeLine(lngs: DoubleArray, lats: DoubleArray, count: Int) {
        if (count < 2) return
        if (hasLines) {
            writer.append(',')
        }
        hasLines = true
        writer.append('[')
        for (i in 0 until count) {
            if (i > 0) writer.append(',')
            writer.append('[')
            writer.writeCoord5(lngs[i])
            writer.append(',')
            writer.writeCoord5(lats[i])
            writer.append(']')
        }
        writer.append(']')
    }

    override fun close() {
        writer.write("""]},"properties":{}}""")
        writer.flush()
        writer.close()
    }
}

private fun BufferedWriter.writeCoord5(value: Double) {
    val scaled = (value * 100_000.0).roundToLong()
    if (scaled < 0L) {
        append('-')
    }
    val absScaled = abs(scaled)
    val intPart = absScaled / 100_000L
    val fracPart = absScaled % 100_000L
    write(intPart.toString())
    if (fracPart != 0L) {
        append('.')
        var f = fracPart
        var digits = 5
        while (digits > 1 && f % 10L == 0L) {
            f /= 10L
            digits--
        }
        val s = f.toString()
        repeat(digits - s.length) { append('0') }
        write(s)
    }
}

internal suspend fun prepareWrappedRouteMapFiles(
    cacheDir: File,
    entries: List<RouteMapEntry>
): PreparedRouteMapData = withContext(Dispatchers.IO) {
    val mapCacheDir = File(cacheDir, "wrapped_route_map")
    if (mapCacheDir.exists()) {
        mapCacheDir.listFiles()?.forEach { it.delete() }
    } else {
        mapCacheDir.mkdirs()
    }

    val batchPrefix = System.nanoTime().toString()
    val mainWriters = LinkedHashMap<ProductType, MultiLineGeoJsonWriter>()
    val approxWriters = LinkedHashMap<ProductType, MultiLineGeoJsonWriter>()
    val presentCategories = LinkedHashSet<ProductType>()

    var minLat = Double.POSITIVE_INFINITY
    var maxLat = Double.NEGATIVE_INFINITY
    var minLng = Double.POSITIVE_INFINITY
    var maxLng = Double.NEGATIVE_INFINITY

    val decoderBuffer = PolylineDecodeBuffer()
    val simplifyToleranceDeg = 0.00015 // ~15m precision

    try {
        for (entry in entries) {
            val encoded = entry.polyline
            if (encoded.isNullOrBlank()) continue
            val rawCount = decoderBuffer.decode(encoded, entry.polylinePrecision)
            if (rawCount < 2) continue

            for (i in 0 until rawCount) {
                val lat = decoderBuffer.lats[i]
                val lng = decoderBuffer.lngs[i]
                if (lat < minLat) minLat = lat
                if (lat > maxLat) maxLat = lat
                if (lng < minLng) minLng = lng
                if (lng > maxLng) maxLng = lng
            }

            val simplifiedCount = if (rawCount > 4) {
                simplifyDouglasPeucker(
                    lngs = decoderBuffer.lngs,
                    lats = decoderBuffer.lats,
                    count = rawCount,
                    tolerance = simplifyToleranceDeg,
                    outLngs = decoderBuffer.simplifiedLngs,
                    outLats = decoderBuffer.simplifiedLats
                )
            } else {
                System.arraycopy(decoderBuffer.lngs, 0, decoderBuffer.simplifiedLngs, 0, rawCount)
                System.arraycopy(decoderBuffer.lats, 0, decoderBuffer.simplifiedLats, 0, rawCount)
                rawCount
            }
            if (simplifiedCount < 2) continue

            val categories = entry.categories
                .orEmpty()
                .asSequence()
                .filter { it != ProductType.ALL }
                .distinct()
                .toList()
                .ifEmpty { listOf(ProductType.UNKNOWN) }

            val targetMap = if (entry.approximated) approxWriters else mainWriters
            val suffix = if (entry.approximated) "approx" else "main"

            for (cat in categories) {
                presentCategories.add(cat)
                val writer = targetMap.getOrPut(cat) {
                    MultiLineGeoJsonWriter(File(mapCacheDir, "${batchPrefix}_${cat.name}_$suffix.geojson"))
                }
                writer.writeLine(decoderBuffer.simplifiedLngs, decoderBuffer.simplifiedLats, simplifiedCount)
            }
        }
    } finally {
        mainWriters.values.forEach {
            try {
                it.close()
            } catch (_: Exception) {
            }
        }
        approxWriters.values.forEach {
            try {
                it.close()
            } catch (_: Exception) {
            }
        }
    }

    val sortedDisplayCategories = ROUTE_MAP_CATEGORY_ORDER.filter { it in presentCategories } +
        presentCategories.filterNot { it in ROUTE_MAP_CATEGORY_ORDER }

    // Render lowest priority first so higher-priority categories (e.g. ICE) draw on top
    val renderLayers = sortedDisplayCategories.asReversed().map { cat ->
        val mainFile = mainWriters[cat]?.takeIf { it.hasLines }?.file
        val approxFile = approxWriters[cat]?.takeIf { it.hasLines }?.file
        PreparedCategoryLayerData(
            category = cat,
            mainGeoJsonUri = mainFile?.toURI()?.toString(),
            approxGeoJsonUri = approxFile?.toURI()?.toString()
        )
    }

    val boundingBox = if (minLat.isFinite() && maxLat.isFinite() && minLng.isFinite() && maxLng.isFinite()) {
        val margin = 0.01
        var south = minLat
        var north = maxLat
        var west = minLng
        var east = maxLng
        if (north - south < margin) {
            val pad = (margin - (north - south)) / 2.0
            south -= pad
            north += pad
        }
        if (east - west < margin) {
            val pad = (margin - (east - west)) / 2.0
            west -= pad
            east += pad
        }
        BoundingBox(west = west, south = south, east = east, north = north)
    } else {
        null
    }

    val initialCameraPosition = if (boundingBox != null) {
        val centerLat = (boundingBox.south + boundingBox.north) / 2.0
        val centerLng = (boundingBox.west + boundingBox.east) / 2.0
        val deltaLat = (boundingBox.north - boundingBox.south).coerceAtLeast(0.01)
        val deltaLng = (boundingBox.east - boundingBox.west).coerceAtLeast(0.01)
        val zoom = (ln(360.0 / maxOf(deltaLat, deltaLng)) / ln(2.0) - 1.2).coerceIn(1.0, 18.0)
        CameraPosition(
            center = Position(longitude = centerLng, latitude = centerLat),
            zoom = zoom
        )
    } else {
        CameraPosition()
    }

    PreparedRouteMapData(
        boundingBox = boundingBox,
        initialCameraPosition = initialCameraPosition,
        availableCategories = sortedDisplayCategories,
        categoryLayers = renderLayers
    )
}

@Composable
@MaplibreComposable
internal fun WrappedRouteMapLayers(
    preparedData: PreparedRouteMapData,
    enabledCategories: Set<ProductType>,
    outlineColor: Color,
    onlyEnabledSources: Boolean = false
) {
    // 1) Draw all approximated dashed lines underneath real route polylines
    for (layer in preparedData.categoryLayers) {
        val approxUri = layer.approxGeoJsonUri ?: continue
        val isVisible = layer.category in enabledCategories
        if (onlyEnabledSources && !isVisible) continue

        val source = rememberGeoJsonSource(data = GeoJsonData.Uri(approxUri)) {
            maxZoom = 15
            tolerance = 0.5f
        }
        LineLayer(
            id = "wrapped-route-approx-${layer.category.name}",
            source = source,
            visible = isVisible,
            color = const(layer.category.routeMapColor),
            width = const(2.dp),
            opacity = const(0.75f),
            dasharray = const(listOf<Number>(3f, 3f)),
            cap = const(LineCap.Round),
            join = const(LineJoin.Round)
        )
    }

    // 2) Draw real route polylines (lowest-priority category at bottom, highest on top)
    for (layer in preparedData.categoryLayers) {
        val mainUri = layer.mainGeoJsonUri ?: continue
        val isVisible = layer.category in enabledCategories
        if (onlyEnabledSources && !isVisible) continue

        val source = rememberGeoJsonSource(data = GeoJsonData.Uri(mainUri)) {
            maxZoom = 15
            tolerance = 0.5f
        }
        LineLayer(
            id = "wrapped-route-outline-${layer.category.name}",
            source = source,
            visible = isVisible,
            color = const(outlineColor),
            width = const(5.5.dp),
            cap = const(LineCap.Round),
            join = const(LineJoin.Round)
        )
        LineLayer(
            id = "wrapped-route-main-${layer.category.name}",
            source = source,
            visible = isVisible,
            color = const(layer.category.routeMapColor),
            width = const(3.5.dp),
            cap = const(LineCap.Round),
            join = const(LineJoin.Round)
        )
    }
}

internal suspend fun captureWrappedMapSnapshot(
    baseStyleUri: String,
    ormLayer: OpenRailwayMapLayer,
    includeOrm: Boolean,
    preparedData: PreparedRouteMapData,
    enabledCategories: Set<ProductType>,
    outlineColor: Color,
    cameraPosition: CameraPosition,
    size: DpSize,
    density: Density,
    layoutDirection: LayoutDirection/**
 * Lightweight check that stops as soon as any entry decodes at least 2 valid coordinates.
 */
): ImageBitmap? {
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
            WrappedRouteMapLayers(
                preparedData = preparedData,
                enabledCategories = enabledCategories,
                outlineColor = outlineColor,
                onlyEnabledSources = true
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
        Log.w("WrappedRouteMap", "MapLibre snapshot with ORM=$includeOrm failed: ${firstError.message}")
        if (includeOrm) {
            attempt(withOrm = false)
        } else {
            throw firstError
        }
    }.onFailure { error ->
        Log.e("WrappedRouteMap", "MapLibre snapshot failed: ${error.message}")
    }.getOrNull()
}/**
 * Lightweight check that stops as soon as any entry decodes at least 2 valid coordinates.
 */

internal suspend fun renderFallbackRouteMapBitmap(
    entries: List<RouteMapEntry>,
    enabledCategories: Set<ProductType>,
    boundingBox: BoundingBox?,
    widthPx: Int,
    heightPx: Int,
    isDark: Boolean
): ImageBitmap = withContext(Dispatchers.Default) {
    val w = widthPx.coerceAtLeast(120)
    val h = heightPx.coerceAtLeast(120)
    val bitmap = createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(if (isDark) 0xFF1A1F26.toInt() else 0xFFE8EEF2.toInt())

    val bbox = boundingBox ?: return@withContext bitmap.asImageBitmap()
    val minX = (bbox.west + 180.0) / 360.0
    val maxX = (bbox.east + 180.0) / 360.0
    val maxLatRad = Math.toRadians(bbox.north.coerceIn(-85.0511, 85.0511))
    val minLatRad = Math.toRadians(bbox.south.coerceIn(-85.0511, 85.0511))
    val minY = (1.0 - ln(tan(maxLatRad) + 1.0 / cos(maxLatRad)) / PI) / 2.0
    val maxY = (1.0 - ln(tan(minLatRad) + 1.0 / cos(minLatRad)) / PI) / 2.0

    val spanX = (maxX - minX).coerceAtLeast(1e-5)
    val spanY = (maxY - minY).coerceAtLeast(1e-5)
    val scale = min(w / (spanX * 1.2), h / (spanY * 1.2))
    val centerX = (minX + maxX) / 2.0
    val centerY = (minY + maxY) / 2.0

    fun toScreenX(lng: Double) = (w / 2.0 + (((lng + 180.0) / 360.0) - centerX) * scale).toFloat()
    fun toScreenY(lat: Double): Float {
        val rad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
        val wy = (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0
        return (h / 2.0 + (wy - centerY) * scale).toFloat()
    }

    val strokeBase = (min(w, h) / 140f).coerceIn(3f, 8f)
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = strokeBase
    }
    val approxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = strokeBase * 0.7f
        pathEffect = DashPathEffect(floatArrayOf(strokeBase * 2.5f, strokeBase * 2.5f), 0f)
    }

    val decoderBuffer = PolylineDecodeBuffer()
    val path = Path()

    fun primaryCategoryFor(entry: RouteMapEntry): ProductType? {
        val visible = entry.categories
            .orEmpty()
            .filter { it != ProductType.ALL && it in enabledCategories }
            .ifEmpty {
                if (entry.categories.isNullOrEmpty() && ProductType.UNKNOWN in enabledCategories) {
                    listOf(ProductType.UNKNOWN)
                } else {
                    emptyList()
                }
            }
        if (visible.isEmpty()) return null
        return ROUTE_MAP_CATEGORY_ORDER.firstOrNull { it in visible } ?: visible.first()
    }

    for (passApprox in listOf(true, false)) {
        for (entry in entries) {
            if (entry.approximated != passApprox) continue
            val cat = primaryCategoryFor(entry) ?: continue
            val encoded = entry.polyline
            if (encoded.isNullOrBlank()) continue
            val count = decoderBuffer.decode(encoded, entry.polylinePrecision)
            if (count < 2) continue

            path.rewind()
            path.moveTo(toScreenX(decoderBuffer.lngs[0]), toScreenY(decoderBuffer.lats[0]))
            for (i in 1 until count) {
                path.lineTo(toScreenX(decoderBuffer.lngs[i]), toScreenY(decoderBuffer.lats[i]))
            }
            val colorInt = cat.routeMapColor.toArgb()
            if (passApprox) {
                approxPaint.color = (colorInt and 0x00FFFFFF) or (0xBF shl 24)
                canvas.drawPath(path, approxPaint)
            } else {
                linePaint.color = colorInt
                canvas.drawPath(path, linePaint)
            }
        }
    }

    bitmap.asImageBitmap()
}

private class PolylineDecodeBuffer(initialCapacity: Int = 1024) {
    var lngs = DoubleArray(initialCapacity)
        private set
    var lats = DoubleArray(initialCapacity)
        private set
    var simplifiedLngs = DoubleArray(initialCapacity)
        private set
    var simplifiedLats = DoubleArray(initialCapacity)
        private set

    private fun ensureCapacity(needed: Int) {
        if (needed <= lngs.size) return
        var newCap = lngs.size
        while (newCap < needed) newCap *= 2
        lngs = lngs.copyOf(newCap)
        lats = lats.copyOf(newCap)
        simplifiedLngs = DoubleArray(newCap)
        simplifiedLats = DoubleArray(newCap)
    }

    fun decode(encoded: String, precision: Int): Int {
        val factor = 10.0.pow(precision.coerceIn(1, 7))
        var index = 0
        var lat = 0
        var lng = 0
        var count = 0

        while (index < encoded.length) {
            var shift = 0
            var result = 0
            var b: Int
            do {
                if (index >= encoded.length) return count
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            lat += if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)

            shift = 0
            result = 0
            do {
                if (index >= encoded.length) return count
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            lng += if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)

            val latDeg = lat / factor
            val lngDeg = lng / factor
            if (latDeg.isFinite() && lngDeg.isFinite() && latDeg in -85.0511..85.0511 && lngDeg in -180.0..180.0) {
                ensureCapacity(count + 1)
                lngs[count] = lngDeg
                lats[count] = latDeg
                count++
            }
        }
        return count
    }
}

/**
 * Iterative Douglas-Peucker polyline simplification (stack-safe for very long routes).
 */
private fun simplifyDouglasPeucker(
    lngs: DoubleArray,
    lats: DoubleArray,
    count: Int,
    tolerance: Double,
    outLngs: DoubleArray,
    outLats: DoubleArray
): Int {
    if (count <= 2) {
        System.arraycopy(lngs, 0, outLngs, 0, count)
        System.arraycopy(lats, 0, outLats, 0, count)
        return count
    }

    val keep = BooleanArray(count)
    keep[0] = true
    keep[count - 1] = true

    val tolSq = tolerance * tolerance
    val startStack = IntArray(64)
    val endStack = IntArray(64)
    var stackSize = 0
    var sStack = startStack
    var eStack = endStack

    fun push(s: Int, e: Int) {
        if (stackSize >= sStack.size) {
            sStack = sStack.copyOf(sStack.size * 2)
            eStack = eStack.copyOf(eStack.size * 2)
        }
        sStack[stackSize] = s
        eStack[stackSize] = e
        stackSize++
    }

    push(0, count - 1)

    while (stackSize > 0) {
        stackSize--
        val first = sStack[stackSize]
        val last = eStack[stackSize]
        val ax = lngs[first]
        val ay = lats[first]
        val bx = lngs[last]
        val by = lats[last]
        val dx = bx - ax
        val dy = by - ay
        val segLenSq = dx * dx + dy * dy

        var maxDistSq = 0.0
        var maxIdx = -1

        for (i in (first + 1) until last) {
            val px = lngs[i]
            val py = lats[i]
            val distSq = if (segLenSq == 0.0) {
                val ex = px - ax
                val ey = py - ay
                ex * ex + ey * ey
            } else {
                val t = (((px - ax) * dx + (py - ay) * dy) / segLenSq).coerceIn(0.0, 1.0)
                val projX = ax + t * dx
                val projY = ay + t * dy
                val ex = px - projX
                val ey = py - projY
                ex * ex + ey * ey
            }
            if (distSq > maxDistSq) {
                maxDistSq = distSq
                maxIdx = i
            }
        }

        if (maxDistSq > tolSq && maxIdx != -1) {
            keep[maxIdx] = true
            if (maxIdx - first > 1) push(first, maxIdx)
            if (last - maxIdx > 1) push(maxIdx, last)
        }
    }

    var outCount = 0
    for (i in 0 until count) {
        if (keep[i]) {
            outLngs[outCount] = lngs[i]
            outLats[outCount] = lats[i]
            outCount++
        }
    }
    return outCount
}

private fun hasAtLeastTwoPolylinePoints(encoded: String, precision: Int): Boolean {
    val factor = 10.0.pow(precision.coerceIn(1, 7))
    var index = 0
    var lat = 0
    var lng = 0
    var validCount = 0

    while (index < encoded.length) {
        var shift = 0
        var result = 0
        var b: Int
        do {
            if (index >= encoded.length) return false
            b = encoded[index++].code - 63
            result = result or ((b and 0x1f) shl shift)
            shift += 5
        } while (b >= 0x20)
        lat += if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)

        shift = 0
        result = 0
        do {
            if (index >= encoded.length) return false
            b = encoded[index++].code - 63
            result = result or ((b and 0x1f) shl shift)
            shift += 5
        } while (b >= 0x20)
        lng += if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)

        val latDeg = lat / factor
        val lngDeg = lng / factor
        if (latDeg.isFinite() && lngDeg.isFinite() && latDeg in -85.0511..85.0511 && lngDeg in -180.0..180.0) {
            validCount++
            if (validCount >= 2) return true
        }
    }
    return false
}
