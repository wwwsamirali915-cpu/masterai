package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MasterDarkColorScheme = darkColorScheme(
    primary = NeonPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2E1E5C),
    onPrimaryContainer = Color(0xFFE9D5FF),
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF172554),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = PlasmaCyan,
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF0E3A4A),
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = VoidBackground,
    onBackground = TextPrimary,
    surface = NebulaSurface,
    onSurface = TextPrimary,
    surfaceVariant = NebulaSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = CosmicBorder,
    error = RoseAlert,
    onError = Color.White
)

private val MasterShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MasterAiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MasterDarkColorScheme,
        typography = MasterTypography,
        shapes = MasterShapes,
        content = content
    )
}
