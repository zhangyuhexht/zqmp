package com.zqmp.player.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zqmp.player.data.AppState
import com.zqmp.player.data.PlaylistDto
import com.zqmp.player.data.TrackDto
import com.zqmp.player.playback.QueuePolicy
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecommendScreen(actions: ScreenNav) {
  val repo = actions.repo
  val loggedIn by AppState.loggedIn.collectAsState()
  val liked by repo.liked.collectAsState()
  val mids = liked.map { it.mid }.toSet()
  var today by remember { mutableStateOf(QueuePolicy.dateKey(System.currentTimeMillis())) }
  LaunchedEffect(Unit) {
    while (true) {
      delay(60_000)
      val next = QueuePolicy.dateKey(System.currentTimeMillis())
      if (next != today) today = next
    }
  }
  val daily = rememberLoader(today, loggedIn) { force -> if (loggedIn) repo.daily(force) else emptyList() }
  val guess = rememberLoader(Unit, loggedIn) { force -> if (loggedIn) repo.guess(force) else emptyList() }
  val rec = rememberLoader(Unit, loggedIn) { force -> if (loggedIn) repo.recommendPlaylists(force) else emptyList() }
  val refreshing = daily.state.refreshing || guess.state.refreshing || rec.state.refreshing
  val heroTracks = (daily.state.data.orEmpty() + guess.state.data.orEmpty()).take(4)

  PullToRefreshBox(
    isRefreshing = refreshing,
    onRefresh = {
      daily.refresh()
      guess.refresh()
      rec.refresh()
    },
    modifier = Modifier.fillMaxSize(),
  ) {
      BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = when {
          maxWidth >= 840.dp -> 4
          maxWidth >= 600.dp -> 3
          else -> 2
        }
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
        ) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                "ZQMP",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
              )
              CircleAction(Icons.Rounded.Search, "搜索", actions::search)
              Spacer(Modifier.size(8.dp))
              CircleAction(Icons.Rounded.Settings, "设置", actions::settings)
            }
          }
          item {
            RecommendationHero(
              tracks = heroTracks,
              loggedIn = loggedIn,
              onPlay = { tracks -> if (tracks.isNotEmpty()) actions.play(tracks, 0) },
              onLogin = actions::login,
            )
          }
          item { SearchEntry(onClick = actions::search) }
          if (!loggedIn) {
            item { GuestFeatureCard(onLogin = actions::login) }
          } else {
            item {
              TrackSection(
                title = "每日 30 首",
                loader = daily,
                mids = mids,
                onPlayAll = { actions.play(it, 0) },
                onPlay = { list, index -> actions.play(list, index) },
                onLike = actions::like,
              )
            }
            item {
              TrackSection(
                title = "猜你喜欢",
                loader = guess,
                mids = mids,
                onPlayAll = { actions.play(it, 0) },
                onPlay = { list, index -> actions.play(list, index) },
                onLike = actions::like,
              )
            }
            item { SectionHeader("推荐歌单") }
            val playlists = rec.state.data
            if (playlists == null) {
              item { SectionHint(rec.state.error, rec.state.refreshing, rec.refresh) }
            } else if (playlists.isEmpty()) {
              item { SectionHint("暂无推荐歌单", false, rec.refresh) }
            } else {
              items(playlists.chunked(columns).size) { rowIndex ->
                val row = playlists.chunked(columns)[rowIndex]
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  row.forEach { playlist ->
                    PlaylistCard(
                      playlist = playlist,
                      onClick = { actions.playlist(playlist) },
                      modifier = Modifier.weight(1f),
                    )
                  }
                  repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                }
              }
            }
          }
        }
      }
    }
}

@Composable
private fun RecommendationHero(
  tracks: List<TrackDto>,
  loggedIn: Boolean,
  onPlay: (List<TrackDto>) -> Unit,
  onLogin: () -> Unit,
) {
  Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
    Row(verticalAlignment = Alignment.Bottom) {
      Column(Modifier.weight(1f)) {
        Text(
          if (loggedIn) "为你\n推荐" else "听见\n你的每一天",
          style = MaterialTheme.typography.displayLarge,
          lineHeight = MaterialTheme.typography.displayLarge.lineHeight,
        )
        Text(
          if (loggedIn) "今天的音乐，刚刚好" else "登录后，开启你的专属音乐空间",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 8.dp),
        )
      }
      FilledIconButton(
        onClick = { if (loggedIn) onPlay(tracks) else onLogin() },
        modifier = Modifier.size(72.dp).padding(start = 8.dp),
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
      ) {
        Icon(Icons.Rounded.PlayArrow, contentDescription = if (loggedIn) "播放推荐" else "登录", modifier = Modifier.size(34.dp))
      }
    }
    RecommendationCollage(
      tracks = tracks,
      loggedIn = loggedIn,
      onTrackClick = { index -> if (loggedIn && tracks.isNotEmpty()) onPlay(tracks) else onLogin() },
    )
    if (!loggedIn) {
      Button(
        onClick = onLogin,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        shape = MaterialTheme.shapes.medium,
      ) {
        Text("登录 QQ 音乐")
      }
    }
  }
}

