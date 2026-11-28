package com.zqmp.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.zqmp.player.data.LyricLineDto
import com.zqmp.player.playback.PlayerConnection
import com.zqmp.player.playback.PlayerUiState
import kotlinx.coroutines.launch

@Composable
fun PlayerScreen(actions: ScreenNav) {
  val player by PlayerConnection.state.collectAsState()
  val liked by actions.repo.liked.collectAsState()
  val quality by actions.repo.lastQuality.collectAsState()
  val track = player.current
  val likedMids = liked.map { it.mid }.toSet()
  val trackLiked = track != null && track.mid in likedMids
  val pagerState = rememberPagerState(pageCount = { 2 })
  val scope = rememberCoroutineScope()
  val lyricLoader = rememberLoader(track?.mid) { force ->
    if (track == null || track.mid.isEmpty()) emptyList()
    else actions.repo.lyrics(track.mid, force)
  }

  BackHandler(enabled = pagerState.currentPage == 1) {
    scope.launch { pagerState.animateScrollToPage(0) }
  }

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    Box(
      modifier = Modifier.fillMaxSize().background(
        Brush.verticalGradient(
          colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.background,
          ),
        ),
      ),
    ) {
      if (track == null) {
        MessageBox("播放歌曲后，这里会显示当前音乐", "返回", actions::back, title = "暂无播放内容")
        return@Box
      }

      BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight && maxWidth >= 600.dp

        Column(
          modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = if (landscape) 24.dp else 20.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CircleAction(
              icon = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = if (pagerState.currentPage == 1) "返回播放页" else "返回",
              onClick = {
                if (pagerState.currentPage == 1) scope.launch { pagerState.animateScrollToPage(0) }
                else actions.back()
              },
              containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
            )
            Column(
              modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                if (pagerState.currentPage == 0) "正在播放" else "歌词",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
              )
              Text(
                if (pagerState.currentPage == 0) "左滑查看歌词" else "右滑返回播放页",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 1.dp),
              )
            }
            CircleAction(
              icon = Icons.AutoMirrored.Rounded.QueueMusic,
              contentDescription = "播放队列",
              onClick = actions::queue,
              containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
            )
          }

          HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().weight(1f),
          ) { page ->
            if (page == 0) {
              PlayerArtworkPage(
                player = player,
                trackTitle = track.displayTitle,
                trackSinger = track.displaySinger,
                album = track.album.name,
                coverUrl = track.coverUrl,
                liked = trackLiked,
                quality = quality,
                landscape = landscape,
                onLike = { actions.like(track, !trackLiked) },
                onSimilar = { actions.similar(track) },
              )
            } else {
              LyricsPage(
                trackTitle = track.displayTitle,
                trackSinger = track.displaySinger,
                positionMs = player.positionMs,
                lines = lyricLoader.state.data.orEmpty(),
                loading = lyricLoader.state.data == null && lyricLoader.state.error.isEmpty(),
                error = lyricLoader.state.error,
                onRetry = lyricLoader.refresh,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun PlayerArtworkPage(
  player: PlayerUiState,
  trackTitle: String,
  trackSinger: String,
  album: String,
  coverUrl: String,
  liked: Boolean,
  quality: String,
  landscape: Boolean,
  onLike: () -> Unit,
  onSimilar: () -> Unit,
) {
  if (landscape) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
      val coverSize = minOf(maxHeight, (maxWidth - 24.dp) / 2)
      Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
      ) {
        Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
          PlayerCover(coverUrl, coverSize, Modifier)
        }
        AdaptivePlayerContent(
          coverUrl = null,
          landscape = true,
          modifier = Modifier.weight(1f),
          details = { modifier ->
            PlayerDetails(
              player = player,
              trackTitle = trackTitle,
              trackSinger = trackSinger,
              album = album,
              compact = true,
              modifier = modifier,
            )
          },
          controls = { modifier ->
            PlayerControls(
              player = player,
              liked = liked,
              quality = quality,
              onLike = onLike,
              onSimilar = onSimilar,
              compact = true,
              modifier = modifier,
            )
          },
        )
      }
    }
  } else {
    AdaptivePlayerContent(
      coverUrl = coverUrl,
      landscape = false,
      details = { modifier ->
        PlayerDetails(
          player = player,
          trackTitle = trackTitle,
          trackSinger = trackSinger,
          album = album,
          modifier = modifier,
        )
      },
      controls = { modifier ->
        PlayerControls(
          player = player,
          liked = liked,
          quality = quality,
          onLike = onLike,
          onSimilar = onSimilar,
          modifier = modifier,
        )
      },
    )
  }
}

