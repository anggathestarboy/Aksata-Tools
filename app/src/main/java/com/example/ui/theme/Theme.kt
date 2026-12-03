package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val AksataLightColorScheme = lightColorScheme(
    primary = AksataRed,
    onPrimary = AksataWhite,
    primaryContainer = AksataRoseContainer,
    onPrimaryContainer = AksataRedDeep,
    secondary = AksataRedDark,
    onSecondary = AksataWhite,
    secondaryContainer = AksataRoseSoft,
    onSecondaryContainer = AksataRedDark,
    tertiary = AksataInk,
    onTertiary = AksataWhite,
    background = AksataWhite,
    onBackground = AksataInk,
    surface = AksataWhite,
    onSurface = AksataInk,
    surfaceVariant = AksataSurfaceSubtle,
    onSurfaceVariant = AksataInkMuted,
    outline = AksataBorder,
    outlineVariant = AksataRedBorder,
    error = AksataRedDark,
    onError = AksataWhite,
    errorContainer = AksataRoseContainer,
    onErrorContainer = AksataRedDeep
)

val AksataShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun AksataToolsTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = true
            }
        }
    }

    MaterialTheme(
        colorScheme = AksataLightColorScheme,
        typography = Typography,
        shapes = AksataShapes,
        content = content
    )
}
