package com.zqmp.player.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.Settings
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.core.net.toUri
import androidx.compose.ui.unit.dp
import com.zqmp.player.core.LocalNetworkAccess
import com.zqmp.player.core.Net
import com.zqmp.player.core.Prefs
import com.zqmp.player.data.ApiClient
import com.zqmp.player.data.ApiException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val channelLabels = mapOf(
  "qqmusic" to "QQ 音乐",
  "qq" to "QQ",
  "wechat" to "微信",
)

@Composable
fun LoginScreen(onLoggedIn: () -> Unit, onCancel: (() -> Unit)? = null) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  BackHandler(enabled = onCancel != null) { onCancel?.invoke() }

  var serverUrl by remember { mutableStateOf("") }
  var token by remember { mutableStateOf("") }
  var channels by remember { mutableStateOf(listOf("qqmusic")) }
  var channel by remember { mutableStateOf("qqmusic") }
  var qrKey by remember { mutableStateOf("") }
  var qrImage by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
  var hint by remember { mutableStateOf("填写服务器地址与访问令牌，然后用手机扫码登录。") }
  var error by remember { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }
  var client by remember { mutableStateOf<ApiClient?>(null) }
  var permissionSettings by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    serverUrl = Prefs.serverUrl(context).firstOrNull() ?: ""
    token = Prefs.token(context) ?: ""
  }

  suspend fun connect() {
    error = ""
    val url = serverUrl.trim().trimEnd('/')
    if (!url.startsWith("https://")) {
      error = "服务器地址必须以 https:// 开头"
      return
    }
    if (token.trim().length < 16) {
      error = "访问令牌长度不足"
      return
    }
    busy = true
    client = null
    hint = "正在连接服务器…"
    runCatching {
      val api = ApiClient(context, url, token.trim())
      val channelBody = withContext(Dispatchers.IO) { api.channels() }
      if (channelBody.code == 401) throw ApiException("访问令牌无效或已失效")
      val list = channelBody.data.channels
      client = api
      channels = list.ifEmpty { listOf("qqmusic") }
      if (channel !in channels) channel = channels.first()
      val qr = withContext(Dispatchers.IO) { api.qr(channel) }
      if (!qr.ok || qr.key.isEmpty()) throw IllegalStateException("二维码获取失败")
      qrKey = qr.key
      qrImage = decodeDataUrl(qr.image)
      hint = "请用${channelLabels[channel] ?: channel}扫描二维码"
    }.onFailure {
      error = it.message ?: "连接失败"
      hint = "连接失败，请检查地址、令牌与网络。"
      qrKey = ""
      qrImage = null
    }
    busy = false
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      scope.launch { connect() }
    } else {
      permissionSettings = true
      error = "需要本地网络权限才能连接局域网服务器，请在系统设置中允许。"
      hint = "未获得本地网络访问权限"
    }
  }

  fun startConnect() {
    permissionSettings = false
    error = ""
    val url = serverUrl.trim().trimEnd('/')
    val permission = LocalNetworkAccess.permissionFor(url, Build.VERSION.SDK_INT)
    scope.launch {
      if (permission != null && context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
        permissionLauncher.launch(permission)
      } else {
        connect()
      }
    }
  }

  LaunchedEffect(qrKey, channel) {
    val api = client ?: return@LaunchedEffect
    if (qrKey.isEmpty()) return@LaunchedEffect
    while (true) {
      delay(2500)
      val check = runCatching { withContext(Dispatchers.IO) { api.qrCheck(qrKey) } }.getOrNull()
        ?: continue
      when {
        check.loggedIn || check.code == 803 -> {
          hint = "登录成功"
          val status = runCatching { withContext(Dispatchers.IO) { api.status() } }.getOrNull()
          if (status?.loggedIn != true) {
            error = "扫码成功但无法确认登录状态，请重试"
            hint = "登录状态未确认"
            qrKey = ""
            qrImage = null
            return@LaunchedEffect
          }
          Prefs.setServerUrl(context, serverUrl.trim().trimEnd('/'))
          Prefs.setToken(context, token.trim())
          Prefs.setLoggedIn(context, true)
          Net.invalidate()
          onLoggedIn()
          return@LaunchedEffect
        }
        check.code == 800 -> {
          hint = "二维码已过期，请刷新"
          return@LaunchedEffect
        }
        check.code == 802 -> hint = "已扫码，请在手机上确认登录"
        check.code == 801 -> hint = "等待扫码…"
      }
    }
  }

  DisposableEffect(qrKey) {
    val key = qrKey
    val api = client
    onDispose {
      if (key.isNotEmpty() && api != null) {
        CoroutineScope(Dispatchers.IO).launch { runCatching { api.qrCancel(key) } }
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    if (onCancel != null) {
      TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.Start)) {
        Text("暂不登录")
      }
    }
    GeneratedArtwork(
      modifier = Modifier.size(92.dp).clip(MaterialTheme.shapes.large),
      seed = 2,
    )
    Text("ZQMP", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
    Text(
      "登录，让推荐更懂你",
      style = MaterialTheme.typography.headlineSmall,
      textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
    Text(
      "连接你的服务器，用手机扫码登录 QQ 音乐。",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )

    ContentCard(modifier = Modifier.fillMaxWidth()) {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = serverUrl,
          onValueChange = { serverUrl = it },
          label = { Text("服务器地址") },
          placeholder = { Text("https://192.168.1.10:3201") },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = token,
          onValueChange = { token = it },
          label = { Text("访问令牌") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = { startConnect() },
          enabled = !busy,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(if (busy) "连接中…" else if (qrKey.isEmpty()) "连接并生成二维码" else "重新连接")
        }
      }
    }

    if (qrKey.isNotEmpty()) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        channels.forEach { name ->
          FilterChip(
            selected = channel == name,
            onClick = {
              if (channel != name) {
                channel = name
                qrKey = ""
                qrImage = null
                scope.launch {
                  val api = client ?: return@launch
                  runCatching {
                    busy = true
                    val qr = withContext(Dispatchers.IO) { api.qr(name) }
                    qrKey = qr.key
                    qrImage = decodeDataUrl(qr.image)
                    hint = "请用${channelLabels[name] ?: name}扫描二维码"
                  }.onFailure { error = it.message ?: "二维码获取失败" }
                  busy = false
                }
              }
            },
            label = { Text(channelLabels[name] ?: name) },
            shape = MaterialTheme.shapes.small,
          )
        }
      }
      Surface(
        shape = MaterialTheme.shapes.large,
        color = androidx.compose.ui.graphics.Color.White,
        shadowElevation = 4.dp,
      ) {
        val image = qrImage
        if (image != null) {
          Image(bitmap = image, contentDescription = "登录二维码", modifier = Modifier.size(236.dp).padding(16.dp))
        } else {
          LoadingBox(Modifier.size(236.dp))
        }
      }
      TextButton(onClick = {
        scope.launch {
          val api = client ?: return@launch
          runCatching {
            val qr = withContext(Dispatchers.IO) { api.qr(channel) }
            qrKey = qr.key
            qrImage = decodeDataUrl(qr.image)
            hint = "请用${channelLabels[channel] ?: channel}扫描二维码"
          }.onFailure { error = it.message ?: "刷新失败" }
        }
      }) { Text("刷新二维码") }
    }

    Text(
      hint,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
    if (error.isNotEmpty()) {
      Text(
        error,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
      )
    }
    if (permissionSettings) {
      TextButton(onClick = {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
          .setData("package:${context.packageName}".toUri())
        runCatching { context.startActivity(intent) }
      }) { Text("打开权限设置") }
    }
    Text(
      "凭据只保存在本机 Keystore 与你的服务器，不写入日志。",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
  }
}

private fun decodeDataUrl(dataUrl: String): androidx.compose.ui.graphics.ImageBitmap? {
  if (dataUrl.isEmpty()) return null
  val payload = dataUrl.substringAfter("base64,", dataUrl)
  return runCatching {
    val bytes = Base64.decode(payload, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
  }.getOrNull()
}