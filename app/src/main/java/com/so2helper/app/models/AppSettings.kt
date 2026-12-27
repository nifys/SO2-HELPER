package com.so2helper.app.models

import androidx.compose.ui.graphics.Color

enum class AccentTheme(val label: String, val color: Color) {
  CRIMSON("Красный", Color(0xFFFF2D4D)),
  EMBER("Оранжевый", Color(0xFFFF7A1A)),
  VOLT("Кислотный", Color(0xFFB6FF2E)),
  CYAN("Циан", Color(0xFF22D3EE)),
  MAGENTA("Маджента", Color(0xFFFF3DAE)),
  AZURE("Синий", Color(0xFF3D9BFF));
  companion object {
    fun fromName(name: String?): AccentTheme = entries.firstOrNull { it.name == name } ?: CRIMSON
  }
}

enum class CardId(val label: String) {
  FPS("FPS"), TIMER("Таймер раунда"), SCORE("Счёт"), PLAYERS("Игроки"),
  BOMB("Бомба"), DEFUSER("Дефьюзер"), WEAPON("Оружие")
}

data class AppSettings(
  val panelScale: Float = 1f,
  val overlayAlpha: Float = 0.92f,
  val accent: AccentTheme = AccentTheme.CRIMSON,
  val fontScale: Float = 1f,
  val highContrast: Boolean = false,
  val vibration: Boolean = true,
  val visualFlash: Boolean = true,
  val autoStart: Boolean = false,
  val hiddenCards: Set<String> = emptySet(),
  val bubbleX: Int = -1,
  val bubbleY: Int = -1,
  val roundDurationSec: Int = 115,
  val bombDurationSec: Int = 40,
  val defuseSec: Int = 10,
  val defuseKitSec: Int = 5
) {
  fun isVisible(id: CardId): Boolean = id.name !in hiddenCards
  companion object { val DEFAULT = AppSettings() }
}
