package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val LightLedgerColorScheme = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = OnEmeraldPrimary,
  primaryContainer = EmeraldContainer,
  onPrimaryContainer = OnEmeraldContainer,
  secondary = GoldSecondary,
  onSecondary = OnGoldSecondary,
  secondaryContainer = GoldContainer,
  onSecondaryContainer = OnGoldContainer,
  tertiary = SlateTertiary,
  onTertiary = OnSlateTertiary,
  tertiaryContainer = SlateContainer,
  onTertiaryContainer = OnSlateTertiaryContainer,
  background = IvoryBackground,
  onBackground = InkOnBackground,
  surface = WarmSurface,
  onSurface = InkOnBackground,
  surfaceVariant = WarmSurfaceVariant,
  onSurfaceVariant = MutedOnSurfaceVariant,
  outline = WarmOutline,
  outlineVariant = WarmOutlineVariant,
  error = BakiRed,
  errorContainer = BakiRedContainer,
  onErrorContainer = OnBakiRedContainer,
)

private val DarkLedgerColorScheme = darkColorScheme(
  primary = DarkPrimary,
  onPrimary = OnDarkPrimary,
  primaryContainer = DarkPrimaryContainer,
  onPrimaryContainer = OnDarkPrimaryContainer,
  secondary = DarkSecondary,
  onSecondary = OnDarkSecondary,
  secondaryContainer = DarkSecondaryContainer,
  onSecondaryContainer = OnDarkSecondaryContainer,
  background = DarkBackground,
  onBackground = DarkOnBackground,
  surface = DarkSurface,
  onSurface = DarkOnBackground,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  outline = DarkOutline,
)

private val BakiKhataShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BakiKhataTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkLedgerColorScheme else LightLedgerColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = BakiKhataTypography,
    shapes = BakiKhataShapes,
    content = content,
  )
}
