package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
  primary = BrandEmerald,
  onPrimary = Color.White,
  primaryContainer = BrandEmeraldContainer,
  onPrimaryContainer = BrandEmeraldDark,
  secondary = BrandSaffron,
  onSecondary = TextPrimary,
  secondaryContainer = BrandSaffronContainer,
  onSecondaryContainer = Color(0xFF5C3500),
  tertiary = BrandCrimson,
  onTertiary = Color.White,
  tertiaryContainer = BrandCrimsonContainer,
  onTertiaryContainer = Color(0xFF690005),
  background = SurfaceWarmCream,
  onBackground = TextPrimary,
  surface = SurfaceCardWhite,
  onSurface = TextPrimary,
  surfaceVariant = SurfaceMuted,
  onSurfaceVariant = TextSecondary,
  outline = OutlineSubtle,
  error = BrandCrimson,
  onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
  primary = Color(0xFF4ADEA7),
  onPrimary = Color(0xFF003824),
  primaryContainer = BrandEmeraldDark,
  onPrimaryContainer = BrandEmeraldLight,
  secondary = BrandSaffron,
  onSecondary = Color(0xFF3E2400),
  secondaryContainer = Color(0xFF5A3800),
  onSecondaryContainer = BrandSaffronContainer,
  tertiary = Color(0xFFFF8A80),
  onTertiary = Color(0xFF690005),
  background = DarkBackground,
  onBackground = DarkTextPrimary,
  surface = DarkSurface,
  onSurface = DarkTextPrimary,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkTextSecondary,
  outline = Color(0xFF2D473B),
)

val NagarPathauShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NagarPathauTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = NagarPathauTypography,
    shapes = NagarPathauShapes,
    content = content,
  )
}
