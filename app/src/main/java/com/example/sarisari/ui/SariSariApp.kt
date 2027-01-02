package com.example.sarisari.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.QrCodeScanner
import android.provider.OpenableColumns
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.BuildConfig
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.scanner.BarcodeScannerOverlay
import com.example.sarisari.ui.components.DailySalesTicketDialog
import com.example.sarisari.ui.components.FloatingBlobNavBar
import com.example.sarisari.ui.components.FloatingNavItem
import com.example.sarisari.ui.components.SaleTicketDialog
import com.example.sarisari.ui.components.SpeedDialAction
import com.example.sarisari.ui.components.SpeedDialOverlay
import com.example.sarisari.ui.components.StoreTabHeader
import com.example.sarisari.ui.components.UpdateAvailableDialog
import com.example.sarisari.ui.insights.InsightsScreen
import com.example.sarisari.ui.insights.StoreSettingsSheet
import com.example.sarisari.ui.inventory.ProductFormSheet
import com.example.sarisari.ui.onboarding.OnboardingScreen
import com.example.sarisari.ui.restock.RestockItemSheet
import com.example.sarisari.ui.restock.StockingListModal
import com.example.sarisari.ui.sell.CurrentSaleScreen
import com.example.sarisari.ui.sell.SellScreen
import com.example.sarisari.ui.stock.StockScreen
import com.example.sarisari.ui.utang.UtangScreen
import com.example.ui.theme.StoreTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class StoreTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    SELL("sell", "Sell", Icons.Rounded.PointOfSale, Icons.Outlined.PointOfSale),
    STOCK("stock", "Stock", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
    UTANG("utang", "Utang", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    INSIGHTS("insights", "Insights", Icons.Rounded.BarChart, Icons.Outlined.BarChart)
}

private enum class ScannerMode {
    SELL,
    RESTOCK
}

@Composable
fun SariSariApp(viewModel: StoreViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val products by viewModel.allProducts.collectAsStateWithLifecycle()
    val lowStock by viewModel.lowStockProducts.collectAsStateWithLifecycle()
    val stockingListHistories by viewModel.stockingListHistories.collectAsStateWithLifecycle()
    val selectedStockingListId by viewModel.selectedStockingListId.collectAsStateWithLifecycle()
    val unpickedStockingCount by viewModel.unpickedStockingCount.collectAsStateWithLifecycle()
    val suggestedRestockProducts by viewModel.suggestedRestockProducts.collectAsStateWithLifecycle()
    val pendingCustomStorePromotions by viewModel.pendingCustomStorePromotions.collectAsStateWithLifecycle()
    val cartLines by viewModel.cartLines.collectAsStateWithLifecycle()
    val pendingRemovedCartItem by viewModel.pendingRemovedCartItem.collectAsStateWithLifecycle()
    val debtorLedgers by viewModel.debtorLedgers.collectAsStateWithLifecycle()
    val dailySalesGroups by viewModel.dailySalesGroups.collectAsStateWithLifecycle()
    val dailyReceiptNumbers by viewModel.dailyReceiptNumbers.collectAsStateWithLifecycle()
    val activeTicket by viewModel.activeTicket.collectAsStateWithLifecycle()
    val activeDailyTicket by viewModel.activeDailyTicket.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val onboardingGate by viewModel.onboardingGate.collectAsStateWithLifecycle()
    val isReplayingOnboarding by viewModel.isReplayingOnboarding.collectAsStateWithLifecycle()

    val sellSearch by viewModel.sellSearch.collectAsStateWithLifecycle()
    val stockSearch by viewModel.stockSearch.collectAsStateWithLifecycle()
    val stockFilter by viewModel.stockFilter.collectAsStateWithLifecycle()
    val utangSearch by viewModel.utangSearch.collectAsStateWithLifecycle()

    val dailySummary by viewModel.dailySummary.collectAsStateWithLifecycle()
    val monthlySummary by viewModel.monthlySummary.collectAsStateWithLifecycle()
    val yearlySummary by viewModel.yearlySummary.collectAsStateWithLifecycle()

    val unknownBarcode by viewModel.unknownBarcodePrompt.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()

    var showScanner by remember { mutableStateOf(false) }
    var scannerMode by remember { mutableStateOf(ScannerMode.SELL) }
    var scannerActiveProductId by remember { mutableStateOf<Long?>(null) }
    var scannerRestockQty by remember { mutableIntStateOf(1) }
    var showAddProductSheet by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var restockingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var parentDailyGroupForTicket by remember { mutableStateOf<DailySalesGroup?>(null) }
    var stockFabExpanded by remember { mutableStateOf(false) }
    var showCurrentSale by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showStockingListModal by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collectLatest { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.checkUpdatesOnForeground()
            while (true) {
                delay(StoreViewModel.UPDATE_POLL_INTERVAL_MS)
                viewModel.checkUpdatesPeriodically()
            }
        }
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = viewModel.buildJsonBackup()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    viewModel.notify("Backup saved successfully")
                } catch (e: Exception) {
                    viewModel.notify("Backup failed: ${e.localizedMessage ?: "error"}")
                }
            }
        }
    }

    var pendingRestoreBackup by remember { mutableStateOf<Pair<String, String>?>(null) }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val fileName = context.contentResolver.query(
                        uri,
                        arrayOf(OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    } ?: "backup file"
                    val content = context.contentResolver.openInputStream(uri)?.use {
                        it.bufferedReader(Charsets.UTF_8).readText()
                    }
                    if (!content.isNullOrBlank()) {
                        pendingRestoreBackup = fileName to content
                    } else {
                        viewModel.notify("Selected file is empty")
                    }
                } catch (e: Exception) {
                    viewModel.notify("Restore failed: ${e.localizedMessage ?: "error"}")
                }
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val csv = viewModel.buildCsvReport()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    }
                    viewModel.notify("CSV report exported")
                } catch (e: Exception) {
                    viewModel.notify("CSV export failed: ${e.localizedMessage ?: "error"}")
                }
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: StoreTab.SELL.route
    val currentTabIndex = StoreTab.entries.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val dateStamp = remember { SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date()) }
    val stockBadgeCount = lowStock.size
    val utangBadgeCount = remember(debtorLedgers) { debtorLedgers.count { it.balanceCents > 0L } }

    if (onboardingGate == OnboardingGate.LOADING) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
        return
    }

    if (onboardingGate == OnboardingGate.SHOW || isReplayingOnboarding) {
        OnboardingScreen(
            initialSettings = settings,
            products = products,
            isReplay = isReplayingOnboarding,
            onAddProduct = { name, barcode, unitsPerPack, costPriceCents, sellingPriceCents, stockQty, reorderThreshold, isFavorite, imagePath, onSaved, onError ->
                viewModel.saveProduct(
                    existing = null,
                    name = name,
                    barcode = barcode,
                    unitsPerPack = unitsPerPack,
                    costPriceCents = costPriceCents,
                    sellingPriceCents = sellingPriceCents,
                    stockQty = stockQty,
                    reorderThreshold = reorderThreshold,
                    isFavorite = isFavorite,
                    imagePath = imagePath,
                    onSaved = { onSaved() },
                    onError = onError
                )
            },
            onDeleteProduct = { prod ->
                viewModel.deleteProduct(prod)
            },
            onComplete = { storeName, lowStockThreshold, beepEnabled, vibrationEnabled ->
                viewModel.completeOnboarding(
                    storeName = storeName,
                    lowStockThreshold = lowStockThreshold,
                    beepEnabled = beepEnabled,
                    vibrationEnabled = vibrationEnabled
                )
            },
            onSkip = {
                if (isReplayingOnboarding) {
                    viewModel.dismissReplayOnboarding()
                } else {
                    viewModel.skipOnboarding()
                }
            }
        )
        return
    }

    if (showScanner) {
        val dismissScanner = {
            val hasCartItems = cartLines.isNotEmpty() || pendingRemovedCartItem != null
            showScanner = false
            scannerActiveProductId = null
            scannerRestockQty = 1
            if (scannerMode == ScannerMode.SELL && hasCartItems) {
                showCurrentSale = true
            }
        }
        BackHandler(onBack = dismissScanner)
        val scannerTitle = when (scannerMode) {
            ScannerMode.SELL -> "Scan product to add to cart"
            ScannerMode.RESTOCK -> "Scan product to restock or add"
        }
        val scannedProduct = remember(products, scannerActiveProductId) {
            products.firstOrNull { it.id == scannerActiveProductId }
        }
        val scannerQuantity = when (scannerMode) {
            ScannerMode.SELL -> scannedProduct?.let { prod ->
                cartLines.firstOrNull { it.product.id == prod.id }?.qty ?: 0
            } ?: 0
            ScannerMode.RESTOCK -> scannerRestockQty
        }
        Box(modifier = Modifier.fillMaxSize()) {
            BarcodeScannerOverlay(
                beepEnabled = settings.beepEnabled,
                vibrationEnabled = settings.vibrationEnabled,
                title = scannerTitle,
                scannedProduct = scannedProduct,
                quantity = scannerQuantity,
                lowStockThreshold = settings.lowStockThreshold,
                isRestockMode = scannerMode == ScannerMode.RESTOCK,
                onQuantityChange = { newQty ->
                    when (scannerMode) {
                        ScannerMode.SELL -> scannedProduct?.let { prod ->
                            viewModel.setCartQuantity(prod, newQty)
                        }
                        ScannerMode.RESTOCK -> {
                            scannerRestockQty = newQty.coerceIn(0, 9999)
                        }
                    }
                },
                onConfirmRestock = if (scannerMode == ScannerMode.RESTOCK) {
                    {
                        scannedProduct?.let { prod ->
                            if (scannerRestockQty > 0) {
                                viewModel.recordRestock(
                                    product = prod,
                                    qtyAdded = scannerRestockQty,
                                    totalCostCents = prod.costPriceCents * scannerRestockQty,
                                    note = null
                                )
                                scannerRestockQty = 1
                            }
                        }
                    }
                } else null,
                onBarcodeScanned = { code ->
                    when (scannerMode) {
                        ScannerMode.SELL -> viewModel.onBarcodeScannedForSale(code) { resolved ->
                            scannerActiveProductId = resolved.id
                        }
                        ScannerMode.RESTOCK -> {
                            scope.launch {
                                val existing = viewModel.repository.findByBarcode(code)
                                if (existing != null) {
                                    scannerRestockQty = if (scannerActiveProductId == existing.id) {
                                        (scannerRestockQty + 1).coerceAtMost(9999)
                                    } else {
                                        1
                                    }
                                    scannerActiveProductId = existing.id
                                } else {
                                    showScanner = false
                                    scannerActiveProductId = null
                                    scannerRestockQty = 1
                                    viewModel.promptUnknownBarcode(code)
                                }
                            }
                        }
                    }
                },
                onDismiss = dismissScanner
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
            )
        }
        return
    }

    LaunchedEffect(cartLines.isEmpty(), pendingRemovedCartItem == null) {
        if (cartLines.isEmpty() && pendingRemovedCartItem == null) {
            showCurrentSale = false
        }
    }

    val isCurrentSaleVisible = showCurrentSale && (cartLines.isNotEmpty() || pendingRemovedCartItem != null)
    var displayedCartLines by remember { mutableStateOf(cartLines) }
    if (cartLines.isNotEmpty()) {
        displayedCartLines = cartLines
    }
    var displayedPendingUndo by remember { mutableStateOf(pendingRemovedCartItem) }
    if (isCurrentSaleVisible) {
        displayedPendingUndo = pendingRemovedCartItem
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavRail = maxWidth >= 600.dp
        val hostView = LocalView.current
        val useWhiteStatusBarIcons = !isCurrentSaleVisible && !useNavRail
        DisposableEffect(hostView, useWhiteStatusBarIcons) {
            val window = hostView.context.findActivity()?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, hostView) }
            val previousLightStatusBars = controller?.isAppearanceLightStatusBars ?: true
            if (controller != null) {
                controller.isAppearanceLightStatusBars = !useWhiteStatusBarIcons
            }
            onDispose {
                if (controller != null) {
                    controller.isAppearanceLightStatusBars = previousLightStatusBars
                }
            }
        }
        val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        val floatingBarInset = if (isImeVisible) 16.dp else if (useNavRail) 24.dp else 112.dp

        LaunchedEffect(isImeVisible) {
            if (isImeVisible) stockFabExpanded = false
        }

        val navigateToTab: (StoreTab) -> Unit = { tab ->
            stockFabExpanded = false
            navController.navigate(tab.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        val navItems = remember(stockBadgeCount, utangBadgeCount) {
            StoreTab.entries.map { tab ->
                FloatingNavItem(
                    route = tab.route,
                    contentDescription = tab.label,
                    selectedIcon = tab.selectedIcon,
                    unselectedIcon = tab.unselectedIcon,
                    badgeCount = when (tab) {
                        StoreTab.STOCK -> stockBadgeCount
                        StoreTab.UTANG -> utangBadgeCount
                        else -> 0
                    }
                )
            }
        }

        val showSellScanFab = currentRoute == StoreTab.SELL.route
        val showStockSpeedDialFab = currentRoute == StoreTab.STOCK.route

        val fabBottomInset by animateDpAsState(
            targetValue = if (currentRoute == StoreTab.SELL.route && cartLines.isNotEmpty()) {
                floatingBarInset + 70.dp
            } else {
                floatingBarInset
            },
            animationSpec = tween(durationMillis = 200),
            label = "fabBottomInset"
        )

        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (useNavRail) {
                            Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        } else {
                            Modifier.imePadding()
                        }
                    )
            ) {
                if (useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        StoreTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val badge = when (tab) {
                                StoreTab.STOCK -> stockBadgeCount
                                StoreTab.UTANG -> utangBadgeCount
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        badgeCount = badge
                                    )
                                }
                            )
                        }
                    }
                }

                val axisDriftPx = with(LocalDensity.current) { 28.dp.roundToPx() }
                val enterSlideSpec = tween<IntOffset>(durationMillis = 180, easing = FastOutSlowInEasing)
                val enterFadeSpec = tween<Float>(durationMillis = 180, easing = FastOutSlowInEasing)
                val exitSlideSpec = tween<IntOffset>(durationMillis = 120, easing = FastOutLinearInEasing)
                val exitFadeSpec = tween<Float>(durationMillis = 120, easing = FastOutLinearInEasing)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    val currentTab = StoreTab.entries.getOrElse(currentTabIndex) { StoreTab.SELL }
                    val headerTitle = when (currentTab) {
                        StoreTab.SELL -> settings.storeName
                        StoreTab.STOCK -> "Stock"
                        StoreTab.UTANG -> "Utang"
                        StoreTab.INSIGHTS -> "Insights"
                    }
                    val headerSubtitle = when (currentTab) {
                        StoreTab.SELL -> null
                        StoreTab.STOCK -> "${products.size} items · ${lowStock.size} low"
                        StoreTab.UTANG -> "$utangBadgeCount unpaid account${if (utangBadgeCount == 1) "" else "s"}"
                        StoreTab.INSIGHTS -> null
                    }
                    val headerSubtitleColor = if (currentTab == StoreTab.STOCK && lowStock.isNotEmpty()) {
                        StoreTheme.semantics.warningContainer
                    } else {
                        Color.White.copy(alpha = 0.85f)
                    }
                    val headerTestTag = when (currentTab) {
                        StoreTab.SELL -> "sell_settings_button"
                        StoreTab.STOCK -> "stock_settings_button"
                        StoreTab.UTANG -> "utang_settings_button"
                        StoreTab.INSIGHTS -> "insights_settings_button"
                    }
                    StoreTabHeader(
                        title = headerTitle,
                        subtitle = headerSubtitle,
                        subtitleColor = headerSubtitleColor,
                        watermarkIcon = currentTab.selectedIcon,
                        tabKey = currentTab,
                        settingsTestTag = headerTestTag,
                        onOpenSettings = { showSettingsSheet = true }
                    )

                    NavHost(
                        navController = navController,
                        startDestination = StoreTab.SELL.route,
                        enterTransition = {
                            val direction = if (tabOrder(targetState.destination.route) >= tabOrder(initialState.destination.route)) 1 else -1
                            slideInHorizontally(animationSpec = enterSlideSpec) { direction * axisDriftPx } +
                                fadeIn(animationSpec = enterFadeSpec)
                        },
                        exitTransition = {
                            val direction = if (tabOrder(targetState.destination.route) >= tabOrder(initialState.destination.route)) -1 else 1
                            slideOutHorizontally(animationSpec = exitSlideSpec) { direction * axisDriftPx } +
                                fadeOut(animationSpec = exitFadeSpec)
                        },
                        popEnterTransition = {
                            val direction = if (tabOrder(targetState.destination.route) >= tabOrder(initialState.destination.route)) 1 else -1
                            slideInHorizontally(animationSpec = enterSlideSpec) { direction * axisDriftPx } +
                                fadeIn(animationSpec = enterFadeSpec)
                        },
                        popExitTransition = {
                            val direction = if (tabOrder(targetState.destination.route) >= tabOrder(initialState.destination.route)) -1 else 1
                            slideOutHorizontally(animationSpec = exitSlideSpec) { direction * axisDriftPx } +
                                fadeOut(animationSpec = exitFadeSpec)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clipToBounds()
                    ) {
                        composable(StoreTab.SELL.route) {
                            SellScreen(
                                products = products,
                                dailySalesGroups = dailySalesGroups,
                                cartLines = cartLines,
                                searchQuery = sellSearch,
                                onSearchChange = viewModel::setSellSearch,
                                onAddToCart = { viewModel.addToCart(it) },
                                onDecrementFromCart = viewModel::decrementFromCart,
                                onSetCartQty = viewModel::setCartQty,
                                onOpenCurrentSale = { showCurrentSale = true },
                                onSetFavorite = viewModel::setFavorite,
                                onOpenAddProduct = { showAddProductSheet = true },
                                lowStockThreshold = settings.lowStockThreshold,
                                bottomNavInset = floatingBarInset
                            )
                        }

                        composable(StoreTab.STOCK.route) {
                            StockScreen(
                                products = products,
                                lowStockProducts = lowStock,
                                searchQuery = stockSearch,
                                activeFilter = stockFilter,
                                onSearchChange = viewModel::setStockSearch,
                                onFilterChange = viewModel::setStockFilter,
                                onEditProduct = { editingProduct = it },
                                onToggleFavorite = viewModel::toggleFavorite,
                                lowStockThreshold = settings.lowStockThreshold,
                                bottomNavInset = floatingBarInset
                            )
                        }

                        composable(StoreTab.UTANG.route) {
                            UtangScreen(
                                debtorLedgers = debtorLedgers,
                                searchQuery = utangSearch,
                                onSearchChange = viewModel::setUtangSearch,
                                onRecordPayment = viewModel::recordUtangPayment,
                                bottomNavInset = floatingBarInset
                            )
                        }

                        composable(StoreTab.INSIGHTS.route) {
                            InsightsScreen(
                                dailySalesCents = dailySummary.totalSalesCents,
                                monthlySalesCents = monthlySummary.totalSalesCents,
                                yearlySalesCents = yearlySummary.totalSalesCents,
                                dailySalesGroups = dailySalesGroups,
                                onOpenDailyTicket = viewModel::openDailyTicket,
                                onNoSalesDateTapped = { dateLabel ->
                                    viewModel.notify("No sales on $dateLabel")
                                },
                                bottomNavInset = floatingBarInset
                            )
                        }
                    }
                }
            }

            // Snackbar floats cleanly above the floating pill or keyboard
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(
                        bottom = if (isImeVisible || useNavRail) 16.dp else 100.dp,
                        start = 16.dp,
                        end = 16.dp
                    )
            )

            // Floating labeled segmented bottom navbar with vertical scrim fade
            if (!useNavRail && !isImeVisible) {
                FloatingBlobNavBar(
                    items = navItems,
                    selectedIndex = currentTabIndex,
                    onSelect = { idx -> navigateToTab(StoreTab.entries[idx]) },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Single primary Barcode Scanner FAB on Sell
            if (showSellScanFab && !isImeVisible) {
                FloatingActionButton(
                    onClick = {
                        scannerMode = ScannerMode.SELL
                        scannerActiveProductId = null
                        scannerRestockQty = 1
                        showScanner = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 4.dp,
                        pressedElevation = 6.dp
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = fabBottomInset)
                        .size(56.dp)
                        .testTag("sell_scan_fab")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = "Scan barcode to sell",
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // Three-option FAB on Stock: 1) Stocking List, 2) Scan Barcode, 3) Add Manually
            if (showStockSpeedDialFab && !isImeVisible) {
                SpeedDialOverlay(
                    expanded = stockFabExpanded,
                    actions = listOf(
                        SpeedDialAction(
                            label = "Stocking List",
                            icon = Icons.Rounded.Checklist,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconContainerColor = StoreTheme.semantics.brandContainer,
                            testTag = "stock_fab_stocking_list",
                            badgeCount = unpickedStockingCount,
                            onClick = {
                                viewModel.closeStockingListEntry()
                                showStockingListModal = true
                            }
                        ),
                        SpeedDialAction(
                            label = "Scan Barcode",
                            icon = Icons.Rounded.QrCodeScanner,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconContainerColor = StoreTheme.semantics.brandContainer,
                            testTag = "stock_fab_scan",
                            onClick = {
                                scannerMode = ScannerMode.RESTOCK
                                scannerActiveProductId = null
                                scannerRestockQty = 1
                                showScanner = true
                            }
                        ),
                        SpeedDialAction(
                            label = "Add Manually",
                            icon = Icons.Rounded.PostAdd,
                            iconTint = MaterialTheme.colorScheme.onSurface,
                            iconContainerColor = StoreTheme.semantics.cardSubtle,
                            testTag = "stock_fab_manual_add",
                            onClick = { showAddProductSheet = true }
                        )
                    ),
                    mainFabTestTag = "stock_fab_main",
                    mainFabContentDescription = "Add or scan stock",
                    bottomInset = fabBottomInset,
                    endPadding = 20.dp,
                    mainFabSize = 56.dp,
                    mainFabShape = RoundedCornerShape(18.dp),
                    mainFabContainerColor = MaterialTheme.colorScheme.primary,
                    mainFabContentColor = MaterialTheme.colorScheme.onPrimary,
                    mainFabBorder = null,
                    mainFabElevation = 4.dp,
                    mainFabIcon = Icons.Rounded.Add,
                    onExpandedChange = { stockFabExpanded = it }
                )
            }
        }

        // Subtle dim scrim behind the rising Current Sale sheet
        AnimatedVisibility(
            visible = isCurrentSaleVisible,
            enter = fadeIn(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)),
            exit = fadeOut(animationSpec = tween(durationMillis = 160, easing = FastOutLinearInEasing))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.24f))
            )
        }

        // Fast bottom-anchored slide + fade transition rising from the floating cart bar
        AnimatedVisibility(
            visible = isCurrentSaleVisible,
            enter = slideInVertically(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                initialOffsetY = { fullHeight -> fullHeight / 3 }
            ) + fadeIn(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)),
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 170, easing = FastOutLinearInEasing),
                targetOffsetY = { fullHeight -> fullHeight / 3 }
            ) + fadeOut(animationSpec = tween(durationMillis = 150, easing = FastOutLinearInEasing))
        ) {
            CurrentSaleScreen(
                cartLines = if (isCurrentSaleVisible) cartLines else displayedCartLines,
                pendingUndo = if (isCurrentSaleVisible) pendingRemovedCartItem else displayedPendingUndo,
                debtorLedgers = debtorLedgers,
                onIncrement = { viewModel.addToCart(it) },
                onDecrement = viewModel::decrementFromCart,
                onRemove = viewModel::removeFromCart,
                onUndoRemove = viewModel::undoRemoveFromCart,
                onDismissUndo = viewModel::dismissUndoRemove,
                onClear = viewModel::clearCart,
                onCheckout = { paymentType, debtorName, tenderedCents ->
                    viewModel.checkout(paymentType, debtorName, tenderedCents)
                },
                onDismiss = {
                    viewModel.dismissUndoRemove()
                    showCurrentSale = false
                }
            )
        }
    }

    // Individual receipt ticket modal
    activeTicket?.let { ticket ->
        val parentGroup = parentDailyGroupForTicket
        SaleTicketDialog(
            storeName = settings.storeName,
            ticket = ticket,
            dailyReceiptNumber = dailyReceiptNumbers[ticket.sale.id],
            onBack = parentGroup?.let { group ->
                {
                    viewModel.dismissTicket()
                    parentDailyGroupForTicket = null
                    viewModel.openDailyTicket(group)
                }
            },
            onDismiss = {
                parentDailyGroupForTicket = null
                viewModel.dismissTicket()
            }
        )
    }

    // Full daily purchased product list in a long scrollable ticket modal
    activeDailyTicket?.let { group ->
        DailySalesTicketDialog(
            storeName = settings.storeName,
            group = group,
            onSelectTicket = { ticket ->
                parentDailyGroupForTicket = group
                viewModel.dismissDailyTicket()
                viewModel.openTicket(ticket)
            },
            onDismiss = viewModel::dismissDailyTicket
        )
    }

    if (showUpdateDialog) {
        UpdateAvailableDialog(
            currentVersion = BuildConfig.VERSION_NAME,
            state = updateState,
            onDownloadAndInstall = viewModel::downloadAndInstallUpdate,
            onInstallReady = viewModel::installDownloadedApk,
            onDismiss = viewModel::dismissUpdateDialog
        )
    }

    if (showStockingListModal) {
        StockingListModal(
            histories = stockingListHistories,
            selectedListId = selectedStockingListId,
            allProducts = products,
            suggestedLowStock = suggestedRestockProducts,
            lowStockThreshold = settings.lowStockThreshold,
            onOpenEntry = viewModel::openStockingListEntry,
            onBackToHistory = viewModel::closeStockingListEntry,
            onStartNewList = viewModel::startNewStockingList,
            onDuplicateAsNew = viewModel::duplicateStockingListAsNew,
            onDeleteList = viewModel::deleteStockingList,
            onAddProduct = { listId, product ->
                viewModel.addProductToStockingList(listId = listId, product = product, qtyToAdd = 1)
            },
            onAddCustom = { listId, name ->
                viewModel.addCustomStockingItem(
                    listId = listId,
                    name = name,
                    plannedQty = 1,
                    unitCostCents = 0L
                )
            },
            onToggleChecked = viewModel::toggleStockingItemChecked,
            onUpdateQty = viewModel::updateStockingItemQty,
            onUpdateUnitCost = viewModel::updateStockingItemUnitCost,
            onDeleteItem = viewModel::deleteStockingItem,
            onCommitChecked = { listId ->
                viewModel.commitCheckedStockingItems(listId) { hasCustomPromotions ->
                    viewModel.closeStockingListEntry()
                    if (hasCustomPromotions) {
                        showStockingListModal = false
                    }
                }
            },
            onDismiss = {
                viewModel.closeStockingListEntry()
                showStockingListModal = false
            }
        )
    }

    val nextCustomStorePromotion = pendingCustomStorePromotions.firstOrNull()
    if (!showStockingListModal && !showAddProductSheet && editingProduct == null && nextCustomStorePromotion != null) {
        ProductFormSheet(
            prefillName = nextCustomStorePromotion.name,
            prefillCostPriceCents = nextCustomStorePromotion.unitCostCents,
            prefillStockQty = nextCustomStorePromotion.plannedQty,
            onDismiss = { viewModel.popNextCustomStorePromotion() },
            onSave = { name, barcode, unitsPerPack, cost, price, stock, reorder, fav, imagePath ->
                viewModel.saveProduct(
                    existing = null,
                    name = name,
                    barcode = barcode,
                    unitsPerPack = unitsPerPack,
                    costPriceCents = cost,
                    sellingPriceCents = price,
                    stockQty = stock,
                    reorderThreshold = reorder,
                    isFavorite = fav,
                    imagePath = imagePath,
                    onSaved = { viewModel.popNextCustomStorePromotion() }
                )
            }
        )
    }

    if (showAddProductSheet) {
        ProductFormSheet(
            onDismiss = { showAddProductSheet = false },
            onSave = { name, barcode, unitsPerPack, cost, price, stock, reorder, fav, imagePath ->
                viewModel.saveProduct(
                    existing = null,
                    name = name,
                    barcode = barcode,
                    unitsPerPack = unitsPerPack,
                    costPriceCents = cost,
                    sellingPriceCents = price,
                    stockQty = stock,
                    reorderThreshold = reorder,
                    isFavorite = fav,
                    imagePath = imagePath,
                    onSaved = { showAddProductSheet = false }
                )
            }
        )
    }

    editingProduct?.let { prod ->
        ProductFormSheet(
            existing = prod,
            onDismiss = { editingProduct = null },
            onDelete = { toDelete ->
                viewModel.deleteProduct(toDelete) {
                    editingProduct = null
                }
            },
            onSave = { name, barcode, unitsPerPack, cost, price, stock, reorder, fav, imagePath ->
                viewModel.saveProduct(
                    existing = prod,
                    name = name,
                    barcode = barcode,
                    unitsPerPack = unitsPerPack,
                    costPriceCents = cost,
                    sellingPriceCents = price,
                    stockQty = stock,
                    reorderThreshold = reorder,
                    isFavorite = fav,
                    imagePath = imagePath,
                    onSaved = { editingProduct = null }
                )
            }
        )
    }

    unknownBarcode?.let { code ->
        showScanner = false
        ProductFormSheet(
            prefillBarcode = code,
            isUnknownBarcodeMode = true,
            onDismiss = { viewModel.dismissUnknownBarcode() },
            onSave = { name, barcode, unitsPerPack, cost, price, stock, reorder, fav, imagePath ->
                viewModel.saveProduct(
                    existing = null,
                    name = name,
                    barcode = barcode,
                    unitsPerPack = unitsPerPack,
                    costPriceCents = cost,
                    sellingPriceCents = price,
                    stockQty = stock,
                    reorderThreshold = reorder,
                    isFavorite = fav,
                    imagePath = imagePath,
                    addToCartAfterSave = scannerMode == ScannerMode.SELL
                )
            }
        )
    }

    restockingProduct?.let { prod ->
        RestockItemSheet(
            product = prod,
            onDismiss = { restockingProduct = null },
            onConfirm = { qtyAdded, totalCostCents, note ->
                viewModel.recordRestock(prod, qtyAdded, totalCostCents, note)
                restockingProduct = null
            }
        )
    }

    if (showSettingsSheet) {
        StoreSettingsSheet(
            settings = settings,
            updateState = updateState,
            onSaveStoreName = viewModel::updateStoreName,
            onSaveLowStockThreshold = viewModel::setLowStockThreshold,
            onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
            onOpenUpdateDialog = viewModel::openUpdateDialog,
            onToggleBeep = viewModel::setBeepEnabled,
            onToggleVibration = viewModel::setVibrationEnabled,
            onExportJson = { jsonExportLauncher.launch("sarisari_backup_$dateStamp.json") },
            onRestoreJson = { jsonRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
            onExportCsv = { csvExportLauncher.launch("sarisari_report_$dateStamp.csv") },
            onLoadStarterCatalog = viewModel::loadStarterCatalog,
            onReplayOnboarding = viewModel::replayOnboarding,
            onClearAllData = viewModel::clearAllData,
            onDismiss = { showSettingsSheet = false }
        )
    }

    val restoreCandidate = pendingRestoreBackup
    if (restoreCandidate != null) {
        val (fileName, jsonContent) = restoreCandidate
        AlertDialog(
            onDismissRequest = { pendingRestoreBackup = null },
            title = { Text("Restore backup?") },
            text = {
                Text(
                    "Restoring \"$fileName\" will replace all current products, sales, utang records, restock logs, and stocking list items. Consider saving a Backup JSON first."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRestoreBackup = null
                        viewModel.restoreFromJsonString(jsonContent)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StoreTheme.semantics.danger,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_restore_backup_button")
                ) {
                    Text("Restore Backup")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreBackup = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: StoreTab,
    selected: Boolean,
    badgeCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(badgeCount.coerceAtMost(99).toString()) }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}

private fun tabOrder(route: String?): Int =
    StoreTab.entries.indexOfFirst { it.route == route }.takeIf { it >= 0 } ?: 0

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
