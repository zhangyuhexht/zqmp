package com.zqmp.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

@Composable
fun PlaylistScreen(actions: ScreenNav, id: Long, useDirid: Boolean, title: String) {
  val repo = actions.repo
  val liked by repo.liked.collectAsState()
  val loader = rememberLoader(id, useDirid) { repo.playlistDetail(id, useDirid, it) }
  val tracks = loader.state.data
  val mids = liked.map { it.mid }.toSet()

  TrackListPage(
    title = title,
    tracks = tracks,
    error = loader.state.error,
    refreshing = loader.state.refreshing,
    onRefresh = loader.refresh,
    likedMids = mids,
    onPlay = { index -> tracks?.let { actions.play(it, index) } },
    onLike = actions::like,
    onBack = actions::back,
    subtitle = if (tracks != null) "${tracks.size} 首" else null,
    emptyText = "歌单为空",
    header = { PlayAllHeader(tracks?.size ?: 0) { tracks?.let { actions.play(it, 0) } } },
  )
}