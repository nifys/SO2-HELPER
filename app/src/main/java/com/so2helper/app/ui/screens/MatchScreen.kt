package com.so2helper.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.so2helper.app.models.BombPhase
import com.so2helper.app.models.DefuserStatus
import com.so2helper.app.models.PlayerStat
import com.so2helper.app.models.Team
import com.so2helper.app.ui.components.CardHeader
import com.so2helper.app.ui.components.EmptyData
import com.so2helper.app.ui.components.InfoBanner
import com.so2helper.app.ui.components.MiniIconBtn
import com.so2helper.app.ui.components.NeonCard
import com.so2helper.app.ui.components.NeonScrollColumn
import com.so2helper.app.ui.components.NeonSwitchRow
import com.so2helper.app.ui.components.PanelBtn
import com.so2helper.app.ui.components.Stepper
import com.so2helper.app.ui.components.StringChips
import com.so2helper.app.ui.theme.LocalTeamColors
import com.so2helper.app.ui.theme.So2Danger
import com.so2helper.app.ui.theme.So2Info
import com.so2helper.app.ui.theme.So2Success
import com.so2helper.app.ui.theme.So2Surface2
import com.so2helper.app.ui.theme.So2TextLow
import com.so2helper.app.ui.theme.So2TextMid
import com.so2helper.app.ui.theme.So2Warning
import com.so2helper.app.utils.Utils
import com.so2helper.app.viewmodel.MainViewModel

