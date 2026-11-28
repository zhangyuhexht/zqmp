package com.zqmp.player.ui

import com.zqmp.player.data.LyricLineDto
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerLyricsTest {
  @Test
  fun activeLyricIndexHandlesEmptyAndPreRollLines() {
    assertEquals(-1, activeLyricIndex(emptyList(), 10_000))
    val lines = listOf(LyricLineDto(2_000, "第一句"), LyricLineDto(5_000, "第二句"))
    assertEquals(-1, activeLyricIndex(lines, 1_999))
    assertEquals(0, activeLyricIndex(lines, 2_000))
    assertEquals(0, activeLyricIndex(lines, 4_999))
    assertEquals(1, activeLyricIndex(lines, 5_000))
    assertEquals(1, activeLyricIndex(lines, 99_000))
  }
}
