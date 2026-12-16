package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RcvbLightColorScheme = lightColorScheme(
  primary = NavyPrimary,
  onPrimary = Color.White,
  primaryContainer = NavyContainer,
  onPrimaryContainer = OnNavyContainer,
  secondary = GoldAccent,
  onSecondary = Color.White,
  secondaryContainer = GoldContainer,
  onSecondaryContainer = OnGoldContainer,
  tertiary = ApprovedBlueText,
  onTertiary = Color.White,
  background = SlateBackground,
  onBackground = TextPrimary,
  surface = CardWhite,
  onSurface = TextPrimary,
  surfaceVariant = Color(0xFFEAEFF6),
  onSurfaceVariant = TextSecondary,
  outline = SoftBorder,
  error = OverdueRedSolid,
  onError = Color.White,
  errorContainer = OverdueRedBg,
  onErrorContainer = OverdueRedText,
)

private val RcvbShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(18.dp),
)

@Composable
fun RcvbTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = RcvbLightColorScheme,
    typography = Typography,
    shapes = RcvbShapes,
    content = content,
  )
}
