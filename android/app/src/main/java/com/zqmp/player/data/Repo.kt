package com.zqmp.player.data

import android.content.Context
import com.zqmp.player.core.Prefs
import com.zqmp.player.playback.QueuePolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.builtins.ListSerializer

object AppState {
  val sessionExpired = MutableStateFlow(false)
  val loggedIn = MutableStateFlow(false)
  val loginRequested = MutableStateFlow(false)
  val connectionError = MutableStateFlow<String?>(null)
}

class Repo(private val context: Context) {
  private val cache = Cache(context)
  private val mutex = Mutex()

  val liked = MutableStateFlow<List<TrackDto>>(emptyList())
  val lastQuality = MutableStateFlow("")
  private var likedAt = 0L
  private var lastVip: VipDto? = null
  private var vipAt = 0L

  suspend fun api(): ApiClient? {
    val url = Prefs.serverUrl(context).firstOrNull() ?: return null
    val token = Prefs.token(context) ?: return null
    if (url.isEmpty() || token.isEmpty()) return null
    return ApiClient(context, url, token)
  }

  private suspend fun markAuth(bodyCode: Int) {
    if (bodyCode == 401) {
      Prefs.clearToken(context)
      Prefs.setLoggedIn(context, false)
      AppState.sessionExpired.value = true
      AppState.loggedIn.value = false
    }
  }

  suspend fun likedSongs(force: Boolean): List<TrackDto> = mutex.withLock {
    val now = System.currentTimeMillis()
    if (!force && liked.value.isNotEmpty() && now - likedAt < 5 * 60_000) return liked.value
    val client = api()
    if (client != null) {
      runCatching {
        val all = mutableListOf<TrackDto>()
        var offset = 0
        while (true) {
          val body = client.liked(offset, 100)
          markAuth(body.code)
          if (body.code == 401) throw ApiException("登录已失效")
          if (body.code != 200) throw ApiException("获取我喜欢失败")
          all += body.list
          if (!body.more || body.list.isEmpty() || all.size >= 2000) break
          offset += body.list.size
        }
        all
      }.onSuccess {
        liked.value = it
        likedAt = now
        cache.writeTracks("liked", it)
        return it
      }.onFailure { AppState.connectionError.value = it.message }
    }
    val cached = cache.readTracks("liked")
    if (cached != null) {
      liked.value = cached.second
      likedAt = cached.first
      return cached.second
    }
    throw ApiException("无法连接服务，且无本地缓存")
  }

  suspend fun toggleLike(track: TrackDto, target: Boolean) {
    val before = liked.value
    val optimistic = if (target) listOf(track) + before.filter { it.mid != track.mid }
    else before.filter { it.mid != track.mid }
    liked.value = optimistic
    cache.writeTracks("liked", optimistic)
    val client = api() ?: throw ApiException("未配置服务")
    runCatching {
      val result = client.like(track.id, track.mid, target)
      markAuth(result.code)
      if (result.code != 200) throw ApiException("收藏失败")
    }
      .onFailure {
        liked.value = before
        cache.writeTracks("liked", before)
        throw ApiException("收藏失败，已回滚")
      }
    likedAt = 0
  }

  suspend fun playlists(force: Boolean): List<PlaylistDto> {
    val now = System.currentTimeMillis()
    val cached = cache.readPlaylists("playlists")
    if (!force && cached != null && now - cached.first < 10 * 60_000) return cached.second
    val client = api()
    if (client != null) {
      runCatching { client.playlists() }
        .onSuccess {
          markAuth(it.code)
          if (it.code == 200) {
            cache.writePlaylists("playlists", it.list)
            return it.list
          }
        }
        .onFailure { AppState.connectionError.value = it.message }
    }
    if (cached != null) return cached.second
    throw ApiException("无法连接服务，且无本地缓存")
  }

  suspend fun playlistDetail(id: Long, useDirid: Boolean, force: Boolean): List<TrackDto> {
    val name = "playlist-$id"
    val now = System.currentTimeMillis()
    val cached = cache.readTracks(name)
    if (!force && cached != null && now - cached.first < 10 * 60_000) return cached.second
    val client = api()
    if (client != null) {
      runCatching {
        val all = mutableListOf<TrackDto>()
        var offset = 0
        while (true) {
          val body = client.playlistDetail(id, useDirid, offset, 100)
          markAuth(body.code)
          if (body.code == 401) throw ApiException("登录已失效")
          if (body.code != 200) throw ApiException("获取歌单失败")
          all += body.list
          if (!body.more || body.list.isEmpty() || all.size >= 3000) break
          offset += body.list.size
        }
        all
      }.onSuccess {
        cache.writeTracks(name, it)
        return it
      }.onFailure { AppState.connectionError.value = it.message }
    }
    if (cached != null) return cached.second
    throw ApiException("无法连接服务，且无本地缓存")
  }

