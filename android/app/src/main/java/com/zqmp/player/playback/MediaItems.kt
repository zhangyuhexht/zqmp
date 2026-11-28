package com.zqmp.player.playback

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.zqmp.player.data.TrackDto
import com.zqmp.player.data.ZqmpJson

private const val TRACK_JSON = "com.zqmp.player.track"

fun TrackDto.toMediaItem(): MediaItem =
  MediaItem.Builder()
    .setMediaId(mid)
    .setUri("zqmp://track/$mid")
    .setTag(this)
    .setMediaMetadata(
      MediaMetadata.Builder()
        .setTitle(displayTitle)
        .setArtist(displaySinger)
        .setAlbumTitle(album.name)
        .setArtworkUri(if (coverUrl.isNotEmpty()) Uri.parse(coverUrl) else null)
        .setExtras(Bundle().apply { putString(TRACK_JSON, ZqmpJson.encodeToString(TrackDto.serializer(), this@toMediaItem)) })
        .build()
    )
    .build()

fun MediaItem.toTrackOrNull(): TrackDto? {
  val json = mediaMetadata.extras?.getString(TRACK_JSON) ?: return null
  return runCatching { ZqmpJson.decodeFromString(TrackDto.serializer(), json) }.getOrNull()
}