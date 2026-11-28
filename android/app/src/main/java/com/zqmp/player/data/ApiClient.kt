package com.zqmp.player.data

import android.content.Context
import com.zqmp.player.core.Net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URL

class ApiClient(private val context: Context, baseUrl: String, token: String) {
  private val host = URL(baseUrl).host
  private val client = Net.client(context, token, host)
  private val base = baseUrl.trimEnd('/')
  private val jsonType = "application/json; charset=utf-8".toMediaType()

  private fun postResponse(path: String, body: JsonObject): Pair<Int, String> {
    val request = Request.Builder()
      .url("$base$path")
      .post(body.toString().toRequestBody(jsonType))
      .build()
    client.newCall(request).execute().use { response ->
      val text = response.body.string()
      if (!response.isSuccessful && response.code != 401 && response.code != 403) {
        throw ApiException("HTTP ${response.code}")
      }
      return response.code to text
    }
  }

  private fun post(path: String, body: JsonObject): String = postResponse(path, body).second

  private suspend fun postAsync(path: String, body: JsonObject): String =
    withContext(Dispatchers.IO) { post(path, body) }

  suspend fun channels(): ChannelsBody = withContext(Dispatchers.IO) {
    val (status, text) = postResponse("/api/login/channels", buildJsonObject {})
    if (status == 401) throw ApiException("访问令牌无效或已失效")
    ZqmpJson.decodeFromString(text)
  }

  suspend fun qr(channel: String): QrBody =
    ZqmpJson.decodeFromString(postAsync("/api/login/qr", buildJsonObject { put("channel", channel) }))

  suspend fun qrCheck(key: String): QrCheckBody =
    ZqmpJson.decodeFromString(postAsync("/api/login/qr/check", buildJsonObject { put("key", key) }))

  suspend fun qrCancel(key: String) {
    postAsync("/api/login/qr/cancel", buildJsonObject { put("key", key) })
  }

  suspend fun status(): StatusBody =
    ZqmpJson.decodeFromString(postAsync("/api/login/status", buildJsonObject {}))

  suspend fun logout() {
    postAsync("/api/logout", buildJsonObject {})
  }

  suspend fun vip(): VipDto =
    ZqmpJson.decodeFromString(postAsync("/api/vip", buildJsonObject {}))

  suspend fun lyric(mid: String): LyricBody =
    ZqmpJson.decodeFromString(postAsync("/api/lyric", buildJsonObject { put("mid", mid) }))

  private suspend fun data(path: String, query: JsonObject = buildJsonObject {}): String =
    postAsync("/api/data", buildJsonObject { put("path", path); put("query", query) })

  suspend fun liked(offset: Int, limit: Int): TrackListBody =
    ZqmpJson.decodeFromString(data("/user/liked-songs", buildJsonObject { put("offset", offset); put("limit", limit) }))

  suspend fun playlists(): PlaylistListBody =
    ZqmpJson.decodeFromString(data("/user/playlist"))

  suspend fun playlistDetail(id: Long, useDirid: Boolean, offset: Int, limit: Int): TrackListBody =
    ZqmpJson.decodeFromString(
      data(
        "/user/playlist-detail",
        buildJsonObject {
          if (useDirid) put("dirid", id) else put("tid", id)
          put("offset", offset); put("limit", limit)
        },
      )
    )

  suspend fun daily(): TrackListBody = ZqmpJson.decodeFromString(data("/user/daily-songs"))

  suspend fun guess(): TrackListBody = ZqmpJson.decodeFromString(data("/user/guess-you-like"))

  suspend fun recommendPlaylists(limit: Int): PlaylistListBody =
    ZqmpJson.decodeFromString(data("/recommend/playlists", buildJsonObject { put("limit", limit) }))

  suspend fun search(keyword: String, type: String, page: Int, limit: Int): SearchBody =
    ZqmpJson.decodeFromString(
      data(
        "/search",
        buildJsonObject { put("keyword", keyword); put("type", type); put("page", page); put("limit", limit) },
      )
    )

  suspend fun similar(songId: Long): TrackListBody =
    ZqmpJson.decodeFromString(data("/song/similar", buildJsonObject { put("id", songId) }))

  suspend fun like(id: Long, mid: String, liked: Boolean): LikeBody =
    ZqmpJson.decodeFromString(
      postAsync("/api/like", buildJsonObject { put("id", id); put("mid", mid); put("liked", liked) })
    )

  suspend fun play(mid: String, quality: String): PlayBody =
    ZqmpJson.decodeFromString(postAsync("/api/play", buildJsonObject { put("mid", mid); put("quality", quality) }))

  fun playSync(mid: String, quality: String): PlayBody =
    ZqmpJson.decodeFromString(post("/api/play", buildJsonObject { put("mid", mid); put("quality", quality) }))
}

class ApiException(message: String) : Exception(message)