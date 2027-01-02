package com.example.sarisari.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import com.example.ui.theme.SariSariTheme
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun buildReceiptShareFileName(
    prefix: String,
    identifier: String
): String {
    val safePrefix = prefix
        .lowercase(Locale.US)
        .replace(Regex("[^a-z0-9_-]+"), "_")
        .trim('_')
        .ifBlank { "receipt" }
    val safeId = identifier
        .lowercase(Locale.US)
        .replace(Regex("[^a-z0-9_-]+"), "_")
        .trim('_')
        .ifBlank { "ticket" }
    return "${safePrefix}_${safeId}.png"
}

suspend fun captureAndShareReceiptImage(
    context: Context,
    hostView: View,
    fileName: String,
    shareTitle: String,
    receiptContent: @Composable () -> Unit
) {
    val rootViewGroup = hostView.rootView as? ViewGroup
    if (rootViewGroup == null) {
        Toast.makeText(context, "Unable to prepare receipt image.", Toast.LENGTH_SHORT).show()
        return
    }

    val targetWidthPx = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        380f,
        context.resources.displayMetrics
    ).toInt().coerceAtLeast(600)

    val scrollContainer = ScrollView(context).apply {
        alpha = 0f
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        isFocusable = false
        isClickable = false
        translationX = 10_000f
    }

    val composeView = ComposeView(context).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        setContent {
            SariSariTheme {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(16.dp)
                ) {
                    receiptContent()
                }
            }
        }
    }

    var bitmap: Bitmap? = null
    try {
        scrollContainer.addView(
            composeView,
            ViewGroup.LayoutParams(targetWidthPx, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        rootViewGroup.addView(
            scrollContainer,
            ViewGroup.LayoutParams(targetWidthPx, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // Allow WindowRecomposer to compose and settle layout before capturing.
        withFrameNanos { }
        withFrameNanos { }

        val widthSpec = View.MeasureSpec.makeMeasureSpec(targetWidthPx, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        composeView.measure(widthSpec, heightSpec)
        val width = composeView.measuredWidth.coerceAtLeast(targetWidthPx)
        val height = composeView.measuredHeight.coerceAtLeast(1)
        composeView.layout(0, 0, width, height)

        withFrameNanos { }

        val pixelCount = width.toLong() * height.toLong()
        val maxPixels = 20_000_000L
        val scale = if (pixelCount > maxPixels) {
            sqrt(maxPixels.toDouble() / pixelCount.toDouble()).toFloat()
        } else {
            1f
        }
        val bmpWidth = (width * scale).toInt().coerceAtLeast(1)
        val bmpHeight = (height * scale).toInt().coerceAtLeast(1)

        bitmap = createBitmap(bmpWidth, bmpHeight)
        val canvas = Canvas(bitmap)
        if (scale < 1f) {
            canvas.scale(scale, scale)
        }
        composeView.draw(canvas)
    } catch (c: CancellationException) {
        bitmap?.recycle()
        throw c
    } catch (_: Throwable) {
        bitmap?.recycle()
        Toast.makeText(context, "Unable to capture receipt image.", Toast.LENGTH_SHORT).show()
        return
    } finally {
        composeView.disposeComposition()
        rootViewGroup.removeView(scrollContainer)
    }

    val capturedBitmap = bitmap
    try {
        val outputFile = withContext(Dispatchers.IO) {
            val receiptsDir = File(context.cacheDir, "receipts").apply { mkdirs() }
            receiptsDir.listFiles()?.forEach { stale ->
                if (stale.isFile) stale.delete()
            }
            val file = File(receiptsDir, fileName)
            FileOutputStream(file).use { stream ->
                capturedBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                stream.flush()
            }
            file
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outputFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, shareTitle)
            clipData = ClipData.newRawUri(shareTitle, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, shareTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
    } catch (c: CancellationException) {
        throw c
    } catch (_: Throwable) {
        Toast.makeText(context, "No app available to share receipt image.", Toast.LENGTH_SHORT).show()
    } finally {
        capturedBitmap.recycle()
    }
}
