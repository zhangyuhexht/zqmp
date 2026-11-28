package com.zqmp.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zqmp.player.data.AppState
import com.zqmp.player.data.PlaylistDto
import com.zqmp.player.data.ProfileDto
import com.zqmp.player.data.VipDto

private data class MineData(val profile: ProfileDto?, val playlists: List<PlaylistDto>, val vip: VipDto?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MineScreen(actions: ScreenNav) {
  val repo = actions.repo
  val loggedIn by AppState.loggedIn.collectAsState()
  val loader = rememberLoader(loggedIn) { force ->
    if (!loggedIn) MineData(null, emptyList(), null)
    else MineData(repo.profile(), repo.playlists(force), repo.vip(force))
  }
  val data = loader.state.data

  Column(Modifier.fillMaxSize()) {
    PageHeader(title = "我的", subtitle = if (loggedIn) "你的音乐与歌单" else "游客模式")
    PullToRefreshBox(
      isRefreshing = loader.state.refreshing,
      onRefresh = loader.refresh,
      modifier = Modifier.fillMaxWidth().weight(1f),
    ) {
      when {
        !loggedIn -> GuestState(
          title = "你的音乐，从这里开始",
          message = "登录后即可同步喜欢的歌曲、创建的歌单和账号信息。",
          onLogin = actions::login,
        )
        data == null && loader.state.error.isEmpty() -> LoadingBox()
        data == null -> MessageBox(loader.state.error, "重试", loader.refresh)
        else -> LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        ) {
          item { ProfileCard(data.profile, data.vip) }
          item { SectionHeader("我的歌单", actionLabel = "${data.playlists.size} 个", onAction = loader.refresh) }
          if (data.playlists.isEmpty()) {
            item { SectionHint("还没有歌单", false, loader.refresh) }
          } else {
            item {
              ContentCard(Modifier.fillMaxWidth()) {
                data.playlists.forEachIndexed { index, playlist ->
                  PlaylistListRow(playlist = playlist, onClick = { actions.playlist(playlist) })
                  if (index != data.playlists.lastIndex) {
                    HorizontalDivider(
                      modifier = Modifier.padding(start = 88.dp, end = 20.dp),
                      color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ProfileCard(profile: ProfileDto?, vip: VipDto?) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.extraLarge,
    color = MaterialTheme.colorScheme.primary,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().background(
        Brush.linearGradient(
          listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.tertiary,
          ),
        ),
      ).padding(22.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Box(
        modifier = Modifier.size(72.dp).clip(CircleShape),
      ) {
        CoverFill(profile?.headpic.orEmpty(), Modifier.fillMaxSize(), CircleShape)
      }
      Column(Modifier.weight(1f)) {
        Text(
          profile?.nick?.ifEmpty { "QQ 音乐用户" } ?: "QQ 音乐用户",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        vip?.membershipLabel?.let { label ->
          Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
            modifier = Modifier.padding(top = 4.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun PlaylistListRow(playlist: PlaylistDto, onClick: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Cover(playlist.cover, 56.dp, shape = MaterialTheme.shapes.small)
    Column(Modifier.weight(1f)) {
      Text(
        playlist.title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        "${playlist.songnum} 首",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 3.dp),
      )
    }
    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}
