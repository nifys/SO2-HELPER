package com.so2helper.app.data

import android.os.SystemClock
import com.so2helper.app.models.AppSettings
import com.so2helper.app.models.BombPhase
import com.so2helper.app.models.BombState
import com.so2helper.app.models.DefuserStatus
import com.so2helper.app.models.EventKind
import com.so2helper.app.models.MatchEvent
import com.so2helper.app.models.MatchState
import com.so2helper.app.models.PlayerStat
import com.so2helper.app.models.RoundTimer
import com.so2helper.app.models.Team
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class GameDataRepository {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val _state = MutableStateFlow(MatchState.DEFAULT)
  val state: StateFlow<MatchState> = _state.asStateFlow()
  private val _events = MutableSharedFlow<MatchEvent>(extraBufferCapacity = 16)
  val events: SharedFlow<MatchEvent> = _events.asSharedFlow()
  private var tickerJob: Job? = null
  private var lastTick = 0L

  fun syncDurations(s: AppSettings) {
    val rd = s.roundDurationSec * 1000L
    val bd = s.bombDurationSec * 1000L
    val dd = s.defuseSec * 1000L
    val dk = s.defuseKitSec * 1000L
    val cur = _state.value
    if (cur.roundDurationMs == rd && cur.bombDurationMs == bd && cur.defuseMs == dd && cur.defuseKitMs == dk) return
    var round = cur.round.copy(durationMs = rd)
    round = if (!round.running) round.copy(remainingMs = rd) else round.copy(remainingMs = round.remainingMs.coerceAtMost(rd))
    val bomb = if (cur.bomb.phase == BombPhase.IDLE) cur.bomb.copy(remainingMs = bd) else cur.bomb
    _state.value = cur.copy(roundDurationMs = rd, bombDurationMs = bd, defuseMs = dd, defuseKitMs = dk, round = round, bomb = bomb)
  }

  fun toggleRound() {
    val s = _state.value
    val r = s.round
    val next = when {
      r.running -> r.copy(running = false)
      r.remainingMs <= 0 -> r.copy(running = true, remainingMs = s.roundDurationMs)
      else -> r.copy(running = true)
    }
    _state.value = s.copy(round = next)
    if (next.running) ensureTicker()
  }

  fun resetRound() {
    val s = _state.value
    _state.value = s.copy(round = RoundTimer(false, s.roundDurationMs, s.roundDurationMs))
  }

  fun plantBomb() {
    val s = _state.value
    if (s.bombActive) return
    _state.value = s.copy(
      bomb = BombState(BombPhase.PLANTED, s.bombDurationMs, if (s.defuserKit) s.defuseKitMs else s.defuseMs),
      round = s.round.copy(running = false)
    )
    _events.tryEmit(MatchEvent("Бомба установлена", EventKind.DANGER))
    ensureTicker()
  }

  fun startDefuse() {
    val s = _state.value
    if (s.bomb.phase != BombPhase.PLANTED) return
    _state.value = s.copy(bomb = s.bomb.copy(phase = BombPhase.DEFUSING, defuseRemainingMs = if (s.defuserKit) s.defuseKitMs else s.defuseMs))
    _events.tryEmit(MatchEvent("Идёт обезвреживание", EventKind.INFO))
    ensureTicker()
  }

  fun resetBomb() {
    val s = _state.value
    _state.value = s.copy(bomb = BombState(BombPhase.IDLE, s.bombDurationMs, s.defuseMs))
  }

  fun addScore(team: Team, delta: Int) {
    val s = _state.value
    _state.value = when (team) {
      Team.T -> s.copy(scoreT = (s.scoreT + delta).coerceIn(0, 99))
      Team.CT -> s.copy(scoreCT = (s.scoreCT + delta).coerceIn(0, 99))
    }
  }

  fun swapScores() {
    val s = _state.value
    _state.value = s.copy(scoreT = s.scoreCT, scoreCT = s.scoreT)
  }

  fun resetScores() { _state.value = _state.value.copy(scoreT = 0, scoreCT = 0) }

  fun upsertPlayer(player: PlayerStat) {
    val s = _state.value
    val list = s.players.toMutableList()
    val idx = list.indexOfFirst { it.id == player.id }
    if (idx >= 0) list[idx] = player else list.add(player)
    _state.value = s.copy(players = list)
  }

  fun newPlayerId(): String = UUID.randomUUID().toString()

  fun removePlayer(id: String): Pair<Int, PlayerStat>? {
    val s = _state.value
    val idx = s.players.indexOfFirst { it.id == id }
    if (idx < 0) return null
    val player = s.players[idx]
    _state.value = s.copy(players = s.players.toMutableList().apply { removeAt(idx) })
    return idx to player
  }

  fun restorePlayer(index: Int, player: PlayerStat) {
    val s = _state.value
    if (s.players.any { it.id == player.id }) return
    val list = s.players.toMutableList()
    list.add(index.coerceIn(0, list.size), player)
    _state.value = s.copy(players = list)
  }

  fun setWeapon(name: String) { _state.value = _state.value.copy(weapon = name) }
  fun setDefuser(status: DefuserStatus) { _state.value = _state.value.copy(defuser = status) }
  fun setDefuserKit(hasKit: Boolean) { _state.value = _state.value.copy(defuserKit = hasKit) }

  fun resetMatch() {
    tickerJob?.cancel(); tickerJob = null
    val cur = _state.value
    _state.value = MatchState.DEFAULT.copy(
      roundDurationMs = cur.roundDurationMs, bombDurationMs = cur.bombDurationMs,
      defuseMs = cur.defuseMs, defuseKitMs = cur.defuseKitMs,
      round = RoundTimer(false, cur.roundDurationMs, cur.roundDurationMs),
      bomb = BombState(BombPhase.IDLE, cur.bombDurationMs, cur.defuseMs)
    )
    _events.tryEmit(MatchEvent("Новый матч", EventKind.INFO))
  }

  private fun ensureTicker() {
    if (tickerJob?.isActive == true) return
    lastTick = SystemClock.elapsedRealtime()
    tickerJob = scope.launch {
      while (isActive) {
        delay(100)
        val now = SystemClock.elapsedRealtime()
        val dt = now - lastTick
        lastTick = now
        tick(dt)
      }
    }
  }

  private fun tick(dt: Long) {
    var s = _state.value
    var active = false
    val out = mutableListOf<MatchEvent>()
    if (s.round.running) {
      val rem = (s.round.remainingMs - dt).coerceAtLeast(0)
      s = s.copy(round = s.round.copy(remainingMs = rem, running = rem > 0))
      if (rem <= 0) out += MatchEvent("Время раунда вышло", EventKind.WARNING) else active = true
    }
    if (s.bombActive) {
      val bRem = (s.bomb.remainingMs - dt).coerceAtLeast(0)
      if (s.bomb.phase == BombPhase.DEFUSING) {
        val dRem = (s.bomb.defuseRemainingMs - dt).coerceAtLeast(0)
        when {
          dRem <= 0 -> {
            s = s.copy(bomb = s.bomb.copy(phase = BombPhase.DEFUSED, remainingMs = bRem, defuseRemainingMs = 0))
            out += MatchEvent("Бомба обезврежена", EventKind.SUCCESS)
          }
          bRem <= 0 -> {
            s = s.copy(bomb = s.bomb.copy(phase = BombPhase.EXPLODED, remainingMs = 0))
            out += MatchEvent("Бомба взорвалась", EventKind.DANGER)
          }
          else -> { s = s.copy(bomb = s.bomb.copy(remainingMs = bRem, defuseRemainingMs = dRem)); active = true }
        }
      } else {
        if (bRem <= 0) {
          s = s.copy(bomb = s.bomb.copy(phase = BombPhase.EXPLODED, remainingMs = 0))
          out += MatchEvent("Бомба взорвалась", EventKind.DANGER)
        } else { s = s.copy(bomb = s.bomb.copy(remainingMs = bRem)); active = true }
      }
    }
    _state.value = s
    out.forEach { _events.tryEmit(it) }
    if (!active) { tickerJob?.cancel(); tickerJob = null }
  }
}
