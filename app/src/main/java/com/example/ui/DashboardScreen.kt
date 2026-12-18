package com.example.ui

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ActionLogEntry
import com.example.core.AssistantStatus
import com.example.core.AssistantUiState
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonStop
import com.example.ui.theme.DeepOrangeContainer
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.GoldCaution
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureSnow
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.WarmAmber

@Composable
fun DashboardScreen(
  uiState: AssistantUiState,
  onStartClick: () -> Unit,
  onStopClick: () -> Unit,
  onResetCounterClick: () -> Unit,
  onOpenOverlaySettings: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onUpdatePackageFilter: (String) -> Unit,
  onClearLogs: () -> Unit,
) {
  var showFilterDialog by remember { mutableStateOf(false) }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = CarbonBlack,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .drawBehind {
            drawRect(
              brush =
                Brush.radialGradient(
                  colors = listOf(Color(0x22FF6D00), Color.Transparent),
                  center = Offset(size.width * 0.85f, size.height * 0.08f),
                  radius = size.maxDimension * 0.55f,
                ),
            )
          },
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        item {
          HeaderBanner(uiState = uiState)
        }

        item {
          HeroControlCard(
            uiState = uiState,
            onStartClick = onStartClick,
            onStopClick = onStopClick,
            onResetCounterClick = onResetCounterClick,
          )
        }

        item {
          PermissionsSetupCard(
            uiState = uiState,
            onOpenOverlaySettings = onOpenOverlaySettings,
            onOpenAccessibilitySettings = onOpenAccessibilitySettings,
            onRequestNotificationPermission = onRequestNotificationPermission,
          )
        }

        item {
          SafetyAndFilterCard(
            uiState = uiState,
            onEditFilterClick = { showFilterDialog = true },
          )
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "SESSION ACTIVITY",
              style = MaterialTheme.typography.labelLarge,
              color = MutedSteel,
            )
            if (uiState.actionLogs.isNotEmpty()) {
              TextButton(
                onClick = onClearLogs,
                modifier = Modifier.testTag("clear_logs_button"),
              ) {
                Text(
                  text = stringResource(R.string.btn_clear_log),
                  style = MaterialTheme.typography.labelLarge,
                  color = SafetyOrange,
                )
              }
            }
          }
        }

        if (uiState.actionLogs.isEmpty()) {
          item {
            EmptyLogCard()
          }
        } else {
          items(uiState.actionLogs, key = { it.id }) { entry ->
            LogEntryRow(entry = entry)
          }
        }

        item {
          Spacer(modifier = Modifier.height(16.dp))
        }
      }
    }
  }

  if (showFilterDialog) {
    PackageFilterDialog(
      currentFilter = uiState.targetPackageFilter,
      onDismiss = { showFilterDialog = false },
      onSave = { updated ->
        onUpdatePackageFilter(updated)
        showFilterDialog = false
      },
    )
  }
}

@Composable
private fun HeaderBanner(uiState: AssistantUiState) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.weight(1f),
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = DeepOrangeContainer,
        border = BorderStroke(1.dp, SafetyOrange),
        modifier = Modifier.size(44.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.ThumbUp,
            contentDescription = stringResource(R.string.app_name),
            tint = SafetyOrange,
            modifier = Modifier.size(22.dp),
          )
        }
      }
      Column {
        Text(
          text = "AFREE AUTO LIKE",
          style = MaterialTheme.typography.titleLarge,
          color = PureSnow,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "LITE EDITION  •  USER-CONFIRMED",
          style = MaterialTheme.typography.labelSmall,
          color = SafetyOrange,
        )
      }
    }

    StatusBadge(status = uiState.status)
  }
}

