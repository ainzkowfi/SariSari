package com.example.sarisari.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.sarisari.data.local.PaymentType
import com.example.sarisari.data.local.ProductImageStorage
import com.example.sarisari.data.local.ReturnCondition
import com.example.sarisari.data.local.ReturnType
import com.example.sarisari.data.local.StoreDatabase
import com.example.sarisari.data.local.StorePreferences
import com.example.sarisari.data.local.StoreSettings
import com.example.sarisari.data.local.dto.SalesSummary
import com.example.sarisari.data.local.entity.DebtorEntity
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.RestockLogEntity
import com.example.sarisari.data.local.entity.ReturnLogEntity
import com.example.sarisari.data.local.entity.SaleEntity
import com.example.sarisari.data.local.entity.SaleItemEntity
import com.example.sarisari.data.local.entity.UtangPaymentEntity
import com.example.sarisari.data.repository.CartLine
import com.example.sarisari.data.repository.DeleteProductResult
import com.example.sarisari.data.repository.StoreRepository
import com.example.sarisari.update.AppReleaseInfo
import com.example.sarisari.update.AppUpdateManager
import com.example.sarisari.update.UpdateState
import java.io.File
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class StockFilter(val label: String) {
    ALL("All"),
    TO_BUY("To Buy"),
    FAVORITES("Quick-Tap"),
    NO_BARCODE("No Barcode")
}

data class PeriodFinancials(
    val cashSalesCents: Long = 0L,
    val gcashSalesCents: Long = 0L,
    val utangSalesCents: Long = 0L,
    val cashRefundsCents: Long = 0L,
    val restockCostCents: Long = 0L
) {
    val totalSalesCents: Long get() = cashSalesCents + gcashSalesCents + utangSalesCents
    val netAfterRestockCents: Long get() = totalSalesCents - cashRefundsCents - restockCostCents
}

data class UtangEntryRecord(
    val sale: SaleEntity,
    val items: List<SaleItemEntity>
)

data class DebtorLedgerSummary(
    val debtor: DebtorEntity,
    val totalUtangCents: Long,
    val totalPaidCents: Long,
    val entries: List<UtangEntryRecord>,
    val payments: List<UtangPaymentEntity>,
    val lastActivityMillis: Long
) {
    val balanceCents: Long get() = (totalUtangCents - totalPaidCents).coerceAtLeast(0L)
    val isPaidOff: Boolean get() = balanceCents == 0L
}

data class SaleTicketData(
    val sale: SaleEntity,
    val items: List<SaleItemEntity>
)

data class DailyItemSalesSummary(
    val productId: Long,
    val productName: String,
    val totalQty: Int,
    val totalRevenueCents: Long
)

data class DailySalesGroup(
    val dayKey: String,
    val displayLabel: String,
    val totalSalesCents: Long,
    val transactionCount: Int,
    val itemsSold: List<DailyItemSalesSummary>,
    val tickets: List<SaleTicketData>
)