private enum class PlayerContentPart { COVER, DETAILS, CONTROLS }

@Composable
private fun AdaptivePlayerContent(
  coverUrl: String?,
  landscape: Boolean,
  modifier: Modifier = Modifier,
  details: @Composable (Modifier) -> Unit,
  controls: @Composable (Modifier) -> Unit,
) {
  SubcomposeLayout(modifier.fillMaxSize()) { constraints ->
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    val lowerConstraints = Constraints(maxWidth = width, maxHeight = Constraints.Infinity)
    val detailsPlaceable = subcompose(PlayerContentPart.DETAILS) {
      details(Modifier.fillMaxWidth())
    }.single().measure(lowerConstraints)
    val controlsPlaceable = subcompose(PlayerContentPart.CONTROLS) {
      controls(Modifier.fillMaxWidth())
    }.single().measure(lowerConstraints)

    val detailsGap = if (landscape) 8.dp.roundToPx() else 16.dp.roundToPx()
    val lowerHeight = detailsPlaceable.height + detailsGap + controlsPlaceable.height

    if (landscape) {
      val scale = (height.toFloat() / lowerHeight).coerceAtMost(1f)
      val scaledDetailsHeight = detailsPlaceable.height * scale
      val scaledGap = detailsGap * scale
      val scaledHeight = lowerHeight * scale
      val top = ((height - scaledHeight) / 2f).roundToInt().coerceAtLeast(0)
      layout(width, height) {
        detailsPlaceable.placeWithLayer(
          x = ((width - detailsPlaceable.width * scale) / 2f).roundToInt(),
          y = top,
        ) {
          scaleX = scale
          scaleY = scale
          transformOrigin = TransformOrigin(0f, 0f)
        }
        controlsPlaceable.placeWithLayer(
          x = ((width - controlsPlaceable.width * scale) / 2f).roundToInt(),
          y = top + (scaledDetailsHeight + scaledGap).roundToInt(),
        ) {
          scaleX = scale
          scaleY = scale
          transformOrigin = TransformOrigin(0f, 0f)
        }
      }
    } else {
      val coverGap = 24.dp.roundToPx()
      val idealCover = minOf(width, 348.dp.roundToPx())
      val coverThreshold = 144.dp.roundToPx()
      val minimumScale = 0.78f
      val availableForLower = height - lowerHeight - coverGap
      var coverPx = if (availableForLower >= coverThreshold) {
        minOf(idealCover, availableForLower)
      } else {
        coverThreshold
      }
      var scale = ((height - coverPx - coverGap).toFloat() / lowerHeight).coerceAtMost(1f)
      if (scale < minimumScale) {
        coverPx = (height - lowerHeight * minimumScale - coverGap).roundToInt()
          .coerceIn(96.dp.roundToPx(), coverThreshold)
        scale = ((height - coverPx - coverGap).toFloat() / lowerHeight).coerceAtMost(1f)
      }
      val coverPlaceable = subcompose(PlayerContentPart.COVER) {
        PlayerCover(coverUrl.orEmpty(), coverPx.toDp(), Modifier)
      }.single().measure(Constraints.fixed(coverPx, coverPx))
      val scaledLowerHeight = lowerHeight * scale
      val totalHeight = coverPx + coverGap + scaledLowerHeight
      val top = ((height - totalHeight) / 2f).roundToInt().coerceAtLeast(0)
      layout(width, height) {
        coverPlaceable.place(x = (width - coverPx) / 2, y = top)
        detailsPlaceable.placeWithLayer(
          x = ((width - detailsPlaceable.width * scale) / 2f).roundToInt(),
          y = top + coverPx + coverGap,
        ) {
          scaleX = scale
          scaleY = scale
          transformOrigin = TransformOrigin(0f, 0f)
        }
        controlsPlaceable.placeWithLayer(
          x = ((width - controlsPlaceable.width * scale) / 2f).roundToInt(),
          y = top + coverPx + coverGap + ((detailsPlaceable.height + detailsGap) * scale).roundToInt(),
        ) {
          scaleX = scale
          scaleY = scale
          transformOrigin = TransformOrigin(0f, 0f)
        }
      }
    }
  }
}

