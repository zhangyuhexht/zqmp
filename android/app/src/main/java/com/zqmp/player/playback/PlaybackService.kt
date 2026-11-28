package com.zqmp.player.playback

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.zqmp.player.MainActivity
import com.zqmp.player.ZqmpApp
import com.zqmp.player.core.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

@UnstableApi
class PlaybackService : MediaSessionService() {
  private var player: ExoPlayer? = null
  private var session: MediaSession? = null
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
  private var saveJob: kotlinx.coroutines.Job? = null

  override fun onCreate() {
    super.onCreate()
    val repo = (application as ZqmpApp).repo
    val resolver = ResolvingDataSource.Resolver { dataSpec ->
      val mid = dataSpec.uri.lastPathSegment ?: ""
      val resolved = repo.playUrlSync(mid)
      if (resolved == null || resolved.url.isEmpty()) {
        throw java.io.IOException("无可用播放链接")
      }
      dataSpec.buildUpon().setUri(android.net.Uri.parse(resolved.url)).build()
    }
    val dataSourceFactory = ResolvingDataSource.Factory(
      DefaultHttpDataSource.Factory().setUserAgent("ZQMP/1.0 (Android)"),
      resolver,
    )
    val exo = ExoPlayer.Builder(this)
      .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
      .setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(C.USAGE_MEDIA)
          .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
          .build(),
        true,
      )
      .setHandleAudioBecomingNoisy(true)
      .setWakeMode(C.WAKE_MODE_NETWORK)
      .build()
    exo.addListener(object : Player.Listener {
      override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) = scheduleSave()
      override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = scheduleSave()
      override fun onRepeatModeChanged(repeatMode: Int) = scheduleSave()
      override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = scheduleSave()
      override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) = scheduleSave()
    })
    player = exo
    session = MediaSession.Builder(this, exo)
      .setSessionActivity(
        android.app.PendingIntent.getActivity(
          this,
          0,
          Intent(this, MainActivity::class.java),
          android.app.PendingIntent.FLAG_IMMUTABLE,
        )
      )
      .build()
    restore(exo)
  }

  private fun restore(exo: ExoPlayer) {
    scope.launch {
      val json = Prefs.snapshot(this@PlaybackService) ?: return@launch
      val snapshot = runCatching { Json.decodeFromString<PlaybackSnapshot>(json) }.getOrNull() ?: return@launch
      if (snapshot.tracks.isEmpty()) return@launch
      val items = snapshot.tracks.map { it.toMediaItem() }
      exo.setMediaItems(items, snapshot.index.coerceIn(0, items.size - 1), snapshot.positionMs)
      exo.repeatMode = when (snapshot.repeat) {
        QueuePolicy.REPEAT_ONE -> Player.REPEAT_MODE_ONE
        else -> Player.REPEAT_MODE_ALL
      }
      exo.shuffleModeEnabled = snapshot.shuffle
      exo.playWhenReady = false
      exo.prepare()
    }
  }

  private fun scheduleSave() {
    saveJob?.cancel()
    saveJob = scope.launch {
      kotlinx.coroutines.delay(800)
      val exo = player ?: return@launch
      val tracks = (0 until exo.mediaItemCount).mapNotNull { exo.getMediaItemAt(it).toTrackOrNull() }
      if (tracks.isEmpty()) return@launch
      val repeat = when {
        exo.shuffleModeEnabled -> QueuePolicy.REPEAT_SHUFFLE
        exo.repeatMode == Player.REPEAT_MODE_ONE -> QueuePolicy.REPEAT_ONE
        else -> QueuePolicy.REPEAT_ALL
      }
      val snapshot = PlaybackSnapshot(
        tracks = tracks,
        index = exo.currentMediaItemIndex,
        positionMs = exo.currentPosition,
        repeat = repeat,
        shuffle = exo.shuffleModeEnabled,
      )
      Prefs.setSnapshot(this@PlaybackService, Json.encodeToString(PlaybackSnapshot.serializer(), snapshot))
    }
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

  override fun onTaskRemoved(rootIntent: Intent?) {
    val exo = player
    if (exo != null && (exo.playWhenReady || exo.isPlaying)) {
      return
    }
    super.onTaskRemoved(rootIntent)
  }

  override fun onDestroy() {
    saveJob?.cancel()
    scope.cancel()
    session?.release()
    player?.release()
    session = null
    player = null
    super.onDestroy()
  }
}