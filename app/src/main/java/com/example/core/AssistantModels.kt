package com.example.core

enum class AssistantStatus(val displayLabel: String) {
  READY("READY"),
  WAITING_FOR_AFREE("WAITING FOR AFREE"),
  SCANNING("SCANNING"),
  AWAITING_CONFIRMATION("CONFIRM LIKE?"),
  ALREADY_LIKED("ALREADY LIKED"),
  PAUSED_SECURITY_CHECK("PAUSED (SECURITY CHECK)"),
  STOPPED("STOPPED"),
}

data class ActionLogEntry(
  val id: Long,
  val timestampLabel: String,
  val message: String,
)

data class AssistantUiState(
  val isMonitoringEnabled: Boolean = false,
  val isAFreeInForeground: Boolean = false,
  val isAccessibilityEnabled: Boolean = false,
  val isOverlayGranted: Boolean = false,
  val isNotificationGranted: Boolean = true,
  val status: AssistantStatus = AssistantStatus.READY,
  val completedLikes: Int = 0,
  val hasPendingLikeCandidate: Boolean = false,
  val pendingLikeLabel: String? = null,
  val targetPackageFilter: String = DEFAULT_PACKAGE_FILTER,
  val actionLogs: List<ActionLogEntry> = emptyList(),
) {
  val allRequiredPermissionsGranted: Boolean
    get() = isAccessibilityEnabled && isOverlayGranted

  companion object {
    const val DEFAULT_PACKAGE_FILTER = "afree"
  }
}

object PackageMatcher {
  private val ignoredPackages =
    setOf(
      "com.android.systemui",
      "android",
      "com.google.android.inputmethod.latin",
      "com.android.inputmethod.latin",
    )

  fun shouldIgnoreTransientPackage(packageName: CharSequence?): Boolean {
    val pkg = packageName?.toString()?.trim()?.lowercase() ?: return true
    return pkg in ignoredPackages
  }

  fun isAFreePackage(
    packageName: CharSequence?,
    filter: String,
    ownPackageName: String,
  ): Boolean {
    val pkg = packageName?.toString()?.trim()?.lowercase() ?: return false
    if (pkg.isEmpty() || pkg == ownPackageName.lowercase()) return false

    val tokens =
      filter
        .split(",")
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
        .ifEmpty { listOf(AssistantUiState.DEFAULT_PACKAGE_FILTER) }

    return tokens.any { token ->
      if (token.contains('.')) {
        pkg == token || pkg.startsWith("$token.")
      } else {
        pkg.contains(token)
      }
    }
  }
}
