package com.so2helper.app.viewmodel

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.so2helper.app.So2HelperApp
import com.so2helper.app.data.GameDataRepository
import com.so2helper.app.models.AppSettings
import com.so2helper.app.models.CardId
import com.so2helper.app.models.DefuserStatus
import com.so2helper.app.models.MatchState
import com.so2helper.app.models.PlayerStat
import com.so2helper.app.models.Team
import com.so2helper.app.services.OverlayService
import com.so2helper.app.settings.SettingsRepository
import com.so2helper.app.utils.Utils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UiMessage(val text: String, val actionLabel: String? = null, val action: (() -> Unit)? = null)

class MainViewModel(
  app: Application,
  private val settingsRepository: SettingsRepository,
  private val gameRepository: GameDataRepository
) : AndroidViewModel(app) {

  val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings.DEFAULT)
  val match: StateFlow<MatchState> = gameRepository.state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MatchState.DEFAULT)
  val overlayRunning: StateFlow<Boolean> = OverlayService.isRunning

  private val _overlayPermission = MutableStateFlow(Utils.canDrawOverlays(app))
  val overlayPermission: StateFlow<Boolean> = _overlayPermission.asStateFlow()
  private val _notificationsGranted = MutableStateFlow(true)
  val notificationsGranted: StateFlow<Boolean> = _notificationsGranted.asStateFlow()
  private val _displayHz = MutableStateFlow(Utils.displayRefreshHz(app))
  val displayHz: StateFlow<Int> = _displayHz.asStateFlow()
  private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
  val messages: SharedFlow<UiMessage> = _messages
  private var lastDeleted: Pair<Int, PlayerStat>? = null

  init {
    viewModelScope.launch { settingsRepository.settings.collect { gameRepository.syncDurations(it) } }
    refreshPermission()
  }

  fun refreshPermission() {
    val app = getApplication<Application>()
    _overlayPermission.value = Utils.canDrawOverlays(app)
    _notificationsGranted.value = if (android.os.Build.VERSION.SDK_INT >= 33) {
      ContextCompat.checkSelfPermission(app, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
    } else true
    _displayHz.value = Utils.displayRefreshHz(app)
    if (!_overlayPermission.value && OverlayService.isRunning.value) stopOverlayService()
  }

  fun startOverlayService() {
    val app = getApplication<Application>()
    if (!Utils.canDrawOverlays(app)) { _messages.tryEmit(UiMessage("Нет разрешения на отображение поверх других окон")); return }
    runCatching {
      ContextCompat.startForegroundService(app, Intent(app, OverlayService::class.java).setAction(OverlayService.ACTION_START))
    }.onFailure { _messages.tryEmit(UiMessage("Не удалось запустить сервис: ${it.message}")) }
  }

  fun stopOverlayService() {
    val app = getApplication<Application>()
    runCatching { app.stopService(Intent(app, OverlayService::class.java)) }
  }

  fun updateSettings(transform: (AppSettings) -> AppSettings) { viewModelScope.launch { settingsRepository.update(transform) } }

  fun resetSettings() {
    viewModelScope.launch { settingsRepository.reset(); _messages.tryEmit(UiMessage("Настройки сброшены")) }
  }

  fun setCardVisible(id: CardId, visible: Boolean) {
    updateSettings { s -> s.copy(hiddenCards = if (visible) s.hiddenCards - id.name else s.hiddenCards + id.name) }
  }

  fun toggleCard(id: CardId) { setCardVisible(id, !settings.value.isVisible(id)) }

  fun launchGame() {
    val app = getApplication<Application>()
    if (!Utils.launchGame(app)) {
      val opened = Utils.openStorePage(app)
      _messages.tryEmit(UiMessage(if (opened) "Standoff 2 не установлен — открыта страница в магазине" else "Standoff 2 не установлен, магазин недоступен"))
    }
  }

  fun newMatch() { gameRepository.resetMatch(); _messages.tryEmit(UiMessage("Матч сброшен")) }
  fun toggleRound() = gameRepository.toggleRound()
  fun resetRound() = gameRepository.resetRound()
  fun plantBomb() = gameRepository.plantBomb()
  fun startDefuse() = gameRepository.startDefuse()
  fun resetBomb() = gameRepository.resetBomb()
  fun addScore(team: Team, delta: Int) = gameRepository.addScore(team, delta)
  fun swapScores() = gameRepository.swapScores()
  fun resetScores() = gameRepository.resetScores()
  fun setWeapon(name: String) = gameRepository.setWeapon(name)
  fun setDefuser(status: DefuserStatus) = gameRepository.setDefuser(status)
  fun setDefuserKit(hasKit: Boolean) = gameRepository.setDefuserKit(hasKit)
  fun upsertPlayer(player: PlayerStat) = gameRepository.upsertPlayer(player)
  fun newPlayerId(): String = gameRepository.newPlayerId()

  fun deletePlayer(id: String) {
    lastDeleted = gameRepository.removePlayer(id)
    if (lastDeleted != null) _messages.tryEmit(UiMessage("Игрок удалён", "Отменить") { restoreLastDeleted() })
  }

  private fun restoreLastDeleted() {
    val (index, player) = lastDeleted ?: return
    gameRepository.restorePlayer(index, player)
    lastDeleted = null
  }

  companion object {
    fun factory(app: Application): ViewModelProvider.Factory = viewModelFactory {
      initializer {
        val c = app as So2HelperApp
        MainViewModel(app, c.settingsRepository, c.gameRepository)
      }
    }
  }
}
