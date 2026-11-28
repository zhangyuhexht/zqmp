package com.zqmp.player.data

import android.content.Context
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import java.io.File

class Cache(private val context: Context) {
  private val dir: File get() = File(context.filesDir, "cache").apply { mkdirs() }

  fun <T> read(name: String, serializer: KSerializer<T>): Pair<Long, T>? {
    val file = File(dir, "$name.json")
    if (!file.exists()) return null
    return runCatching {
      val envelope = ZqmpJson.decodeFromString(CacheEnvelope.serializer(serializer), file.readText())
      envelope.savedAt to envelope.value
    }.getOrNull()
  }

  fun <T> write(name: String, serializer: KSerializer<T>, value: T) {
    runCatching {
      val envelope = CacheEnvelope(System.currentTimeMillis(), value)
      File(dir, "$name.json").writeText(ZqmpJson.encodeToString(CacheEnvelope.serializer(serializer), envelope))
    }
  }

  fun readTracks(name: String): Pair<Long, List<TrackDto>>? = read(name, ListSerializer(TrackDto.serializer()))

  fun writeTracks(name: String, value: List<TrackDto>) = write(name, ListSerializer(TrackDto.serializer()), value)

  fun readPlaylists(name: String): Pair<Long, List<PlaylistDto>>? = read(name, ListSerializer(PlaylistDto.serializer()))

  fun writePlaylists(name: String, value: List<PlaylistDto>) = write(name, ListSerializer(PlaylistDto.serializer()), value)

  fun clear() {
    dir.listFiles()?.forEach { it.delete() }
  }
}

@kotlinx.serialization.Serializable
data class CacheEnvelope<T>(val savedAt: Long, val value: T)