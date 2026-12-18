package com.example.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LikeButtonDetectorTest {

  private fun node(
    index: Int = 0,
    viewId: String? = null,
    text: String? = null,
    desc: String? = null,
    clickable: Boolean = true,
    enabled: Boolean = true,
    selected: Boolean = false,
    password: Boolean = false,
    visible: Boolean = true,
  ) =
    NodeSnapshot(
      index = index,
      viewIdResourceName = viewId,
      text = text,
      contentDescription = desc,
      className = "android.widget.ImageButton",
      isClickable = clickable,
      isEnabled = enabled,
      isSelected = selected,
      isPassword = password,
      isVisibleToUser = visible,
    )

  @Test
  fun `detects eligible like button and requires confirmation`() {
    val guard = DuplicateLikeGuard()
    val nodes =
      listOf(
        node(index = 0, text = "@neoncreator", clickable = false),
        node(index = 1, viewId = "com.afree.app:id/btn_like", desc = "Like video"),
      )

    val result = LikeButtonDetector.analyzeSnapshots("com.afree.app", nodes, guard)
    assertTrue(result is DetectionResult.LikeCandidateFound)
    val found = result as DetectionResult.LikeCandidateFound
    assertEquals(1, found.snapshotIndex)
  }

  @Test
  fun `rejects already selected or unliked button`() {
    val guard = DuplicateLikeGuard()
    val nodes =
      listOf(
        node(index = 0, text = "@neoncreator", clickable = false),
        node(index = 1, viewId = "com.afree.app:id/btn_like", desc = "Unlike", selected = true),
      )

    val result = LikeButtonDetector.analyzeSnapshots("com.afree.app", nodes, guard)
    assertTrue(result is DetectionResult.AlreadyLiked)
  }

  @Test
  fun `pauses immediately when captcha or security prompt appears`() {
    val guard = DuplicateLikeGuard()
    val nodes =
      listOf(
        node(index = 0, text = "Verify you are human to continue", clickable = false),
        node(index = 1, viewId = "com.afree.app:id/btn_like", desc = "Like"),
      )

    val result = LikeButtonDetector.analyzeSnapshots("com.afree.app", nodes, guard)
    assertEquals(DetectionResult.SecurityCheckDetected, result)
  }

  @Test
  fun `ignores password fields and non-afree packages`() {
    val guard = DuplicateLikeGuard()
    val nodes =
      listOf(
        node(index = 0, viewId = "com.afree.app:id/btn_like", desc = "Like", password = true),
      )

    val result = LikeButtonDetector.analyzeSnapshots("com.afree.app", nodes, guard)
    assertEquals(DetectionResult.NoneFound, result)

    assertTrue(PackageMatcher.isAFreePackage("com.afree.video", "afree", "com.aistudio.afreeautolikelite.vkmxqt"))
    assertFalse(PackageMatcher.isAFreePackage("com.aistudio.afreeautolikelite.vkmxqt", "afree", "com.aistudio.afreeautolikelite.vkmxqt"))
    assertFalse(PackageMatcher.isAFreePackage("com.android.settings", "afree", "com.aistudio.afreeautolikelite.vkmxqt"))
  }
}
