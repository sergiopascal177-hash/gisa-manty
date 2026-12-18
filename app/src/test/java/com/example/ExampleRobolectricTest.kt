package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.AssistantRepository
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Before
  fun resetState() {
    AssistantRepository.stopMonitoring()
    AssistantRepository.resetCompletedLikes()
  }

  @Test
  fun `app name matches AFree Auto Like Lite`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("AFree Auto Like Lite", appName)
  }

  @Test
  fun `dashboard displays start stop controls and updates status`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("AFREE AUTO LIKE").assertIsDisplayed()
    composeTestRule.onNodeWithTag("completed_likes_count").assertIsDisplayed()

    composeTestRule.onNodeWithTag("start_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("WAITING FOR AFREE").assertIsDisplayed()

    composeTestRule.onNodeWithTag("stop_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("STOPPED").assertIsDisplayed()
  }
}
