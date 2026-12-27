package com.so2helper.app.ui.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.so2helper.app.models.AppSettings
import com.so2helper.app.models.BombPhase
import com.so2helper.app.models.CardId
import com.so2helper.app.models.DefuserStatus
import com.so2helper.app.models.EventKind
import com.so2helper.app.models.MatchEvent
import com.so2helper.app.models.MatchState
import com.so2helper.app.models.Team
import com.so2helper.app.ui.components.EmptyData
import com.so2helper.app.ui.components.MiniIconBtn
import com.so2helper.app.ui.components.NeonScrollColumn
import com.so2helper.app.ui.components.StatusDot
import com.so2helper.app.ui.theme.LocalHighContrast
import com.so2helper.app.ui.theme.LocalTeamColors
import com.so2helper.app.ui.theme.So2Danger
import com.so2helper.app.ui.theme.So2Info
import com.so2helper.app.ui.theme.So2Success
import com.so2helper.app.ui.theme.So2Surface2
import com.so2helper.app.ui.theme.So2TextLow
import com.so2helper.app.ui.theme.So2TextMid
import com.so2helper.app.ui.theme.So2Warning
import com.so2helper.app.utils.Utils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow

interface OverlayActions {
  fun toggleRound(); fun resetRound(); fun plantBomb(); fun defuseBomb(); fun resetBomb()
  fun addScore(team: Team, delta: Int)
  fun setScale(value: Float); fun setAlpha(value: Float)
  fun collapse(); fun stop()
}

internal fun EventKind.uiColor(): Color = when (this) {
  EventKind.INFO -> So2Info
  EventKind.SUCCESS -> So2Success
  EventKind.WARNING -> So2Warning
  EventKind.DANGER -> So2Danger
}

@Composable
private fun CrosshairMark(sizeDp: Int, color: Color) {
  Canvas(Modifier.size(sizeDp.dp)) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = size.minDimension * 0.34f
    val w = size.minDimension * 0.08f
    drawCircle(color, radius = r, center = c, style = Stroke(width = w))
    val gap = r * 0.35f
    val len = r * 0.85f
    drawLine(Color.White, Offset(c.x, c.y - r - len * 0.3f), Offset(c.x, c.y - gap), w, StrokeCap.Round)
    drawLine(Color.White, Offset(c.x, c.y + gap), Offset(c.x, c.y + r + len * 0.3f), w, StrokeCap.Round)
    drawLine(Color.White, Offset(c.x - r - len * 0.3f, c.y), Offset(c.x - gap, c.y), w, StrokeCap.Round)
    drawLine(Color.White, Offset(c.x + gap, c.y), Offset(c.x + r + len * 0.3f, c.y), w, StrokeCap.Round)
    drawCircle(color, radius = w * 0.9f, center = c)
  }
}

@Composable
fun BubbleContent(alpha: Float) {
  val primary = MaterialTheme.colorScheme.primary
  val inf = rememberInfiniteTransition(label = "bubble")
  val pulse by inf.animateFloat(0.55f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse), label = "pulse")
  Box(
    Modifier.size(54.dp).alpha(alpha.coerceIn(0.35f, 1f))
      .drawBehind {
        drawCircle(Brush.radialGradient(listOf(primary.copy(alpha = 0.35f * pulse), Color.Transparent), radius = size.minDimension * 0.85f))
      }
      .clip(CircleShape).background(Color(0xF0101218)).border(1.5.dp, primary.copy(alpha = 0.85f), CircleShape),
    contentAlignment = Alignment.Center
  ) { CrosshairMark(28, primary) }
}

@Composable
private fun PanelCard(icon: ImageVector, title: String, content: @Composable () -> Unit) {
  Surface(
    shape = RoundedCornerShape(14.dp), color = So2Surface2,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)), modifier = Modifier.fillMaxWidth()
  ) {
    Column(Modifier.padding(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, letterSpacing = 1.4.sp,
          fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Spacer(Modifier.height(6.dp))
      content()
    }
  }
}

@Composable
private fun PanelTextBtn(label: String, color: Color, enabled: Boolean, onClick: () -> Unit) {
  val c = if (enabled) color else So2TextLow
  Box(
    Modifier.clip(RoundedCornerShape(9.dp)).border(1.dp, c.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
      .background(c.copy(alpha = 0.10f)).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp)
  ) { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c) }
}

@Composable
private fun DataRow(label: String, value: String, valueColor: Color) {
  Row(Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
    Text(label, fontSize = 12.sp, color = So2TextMid, modifier = Modifier.weight(1f))
    Text(value, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = valueColor)
  }
}

