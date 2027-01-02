package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Assert.assertTrue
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

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `fileProvider resolves receipt cache uri`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val receiptsDir = File(context.cacheDir, "receipts").apply { mkdirs() }
    val sampleFile = File(receiptsDir, "receipt_0001.png").apply {
      writeBytes(byteArrayOf(1, 2, 3))
    }
    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      sampleFile
    )
    assertTrue("Expected content URI from FileProvider", uri.toString().contains("receipt_shares/receipt_0001.png"))
  }

  @Test
  fun `mainActivity launches and switches across all bottom nav tabs without crashing`() {
    composeTestRule.waitUntil(timeoutMillis = 5000) {
      composeTestRule.onAllNodesWithTag("onboarding_skip_button").fetchSemanticsNodes().isNotEmpty() ||
        composeTestRule.onAllNodesWithTag("nav_sell").fetchSemanticsNodes().isNotEmpty()
    }
    if (composeTestRule.onAllNodesWithTag("onboarding_skip_button").fetchSemanticsNodes().isNotEmpty()) {
      composeTestRule.onNodeWithTag("onboarding_skip_button").performClick()
    }
    composeTestRule.waitUntil(timeoutMillis = 5000) {
      composeTestRule.onAllNodesWithTag("nav_sell").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("sell_settings_button").assertExists()

    composeTestRule.onNodeWithTag("nav_stock").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("stock_settings_button").assertExists()

    composeTestRule.onNodeWithTag("nav_utang").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("utang_settings_button").assertExists()

    composeTestRule.onNodeWithTag("nav_insights").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("insights_settings_button").assertExists()

    composeTestRule.onNodeWithTag("nav_sell").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sell_settings_button").assertExists()
  }
}
