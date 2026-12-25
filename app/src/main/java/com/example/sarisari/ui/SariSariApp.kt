package com.example.sarisari.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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
import com.example.sarisari.data.local.entity.SaleEntity
import com.example.sarisari.scanner.BarcodeScannerOverlay
import com.example.sarisari.ui.components.DailySalesTicketDialog
import com.example.sarisari.ui.components.FloatingBlobNavBar
import com.example.sarisari.ui.components.FloatingNavItem
import com.example.sarisari.ui.components.SaleTicketDialog
import com.example.sarisari.ui.components.SpeedDialAction
import com.example.sarisari.ui.components.SpeedDialOverlay
import com.example.sarisari.ui.components.UpdateAvailableDialog
import com.example.sarisari.ui.insights.InsightsScreen
import com.example.sarisari.ui.inventory.ProductFormSheet
import com.example.sarisari.ui.restock.RestockItemSheet
import com.example.sarisari.ui.restock.ReturnSheet
import com.example.sarisari.ui.sell.SellScreen
import com.example.sarisari.ui.stock.StockScreen
import com.example.sarisari.ui.utang.UtangScreen
import com.example.ui.theme.StoreTheme
import kotlinx.coroutines.delay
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
    UTANG("utang", "Utang", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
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
    val cartLines by viewModel.cartLines.collectAsStateWithLifecycle()
    val debtorLedgers by viewModel.debtorLedgers.collectAsStateWithLifecycle()
    val recentSales by viewModel.recentSales.collectAsStateWithLifecycle()
    val dailySalesGroups by viewModel.dailySalesGroups.collectAsStateWithLifecycle()
    val activeTicket by viewModel.activeTicket.collectAsStateWithLifecycle()
    val activeDailyTicket by viewModel.activeDailyTicket.collectAsStateWithLifecycle()
    val recentRestocks by viewModel.recentRestocks.collectAsStateWithLifecycle()
    val pendingBo by viewModel.pendingSupplierReturns.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val sellSearch by viewModel.sellSearch.collectAsStateWithLifecycle()
    val stockSearch by viewModel.stockSearch.collectAsStateWithLifecycle()
    val stockFilter by viewModel.stockFilter.collectAsStateWithLifecycle()
    val utangSearch by viewModel.utangSearch.collectAsStateWithLifecycle()
    val insightsPeriod by viewModel.insightsPeriod.collectAsStateWithLifecycle()

    val todaySummary by viewModel.todaySummary.collectAsStateWithLifecycle()
    val weekSummary by viewModel.weekSummary.collectAsStateWithLifecycle()
    val monthSummary by viewModel.monthSummary.collectAsStateWithLifecycle()
    val weekChart by viewModel.weekChart.collectAsStateWithLifecycle()
    val monthChart by viewModel.monthChart.collectAsStateWithLifecycle()

    val todayFinancials by viewModel.todayFinancials.collectAsStateWithLifecycle()
    val weekFinancials by viewModel.weekFinancials.collectAsStateWithLifecycle()
    val monthFinancials by viewModel.monthFinancials.collectAsStateWithLifecycle()

    val unknownBarcode by viewModel.unknownBarcodePrompt.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()

    var showScanner by remember { mutableStateOf(false) }
    var scannerMode by remember { mutableStateOf(ScannerMode.SELL) }
    var showAddProductSheet by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var restockingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showReturnSheet by remember { mutableStateOf(false) }
    var returnForSale by remember { mutableStateOf<SaleEntity?>(null) }
    var showRecentSalesSheet by remember { mutableStateOf(false) }
    var fabExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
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

    val jsonRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val content = context.contentResolver.openInputStream(uri)?.use {
                        it.bufferedReader(Charsets.UTF_8).readText()
                    }
                    if (!content.isNullOrBlank()) {
                        viewModel.restoreFromJsonString(content)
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
    val stockBadgeCount = lowStock.size + pendingBo.size
    val utangBadgeCount = remember(debtorLedgers) { debtorLedgers.count { it.balanceCents > 0L } }

    if (showScanner) {
        BackHandler { showScanner = false }
        val scannerTitle = when (scannerMode) {
            ScannerMode.SELL -> "Scan product to add to cart"
            ScannerMode.RESTOCK -> "Scan product to restock or add"
        }
        BarcodeScannerOverlay(
            beepEnabled = settings.beepEnabled,
            vibrationEnabled = settings.vibrationEnabled,
            title = scannerTitle,
            onBarcodeScanned = { code ->
                when (scannerMode) {
                    ScannerMode.SELL -> viewModel.onBarcodeScannedForSale(code)
                    ScannerMode.RESTOCK -> {
                        showScanner = false
                        scope.launch {
                            val existing = viewModel.repository.findByBarcode(code)
                            if (existing != null) {
                                restockingProduct = existing
                            } else {
                                viewModel.promptUnknownBarcode(code)
                            }
                        }
                    }
                }
            },
            onDismiss = { showScanner = false }
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavRail = maxWidth >= 600.dp
        val floatingBarInset = if (useNavRail) 24.dp else 104.dp

        val navigateToTab: (StoreTab) -> Unit = { tab ->
            fabExpanded = false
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

        val showScanFab = currentRoute == StoreTab.SELL.route || currentRoute == StoreTab.STOCK.route
        val isSellMenuOpen = currentRoute == StoreTab.SELL.route && fabExpanded
        val blurRadius by animateDpAsState(
            targetValue = if (isSellMenuOpen) 8.dp else 0.dp,
            animationSpec = tween(durationMillis = 200),
            label = "backdropBlur"
        )
        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius > 0.dp) {
            Modifier.blur(radius = blurRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
        } else {
            Modifier
        }

        val fabBottomInset by animateDpAsState(
            targetValue = if (currentRoute == StoreTab.SELL.route && cartLines.isNotEmpty()) {
                floatingBarInset + 72.dp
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
                    .then(blurModifier)
                    .then(
                        if (useNavRail) Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        else Modifier.statusBarsPadding()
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

                NavHost(
                    navController = navController,
                    startDestination = StoreTab.SELL.route,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(StoreTab.SELL.route) {
                        SellScreen(
                            storeName = settings.storeName,
                            products = products,
                            cartLines = cartLines,
                            debtorLedgers = debtorLedgers,
                            recentSales = recentSales,
                            dailySalesGroups = dailySalesGroups,
                            searchQuery = sellSearch,
                            onSearchChange = viewModel::setSellSearch,
                            onAddToCart = viewModel::addToCart,
                            onDecrementCart = viewModel::decrementFromCart,
                            onClearCart = viewModel::clearCart,
                            onCheckout = { paymentType, debtorName, tenderedCents ->
                                viewModel.checkout(paymentType, debtorName, tenderedCents)
                            },
                            onSetFavorite = viewModel::setFavorite,
                            onOpenReturn = { sale ->
                                returnForSale = sale
                                showReturnSheet = true
                            },
                            onOpenTicketForSale = viewModel::openTicketForSale,
                            onOpenDailyTicket = viewModel::openDailyTicket,
                            onOpenAddProduct = { showAddProductSheet = true },
                            onLoadStarterCatalog = viewModel::loadStarterCatalog,
                            showRecentSheet = showRecentSalesSheet,
                            onDismissRecentSheet = { showRecentSalesSheet = false },
                            bottomNavInset = floatingBarInset
                        )
                    }

                    composable(StoreTab.STOCK.route) {
                        StockScreen(
                            products = products,
                            lowStockProducts = lowStock,
                            pendingBoLogs = pendingBo,
                            recentRestocks = recentRestocks,
                            searchQuery = stockSearch,
                            activeFilter = stockFilter,
                            onSearchChange = viewModel::setStockSearch,
                            onFilterChange = viewModel::setStockFilter,
                            onEditProduct = { editingProduct = it },
                            onRestockProduct = { restockingProduct = it },
                            onResolveBo = viewModel::resolveSupplierBo,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onLoadStarterCatalog = viewModel::loadStarterCatalog,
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
                        val activeSummary = when (insightsPeriod) {
                            InsightsPeriod.TODAY -> todaySummary
                            InsightsPeriod.WEEK -> weekSummary
                            InsightsPeriod.MONTH -> monthSummary
                        }
                        val activeFinancials = when (insightsPeriod) {
                            InsightsPeriod.TODAY -> todayFinancials
                            InsightsPeriod.WEEK -> weekFinancials
                            InsightsPeriod.MONTH -> monthFinancials
                        }
                        val activeChart = if (insightsPeriod == InsightsPeriod.MONTH) monthChart else weekChart

                        InsightsScreen(
                            period = insightsPeriod,
                            summary = activeSummary,
                            financials = activeFinancials,
                            chartPoints = activeChart,
                            dailySalesGroups = dailySalesGroups,
                            settings = settings,
                            updateState = updateState,
                            onPeriodChange = viewModel::setInsightsPeriod,
                            onOpenDailyTicket = viewModel::openDailyTicket,
                            onExportJson = { jsonExportLauncher.launch("sarisari_backup_$dateStamp.json") },
                            onRestoreJson = { jsonRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
                            onExportCsv = { csvExportLauncher.launch("sarisari_report_$dateStamp.csv") },
                            onUpdateStoreName = viewModel::updateStoreName,
                            onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                            onOpenUpdateDialog = viewModel::openUpdateDialog,
                            onToggleBeep = viewModel::setBeepEnabled,
                            onToggleVibration = viewModel::setVibrationEnabled,
                            bottomNavInset = floatingBarInset
                        )
                    }
                }
            }

            // Snackbar floats cleanly above the floating pill
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(blurModifier)
                    .navigationBarsPadding()
                    .padding(bottom = if (useNavRail) 16.dp else 92.dp, start = 16.dp, end = 16.dp)
            )

            // Apple-inspired floating icon-only segmented bottom navbar with physics-based blob
            if (!useNavRail) {
                FloatingBlobNavBar(
                    items = navItems,
                    selectedIndex = currentTabIndex,
                    onSelect = { idx -> navigateToTab(StoreTab.entries[idx]) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .then(blurModifier)
                )
            }

            // Dedicated 1-tap Scan Barcode FAB on both Sell & Stock (sits behind the dim/blur scrim when Sell menu opens)
            if (showScanFab) {
                FloatingActionButton(
                    onClick = {
                        fabExpanded = false
                        scannerMode = if (currentRoute == StoreTab.SELL.route) {
                            ScannerMode.SELL
                        } else {
                            ScannerMode.RESTOCK
                        }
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
                        .then(blurModifier)
                        .padding(end = 20.dp, bottom = fabBottomInset)
                        .size(56.dp)
                        .testTag(if (currentRoute == StoreTab.SELL.route) "sell_scan_fab" else "stock_scan_fab")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = if (currentRoute == StoreTab.SELL.route) {
                            "Scan barcode to sell"
                        } else {
                            "Scan barcode to restock or add"
                        },
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // Stock secondary 1-tap button directly above Scan Barcode: New Product
            if (currentRoute == StoreTab.STOCK.route) {
                Surface(
                    onClick = { showAddProductSheet = true },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(0.5.dp, StoreTheme.semantics.divider),
                    tonalElevation = 0.dp,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 24.dp, bottom = fabBottomInset + 68.dp)
                        .size(48.dp)
                        .testTag("stock_fab_add")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PostAdd,
                            contentDescription = "Add new product",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Sell secondary MoreHoriz expandable menu (History & Return) with full-screen dimmed + blurred overlay
            if (currentRoute == StoreTab.SELL.route) {
                val sellMenuActions = listOf(
                    SpeedDialAction(
                        label = "History",
                        icon = Icons.Rounded.History,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        iconContainerColor = StoreTheme.semantics.cardSubtle,
                        testTag = "sell_fab_history",
                        contentDescription = "Sales history and daily ticket",
                        onClick = { showRecentSalesSheet = true }
                    ),
                    SpeedDialAction(
                        label = "Return",
                        icon = Icons.Rounded.Undo,
                        iconTint = StoreTheme.semantics.warning,
                        iconContainerColor = StoreTheme.semantics.warningContainer,
                        testTag = "sell_fab_return",
                        contentDescription = "Return, exchange or BO",
                        onClick = {
                            returnForSale = null
                            showReturnSheet = true
                        }
                    )
                )

                SpeedDialOverlay(
                    expanded = fabExpanded,
                    actions = sellMenuActions,
                    mainFabTestTag = "sell_fab_main",
                    mainFabContentDescription = "More sell actions",
                    bottomInset = fabBottomInset + 68.dp,
                    endPadding = 24.dp,
                    onExpandedChange = { fabExpanded = it }
                )
            }
        }
    }

    // Individual receipt ticket modal
    activeTicket?.let { ticket ->
        SaleTicketDialog(
            storeName = settings.storeName,
            ticket = ticket,
            onDismiss = viewModel::dismissTicket,
            onReturnSale = { sale ->
                returnForSale = sale
                showReturnSheet = true
            }
        )
    }

    // Full daily purchased product list in a long scrollable ticket modal
    activeDailyTicket?.let { group ->
        DailySalesTicketDialog(
            storeName = settings.storeName,
            group = group,
            onSelectTicket = { ticket ->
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

    if (showAddProductSheet) {
        ProductFormSheet(
            onDismiss = { showAddProductSheet = false },
            onSave = { name, barcode, category, unitType, unitsPerPack, cost, price, stock, reorder, fav ->
                viewModel.saveProduct(
                    existing = null,
                    name = name,
                    barcode = barcode,
                    category = category,
                    unitType = unitType,
                    unitsPerPack = unitsPerPack,
                    costPriceCents = cost,
                    sellingPriceCents = price,
                    stockQty = stock,
                    reorderThreshold = reorder,
                    isFavorite = fav,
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
            onSave = { name, barcode, category, unitType, unitsPerPack, cost, price, stock, reorder, fav ->
                viewModel.saveProduct(
                    existing = prod,
                    name = name,
                    barcode = barcode,
                    category = category,
                    unitType = unitType,
                    unitsPerPack = unitsPerPack,
                    costPriceCents = cost,
                    sellingPriceCents = price,
                    stockQty = stock,
                    reorderThreshold = reorder,
                    isFavorite = fav,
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
            onSave = { name, barcode, category, unitType, unitsPerPack, cost, price, stock, reorder, fav ->
                viewModel.saveProduct(
                    existing = null,
                    name = name,
                    barcode = barcode,
                    category = category,
                    unitType = unitType,
                    unitsPerPack = unitsPerPack,
                    costPriceCents = cost,
                    sellingPriceCents = price,
                    stockQty = stock,
                    reorderThreshold = reorder,
                    isFavorite = fav,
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

    if (showReturnSheet) {
        ReturnSheet(
            products = products,
            saleId = returnForSale?.id,
            onDismiss = {
                showReturnSheet = false
                returnForSale = null
            },
            onConfirm = { product, qty, refundCents, condition, type, note ->
                viewModel.recordReturn(
                    saleId = returnForSale?.id,
                    product = product,
                    qty = qty,
                    refundAmountCents = refundCents,
                    condition = condition,
                    type = type,
                    note = note
                )
                showReturnSheet = false
                returnForSale = null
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
