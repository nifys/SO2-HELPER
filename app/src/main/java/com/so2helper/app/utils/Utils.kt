package com.so2helper.app.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.WindowManager
import com.so2helper.app.models.EventKind
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

object Utils {
  const val SO2_PACKAGE = "com.axlebolt.standoff2"

  fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

  fun overlayPermissionIntent(context: Context): Intent =
    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + context.packageName))

  fun displayRefreshHz(context: Context): Int {
    val wm = context.getSystemService(WindowManager::class.java) ?: return 0
    @Suppress("DEPRECATION")
    val display = wm.defaultDisplay ?: return 0
    return display.refreshRate.roundToInt()
  }

  fun formatClock(ms: Long): String {
    val total = ceil(ms.coerceAtLeast(0) / 1000.0).toLong()
    return String.format(Locale.US, "%d:%02d", total / 60, total % 60)
  }

  fun formatTenths(ms: Long): String = String.format(Locale.US, "%.1f", ms.coerceAtLeast(0) / 1000f)

  fun isGameInstalled(context: Context): Boolean =
    context.packageManager.getLaunchIntentForPackage(SO2_PACKAGE) != null

  fun launchGame(context: Context): Boolean {
    val intent = context.packageManager.getLaunchIntentForPackage(SO2_PACKAGE) ?: return false
    return try {
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(intent); true
    } catch (e: ActivityNotFoundException) { false }
  }

  fun openStorePage(context: Context): Boolean {
    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$SO2_PACKAGE")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$SO2_PACKAGE")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try { context.startActivity(market); true } catch (e: ActivityNotFoundException) {
      try { context.startActivity(web); true } catch (e2: ActivityNotFoundException) { false }
    }
  }

  fun vibrate(context: Context, kind: EventKind) {
    val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
      context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
      @Suppress("DEPRECATION")
      context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    if (vibrator == null || !vibrator.hasVibrator()) return
    val pattern = when (kind) {
      EventKind.INFO -> longArrayOf(0, 35)
      EventKind.SUCCESS -> longArrayOf(0, 45, 70, 45)
      EventKind.WARNING -> longArrayOf(0, 90)
      EventKind.DANGER -> longArrayOf(0, 120, 90, 120, 90, 160)
    }
    runCatching { vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1)) }
  }
}