@Composable
fun PanelContent(
  settings: AppSettings, match: MatchState, fps: Int, refreshHz: Int,
  maxHeight: Dp, events: SharedFlow<MatchEvent>, actions: OverlayActions
) {
  val hc = LocalHighContrast.current
  val teams = LocalTeamColors.current
  val primary = MaterialTheme.colorScheme.primary

  var flash by remember { mutableStateOf<MatchEvent?>(null) }
  val flashEnabled by rememberUpdatedState(settings.visualFlash)
  LaunchedEffect(events) { events.collect { if (flashEnabled) flash = it } }
  LaunchedEffect(flash) { if (flash != null) { delay(2400); flash = null } }

  val borderTarget = flash?.takeIf { settings.visualFlash }?.kind?.uiColor() ?: primary.copy(alpha = if (hc) 0.95f else 0.45f)
  val borderColor by animateColorAsState(borderTarget, tween(300), label = "border")

  Column(
    Modifier.width(302.dp).heightIn(max = maxHeight).alpha(settings.overlayAlpha.coerceIn(0.3f, 1f))
      .clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface)
      .border(if (hc) 2.dp else 1.2.dp, borderColor, RoundedCornerShape(20.dp))
  ) {
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
      CrosshairMark(18, primary)
      Spacer(Modifier.width(8.dp))
      Text("SO2 HELPER", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold,
        letterSpacing = 2.sp, color = primary, modifier = Modifier.weight(1f))
      StatusDot(if (match.bombActive) So2Danger else So2Success, pulsing = match.bombActive || match.round.running)
      IconButton(onClick = actions::collapse, modifier = Modifier.size(32.dp)) {
        Icon(Icons.Rounded.Close, "Свернуть", tint = So2TextMid, modifier = Modifier.size(16.dp))
      }
    }

    AnimatedVisibility(visible = flash != null && settings.visualFlash) {
      val f = flash
      if (f != null) {
        Box(
          Modifier.fillMaxWidth().padding(horizontal = 10.dp).clip(RoundedCornerShape(10.dp))
            .background(f.kind.uiColor().copy(alpha = 0.16f)).padding(vertical = 6.dp),
          contentAlignment = Alignment.Center
        ) { Text(f.text.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp, color = f.kind.uiColor()) }
      }
    }

    NeonScrollColumn(Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (settings.isVisible(CardId.FPS)) {
          PanelCard(Icons.Rounded.Speed, "FPS") {
            DataRow("FPS игры", "Недоступно", So2Warning)
            DataRow("Экран", if (refreshHz > 0) "$refreshHz Гц" else "Нет данных", MaterialTheme.colorScheme.onSurface)
            DataRow("Системные кадры", if (fps > 0) "$fps fps" else "—", So2Info)
            Text("Честно: FPS игры без официального API недоступен", fontSize = 10.sp, color = So2TextLow, lineHeight = 12.sp)
          }
        }
        if (settings.isVisible(CardId.TIMER)) {
          PanelCard(Icons.Rounded.Timer, "Таймер раунда · Р${match.roundNumber}") {
            Text(
              Utils.formatClock(match.round.remainingMs), fontSize = 30.sp, fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Bold, color = if (match.round.running) primary else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
            )
            LinearProgressIndicator(
              progress = { if (match.round.durationMs > 0) (match.round.remainingMs.toFloat() / match.round.durationMs).coerceIn(0f, 1f) else 0f },
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), color = primary, trackColor = So2Surface2
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              MiniIconBtn(if (match.round.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, actions::toggleRound, size = 30)
              MiniIconBtn(Icons.Rounded.RestartAlt, actions::resetRound, size = 30)
              Text(if (match.round.running) "идёт" else "пауза", fontSize = 11.sp, color = So2TextMid)
            }
          }
        }
        if (settings.isVisible(CardId.SCORE)) {
          PanelCard(Icons.Rounded.EmojiEvents, "Счёт") {
            Row(verticalAlignment = Alignment.CenterVertically) {
              ScoreSide(Team.T, match.scoreT, teams.t, match.leader == Team.T, Modifier.weight(1f), actions)
              Text(":", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = So2TextMid, modifier = Modifier.padding(horizontal = 6.dp))
              ScoreSide(Team.CT, match.scoreCT, teams.ct, match.leader == Team.CT, Modifier.weight(1f), actions)
            }
            if (match.leader != null) {
              Text("Лидирует: ${match.leader.label}", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                color = if (match.leader == Team.T) teams.t else teams.ct,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center)
            }
          }
        }
        if (settings.isVisible(CardId.PLAYERS)) {
          PanelCard(Icons.Rounded.Groups, "Игроки") {
            if (match.players.isEmpty()) EmptyData("Нет данных — добавьте игроков в приложении")
            else {
              Row(Modifier.fillMaxWidth()) {
                Text("Игрок", fontSize = 10.sp, color = So2TextLow, modifier = Modifier.weight(1f))
                listOf("K", "D", "A").forEach { Text(it, fontSize = 10.sp, color = So2TextLow, modifier = Modifier.width(24.dp), textAlign = TextAlign.End) }
              }
              val sorted = match.players.sortedByDescending { it.kills }
              sorted.take(6).forEach { p ->
                Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
                  Box(Modifier.size(6.dp).clip(CircleShape).background(if (p.team == Team.T) teams.t else teams.ct))
                  Spacer(Modifier.width(6.dp))
                  Text(p.nickname, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                  listOf(p.kills, p.deaths, p.assists).forEach { v ->
                    Text(v.toString(), fontSize = 12.sp, fontFamily = FontFamily.Monospace,
                      color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(24.dp), textAlign = TextAlign.End)
                  }
                }
              }
              if (sorted.size > 6) Text("+${sorted.size - 6} ещё…", fontSize = 10.sp, color = So2TextLow)
            }
          }
        }
        if (settings.isVisible(CardId.BOMB)) {
          PanelCard(Icons.Rounded.LocalFireDepartment, "Бомба") {
            val (label, color) = when (match.bomb.phase) {
              BombPhase.IDLE -> "Не установлена" to So2TextMid
              BombPhase.PLANTED -> "Установлена" to So2Danger
              BombPhase.DEFUSING -> "Обезвреживание" to So2Warning
              BombPhase.DEFUSED -> "Обезврежена" to So2Success
              BombPhase.EXPLODED -> "Взрыв" to So2Danger
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              StatusDot(color, pulsing = match.bombActive)
              Spacer(Modifier.width(8.dp))
              Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color, modifier = Modifier.weight(1f))
              if (match.bombActive) Text(Utils.formatTenths(match.bomb.remainingMs) + " с",
                fontSize = 18.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = So2Danger)
            }
            if (match.bomb.phase == BombPhase.DEFUSING) {
              val total = if (match.defuserKit) match.defuseKitMs else match.defuseMs
              LinearProgressIndicator(
                progress = { if (total > 0) (match.bomb.defuseRemainingMs.toFloat() / total).coerceIn(0f, 1f) else 0f },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), color = So2Warning, trackColor = So2Surface2
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
              PanelTextBtn("Плант", So2Danger, !match.bombActive, actions::plantBomb)
              PanelTextBtn("Дефьюз", So2Warning, match.bomb.phase == BombPhase.PLANTED, actions::defuseBomb)
              PanelTextBtn("Сброс", So2TextMid, true, actions::resetBomb)
            }
          }
        }
        if (settings.isVisible(CardId.DEFUSER)) {
          PanelCard(Icons.Rounded.Handyman, "Дефьюзер") {
            val color = when (match.defuser) {
              DefuserStatus.AVAILABLE -> So2Success
              DefuserStatus.NONE -> So2TextMid
              DefuserStatus.UNKNOWN -> So2Warning
            }
            DataRow("Дефьюзер", match.defuser.label, color)
            DataRow("Набор сапёра", if (match.defuserKit) "есть" else "нет", MaterialTheme.colorScheme.onSurface)
            Text("Ручной ввод · официального источника нет", fontSize = 10.sp, color = So2TextLow)
          }
        }
        if (settings.isVisible(CardId.WEAPON)) {
          PanelCard(Icons.Rounded.Bolt, "Оружие") {
            Text(match.weapon.ifBlank { "Нет данных" }, fontSize = 16.sp, fontWeight = FontWeight.Bold,
              color = if (match.weapon.isBlank()) So2Warning else MaterialTheme.colorScheme.onSurface)
            Text("Ручной ввод · офиц. интеграции нет", fontSize = 10.sp, color = So2TextLow)
          }
        }
      }
    }

    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, bottom = 8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Масштаб", fontSize = 11.sp, color = So2TextMid, modifier = Modifier.weight(1f))
        MiniIconBtn(Icons.Rounded.Remove, { actions.setScale(settings.panelScale - 0.1f) }, size = 26)
        Text("${(settings.panelScale * 100).toInt()}%", fontSize = 11.sp, fontFamily = FontFamily.Monospace,
          color = primary, modifier = Modifier.width(44.dp), textAlign = TextAlign.Center)
        MiniIconBtn(Icons.Rounded.Add, { actions.setScale(settings.panelScale + 0.1f) }, size = 26)
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Альфа", fontSize = 11.sp, color = So2TextMid)
        Slider(
          value = settings.overlayAlpha, onValueChange = actions::setAlpha, valueRange = 0.3f..1f,
          modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
          colors = SliderDefaults.colors(thumbColor = primary, activeTrackColor = primary, inactiveTrackColor = So2Surface2,
            activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent)
        )
        IconButton(onClick = actions::stop, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Rounded.PowerSettingsNew, "Остановить сервис", tint = So2Danger, modifier = Modifier.size(18.dp))
        }
      }
    }
  }
}

@Composable
private fun ScoreSide(team: Team, score: Int, color: Color, leading: Boolean, modifier: Modifier, actions: OverlayActions) {
  Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      if (leading) Icon(Icons.Rounded.ArrowDropUp, null, tint = color, modifier = Modifier.size(16.dp))
      Text(team.short, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = color, letterSpacing = 1.sp)
    }
    Text(score.toString(), fontSize = 26.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
      color = if (leading) color else MaterialTheme.colorScheme.onSurface)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      MiniIconBtn(Icons.Rounded.Remove, { actions.addScore(team, -1) }, size = 26, tint = color)
      MiniIconBtn(Icons.Rounded.Add, { actions.addScore(team, 1) }, size = 26, tint = color)
    }
  }
}
