package com.zqmp.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.zqmp.player.data.AppState

@Composable
fun LikesScreen(actions: ScreenNav) {
  val repo = actions.repo
  val loggedIn by AppState.loggedIn.collectAsState()
  val liked by repo.liked.collectAsState()
  val loader = rememberLoader(loggedIn) { force ->
    if (loggedIn) repo.likedSongs(force) else emptyList()
  }
  val tracks = if (loader.state.data != null) liked else null
  val mids = liked.map { it.mid }.toSet()

  TrackListPage(
    title = "我喜欢",
    tracks = if (loggedIn) tracks else null,
    error = if (loggedIn) loader.state.error else "登录后可查看和同步你喜欢的歌曲",
    refreshing = loader.state.refreshing,
    onRefresh = { if (loggedIn) loader.refresh() else actions.login() },
    likedMids = mids,
    onPlay = { index -> tracks?.let { actions.play(it, index) } },
    onLike = actions::like,
    subtitle = if (loggedIn && tracks != null) "${tracks.size} 首" else null,
    retryLabel = if (loggedIn) "重试" else "登录",
    emptyText = "还没有喜欢的歌曲",
    header = {
      if (loggedIn) PlayAllHeader(tracks?.size ?: 0) { tracks?.let { actions.play(it, 0) } }
    },
  )
}