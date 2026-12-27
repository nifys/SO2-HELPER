package com.so2helper.app

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.so2helper.app.services.OverlayService
import com.so2helper.app.ui.components.StatusDot
import com.so2helper.app.ui.screens.HomeScreen
import com.so2helper.app.ui.screens.MatchScreen
import com.so2helper.app.ui.screens.SettingsScreen
import com.so2helper.app.ui.theme.So2Ember
import com.so2helper.app.ui.theme.So2Success
import com.so2helper.app.ui.theme.So2Surface
import com.so2helper.app.ui.theme.So2Surface2
import com.so2helper.app.ui.theme.So2TextHi
import com.so2helper.app.ui.theme.So2TextLow
import com.so2helper.app.ui.theme.So2Theme
import com.so2helper.app.utils.Utils
import com.so2helper.app.viewmodel.MainViewModel
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {
  private val vm: MainViewModel by viewModels { MainViewModel.factory(application) }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    setContent {
      val settings by vm.settings.collectAsStateWithLifecycle()
      So2Theme(settings) { AppRoot(vm) }
    }
  }

  override fun onResume() { super.onResume(); vm.refreshPermission() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRoot(vm: MainViewModel) {
  val context = LocalContext.current
  val settings by vm.settings.collectAsStateWithLifecycle()
  val running by vm.overlayRunning.collectAsStateWithLifecycle()
  val permission by vm.overlayPermission.collectAsStateWithLifecycle()
  val notifGranted by vm.notificationsGranted.collectAsStateWithLifecycle()
  var tab by rememberSaveable { mutableStateOf(0) }
  var showOverlayDialog by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }

  val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
    vm.refreshPermission(); vm.startOverlayService()
  }
  val overlaySettingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.refreshPermission() }

  fun requestStart() {
    if (!permission) { showOverlayDialog = true; return }
    if (Build.VERSION.SDK_INT >= 33 && !notifGranted) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    else vm.startOverlayService()
  }

  LaunchedEffect(Unit) {
    val s = vm.settings.first()
    if (s.autoStart && Utils.canDrawOverlays(context) && !OverlayService.isRunning.value) vm.startOverlayService()
  }

  LaunchedEffect(Unit) {
    vm.messages.collect { msg ->
      val result = snackbarHostState.showSnackbar(msg.text, msg.actionLabel,
        duration = if (msg.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short)
      if (result == SnackbarResult.ActionPerformed) msg.action?.invoke()
    }
  }

  LaunchedEffect(Unit) {
    OverlayService.lastError.collect { err ->
      if (err != null) { snackbarHostState.showSnackbar(err); OverlayService.lastError.value = null }
    }
  }

  val vibrationOn by rememberUpdatedState(settings.vibration)
  LaunchedEffect(Unit) {
    (context.applicationContext as So2HelperApp).gameRepository.events.collect { event ->
      if (vibrationOn && !OverlayService.isRunning.value) Utils.vibrate(context, event.kind)
    }
  }

  BackHandler(enabled = tab != 0) { tab = 0 }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = {
      SnackbarHost(snackbarHostState) { data ->
        Snackbar(snackbarData = data, containerColor = So2Surface2, contentColor = So2TextHi, actionColor = MaterialTheme.colorScheme.primary)
      }
    },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.GpsFixed, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text("SO2 HELPER", style = TextStyle(brush = Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, So2Ember)),
              fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp))
            Spacer(Modifier.weight(1f))
            StatusDot(if (running) So2Success else So2TextLow, pulsing = running)
            Spacer(Modifier.width(6.dp))
            Text(if (running) "АКТИВНО" else "ОФФЛАЙН", style = MaterialTheme.typography.labelSmall,
              color = if (running) So2Success else So2TextLow, fontWeight = FontWeight.Bold)
          }
        },
        actions = {
          IconButton(onClick = { if (running) vm.stopOverlayService() else requestStart() }) {
            Icon(Icons.Rounded.PowerSettingsNew, if (running) "Остановить панель" else "Запустить панель",
              tint = if (running) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
          }
        }
      )
    },
    bottomBar = {
      NavigationBar(containerColor = So2Surface) {
        listOf(Triple("Главная", Icons.Rounded.Home, 0), Triple("Матч", Icons.Rounded.SportsEsports, 1), Triple("Настройки", Icons.Rounded.Tune, 2))
          .forEach { (label, icon, index) ->
            NavigationBarItem(
              selected = tab == index, onClick = { tab = index },
              icon = { Icon(icon, label) }, label = { Text(label, style = MaterialTheme.typography.labelSmall) },
              colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary, selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = So2TextLow, unselectedTextColor = So2TextLow)
            )
          }
      }
    }
  ) { innerPadding ->
    AnimatedContent(
      targetState = tab, modifier = Modifier.fillMaxSize().padding(innerPadding),
      transitionSpec = {
        (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 8 }) togetherWith
          (fadeOut(tween(140)) + slideOutHorizontally(tween(200)) { -it / 8 })
      },
      label = "tab"
    ) { current ->
      when (current) {
        0 -> HomeScreen(vm, ::requestStart, onOpenMatch = { tab = 1 }, onOpenSettings = { tab = 2 })
        1 -> MatchScreen(vm)
        else -> SettingsScreen(vm, ::requestStart)
      }
    }
  }

  if (showOverlayDialog) {
    AlertDialog(
      onDismissRequest = { showOverlayDialog = false },
      icon = { Icon(Icons.Rounded.Lock, null) },
      title = { Text("Нужно разрешение") },
      text = { Text("Для плавающей панели Android требует разрешение «Поверх других приложений». Откроется системный экран — включите переключатель для SO2 HELPER и вернитесь назад. Затем нажмите «Запустить панель» ещё раз.") },
      confirmButton = {
        TextButton(onClick = {
          showOverlayDialog = false
          runCatching { overlaySettingsLauncher.launch(Utils.overlayPermissionIntent(context)) }
        }) { Text("Открыть настройки") }
      },
      dismissButton = { TextButton(onClick = { showOverlayDialog = false }) { Text("Отмена") } }
    )
  }
}
