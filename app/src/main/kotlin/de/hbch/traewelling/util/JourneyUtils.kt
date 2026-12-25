package de.hbch.traewelling.util

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import java.time.ZonedDateTime
import kotlin.math.roundToInt

fun calculateAverageSpeedKmh(distanceMeters: Int, durationMinutes: Int): Int? {
    if (distanceMeters <= 0 || durationMinutes <= 0) return null
    return ((distanceMeters / 1000.0) / (durationMinutes / 60.0)).roundToInt()
}

fun calculateProgress(
    from: ZonedDateTime,
    to: ZonedDateTime,
    now: ZonedDateTime = ZonedDateTime.now(),
): Float {
    if (now >= to) return 1f
    if (now <= from) return 0f

    val fromMillis = from.toInstant().toEpochMilli()
    val toMillis = to.toInstant().toEpochMilli()
    val spanMillis = toMillis - fromMillis
    if (spanMillis <= 0L) return 1f

    val elapsedMillis = now.toInstant().toEpochMilli() - fromMillis
    return (elapsedMillis.toFloat() / spanMillis.toFloat()).coerceIn(0f, 1f)
}

@Composable
fun getFormattedDistance(distance: Int): String {
    val roundedDistance = if (distance < 1000) {
        Measure(distance, MeasureUnit.METER)
    } else {
        Measure(distance / 1000, MeasureUnit.KILOMETER)
    }

    return MeasureFormat
        .getInstance(LocalLocale.current.platformLocale, MeasureFormat.FormatWidth.SHORT)
        .formatMeasures(roundedDistance)
}
