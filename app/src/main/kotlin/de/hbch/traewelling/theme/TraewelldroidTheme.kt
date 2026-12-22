package de.hbch.traewelling.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.viewmodel.compose.viewModel
import de.hbch.traewelling.shared.SettingsViewModel

val DarkColorScheme = darkColorScheme(
    primary = TraewelldroidDark,
    secondary = TraewelldroidDark,
    tertiary = TraewelldroidDark
)

val LightColorScheme = lightColorScheme(
    primary = Traewelldroid,
    secondary = Traewelldroid,
    tertiary = Traewelldroid
)

@Composable
fun MainTheme(
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkTheme = isSystemInDarkTheme()
    val isPreview = LocalInspectionMode.current
    val chosenFont: Typography = if (isPreview) {
        AppTypography
    } else {
        val settingsViewModel: SettingsViewModel = viewModel()
        val useSystemFont by settingsViewModel.useSystemFont.observeAsState(false)
        if (useSystemFont) DefaultTypography else AppTypography
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        // Set polyline color to default primary light color
        PolylineColor = dynamicLightColorScheme(context).primary
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = chosenFont
    ) {
        CompositionLocalProvider(
            LocalColorScheme provides colorScheme,
            content = {
                CompositionLocalProvider(
                    LocalFont provides chosenFont,
                    content = content
                )
            }
        )
    }
}

internal val LocalColorScheme = staticCompositionLocalOf { LightColorScheme }
internal val LocalFont = staticCompositionLocalOf { AppTypography }
