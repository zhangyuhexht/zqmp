package com.zqmp.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.util.UnstableApi
import com.zqmp.player.core.Prefs
import com.zqmp.player.playback.PlayerConnection
import com.zqmp.player.ui.Root
import com.zqmp.player.ui.ThemeMode
import com.zqmp.player.ui.ZqmpTheme

@UnstableApi
class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
    PlayerConnection.connect(this)
    setContent {
      val context = LocalContext.current
      val themeMode by Prefs.themeMode(context).collectAsState(initial = "SYSTEM")
      val dynamicColor by Prefs.dynamicColor(context).collectAsState(initial = true)
      ZqmpTheme(
        themeMode = runCatching { ThemeMode.valueOf(themeMode) }.getOrDefault(ThemeMode.SYSTEM),
        dynamicColor = dynamicColor,
      ) {
        Root()
      }
    }
  }
}