  suspend fun daily(force: Boolean): List<TrackDto> {
    val key = "daily-${QueuePolicy.dateKey(System.currentTimeMillis())}"
    val cached = cache.readTracks(key)
    if (!force && cached != null) return cached.second
    val client = api()
    if (client != null) {
      runCatching { client.daily() }
        .onSuccess {
          markAuth(it.code)
          if (it.code == 200) {
            cache.writeTracks(key, it.list)
            cache.writeTracks("daily-last", it.list)
            return it.list
          }
        }
        .onFailure { AppState.connectionError.value = it.message }
    }
    val stale = cache.readTracks(key) ?: cache.readTracks("daily-last")
    if (stale != null) return stale.second
    throw ApiException("无法连接服务，且无本地缓存")
  }

  suspend fun guess(force: Boolean): List<TrackDto> = simpleTracks("guess", 30 * 60_000, force) { it.guess() }

  suspend fun recommendPlaylists(force: Boolean): List<PlaylistDto> {
    val now = System.currentTimeMillis()
    val cached = cache.readPlaylists("rec-playlists")
    if (!force && cached != null && now - cached.first < 30 * 60_000) return cached.second
    val client = api()
    if (client != null) {
      runCatching { client.recommendPlaylists(12) }
        .onSuccess {
          if (it.code == 200) {
            cache.writePlaylists("rec-playlists", it.list)
            return it.list
          }
        }
        .onFailure { AppState.connectionError.value = it.message }
    }
    if (cached != null) return cached.second
    throw ApiException("无法连接服务，且无本地缓存")
  }

  private suspend fun simpleTracks(
    name: String,
    ttl: Long,
    force: Boolean,
    fetch: suspend (ApiClient) -> TrackListBody,
  ): List<TrackDto> {
    val now = System.currentTimeMillis()
    val cached = cache.readTracks(name)
    if (!force && cached != null && now - cached.first < ttl) return cached.second
    val client = api()
    if (client != null) {
      runCatching { fetch(client) }
        .onSuccess {
          markAuth(it.code)
          if (it.code == 200) {
            cache.writeTracks(name, it.list)
            return it.list
          }
        }
        .onFailure { AppState.connectionError.value = it.message }
    }
    if (cached != null) return cached.second
    throw ApiException("无法连接服务，且无本地缓存")
  }

  suspend fun similar(songId: Long): List<TrackDto> = simpleTracks("similar-$songId", 10 * 60_000, false) { it.similar(songId) }

  suspend fun profile(): ProfileDto? = runCatching { api()?.status()?.profile }.getOrNull()

  suspend fun vip(force: Boolean): VipDto? {
    val now = System.currentTimeMillis()
    if (!force && lastVip != null && now - vipAt < 5 * 60_000) return lastVip
    val body = runCatching { api()?.vip() }.getOrNull()
    if (body?.code != 200) return lastVip
    lastVip = body
    vipAt = now
    return body
  }

  suspend fun lyrics(mid: String, force: Boolean): List<LyricLineDto> {
    val key = "lyric-$mid"
    val cached = cache.read(key, ListSerializer(LyricLineDto.serializer()))
    if (!force && cached != null) return cached.second
    val client = api() ?: throw ApiException("未配置服务")
    val body = runCatching { client.lyric(mid) }.getOrElse {
      if (cached != null) return cached.second
      throw ApiException("歌词加载失败")
    }
    if (!body.ok) {
      if (cached != null) return cached.second
      throw ApiException("歌词加载失败")
    }
    cache.write(key, ListSerializer(LyricLineDto.serializer()), body.lines)
    return body.lines
  }

  suspend fun logout() {
    val client = api()
    Prefs.clearToken(context)
    Prefs.setLoggedIn(context, false)
    AppState.loggedIn.value = false
    AppState.sessionExpired.value = false
    clearCache()
    lastVip = null
    vipAt = 0
    runCatching { withTimeoutOrNull(2_000) { client?.logout() } }
  }

  suspend fun clearCache() {
    cache.clear()
    liked.value = emptyList()
    likedAt = 0
  }

  suspend fun playUrl(mid: String): PlayBody? {
    val client = api() ?: return null
    for (quality in QueuePolicy.qualityOrder) {
      val body = runCatching { client.play(mid, quality) }.getOrNull() ?: continue
      if (body.ok && body.url.isNotEmpty()) {
        lastQuality.value = body.quality.ifEmpty { quality }
        return body
      }
    }
    return null
  }

  fun playUrlSync(mid: String): PlayBody? {
    val url = kotlinx.coroutines.runBlocking { Prefs.serverUrl(context).firstOrNull() } ?: return null
    val token = kotlinx.coroutines.runBlocking { Prefs.token(context) } ?: return null
    if (url.isEmpty() || token.isEmpty()) return null
    val client = ApiClient(context, url, token)
    for (quality in QueuePolicy.qualityOrder) {
      val body = runCatching { client.playSync(mid, quality) }.getOrNull() ?: continue
      if (body.ok && body.url.isNotEmpty()) {
        lastQuality.value = body.quality.ifEmpty { quality }
        return body
      }
    }
    return null
  }
}