@Composable
fun MatchScreen(vm: MainViewModel) {
  val match by vm.match.collectAsStateWithLifecycle()
  val settings by vm.settings.collectAsStateWithLifecycle()
  val teams = LocalTeamColors.current
  var sortByKills by rememberSaveable { mutableStateOf(true) }
  var editing by remember { mutableStateOf<PlayerStat?>(null) }
  var showDialog by remember { mutableStateOf(false) }

  NeonScrollColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Spacer(Modifier.height(4.dp))
      Text("ДАННЫЕ МАТЧА", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
      InfoBanner("Ручной источник: у Standoff 2 нет публичного официального API. Вводите счёт, игроков и оружие сами, а таймеры используйте как инструменты. Всё мгновенно появляется в плавающей панели.", So2Info)

      NeonCard {
        CardHeader(Icons.Rounded.EmojiEvents, "Счёт команд", trailing = {
          Text("Раунд ${match.roundNumber}", style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace, color = So2TextMid)
        })
        Row(verticalAlignment = Alignment.CenterVertically) {
          TeamPanel(Team.T, match.scoreT, teams.t, match.leader == Team.T, Modifier.weight(1f), { vm.addScore(Team.T, -1) }, { vm.addScore(Team.T, 1) })
          Text(":", fontSize = 30.sp, fontWeight = FontWeight.Black, color = So2TextMid, modifier = Modifier.padding(horizontal = 8.dp))
          TeamPanel(Team.CT, match.scoreCT, teams.ct, match.leader == Team.CT, Modifier.weight(1f), { vm.addScore(Team.CT, -1) }, { vm.addScore(Team.CT, 1) })
        }
        if (match.leader != null) {
          Spacer(Modifier.height(6.dp))
          Text("Лидирует: ${match.leader.label}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
            color = if (match.leader == Team.T) teams.t else teams.ct, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PanelBtn("Поменять", Icons.Rounded.SwapHoriz, So2Info, true, vm::swapScores)
          PanelBtn("Сброс счёта", Icons.Rounded.RestartAlt, So2TextMid, true, vm::resetScores)
        }
      }

      NeonCard {
        CardHeader(Icons.Rounded.Timer, "Таймер раунда")
        Text(Utils.formatClock(match.round.remainingMs), fontSize = 44.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
          color = if (match.round.running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        LinearProgressIndicator(
          progress = { if (match.round.durationMs > 0) (match.round.remainingMs.toFloat() / match.round.durationMs).coerceIn(0f, 1f) else 0f },
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), color = MaterialTheme.colorScheme.primary, trackColor = So2Surface2)
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text("Длительность", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
          Stepper(Utils.formatClock(settings.roundDurationSec * 1000L),
            { vm.updateSettings { it.copy(roundDurationSec = (it.roundDurationSec - 5).coerceAtLeast(30)) } },
            { vm.updateSettings { it.copy(roundDurationSec = (it.roundDurationSec + 5).coerceAtMost(300)) } })
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PanelBtn(if (match.round.running) "Пауза" else "Старт",
            if (match.round.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            MaterialTheme.colorScheme.primary, true, vm::toggleRound)
          PanelBtn("Сброс", Icons.Rounded.RestartAlt, So2TextMid, true, vm::resetRound)
        }
      }

      NeonCard {
        CardHeader(Icons.Rounded.LocalFireDepartment, "Бомба")
        val (label, color) = when (match.bomb.phase) {
          BombPhase.IDLE -> "Не установлена" to So2TextMid
          BombPhase.PLANTED -> "Установлена" to So2Danger
          BombPhase.DEFUSING -> "Обезвреживание" to So2Warning
          BombPhase.DEFUSED -> "Обезврежена" to So2Success
          BombPhase.EXPLODED -> "Взрыв" to So2Danger
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color, modifier = Modifier.weight(1f))
          if (match.bombActive) Text(Utils.formatTenths(match.bomb.remainingMs) + " с",
            fontSize = 30.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = So2Danger)
        }
        if (match.bomb.phase == BombPhase.DEFUSING) {
          val total = if (match.defuserKit) match.defuseKitMs else match.defuseMs
          LinearProgressIndicator(
            progress = { if (total > 0) (match.bomb.defuseRemainingMs.toFloat() / total).coerceIn(0f, 1f) else 0f },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), color = So2Warning, trackColor = So2Surface2)
        }
        Spacer(Modifier.height(8.dp))
        DurationRow("Таймер бомбы", "${settings.bombDurationSec} с",
          { vm.updateSettings { it.copy(bombDurationSec = (it.bombDurationSec - 5).coerceAtLeast(20)) } },
          { vm.updateSettings { it.copy(bombDurationSec = (it.bombDurationSec + 5).coerceAtMost(90)) } })
        DurationRow("Обезвреживание", "${settings.defuseSec} с",
          { vm.updateSettings { it.copy(defuseSec = (it.defuseSec - 1).coerceAtLeast(3)) } },
          { vm.updateSettings { it.copy(defuseSec = (it.defuseSec + 1).coerceAtMost(20)) } })
        DurationRow("С набором сапёра", "${settings.defuseKitSec} с",
          { vm.updateSettings { it.copy(defuseKitSec = (it.defuseKitSec - 1).coerceAtLeast(2)) } },
          { vm.updateSettings { it.copy(defuseKitSec = (it.defuseKitSec + 1).coerceAtMost(15)) } })
        NeonSwitchRow(Icons.Rounded.Handyman, "Набор сапёра", "Ускоряет обезвреживание (применяется при старте дефьюза)",
          checked = match.defuserKit, onCheckedChange = vm::setDefuserKit)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PanelBtn("Установить", Icons.Rounded.LocalFireDepartment, So2Danger, !match.bombActive, vm::plantBomb)
          PanelBtn("Обезвреживать", Icons.Rounded.Handyman, So2Warning, match.bomb.phase == BombPhase.PLANTED, vm::startDefuse)
          PanelBtn("Сброс", Icons.Rounded.RestartAlt, So2TextMid, true, vm::resetBomb)
        }
      }

      NeonCard {
        CardHeader(Icons.Rounded.Handyman, "Дефьюзер")
        StringChips(DefuserStatus.entries.map { it.label }, DefuserStatus.entries.indexOf(match.defuser)) { i -> vm.setDefuser(DefuserStatus.entries[i]) }
        Spacer(Modifier.height(6.dp))
        Text("Официальный источник не предоставляет эти данные — отметьте наличие вручную.", style = MaterialTheme.typography.bodySmall, color = So2TextMid)
      }

      NeonCard {
        CardHeader(Icons.Rounded.Bolt, "Оружие")
        OutlinedTextField(value = match.weapon, onValueChange = vm::setWeapon, modifier = Modifier.fillMaxWidth(),
          singleLine = true, label = { Text("Текущее оружие") }, placeholder = { Text("AKR, M4, AWM…") })
        Spacer(Modifier.height(6.dp))
        Text("Ручной ввод: официальная интеграция с игрой отсутствует. Пустое поле = «Нет данных».", style = MaterialTheme.typography.bodySmall, color = So2TextMid)
      }

      NeonCard {
        CardHeader(Icons.Rounded.Groups, "Игроки", trailing = {
          FilterChip(selected = sortByKills, onClick = { sortByKills = !sortByKills },
            label = { Text("По убийствам", style = MaterialTheme.typography.labelSmall) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer))
        })
        if (match.players.isEmpty()) EmptyData("Нет данных — добавьте игроков кнопкой ниже")
        else {
          Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            Text("Игрок", style = MaterialTheme.typography.labelSmall, color = So2TextLow, modifier = Modifier.weight(1f))
            listOf("K", "D", "A").forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = So2TextLow, modifier = Modifier.width(28.dp), textAlign = TextAlign.End) }
            Spacer(Modifier.width(76.dp))
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          val sorted = if (sortByKills) match.players.sortedByDescending { it.kills } else match.players.sortedWith(compareBy({ it.team.ordinal }, { it.nickname }))
          val mvp = match.players.maxByOrNull { it.kills }?.takeIf { it.kills > 0 }?.id
          sorted.forEach { p ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
              Box(Modifier.size(8.dp).clip(CircleShape).background(if (p.team == Team.T) teams.t else teams.ct))
              Spacer(Modifier.width(8.dp))
              Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(p.nickname, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                  if (p.id == mvp) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.EmojiEvents, "MVP", tint = So2Warning, modifier = Modifier.size(13.dp))
                  }
                }
                Text(p.team.label, style = MaterialTheme.typography.labelSmall, color = So2TextLow)
              }
              listOf(p.kills, p.deaths, p.assists).forEach { v ->
                Text(v.toString(), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
                  style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(28.dp), textAlign = TextAlign.End)
              }
              Spacer(Modifier.width(8.dp))
              MiniIconBtn(Icons.Rounded.Edit, { editing = p; showDialog = true }, size = 30, tint = So2Info)
              Spacer(Modifier.width(6.dp))
              MiniIconBtn(Icons.Rounded.DeleteOutline, { vm.deletePlayer(p.id) }, size = 30, tint = So2Danger)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          }
        }
        Spacer(Modifier.height(10.dp))
        PanelBtn("Добавить игрока", Icons.Rounded.Add, MaterialTheme.colorScheme.primary, true) { editing = null; showDialog = true }
      }
      Spacer(Modifier.height(16.dp))
    }
  }

  if (showDialog) {
    PlayerDialog(initial = editing, newId = { vm.newPlayerId() }, onDismiss = { showDialog = false }, onSave = { vm.upsertPlayer(it); showDialog = false })
  }
}

