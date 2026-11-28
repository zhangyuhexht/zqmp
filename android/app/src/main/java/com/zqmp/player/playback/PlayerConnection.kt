package com.zqmp.player.playback

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.zqmp.player.data.AppState
import com.zqmp.player.data.TrackDto
import com.zqmp.player.playback.QueuePolicy.REPEAT_ALL
import com.zqmp.player.playback.QueuePolicy.REPEAT_ONE
import com.zqmp.player.playback.QueuePolicy.REPEAT_SHUFFLE
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class PlayerUiState(
  val connected: Boolean = false,
  val tracks: List<TrackDto> = emptyList(),
  val index: Int = 0,
  val isPlaying: Boolean = false,
  val positionMs: Long = 0,
  val durationMs: Long = 0,
  val repeat: Int = REPEAT_ALL,
  val buffering: Boolean = false,
  val error: String? = null,
) {
  val current: TrackDto? get() = tracks.getOrNull(index)
  val hasQueue: Boolean get() = tracks.isNotEmpty()
}

object PlayerConnection {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
  private var controller: MediaController? = null
  private val _state = MutableStateFlow(PlayerUiState())
  val state: StateFlow<PlayerUiState> = _state

  @UnstableApi
  fun connect(context: Context) {
    if (controller != null) return
    val appContext = context.applicationContext
    val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
    val future = MediaController.Builder(appContext, token).buildAsync()
    future.addListener(
      {
        val mediaController = future.get()
        controller = mediaController
        mediaController.addListener(object : Player.Listener {
          override fun onEvents(player: Player, events: Player.Events) = publish()
          override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _state.value = _state.value.copy(error = error.errorCodeName)
          }
        })
        publish()
        scope.launch {
          while (true) {
            delay(100)
            if (_state.value.isPlaying) publish()
          }
        }
      },
      androidx.core.content.ContextCompat.getMainExecutor(appContext),
    )
  }

  private fun publish() {
    val c = controller ?: return
    val tracks = (0 until c.mediaItemCount).mapNotNull { c.getMediaItemAt(it).toTrackOrNull() }
    val repeat = when {
      c.shuffleModeEnabled -> REPEAT_SHUFFLE
      c.repeatMode == Player.REPEAT_MODE_ONE -> REPEAT_ONE
      else -> REPEAT_ALL
    }
    _state.value = PlayerUiState(
      connected = true,
      tracks = tracks,
      index = c.currentMediaItemIndex,
      isPlaying = c.isPlaying,
      positionMs = c.currentPosition,
      durationMs = c.duration.coerceAtLeast(0),
      repeat = repeat,
      buffering = c.playbackState == Player.STATE_BUFFERING,
      error = _state.value.error,
    )
  }

  fun playTracks(tracks: List<TrackDto>, startIndex: Int) {
    if (!AppState.loggedIn.value) return
    val c = controller ?: return
    c.setMediaItems(tracks.map { it.toMediaItem() }, startIndex, 0)
    c.prepare()
    c.play()
  }

  fun playQueueItem(index: Int) {
    if (!AppState.loggedIn.value) return
    val c = controller ?: return
    c.seekTo(index, 0)
    c.play()
  }

  fun removeQueueItem(index: Int) {
    controller?.removeMediaItem(index)
  }

  fun moveQueueItem(from: Int, to: Int) {
    controller?.moveMediaItem(from, to)
  }

  fun clearQueue() {
    val c = controller ?: return
    c.stop()
    c.clearMediaItems()
  }

  fun togglePlay() {
    if (!AppState.loggedIn.value) return
    val c = controller ?: return
    if (c.isPlaying) c.pause() else {
      if (c.playbackState == Player.STATE_IDLE) c.prepare()
      c.play()
    }
  }

  fun next() = controller?.seekToNext()

  fun previous() = controller?.seekToPrevious()

  fun seekTo(ms: Long) {
    controller?.seekTo(ms)
  }

  fun cycleRepeat() {
    val c = controller ?: return
    val nextMode = QueuePolicy.nextRepeat(_state.value.repeat)
    c.repeatMode = if (nextMode == REPEAT_ONE) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_ALL
    c.shuffleModeEnabled = nextMode == REPEAT_SHUFFLE
    publish()
  }

  fun clearError() {
    _state.value = _state.value.copy(error = null)
  }

  fun release() {
    controller?.release()
    controller = null
    _state.value = PlayerUiState()
  }
}