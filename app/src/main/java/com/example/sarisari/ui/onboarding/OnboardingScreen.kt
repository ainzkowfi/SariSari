package com.example.sarisari.ui.onboarding

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextOverflow
import com.example.sarisari.data.local.StoreSettings
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.scanner.BarcodeScannerOverlay
import com.example.sarisari.scanner.ScanFeedback
import com.example.sarisari.ui.inventory.ProductFormSheet
import com.example.ui.theme.AppHeaderWash
import com.example.ui.theme.StoreTheme
import kotlinx.coroutines.launch

private const val ONBOARDING_PAGE_COUNT = 5

@Composable
fun OnboardingScreen(
    initialSettings: StoreSettings,
    products: List<ProductEntity>,
    isReplay: Boolean,
    onAddProduct: (
        name: String,
        barcode: String?,
        unitsPerPack: Int,
        costPriceCents: Long,
        sellingPriceCents: Long,
        stockQty: Int,
        reorderThreshold: Int,
        isFavorite: Boolean,
        imagePath: String?,
        onSaved: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onComplete: (storeName: String, lowStockThreshold: Int, beepEnabled: Boolean, vibrationEnabled: Boolean) -> Unit,
    onSkip: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { ONBOARDING_PAGE_COUNT })

    val hideKeyboard: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    LaunchedEffect(pagerState.currentPage) {
        hideKeyboard()
    }

    var storeNameInput by remember(initialSettings.storeName) {
        mutableStateOf(
            if (initialSettings.storeName == "My Sari-Sari Store") "" else initialSettings.storeName
        )
    }
    var lowStockInput by remember(initialSettings.lowStockThreshold) {
        mutableStateOf(initialSettings.lowStockThreshold.toString())
    }
    var beepEnabled by remember(initialSettings.beepEnabled) {
        mutableStateOf(initialSettings.beepEnabled)
    }
    var vibrationEnabled by remember(initialSettings.vibrationEnabled) {
        mutableStateOf(initialSettings.vibrationEnabled)
    }

    val scanFeedback = remember(context) { ScanFeedback(context) }
    DisposableEffect(scanFeedback) {
        onDispose { scanFeedback.release() }
    }

    var cameraGranted by remember { mutableStateOf(hasCameraPermission(context)) }
    var updatesInstallGranted by remember { mutableStateOf(canInstallAppUpdates(context)) }
    var hasPromptedCamera by remember { mutableStateOf(false) }

    // Step 5 product creation modal & scanner state
    var showOnboardingProductForm by remember { mutableStateOf(false) }
    var scannedPrefillBarcode by remember { mutableStateOf<String?>(null) }
    var step5Error by remember { mutableStateOf<String?>(null) }
    var step5Status by remember { mutableStateOf<String?>(null) }
    var showOnboardingScanner by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPromptedCamera = true
        cameraGranted = granted || hasCameraPermission(context)
    }

    val settingsReturnLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        cameraGranted = hasCameraPermission(context)
        updatesInstallGranted = canInstallAppUpdates(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                cameraGranted = hasCameraPermission(context)
                updatesInstallGranted = canInstallAppUpdates(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val resolvedLowStock = (lowStockInput.toIntOrNull() ?: initialSettings.lowStockThreshold).coerceAtLeast(0)

    if (showOnboardingScanner) {
        BackHandler { showOnboardingScanner = false }
        BarcodeScannerOverlay(
            beepEnabled = beepEnabled,
            vibrationEnabled = vibrationEnabled,
            title = "Scan a product barcode",
            onBarcodeScanned = { code ->
                showOnboardingScanner = false
                val exists = products.any { it.barcode == code }
                if (exists) {
                    step5Error = "Barcode $code is already in your store."
                    step5Status = null
                } else {
                    scannedPrefillBarcode = code
                    step5Error = null
                    step5Status = null
                    showOnboardingProductForm = true
                }
            },
            onDismiss = { showOnboardingScanner = false }
        )
        return
    }

    if (showOnboardingProductForm) {
        ProductFormSheet(
            existing = null,
            prefillBarcode = scannedPrefillBarcode,
            isUnknownBarcodeMode = false,
            onDismiss = {
                showOnboardingProductForm = false
                scannedPrefillBarcode = null
            },
            onSave = { name, barcode, unitsPerPack, costPriceCents, sellingPriceCents, stockQty, _, isFavorite, imagePath ->
                onAddProduct(
                    name,
                    barcode,
                    unitsPerPack,
                    costPriceCents,
                    sellingPriceCents,
                    stockQty,
                    resolvedLowStock,
                    isFavorite,
                    imagePath,
                    {
                        showOnboardingProductForm = false
                        scannedPrefillBarcode = null
                        step5Error = null
                        step5Status = "Added \"$name\""
                    },
                    { msg ->
                        showOnboardingProductForm = false
                        scannedPrefillBarcode = null
                        step5Error = msg
                        step5Status = null
                    }
                )
            }
        )
    }

    BackHandler(enabled = pagerState.currentPage > 0 || isReplay) {
        hideKeyboard()
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else if (isReplay) {
            onSkip()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppHeaderWash(modifier = Modifier.align(Alignment.TopCenter))
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top step pill + Skip / Close action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = StoreTheme.semantics.brandContainer
                ) {
                    Text(
                        text = "Step ${pagerState.currentPage + 1} of $ONBOARDING_PAGE_COUNT",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                TextButton(
                    onClick = {
                        hideKeyboard()
                        onSkip()
                    },
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text(
                        text = if (isReplay) "Close" else "Skip",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        when (page) {
                            0 -> WelcomeStepContent()
                            1 -> StoreIdentityStepContent(
                                storeNameInput = storeNameInput,
                                onStoreNameChange = { storeNameInput = it },
                                lowStockInput = lowStockInput,
                                resolvedLowStock = resolvedLowStock,
                                onLowStockChange = { lowStockInput = it.filter { ch -> ch.isDigit() }.take(4) },
                                onStepLowStock = { delta ->
                                    val next = (resolvedLowStock + delta).coerceIn(0, 9999)
                                    lowStockInput = next.toString()
                                }
                            )
                            2 -> ScanFeedbackStepContent(
                                beepEnabled = beepEnabled,
                                vibrationEnabled = vibrationEnabled,
                                onBeepChange = { beepEnabled = it },
                                onVibrationChange = { vibrationEnabled = it },
                                onTestCue = {
                                    scanFeedback.playSuccess(
                                        beepEnabled = beepEnabled,
                                        vibrationEnabled = vibrationEnabled
                                    )
                                }
                            )
                            3 -> PermissionsStepContent(
                                cameraGranted = cameraGranted,
                                showOpenAppSettingsForCamera = !cameraGranted &&
                                    hasPromptedCamera &&
                                    !shouldShowCameraRationale(context),
                                updatesInstallGranted = updatesInstallGranted,
                                onRequestCamera = {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                                onOpenAppSettings = {
                                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                    settingsReturnLauncher.launch(intent)
                                },
                                onOpenUnknownAppsSettings = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        }
                                        settingsReturnLauncher.launch(intent)
                                    }
                                }
                            )
                            4 -> StockYourShelvesStepContent(
                                products = products,
                                errorMessage = step5Error,
                                statusMessage = step5Status,
                                onAddManually = {
                                    hideKeyboard()
                                    step5Error = null
                                    scannedPrefillBarcode = null
                                    showOnboardingProductForm = true
                                },
                                onAddViaScanner = {
                                    hideKeyboard()
                                    step5Error = null
                                    showOnboardingScanner = true
                                },
                                onDeleteProduct = onDeleteProduct
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }

            // Bottom indicator dots + Back / Next / Finish CTA
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)
                    Spacer(Modifier.height(12.dp))

                    // Page progress capsules
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(ONBOARDING_PAGE_COUNT) { index ->
                            val selected = index == pagerState.currentPage
                            val dotWidth by animateDpAsState(
                                targetValue = if (selected) 24.dp else 8.dp,
                                label = "dot_width"
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    StoreTheme.semantics.divider
                                },
                                label = "dot_color"
                            )
                            Box(
                                modifier = Modifier
                                    .width(dotWidth)
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (pagerState.currentPage > 0) {
                            OutlinedButton(
                                onClick = {
                                    hideKeyboard()
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(0.45f)
                                    .height(52.dp)
                                    .testTag("onboarding_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Back", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        val isLastPage = pagerState.currentPage == ONBOARDING_PAGE_COUNT - 1
                        Button(
                            onClick = {
                                hideKeyboard()
                                if (!isLastPage) {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                } else {
                                    onComplete(
                                        storeNameInput.trim().ifEmpty { "My Sari-Sari Store" },
                                        resolvedLowStock,
                                        beepEnabled,
                                        vibrationEnabled
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("onboarding_primary_button")
                        ) {
                            Text(
                                text = when {
                                    !isLastPage -> "Next"
                                    isReplay -> "Save & Return"
                                    else -> "Finish & Start Selling"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isLastPage) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun WelcomeStepContent() {
    SariSariMascotVector(mood = MascotMood.WELCOME_WAVE)
    Spacer(Modifier.height(14.dp))
    Text(
        text = "Welcome to Sari-Sari",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Your friendly counter helper for quick sales, stock tracking, and utang notes—all offline on your phone.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(18.dp))

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OnboardingFeatureTile(
            icon = Icons.Rounded.QrCodeScanner,
            title = "Scan or Quick-Tap to Sell",
            description = "Ring up barcoded packs fast or pin loose items like candies and eggs for one-tap checkout."
        )
        OnboardingFeatureTile(
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            title = "Utang & Image Receipts",
            description = "Track customer credit or kulang balances and share clean receipt images with one tap."
        )
        OnboardingFeatureTile(
            icon = Icons.Rounded.Inventory2,
            title = "Smart Restock Alerts",
            description = "See low-stock warnings automatically before fast-moving store staples run empty."
        )
    }
}

@Composable
private fun StoreIdentityStepContent(
    storeNameInput: String,
    onStoreNameChange: (String) -> Unit,
    lowStockInput: String,
    resolvedLowStock: Int,
    onLowStockChange: (String) -> Unit,
    onStepLowStock: (Int) -> Unit
) {
    SariSariMascotVector(mood = MascotMood.STORE_SIGN)
    Spacer(Modifier.height(14.dp))
    Text(
        text = "Name Your Tindahan",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Personalize your store title and pick how many pieces left trigger a low-stock alert.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(18.dp))

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, StoreTheme.semantics.divider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = storeNameInput,
                onValueChange = onStoreNameChange,
                label = { Text("Store name") },
                placeholder = { Text("My Sari-Sari Store") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                supportingText = {
                    Text("Shown at the top of your counter and on every printed or shared receipt.")
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_store_name_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Low-stock alert threshold (pcs)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = { onStepLowStock(-1) },
                        enabled = resolvedLowStock > 0,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.testTag("onboarding_low_stock_minus")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease low stock count"
                        )
                    }

                    OutlinedTextField(
                        value = lowStockInput,
                        onValueChange = onLowStockChange,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            textAlign = TextAlign.Center,
                            fontFeatureSettings = "tnum"
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_low_stock_input")
                    )

                    FilledTonalIconButton(
                        onClick = { onStepLowStock(1) },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.testTag("onboarding_low_stock_plus")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase low stock count"
                        )
                    }
                }
                Text(
                    text = "Items with $resolvedLowStock pcs or fewer appear under Low Stock.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    OnboardingTipCard(
        tip = "Store Tip: 5 pcs works well for snacks and canned goods—you can change this anytime in Settings."
    )
}

@Composable
private fun ScanFeedbackStepContent(
    beepEnabled: Boolean,
    vibrationEnabled: Boolean,
    onBeepChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onTestCue: () -> Unit
) {
    SariSariMascotVector(mood = MascotMood.SCANNER_CUE)
    Spacer(Modifier.height(14.dp))
    Text(
        text = "Scanner Sounds & Feel",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Pick how your phone confirms every barcode scan when checking out or restocking.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(18.dp))

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, StoreTheme.semantics.divider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(StoreTheme.semantics.brandContainer, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column {
                        Text("Scan Beep Sound", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Crisp POS tone when a barcode matches",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = beepEnabled,
                    onCheckedChange = onBeepChange,
                    modifier = Modifier.testTag("onboarding_beep_switch")
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(StoreTheme.semantics.warningContainer, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = null,
                            tint = StoreTheme.semantics.warning
                        )
                    }
                    Column {
                        Text("Scan Haptic Vibration", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Short pulse felt in your hand on scan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = vibrationEnabled,
                    onCheckedChange = onVibrationChange,
                    modifier = Modifier.testTag("onboarding_vibration_switch")
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = StoreTheme.semantics.divider)

            OutlinedButton(
                onClick = onTestCue,
                enabled = beepEnabled || vibrationEnabled,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("onboarding_test_cue_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (beepEnabled || vibrationEnabled) "Test Scan Cue" else "Enable a cue above to test",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    OnboardingTipCard(
        tip = "Store Tip: Keep vibration turned on for busy street fronts when jeepneys or music drown out beeps."
    )
}

@Composable
private fun PermissionsStepContent(
    cameraGranted: Boolean,
    showOpenAppSettingsForCamera: Boolean,
    updatesInstallGranted: Boolean,
    onRequestCamera: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenUnknownAppsSettings: () -> Unit
) {
    SariSariMascotVector(mood = MascotMood.PERMISSIONS_SHIELD)
    Spacer(Modifier.height(14.dp))
    Text(
        text = "Ready Your Permissions",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Grant access below so your barcode scanner, product photos, and app updates work right away.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(18.dp))

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PermissionSetupCard(
            icon = Icons.Rounded.PhotoCamera,
            title = "Camera Access",
            badgeText = if (cameraGranted) "Allowed" else "Needed",
            isGranted = cameraGranted,
            isEssential = true,
            description = "Scans product barcodes for fast checkout/restocking and captures product photos.",
            buttonLabel = when {
                cameraGranted -> "Camera Ready"
                showOpenAppSettingsForCamera -> "Open App Settings"
                else -> "Allow Camera"
            },
            buttonTag = "onboarding_camera_permission_button",
            onAction = if (showOpenAppSettingsForCamera) onOpenAppSettings else onRequestCamera
        )

        PermissionSetupCard(
            icon = Icons.Rounded.SystemUpdateAlt,
            title = "App Updates Install Access",
            badgeText = if (updatesInstallGranted) "Allowed" else "Optional",
            isGranted = updatesInstallGranted,
            isEssential = false,
            description = "Allows Sari-Sari to install new app releases directly when updates arrive from GitHub.",
            buttonLabel = if (updatesInstallGranted) "Updates Ready" else "Allow App Updates",
            buttonTag = "onboarding_updates_permission_button",
            onAction = onOpenUnknownAppsSettings
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = StoreTheme.semantics.cardSubtle,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = StoreTheme.semantics.profit,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Included automatically: Internet (update checks) & Vibration (scan haptics).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    OnboardingTipCard(
        tip = "Store Tip: Your sales and inventory stay 100% private on your phone. You can skip updates access and enable it later."
    )
}

@Composable
private fun StockYourShelvesStepContent(
    products: List<ProductEntity>,
    errorMessage: String?,
    statusMessage: String?,
    onAddManually: () -> Unit,
    onAddViaScanner: () -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit
) {
    var pendingDeleteProduct by remember { mutableStateOf<ProductEntity?>(null) }
    SariSariMascotVector(mood = MascotMood.SHELF_STOCK, size = 124.dp)
    Spacer(Modifier.height(12.dp))
    Text(
        text = "Stock Your Shelves",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Add your first products manually or scan their barcodes. No-SKU items appear on the Quick-Tap Grid automatically.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(20.dp))

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onAddManually,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("onboarding_add_manual_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("Add Manually", style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
            onClick = onAddViaScanner,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("onboarding_add_scanner_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.QrCodeScanner,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("Add via Scanner", style = MaterialTheme.typography.labelLarge)
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = StoreTheme.semantics.danger,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (statusMessage != null) {
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = StoreTheme.semantics.profit,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (products.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, StoreTheme.semantics.divider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 10.dp)) {
                Text(
                    text = "Added Products (${products.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
                val previewItems = remember(products) { products.sortedByDescending { it.id }.take(12) }
                previewItems.forEachIndexed { idx, prod ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = prod.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(prod.sellingPriceCents.toPesoString())
                                    append(" · ${prod.stockQty} pcs")
                                    if (prod.barcode == null) append(" · No SKU")
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { pendingDeleteProduct = prod },
                            modifier = Modifier.testTag("onboarding_delete_product_${prod.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove ${prod.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (idx < previewItems.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = StoreTheme.semantics.divider,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
                if (products.size > 12) {
                    Text(
                        text = "...and ${products.size - 12} more items in Stock",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    OnboardingTipCard(
        tip = "Store Tip: You can skip this step and add items anytime from the Stock tab."
    )

    val productToDelete = pendingDeleteProduct
    if (productToDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteProduct = null },
            title = { Text("Delete ${productToDelete.name}?") },
            text = {
                Text("This removes the item from your Stock list.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteProduct = null
                        onDeleteProduct(productToDelete)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StoreTheme.semantics.danger,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_onboarding_product_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProduct = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun OnboardingFeatureTile(
    icon: ImageVector,
    title: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, StoreTheme.semantics.divider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(StoreTheme.semantics.brandContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PermissionSetupCard(
    icon: ImageVector,
    title: String,
    badgeText: String,
    isGranted: Boolean,
    isEssential: Boolean,
    description: String,
    buttonLabel: String,
    buttonTag: String,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, StoreTheme.semantics.divider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                color = if (isGranted) StoreTheme.semantics.profitContainer else StoreTheme.semantics.brandContainer,
                                shape = RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isGranted) StoreTheme.semantics.profit else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                val badgeBg: Color
                val badgeFg: Color
                when {
                    isGranted -> {
                        badgeBg = StoreTheme.semantics.profitContainer
                        badgeFg = StoreTheme.semantics.profit
                    }
                    isEssential -> {
                        badgeBg = StoreTheme.semantics.warningContainer
                        badgeFg = StoreTheme.semantics.warning
                    }
                    else -> {
                        badgeBg = StoreTheme.semantics.cardSubtle
                        badgeFg = MaterialTheme.colorScheme.onSurfaceVariant
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = onAction,
                enabled = !isGranted,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(buttonTag)
            ) {
                if (isGranted) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = StoreTheme.semantics.profit,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun OnboardingTipCard(tip: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StoreTheme.semantics.brandContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = tip,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun hasCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

private fun canInstallAppUpdates(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.packageManager.canRequestPackageInstalls()
    } else {
        true
    }

private fun shouldShowCameraRationale(context: Context): Boolean {
    val activity = context.findActivity() ?: return true
    return ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
