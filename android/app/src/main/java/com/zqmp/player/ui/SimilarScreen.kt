package com.zqmp.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

@Composable
fun SimilarScreen(actions: ScreenNav, songId: Long, title: String) {
  val repo = actions.repo
  val liked by repo.liked.collectAsState()
  val loader = rememberLoader(songId) { repo.similar(songId) }
  val tracks = loader.state.data
  val mids = liked.map { it.mid }.toSet()

  TrackListPage(
    title = "相似歌曲",
    tracks = tracks,
    error = loader.state.error,
    refreshing = loader.state.refreshing,
    onRefresh = loader.refresh,
    likedMids = mids,
    onPlay = { index -> tracks?.let { actions.play(it, index) } },
    onLike = actions::like,
    onBack = actions::back,
    subtitle = title,
    emptyText = "没有找到相似歌曲",
    header = { PlayAllHeader(tracks?.size ?: 0) { tracks?.let { actions.play(it, 0) } } },
  )
}