@Composable
private fun LyricsPage(
  trackTitle: String,
  trackSinger: String,
  positionMs: Long,
  lines: List<LyricLineDto>,
  loading: Boolean,
  error: String,
  onRetry: () -> Unit,
) {
  val sortedLines = remember(lines) { lines.sortedBy { it.time } }
  val listState = rememberLazyListState()
  val activeIndex = activeLyricIndex(sortedLines, positionMs)

  LaunchedEffect(activeIndex, sortedLines.size) {
    if (activeIndex >= 0) listState.animateScrollToItem(activeIndex)
  }

  BoxWithConstraints(Modifier.fillMaxSize()) {
    val verticalPadding = (maxHeight * 0.34f).coerceAtLeast(80.dp).coerceAtMost(220.dp)
    val horizontalPadding = (maxWidth * 0.12f).coerceAtMost(72.dp)

    Box(
      modifier = Modifier.fillMaxSize().background(
        Brush.verticalGradient(
          colors = listOf(
            Color.Transparent,
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
            Color.Transparent,
          ),
        ),
      ),
    )

    when {
      loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          CircularProgressIndicator()
          Text("正在加载歌词", modifier = Modifier.padding(top = 16.dp))
        }
      }
      error.isNotEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        SectionHint(error, true, onRetry)
      }
      sortedLines.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(horizontal = 36.dp),
        ) {
          Icon(
            Icons.Rounded.MusicNote,
            contentDescription = null,
            modifier = Modifier.size(42.dp),
            tint = MaterialTheme.colorScheme.primary,
          )
          Text("暂无歌词", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
          Text(
            "这首歌暂时没有可用歌词",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
          )
        }
      }
      else -> LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = verticalPadding, horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        itemsIndexed(sortedLines, key = { index, line -> "$index-${line.time}-${line.txt}" }) { index, line ->
          LyricRow(
            line = line,
            active = index == activeIndex,
            onClick = { PlayerConnection.seekTo(line.time) },
          )
        }
      }
    }

    if (!loading && error.isEmpty() && sortedLines.isNotEmpty()) {
      Text(
        "点击歌词可跳转播放位置",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
      )
    }
  }
}

@Composable
private fun LyricRow(line: LyricLineDto, active: Boolean, onClick: () -> Unit) {
  val alpha by animateFloatAsState(if (active) 1f else 0.38f, tween(220), label = "lyricAlpha")
  val scale by animateFloatAsState(if (active) 1f else 0.93f, tween(220), label = "lyricScale")
  Text(
    line.txt,
    style = if (active) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
    textAlign = TextAlign.Center,
    modifier = Modifier
      .fillMaxWidth()
      .graphicsLayer { scaleX = scale; scaleY = scale }
      .alpha(alpha)
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 12.dp),
  )
}

internal fun activeLyricIndex(lines: List<LyricLineDto>, positionMs: Long): Int {
  var active = -1
  lines.forEachIndexed { index, line ->
    if (line.time <= positionMs) active = index else return active
  }
  return active
}

@Composable
private fun PlayerCover(url: String, size: Dp, modifier: Modifier) {
  val shape = RoundedCornerShape(34.dp)
  CoverFill(
    url = url,
    modifier = modifier.size(size).shadow(elevation = 20.dp, shape = shape, clip = false),
    shape = shape,
    contentScale = ContentScale.Fit,
  )
}

