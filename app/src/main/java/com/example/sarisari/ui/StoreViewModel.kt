package com.example.sarisari.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.sarisari.data.local.PaymentType
import com.example.sarisari.data.local.ProductImageStorage
import com.example.sarisari.data.local.StoreDatabase
import com.example.sarisari.data.local.StorePreferences
import com.example.sarisari.data.local.StoreSettings
import com.example.sarisari.data.local.shouldShowInitialOnboarding
import com.example.sarisari.data.local.dto.SalesSummary
import com.example.sarisari.data.local.entity.DebtorEntity
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.RestockLogEntity
import com.example.sarisari.data.local.entity.SaleEntity
import com.example.sarisari.data.local.entity.SaleItemEntity
import com.example.sarisari.data.local.entity.StockingListItemEntity
import com.example.sarisari.data.local.entity.UtangPaymentEntity
import com.example.sarisari.data.repository.CartLine
import com.example.sarisari.data.repository.DeleteProductResult
import com.example.sarisari.data.repository.StoreRepository
import com.example.sarisari.ui.restock.StockingListWithItems
import com.example.sarisari.ui.restock.filterSuggestedRestockProducts
import com.example.sarisari.ui.restock.fuzzyMatchProducts
import com.example.sarisari.ui.restock.groupStockingHistory
import com.example.sarisari.update.AppReleaseInfo
import com.example.sarisari.update.AppUpdateManager
import com.example.sarisari.update.UpdateState
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class OnboardingGate {
    LOADING,
    SHOW,
    COMPLETED
}

enum class StockFilter(val label: String) {
    ALL("All"),
    TO_BUY("Low Stock"),
    FAVORITES("Quick-Tap"),
    NO_BARCODE("No Barcode")
}

data class PeriodFinancials(
    val cashSalesCents: Long = 0L,
    val gcashSalesCents: Long = 0L,
    val utangSalesCents: Long = 0L,
    val restockCostCents: Long = 0L
) {
    val totalSalesCents: Long get() = cashSalesCents + gcashSalesCents + utangSalesCents
    val netAfterRestockCents: Long get() = totalSalesCents - restockCostCents
}

data class UtangEntryRecord(
    val sale: SaleEntity,
    val items: List<SaleItemEntity>,
    val cashPaidAtCheckoutCents: Long = 0L
) {
    val netDebtCents: Long
        get() = (sale.totalAmountCents - cashPaidAtCheckoutCents).coerceAtLeast(0L)
    val isKulang: Boolean
        get() = cashPaidAtCheckoutCents > 0L && netDebtCents > 0L
}

private val TicketIdInNoteRegex = Regex("""\(Ticket #(\d+)\)""")

internal fun isCheckoutCashPaidNote(note: String?): Boolean {
    val trimmed = note?.trim().orEmpty()
    return trimmed.startsWith("Cash paid at checkout", ignoreCase = true) ||
        trimmed.startsWith("Partial cash paid at checkout", ignoreCase = true)
}

/**
 * Pairs checkout upfront cash-paid records with their parent Kulang sales so each
 * Kulang purchase appears as a single net-debt entry while follow-up Bayad rows remain
 * separate. Unmatched payments are preserved as standalone Bayad rows so no peso is lost.
 */
