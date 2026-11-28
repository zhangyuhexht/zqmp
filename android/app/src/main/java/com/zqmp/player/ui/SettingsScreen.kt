package com.zqmp.player.ui

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.zqmp.player.core.Net
import com.zqmp.player.core.Prefs
import com.zqmp.player.data.AppState
import com.zqmp.player.playback.PlayerConnection
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(actions: ScreenNav) {
  val context = LocalContext.current
  val repo = actions.repo
  val scope = rememberCoroutineScope()
  val themeMode by Prefs.themeMode(context).collectAsState(initial = "SYSTEM")
  val dynamicColor by Prefs.dynamicColor(context).collectAsState(initial = true)
  val loggedIn by AppState.loggedIn.collectAsState()
  var showLogoutDialog by remember { mutableStateOf(false) }

  if (showLogoutDialog) {
    AlertDialog(
      onDismissRequest = { showLogoutDialog = false },
      title = { Text("退出登录？") },
      text = { Text("退出后将清除本地账号缓存和播放队列，并切换为游客模式。你仍可从 QQ 音乐重新登录。") },
      confirmButton = {
        TextButton(onClick = {
          showLogoutDialog = false
          scope.launch {
            repo.logout()
            PlayerConnection.clearQueue()
            AppState.sessionExpired.value = false
            AppState.connectionError.value = null
            Net.invalidate()
            UiMessage.text.value = "已退出登录，当前为游客模式"
          }
        }) { Text("退出登录") }
      },
      dismissButton = {
        TextButton(onClick = { showLogoutDialog = false }) { Text("取消") }
      },
    )
  }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp).padding(bottom = 24.dp),
  ) {
    PageHeader(title = "设置")

    SettingsGroup(title = "账号") {
      Column(Modifier.padding(20.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Icon(
              if (loggedIn) Icons.AutoMirrored.Rounded.Logout else Icons.AutoMirrored.Rounded.Login,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(44.dp).padding(11.dp),
            )
          }
          Column {
            Text(
              if (loggedIn) "已登录 QQ 音乐" else "当前为游客模式",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              if (loggedIn) "账号数据仅通过你的服务器同步" else "登录后即可播放、收藏和同步账号",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(top = 3.dp),
            )
          }
        }
        Button(
          onClick = {
            if (loggedIn) showLogoutDialog = true
            else actions.login()
          },
          modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
          shape = MaterialTheme.shapes.medium,
        ) {
          Text(if (loggedIn) "退出登录" else "登录 QQ 音乐")
        }
      }
    }

    SettingsGroup(title = "外观") {
      Text(
        "主题",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 12.dp),
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf("SYSTEM" to "跟随系统", "LIGHT" to "浅色", "DARK" to "深色").forEach { (value, label) ->
          FilterChip(
            selected = themeMode == value,
            onClick = { scope.launch { Prefs.setThemeMode(context, value) } },
            label = { Text(label) },
            shape = MaterialTheme.shapes.small,
          )
        }
      }
      SettingSwitchRow(
        icon = Icons.Rounded.Palette,
        title = "动态色彩",
        subtitle = if (Build.VERSION.SDK_INT >= 31) "使用系统壁纸取色" else "当前系统不支持，使用品牌色",
        checked = dynamicColor && Build.VERSION.SDK_INT >= 31,
        enabled = Build.VERSION.SDK_INT >= 31,
        onCheckedChange = { scope.launch { Prefs.setDynamicColor(context, it) } },
      )
    }

    SettingsGroup(title = "通知与后台") {
      SettingRow(
        icon = Icons.Rounded.Notifications,
        title = "通知权限",
        subtitle = "用于显示媒体播放通知",
        onClick = {
          val intent = if (Build.VERSION.SDK_INT >= 33) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
          } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
              .setData(android.net.Uri.parse("package:${context.packageName}"))
          }
          runCatching { context.startActivity(intent) }
            .onFailure { UiMessage.text.value = "无法打开系统设置" }
        },
      )
      SettingRow(
        icon = Icons.Rounded.BatteryFull,
        title = "允许后台播放",
        subtitle = "在系统电池优化页面将 ZQMP 设为不受限制",
        onClick = {
          runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
            .onFailure { UiMessage.text.value = "无法打开电池优化设置" }
        },
      )
    }

    SettingsGroup(title = "数据") {
      SettingRow(
        icon = Icons.Rounded.Delete,
        title = "清除元数据缓存",
        subtitle = "保留登录凭据与播放队列，仅清除歌曲和歌单缓存",
        onClick = {
          scope.launch {
            repo.clearCache()
            UiMessage.text.value = "缓存已清除"
          }
        },
      )
    }

    SettingsGroup(title = "关于") {
      Row(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Icon(
            Icons.Rounded.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(44.dp).padding(11.dp),
          )
        }
        Column(Modifier.weight(1f)) {
          Text("ZQMP", style = MaterialTheme.typography.titleMedium)
          Text(
            "版本 1.1.7 · 个人 QQ 音乐播放器",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 3.dp),
          )
        }
      }
      Text(
        "仅播放当前账号有权限的内容，不绕过会员、付费或地区限制。",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
      )
    }
  }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
  Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
    Text(
      title,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
    )
    ContentCard(Modifier.fillMaxWidth()) { content() }
  }
}

@Composable
private fun SettingIcon(icon: ImageVector) {
  Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
    Icon(
      icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onPrimaryContainer,
      modifier = Modifier.size(40.dp).padding(10.dp),
    )
  }
}

@Composable
private fun SettingRow(
  icon: ImageVector,
  title: String,
  subtitle: String? = null,
  onClick: (() -> Unit)? = null,
) {
  Row(
    modifier = Modifier.fillMaxWidth()
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .padding(horizontal = 18.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    SettingIcon(icon)
    Column(Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      if (subtitle != null) {
        Text(
          subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 3.dp),
        )
      }
    }
    if (onClick != null) {
      Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun SettingSwitchRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  enabled: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    SettingIcon(icon)
    Column(Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(
        subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 3.dp),
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
  }
}
