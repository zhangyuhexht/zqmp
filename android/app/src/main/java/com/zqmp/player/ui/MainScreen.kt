package com.zqmp.player.ui

import android.Manifest
import android.net.Uri
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.zqmp.player.ZqmpApp
import com.zqmp.player.core.Prefs
import com.zqmp.player.data.PlaylistDto
import com.zqmp.player.data.AppState
import com.zqmp.player.data.Repo
import com.zqmp.player.data.TrackDto
import com.zqmp.player.playback.PlayerConnection
import com.zqmp.player.playback.PlayerUiState
import com.zqmp.player.playback.QueuePolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

object Routes {
  const val RECOMMEND = "recommend"
  const val LIKES = "likes"
  const val MINE = "mine"
  const val SETTINGS = "settings"
  const val SEARCH = "search"
  const val QUEUE = "queue"
  const val PLAYER = "player"
  const val PLAYLIST = "playlist/{id}/{dirid}/{title}"
  const val SIMILAR = "similar/{id}/{title}"

  fun playlist(p: PlaylistDto) = playlist(p.detailId, p.useDirid, p.title)
  fun playlist(id: Long, useDirid: Boolean, title: String) =
    "playlist/$id/${if (useDirid) 1 else 0}/${Uri.encode(title.ifEmpty { "歌单" })}"

  fun similar(track: TrackDto) = "similar/${track.id}/${Uri.encode(track.displayTitle.ifEmpty { "相似歌曲" })}"
}

object UiMessage {
  val text = MutableStateFlow<String?>(null)
  val pendingUnlike = MutableStateFlow<TrackDto?>(null)
}

class ScreenNav(
  private val nav: NavHostController,
  val repo: Repo,
  private val scope: CoroutineScope,
) {
  fun play(tracks: List<TrackDto>, index: Int = 0) {
    if (tracks.isEmpty()) return
    if (!AppState.loggedIn.value) {
      UiMessage.text.value = "游客模式无法播放，请先登录 QQ 音乐"
      return
    }
    PlayerConnection.playTracks(tracks, index)
  }

  fun login() {
    AppState.loginRequested.value = true
  }

  fun playlist(p: PlaylistDto) = nav.navigate(Routes.playlist(p))
  fun settings() = nav.switchTab(Routes.SETTINGS)
  fun similar(track: TrackDto) = nav.navigate(Routes.similar(track))
  fun queue() = nav.navigate(Routes.QUEUE) { launchSingleTop = true }
  fun player() = nav.navigate(Routes.PLAYER) { launchSingleTop = true }
  fun search() = nav.navigate(Routes.SEARCH) { launchSingleTop = true }
  fun back() {
    nav.popBackStack()
  }

  fun like(track: TrackDto, target: Boolean) {
    if (!AppState.loggedIn.value) {
      UiMessage.text.value = "游客模式无法收藏，请先登录 QQ 音乐"
      return
    }
    if (!target) {
      UiMessage.pendingUnlike.value = track
      return
    }
    updateLike(track, target)
  }

  fun confirmUnlike(track: TrackDto) {
    UiMessage.pendingUnlike.value = null
    updateLike(track, false)
  }

  private fun updateLike(track: TrackDto, target: Boolean) {
    scope.launch {
      runCatching { repo.toggleLike(track, target) }
        .onFailure { UiMessage.text.value = it.message ?: "收藏失败" }
    }
  }
}

@Composable
fun rememberRepo(): Repo {
  val context = LocalContext.current
  return remember { (context.applicationContext as ZqmpApp).repo }
}

