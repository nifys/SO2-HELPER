package com.so2helper.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.so2helper.app.models.AppSettings

val So2Bg = Color(0xFF060608)
val So2Surface = Color(0xFF0E1016)
val So2Surface2 = Color(0xFF151823)
val So2Outline = Color(0xFF2A2E3A)
val So2TextHi = Color(0xFFF2F4F8)
val So2TextMid = Color(0xFFA8AEBF)
val So2TextLow = Color(0xFF6B7183)
val So2Ember = Color(0xFFFF6B35)
val So2Success = Color(0xFF3DFF8C)
val So2Warning = Color(0xFFFFC53D)
val So2Danger = Color(0xFFFF4D4D)
val So2Info = Color(0xFF4DC3FF)
val So2TeamT = Color(0xFFFFB020)
val So2TeamCT = Color(0xFF3D9BFF)
val So2Ink = Color(0xFF0A0A0C)

data class TeamColors(val t: Color, val ct: Color)
val LocalHighContrast = compositionLocalOf { false }
val LocalTeamColors = staticCompositionLocalOf { TeamColors(So2TeamT, So2TeamCT) }

@Composable
fun So2Theme(settings: AppSettings, content: @Composable () -> Unit) {
  val hc = settings.highContrast
  val accent = if (hc) Color(0xFFFFE600) else settings.accent.color
  val scheme = if (hc) {
    darkColorScheme(
      primary = accent, onPrimary = Color.Black,
      secondary = Color(0xFF00E5FF), onSecondary = Color.Black,
      tertiary = So2Info,
      background = Color.Black, onBackground = Color.White,
      surface = Color.Black, onSurface = Color.White,
      surfaceVariant = Color(0xFF0A0A0A), onSurfaceVariant = Color.White,
      outline = Color.White, outlineVariant = Color(0xFFBDBDBD),
      error = Color(0xFFFF6B6B), onError = Color.Black,
      primaryContainer = Color(0xFF2A2600), onPrimaryContainer = accent,
      secondaryContainer = Color(0xFF00272B), onSecondaryContainer = Color(0xFF00E5FF)
    )
  } else {
    darkColorScheme(
      primary = accent, onPrimary = So2Ink,
      secondary = So2Ember, onSecondary = So2Ink,
      tertiary = So2Info,
      background = So2Bg, onBackground = So2TextHi,
      surface = So2Surface, onSurface = So2TextHi,
      surfaceVariant = So2Surface2, onSurfaceVariant = So2TextMid,
      outline = So2Outline, outlineVariant = Color(0xFF20242F),
      error = So2Danger, onError = So2Ink,
      errorContainer = Color(0xFF3A0F14), onErrorContainer = Color(0xFFFFB4B4),
      primaryContainer = accent.copy(alpha = 0.16f), onPrimaryContainer = accent,
      secondaryContainer = So2Ember.copy(alpha = 0.16f), onSecondaryContainer = So2Ember
    )
  }
  val teams = if (hc) TeamColors(Color(0xFFFFD400), Color(0xFF00E5FF)) else TeamColors(So2TeamT, So2TeamCT)
  val shapes = Shapes(small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(22.dp))
  val density = LocalDensity.current
  CompositionLocalProvider(
    LocalDensity provides Density(density.density, density.fontScale * settings.fontScale),
    LocalHighContrast provides hc,
    LocalTeamColors provides teams
  ) {
    MaterialTheme(colorScheme = scheme, typography = Typography(), shapes = shapes, content = content)
  }
}
