package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.core.AccessibilityBridge
import com.example.core.AssistantRepository
import com.example.core.DetectionResult
import com.example.core.DuplicateLikeGuard
import com.example.core.LikeButtonDetector
import com.example.core.NodeSnapshot
import com.example.core.PackageMatcher

/**
 * Event-driven AccessibilityService that stays idle when AFree is closed, ignores
 * password/sensitive nodes, pauses on security/CAPTCHA screens, and executes Like
 * or Scroll actions ONLY upon explicit user confirmation.
 */
class AFreeAccessibilityService : AccessibilityService(), AccessibilityBridge {

  private val duplicateLikeGuard = DuplicateLikeGuard()
  private var pendingNode: AccessibilityNodeInfo? = null
  private var pendingVideoKey: String = ""
  private var isOverlayRunning = false

  override fun onServiceConnected() {
    super.onServiceConnected()
    AssistantRepository.init(this)
    AssistantRepository.attachAccessibilityBridge(this)
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null) return

    val activeRoot = rootInActiveWindow
    val foregroundPackage = activeRoot?.packageName ?: event.packageName

    // Ignore transient system bars/keyboards only if we aren't leaving AFree
    if (PackageMatcher.shouldIgnoreTransientPackage(event.packageName) && activeRoot == null) {
      return
    }

    val filter = AssistantRepository.state.value.targetPackageFilter
    val isAFreeOpen =
      PackageMatcher.isAFreePackage(
        packageName = foregroundPackage,
        filter = filter,
        ownPackageName = packageName,
      )

    if (!isAFreeOpen) {
      handleAFreeClosed()
      return
    }

    AssistantRepository.onForegroundPackageChanged(isAFreeOpen = true)
    ensureOverlayVisible()

    if (!AssistantRepository.state.value.isMonitoringEnabled) {
      clearPendingTarget()
      return
    }

