package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val TruckDarkColorScheme = darkColorScheme(
    primary = SaffronPrimary,
    onPrimary = AsphaltDark,
    primaryContainer = DeepSaffron,
    onPrimaryContainer = TextPrimary,
    secondary = HighwayCyan,
    onSecondary = AsphaltDark,
    secondaryContainer = SteelCard,
    onSecondaryContainer = TextPrimary,
    tertiary = JungleEmerald,
    onTertiary = AsphaltDark,
    background = AsphaltDark,
    onBackground = TextPrimary,
    surface = CabSlate,
    onSurface = TextPrimary,
    surfaceVariant = SteelCard,
    onSurfaceVariant = TextSecondary,
    outline = SteelBorder,
    error = HazardCrimson,
    onError = TextPrimary
)

val TruckShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun DangerousTruckTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TruckDarkColorScheme,
        typography = Typography,
        shapes = TruckShapes,
        content = content
    )
}
