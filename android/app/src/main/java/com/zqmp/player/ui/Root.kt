package com.zqmp.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.zqmp.player.core.Prefs
import com.zqmp.player.data.AppState

@Composable
fun Root() {
  val context = LocalContext.current
  var ready by remember { mutableStateOf<Boolean?>(null) }
  var showLogin by remember { mutableStateOf(false) }
  val loginRequested by AppState.loginRequested.collectAsState()

  LaunchedEffect(Unit) {
    AppState.loggedIn.value = Prefs.loggedIn(context)
    AppState.sessionExpired.value = false
    ready = true
  }

  LaunchedEffect(loginRequested) {
    if (loginRequested) {
      showLogin = true
      AppState.loginRequested.value = false
    }
  }

  when {
    ready == null -> LoadingBox()
    else -> Box(Modifier.fillMaxSize()) {
      MainScreen()
      if (showLogin) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.surface,
        ) {
          LoginScreen(
            onLoggedIn = {
              AppState.sessionExpired.value = false
              AppState.loggedIn.value = true
              showLogin = false
            },
            onCancel = { showLogin = false },
          )
        }
      }
    }
  }
}