package com.zqmp.player.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.zqmp.player.data.TrackDto

@Composable
fun Cover(url: String, size: Dp, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(16.dp)) {
  CoverFill(url, modifier.size(size), shape)
}

@Composable
fun CoverFill(
  url: String,
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(20.dp),
  contentScale: ContentScale = ContentScale.Crop,
) {
  Box(
    modifier = modifier
      .clip(shape)
      .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    contentAlignment = Alignment.Center,
  ) {
    if (url.isEmpty()) {
      GeneratedArtwork(Modifier.fillMaxSize(), seed = 1)
    } else {
      AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = contentScale,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
fun GeneratedArtwork(modifier: Modifier = Modifier, seed: Int = 0) {
  val primary = MaterialTheme.colorScheme.primary
  val tertiary = MaterialTheme.colorScheme.tertiary
  val secondary = MaterialTheme.colorScheme.secondary
  val dark = MaterialTheme.colorScheme.inverseSurface
  val primaryContainer = MaterialTheme.colorScheme.primaryContainer
  val tertiaryContainer = MaterialTheme.colorScheme.tertiaryContainer
  Canvas(modifier) {
    val rotation = (seed % 5) * 0.35f
    drawRoundRect(
      brush = Brush.linearGradient(
        colors = listOf(primary.copy(alpha = 0.95f), tertiary.copy(alpha = 0.82f), secondary),
        start = Offset.Zero,
        end = Offset(size.width, size.height),
      ),
      cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.18f),
    )
    drawCircle(
      color = primaryContainer.copy(alpha = 0.78f),
      radius = size.minDimension * (0.30f + (seed % 3) * 0.025f),
      center = Offset(size.width * (0.24f + rotation * 0.08f), size.height * 0.24f),
    )
    drawCircle(
      color = tertiaryContainer.copy(alpha = 0.72f),
      radius = size.minDimension * 0.25f,
      center = Offset(size.width * 0.76f, size.height * 0.70f),
    )
    val wave = Path().apply {
      moveTo(-size.width * 0.05f, size.height * 0.72f)
      cubicTo(
        size.width * 0.22f,
        size.height * (0.36f + rotation * 0.05f),
        size.width * 0.52f,
        size.height * 0.92f,
        size.width * 1.05f,
        size.height * 0.44f,
      )
    }
    drawPath(
      path = wave,
      color = dark.copy(alpha = 0.22f),
      style = androidx.compose.ui.graphics.drawscope.Stroke(
        width = size.minDimension * 0.075f,
        cap = androidx.compose.ui.graphics.StrokeCap.Round,
      ),
    )
  }
}

@Composable
fun ZqmpBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
  Box(
    modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .background(
        Brush.verticalGradient(
          colors = listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
            Color.Transparent,
          ),
          endY = 420f,
        ),
      ),
  ) {
    content()
  }
}

@Composable
fun PageHeader(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  onBack: (() -> Unit)? = null,
  actions: (@Composable () -> Unit)? = null,
) {
  Row(
    modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (onBack != null) {
      FilledTonalIconButton(
        onClick = onBack,
        modifier = Modifier.size(44.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
      ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", modifier = Modifier.size(21.dp))
      }
    }
    Column(Modifier.weight(1f)) {
      Text(
        title,
        style = MaterialTheme.typography.displaySmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (subtitle != null) {
        Text(
          subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    actions?.invoke()
  }
}

@Composable
fun CircleAction(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  containerColor: Color? = null,
) {
  FilledTonalIconButton(
    onClick = onClick,
    modifier = modifier.size(46.dp),
    colors = IconButtonDefaults.filledTonalIconButtonColors(
      containerColor = containerColor ?: MaterialTheme.colorScheme.surfaceContainerHigh,
    ),
  ) {
    Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(21.dp))
  }
}

@Composable
fun TrackRow(
  track: TrackDto,
  liked: Boolean,
  onPlay: () -> Unit,
  onLike: () -> Unit,
  modifier: Modifier = Modifier,
  trailing: (@Composable () -> Unit)? = null,
  highlighted: Boolean = false,
) {
  val background = if (highlighted) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
  Row(
    modifier = modifier
      .fillMaxWidth()
      .background(background, MaterialTheme.shapes.medium)
      .clickable(onClick = onPlay)
      .padding(horizontal = 12.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Cover(track.coverUrl, 52.dp)
    Column(modifier = Modifier.weight(1f)) {
      Text(
        track.displayTitle,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        track.displaySinger.ifEmpty { track.album.name },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (trailing != null) {
      trailing()
    } else {
      IconButton(onClick = onLike, modifier = Modifier.size(40.dp)) {
        Icon(
          if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
          contentDescription = if (liked) "取消喜欢" else "加入喜欢",
          tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
fun SectionHeader(title: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 22.dp, bottom = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      title,
      style = MaterialTheme.typography.titleLarge,
      modifier = Modifier.weight(1f),
    )
    if (actionLabel != null && onAction != null) {
      TextButton(onClick = onAction) { Text(actionLabel) }
    }
  }
}

@Composable
fun PlayAllHeader(count: Int, onPlayAll: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    FilledTonalIconButton(
      onClick = onPlayAll,
      enabled = count > 0,
      modifier = Modifier.size(50.dp),
      colors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ),
    ) {
      Icon(Icons.Filled.PlayArrow, contentDescription = "播放全部", modifier = Modifier.size(25.dp))
    }
    Column {
      Text("播放全部", style = MaterialTheme.typography.titleMedium)
      Text(
        "$count 首歌曲",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
  Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
  }
}

@Composable
fun MessageBox(
  message: String,
  retryLabel: String? = null,
  onRetry: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  title: String? = null,
) {
  Column(
    modifier = modifier.fillMaxSize().padding(28.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier.size(108.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        Icons.Filled.MusicNote,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(44.dp),
      )
    }
    if (title != null) {
      Text(
        title,
        style = MaterialTheme.typography.headlineSmall,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier.padding(top = 20.dp),
      )
    }
    Text(
      message,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = androidx.compose.ui.text.style.TextAlign.Center,
      modifier = Modifier.padding(top = 10.dp),
    )
    if (retryLabel != null && onRetry != null) {
      Button(
        onClick = onRetry,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.padding(top = 20.dp),
      ) {
        Text(retryLabel)
      }
    }
  }
}

@Composable
fun GuestState(
  title: String = "登录，让推荐更懂你",
  message: String = "登录后即可播放音乐、收藏歌曲和同步账号数据。",
  onLogin: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxSize().padding(horizontal = 32.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    GeneratedArtwork(
      modifier = Modifier.size(156.dp).clip(RoundedCornerShape(42.dp)),
      seed = 3,
    )
    Text(
      title,
      style = MaterialTheme.typography.headlineSmall,
      textAlign = androidx.compose.ui.text.style.TextAlign.Center,
      modifier = Modifier.padding(top = 24.dp),
    )
    Text(
      message,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = androidx.compose.ui.text.style.TextAlign.Center,
      modifier = Modifier.padding(top = 10.dp),
    )
    Button(
      onClick = onLogin,
      shape = MaterialTheme.shapes.medium,
      colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
      modifier = Modifier.padding(top = 24.dp),
    ) {
      Text("登录 QQ 音乐")
    }
  }
}

@Composable
fun ContentCard(
  modifier: Modifier = Modifier,
  color: Color? = null,
  content: @Composable () -> Unit,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.large,
    color = color ?: MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column { content() }
  }
}
