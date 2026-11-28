package com.zqmp.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.zqmp.player.data.AppState
import com.zqmp.player.data.PlaylistDto
import com.zqmp.player.data.TrackDto

private data class SearchResults(val songs: List<TrackDto>, val playlists: List<PlaylistDto>)

@Composable
fun SearchScreen(actions: ScreenNav) {
  val repo = actions.repo
  val loggedIn by AppState.loggedIn.collectAsState()
  val liked by repo.liked.collectAsState()
  val mids = liked.map { it.mid }.toSet()
  var query by remember { mutableStateOf("") }
  var submitted by remember { mutableStateOf("") }
  var playlistMode by remember { mutableStateOf(false) }
  val loader = rememberLoader(submitted, playlistMode, loggedIn) { force ->
    if (!loggedIn || submitted.isEmpty()) SearchResults(emptyList(), emptyList())
    else {
      val api = repo.api() ?: throw IllegalStateException("未配置服务")
      val type = if (playlistMode) "playlist" else "song"
      val result = api.search(submitted, type, 1, 50)
      if (result.code == 401) {
        AppState.sessionExpired.value = true
        AppState.loggedIn.value = false
        throw IllegalStateException("登录已失效")
      }
      SearchResults(
        songs = if (playlistMode) emptyList() else result.items,
        playlists = if (playlistMode) result.playlists else emptyList(),
      )
    }
  }
  val results = loader.state.data

  Column(Modifier.fillMaxSize()) {
    PageHeader(title = "搜索", subtitle = "找到你想听的声音", onBack = actions::back)
    OutlinedTextField(
      value = query,
      onValueChange = { query = it },
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
      placeholder = { Text("搜索歌曲或歌单") },
      singleLine = true,
      shape = MaterialTheme.shapes.large,
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
      trailingIcon = {
        if (query.isNotEmpty()) {
          IconButton(onClick = { query = "" }) {
            Icon(Icons.Rounded.Clear, contentDescription = "清空")
          }
        }
      },
      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
      keyboardActions = KeyboardActions(onSearch = { submitted = query.trim() }),
    )
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = !playlistMode,
        onClick = { playlistMode = false },
        label = { Text("歌曲") },
        shape = MaterialTheme.shapes.small,
      )
      FilterChip(
        selected = playlistMode,
        onClick = { playlistMode = true },
        label = { Text("歌单") },
        shape = MaterialTheme.shapes.small,
      )
    }

    when {
      !loggedIn -> MessageBox("登录后可搜索歌曲和歌单", "登录", actions::login, title = "登录后搜索")
      submitted.isEmpty() -> MessageBox("输入关键词，开始发现音乐", title = "想听什么？")
      results == null && loader.state.error.isEmpty() -> LoadingBox()
      results == null -> MessageBox(loader.state.error, "重试", loader.refresh)
      results.songs.isEmpty() && results.playlists.isEmpty() -> MessageBox("没有找到结果", "重试", loader.refresh, title = "没有找到")
      else -> SearchResultList(
        results = results,
        mids = mids,
        playlistMode = playlistMode,
        onPlay = { list, index -> actions.play(list, index) },
        onLike = actions::like,
        onPlaylist = actions::playlist,
      )
    }
  }
}

@Composable
private fun SearchResultList(
  results: SearchResults,
  mids: Set<String>,
  playlistMode: Boolean,
  onPlay: (List<TrackDto>, Int) -> Unit,
  onLike: (TrackDto, Boolean) -> Unit,
  onPlaylist: (PlaylistDto) -> Unit,
) {
  if (!playlistMode) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
    ) {
      itemsIndexed(results.songs, key = { _, track -> track.mid }) { index, track ->
        Surface(
          modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
          TrackRow(
            track = track,
            liked = track.mid in mids,
            onPlay = { onPlay(results.songs, index) },
            onLike = { onLike(track, track.mid !in mids) },
          )
        }
      }
    }
    return
  }

  BoxWithConstraints(Modifier.fillMaxSize()) {
    val columns = if (maxWidth >= 600.dp) 3 else 2
    val rows = results.playlists.chunked(columns)
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
    ) {
      items(rows.size) { index ->
        val row = rows[index]
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          row.forEach { playlist ->
            PlaylistCard(
              playlist = playlist,
              onClick = { onPlaylist(playlist) },
              modifier = Modifier.weight(1f),
            )
          }
          repeat(columns - row.size) { Box(Modifier.weight(1f)) }
        }
      }
    }
  }
}