@Composable
fun MainScreen() {
  val context = LocalContext.current
  val repo = rememberRepo()
  val nav = rememberNavController()
  val scope = rememberCoroutineScope()
  val actions = remember(nav, repo) { ScreenNav(nav, repo, scope) }
  val player by PlayerConnection.state.collectAsState()
  val loggedIn by AppState.loggedIn.collectAsState()
  val liked by repo.liked.collectAsState()
  val pendingUnlike by UiMessage.pendingUnlike.collectAsState()
  val snackbar = remember { SnackbarHostState() }
  val backStack by nav.currentBackStackEntryAsState()
  val route = backStack?.destination?.route
  val fullscreen = route == Routes.PLAYER
  ImmersivePlayerMode(fullscreen)

  val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { }
  LaunchedEffect(player.isPlaying) {
    if (player.isPlaying && Build.VERSION.SDK_INT >= 33 && !Prefs.notificationAsked(context)) {
      Prefs.setNotificationAsked(context)
      permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  LaunchedEffect(Unit) {
    UiMessage.text.collect { message ->
      if (message != null) {
        snackbar.showSnackbar(message)
        UiMessage.text.value = null
      }
    }
  }

  LaunchedEffect(player.error) {
    val error = player.error ?: return@LaunchedEffect
    snackbar.showSnackbar("播放失败：$error")
    PlayerConnection.clearError()
  }

  LaunchedEffect(loggedIn) {
    if (loggedIn) runCatching { repo.likedSongs(false) }
  }

  val current = player.current
  val currentLiked = current != null && liked.any { it.mid == current.mid }

  pendingUnlike?.let { track ->
    AlertDialog(
      onDismissRequest = { UiMessage.pendingUnlike.value = null },
      title = { Text("取消喜欢？") },
      text = { Text("确定不再喜欢《${track.displayTitle}》吗？取消后会同步到你的 QQ 音乐账号。") },
      confirmButton = {
        TextButton(onClick = { actions.confirmUnlike(track) }) { Text("取消喜欢") }
      },
      dismissButton = {
        TextButton(onClick = { UiMessage.pendingUnlike.value = null }) { Text("保留") }
      },
    )
  }

  BoxWithConstraints(Modifier.fillMaxSize()) {
    val expanded = maxWidth >= 840.dp
    val medium = maxWidth >= 600.dp
    Scaffold(
      snackbarHost = { SnackbarHost(snackbar) },
      contentWindowInsets = if (fullscreen) WindowInsets(0) else ScaffoldDefaults.contentWindowInsets,
      bottomBar = {
        if (!fullscreen) {
          Column {
            if (player.hasQueue) {
              if (medium) {
                NowPlayingBar(
                  player = player,
                  liked = currentLiked,
                  showTransport = !expanded,
                  onOpenPlayer = actions::player,
                  onQueue = actions::queue,
                  onLike = { current?.let { actions.like(it, !currentLiked) } },
                  onSimilar = { current?.let(actions::similar) },
                )
              } else {
                PlayerStrip(
                  player = player,
                  onOpenPlayer = actions::player,
                )
              }
            }
            Surface(
              shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
              color = MaterialTheme.colorScheme.surfaceContainer,
              shadowElevation = 10.dp,
            ) {
              NavigationBar(
                containerColor = Color.Transparent,
                tonalElevation = 0.dp,
              ) {
                NavigationBarItem(
                  selected = route == Routes.RECOMMEND,
                  onClick = { nav.switchTab(Routes.RECOMMEND) },
                  icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                  label = { Text("推荐") },
                )
                NavigationBarItem(
                  selected = route == Routes.LIKES,
                  onClick = { nav.switchTab(Routes.LIKES) },
                  icon = { Icon(Icons.Rounded.Favorite, contentDescription = null) },
                  label = { Text("喜欢") },
                )
                NavigationBarItem(
                  selected = route == Routes.MINE,
                  onClick = { nav.switchTab(Routes.MINE) },
                  icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                  label = { Text("我的") },
                )
                NavigationBarItem(
                  selected = route == Routes.SETTINGS,
                  onClick = { nav.switchTab(Routes.SETTINGS) },
                  icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                  label = { Text("设置") },
                )
              }
            }
          }
        }
      },
    ) { padding ->
      Row(Modifier.fillMaxSize().padding(padding)) {
        if (expanded && !fullscreen) {
          LeftInfoColumn(
            player = player,
            liked = currentLiked,
            quality = repo.lastQuality.collectAsState().value,
            onOpenPlayer = actions::player,
            onLike = { current?.let { actions.like(it, !currentLiked) } },
            modifier = Modifier.weight(0.32f),
          )
        }
        NavHost(
          navController = nav,
          startDestination = Routes.RECOMMEND,
          modifier = Modifier.weight(if (expanded && !fullscreen) 0.68f else 1f),
        ) {
          composable(Routes.RECOMMEND) { RecommendScreen(actions) }
          composable(Routes.LIKES) { LikesScreen(actions) }
          composable(Routes.MINE) { MineScreen(actions) }
          composable(Routes.SETTINGS) { SettingsScreen(actions) }
          composable(Routes.SEARCH) { SearchScreen(actions) }
          composable(Routes.QUEUE) { QueueScreen(actions) }
          composable(Routes.PLAYER) { PlayerScreen(actions) }
          composable(
            Routes.PLAYLIST,
            arguments = listOf(
              navArgument("id") { type = NavType.LongType },
              navArgument("dirid") { type = NavType.IntType },
              navArgument("title") { type = NavType.StringType },
            ),
          ) { entry ->
            PlaylistScreen(
              actions = actions,
              id = entry.arguments?.getLong("id") ?: 0L,
              useDirid = (entry.arguments?.getInt("dirid") ?: 0) == 1,
              title = entry.arguments?.getString("title") ?: "歌单",
            )
          }
          composable(
            Routes.SIMILAR,
            arguments = listOf(
              navArgument("id") { type = NavType.LongType },
              navArgument("title") { type = NavType.StringType },
            ),
          ) { entry ->
            SimilarScreen(
              actions = actions,
              songId = entry.arguments?.getLong("id") ?: 0L,
              title = entry.arguments?.getString("title") ?: "相似歌曲",
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ImmersivePlayerMode(enabled: Boolean) {
  val activity = LocalActivity.current
  DisposableEffect(enabled, activity) {
    val window = activity?.window
    val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
    val previousCutoutMode = if (window != null && Build.VERSION.SDK_INT >= 28) {
      window.attributes.layoutInDisplayCutoutMode
    } else null
    val previousBehavior = controller?.systemBarsBehavior
    if (enabled && window != null && controller != null) {
      if (Build.VERSION.SDK_INT >= 28) {
        window.attributes = window.attributes.apply {
          layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
      }
      controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      controller.hide(WindowInsetsCompat.Type.systemBars())
    }
    onDispose {
      controller?.show(WindowInsetsCompat.Type.systemBars())
      if (previousBehavior != null) controller.systemBarsBehavior = previousBehavior
      if (window != null && previousCutoutMode != null) {
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = previousCutoutMode }
      }
    }
  }
}

private fun NavHostController.switchTab(route: String) {
  navigate(route) {
    popUpTo(graph.startDestinationId) { saveState = true }
    launchSingleTop = true
    restoreState = true
  }
}

@Composable
fun RepeatIcon(repeat: Int) {
  Icon(
    when (repeat) {
      QueuePolicy.REPEAT_ONE -> Icons.Rounded.RepeatOne
      QueuePolicy.REPEAT_SHUFFLE -> Icons.Rounded.Shuffle
      else -> Icons.Rounded.Repeat
    },
    contentDescription = QueuePolicy.repeatLabel(repeat),
    tint = if (repeat == QueuePolicy.REPEAT_ALL) MaterialTheme.colorScheme.onSurfaceVariant
    else MaterialTheme.colorScheme.primary,
  )
}

@Composable
private fun TransportButtons(player: PlayerUiState, compact: Boolean) {
  val size = if (compact) 40.dp else 48.dp
  IconButton(onClick = { PlayerConnection.previous() }, modifier = Modifier.size(size)) {
    Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首")
  }
  FilledIconButton(onClick = { PlayerConnection.togglePlay() }, modifier = Modifier.size(size)) {
    Icon(
      if (player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
      contentDescription = if (player.isPlaying) "暂停" else "播放",
    )
  }
  IconButton(onClick = { PlayerConnection.next() }, modifier = Modifier.size(size)) {
    Icon(Icons.Rounded.SkipNext, contentDescription = "下一首")
  }
  IconButton(onClick = { PlayerConnection.cycleRepeat() }, modifier = Modifier.size(size)) {
    RepeatIcon(player.repeat)
  }
}

@Composable
private fun CompactIconButton(
  size: Dp,
  onClick: () -> Unit,
  content: @Composable () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(size)
      .clip(CircleShape)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}

@Composable
private fun MiniPlayButton(player: PlayerUiState, compact: Boolean) {
  val playSize = if (compact) 36.dp else 40.dp
  FilledIconButton(
    onClick = { PlayerConnection.togglePlay() },
    modifier = Modifier.size(playSize),
    shape = CircleShape,
    colors = IconButtonDefaults.filledIconButtonColors(
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
    ),
  ) {
    Icon(
      if (player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
      contentDescription = if (player.isPlaying) "暂停" else "播放",
      modifier = Modifier.size(if (compact) 20.dp else 22.dp),
    )
  }
}

@Composable
private fun MiniTransportButtons(player: PlayerUiState, compact: Boolean = false) {
  val sideSize = if (compact) 30.dp else 34.dp
  Row(verticalAlignment = Alignment.CenterVertically) {
    if (compact) {
      CompactIconButton(sideSize, PlayerConnection::previous) {
        Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", modifier = Modifier.size(17.dp))
      }
    } else {
      IconButton(onClick = { PlayerConnection.previous() }, modifier = Modifier.size(sideSize)) {
        Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", modifier = Modifier.size(19.dp))
      }
    }
    MiniPlayButton(player, compact)
    if (compact) {
      CompactIconButton(sideSize, PlayerConnection::next) {
        Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", modifier = Modifier.size(17.dp))
      }
    } else {
      IconButton(onClick = { PlayerConnection.next() }, modifier = Modifier.size(sideSize)) {
        Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", modifier = Modifier.size(19.dp))
      }
    }
    if (!compact) {
      IconButton(onClick = { PlayerConnection.cycleRepeat() }, modifier = Modifier.size(30.dp)) {
        RepeatIcon(player.repeat)
      }
    }
  }
}

@Composable
private fun PlayerStrip(player: PlayerUiState, onOpenPlayer: () -> Unit) {
  val track = player.current ?: return
  val fraction = if (player.durationMs > 0) {
    (player.positionMs.toFloat() / player.durationMs).coerceIn(0f, 1f)
  } else 0f
  Surface(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.primaryContainer,
    shadowElevation = 8.dp,
  ) {
    Column {
      LinearProgressIndicator(
        progress = { fraction },
        modifier = Modifier.fillMaxWidth().height(2.dp),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f),
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f).clickable(onClick = onOpenPlayer),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
          Cover(track.coverUrl, 42.dp, shape = CircleShape)
          Column(Modifier.weight(1f)) {
            Text(
              track.displayTitle,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              track.displaySinger,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        MiniTransportButtons(player)
      }
    }
  }
}

@Composable
internal fun NowPlayingBar(
  player: PlayerUiState,
  liked: Boolean,
  showTransport: Boolean,
  onOpenPlayer: () -> Unit,
  onQueue: () -> Unit,
  onLike: () -> Unit,
  onSimilar: () -> Unit,
) {
  val track = player.current ?: return
  BoxWithConstraints(Modifier.fillMaxWidth()) {
    val compact = maxWidth < 600.dp
    val ultraCompact = maxWidth < 300.dp
    val actionSize = when {
      ultraCompact -> 36.dp
      compact -> 40.dp
      else -> 48.dp
    }
    Surface(
      modifier = Modifier.fillMaxWidth().padding(horizontal = if (ultraCompact) 8.dp else 12.dp, vertical = 5.dp),
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      shadowElevation = 6.dp,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(
          horizontal = when {
            ultraCompact -> 8.dp
            compact -> 10.dp
            else -> 12.dp
          },
          vertical = if (ultraCompact) 6.dp else if (compact) 7.dp else 9.dp,
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(
          when {
            ultraCompact -> 4.dp
            compact -> 6.dp
            else -> 10.dp
          },
        ),
      ) {
        Row(
          modifier = Modifier.weight(1f).clickable(onClick = onOpenPlayer),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(
            when {
              ultraCompact -> 8.dp
              compact -> 10.dp
              else -> 12.dp
            },
          ),
        ) {
          Cover(
            track.coverUrl,
            when {
              ultraCompact -> 40.dp
              compact -> 48.dp
              else -> 50.dp
            },
            shape = MaterialTheme.shapes.small,
          )
          Column(Modifier.weight(1f)) {
            Text(
              track.displayTitle,
              style = MaterialTheme.typography.titleSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              track.displaySinger,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        if (ultraCompact) {
          if (showTransport) MiniPlayButton(player, compact = true)
        } else {
          if (showTransport) MiniTransportButtons(player, compact = compact)
          if (compact) {
            CompactIconButton(actionSize, onQueue) {
              Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "播放队列", modifier = Modifier.size(20.dp))
            }
            CompactIconButton(actionSize, onLike) {
              Icon(
                if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (liked) "取消喜欢" else "加入喜欢",
                modifier = Modifier.size(20.dp),
                tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            IconButton(onClick = onQueue, modifier = Modifier.size(actionSize)) {
              Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "播放队列")
            }
            IconButton(onClick = onLike, modifier = Modifier.size(actionSize)) {
              Icon(
                if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (liked) "取消喜欢" else "加入喜欢",
                tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = onSimilar, modifier = Modifier.size(actionSize)) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = "相似歌曲")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LeftInfoColumn(
  player: PlayerUiState,
  liked: Boolean,
  quality: String,
  onOpenPlayer: () -> Unit,
  onLike: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val track = player.current
  Surface(
    modifier = modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        "正在播放",
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.fillMaxWidth(),
      )
      if (track == null) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
          GeneratedArtwork(Modifier.fillMaxSize().padding(36.dp), seed = 1)
        }
        Text(
          "还没有播放内容",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return@Column
      }
      CoverFill(
        track.coverUrl,
        Modifier.fillMaxWidth().aspectRatio(1f).clickable(onClick = onOpenPlayer),
        MaterialTheme.shapes.large,
      )
      Text(
        track.displayTitle,
        style = MaterialTheme.typography.headlineSmall,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(),
      )
      Text(
        track.displaySinger,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(),
      )
      if (track.album.name.isNotEmpty()) {
        Text(
          track.album.name,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.fillMaxWidth(),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (quality.isNotEmpty()) {
          AssistChip(onClick = {}, label = { Text(qualityLabel(quality)) })
        }
        Box(Modifier.weight(1f))
        IconButton(onClick = onLike) {
          Icon(
            if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (liked) "取消喜欢" else "加入喜欢",
            tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      TransportButtons(player, compact = false)
      TextButton(onClick = onOpenPlayer, modifier = Modifier.fillMaxWidth()) {
        Text("进入全屏播放")
      }
    }
  }
}

fun qualityLabel(quality: String): String = when (quality) {
  "flac", "best" -> "无损"
  "320" -> "320kbps"
  "128" -> "128kbps"
  else -> quality
}