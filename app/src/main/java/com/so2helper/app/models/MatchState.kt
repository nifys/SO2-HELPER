package com.so2helper.app.models

enum class Team(val label: String, val short: String) {
  T("Террористы", "T"), CT("Спецназ", "CT")
}
enum class DefuserStatus(val label: String) {
  UNKNOWN("Нет данных"), AVAILABLE("Есть"), NONE("Нет")
}
enum class BombPhase { IDLE, PLANTED, DEFUSING, DEFUSED, EXPLODED }
enum class EventKind { INFO, SUCCESS, WARNING, DANGER }

data class MatchEvent(val text: String, val kind: EventKind, val at: Long = System.currentTimeMillis())
data class PlayerStat(val id: String, val nickname: String, val team: Team, val kills: Int = 0, val deaths: Int = 0, val assists: Int = 0)
data class RoundTimer(val running: Boolean = false, val remainingMs: Long = 115_000, val durationMs: Long = 115_000)
data class BombState(val phase: BombPhase = BombPhase.IDLE, val remainingMs: Long = 40_000, val defuseRemainingMs: Long = 10_000)

data class MatchState(
  val scoreT: Int = 0,
  val scoreCT: Int = 0,
  val players: List<PlayerStat> = emptyList(),
  val weapon: String = "",
  val defuser: DefuserStatus = DefuserStatus.UNKNOWN,
  val defuserKit: Boolean = false,
  val round: RoundTimer = RoundTimer(),
  val bomb: BombState = BombState(),
  val roundDurationMs: Long = 115_000,
  val bombDurationMs: Long = 40_000,
  val defuseMs: Long = 10_000,
  val defuseKitMs: Long = 5_000
) {
  val leader: Team? get() = when {
    scoreT > scoreCT -> Team.T
    scoreCT > scoreT -> Team.CT
    else -> null
  }
  val roundNumber: Int get() = scoreT + scoreCT + 1
  val bombActive: Boolean get() = bomb.phase == BombPhase.PLANTED || bomb.phase == BombPhase.DEFUSING
  companion object { val DEFAULT = MatchState() }
}
