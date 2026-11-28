package com.zqmp.player.ui

import androidx.compose.foundation.layout.height
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun PlaybackProgressSlider(
  value: Float,
  onValueChange: (Float) -> Unit,
  onValueChangeFinished: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  activeColor: Color,
  trackColor: Color,
) {
  Slider(
    value = value.coerceIn(0f, 1f),
    onValueChange = onValueChange,
    onValueChangeFinished = onValueChangeFinished,
    modifier = modifier.height(36.dp),
    enabled = enabled,
    colors = SliderDefaults.colors(
      activeTrackColor = activeColor,
      inactiveTrackColor = trackColor,
      thumbColor = activeColor,
    ),
  )
}
