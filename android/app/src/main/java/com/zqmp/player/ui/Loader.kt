package com.zqmp.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch

class Loaded<T> {
  var data by mutableStateOf<T?>(null)
  var error by mutableStateOf("")
  var refreshing by mutableStateOf(false)
}

class Loader<T>(val state: Loaded<T>, val refresh: () -> Unit)

@Composable
fun <T> rememberLoader(vararg keys: Any?, load: suspend (Boolean) -> T): Loader<T> {
  val scope = rememberCoroutineScope()
  val state = remember(*keys) { Loaded<T>() }
  val run: (Boolean) -> Unit = { force ->
    scope.launch {
      if (force) state.refreshing = true
      runCatching { load(force) }
        .onSuccess {
          state.data = it
          state.error = ""
        }
        .onFailure { state.error = it.message ?: "加载失败" }
      state.refreshing = false
    }
  }
  LaunchedEffect(*keys) { run(false) }
  return remember(state) { Loader(state) { run(true) } }
}