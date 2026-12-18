package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AssistantRepository
import com.example.ui.AssistantViewModel
import com.example.ui.DashboardScreen
import com.example.ui.theme.AFreeAutoLikeLiteTheme

class MainActivity : ComponentActivity() {
  private val viewModel: AssistantViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    AssistantRepository.init(this)

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions(this@MainActivity)
      }

      val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.RequestPermission(),
        ) {
          viewModel.refreshPermissions(this@MainActivity)
        }

      AFreeAutoLikeLiteTheme {
        DashboardScreen(
          uiState = uiState,
          onStartClick = { viewModel.startAssistant() },
          onStopClick = { viewModel.stopAssistant() },
          onResetCounterClick = { viewModel.resetCounter() },
          onOpenOverlaySettings = { openOverlaySettings() },
          onOpenAccessibilitySettings = { openAccessibilitySettings() },
          onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          },
          onUpdatePackageFilter = { viewModel.updatePackageFilter(it) },
          onClearLogs = { viewModel.clearLogs() },
        )
      }
    }
  }

  private fun openOverlaySettings() {
    val intent =
      Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:$packageName"),
      )
    startActivity(intent)
  }

  private fun openAccessibilitySettings() {
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    startActivity(intent)
  }
}
