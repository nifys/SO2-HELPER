@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.so2helper.app.ui.screens

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.so2helper.app.BuildConfig
import com.so2helper.app.models.CardId
import com.so2helper.app.services.OverlayService
import com.so2helper.app.ui.components.CardHeader
import com.so2helper.app.ui.components.GlowButton
import com.so2helper.app.ui.components.InfoBanner
import com.so2helper.app.ui.components.NeonCard
import com.so2helper.app.ui.components.NeonScrollColumn
import com.so2helper.app.ui.components.OutlineGlowButton
import com.so2helper.app.ui.components.SectionLabel
import com.so2helper.app.ui.components.StatusDot
import com.so2helper.app.ui.components.staggeredEnter
import com.so2helper.app.ui.theme.LocalTeamColors
import com.so2helper.app.ui.theme.So2Ember
import com.so2helper.app.ui.theme.So2Info
import com.so2helper.app.ui.theme.So2Success
import com.so2helper.app.ui.theme.So2TextLow
import com.so2helper.app.ui.theme.So2TextMid
import com.so2helper.app.ui.theme.So2Warning
import com.so2helper.app.viewmodel.MainViewModel

@Composable
fun HomeScreen(vm: MainViewModel, onRequestStart: () -> Unit, onOpenMatch: () -> Unit, onOpenSettings: () -> Unit) {
  val settings by vm.settings.collectAsStateWithLifecycle()
  val match by vm.match.collectAsStateWithLifecycle()
  val running by vm.overlayRunning.collectAsStateWithLifecycle()
  val permission by vm.overlayPermission.collectAsStateWithLifecycle()
  val notifGranted by vm.notificationsGranted.collectAsStateWithLifecycle()
  val hz by vm.displayHz.collectAsStateWithLifecycle()
  val fps by OverlayService.overlayFps.collectAsStateWithLifecycle()
  val primary = MaterialTheme.colorScheme.primary
  val teams = LocalTeamColors.current

  var shown by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { shown = true }
  var confirmNewMatch by remember { mutableStateOf(false) }

  NeonScrollColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Spacer(Modifier.height(4.dp))

      Column(Modifier.fillMaxWidth().staggeredEnter(shown, 0), horizontalAlignment = Alignment.CenterHorizontally) {
        val inf = rememberInfiniteTransition(label = "logo")
        val rotation by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart), label = "ring")
        val pulse by inf.animateFloat(0.7f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse), label = "core")
        Canvas(Modifier.size(110.dp)) {
          val c = Offset(size.width / 2f, size.height / 2f)
          drawCircle(Brush.radialGradient(listOf(primary.copy(alpha = 0.30f * pulse), Color.Transparent), center = c, radius = size.minDimension * 0.55f),
            radius = size.minDimension * 0.55f, center = c)
          rotate(rotation, c) {
            drawCircle(primary.copy(alpha = 0.8f), radius = size.minDimension * 0.42f, center = c,
              style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f))))
          }
          drawCircle(primary, radius = size.minDimension * 0.30f, center = c, style = Stroke(width = 4f))
          val r = size.minDimension * 0.30f
          val gap = r * 0.35f
          val ext = r * 1.28f
          drawLine(Color.White, Offset(c.x, c.y - ext), Offset(c.x, c.y - gap), 4f, StrokeCap.Round)
          drawLine(Color.White, Offset(c.x, c.y + gap), Offset(c.x, c.y + ext), 4f, StrokeCap.Round)
          drawLine(Color.White, Offset(c.x - ext, c.y), Offset(c.x - gap, c.y), 4f, StrokeCap.Round)
          drawLine(Color.White, Offset(c.x + gap, c.y), Offset(c.x + ext, c.y), 4f, StrokeCap.Round)
          drawCircle(primary, radius = 6f * pulse + 3f, center = c)
        }
        Spacer(Modifier.height(8.dp))
        Text("SO2 HELPER", style = TextStyle(brush = Brush.linearGradient(listOf(primary, So2Ember, primary)),
          fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp))
        Text("COMPANION · STANDOFF 2", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace,
          letterSpacing = 3.sp, color = So2TextMid)
      }

      NeonCard(Modifier.staggeredEnter(shown, 1)) {
        CardHeader(Icons.Rounded.CheckCircle, "Статус системы")
        Row(verticalAlignment = Alignment.CenterVertically) {
          val dotColor = when { running -> So2Success; permission -> So2TextMid; else -> So2Warning }
          StatusDot(dotColor, pulsing = running)
          Spacer(Modifier.width(10.dp))
          Text(when { running -> "Панель активна"; permission -> "Готов к запуску"; else -> "Нет разрешения на оверлей" },
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PermissionChip("Overlay", permission)
          PermissionChip("Уведомления", notifGranted)
        }
        Spacer(Modifier.height(8.dp))
        Text("Android ${Build.VERSION.RELEASE} · SDK ${Build.VERSION.SDK_INT}" +
          (if (hz > 0) " · экран $hz Гц" else "") + (if (running && fps > 0) " · система $fps fps" else ""),
          style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = So2TextMid)
        if (running) {
          Spacer(Modifier.height(8.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text("T", color = teams.t, fontWeight = FontWeight.ExtraBold)
            Text("  ${match.scoreT} : ${match.scoreCT}  ", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            Text("CT", color = teams.ct, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(10.dp))
            Text("Раунд ${match.roundNumber}", style = MaterialTheme.typography.bodySmall, color = So2TextMid)
          }
        }
      }

      Column(Modifier.staggeredEnter(shown, 2), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlowButton(if (running) "ПАНЕЛЬ ЗАПУЩЕНА" else "ЗАПУСТИТЬ ПАНЕЛЬ", Icons.Rounded.PlayArrow, onRequestStart, enabled = !running)
        OutlineGlowButton("ОСТАНОВИТЬ", Icons.Rounded.Stop, vm::stopOverlayService, enabled = running)
      }

      Column(Modifier.staggeredEnter(shown, 3), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("Быстрые действия")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          MiniAction(Icons.Rounded.Launch, "Standoff 2", "Запустить игру", Modifier.weight(1f), vm::launchGame)
          MiniAction(Icons.Rounded.Groups, "Данные матча", "Счёт · игроки", Modifier.weight(1f), onOpenMatch)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          MiniAction(Icons.Rounded.Tune, "Настройки", "Панель · тема", Modifier.weight(1f), onOpenSettings)
          MiniAction(Icons.Rounded.RestartAlt, "Новый матч", "Сбросить данные", Modifier.weight(1f)) { confirmNewMatch = true }
        }
      }

      NeonCard(Modifier.staggeredEnter(shown, 4)) {
        CardHeader(Icons.Rounded.Tune, "Блоки плавающей панели")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          CardId.entries.forEach { id ->
            FilterChip(
              selected = settings.isVisible(id), onClick = { vm.toggleCard(id) },
              label = { Text(id.label, style = MaterialTheme.typography.labelMedium) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
              )
            )
          }
        }
        Spacer(Modifier.height(6.dp))
        Text("Скрытые блоки не показываются в плавающей панели. Изменения применяются мгновенно.",
          style = MaterialTheme.typography.bodySmall, color = So2TextMid)
      }

      InfoBanner("Приложение не внедряется в игру, не читает её память и не обходит защиту. Все данные — ручной ввод или официальные источники; при их отсутствии показывается «Нет данных».",
        So2Info, Modifier.staggeredEnter(shown, 5))

      NeonCard(Modifier.staggeredEnter(shown, 6), glow = false) {
        Text("SO2 HELPER v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
          style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("Kotlin · Jetpack Compose · Material 3 · MVVM\nСовместимость: Android 10–16 (API 29–36)",
          style = MaterialTheme.typography.bodySmall, color = So2TextMid)
      }
      Spacer(Modifier.height(12.dp))
    }
  }

  if (confirmNewMatch) {
    AlertDialog(
      onDismissRequest = { confirmNewMatch = false },
      icon = { Icon(Icons.Rounded.RestartAlt, null) },
      title = { Text("Начать новый матч?") },
      text = { Text("Счёт, игроки, бомба и таймеры будут сброшены. Настройки интерфейса сохранятся.") },
      confirmButton = { TextButton(onClick = { vm.newMatch(); confirmNewMatch = false }) { Text("Сбросить") } },
      dismissButton = { TextButton(onClick = { confirmNewMatch = false }) { Text("Отмена") } }
    )
  }
}

@Composable
private fun PermissionChip(label: String, granted: Boolean) {
  val color = if (granted) So2Success else So2Warning
  Surface(shape = RoundedCornerShape(10.dp), color = color.copy(alpha = 0.10f), border = BorderStroke(1.dp, color.copy(alpha = 0.4f))) {
    Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
      Icon(if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Lock, null, tint = color, modifier = Modifier.size(13.dp))
      Spacer(Modifier.width(6.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun MiniAction(icon: ImageVector, title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
  Surface(
    modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
  ) {
    Column(Modifier.padding(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, null, tint = So2TextLow, modifier = Modifier.size(16.dp))
      }
      Spacer(Modifier.height(8.dp))
      Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = So2TextMid)
    }
  }
}
