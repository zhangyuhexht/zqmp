package com.zqmp.player.playback

import com.zqmp.player.data.TrackDto
import java.time.ZoneId
import java.util.Calendar
import java.util.TimeZone

object QueuePolicy {
  const val REPEAT_ALL = 0
  const val REPEAT_ONE = 1
  const val REPEAT_SHUFFLE = 2

  /** 手机单按钮三态：列表循环 → 单曲循环 → 随机 → 列表循环。 */
  fun nextRepeat(mode: Int): Int = when (mode) {
    REPEAT_ALL -> REPEAT_ONE
    REPEAT_ONE -> REPEAT_SHUFFLE
    else -> REPEAT_ALL
  }

  fun repeatLabel(mode: Int): String = when (mode) {
    REPEAT_ONE -> "单曲循环"
    REPEAT_SHUFFLE -> "随机播放"
    else -> "列表循环"
  }

  /** 只取账号权限内音质：320 失败退 128，不做会员绕过。 */
  val qualityOrder: List<String> = listOf("320", "128")

  fun dateKey(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val calendar = Calendar.getInstance(TimeZone.getTimeZone(zone)).apply {
      timeInMillis = epochMillis
    }
    val year = calendar.get(Calendar.YEAR).toString().padStart(4, '0')
    val month = (calendar.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
    val day = calendar.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
    return "$year-$month-$day"
  }
}

@kotlinx.serialization.Serializable
data class PlaybackSnapshot(
  val tracks: List<TrackDto> = emptyList(),
  val index: Int = 0,
  val positionMs: Long = 0,
  val repeat: Int = QueuePolicy.REPEAT_ALL,
  val shuffle: Boolean = false,
)