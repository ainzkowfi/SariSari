package com.example

import android.content.Context
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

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
}