class StoreViewModel(application: Application) : AndroidViewModel(application) {
    private val db = StoreDatabase.getInstance(application)
    val repository = StoreRepository(db)
    private val preferences = StorePreferences(application)

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    val allProducts: StateFlow<List<ProductEntity>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockProducts: StateFlow<List<ProductEntity>> = repository.lowStockProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSales: StateFlow<List<SaleEntity>> = repository.recentSales
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSaleItems: StateFlow<List<SaleItemEntity>> = repository.allSaleItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Grouped daily sales with aggregated items sold + clickable sale tickets
    val dailySalesGroups: StateFlow<List<DailySalesGroup>> = combine(
        repository.allSales,
        repository.allSaleItems,
        allProducts
    ) { sales, saleItems, products ->
        buildDailySalesGroups(sales, saleItems, products)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Lookup map of saleId -> SaleTicketData for opening ticket modal from any history row
    val ticketsBySaleId: StateFlow<Map<Long, SaleTicketData>> = combine(
        repository.allSales,
        repository.allSaleItems,
        allProducts
    ) { sales, saleItems, products ->
        val prodNames = products.associate { it.id to it.name }
        val itemsBySale = saleItems.groupBy { it.saleId }
        sales.associate { sale ->
            val resolvedItems = itemsBySale[sale.id].orEmpty().map { item ->
                if (item.productNameSnapshot.isBlank()) {
                    item.copy(productNameSnapshot = prodNames[item.productId] ?: "Item #${item.productId}")
                } else {
                    item
                }
            }
            sale.id to SaleTicketData(sale = sale, items = resolvedItems)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _activeTicket = MutableStateFlow<SaleTicketData?>(null)
    val activeTicket: StateFlow<SaleTicketData?> = _activeTicket.asStateFlow()

    fun openTicket(ticket: SaleTicketData) {
        _activeTicket.value = ticket
    }

    fun openTicketForSale(sale: SaleEntity) {
        val existing = ticketsBySaleId.value[sale.id]
        _activeTicket.value = existing ?: SaleTicketData(sale = sale, items = emptyList())
    }

    fun dismissTicket() {
        _activeTicket.value = null
    }

    private val _activeDailyTicket = MutableStateFlow<DailySalesGroup?>(null)
    val activeDailyTicket: StateFlow<DailySalesGroup?> = _activeDailyTicket.asStateFlow()

    fun openDailyTicket(group: DailySalesGroup) {
        _activeDailyTicket.value = group
    }

    fun dismissDailyTicket() {
        _activeDailyTicket.value = null
    }

    val recentRestocks: StateFlow<List<RestockLogEntity>> = repository.recentRestocks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingSupplierReturns: StateFlow<List<ReturnLogEntity>> = repository.pendingSupplierReturns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<StoreSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoreSettings())

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private var lastUpdateCheckElapsedMs: Long = 0L
    private var dismissedUpdateTag: String? = null

    fun effectiveUpdateRepo(): String = BuildConfig.GITHUB_REPO.trim()

    fun openUpdateDialog() {
        _showUpdateDialog.value = true
    }

    fun dismissUpdateDialog() {
        if (_updateState.value !is UpdateState.Downloading) {
            val current = _updateState.value
            if (current is UpdateState.UpdateAvailable) {
                dismissedUpdateTag = current.release.tagName
            }
            _showUpdateDialog.value = false
        }
    }

    fun checkUpdatesOnForeground() {
        val elapsed = SystemClock.elapsedRealtime()
        val hasCheckedBefore = lastUpdateCheckElapsedMs > 0L
        val elapsedSinceLast = elapsed - lastUpdateCheckElapsedMs
        // Skip rapid re-entry (e.g., screen rotation) within 15 seconds
        if (hasCheckedBefore && elapsedSinceLast < MIN_FOREGROUND_CHECK_GAP_MS) return

        // Treat a genuine app open/resume as a fresh reminder opportunity
        dismissedUpdateTag = null
        checkForUpdates(manual = false)
    }

    fun checkUpdatesPeriodically() {
        checkForUpdates(manual = false)
    }

    fun checkForUpdates(manual: Boolean = true) {
        val currentState = _updateState.value
        if (currentState is UpdateState.Checking || currentState is UpdateState.Downloading) {
            return
        }
        // Do not clobber a downloaded APK waiting to be installed during background polls
        if (!manual && currentState is UpdateState.ReadyToInstall) {
            return
        }
        val repo = effectiveUpdateRepo()
        if (repo.isEmpty() || !AppUpdateManager.isValidRepoSlug(repo)) {
            if (manual) _updateState.value = UpdateState.NotConfigured
            return
        }

        lastUpdateCheckElapsedMs = SystemClock.elapsedRealtime()
        viewModelScope.launch {
            if (manual || currentState is UpdateState.Idle) {
                _updateState.value = UpdateState.Checking
            }
            val result = AppUpdateManager.checkLatestRelease(
                repoSlug = repo,
                currentVersion = BuildConfig.VERSION_NAME
            )
            when (result) {
                is UpdateState.UpdateAvailable -> {
                    _updateState.value = result
                    if (manual || result.release.tagName != dismissedUpdateTag) {
                        _showUpdateDialog.value = true
                    }
                }
                is UpdateState.UpToDate -> {
                    _updateState.value = result
                    if (manual) _toastMessage.tryEmit("You're on the latest version (v${BuildConfig.VERSION_NAME})")
                }
                is UpdateState.Error -> {
                    if (manual) {
                        _updateState.value = result
                        _toastMessage.tryEmit(result.message)
                    } else if (currentState is UpdateState.Idle || currentState is UpdateState.Checking) {
                        // Keep UI quiet on offline silent checks and don't clobber known state
                        _updateState.value = result
                    }
                }
                else -> Unit
            }
        }
    }

    companion object {
        const val UPDATE_POLL_INTERVAL_MS = 3 * 60 * 1000L
        private const val MIN_FOREGROUND_CHECK_GAP_MS = 15_000L
    }

    fun downloadAndInstallUpdate(release: AppReleaseInfo) {
        val appContext = getApplication<Application>()
        viewModelScope.launch {
            _updateState.value = UpdateState.Downloading(
                release = release,
                progressPercent = 0,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes
            )
            val result = AppUpdateManager.downloadApk(appContext, release) { pct, downloaded, total ->
                _updateState.value = UpdateState.Downloading(
                    release = release,
                    progressPercent = pct,
                    downloadedBytes = downloaded,
                    totalBytes = total
                )
            }
            result.fold(
                onSuccess = { apkFile ->
                    val launched = try {
                        AppUpdateManager.launchInstaller(appContext, apkFile)
                    } catch (e: Exception) {
                        _updateState.value = UpdateState.Error(
                            "Could not open installer: ${e.localizedMessage ?: "error"}"
                        )
                        return@fold
                    }
                    _updateState.value = UpdateState.ReadyToInstall(
                        release = release,
                        apkFile = apkFile,
                        needsInstallPermission = !launched
                    )
                    _showUpdateDialog.value = true
                },
                onFailure = { error ->
                    _updateState.value = UpdateState.Error(
                        "Download failed: ${error.localizedMessage ?: "network error"}"
                    )
                    _showUpdateDialog.value = true
                }
            )
        }
    }

    fun installDownloadedApk(apkFile: File) {
        val appContext = getApplication<Application>()
        val current = _updateState.value
        val release = (current as? UpdateState.ReadyToInstall)?.release
        try {
            val launched = AppUpdateManager.launchInstaller(appContext, apkFile)
            if (release != null) {
                _updateState.value = UpdateState.ReadyToInstall(
                    release = release,
                    apkFile = apkFile,
                    needsInstallPermission = !launched
                )
            }
        } catch (e: Exception) {
            _updateState.value = UpdateState.Error(
                "Could not open installer: ${e.localizedMessage ?: "error"}"
            )
        }
    }

    // Reactive Utang Ledger combining debtors, utang sales, sale items, and payments
    val debtorLedgers: StateFlow<List<DebtorLedgerSummary>> = combine(
        repository.allDebtors,
        repository.allUtangSales,
        repository.allSaleItems,
        repository.allUtangPayments
    ) { debtors, utangSales, saleItems, payments ->
        val itemsBySale = saleItems.groupBy { it.saleId }
        val salesByDebtor = utangSales.filter { it.debtorId != null }.groupBy { it.debtorId!! }
        val paymentsByDebtor = payments.groupBy { it.debtorId }

        debtors.map { debtor ->
            val dSales = salesByDebtor[debtor.id].orEmpty().sortedByDescending { it.timestamp }
            val dPayments = paymentsByDebtor[debtor.id].orEmpty().sortedByDescending { it.timestamp }
            val entries = dSales.map { sale ->
                UtangEntryRecord(sale = sale, items = itemsBySale[sale.id].orEmpty())
            }
            val totalUtang = dSales.sumOf { it.totalAmountCents }
            val totalPaid = dPayments.sumOf { it.amountCents }
            val lastSale = dSales.maxOfOrNull { it.timestamp } ?: 0L
            val lastPayment = dPayments.maxOfOrNull { it.timestamp } ?: 0L
            DebtorLedgerSummary(
                debtor = debtor,
                totalUtangCents = totalUtang,
                totalPaidCents = totalPaid,
                entries = entries,
                payments = dPayments,
                lastActivityMillis = maxOf(debtor.updatedAt, lastSale, lastPayment)
            )
        }.sortedWith(
            compareByDescending<DebtorLedgerSummary> { it.balanceCents > 0L }
                .thenByDescending { it.lastActivityMillis }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val dailyBounds: Pair<Long, Long> = currentDayBounds()
    private val monthlyBounds: Pair<Long, Long> = currentMonthBounds()
    private val yearlyBounds: Pair<Long, Long> = currentYearBounds()

    val dailySummary: StateFlow<SalesSummary> = repository
        .observeSummary(dailyBounds.first, dailyBounds.second)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SalesSummary())

    val monthlySummary: StateFlow<SalesSummary> = repository
        .observeSummary(monthlyBounds.first, monthlyBounds.second)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SalesSummary())

    val yearlySummary: StateFlow<SalesSummary> = repository
        .observeSummary(yearlyBounds.first, yearlyBounds.second)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SalesSummary())

    // Cart state (productId -> qty)
    private val _cartMap = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val cartLines: StateFlow<List<CartLine>> = combine(allProducts, _cartMap) { products, map ->
        val byId = products.associateBy { it.id }
        map.entries.mapNotNull { (id, qty) ->
            val product = byId[id]
            if (product != null && qty > 0) CartLine(product, qty) else null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _unknownBarcodePrompt = MutableStateFlow<String?>(null)
    val unknownBarcodePrompt: StateFlow<String?> = _unknownBarcodePrompt.asStateFlow()

    private val _sellSearch = MutableStateFlow("")
    val sellSearch: StateFlow<String> = _sellSearch.asStateFlow()

    private val _stockSearch = MutableStateFlow("")
    val stockSearch: StateFlow<String> = _stockSearch.asStateFlow()

    private val _stockFilter = MutableStateFlow(StockFilter.ALL)
    val stockFilter: StateFlow<StockFilter> = _stockFilter.asStateFlow()

    private val _utangSearch = MutableStateFlow("")
    val utangSearch: StateFlow<String> = _utangSearch.asStateFlow()

    fun setSellSearch(query: String) { _sellSearch.value = query }
    fun setStockSearch(query: String) { _stockSearch.value = query }
    fun setStockFilter(filter: StockFilter) { _stockFilter.value = filter }
    fun setUtangSearch(query: String) { _utangSearch.value = query }

    fun dismissUnknownBarcode() { _unknownBarcodePrompt.value = null }
    fun promptUnknownBarcode(barcode: String) { _unknownBarcodePrompt.value = barcode }

    fun addToCart(product: ProductEntity) {
        _cartMap.value = _cartMap.value.toMutableMap().apply {
            val current = this[product.id] ?: 0
            this[product.id] = current + 1
        }
    }

    fun decrementFromCart(productId: Long) {
        _cartMap.value = _cartMap.value.toMutableMap().apply {
            val next = (this[productId] ?: 0) - 1
            if (next <= 0) remove(productId) else this[productId] = next
        }
    }

    fun clearCart() {
        _cartMap.value = emptyMap()
    }

    fun onBarcodeScannedForSale(barcode: String) {
        viewModelScope.launch {
            val product = repository.findByBarcode(barcode)
            if (product != null) {
                addToCart(product)
                _toastMessage.tryEmit("Added ${product.name}")
            } else {
                _unknownBarcodePrompt.value = barcode
            }
        }
    }

    fun checkout(
        paymentType: PaymentType,
        debtorName: String? = null,
        amountTenderedCents: Long? = null,
        onSuccess: (SaleTicketData) -> Unit = {}
    ) {
        val currentCart = cartLines.value
        if (currentCart.isEmpty()) return
        val totalCents = currentCart.sumOf { it.lineTotalCents }
        val isPaidInFull = amountTenderedCents != null && amountTenderedCents >= totalCents
        val isShortCash = paymentType == PaymentType.CASH && amountTenderedCents != null && amountTenderedCents < totalCents
        val isEffectivelyUtang = (paymentType == PaymentType.UTANG && !isPaidInFull) || isShortCash
        val effectivePaymentType = if (isEffectivelyUtang) PaymentType.UTANG else if (paymentType == PaymentType.UTANG) PaymentType.CASH else paymentType

        if (isEffectivelyUtang && debtorName.isNullOrBlank()) {
            _toastMessage.tryEmit("Please enter the debtor name for the unpaid Utang balance")
            return
        }
        viewModelScope.launch {
            try {
                val (savedSale, savedItems) = repository.recordSale(
                    cart = currentCart,
                    paymentType = effectivePaymentType,
                    debtorName = if (isEffectivelyUtang) debtorName else null,
                    amountTenderedCents = amountTenderedCents
                )
                val ticket = SaleTicketData(sale = savedSale, items = savedItems)
                clearCart()
                _activeTicket.value = ticket
                onSuccess(ticket)
            } catch (e: Exception) {
                _toastMessage.tryEmit("Could not save sale: ${e.localizedMessage ?: "error"}")
            }
        }
    }

    fun deleteProduct(product: ProductEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            when (val result = repository.deleteProduct(product)) {
                is DeleteProductResult.Deleted -> {
                    ProductImageStorage.deleteIfInternal(getApplication(), product.imagePath)
                    _cartMap.value = _cartMap.value.toMutableMap().apply { remove(product.id) }
                    _toastMessage.tryEmit("Deleted ${product.name}")
                    onDeleted()
                }
                is DeleteProductResult.BlockedByHistory -> {
                    _toastMessage.tryEmit(
                        "Cannot delete ${product.name} (${result.totalRecords} past log${if (result.totalRecords == 1) "" else "s"} linked)"
                    )
                }
            }
        }
    }

    fun recordUtangPayment(debtorId: Long, debtorName: String, amountCents: Long, note: String?) {
        if (amountCents <= 0L) return
        viewModelScope.launch {
            try {
                repository.recordUtangPayment(debtorId, amountCents, note)
                _toastMessage.tryEmit("Payment recorded for $debtorName")
            } catch (e: Exception) {
                _toastMessage.tryEmit("Could not save payment")
            }
        }
    }

    fun saveProduct(
        existing: ProductEntity? = null,
        name: String,
        barcode: String?,
        unitsPerPack: Int,
        costPriceCents: Long,
        sellingPriceCents: Long,
        stockQty: Int,
        reorderThreshold: Int,
        isFavorite: Boolean,
        imagePath: String? = null,
        addToCartAfterSave: Boolean = false,
        onSaved: (ProductEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val cleanedBarcode = barcode?.trim()?.takeIf { it.isNotEmpty() }
                val cleanedImagePath = imagePath?.takeIf { it.isNotBlank() }
                if (existing == null) {
                    val entity = ProductEntity(
                        name = name.trim(),
                        barcode = cleanedBarcode,
                        unitsPerPack = unitsPerPack.coerceAtLeast(1),
                        costPriceCents = costPriceCents,
                        sellingPriceCents = sellingPriceCents,
                        stockQty = stockQty.coerceAtLeast(0),
                        reorderThreshold = reorderThreshold.coerceAtLeast(0),
                        isFavorite = isFavorite,
                        imagePath = cleanedImagePath
                    )
                    val newId = repository.addProduct(entity)
                    val savedEntity = entity.copy(id = newId)
                    if (addToCartAfterSave) {
                        addToCart(savedEntity)
                    }
                    _toastMessage.tryEmit("Saved ${entity.name}")
                    _unknownBarcodePrompt.value = null
                    onSaved(savedEntity)
                } else {
                    val updated = existing.copy(
                        name = name.trim(),
                        barcode = cleanedBarcode,
                        unitsPerPack = unitsPerPack.coerceAtLeast(1),
                        costPriceCents = costPriceCents,
                        sellingPriceCents = sellingPriceCents,
                        stockQty = stockQty.coerceAtLeast(0),
                        reorderThreshold = reorderThreshold.coerceAtLeast(0),
                        isFavorite = isFavorite,
                        imagePath = cleanedImagePath
                    )
                    repository.updateProduct(updated)
                    if (existing.imagePath != cleanedImagePath) {
                        ProductImageStorage.deleteIfInternal(getApplication(), existing.imagePath)
                    }
                    _toastMessage.tryEmit("Updated ${updated.name}")
                    _unknownBarcodePrompt.value = null
                    onSaved(updated)
                }
            } catch (e: Exception) {
                _toastMessage.tryEmit("Failed to save item (duplicate barcode?)")
            }
        }
    }

    fun adjustStockQuick(productId: Long, newQty: Int) {
        viewModelScope.launch {
            repository.setStockQty(productId, newQty)
        }
    }

    fun toggleFavorite(product: ProductEntity) {
        viewModelScope.launch {
            repository.setFavorite(product.id, !product.isFavorite)
        }
    }

    fun setFavorite(productId: Long, isFavorite: Boolean) {
        viewModelScope.launch {
            repository.setFavorite(productId, isFavorite)
        }
    }

    fun recordRestock(
        product: ProductEntity,
        qtyAdded: Int,
        totalCostCents: Long,
        note: String?
    ) {
        if (qtyAdded <= 0) return
        viewModelScope.launch {
            try {
                repository.recordRestock(
                    productId = product.id,
                    qtyAdded = qtyAdded,
                    totalCostCents = totalCostCents,
                    supplierNote = note
                )
                _toastMessage.tryEmit("Restocked +$qtyAdded pcs of ${product.name}")
            } catch (e: Exception) {
                _toastMessage.tryEmit("Could not save restock")
            }
        }
    }

    fun recordReturn(
        saleId: Long?,
        product: ProductEntity,
        qty: Int,
        refundAmountCents: Long,
        condition: ReturnCondition,
        type: ReturnType,
        note: String?,
        exchangeNewProductId: Long? = null,
        exchangeNewQty: Int = 0
    ) {
        if (qty <= 0) return
        viewModelScope.launch {
            try {
                repository.recordReturn(
                    saleId = saleId,
                    productId = product.id,
                    qty = qty,
                    refundAmountCents = refundAmountCents,
                    condition = condition,
                    type = type,
                    note = note,
                    exchangeNewProductId = exchangeNewProductId,
                    exchangeNewQty = exchangeNewQty
                )
                val label = when (type) {
                    ReturnType.CUSTOMER_REFUND -> "Refund logged"
                    ReturnType.CUSTOMER_EXCHANGE -> "Exchange logged"
                    ReturnType.SUPPLIER_BO -> "Supplier BO added"
                }
                _toastMessage.tryEmit("$label for ${product.name}")
            } catch (e: Exception) {
                _toastMessage.tryEmit("Could not save return")
            }
        }
    }

    fun resolveSupplierBo(returnId: Long) {
        viewModelScope.launch {
            repository.markSupplierBoResolved(returnId)
            _toastMessage.tryEmit("Marked Supplier BO as resolved")
        }
    }

    fun loadStarterCatalog() {
        viewModelScope.launch {
            repository.loadStarterCatalog()
            _toastMessage.tryEmit("Added 10 starter items (no-SKU items pinned to Quick-Tap Grid)")
        }
    }

    fun updateStoreName(name: String) {
        viewModelScope.launch { preferences.updateStoreName(name) }
    }

    fun setBeepEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setBeepEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setVibrationEnabled(enabled) }
    }

    suspend fun buildJsonBackup(): String {
        val json = repository.exportJson()
        preferences.setLastBackupMillis(System.currentTimeMillis())
        return json
    }

    fun restoreFromJsonString(json: String) {
        viewModelScope.launch {
            try {
                val summary = repository.restoreJson(json)
                _toastMessage.tryEmit(
                    "Restored ${summary.productsRestored} items, ${summary.salesRestored} sales & ${summary.debtorsRestored} debtors"
                )
            } catch (e: Exception) {
                _toastMessage.tryEmit("Backup file invalid: ${e.localizedMessage ?: "error"}")
            }
        }
    }

    suspend fun buildCsvReport(): String = repository.exportCsv()

    fun notify(message: String) {
        _toastMessage.tryEmit(message)
    }

    private fun createFinancialsFlow(startMillis: Long, endMillis: Long) = combine(
        repository.observeCashSales(startMillis, endMillis),
        repository.observeGcashSales(startMillis, endMillis),
        repository.observeUtangSales(startMillis, endMillis),
        repository.observeCashRefunds(startMillis, endMillis),
        repository.observeTotalRestockCost(startMillis, endMillis)
    ) { cashSales, gcashSales, utangSales, refunds, restock ->
        PeriodFinancials(
            cashSalesCents = cashSales,
            gcashSalesCents = gcashSales,
            utangSalesCents = utangSales,
            cashRefundsCents = refunds,
            restockCostCents = restock
        )
    }

    private fun currentDayBounds(): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        return start to end
    }

    private fun currentMonthBounds(): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        return start to end
    }

    private fun currentYearBounds(): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 31)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        return start to end
    }
}