@Composable
private fun HeroControlCard(
  uiState: AssistantUiState,
  onStartClick: () -> Unit,
  onStopClick: () -> Unit,
  onResetCounterClick: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
    border = BorderStroke(1.dp, if (uiState.isMonitoringEnabled) SafetyOrange else SlateBorder),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column {
          Text(
            text = "COMPLETED LIKES",
            style = MaterialTheme.typography.labelLarge,
            color = MutedSteel,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = uiState.completedLikes.toString(),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 44.sp,
            color = SafetyOrange,
            modifier = Modifier.testTag("completed_likes_count"),
          )
        }

        OutlinedButton(
          onClick = onResetCounterClick,
          border = BorderStroke(1.dp, SlateBorder),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MutedSteel),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier = Modifier.testTag("reset_counter_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = stringResource(R.string.btn_reset_counter),
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "RESET",
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }

      Surface(
        color = GraphiteCard,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier.size(10.dp)
                .background(
                  color =
                    if (uiState.isAFreeInForeground) EmeraldActive else MutedSteel,
                  shape = CircleShape,
                ),
          )
          Text(
            text =
              if (uiState.isAFreeInForeground) {
                "AFree detected in foreground — floating panel active"
              } else {
                "Floating panel stays hidden until AFree is opened"
              },
            style = MaterialTheme.typography.bodyMedium,
            color = PureSnow,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Button(
          onClick = onStartClick,
          enabled = !uiState.isMonitoringEnabled,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = SafetyOrange,
              contentColor = CarbonBlack,
              disabledContainerColor = DeepOrangeContainer,
              disabledContentColor = MutedSteel,
            ),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.weight(1f).height(50.dp).testTag("start_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.panel_start),
            style = MaterialTheme.typography.labelLarge,
          )
        }

        OutlinedButton(
          onClick = onStopClick,
          enabled = uiState.isMonitoringEnabled,
          border =
            BorderStroke(
              1.dp,
              if (uiState.isMonitoringEnabled) CrimsonStop else SlateBorder,
            ),
          colors =
            ButtonDefaults.outlinedButtonColors(
              containerColor =
                if (uiState.isMonitoringEnabled) CrimsonContainer else Color.Transparent,
              contentColor = if (uiState.isMonitoringEnabled) CrimsonStop else MutedSteel,
            ),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.weight(1f).height(50.dp).testTag("stop_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.panel_stop),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@Composable
private fun PermissionsSetupCard(
  uiState: AssistantUiState,
  onOpenOverlaySettings: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
    border = BorderStroke(1.dp, SlateBorder),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "REQUIRED SETUP",
        style = MaterialTheme.typography.labelLarge,
        color = SafetyOrange,
      )

      PermissionRow(
        icon = Icons.Filled.Settings,
        title = "Display Over Other Apps",
        subtitle = "Allows the draggable orange & black panel over AFree",
        isGranted = uiState.isOverlayGranted,
        buttonLabel = if (uiState.isOverlayGranted) "Granted" else stringResource(R.string.btn_grant_overlay),
        testTag = "grant_overlay_button",
        onClick = onOpenOverlaySettings,
      )

      HorizontalDivider(color = SlateBorder)

      PermissionRow(
        icon = Icons.Filled.Info,
        title = "Accessibility Service (Optional)",
        subtitle = "Enable manually in Android Settings to detect AFree & Like buttons",
        isGranted = uiState.isAccessibilityEnabled,
        buttonLabel =
          if (uiState.isAccessibilityEnabled) "Enabled"
          else stringResource(R.string.btn_open_accessibility),
        testTag = "open_accessibility_button",
        onClick = onOpenAccessibilitySettings,
      )

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        HorizontalDivider(color = SlateBorder)
        PermissionRow(
          icon = Icons.Filled.Notifications,
          title = "Android 13+ Foreground Alert",
          subtitle = "Keeps the floating panel active while AFree is open",
          isGranted = uiState.isNotificationGranted,
          buttonLabel =
            if (uiState.isNotificationGranted) "Allowed"
            else stringResource(R.string.btn_allow_notifications),
          testTag = "allow_notifications_button",
          onClick = onRequestNotificationPermission,
        )
      }
    }
  }
}

