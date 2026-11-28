package com.zqmp.player.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zqmp.player.playback.PlayerConnection
import com.zqmp.player.playback.QueuePolicy

@Composable
fun QueueScreen(actions: ScreenNav) {
  val player by PlayerConnection.state.collectAsState()
  val liked by actions.repo.liked.collectAsState()
  val likedMids = liked.map { it.mid }.toSet()

  Column(Modifier.fillMaxSize()) {
    PageHeader(
      title = "播放队列",
      subtitle = "${player.tracks.size} 首 · ${QueuePolicy.repeatLabel(player.repeat)}",
      onBack = actions::back,
      actions = {
        if (player.tracks.isNotEmpty()) {
          TextButton(onClick = { PlayerConnection.clearQueue() }) { Text("清空") }
        }
      },
    )
    if (player.tracks.isEmpty()) {
      MessageBox("播放歌曲后，队列会显示在这里", title = "队列为空")
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
      ) {
        itemsIndexed(player.tracks, key = { _, track -> track.mid }) { index, track ->
          val current = index == player.index
          Surface(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            shape = MaterialTheme.shapes.medium,
            color = if (current) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
          ) {
            TrackRow(
              track = track,
              liked = track.mid in likedMids,
              onPlay = { PlayerConnection.playQueueItem(index) },
              onLike = { },
              highlighted = current,
              trailing = { QueueItemMenu(index, player.tracks.lastIndex) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun QueueItemMenu(index: Int, lastIndex: Int) {
  var expanded by remember { mutableStateOf(false) }
  Box {
    IconButton(onClick = { expanded = true }, modifier = Modifier.size(40.dp)) {
      Icon(Icons.Rounded.MoreVert, contentDescription = "队列操作")
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      DropdownMenuItem(
        text = { Text("上移") },
        leadingIcon = { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null) },
        enabled = index > 0,
        onClick = {
          PlayerConnection.moveQueueItem(index, index - 1)
          expanded = false
        },
      )
      DropdownMenuItem(
        text = { Text("下移") },
        leadingIcon = { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null) },
        enabled = index < lastIndex,
        onClick = {
          PlayerConnection.moveQueueItem(index, index + 1)
          expanded = false
        },
      )
      DropdownMenuItem(
        text = { Text("移除") },
        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
        onClick = {
          PlayerConnection.removeQueueItem(index)
          expanded = false
        },
      )
    }
  }
}
