package com.zqmp.player.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

val ZqmpJson = Json {
  ignoreUnknownKeys = true
  isLenient = true
  coerceInputValues = true
}

@Serializable
data class SingerDto(val name: String = "", val mid: String = "")

@Serializable
data class AlbumDto(val name: String = "", val mid: String = "", val pmid: String = "")

@Serializable
data class TrackDto(
  val id: Long = 0,
  val mid: String = "",
  val name: String = "",
  val title: String = "",
  val singer: List<SingerDto> = emptyList(),
  val album: AlbumDto = AlbumDto(),
  val interval: Int = 0,
) {
  val displayTitle: String get() = name.ifEmpty { title }
  val displaySinger: String get() = singer.joinToString(" / ") { it.name }
  val coverUrl: String
    get() = if (album.pmid.isNotEmpty())
      "https://y.gtimg.cn/music/photo_new/T002R300x300M000${album.pmid}.jpg" else ""
}

@Serializable
data class PlaylistDto(
  val tid: Long = 0,
  val dirid: Long = 0,
  val title: String = "",
  val logo: String = "",
  val picurl: String = "",
  val songnum: Int = 0,
) {
  val cover: String get() = logo.ifEmpty { picurl }
  val detailId: Long get() = if (tid > 0) tid else dirid
  val useDirid: Boolean get() = tid <= 0 && dirid > 0
}

@Serializable
data class ProfileDto(
  val nick: String = "",
  val headpic: String = "",
  val encrypt_uin: String = "",
  val vip: Int = 0,
)

@Serializable
data class VipDto(
  val code: Int = 0,
  val isVip: Boolean = false,
  val vipLevel: String = "unknown",
) {
  val membershipLabel: String?
    get() = when (vipLevel) {
      "super" -> "超级会员"
      "green" -> "绿钻会员"
      "free" -> "普通用户"
      else -> null
    }
}

@Serializable
data class LyricLineDto(val time: Long = 0, val txt: String = "")

@Serializable
data class LyricBody(val ok: Boolean = false, val lines: List<LyricLineDto> = emptyList())

@Serializable
data class TrackListBody(
  val code: Int = 0,
  val songs: List<TrackDto> = emptyList(),
  val tracks: List<TrackDto> = emptyList(),
  val items: List<TrackDto> = emptyList(),
  val total: Int = 0,
  val more: Boolean = false,
) {
  val list: List<TrackDto> get() = songs.ifEmpty { tracks.ifEmpty { items } }
}

@Serializable
data class PlaylistListBody(
  val code: Int = 0,
  val playlist: List<PlaylistDto> = emptyList(),
  val playlists: List<PlaylistDto> = emptyList(),
  val total: Int = 0,
  val more: Boolean = false,
) {
  val list: List<PlaylistDto> get() = playlist.ifEmpty { playlists }
}

@Serializable
data class SearchBody(
  val code: Int = 0,
  val type: String = "",
  val items: List<TrackDto> = emptyList(),
  val playlists: List<PlaylistDto> = emptyList(),
  val total: Int = 0,
  val more: Boolean = false,
)

@Serializable
data class PlayBody(
  val ok: Boolean = false,
  val url: String = "",
  val quality: String = "",
  val upstreamCode: Int = 0,
)

@Serializable
data class LikeBody(val code: Int = 0, val message: String = "")

@Serializable
data class StatusBody(val ok: Boolean = false, val loggedIn: Boolean = false, val profile: ProfileDto? = null)

@Serializable
data class QrBody(val ok: Boolean = false, val key: String = "", val image: String = "")

@Serializable
data class QrCheckBody(val ok: Boolean = false, val code: Int = 0, val message: String = "", val loggedIn: Boolean = false)

@Serializable
data class ChannelsBody(val code: Int = 0, val data: ChannelsData = ChannelsData())

@Serializable
data class ChannelsData(val channels: List<String> = emptyList())

@Serializable
data class DataEnvelope(val code: Int = 0, val message: String = "")