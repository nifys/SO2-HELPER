package com.so2helper.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.so2helper.app.models.AccentTheme
import com.so2helper.app.models.CardId
import com.so2helper.app.ui.components.CardHeader
import com.so2helper.app.ui.components.InfoBanner
import com.so2helper.app.ui.components.NeonCard
import com.so2helper.app.ui.components.NeonScrollColumn
import com.so2helper.app.ui.components.NeonSliderRow
import com.so2helper.app.ui.components.NeonSwitchRow
import com.so2helper.app.ui.components.OutlineGlowButton
import com.so2helper.app.ui.theme.So2Info
import com.so2helper.app.viewmodel.MainViewModel

@Composable
fun SettingsScreen(vm: MainViewModel, onRequestStart: () -> Unit) {
  val settings by vm.settings.collectAsStateWithLifecycle()
  val running by vm.overlayRunning.collectAsStateWithLifecycle()
  var confirmReset by remember { mutableStateOf(false) }

  NeonScrollColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Spacer(Modifier.height(4.dp))
      Text("НАСТРОЙКИ", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)

      NeonCard {
        CardHeader(Icons.Rounded.Tune, "Плавающее меню")
        NeonSwitchRow(Icons.Rounded.PictureInPicture, "Плавающая кнопка", "Foreground-сервис с кнопкой и панелью поверх экрана",
          checked = running, onCheckedChange = { if (it) onRequestStart() else vm.stopOverlayService() })
        NeonSliderRow(Icons.Rounded.AspectRatio, "Размер панели", "${(settings.panelScale * 100).toInt()}%", settings.panelScale, 0.7f..1.5f) { v -> vm.updateSettings { it.copy(panelScale = v) } }
        NeonSliderRow(Icons.Rounded.Visibility, "Прозрачность", "${(settings.overlayAlpha * 100).toInt()}%", settings.overlayAlpha, 0.3f..1f) { v -> vm.updateSettings { it.copy(overlayAlpha = v) } }
        NeonSwitchRow(Icons.Rounded.Launch, "Автозапуск панели", "Запускать при открытии приложения, если разрешение выдано",
          checked = settings.autoStart, onCheckedChange = { b -> vm.updateSettings { it.copy(autoStart = b) } })
      }

      NeonCard {
        CardHeader(Icons.Rounded.Palette, "Оформление")
        Text("Цветовая тема", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          AccentTheme.entries.forEach { theme ->
            val selected = settings.accent == theme && !settings.highContrast
            Box(Modifier.size(36.dp).clip(CircleShape).background(theme.color)
              .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.25f), CircleShape)
              .clickable { vm.updateSettings { it.copy(accent = theme, highContrast = false) } })
          }
        }
        Spacer(Modifier.height(6.dp))
        Text("Акцент: ${if (settings.highContrast) "жёлтый (высокий контраст)" else settings.accent.label}",
          style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        NeonSliderRow(Icons.Rounded.FormatSize, "Размер шрифта", "${(settings.fontScale * 100).toInt()}%", settings.fontScale, 0.85f..1.5f) { v -> vm.updateSettings { it.copy(fontScale = v) } }
        NeonSwitchRow(Icons.Rounded.InvertColors, "Повышенная контрастность", "Чёрный фон, белые границы, жёлтый акцент",
          checked = settings.highContrast, onCheckedChange = { b -> vm.updateSettings { it.copy(highContrast = b) } })
      }

      NeonCard {
        CardHeader(Icons.Rounded.NotificationsActive, "Уведомления")
        NeonSwitchRow(Icons.Rounded.Vibration, "Вибрация событий", "Бомба, конец раунда, обезвреживание",
          checked = settings.vibration, onCheckedChange = { b -> vm.updateSettings { it.copy(vibration = b) } })
        NeonSwitchRow(Icons.Rounded.NotificationsActive, "Визуальные уведомления", "Вспышка рамки и баннер события в панели",
          checked = settings.visualFlash, onCheckedChange = { b -> vm.updateSettings { it.copy(visualFlash = b) } })
      }

      NeonCard {
        CardHeader(Icons.Rounded.AccessibilityNew, "Доступность")
        Text("Быстрые пресеты для слабовидящих: крупная панель и увеличенный текст.",
          style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(Triple("Стандарт", 1f, 1f), Triple("Крупный", 1.15f, 1.15f), Triple("Очень крупный", 1.3f, 1.3f)).forEach { (label, scale, font) ->
            OutlinedButton(onClick = { vm.updateSettings { it.copy(panelScale = scale, fontScale = font) } }, modifier = Modifier.weight(1f)) {
              Text(label, style = MaterialTheme.typography.labelMedium)
            }
          }
        }
        Spacer(Modifier.height(8.dp))
        NeonSwitchRow(Icons.Rounded.VisibilityOff, "Индикация противников (API)",
          "Недоступно: официальный API не предоставлен. ESP и Wallhack не реализуются.",
          checked = false, enabled = false, onCheckedChange = null)
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
          Spacer(Modifier.size(6.dp))
          Text("Статистика читается моноширинным шрифтом; команды всегда подписаны текстом, не только цветом.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }

      NeonCard {
        CardHeader(Icons.Rounded.Layers, "Карточки панели")
        val icons: Map<CardId, ImageVector> = mapOf(
          CardId.FPS to Icons.Rounded.Speed, CardId.TIMER to Icons.Rounded.Timer,
          CardId.SCORE to Icons.Rounded.EmojiEvents, CardId.PLAYERS to Icons.Rounded.Groups,
          CardId.BOMB to Icons.Rounded.LocalFireDepartment, CardId.DEFUSER to Icons.Rounded.Handyman,
          CardId.WEAPON to Icons.Rounded.Bolt
        )
        CardId.entries.forEach { id ->
          NeonSwitchRow(icons.getValue(id), id.label, checked = settings.isVisible(id),
            onCheckedChange = { visible -> vm.setCardVisible(id, visible) })
        }
      }

      InfoBanner("Все настройки сохраняются в DataStore и восстанавливаются после перезапуска приложения.", So2Info)
      OutlineGlowButton("СБРОСИТЬ НАСТРОЙКИ", Icons.Rounded.RestartAlt, { confirmReset = true })
      Spacer(Modifier.height(16.dp))
    }
  }

  if (confirmReset) {
    AlertDialog(
      onDismissRequest = { confirmReset = false },
      icon = { Icon(Icons.Rounded.RestartAlt, null) },
      title = { Text("Сбросить все настройки?") },
      text = { Text("Тема, размеры, прозрачность, карточки и длительности таймеров вернутся к значениям по умолчанию.") },
      confirmButton = { TextButton(onClick = { vm.resetSettings(); confirmReset = false }) { Text("Сбросить") } },
      dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Отмена") } }
    )
  }
}