@Composable
private fun TeamPanel(team: Team, score: Int, color: Color, leading: Boolean, modifier: Modifier, onMinus: () -> Unit, onPlus: () -> Unit) {
  Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Text(team.short, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = color)
    Text(team.label, style = MaterialTheme.typography.labelSmall, color = So2TextMid)
    Text(score.toString(), fontSize = 42.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
      color = if (leading) color else MaterialTheme.colorScheme.onSurface)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      MiniIconBtn(Icons.Rounded.Remove, onMinus, tint = color)
      MiniIconBtn(Icons.Rounded.Add, onPlus, tint = color)
    }
  }
}

@Composable
private fun DurationRow(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
  Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    Stepper(value, onMinus, onPlus)
  }
}

@Composable
private fun PlayerDialog(initial: PlayerStat?, newId: () -> String, onDismiss: () -> Unit, onSave: (PlayerStat) -> Unit) {
  var nickname by remember(initial) { mutableStateOf(initial?.nickname ?: "") }
  var team by remember(initial) { mutableStateOf(initial?.team ?: Team.T) }
  var kills by remember(initial) { mutableStateOf(initial?.kills?.toString() ?: "0") }
  var deaths by remember(initial) { mutableStateOf(initial?.deaths?.toString() ?: "0") }
  var assists by remember(initial) { mutableStateOf(initial?.assists?.toString() ?: "0") }
  val teams = LocalTeamColors.current
  val valid = nickname.isNotBlank()

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.Rounded.Groups, null) },
    title = { Text(if (initial == null) "Новый игрок" else "Изменить игрока") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = nickname, onValueChange = { nickname = it.take(24) }, singleLine = true,
          label = { Text("Никнейм") }, isError = !valid, supportingText = { if (!valid) Text("Введите никнейм") })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Team.entries.forEach { t ->
            FilterChip(selected = team == t, onClick = { team = t },
              label = { Text(t.label, style = MaterialTheme.typography.labelMedium) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = (if (t == Team.T) teams.t else teams.ct).copy(alpha = 0.2f),
                selectedLabelColor = if (t == Team.T) teams.t else teams.ct))
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(
            Triple("K", kills) { v: String -> kills = v },
            Triple("D", deaths) { v: String -> deaths = v },
            Triple("A", assists) { v: String -> assists = v }
          ).forEach { (label, value, setter) ->
            OutlinedTextField(value = value, onValueChange = { setter(it.filter(Char::isDigit).take(3)) },
              singleLine = true, label = { Text(label) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
          }
        }
      }
    },
    confirmButton = {
      TextButton(enabled = valid, onClick = {
        onSave(PlayerStat(id = initial?.id ?: newId(), nickname = nickname.trim(), team = team,
          kills = kills.toIntOrNull() ?: 0, deaths = deaths.toIntOrNull() ?: 0, assists = assists.toIntOrNull() ?: 0))
      }) { Text("Сохранить") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
  )
}