    val root = activeRoot ?: return
    scanActiveWindow(root, foregroundPackage?.toString().orEmpty())
  }

  override fun onInterrupt() {
    clearPendingTarget()
  }

  override fun onUnbind(intent: Intent?): Boolean {
    cleanupResources()
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    cleanupResources()
    super.onDestroy()
  }

  override fun requestConfirmLike(): Boolean {
    val state = AssistantRepository.state.value
    if (!state.isMonitoringEnabled || !state.isAFreeInForeground) {
      clearPendingTarget()
      return false
    }

    val now = System.currentTimeMillis()
    if (!duplicateLikeGuard.canPerformConfirmedAction(now)) {
      return false
    }

    val node = pendingNode ?: return false
    if (pendingVideoKey.isNotEmpty() && duplicateLikeGuard.hasLiked(pendingVideoKey)) {
      clearPendingTarget()
      AssistantRepository.onDetectionUpdated(DetectionResult.AlreadyLiked(pendingVideoKey))
      return false
    }

    val refreshed = node.refresh()
    if (!refreshed || !node.isClickable || !node.isEnabled || node.isSelected) {
      clearPendingTarget()
      return false
    }

    val clicked = node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    if (clicked) {
      duplicateLikeGuard.recordActionTimestamp(now)
      if (pendingVideoKey.isNotEmpty()) {
        duplicateLikeGuard.markLiked(pendingVideoKey)
      }
      clearPendingTarget()
      AssistantRepository.recordConfirmedLike()
    }
    return clicked
  }

  override fun requestManualScrollNext(): Boolean {
    if (!AssistantRepository.state.value.isAFreeInForeground) return false
    val now = System.currentTimeMillis()
    if (!duplicateLikeGuard.canPerformConfirmedAction(now)) return false

    val metrics = resources.displayMetrics
    val centerX = metrics.widthPixels * 0.5f
    val startY = metrics.heightPixels * 0.74f
    val endY = metrics.heightPixels * 0.26f

    val swipePath =
      Path().apply {
        moveTo(centerX, startY)
        lineTo(centerX, endY)
      }
    val stroke = GestureDescription.StrokeDescription(swipePath, 0L, 260L)
    val gesture = GestureDescription.Builder().addStroke(stroke).build()

    duplicateLikeGuard.recordActionTimestamp(now)
    clearPendingTarget()
    return dispatchGesture(gesture, null, null)
  }

  override fun requestRescan() {
    val activeRoot = rootInActiveWindow ?: return
    val pkg = activeRoot.packageName?.toString().orEmpty()
    val filter = AssistantRepository.state.value.targetPackageFilter
    if (PackageMatcher.isAFreePackage(pkg, filter, packageName) &&
      AssistantRepository.state.value.isMonitoringEnabled
    ) {
      scanActiveWindow(activeRoot, pkg)
    }
  }

  override fun clearPendingTarget() {
    pendingNode = null
    pendingVideoKey = ""
  }

  private fun handleAFreeClosed() {
    clearPendingTarget()
    if (isOverlayRunning) {
      FloatingOverlayService.stop(this)
      isOverlayRunning = false
    }
    if (AssistantRepository.state.value.isAFreeInForeground) {
      AssistantRepository.onForegroundPackageChanged(isAFreeOpen = false)
    }
  }

  private fun ensureOverlayVisible() {
    if (Settings.canDrawOverlays(this)) {
      if (!isOverlayRunning) {
        FloatingOverlayService.startIfAllowed(this)
        isOverlayRunning = true
      }
    } else if (isOverlayRunning) {
      FloatingOverlayService.stop(this)
      isOverlayRunning = false
    }
  }

  private fun scanActiveWindow(root: AccessibilityNodeInfo, pkg: String) {
    val collectedNodes = ArrayList<AccessibilityNodeInfo>(MAX_TRAVERSAL_NODES)
    val snapshots = ArrayList<NodeSnapshot>(MAX_TRAVERSAL_NODES)

    collectNodesBounded(root, collectedNodes, snapshots)

    val result = LikeButtonDetector.analyzeSnapshots(pkg, snapshots, duplicateLikeGuard)
    when (result) {
      is DetectionResult.LikeCandidateFound -> {
        pendingNode = collectedNodes.getOrNull(result.snapshotIndex)
        pendingVideoKey = result.videoKey
      }
      else -> clearPendingTarget()
    }
    AssistantRepository.onDetectionUpdated(result)
  }

  private fun collectNodesBounded(
    root: AccessibilityNodeInfo,
    outNodes: MutableList<AccessibilityNodeInfo>,
    outSnapshots: MutableList<NodeSnapshot>,
  ) {
    val queue = ArrayDeque<AccessibilityNodeInfo>()
    queue.addLast(root)
    val rect = Rect()

    while (queue.isNotEmpty() && outNodes.size < MAX_TRAVERSAL_NODES) {
      val current = queue.removeFirst()
      // Never inspect or expose password nodes
      if (current.isPassword) continue

      val index = outNodes.size
      current.getBoundsInScreen(rect)
      outNodes.add(current)
      outSnapshots.add(
        NodeSnapshot(
          index = index,
          viewIdResourceName = current.viewIdResourceName,
          text = current.text?.toString(),
          contentDescription = current.contentDescription?.toString(),
          className = current.className?.toString(),
          isClickable = current.isClickable,
          isEnabled = current.isEnabled,
          isSelected = current.isSelected,
          isPassword = false,
          isVisibleToUser = current.isVisibleToUser,
          bounds = Rect(rect),
        ),
      )

      val childCount = current.childCount
      for (i in 0 until childCount) {
        if (outNodes.size + queue.size >= MAX_TRAVERSAL_NODES) break
        current.getChild(i)?.let { queue.addLast(it) }
      }
    }
  }

  private fun cleanupResources() {
    clearPendingTarget()
    duplicateLikeGuard.clear()
    if (isOverlayRunning) {
      FloatingOverlayService.stop(this)
      isOverlayRunning = false
    }
    AssistantRepository.detachAccessibilityBridge()
  }

  companion object {
    private const val MAX_TRAVERSAL_NODES = 120
  }
}
