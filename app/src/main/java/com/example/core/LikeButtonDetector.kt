package com.example.core

import android.graphics.Rect

data class NodeSnapshot(
  val index: Int,
  val viewIdResourceName: String?,
  val text: String?,
  val contentDescription: String?,
  val className: String?,
  val isClickable: Boolean,
  val isEnabled: Boolean,
  val isSelected: Boolean,
  val isPassword: Boolean,
  val isVisibleToUser: Boolean,
  val bounds: Rect = Rect(),
)

sealed class DetectionResult {
  data object NoneFound : DetectionResult()

  data object SecurityCheckDetected : DetectionResult()

  data class AlreadyLiked(val videoKey: String) : DetectionResult()

  data class LikeCandidateFound(
    val snapshotIndex: Int,
    val label: String,
    val videoKey: String,
  ) : DetectionResult()
}

object LikeButtonDetector {
  private val securityKeywords =
    listOf(
      "captcha",
      "verify you are human",
      "security check",
      "unusual activity",
      "are you a robot",
      "puzzle verification",
    )

  private val unlikeKeywords =
    listOf(
      "unlike",
      "liked",
      "remove like",
    )

  private val likeViewIdHints =
    listOf(
      "like",
      "btn_like",
      "iv_like",
      "like_button",
      "thumb_up",
    )

  private val nonLikeViewIdExclusions =
    listOf(
      "dislike",
      "unlike",
      "comment",
      "share",
      "follow",
      "subscribe",
      "download",
    )

  fun analyzeSnapshots(
    packageName: String,
    snapshots: List<NodeSnapshot>,
    duplicateLikeGuard: DuplicateLikeGuard,
  ): DetectionResult {
    // Never inspect password fields; abort immediately on any CAPTCHA or security prompt.
    val safeNodes = snapshots.filter { !it.isPassword && it.isVisibleToUser }
    for (node in safeNodes) {
      val combined = "${node.text.orEmpty()} ${node.contentDescription.orEmpty()}".lowercase()
      if (securityKeywords.any { combined.contains(it) }) {
        return DetectionResult.SecurityCheckDetected
      }
    }

    val contextTokens =
      safeNodes
        .asSequence()
        .filter { !isLikeControl(it) }
        .mapNotNull { it.text?.trim()?.takeIf { t -> t.length in 3..80 } }
        .take(6)
        .toList()

    val videoKey = DuplicateLikeGuard.computeVideoKey(packageName, contextTokens)

    val likeNode = safeNodes.firstOrNull { isLikeControl(it) } ?: return DetectionResult.NoneFound

    if (isAlreadyLikedNode(likeNode) || (videoKey.isNotEmpty() && duplicateLikeGuard.hasLiked(videoKey))) {
      return DetectionResult.AlreadyLiked(videoKey)
    }

    val label =
      likeNode.contentDescription?.takeIf { it.isNotBlank() }
        ?: likeNode.text?.takeIf { it.isNotBlank() }
        ?: "Like"

    return DetectionResult.LikeCandidateFound(
      snapshotIndex = likeNode.index,
      label = label.take(32),
      videoKey = videoKey,
    )
  }

  internal fun isLikeControl(node: NodeSnapshot): Boolean {
    if (!node.isClickable || !node.isEnabled || node.isPassword || !node.isVisibleToUser) {
      return false
    }
    val viewId = node.viewIdResourceName?.lowercase().orEmpty()
    if (nonLikeViewIdExclusions.any { viewId.contains(it) }) {
      return false
    }
    val desc = node.contentDescription?.trim()?.lowercase().orEmpty()
    val text = node.text?.trim()?.lowercase().orEmpty()

    if (unlikeKeywords.any { desc.contains(it) || text == it }) {
      return true // Detected as already liked; handled by isAlreadyLikedNode
    }

    val idMatches = likeViewIdHints.any { viewId.contains(it) }
    val textMatches =
      text == "like" ||
        desc == "like" ||
        desc.startsWith("like ") ||
        desc.contains("like video") ||
        desc.contains("like button")

    return idMatches || textMatches
  }

  internal fun isAlreadyLikedNode(node: NodeSnapshot): Boolean {
    if (node.isSelected) return true
    val desc = node.contentDescription?.trim()?.lowercase().orEmpty()
    val text = node.text?.trim()?.lowercase().orEmpty()
    return unlikeKeywords.any { desc.contains(it) || text == it }
  }
}
