package com.mcbug087.metingplayer.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = MetingRose,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9DE),
    onPrimaryContainer = Color(0xFF3F0013),
    secondary = MetingTeal,
    onSecondary = Color.White,
    background = MetingSurface,
    onBackground = MetingInk,
    surface = MetingSurface,
    onSurface = MetingInk,
    surfaceVariant = Color(0xFFF3DDE0),
    onSurfaceVariant = Color(0xFF524345),
)

private val DarkColors = darkColorScheme(
    primary = MetingRoseDark,
    onPrimary = Color(0xFF5E1126),
    primaryContainer = Color(0xFF7D293D),
    onPrimaryContainer = Color(0xFFFFD9DE),
    secondary = Color(0xFF4CDADE),
    onSecondary = Color(0xFF003739),
    background = MetingSurfaceDark,
    onBackground = Color(0xFFE7E1E3),
    surface = MetingSurfaceDark,
    onSurface = Color(0xFFE7E1E3),
    surfaceVariant = Color(0xFF524345),
    onSurfaceVariant = Color(0xFFD7C1C3),
)

val MetingShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MetingPlayerTheme(
    forceDark: Boolean,
    content: @Composable () -> Unit,
) {
    val darkTheme = forceDark || isSystemInDarkTheme()
    val context = LocalContext.current
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MetingTypography,
        shapes = MetingShapes,
        content = content,
    )
}

object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
}
