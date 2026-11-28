package com.zqmp.player.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class ThemeMode { SYSTEM, LIGHT, DARK }

private val BrandLight = lightColorScheme(
  primary = Color(0xFF006B5E),
  onPrimary = Color(0xFFFFFFFF),
  primaryContainer = Color(0xFF9CF3DF),
  onPrimaryContainer = Color(0xFF002019),
  secondary = Color(0xFF48685F),
  onSecondary = Color(0xFFFFFFFF),
  secondaryContainer = Color(0xFFCCE9E0),
  onSecondaryContainer = Color(0xFF06231C),
  tertiary = Color(0xFF3F6379),
  onTertiary = Color(0xFFFFFFFF),
  tertiaryContainer = Color(0xFFCBE7FF),
  onTertiaryContainer = Color(0xFF001E31),
  error = Color(0xFFBA1A1A),
  onError = Color(0xFFFFFFFF),
  errorContainer = Color(0xFFFFDAD6),
  onErrorContainer = Color(0xFF410002),
  background = Color(0xFFF6FAF7),
  onBackground = Color(0xFF171D1B),
  surface = Color(0xFFF6FAF7),
  onSurface = Color(0xFF171D1B),
  surfaceVariant = Color(0xFFDCE7E1),
  onSurfaceVariant = Color(0xFF3F4946),
  surfaceContainerLowest = Color(0xFFFFFFFF),
  surfaceContainerLow = Color(0xFFF0F5F2),
  surfaceContainer = Color(0xFFEAF1ED),
  surfaceContainerHigh = Color(0xFFE4ECE7),
  surfaceContainerHighest = Color(0xFFDEE7E1),
  outline = Color(0xFF6F7976),
  outlineVariant = Color(0xFFBEC9C4),
)

private val BrandDark = darkColorScheme(
  primary = Color(0xFF80E2CB),
  onPrimary = Color(0xFF00382E),
  primaryContainer = Color(0xFF005144),
  onPrimaryContainer = Color(0xFF9CF3DF),
  secondary = Color(0xFFB2D0C5),
  onSecondary = Color(0xFF1D352E),
  secondaryContainer = Color(0xFF344C44),
  onSecondaryContainer = Color(0xFFCCE9E0),
  tertiary = Color(0xFFACCFE8),
  onTertiary = Color(0xFF143449),
  tertiaryContainer = Color(0xFF2C4A60),
  onTertiaryContainer = Color(0xFFCBE7FF),
  error = Color(0xFFFFB4AB),
  onError = Color(0xFF690005),
  errorContainer = Color(0xFF93000A),
  onErrorContainer = Color(0xFFFFDAD6),
  background = Color(0xFF0C1411),
  onBackground = Color(0xFFDFE4E1),
  surface = Color(0xFF0C1411),
  onSurface = Color(0xFFDFE4E1),
  surfaceVariant = Color(0xFF3F4946),
  onSurfaceVariant = Color(0xFFBEC9C4),
  surfaceContainerLowest = Color(0xFF07100D),
  surfaceContainerLow = Color(0xFF111A16),
  surfaceContainer = Color(0xFF16221D),
  surfaceContainerHigh = Color(0xFF1D2C26),
  surfaceContainerHighest = Color(0xFF26372F),
  outline = Color(0xFF89938F),
  outlineVariant = Color(0xFF3F4946),
)

private val ZqmpShapes = Shapes(
  extraSmall = RoundedCornerShape(10.dp),
  small = RoundedCornerShape(14.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(28.dp),
  extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun ZqmpTheme(
  themeMode: ThemeMode,
  dynamicColor: Boolean,
  content: @Composable () -> Unit,
) {
  val dark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }
  val context = LocalContext.current
  val scheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= 31 ->
      if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    dark -> BrandDark
    else -> BrandLight
  }
  MaterialTheme(
    colorScheme = scheme,
    typography = ZqmpTypography,
    shapes = ZqmpShapes,
    motionScheme = MotionScheme.expressive(),
    content = content,
  )
}
