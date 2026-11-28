package com.zqmp.player.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zqmp.player.data.TrackDto
import com.zqmp.player.playback.PlayerConnection
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackListPage(
  title: String,
  tracks: List<TrackDto>?,
  error: String,
  refreshing: Boolean,
  onRefresh: () -> Unit,
  likedMids: Set<String>,
  onPlay: (Int) -> Unit,
  onLike: (TrackDto, Boolean) -> Unit,
  onBack: (() -> Unit)? = null,
  subtitle: String? = null,
  emptyText: String = "暂无内容",
  retryLabel: String = "重试",
  header: (@Composable () -> Unit)? = null,
) {
  val player by PlayerConnection.state.collectAsState()
  Column(Modifier.fillMaxSize()) {
    PageHeader(title = title, subtitle = subtitle, onBack = onBack)
    PullToRefreshBox(
      isRefreshing = refreshing,
      onRefresh = onRefresh,
      modifier = Modifier.fillMaxWidth().weight(1f),
    ) {
      when {
        tracks == null && error.isEmpty() -> LoadingBox()
        tracks == null -> MessageBox(error, retryLabel, onRefresh, title = if (retryLabel == "登录") "登录后查看" else null)
        tracks.isEmpty() -> MessageBox(emptyText, "刷新", onRefresh, title = title)
        else -> LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
        ) {
          if (header != null) item { header() }
          itemsIndexed(tracks, key = { _, track -> track.mid }) { index, track ->
            val current = player.tracks.getOrNull(player.index)?.mid == track.mid && player.hasQueue
            Surface(
              modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
              shape = MaterialTheme.shapes.medium,
              color = if (current) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
              TrackRow(
                track = track,
                liked = track.mid in likedMids,
                onPlay = { onPlay(index) },
                onLike = { onLike(track, track.mid !in likedMids) },
                highlighted = current,
              )
            }
          }
        }
      }
    }
  }
}
