package com.example.sarisari.scanner

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.sarisari.data.local.entity.ProductEntity
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

@Composable
fun BarcodeScannerOverlay(
    onBarcodeScanned: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    beepEnabled: Boolean = true,
    vibrationEnabled: Boolean = true,
    title: String = "Align barcode inside the box",
    scannedProduct: ProductEntity? = null,
    quantity: Int = 0,
    lowStockThreshold: Int = 5,
    isRestockMode: Boolean = false,
    onQuantityChange: (Int) -> Unit = {},
    onConfirmRestock: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var showManualEntry by remember { mutableStateOf(false) }
    var manualBarcode by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(scannedProduct?.id, scannedProduct?.stockQty) {
        if (scannedProduct != null && hasCameraPermission) {
            showManualEntry = false
        }
    }

    val view = LocalView.current
    val useWhiteStatusBarIcons = hasCameraPermission && !showManualEntry
    DisposableEffect(view, useWhiteStatusBarIcons) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousLightStatusBars = controller?.isAppearanceLightStatusBars ?: true
        if (controller != null && useWhiteStatusBarIcons) {
            controller.isAppearanceLightStatusBars = false
        }
        onDispose {
            if (controller != null) {
                controller.isAppearanceLightStatusBars = previousLightStatusBars
            }
        }
    }

    if (!hasCameraPermission || showManualEntry) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.statusBars
                            .union(WindowInsets.navigationBars)
                            .union(WindowInsets.ime)
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = if (showManualEntry) Icons.Rounded.Keyboard else Icons.Rounded.PhotoCamera,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (showManualEntry) "Enter Barcode Manually" else "Camera Access Needed",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (showManualEntry) {
                        "Type the numbers printed below the barcode stripes."
                    } else {
                        "Allow camera access to scan product barcodes offline, or type the code manually."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                OutlinedTextField(
                    value = manualBarcode,
                    onValueChange = { manualBarcode = it.filter { ch -> ch.isLetterOrDigit() } },
                    label = { Text("Barcode number") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_barcode_input")
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val trimmed = manualBarcode.trim()
                        if (trimmed.isNotEmpty()) {
                            onBarcodeScanned(trimmed)
                            manualBarcode = ""
                        }
                    },
                    enabled = manualBarcode.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("manual_barcode_submit")
                ) {
                    Text("Look Up Barcode")
                }
                if (!hasCameraPermission) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Allow Camera")
                    }
                } else {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showManualEntry = false }) {
                        Text("Switch to Camera")
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
        return
    }

    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var flashSuccess by remember { mutableStateOf(false) }

    val feedback = remember { ScanFeedback(context) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val mainExecutor = remember { ContextCompat.getMainExecutor(context) }
    val currentBeepEnabled by rememberUpdatedState(beepEnabled)
    val currentVibrationEnabled by rememberUpdatedState(vibrationEnabled)
    val currentOnBarcodeScanned by rememberUpdatedState(onBarcodeScanned)

    val analyzer = remember {
        StoreBarcodeAnalyzer { code ->
            mainExecutor.execute {
                feedback.playSuccess(
                    beepEnabled = currentBeepEnabled,
                    vibrationEnabled = currentVibrationEnabled
                )
                flashSuccess = true
                currentOnBarcodeScanned(code)
            }
        }
    }

    LaunchedEffect(flashSuccess) {
        if (flashSuccess) {
            delay(280L)
            flashSuccess = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            analyzer.release()
            feedback.release()
            executor.shutdown()
        }
    }

    val reticleColor by animateColorAsState(
        targetValue = if (flashSuccess) Color(0xFF32D74B) else Color.White,
        label = "reticleColor"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val totalHeight = maxHeight
        val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }

                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener({
                    try {
                        val provider = providerFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }

                        val resolutionSelector = ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    Size(1280, 720),
                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                )
                            )
                            .build()

                        val imageAnalysis = ImageAnalysis.Builder()
                            .setResolutionSelector(resolutionSelector)
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { it.setAnalyzer(executor, analyzer) }

                        provider.unbindAll()
                        camera = provider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageAnalysis
                        )
                        camera?.cameraControl?.setZoomRatio(1.2f)
                    } catch (_: Exception) {
                        showManualEntry = true
                    }
                }, mainExecutor)

                previewView
            }
        )

        // Dimmed mask with transparent center reticle matching Analyzer ROI
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(Color.Black.copy(alpha = 0.56f))
            val boxWidth = size.width * 0.72f
            val boxHeight = size.height * 0.28f
            val topLeft = Offset(
                (size.width - boxWidth) / 2f,
                (size.height - boxHeight) / 2f
            )
            drawRoundRect(
                color = Color.Transparent,
                topLeft = topLeft,
                size = androidx.compose.ui.geometry.Size(boxWidth, boxHeight),
                cornerRadius = CornerRadius(24.dp.toPx()),
                blendMode = BlendMode.Clear
            )
            drawRoundRect(
                color = reticleColor,
                topLeft = topLeft,
                size = androidx.compose.ui.geometry.Size(boxWidth, boxHeight),
                cornerRadius = CornerRadius(24.dp.toPx()),
                style = Stroke(width = 3.dp.toPx())
            )
        }

        // Top region above camera cutout: scanned product rectangle card
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(totalHeight * 0.36f)
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
        ) {
            AnimatedVisibility(
                visible = scannedProduct != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                if (scannedProduct != null) {
                    ScannedProductCard(
                        product = scannedProduct,
                        currentCount = quantity,
                        lowStockThreshold = lowStockThreshold,
                        isRestockMode = isRestockMode
                    )
                }
            }
        }

        // Bottom region below camera cutout: -5..+5 controls, optional Restock Confirm, hint pill, and bottom-right actions
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .then(
                    if (isImeVisible) Modifier.wrapContentHeight()
                    else Modifier.height(totalHeight * 0.36f)
                )
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    top = 12.dp,
                    bottom = if (isImeVisible) 12.dp else 20.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (isImeVisible) Arrangement.spacedBy(8.dp) else Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = scannedProduct != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    if (scannedProduct != null) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScannerQuantityControlBar(
                                productId = scannedProduct.id,
                                quantity = quantity,
                                onQuantityChange = onQuantityChange
                            )
                            if (isRestockMode && onConfirmRestock != null) {
                                Button(
                                    onClick = onConfirmRestock,
                                    enabled = quantity > 0,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("scanner_confirm_restock_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (quantity > 0) "Confirm +$quantity Stock" else "Enter qty to add",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!isImeVisible) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (scannedProduct == null) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (flashSuccess) "Barcode captured!" else title,
                                color = if (flashSuccess) Color(0xFF32D74B) else Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                            )
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.align(Alignment.CenterEnd),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { showManualEntry = true },
                                modifier = Modifier
                                    .size(52.dp)
                                    .background(Color.Black.copy(alpha = 0.54f), CircleShape)
                                    .testTag("scanner_manual_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Keyboard,
                                    contentDescription = "Enter barcode manually",
                                    tint = Color.White
                                )
                            }

                            IconButton(
                                onClick = {
                                    val next = !torchEnabled
                                    torchEnabled = next
                                    camera?.cameraControl?.enableTorch(next)
                                },
                                modifier = Modifier
                                    .size(52.dp)
                                    .background(
                                        if (torchEnabled) Color.White else Color.Black.copy(alpha = 0.54f),
                                        CircleShape
                                    )
                                    .testTag("scanner_torch_button")
                            ) {
                                Icon(
                                    imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                    contentDescription = if (torchEnabled) "Turn off flash" else "Turn on flash",
                                    tint = if (torchEnabled) Color.Black else Color.White
                                )
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(52.dp)
                                    .background(Color.Black.copy(alpha = 0.54f), CircleShape)
                                    .testTag("scanner_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close scanner",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
