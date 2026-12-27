package com.so2helper.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.so2helper.app.data.GameDataRepository
import com.so2helper.app.settings.SettingsRepository

class So2HelperApp : Application() {
  lateinit var settingsRepository: SettingsRepository
    private set
  lateinit var gameRepository: GameDataRepository
    private set

  override fun onCreate() {
    super.onCreate()
    settingsRepository = SettingsRepository(this)
    gameRepository = GameDataRepository()
    val channel = NotificationChannel(CHANNEL_ID, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW).apply {
      description = "Статус плавающей панели SO2 HELPER"
      setShowBadge(false)
    }
    getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
  }

  companion object { const val CHANNEL_ID = "so2_overlay_channel" }
}
