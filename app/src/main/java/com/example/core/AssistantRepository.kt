package com.example.core

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import java.lang.ref.WeakReference
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface AccessibilityBridge {
  fun requestConfirmLike(): Boolean
  fun requestManualScrollNext(): Boolean
  fun requestRescan()
  fun clearPendingTarget()
}

object AssistantRepository {
  private const val PREFS_NAME = "afree_auto_like_prefs"
  private const val KEY_COMPLETED_LIKES = "completed_likes"
  private const val KEY_PACKAGE_FILTER = "target_package_filter"
  private const val MAX_LOG_ENTRIES = 20

  private val _state = MutableStateFlow(AssistantUiState())
  val state: StateFlow<AssistantUiState> = _state.asStateFlow()

  private var bridgeRef: WeakReference<AccessibilityBridge>? = null
  private var prefs: SharedPreferences? = null
  private var logSequence = 0L

  @Synchronized
  fun init(context: Context) {
    if (prefs == null) {
      val appContext = context.applicationContext
      prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val savedLikes = prefs?.getInt(KEY_COMPLETED_LIKES, 0) ?: 0
      val savedFilter =
        prefs?.getString(KEY_PACKAGE_FILTER, AssistantUiState.DEFAULT_PACKAGE_FILTER)
          ?: AssistantUiState.DEFAULT_PACKAGE_FILTER
      _state.update {
        it.copy(
          completedLikes = savedLikes,
          targetPackageFilter = savedFilter,
        )
      }
    }
    syncPermissions(context)
  }

  fun attachAccessibilityBridge(bridge: AccessibilityBridge) {
    bridgeRef = WeakReference(bridge)
    _state.update { it.copy(isAccessibilityEnabled = true) }
  }

  fun detachAccessibilityBridge() {
    bridgeRef?.clear()
    bridgeRef = null
    _state.update {
      it.copy(
        isAccessibilityEnabled = false,
        isAFreeInForeground = false,
        hasPendingLikeCandidate = false,
        pendingLikeLabel = null,
        status = if (it.isMonitoringEnabled) AssistantStatus.WAITING_FOR_AFREE else AssistantStatus.STOPPED,
      )
    }
  }

  fun syncPermissions(context: Context) {
    val overlayGranted = Settings.canDrawOverlays(context)
    val accessibilityEnabled = isAccessibilityServiceEnabled(context)
    val notificationGranted =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
          android.content.pm.PackageManager.PERMISSION_GRANTED
      } else {
        true
      }