@Composable
private fun RecommendationCollage(
  tracks: List<TrackDto>,
  loggedIn: Boolean,
  onTrackClick: (Int) -> Unit,
) {
  BoxWithConstraints(
    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(296.dp),
  ) {
    val centerSize = minOf(maxWidth * 0.53f, 218.dp)
    val sideSize = minOf(maxWidth * 0.27f, 116.dp)
    val tileCount = 4

    Box(
      modifier = Modifier
        .align(Alignment.Center)
        .offset(y = 4.dp)
        .size(centerSize)
        .graphicsLayer { rotationZ = -8f }
        .clip(RoundedCornerShape(48.dp))
        .clickable { onTrackClick(0) },
    ) {
      CollageArtwork(tracks.getOrNull(0), 0, Modifier.fillMaxSize())
    }
    Box(
      modifier = Modifier
        .align(Alignment.CenterStart)
        .offset(x = (-4).dp, y = 42.dp)
        .size(sideSize)
        .graphicsLayer { rotationZ = -13f }
        .clip(CircleShape)
        .clickable { onTrackClick(1) },
    ) {
      CollageArtwork(tracks.getOrNull(1), 1, Modifier.fillMaxSize())
    }
    Box(
      modifier = Modifier
        .align(Alignment.CenterEnd)
        .offset(x = 4.dp, y = (-26).dp)
        .size(sideSize)
        .graphicsLayer { rotationZ = 12f }
        .clip(RoundedCornerShape(36.dp))
        .clickable { onTrackClick(2) },
    ) {
      CollageArtwork(tracks.getOrNull(2), 2, Modifier.fillMaxSize())
    }
    Box(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .offset(x = (-18).dp, y = (-8).dp)
        .size(82.dp)
        .graphicsLayer { rotationZ = 7f }
        .clip(RoundedCornerShape(26.dp))
        .clickable { onTrackClick(3) },
    ) {
      CollageArtwork(tracks.getOrNull(3), 3, Modifier.fillMaxSize())
    }
    if (tracks.size < tileCount && !loggedIn) {
      Surface(
        modifier = Modifier.align(Alignment.BottomStart).offset(x = 4.dp, y = (-4).dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
          Text("登录后显示你的推荐", style = MaterialTheme.typography.labelMedium)
        }
      }
    }
  }
}

@Composable
private fun CollageArtwork(track: TrackDto?, seed: Int, modifier: Modifier) {
  if (track?.coverUrl.isNullOrEmpty()) {
    GeneratedArtwork(modifier, seed)
  } else {
    CoverFill(track.coverUrl, modifier, RoundedCornerShape(0.dp))
  }
}

@Composable
private fun SearchEntry(onClick: () -> Unit) {
  Surface(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
      Text("搜索歌曲、歌单", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun GuestFeatureCard(onLogin: () -> Unit) {
  Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
    Text("登录后，为你准备", style = MaterialTheme.typography.titleLarge)
    ContentCard(Modifier.fillMaxWidth().padding(top = 12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        FeatureItem(Icons.Rounded.CalendarMonth, "每日推荐", Modifier.weight(1f))
        FeatureItem(Icons.Rounded.AutoAwesome, "猜你喜欢", Modifier.weight(1f))
        FeatureItem(Icons.AutoMirrored.Rounded.QueueMusic, "我的歌单", Modifier.weight(1f))
      }
      TextButton(onClick = onLogin, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp)) {
        Text("登录解锁全部内容")
      }
    }
  }
}

@Composable
private fun FeatureItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier) {
  Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
      Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(46.dp).padding(12.dp))
    }
    Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 9.dp))
  }
}

@Composable
private fun TrackSection(
  title: String,
  loader: Loader<List<TrackDto>>,
  mids: Set<String>,
  onPlayAll: (List<TrackDto>) -> Unit,
  onPlay: (List<TrackDto>, Int) -> Unit,
  onLike: (TrackDto, Boolean) -> Unit,
) {
  val tracks = loader.state.data
  val playAll: (() -> Unit)? = if (tracks != null && tracks.isNotEmpty()) ({ onPlayAll(tracks) }) else null
  Column {
    SectionHeader(title, if (playAll != null) "播放全部" else null, playAll)
    ContentCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
      when {
        tracks == null -> SectionHint(loader.state.error, loader.state.refreshing, loader.refresh)
        tracks.isEmpty() -> SectionHint("暂无内容", false, loader.refresh)
        else -> tracks.take(6).forEachIndexed { index, track ->
          TrackRow(
            track = track,
            liked = track.mid in mids,
            onPlay = { onPlay(tracks, index) },
            onLike = { onLike(track, track.mid !in mids) },
          )
        }
      }
    }
  }
}

@Composable
fun SectionHint(error: String, refreshing: Boolean, onRetry: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (refreshing && error.isEmpty()) {
      CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
    }
    Text(
      error.ifEmpty { "加载中…" },
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(1f),
    )
    if (error.isNotEmpty()) {
      TextButton(onClick = onRetry) { Text("重试") }
    }
  }
}

@Composable
fun PlaylistCard(playlist: PlaylistDto, onClick: () -> Unit, modifier: Modifier = Modifier) {
  Column(modifier = modifier.clickable(onClick = onClick)) {
    CoverFill(playlist.cover, Modifier.fillMaxWidth().aspectRatio(1f), MaterialTheme.shapes.medium)
    Text(
      playlist.title,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.SemiBold,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(top = 8.dp, start = 2.dp, end = 2.dp),
    )
    Text(
      "${playlist.songnum} 首",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      modifier = Modifier.padding(start = 2.dp, top = 2.dp),
    )
  }
}
