package com.zqmp.player.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.zqmp.player.R

@OptIn(ExperimentalTextApi::class)
private val ZqmpFontFamily = FontFamily(
  Font(
    R.font.gflex_variable,
    weight = FontWeight.Normal,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(FontWeight.Normal.weight),
      FontVariation.Setting("ROND", 100f),
    ),
  ),
  Font(
    R.font.gflex_variable,
    weight = FontWeight.Medium,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(FontWeight.Medium.weight),
      FontVariation.Setting("ROND", 100f),
    ),
  ),
  Font(
    R.font.gflex_variable,
    weight = FontWeight.SemiBold,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(FontWeight.SemiBold.weight),
      FontVariation.Setting("ROND", 100f),
    ),
  ),
  Font(
    R.font.gflex_variable,
    weight = FontWeight.Bold,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(FontWeight.Bold.weight),
      FontVariation.Setting("ROND", 100f),
    ),
  ),
)

private fun style(
  size: Int,
  lineHeight: Int,
  weight: FontWeight = FontWeight.Normal,
  letterSpacing: Double = 0.0,
) = TextStyle(
  fontFamily = ZqmpFontFamily,
  fontWeight = weight,
  fontSize = size.sp,
  lineHeight = lineHeight.sp,
  letterSpacing = letterSpacing.sp,
  platformStyle = PlatformTextStyle(includeFontPadding = false),
)

val ZqmpTypography = Typography(
  displayLarge = style(56, 60, FontWeight.Bold, -1.2),
  displayMedium = style(44, 50, FontWeight.Bold, -0.8),
  displaySmall = style(34, 40, FontWeight.SemiBold, -0.4),
  headlineLarge = style(32, 38, FontWeight.SemiBold, -0.3),
  headlineMedium = style(28, 34, FontWeight.SemiBold, -0.2),
  headlineSmall = style(24, 30, FontWeight.SemiBold),
  titleLarge = style(22, 28, FontWeight.SemiBold),
  titleMedium = style(17, 24, FontWeight.SemiBold),
  titleSmall = style(15, 20, FontWeight.Medium),
  bodyLarge = style(16, 24),
  bodyMedium = style(14, 20, letterSpacing = 0.1),
  bodySmall = style(12, 17, letterSpacing = 0.15),
  labelLarge = style(15, 20, FontWeight.Medium),
  labelMedium = style(13, 18, FontWeight.Medium, 0.2),
  labelSmall = style(11, 16, FontWeight.Medium, 0.3),
)