    _state.update { current ->
      val nextStatus =
        when {
          !current.isMonitoringEnabled -> AssistantStatus.READY
          !current.isAFreeInForeground -> AssistantStatus.WAITING_FOR_AFREE
          else -> current.status
        }
      current.copy(
        isOverlayGranted = overlayGranted,
        isAccessibilityEnabled = accessibilityEnabled,
        isNotificationGranted = notificationGranted,
        status = nextStatus,
      )
    }
  }

  fun startMonitoring() {
    _state.update { current ->
      val nextStatus =
        if (current.isAFreeInForeground) AssistantStatus.SCANNING else AssistantStatus.WAITING_FOR_AFREE
      current.copy(
        isMonitoringEnabled = true,
        status = nextStatus,
      )
    }
    bridgeRef?.get()?.requestRescan()
    appendLog("Assistant started (awaiting AFree & user confirmation)")
  }

  fun stopMonitoring() {
    bridgeRef?.get()?.clearPendingTarget()
    _state.update { current ->
      current.copy(
        isMonitoringEnabled = false,
        hasPendingLikeCandidate = false,
        pendingLikeLabel = null,
        status = AssistantStatus.STOPPED,
      )
    }
    appendLog("Assistant stopped")
  }

  fun onForegroundPackageChanged(isAFreeOpen: Boolean) {
    _state.update { current ->
      if (!isAFreeOpen) {
        bridgeRef?.get()?.clearPendingTarget()
        current.copy(
          isAFreeInForeground = false,
          hasPendingLikeCandidate = false,
          pendingLikeLabel = null,
          status =
            if (current.isMonitoringEnabled) AssistantStatus.WAITING_FOR_AFREE
            else AssistantStatus.READY,
        )
      } else {
        current.copy(
          isAFreeInForeground = true,
          status =
            if (current.isMonitoringEnabled) AssistantStatus.SCANNING
            else AssistantStatus.READY,
        )
      }
    }
  }

  fun onDetectionUpdated(result: DetectionResult) {
    _state.update { current ->
      if (!current.isMonitoringEnabled || !current.isAFreeInForeground) {
        return@update current.copy(
          hasPendingLikeCandidate = false,
          pendingLikeLabel = null,
        )
      }
      when (result) {
        is DetectionResult.SecurityCheckDetected ->
          current.copy(
            isMonitoringEnabled = false,
            hasPendingLikeCandidate = false,
            pendingLikeLabel = null,
            status = AssistantStatus.PAUSED_SECURITY_CHECK,
          )
        is DetectionResult.AlreadyLiked ->
          current.copy(
            hasPendingLikeCandidate = false,
            pendingLikeLabel = null,
            status = AssistantStatus.ALREADY_LIKED,
          )
        is DetectionResult.LikeCandidateFound ->
          current.copy(
            hasPendingLikeCandidate = true,
            pendingLikeLabel = result.label,
            status = AssistantStatus.AWAITING_CONFIRMATION,
          )
        DetectionResult.NoneFound ->
          current.copy(
            hasPendingLikeCandidate = false,
            pendingLikeLabel = null,
            status = AssistantStatus.SCANNING,
          )
      }
    }
  }

  fun confirmPendingLike(): Boolean {
    val executed = bridgeRef?.get()?.requestConfirmLike() ?: false
    if (!executed) {
      _state.update {
        it.copy(
          hasPendingLikeCandidate = false,
          pendingLikeLabel = null,
          status = if (it.isMonitoringEnabled) AssistantStatus.SCANNING else AssistantStatus.READY,
        )
      }
    }
    return executed
  }

  fun recordConfirmedLike() {
    val newCount = _state.value.completedLikes + 1
    prefs?.edit()?.putInt(KEY_COMPLETED_LIKES, newCount)?.apply()
    _state.update {
      it.copy(
        completedLikes = newCount,
        hasPendingLikeCandidate = false,
        pendingLikeLabel = null,
        status = AssistantStatus.ALREADY_LIKED,
      )
    }
    appendLog("Confirmed Like #$newCount recorded")
  }

  fun requestManualScrollNext(): Boolean {
    val scrolled = bridgeRef?.get()?.requestManualScrollNext() ?: false
    if (scrolled) {
      appendLog("Manual scroll to next video")
    }
    return scrolled
  }

  fun resetCompletedLikes() {
    prefs?.edit()?.putInt(KEY_COMPLETED_LIKES, 0)?.apply()
    _state.update { it.copy(completedLikes = 0) }
    appendLog("Completed likes counter reset to 0")
  }

  fun updatePackageFilter(newFilter: String) {
    val sanitized =
      newFilter.trim().ifEmpty { AssistantUiState.DEFAULT_PACKAGE_FILTER }
    prefs?.edit()?.putString(KEY_PACKAGE_FILTER, sanitized)?.apply()
    _state.update { it.copy(targetPackageFilter = sanitized) }
    appendLog("Updated AFree package filter: $sanitized")
  }

  fun clearLogs() {
    _state.update { it.copy(actionLogs = emptyList()) }
  }

  fun appendLog(message: String) {
    val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
    val entry = ActionLogEntry(id = ++logSequence, timestampLabel = timeStr, message = message)
    _state.update { current ->
      current.copy(actionLogs = (listOf(entry) + current.actionLogs).take(MAX_LOG_ENTRIES))
    }
  }

  fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
      ?: return false
    val enabledServices =
      manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
    val expectedPackage = context.packageName
    return enabledServices.any { info ->
      val serviceInfo = info.resolveInfo?.serviceInfo
      serviceInfo?.packageName == expectedPackage &&
        serviceInfo.name?.endsWith("AFreeAccessibilityService") == true
    } || isEnabledInSecureSettings(context)
  }

  private fun isEnabledInSecureSettings(context: Context): Boolean {
    val enabledList =
      Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
      ) ?: return false
    val componentName =
      ComponentName(context.packageName, "com.example.service.AFreeAccessibilityService")
        .flattenToString()
    val shortName =
      ComponentName(context.packageName, ".service.AFreeAccessibilityService").flattenToString()
    return enabledList.split(':').any {
      it.equals(componentName, ignoreCase = true) || it.equals(shortName, ignoreCase = true)
    }
  }
}