internal fun buildDebtorLedgerSummary(
    debtor: DebtorEntity,
    rawSales: List<SaleEntity>,
    rawPayments: List<UtangPaymentEntity>,
    itemsBySale: Map<Long, List<SaleItemEntity>>
): DebtorLedgerSummary {
    val dSales = rawSales.sortedByDescending { it.timestamp }
    val dPayments = rawPayments.sortedByDescending { it.timestamp }
    val saleById = dSales.associateBy { it.id }

    val pairedCashBySaleId = mutableMapOf<Long, Long>()
    val pairedPaymentIds = mutableSetOf<Long>()

    // Pass 1: Match explicitly by Ticket #ID in the payment note.
    dPayments.forEach { payment ->
        if (!isCheckoutCashPaidNote(payment.note) || payment.amountCents <= 0L) return@forEach
        val ticketId = TicketIdInNoteRegex.find(payment.note.orEmpty())
            ?.groupValues?.getOrNull(1)?.toLongOrNull() ?: return@forEach
        val sale = saleById[ticketId] ?: return@forEach
        val current = pairedCashBySaleId[ticketId] ?: 0L
        if (current + payment.amountCents <= sale.totalAmountCents) {
            pairedCashBySaleId[ticketId] = current + payment.amountCents
            pairedPaymentIds += payment.id
        }
    }

    // Pass 2: Safe legacy fallback matching exact timestamp + tendered amount.
    dPayments.forEach { payment ->
        if (payment.id in pairedPaymentIds || !isCheckoutCashPaidNote(payment.note) || payment.amountCents <= 0L) {
            return@forEach
        }
        val candidate = dSales.firstOrNull { sale ->
            val current = pairedCashBySaleId[sale.id] ?: 0L
            current == 0L &&
                sale.timestamp == payment.timestamp &&
                (sale.amountTenderedCents ?: 0L) == payment.amountCents &&
                payment.amountCents < sale.totalAmountCents
        } ?: return@forEach
        pairedCashBySaleId[candidate.id] = payment.amountCents
        pairedPaymentIds += payment.id
    }

    val entries = dSales.map { sale ->
        UtangEntryRecord(
            sale = sale,
            items = itemsBySale[sale.id].orEmpty(),
            cashPaidAtCheckoutCents = pairedCashBySaleId[sale.id] ?: 0L
        )
    }
    val followUpPayments = dPayments.filterNot { it.id in pairedPaymentIds }
    val totalUtang = entries.sumOf { it.netDebtCents }
    val totalPaid = followUpPayments.sumOf { it.amountCents }
    val lastSale = dSales.maxOfOrNull { it.timestamp } ?: 0L
    val lastPayment = dPayments.maxOfOrNull { it.timestamp } ?: 0L

    return DebtorLedgerSummary(
        debtor = debtor,
        totalUtangCents = totalUtang,
        totalPaidCents = totalPaid,
        entries = entries,
        payments = followUpPayments,
        lastActivityMillis = maxOf(debtor.updatedAt, lastSale, lastPayment)
    )
}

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

data class RemovedCartItem(
    val product: ProductEntity,
    val qty: Int,
    val token: Long
)

