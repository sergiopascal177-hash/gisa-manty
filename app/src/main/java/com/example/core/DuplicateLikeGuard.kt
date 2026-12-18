package com.example.core

import java.security.MessageDigest

/**
 * Prevents repeatedly liking the same video and enforces a minimum interval
 * between confirmed actions to avoid rapid or automated mass engagement.
 */
class DuplicateLikeGuard(
  private val maxTrackedVideos: Int = 100,
  private val minActionIntervalMs: Long = 1_500L,
) {
  private val likedVideoKeys = LinkedHashSet<String>()
  private val insertionOrder = ArrayDeque<String>()
  private var lastActionTimeMs: Long = 0L

  @Synchronized
  fun hasLiked(videoKey: String): Boolean {
    if (videoKey.isBlank()) return false
    return likedVideoKeys.contains(videoKey)
  }

  @Synchronized
  fun markLiked(videoKey: String) {
    if (videoKey.isBlank()) return
    if (likedVideoKeys.add(videoKey)) {
      insertionOrder.addLast(videoKey)
      while (insertionOrder.size > maxTrackedVideos) {
        val oldest = insertionOrder.removeFirst()
        likedVideoKeys.remove(oldest)
      }
    }
  }

  @Synchronized
  fun canPerformConfirmedAction(nowMs: Long): Boolean {
    return nowMs - lastActionTimeMs >= minActionIntervalMs
  }

  @Synchronized
  fun recordActionTimestamp(nowMs: Long) {
    lastActionTimeMs = nowMs
  }

  @Synchronized
  fun clear() {
    likedVideoKeys.clear()
    insertionOrder.clear()
    lastActionTimeMs = 0L
  }

  companion object {
    fun computeVideoKey(packageName: String, visibleTokens: List<String>): String {
      val normalized =
        visibleTokens
          .map { it.trim().lowercase() }
          .filter { it.length >= 2 }
          .distinct()
          .take(8)
          .joinToString("|")
      if (normalized.isEmpty()) return ""
      val digest = MessageDigest.getInstance("SHA-256")
      val bytes = digest.digest("$packageName::$normalized".toByteArray(Charsets.UTF_8))
      return bytes.joinToString("") { "%02x".format(it) }.take(24)
    }
  }
}
