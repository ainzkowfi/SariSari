package com.example.sarisari.scanner

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.atomic.AtomicBoolean

class StoreBarcodeAnalyzer(
    private val releaseAbsentMs: Long = 900L,
    private val switchCooldownMs: Long = 450L,
    private val onBarcodeConfirmed: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private val options = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(
            Barcode.FORMAT_EAN_13,
            Barcode.FORMAT_EAN_8,
            Barcode.FORMAT_UPC_A,
            Barcode.FORMAT_UPC_E,
            Barcode.FORMAT_CODE_128
        )
        .build()

    private val scanner = BarcodeScanning.getClient(options)
    private val isProcessing = AtomicBoolean(false)

    private var pendingValue: String? = null
    private var pendingCount: Int = 0
    private var heldValue: String? = null
    private var lastSeenHeldTime: Long = 0L
    private var lastConfirmedTime: Long = 0L

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null || !isProcessing.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }

        val rotation = imageProxy.imageInfo.rotationDegrees
        val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
        val frameWidth = if (rotation % 180 == 0) imageProxy.width else imageProxy.height
        val frameHeight = if (rotation % 180 == 0) imageProxy.height else imageProxy.width

        scanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                val now = System.currentTimeMillis()
                val match = barcodes.firstOrNull { barcode ->
                    val raw = barcode.rawValue ?: return@firstOrNull false
                    val box = barcode.boundingBox ?: return@firstOrNull false
                    val cx = box.exactCenterX() / frameWidth
                    val cy = box.exactCenterY() / frameHeight
                    cx in 0.16f..0.84f && cy in 0.25f..0.75f &&
                        raw.length in 6..18
                }

                val value = match?.rawValue
                if (value == null) {
                    pendingValue = null
                    pendingCount = 0
                    // Re-arm the held barcode only after it leaves the frame for releaseAbsentMs
                    if (heldValue != null && (now - lastSeenHeldTime) >= releaseAbsentMs) {
                        heldValue = null
                    }
                } else if (value == heldValue) {
                    // Product is still held in front of the camera — keep it locked and never re-add
                    lastSeenHeldTime = now
                    pendingValue = null
                    pendingCount = 0
                } else {
                    if (heldValue != null && (now - lastSeenHeldTime) >= releaseAbsentMs) {
                        heldValue = null
                    }

                    if (value == pendingValue) {
                        pendingCount++
                    } else {
                        pendingValue = value
                        pendingCount = 1
                    }

                    val pastSwitchCooldown = (now - lastConfirmedTime) >= switchCooldownMs
                    if (pendingCount >= 2 && pastSwitchCooldown) {
                        heldValue = value
                        lastSeenHeldTime = now
                        lastConfirmedTime = now
                        pendingValue = null
                        pendingCount = 0
                        onBarcodeConfirmed(value)
                    }
                }
            }
            .addOnCompleteListener {
                isProcessing.set(false)
                imageProxy.close()
            }
    }

    fun release() {
        scanner.close()
    }
}
