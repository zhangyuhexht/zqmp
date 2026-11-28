package com.zqmp.player.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DtosTest {
  @Test
  fun trackDisplayFieldsFallBackCorrectly() {
    val track = TrackDto(
      id = 42,
      mid = "abc",
      title = "备用标题",
      singer = listOf(SingerDto("甲"), SingerDto("乙")),
      album = AlbumDto(name = "专辑", pmid = "pmid"),
    )
    assertEquals("备用标题", track.displayTitle)
    assertEquals("甲 / 乙", track.displaySinger)
    assertEquals("https://y.gtimg.cn/music/photo_new/T002R300x300M000pmid.jpg", track.coverUrl)
  }

  @Test
  fun playlistChoosesTidBeforeDirid() {
    assertFalse(PlaylistDto(tid = 1, dirid = 2).useDirid)
    assertEquals(1L, PlaylistDto(tid = 1, dirid = 2).detailId)
    assertTrue(PlaylistDto(dirid = 2).useDirid)
    assertEquals(2L, PlaylistDto(dirid = 2).detailId)
  }

  @Test
  fun vipLabelsOnlyAppearForKnownLevels() {
    assertEquals("超级会员", VipDto(code = 200, isVip = true, vipLevel = "super").membershipLabel)
    assertEquals("绿钻会员", VipDto(code = 200, isVip = true, vipLevel = "green").membershipLabel)
    assertEquals("普通用户", VipDto(code = 200, isVip = false, vipLevel = "free").membershipLabel)
    assertNull(VipDto(code = 200, isVip = false, vipLevel = "unknown").membershipLabel)
    assertNull(VipDto().membershipLabel)
  }

  @Test
  fun lyricSerializationRoundTripKeepsTimingAndText() {
    val original = LyricBody(
      ok = true,
      lines = listOf(LyricLineDto(2_280, "第一句"), LyricLineDto(4_500, "第二句")),
    )
    val decoded = ZqmpJson.decodeFromString<LyricBody>(ZqmpJson.encodeToString(original))
    assertEquals(original, decoded)
  }

  @Test
  fun trackSerializationRoundTripKeepsQueueMetadata() {
    val original = TrackDto(
      id = 7,
      mid = "mid7",
      name = "歌名",
      singer = listOf(SingerDto("歌手", "s1")),
      album = AlbumDto("专辑", "am", "pm"),
      interval = 215,
    )
    val encoded = ZqmpJson.encodeToString(original)
    val decoded = ZqmpJson.decodeFromString<TrackDto>(encoded)
    assertEquals(original, decoded)
  }
}