@Composable
private fun PlayerDetails(
  player: PlayerUiState,
  trackTitle: String,
  trackSinger: String,
  album: String,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  var scrubFraction by remember(trackTitle) { mutableStateOf<Float?>(null) }
  val duration = player.durationMs.coerceAtLeast(0L)
  val progress = scrubFraction ?: if (duration > 0) {
    (player.positionMs.toFloat() / duration).coerceIn(0f, 1f)
  } else 0f

  Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      trackTitle,
      style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.Center,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      trackSinger,
      style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(top = if (compact) 3.dp else 6.dp),
    )
    if (album.isNotEmpty()) {
      Text(
        album,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = if (compact) 1.dp else 3.dp),
      )
    }

    PlaybackProgressSlider(
      value = progress,
      onValueChange = { scrubFraction = it },
      onValueChangeFinished = {
        val fraction = scrubFraction ?: progress
        if (duration > 0) PlayerConnection.seekTo((fraction * duration).toLong())
        scrubFraction = null
      },
      enabled = duration > 0,
      activeColor = MaterialTheme.colorScheme.primary,
      trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f),
      modifier = Modifier.fillMaxWidth().padding(top = if (compact) 10.dp else 18.dp),
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(formatTime(if (scrubFraction != null) (progress * duration).toLong() else player.positionMs), style = MaterialTheme.typography.labelSmall)
      Text(formatTime(duration), style = MaterialTheme.typography.labelSmall)
    }
  }
}

@Composable
private fun PlayerControls(
  player: PlayerUiState,
  liked: Boolean,
  quality: String,
  onLike: () -> Unit,
  onSimilar: () -> Unit,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  val sideSize = if (compact) 52.dp else 64.dp
  val playSize = if (compact) 70.dp else 86.dp
  val secondarySize = if (compact) 40.dp else 46.dp
  Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(if (compact) 16.dp else 22.dp),
    ) {
      FilledTonalIconButton(
        onClick = { PlayerConnection.previous() },
        modifier = Modifier.size(sideSize),
        shape = CircleShape,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ),
      ) {
        Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", modifier = Modifier.size(if (compact) 25.dp else 29.dp))
      }
      FilledIconButton(
        onClick = { PlayerConnection.togglePlay() },
        modifier = Modifier.size(playSize),
        shape = RoundedCornerShape(if (compact) 24.dp else 29.dp),
        colors = IconButtonDefaults.filledIconButtonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
      ) {
        Icon(
          if (player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = if (player.isPlaying) "暂停" else "播放",
          modifier = Modifier.size(if (compact) 36.dp else 42.dp),
        )
      }
      FilledTonalIconButton(
        onClick = { PlayerConnection.next() },
        modifier = Modifier.size(sideSize),
        shape = CircleShape,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ),
      ) {
        Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", modifier = Modifier.size(if (compact) 25.dp else 29.dp))
      }
    }

    if (quality.isNotEmpty()) {
      AssistChip(
        onClick = { },
        label = { Text(qualityLabel(quality)) },
        modifier = Modifier.padding(top = if (compact) 7.dp else 14.dp),
        shape = MaterialTheme.shapes.small,
      )
    }

    Surface(
      modifier = Modifier.padding(top = if (compact) 7.dp else 14.dp),
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = { PlayerConnection.cycleRepeat() }, modifier = Modifier.size(secondarySize)) {
          RepeatIcon(player.repeat)
        }
        IconButton(onClick = onSimilar, modifier = Modifier.size(secondarySize)) {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = "相似歌曲")
        }
        IconButton(onClick = onLike, modifier = Modifier.size(secondarySize)) {
          Icon(
            if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (liked) "取消喜欢" else "加入喜欢",
            tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

private fun formatTime(ms: Long): String {
  val totalSeconds = (ms.coerceAtLeast(0L) / 1000).toInt()
  val minutes = totalSeconds / 60
  val seconds = totalSeconds % 60
  return "%d:%02d".format(minutes, seconds)
}
