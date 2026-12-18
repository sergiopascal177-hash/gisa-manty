package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AFreeDarkColorScheme =
  darkColorScheme(
    primary = SafetyOrange,
    onPrimary = CarbonBlack,
    primaryContainer = DeepOrangeContainer,
    onPrimaryContainer = WarmAmber,
    secondary = AmberPulse,
    onSecondary = CarbonBlack,
    secondaryContainer = GraphiteCard,
    onSecondaryContainer = PureSnow,
    tertiary = WarmAmber,
    onTertiary = CarbonBlack,
    background = CarbonBlack,
    onBackground = PureSnow,
    surface = ObsidianSurface,
    onSurface = PureSnow,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = MutedSteel,
    outline = SlateBorder,
    error = CrimsonStop,
    onError = PureSnow,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonStop,
  )

private val AFreeShapes =
  Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
  )

@Composable
fun AFreeAutoLikeLiteTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = AFreeDarkColorScheme,
    typography = AppTypography,
    shapes = AFreeShapes,
    content = content,
  )
}
