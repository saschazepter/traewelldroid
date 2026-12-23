package de.hbch.traewelling.theme

import androidx.compose.ui.graphics.Color

val Traewelldroid = Color(0xFF3F51B5)
val TraewelldroidDark = Color(0xFF42A5F5)
val StarYellow = Color(0xFFFFC107)
val HeartRed = Color(0xFFFF0000)
var PolylineColor = Traewelldroid

const val MAJOR_DELAY_THRESHOLD_MINUTES = 5L

// Punctuality and delay colors
val OnTimeLight = Color(0xFF147A2E)
val OnTimeDark = Color(0xFF4ADE80)
val OnTimePillBgLight = Color(0xFF1B7F32)
val OnTimePillBgDark = Color(0xFF2E7D32)
val MinorDelayTimeLight = Color(0xFFC65100)
val MinorDelayTimeDark = Color(0xFFFFB74D)
val MinorDelayPillBg = Color(0xFFFFB300)
val MinorDelayPillFg = Color(0xFF1F1400)
val MajorDelayTimeDark = Color(0xFFFF6B6B)
val AlertRedLight = Color(0xFFB71C1C)
val AlertRedDark = Color(0xFFC62828)
val EarlyBlueLight = Color(0xFF1565C0)
val EarlyBlueDark = Color(0xFF64B5F6)
val EarlyBluePillDark = Color(0xFF1976D2)

// Cancelled stop and trip colors
val CancelledCardLight = Color(0xFFFFE4E6)
val CancelledCardDark = Color(0xFF3F1D20)
val CancelledTextLight = Color(0xFF5A2E31)
val CancelledTextDark = Color(0xFFEBC8CA)
val CancelledTimeLight = Color(0xFFB71C1C)
val CancelledTimeDark = Color(0xFFFFB4AB)
val CancelledPlatformBgLight = Color(0xFFE5CFD1)
val CancelledPlatformBgDark = Color(0xFF5E3135)
val CancelledPlatformFgLight = Color(0xFF4A1F23)
val CancelledPlatformFgDark = Color(0xFFFFCDD2)

// Platform badge colors
val PlatformBlueLight = Color(0xFF003B7E)
val PlatformBlueDark = Color(0xFF0D47A1)

// Semantic container colors (success / warning banners and chips)
val SuccessContainerLight = Color(0xFFD7F2DC)
val SuccessContainerDark = Color(0xFF163D22)
val OnSuccessContainerLight = Color(0xFF0A4A1C)
val OnSuccessContainerDark = Color(0xFF9DF0AE)
val WarningContainerLight = Color(0xFFFFECCC)
val WarningContainerDark = Color(0xFF46300A)
val OnWarningContainerLight = Color(0xFF5C3500)
val OnWarningContainerDark = Color(0xFFFFDC9C)

fun delayTimeColor(
    delayMinutes: Long,
    hasRealTime: Boolean,
    isDark: Boolean,
    fallbackColor: Color,
    showEarly: Boolean = false
): Color = when {
    delayMinutes > MAJOR_DELAY_THRESHOLD_MINUTES -> if (isDark) MajorDelayTimeDark else AlertRedLight
    delayMinutes > 0L -> if (isDark) MinorDelayTimeDark else MinorDelayTimeLight
    showEarly && delayMinutes < 0L -> if (isDark) EarlyBlueDark else EarlyBlueLight
    hasRealTime -> if (isDark) OnTimeDark else OnTimeLight
    else -> fallbackColor
}

data class DelayPillColors(
    val containerColor: Color,
    val contentColor: Color
)

fun delayPillColors(
    delayMinutes: Long,
    isDark: Boolean
): DelayPillColors = when {
    delayMinutes < 0L -> DelayPillColors(
        containerColor = if (isDark) EarlyBluePillDark else EarlyBlueLight,
        contentColor = Color.White
    )
    delayMinutes > MAJOR_DELAY_THRESHOLD_MINUTES -> DelayPillColors(
        containerColor = if (isDark) AlertRedDark else AlertRedLight,
        contentColor = Color.White
    )
    else -> DelayPillColors(
        containerColor = MinorDelayPillBg,
        contentColor = MinorDelayPillFg
    )
}