@Composable
private fun PermissionRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  isGranted: Boolean,
  buttonLabel: String,
  testTag: String,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = if (isGranted) Icons.Filled.CheckCircle else icon,
      contentDescription = title,
      tint = if (isGranted) EmeraldActive else AmberPulse,
      modifier = Modifier.size(24.dp),
    )

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = PureSnow,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MutedSteel,
      )
    }

    OutlinedButton(
      onClick = onClick,
      border = BorderStroke(1.dp, if (isGranted) EmeraldActive else SafetyOrange),
      colors =
        ButtonDefaults.outlinedButtonColors(
          containerColor = if (isGranted) EmeraldContainer else DeepOrangeContainer,
          contentColor = if (isGranted) EmeraldActive else WarmAmber,
        ),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
      modifier = Modifier.testTag(testTag),
    ) {
      Text(
        text = buttonLabel,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
private fun SafetyAndFilterCard(
  uiState: AssistantUiState,
  onEditFilterClick: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
    border = BorderStroke(1.dp, SlateBorder),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "PRIVACY & SAFETY SAFEGUARDS",
        style = MaterialTheme.typography.labelLarge,
        color = SafetyOrange,
      )

      Text(
        text =
          "• Manual Confirmation: Every Like requires tapping CONFIRM LIKE.\n" +
            "• Duplicate Guard: Tracks video fingerprints in RAM to prevent re-liking.\n" +
            "• Zero Credential Access: Password fields are ignored; no personal data is collected.\n" +
            "• Security Pause: Stops immediately on CAPTCHA or verification screens.",
        style = MaterialTheme.typography.bodyMedium,
        color = MutedSteel,
      )

      HorizontalDivider(color = SlateBorder)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "AFree Package Match",
            style = MaterialTheme.typography.titleMedium,
            color = PureSnow,
          )
          Text(
            text = "Filter: ${uiState.targetPackageFilter}",
            style = MaterialTheme.typography.labelSmall,
            color = WarmAmber,
          )
        }

        OutlinedButton(
          onClick = onEditFilterClick,
          border = BorderStroke(1.dp, SlateBorder),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = PureSnow),
          modifier = Modifier.testTag("edit_filter_button"),
        ) {
          Text(
            text = stringResource(R.string.btn_edit_package),
            style = MaterialTheme.typography.labelSmall,
          )
        }
      }
    }
  }
}

@Composable
private fun StatusBadge(status: AssistantStatus) {
  val (bg, fg) =
    when (status) {
      AssistantStatus.READY,
      AssistantStatus.SCANNING -> EmeraldContainer to EmeraldActive
      AssistantStatus.AWAITING_CONFIRMATION -> DeepOrangeContainer to WarmAmber
      AssistantStatus.PAUSED_SECURITY_CHECK,
      AssistantStatus.STOPPED -> CrimsonContainer to CrimsonStop
      AssistantStatus.WAITING_FOR_AFREE,
      AssistantStatus.ALREADY_LIKED -> GoldContainer to GoldCaution
    }

  Surface(
    color = bg,
    border = BorderStroke(1.dp, fg),
    shape = RoundedCornerShape(999.dp),
    modifier = Modifier.testTag("status_badge"),
  ) {
    Text(
      text = status.displayLabel,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = fg,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
    )
  }
}

@Composable
private fun EmptyLogCard() {
  Surface(
    color = ObsidianSurface,
    border = BorderStroke(1.dp, SlateBorder),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.Warning,
        contentDescription = null,
        tint = MutedSteel,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = "No actions yet. Grant permissions, tap START, and open AFree to show the floating panel.",
        style = MaterialTheme.typography.bodyMedium,
        color = MutedSteel,
      )
    }
  }
}

@Composable
private fun LogEntryRow(entry: ActionLogEntry) {
  Surface(
    color = GraphiteCard,
    border = BorderStroke(1.dp, SlateBorder),
    shape = MaterialTheme.shapes.small,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = entry.timestampLabel,
        style = MaterialTheme.typography.labelSmall,
        color = SafetyOrange,
      )
      Text(
        text = entry.message,
        style = MaterialTheme.typography.bodyMedium,
        color = PureSnow,
      )
    }
  }
}

@Composable
private fun PackageFilterDialog(
  currentFilter: String,
  onDismiss: () -> Unit,
  onSave: (String) -> Unit,
) {
  var value by remember { mutableStateOf(currentFilter) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    titleContentColor = PureSnow,
    textContentColor = MutedSteel,
    title = {
      Text(
        text = "Target AFree Package Filter",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Default 'afree' matches any installed AFree package name. You can enter a comma-separated package ID if needed.",
          style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
          value = value,
          onValueChange = { value = it },
          singleLine = true,
          label = { Text("Package or keyword") },
          modifier = Modifier.fillMaxWidth().testTag("package_filter_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(value) },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = SafetyOrange,
            contentColor = CarbonBlack,
          ),
      ) {
        Text("Save", style = MaterialTheme.typography.labelLarge)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = MutedSteel)
      }
    },
  )
}
