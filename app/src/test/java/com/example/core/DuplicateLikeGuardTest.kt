package com.example.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateLikeGuardTest {

  @Test
  fun `marks video as liked and prevents duplicate like`() {
    val guard = DuplicateLikeGuard(maxTrackedVideos = 10, minActionIntervalMs = 1500L)
    val key = DuplicateLikeGuard.computeVideoKey("com.afree.app", listOf("@creator", "Funny clip"))

    assertFalse(guard.hasLiked(key))
    guard.markLiked(key)
    assertTrue(guard.hasLiked(key))
  }

  @Test
  fun `evicts oldest keys when capacity exceeded`() {
    val guard = DuplicateLikeGuard(maxTrackedVideos = 2)
    guard.markLiked("key_1")
    guard.markLiked("key_2")
    guard.markLiked("key_3")

    assertFalse(guard.hasLiked("key_1"))
    assertTrue(guard.hasLiked("key_2"))
    assertTrue(guard.hasLiked("key_3"))
  }

  @Test
  fun `enforces cooldown between confirmed actions`() {
    val guard = DuplicateLikeGuard(minActionIntervalMs = 1500L)
    assertTrue(guard.canPerformConfirmedAction(2000L))
    guard.recordActionTimestamp(2000L)
    assertFalse(guard.canPerformConfirmedAction(2500L))
    assertTrue(guard.canPerformConfirmedAction(3600L))
  }

  @Test
  fun `computes deterministic privacy-preserving hash`() {
    val k1 = DuplicateLikeGuard.computeVideoKey("com.afree.app", listOf("Title A", "Author B"))
    val k2 = DuplicateLikeGuard.computeVideoKey("com.afree.app", listOf("title a", "author b"))
    val k3 = DuplicateLikeGuard.computeVideoKey("com.afree.app", listOf("Title C", "Author B"))

    assertEquals(k1, k2)
    assertNotEquals(k1, k3)
  }
}
