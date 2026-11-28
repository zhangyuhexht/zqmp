package com.zqmp.player.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.zqmp.player.data.AlbumDto
import com.zqmp.player.data.AppState
import com.zqmp.player.data.SingerDto
import com.zqmp.player.data.TrackDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaItemsTest {
  private val instrumentation = InstrumentationRegistry.getInstrumentation()

  @Before
  fun resetPlayer() {
    instrumentation.runOnMainSync { PlayerConnection.release() }
    AppState.loggedIn.value = false
  }

  @After
  fun releasePlayer() {
    try {
      instrumentation.runOnMainSync { PlayerConnection.clearQueue() }
    } finally {
      instrumentation.runOnMainSync { PlayerConnection.release() }
      AppState.loggedIn.value = false
    }
  }

  @UnstableApi
  @Test
  fun trackMetadataSurvivesMediaItemBundleRoundTrip() {
    val track = TrackDto(
      id = 123L,
      mid = "003Yq04o3TMYU1",
      name = "测试歌曲",
      singer = listOf(SingerDto(name = "测试歌手", mid = "singer")),
      album = AlbumDto(name = "测试专辑", mid = "album", pmid = "cover"),
      interval = 180,
    )

    val restored = MediaItem.fromBundle(track.toMediaItem().toBundle()).toTrackOrNull()

    assertEquals(track, restored)
  }

  @UnstableApi
  @Test
  fun queueTracksReachMediaControllerState() = runBlocking {
    val track = TrackDto(id = 123L, mid = "003Yq04o3TMYU1", name = "测试歌曲")
    AppState.loggedIn.value = true
    instrumentation.runOnMainSync { PlayerConnection.connect(instrumentation.targetContext) }
    withTimeout(5_000) { PlayerConnection.state.first { it.connected } }

    instrumentation.runOnMainSync { PlayerConnection.playTracks(listOf(track), 0) }
    val state = withTimeout(5_000) { PlayerConnection.state.first { it.tracks.isNotEmpty() } }

    assertEquals(listOf(track), state.tracks)
    assertEquals(track, state.current)
    assertEquals(true, state.hasQueue)
  }
}
