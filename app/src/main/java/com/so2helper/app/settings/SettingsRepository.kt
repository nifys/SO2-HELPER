package com.so2helper.app.settings

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.so2helper.app.models.AccentTheme
import com.so2helper.app.models.AppSettings
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "so2_helper_settings")

class SettingsRepository(private val context: Context) {

  private object Keys {
    val PANEL_SCALE = floatPreferencesKey("panel_scale")
    val OVERLAY_ALPHA = floatPreferencesKey("overlay_alpha")
    val ACCENT = stringPreferencesKey("accent")
    val FONT_SCALE = floatPreferencesKey("font_scale")
    val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
    val VIBRATION = booleanPreferencesKey("vibration")
    val VISUAL_FLASH = booleanPreferencesKey("visual_flash")
    val AUTO_START = booleanPreferencesKey("auto_start")
    val HIDDEN_CARDS = stringSetPreferencesKey("hidden_cards")
    val BUBBLE_X = intPreferencesKey("bubble_x")
    val BUBBLE_Y = intPreferencesKey("bubble_y")
    val ROUND_SEC = intPreferencesKey("round_sec")
    val BOMB_SEC = intPreferencesKey("bomb_sec")
    val DEFUSE_SEC = intPreferencesKey("defuse_sec")
    val DEFUSE_KIT_SEC = intPreferencesKey("defuse_kit_sec")
  }

  private fun Preferences.toSettings(): AppSettings {
    val d = AppSettings.DEFAULT
    return AppSettings(
      panelScale = this[Keys.PANEL_SCALE] ?: d.panelScale,
      overlayAlpha = this[Keys.OVERLAY_ALPHA] ?: d.overlayAlpha,
      accent = AccentTheme.fromName(this[Keys.ACCENT]),
      fontScale = this[Keys.FONT_SCALE] ?: d.fontScale,
      highContrast = this[Keys.HIGH_CONTRAST] ?: d.highContrast,
      vibration = this[Keys.VIBRATION] ?: d.vibration,
      visualFlash = this[Keys.VISUAL_FLASH] ?: d.visualFlash,
      autoStart = this[Keys.AUTO_START] ?: d.autoStart,
      hiddenCards = this[Keys.HIDDEN_CARDS] ?: d.hiddenCards,
      bubbleX = this[Keys.BUBBLE_X] ?: d.bubbleX,
      bubbleY = this[Keys.BUBBLE_Y] ?: d.bubbleY,
      roundDurationSec = this[Keys.ROUND_SEC] ?: d.roundDurationSec,
      bombDurationSec = this[Keys.BOMB_SEC] ?: d.bombDurationSec,
      defuseSec = this[Keys.DEFUSE_SEC] ?: d.defuseSec,
      defuseKitSec = this[Keys.DEFUSE_KIT_SEC] ?: d.defuseKitSec
    )
  }

  private fun AppSettings.writeTo(p: MutablePreferences): MutablePreferences {
    p[Keys.PANEL_SCALE] = panelScale
    p[Keys.OVERLAY_ALPHA] = overlayAlpha
    p[Keys.ACCENT] = accent.name
    p[Keys.FONT_SCALE] = fontScale
    p[Keys.HIGH_CONTRAST] = highContrast
    p[Keys.VIBRATION] = vibration
    p[Keys.VISUAL_FLASH] = visualFlash
    p[Keys.AUTO_START] = autoStart
    p[Keys.HIDDEN_CARDS] = hiddenCards
    p[Keys.BUBBLE_X] = bubbleX
    p[Keys.BUBBLE_Y] = bubbleY
    p[Keys.ROUND_SEC] = roundDurationSec
    p[Keys.BOMB_SEC] = bombDurationSec
    p[Keys.DEFUSE_SEC] = defuseSec
    p[Keys.DEFUSE_KIT_SEC] = defuseKitSec
    return p
  }

  val settings: Flow<AppSettings> = context.settingsStore.data
    .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
    .map { it.toSettings() }

  suspend fun update(transform: (AppSettings) -> AppSettings) {
    context.settingsStore.updateData { prefs ->
      transform(prefs.toSettings()).writeTo(prefs.toMutablePreferences())
    }
  }

  suspend fun reset() {
    context.settingsStore.updateData { prefs -> prefs.toMutablePreferences().also { it.clear() } }
  }
}