internal fun buildDailySalesGroups(
    sales: List<SaleEntity>,
    saleItems: List<SaleItemEntity>,
    products: List<ProductEntity>,
    nowMillis: Long = System.currentTimeMillis()
): List<DailySalesGroup> {
    if (sales.isEmpty()) return emptyList()

    val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val displayFmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    val shortFmt = SimpleDateFormat("MMM d", Locale.getDefault())

    val todayKey = keyFmt.format(Date(nowMillis))
    val yesterdayMillis = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, -1)
    }.timeInMillis
    val yesterdayKey = keyFmt.format(Date(yesterdayMillis))

    val prodNames = products.associate { it.id to it.name }
    val itemsBySale = saleItems.groupBy { it.saleId }

    return sales
        .sortedByDescending { it.timestamp }
        .groupBy { keyFmt.format(Date(it.timestamp)) }
        .map { (dayKey, daySales) ->
            val firstTs = daySales.first().timestamp
            val label = when (dayKey) {
                todayKey -> "Today · ${shortFmt.format(Date(firstTs))}"
                yesterdayKey -> "Yesterday · ${shortFmt.format(Date(firstTs))}"
                else -> displayFmt.format(Date(firstTs))
            }
            val tickets = daySales.map { sale ->
                val resolvedItems = itemsBySale[sale.id].orEmpty().map { item ->
                    if (item.productNameSnapshot.isBlank()) {
                        item.copy(productNameSnapshot = prodNames[item.productId] ?: "Item #${item.productId}")
                    } else item
                }
                SaleTicketData(sale = sale, items = resolvedItems)
            }

            // Aggregate items sold across all transactions for that day
            val itemTotals = linkedMapOf<Pair<Long, String>, Pair<Int, Long>>()
            tickets.forEach { ticket ->
                ticket.items.forEach { item ->
                    val name = item.productNameSnapshot.ifBlank { prodNames[item.productId] ?: "Item #${item.productId}" }
                    val key = item.productId to name
                    val prev = itemTotals[key] ?: (0 to 0L)
                    itemTotals[key] = (prev.first + item.qty) to (prev.second + item.priceAtSaleCents * item.qty)
                }
            }
            val aggregated = itemTotals.entries
                .map { (key, stats) ->
                    DailyItemSalesSummary(
                        productId = key.first,
                        productName = key.second,
                        totalQty = stats.first,
                        totalRevenueCents = stats.second
                    )
                }
                .sortedWith(compareByDescending<DailyItemSalesSummary> { it.totalRevenueCents }.thenByDescending { it.totalQty })

            DailySalesGroup(
                dayKey = dayKey,
                displayLabel = label,
                totalSalesCents = daySales.sumOf { it.totalAmountCents },
                transactionCount = daySales.size,
                itemsSold = aggregated,
                tickets = tickets
            )
        }
        .sortedByDescending { it.dayKey }
}
