package de.hbch.traewelling.ui.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import de.hbch.traewelling.shared.SettingsViewModel
import de.hbch.traewelling.theme.LineIconStyle
import de.hbch.traewelling.theme.LocalFont
import de.hbch.traewelling.util.colorFromHex

private val DefaultLineIconShape = RoundedCornerShape(6.dp)
private val DefaultLineIconPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
private val DefaultLineIconMinWidth = 48.dp
private val DefaultLineIconMaxWidth = 220.dp
private val WhitespaceRegex = Regex("\\s+")

private fun getContrastTextColor(background: Color): Color {
    return if (background.luminance() > 0.5f) Color.Black else Color.White
}

private fun parseOptionalHexColor(hex: String?): Color? {
    val trimmed = hex?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return colorFromHex(if (trimmed.startsWith("#")) trimmed else "#$trimmed")
}

private fun formatDisplayedLineName(lineName: String): String {
    return lineName
        .split(" (")
        .firstOrNull()
        .orEmpty()
        .replace(WhitespaceRegex, " ")
        .trim()
}

@Composable
fun LineIcon(
    lineName: String,
    journeyNumber: String?,
    modifier: Modifier = Modifier,
    lineColorString: String? = null,
    textColorString: String? = null,
    defaultTextStyle: TextStyle = LocalFont.current.bodyMedium,
    textStyle: TextStyle = LineIconStyle,
    pillPadding: PaddingValues = DefaultLineIconPadding,
    displayJourneyNumber: Boolean = true,
    maxWidth: Dp = DefaultLineIconMaxWidth
) {
    val context = LocalContext.current
    val settingsViewModel: SettingsViewModel = viewModel(
        viewModelStoreOwner = context as ViewModelStoreOwner
    )
    val displayJourneyNumberSetting by settingsViewModel.displayJourneyNumber.observeAsState(true)
    val displayedName = formatDisplayedLineName(lineName)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LineIconView(
            lineName = displayedName,
            lineColorString = lineColorString,
            textColorString = textColorString,
            defaultTextStyle = defaultTextStyle,
            textStyle = textStyle,
            pillPadding = pillPadding,
            maxWidth = maxWidth
        )
        if (displayJourneyNumber
            && displayJourneyNumberSetting
            && !journeyNumber.isNullOrEmpty()
            && journeyNumber.length <= 10
            && !displayedName.contains(journeyNumber)
        ) {
            Text(
                text = "($journeyNumber)",
                style = LocalFont.current.bodySmall,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun LineIconView(
    lineName: String,
    modifier: Modifier = Modifier,
    lineColorString: String? = null,
    textColorString: String? = null,
    defaultTextStyle: TextStyle = LocalFont.current.bodyMedium,
    textStyle: TextStyle = LineIconStyle,
    pillPadding: PaddingValues = DefaultLineIconPadding,
    maxWidth: Dp = DefaultLineIconMaxWidth
) {
    val displayedName = formatDisplayedLineName(lineName)
    val lineColor = parseOptionalHexColor(lineColorString)
    val textColor = parseOptionalHexColor(textColorString)

    if (lineColor != null) {
        Box(
            modifier = modifier
                .widthIn(min = DefaultLineIconMinWidth, max = maxWidth)
                .background(
                    color = lineColor,
                    shape = DefaultLineIconShape
                )
                .padding(pillPadding),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = displayedName,
                color = textColor ?: getContrastTextColor(lineColor),
                style = textStyle,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    } else {
        Text(
            text = displayedName,
            modifier = modifier.widthIn(max = maxWidth),
            style = defaultTextStyle,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
