package com.zqmp.player.playback

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId

class QueuePolicyTest {
  @Test
  fun repeatCyclesThroughThreeStates() {
    assertEquals(QueuePolicy.REPEAT_ONE, QueuePolicy.nextRepeat(QueuePolicy.REPEAT_ALL))
    assertEquals(QueuePolicy.REPEAT_SHUFFLE, QueuePolicy.nextRepeat(QueuePolicy.REPEAT_ONE))
    assertEquals(QueuePolicy.REPEAT_ALL, QueuePolicy.nextRepeat(QueuePolicy.REPEAT_SHUFFLE))
  }

  @Test
  fun repeatLabelsAreUserFacing() {
    assertEquals("列表循环", QueuePolicy.repeatLabel(QueuePolicy.REPEAT_ALL))
    assertEquals("单曲循环", QueuePolicy.repeatLabel(QueuePolicy.REPEAT_ONE))
    assertEquals("随机播放", QueuePolicy.repeatLabel(QueuePolicy.REPEAT_SHUFFLE))
  }

  @Test
  fun dailyKeyUsesLocalCalendarDate() {
    val instant = java.time.Instant.parse("2026-11-26T23:30:00Z")
    assertEquals("2026-11-27", QueuePolicy.dateKey(instant.toEpochMilli(), ZoneId.of("Asia/Shanghai")))
    assertEquals("2026-11-26", QueuePolicy.dateKey(instant.toEpochMilli(), ZoneId.of("UTC")))
  }

  @Test
  fun qualityFallbackNeverRequestsUnauthorizedTier() {
    assertEquals(listOf("320", "128"), QueuePolicy.qualityOrder)
  }
}