class StoreViewModel(application: Application) : AndroidViewModel(application) {
    private val db = StoreDatabase.getInstance(application)
    val repository = StoreRepository(db)
    private val preferences = StorePreferences(application)

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    val allProducts: StateFlow<List<ProductEntity>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockProducts: StateFlow<List<ProductEntity>> = combine(
        repository.allProducts,
        preferences.settingsFlow
    ) { products, storeSettings ->
        val threshold = storeSettings.lowStockThreshold.coerceAtLeast(0)
        products
            .filter { it.stockQty <= threshold }
            .sortedWith(compareBy<ProductEntity> { it.stockQty }.thenBy { it.name })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stockingListHistories: StateFlow<List<StockingListWithItems>> = combine(
        repository.stockingLists,
        repository.stockingListItems
    ) { lists, items ->
        groupStockingHistory(lists, items).filter { it.items.isNotEmpty() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stockingListItems: StateFlow<List<StockingListItemEntity>> = repository.stockingListItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedStockingListId = MutableStateFlow<Long?>(null)
    val selectedStockingListId: StateFlow<Long?> = _selectedStockingListId.asStateFlow()

    val unpickedStockingCount: StateFlow<Int> = stockingListHistories
        .combine(MutableStateFlow(Unit)) { histories, _ ->
            histories.filter { !it.list.isCompleted }.sumOf { it.unpickedCount }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val suggestedRestockProducts: StateFlow<List<ProductEntity>> = combine(
        lowStockProducts,
        stockingListHistories,
        _selectedStockingListId
    ) { lowStock, histories, selectedId ->
        val selectedEntry = selectedId?.takeIf { it > 0L }?.let { id -> histories.find { it.list.id == id } }
        val activeItems = when {
            selectedId == 0L -> emptyList()
            selectedEntry == null -> histories.filter { !it.list.isCompleted }.flatMap { it.items }
            selectedEntry.list.isCompleted -> emptyList()
            else -> selectedEntry.items
        }
        filterSuggestedRestockProducts(lowStock, activeItems)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pendingCustomStorePromotions = MutableStateFlow<List<StockingListItemEntity>>(emptyList())
    val pendingCustomStorePromotions: StateFlow<List<StockingListItemEntity>> =
        _pendingCustomStorePromotions.asStateFlow()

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

    private val _recentReceiptHints = MutableStateFlow<Map<Long, Int>>(emptyMap())

    // Daily resetting chronological receipt numbers (#0001 each day)
    val dailyReceiptNumbers: StateFlow<Map<Long, Int>> = combine(
        repository.allSales,
        _recentReceiptHints
    ) { sales, hints ->
        hints + buildDailyReceiptNumbers(sales)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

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

    val settings: StateFlow<StoreSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoreSettings())

    private val _onboardingGate = MutableStateFlow(OnboardingGate.LOADING)
    val onboardingGate: StateFlow<OnboardingGate> = _onboardingGate.asStateFlow()

    private val _isReplayingOnboarding = MutableStateFlow(false)
    val isReplayingOnboarding: StateFlow<Boolean> = _isReplayingOnboarding.asStateFlow()

    init {
        viewModelScope.launch {
            if (!preferences.isNoSkuAutoFavoriteMigrated()) {
                repository.enableFavoriteForNoSkuProducts()
                preferences.markNoSkuAutoFavoriteMigrated()
            }
            val flag = preferences.onboardingCompletedFlow.first()
            val show = if (flag != null) {
                !flag
            } else {
                val hasProducts = repository.allProducts.first().isNotEmpty()
                val hasSales = repository.allSales.first().isNotEmpty()
                val hasSavedSettings = preferences.hasAnySavedSettingFlow.first()
                val shouldShow = shouldShowInitialOnboarding(
                    onboardingFlag = null,
                    hasExistingProducts = hasProducts,
                    hasExistingSales = hasSales,
                    hasCustomizedSettings = hasSavedSettings
                )
                if (!shouldShow) {
                    preferences.setOnboardingCompleted(true)
                }
                shouldShow
            }
            _onboardingGate.value = if (show) OnboardingGate.SHOW else OnboardingGate.COMPLETED
        }
    }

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
            buildDebtorLedgerSummary(
                debtor = debtor,
                rawSales = salesByDebtor[debtor.id].orEmpty(),
                rawPayments = paymentsByDebtor[debtor.id].orEmpty(),
                itemsBySale = itemsBySale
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

    private val _pendingRemovedCartItem = MutableStateFlow<RemovedCartItem?>(null)
    val pendingRemovedCartItem: StateFlow<RemovedCartItem?> = _pendingRemovedCartItem.asStateFlow()
    private var undoExpiryJob: Job? = null
    private var undoTokenCounter: Long = 0L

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

    fun addToCart(product: ProductEntity): Boolean {
        val latest = allProducts.value.firstOrNull { it.id == product.id } ?: product
        if (latest.stockQty <= 0) {
            _toastMessage.tryEmit("${latest.name} is out of stock")
            return false
        }
        val current = _cartMap.value[latest.id] ?: 0
        if (current >= latest.stockQty) {
            _toastMessage.tryEmit("Only ${latest.stockQty} left for ${latest.name}")
            return false
        }
        _cartMap.value = _cartMap.value.toMutableMap().apply {
            this[latest.id] = current + 1
        }
        return true
    }

    fun decrementFromCart(productId: Long) {
        _cartMap.value = _cartMap.value.toMutableMap().apply {
            val next = (this[productId] ?: 0) - 1
            if (next <= 0) remove(productId) else this[productId] = next
        }
    }

    fun setCartQty(product: ProductEntity, targetQty: Int) {
        val latest = allProducts.value.firstOrNull { it.id == product.id } ?: product
        if (targetQty <= 0) {
            _cartMap.value = _cartMap.value.toMutableMap().apply {
                remove(latest.id)
            }
            return
        }
        if (latest.stockQty <= 0) {
            _toastMessage.tryEmit("${latest.name} is out of stock")
            return
        }
        val clamped = targetQty.coerceAtMost(latest.stockQty)
        if (targetQty > latest.stockQty) {
            _toastMessage.tryEmit("Only ${latest.stockQty} left for ${latest.name}")
        }
        _cartMap.value = _cartMap.value.toMutableMap().apply {
            this[latest.id] = clamped
        }
    }

    fun removeFromCart(productId: Long) {
        val qty = _cartMap.value[productId] ?: return
        val product = allProducts.value.firstOrNull { it.id == productId }
        _cartMap.value = _cartMap.value.toMutableMap().apply {
            remove(productId)
        }
        if (product != null && qty > 0) {
            undoExpiryJob?.cancel()
            val token = ++undoTokenCounter
            _pendingRemovedCartItem.value = RemovedCartItem(
                product = product,
                qty = qty,
                token = token
            )
            undoExpiryJob = viewModelScope.launch {
                delay(4000L)
                if (_pendingRemovedCartItem.value?.token == token) {
                    _pendingRemovedCartItem.value = null
                }
            }
        }
    }

    fun undoRemoveFromCart() {
        val pending = _pendingRemovedCartItem.value ?: return
        undoExpiryJob?.cancel()
        _pendingRemovedCartItem.value = null

        val latest = allProducts.value.firstOrNull { it.id == pending.product.id }
        if (latest == null) {
            _toastMessage.tryEmit("${pending.product.name} is no longer available")
            return
        }
        if (latest.stockQty <= 0) {
            _toastMessage.tryEmit("${latest.name} is out of stock")
            return
        }
        val currentQty = _cartMap.value[latest.id] ?: 0
        val restoredQty = (currentQty + pending.qty).coerceAtMost(latest.stockQty)
        _cartMap.value = _cartMap.value.toMutableMap().apply {
            this[latest.id] = restoredQty
        }
        if (restoredQty < currentQty + pending.qty) {
            _toastMessage.tryEmit("Restored up to available stock (${latest.stockQty})")
        }
    }

    fun dismissUndoRemove() {
        undoExpiryJob?.cancel()
        _pendingRemovedCartItem.value = null
    }

    fun clearCart() {
        dismissUndoRemove()
        _cartMap.value = emptyMap()
    }

    fun setCartQuantity(product: ProductEntity, requestedQty: Int) {
        val latest = allProducts.value.firstOrNull { it.id == product.id } ?: product
        if (requestedQty <= 0) {
            _cartMap.value = _cartMap.value.toMutableMap().apply { remove(latest.id) }
            return
        }
        if (latest.stockQty <= 0) {
            _cartMap.value = _cartMap.value.toMutableMap().apply { remove(latest.id) }
            _toastMessage.tryEmit("${latest.name} is out of stock")
            return
        }
        val clamped = requestedQty.coerceAtMost(latest.stockQty)
        if (requestedQty > latest.stockQty) {
            _toastMessage.tryEmit("Only ${latest.stockQty} left for ${latest.name}")
        }
        _cartMap.value = _cartMap.value.toMutableMap().apply {
            this[latest.id] = clamped
        }
    }

    fun onBarcodeScannedForSale(
        barcode: String,
        onProductResolved: (ProductEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            val product = repository.findByBarcode(barcode)
            if (product != null) {
                onProductResolved(product)
                if (addToCart(product)) {
                    _toastMessage.tryEmit("Added ${product.name}")
                }
            } else {
                _toastMessage.tryEmit("Product doesn't exist.")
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

        val insufficientLine = currentCart.firstOrNull { it.product.stockQty <= 0 || it.qty > it.product.stockQty }
        if (insufficientLine != null) {
            val msg = if (insufficientLine.product.stockQty <= 0) {
                "${insufficientLine.product.name} is out of stock"
            } else {
                "Only ${insufficientLine.product.stockQty} left for ${insufficientLine.product.name}"
            }
            _toastMessage.tryEmit(msg)
            return
        }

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
                val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(savedSale.timestamp))
                val existingTodayCount = dailySalesGroups.value.firstOrNull { it.dayKey == todayKey }?.transactionCount ?: 0
                _recentReceiptHints.value = _recentReceiptHints.value + (savedSale.id to (existingTodayCount + 1))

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
        onSaved: (ProductEntity) -> Unit = {},
        onError: (String) -> Unit = {}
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
                        stockQty = existing.stockQty,
                        reorderThreshold = existing.reorderThreshold,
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
                val message = "Failed to save item (duplicate barcode?)"
                _toastMessage.tryEmit(message)
                onError(message)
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

    fun clearAllData() {
        viewModelScope.launch {
            try {
                repository.clearAllData()
                ProductImageStorage.deleteAll(getApplication())
                clearCart()
                dismissTicket()
                dismissDailyTicket()
                _unknownBarcodePrompt.value = null
                _toastMessage.tryEmit("All store data cleared")
            } catch (e: Exception) {
                _toastMessage.tryEmit("Could not clear data: ${e.localizedMessage ?: "error"}")
            }
        }
    }

    fun loadStarterCatalog() {
        viewModelScope.launch {
            val result = repository.loadStarterCatalog()
            val message = when {
                !result.hasAnyChanges -> "Starter data is already loaded"
                result.salesAdded > 0 || result.restocksAdded > 0 ->
                    "Loaded ${result.productsAdded} items, ${result.salesAdded} sales, ${result.debtorsAdded} debtors & ${result.restocksAdded} restocks"
                else ->
                    "Added ${result.productsAdded} new starter items"
            }
            _toastMessage.tryEmit(message)
        }
    }

    fun searchProductsForStocking(query: String, limit: Int = 6): List<ProductEntity> =
        fuzzyMatchProducts(allProducts.value, query, limit = limit)

    fun openStockingListEntry(listId: Long) {
        _selectedStockingListId.value = listId
    }

    fun closeStockingListEntry() {
        _selectedStockingListId.value = null
        viewModelScope.launch {
            repository.deleteEmptyStockingLists()
        }
    }

    fun startNewStockingList() {
        // Defer creating a database row until the user actually adds the first item
        _selectedStockingListId.value = 0L
    }

    fun duplicateStockingListAsNew(sourceListId: Long) {
        viewModelScope.launch {
            val newId = repository.cloneStockingList(sourceListId)
            _selectedStockingListId.value = newId
            _toastMessage.tryEmit("Started new stocking list from history")
        }
    }

    fun deleteStockingList(listId: Long) {
        viewModelScope.launch {
            if (_selectedStockingListId.value == listId) {
                _selectedStockingListId.value = null
            }
            repository.deleteStockingList(listId)
            _toastMessage.tryEmit("Deleted stocking list")
        }
    }

    fun addProductToStockingList(
        listId: Long,
        product: ProductEntity,
        qtyToAdd: Int = 1
    ) {
        viewModelScope.launch {
            val (targetListId, incremented) = repository.addProductToStockingList(
                listId = listId,
                product = product,
                qtyToAdd = qtyToAdd
            )
            if (targetListId != listId) {
                _selectedStockingListId.value = targetListId
                val message = if (listId == 0L) {
                    "Added ${product.name} to list"
                } else {
                    "Started new list · Added ${product.name}"
                }
                _toastMessage.tryEmit(message)
            } else if (incremented) {
                _toastMessage.tryEmit("Updated qty for ${product.name}")
            } else {
                _toastMessage.tryEmit("Added ${product.name} to list")
            }
        }
    }

    fun addCustomStockingItem(
        listId: Long,
        name: String,
        plannedQty: Int = 1,
        unitCostCents: Long = 0L
    ) {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            val targetListId = repository.addCustomStockingItem(
                listId = listId,
                name = cleaned,
                plannedQty = plannedQty,
                unitCostCents = unitCostCents
            )
            if (targetListId != listId) {
                _selectedStockingListId.value = targetListId
                val message = if (listId == 0L) {
                    "Added \"$cleaned\" to list"
                } else {
                    "Started new list · Added \"$cleaned\""
                }
                _toastMessage.tryEmit(message)
            } else {
                _toastMessage.tryEmit("Added \"$cleaned\" to list")
            }
        }
    }

    fun toggleStockingItemChecked(item: StockingListItemEntity) {
        viewModelScope.launch {
            val targetListId = repository.toggleStockingItemChecked(item)
            if (targetListId != item.listId) {
                _selectedStockingListId.value = targetListId
                _toastMessage.tryEmit("Started new stocking list from history")
            }
        }
    }

    fun updateStockingItemQty(item: StockingListItemEntity, newQty: Int) {
        val safeQty = newQty.coerceAtLeast(1)
        if (safeQty == item.plannedQty) return
        viewModelScope.launch {
            val targetListId = repository.updateStockingItemQty(item, safeQty)
            if (targetListId != item.listId) {
                _selectedStockingListId.value = targetListId
                _toastMessage.tryEmit("Started new stocking list from history")
            }
        }
    }

    fun updateStockingItemUnitCost(item: StockingListItemEntity, unitCostCents: Long) {
        val safeCents = unitCostCents.coerceAtLeast(0L)
        if (safeCents == item.unitCostCents) return
        viewModelScope.launch {
            val targetListId = repository.updateStockingItemUnitCost(item, safeCents)
            if (targetListId != item.listId) {
                _selectedStockingListId.value = targetListId
                _toastMessage.tryEmit("Started new stocking list from history")
            }
        }
    }

    fun deleteStockingItem(item: StockingListItemEntity) {
        viewModelScope.launch {
            val targetListId = repository.deleteStockingItem(item)
            if (targetListId != item.listId) {
                _selectedStockingListId.value = targetListId
                if (targetListId > 0L) {
                    _toastMessage.tryEmit("Started new stocking list from history")
                }
            }
        }
    }

    fun commitCheckedStockingItems(
        listId: Long,
        onComplete: (hasCustomPromotions: Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val summary = repository.commitCheckedStockingItems(listId)
                val hasPromotions = summary.customStoreItems.isNotEmpty()
                if (hasPromotions) {
                    _pendingCustomStorePromotions.value = summary.customStoreItems
                }
                val parts = buildList {
                    if (summary.restockedCount > 0) {
                        add("${summary.restockedCount} ${if (summary.restockedCount == 1) "product" else "products"} restocked")
                    }
                    if (summary.customStoreItems.isNotEmpty()) {
                        add("${summary.customStoreItems.size} custom ${if (summary.customStoreItems.size == 1) "item" else "items"} ready to catalog")
                    }
                }
                _toastMessage.tryEmit(
                    if (parts.isEmpty()) "No picked items to receive"
                    else parts.joinToString(" · ")
                )
                onComplete(hasPromotions)
            } catch (e: Exception) {
                _toastMessage.tryEmit("Could not receive stock: ${e.localizedMessage ?: "error"}")
            }
        }
    }

    fun popNextCustomStorePromotion() {
        val current = _pendingCustomStorePromotions.value
        _pendingCustomStorePromotions.value = if (current.isEmpty()) emptyList() else current.drop(1)
    }

    fun dismissAllCustomStorePromotions() {
        _pendingCustomStorePromotions.value = emptyList()
    }

    fun updateStoreName(name: String) {
        viewModelScope.launch { preferences.updateStoreName(name) }
    }

    fun setLowStockThreshold(threshold: Int) {
        viewModelScope.launch { preferences.setLowStockThreshold(threshold) }
    }

    fun setBeepEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setBeepEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setVibrationEnabled(enabled) }
    }

    fun completeOnboarding(
        storeName: String,
        lowStockThreshold: Int,
        beepEnabled: Boolean,
        vibrationEnabled: Boolean
    ) {
        viewModelScope.launch {
            preferences.saveOnboardingSetup(
                storeName = storeName,
                lowStockThreshold = lowStockThreshold,
                beepEnabled = beepEnabled,
                vibrationEnabled = vibrationEnabled
            )
            _onboardingGate.value = OnboardingGate.COMPLETED
            _isReplayingOnboarding.value = false
        }
    }

    fun skipOnboarding() {
        viewModelScope.launch {
            preferences.setOnboardingCompleted(true)
            _onboardingGate.value = OnboardingGate.COMPLETED
            _isReplayingOnboarding.value = false
        }
    }

    fun replayOnboarding() {
        _isReplayingOnboarding.value = true
    }

    fun dismissReplayOnboarding() {
        _isReplayingOnboarding.value = false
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
        repository.observeTotalRestockCost(startMillis, endMillis)
    ) { cashSales, gcashSales, utangSales, restock ->
        PeriodFinancials(
            cashSalesCents = cashSales,
            gcashSalesCents = gcashSales,
            utangSalesCents = utangSales,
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

internal fun buildDailyReceiptNumbers(sales: List<SaleEntity>): Map<Long, Int> {
    if (sales.isEmpty()) return emptyMap()
    val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val result = HashMap<Long, Int>(sales.size)
    sales
        .sortedWith(compareBy<SaleEntity> { it.timestamp }.thenBy { it.id })
        .groupBy { dayFmt.format(Date(it.timestamp)) }
        .values
        .forEach { daySales ->
            daySales.forEachIndexed { index, sale ->
                result[sale.id] = index + 1
            }
        }
    return result
}
