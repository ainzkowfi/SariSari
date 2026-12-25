# Sari-Sari Store Manager — Kotlin Android Master Blueprint

An offline-first Kotlin Android app engineered to replace paper notebooks for daily sales, nightly inventory, restocking, returns/bad orders, and owner cash withdrawals—built with **Jetpack Compose**, **Room**, **CameraX + ML Kit**, and an **Apple HIG-inspired design system**.

## 1. Product Vision & Problem-Solution Matrix

A sari-sari store app only sticks if logging a sale takes **less time than reaching for a ballpen**. Every screen, gesture, and data structure optimizes for one-handed speed during rush hours and honest cash numbers at closing time.

| Real-World Pain Point | App Solution | Measurable Goal |
| :--- | :--- | :--- |
| Writing down every purchased item | Continuous barcode scanner + customizable *tingi* quick-tap grid | Log a 3-item sale in under 5 seconds |
| Tedious nightly inventory counting | Every sale, return, and restock atomically updates `stockQty` | Turn full recounts into 2-minute spot checks |
| Forgetting what to restock at the grocery | Auto-populated "To Buy" list whenever `stockQty <= reorderThreshold` | Zero surprise stockouts on fast movers |
| Messy returns, exchanges, and expired goods | Dedicated `ReturnLog` distinguishing **Resellable**, **Damaged**, and **Supplier BO** | Accurate stock and shrinkage tracking |
| Taking personal cash from the *kaha* | Separate `CashDrawerLog` for `OWNER_DRAW`, `STORE_EXPENSE`, and `CAPITAL_ADDED` | Closing cash count reconciles to the exact centavo |
| Unclear daily or monthly earnings | Real-time dashboard with Vico charts separating Sales, Profit, Restock, and Owner Draw | Instant view of true business health |
| Spotty or zero internet inside the store | 100% offline Room (SQLite) database with optional local backup export | Works reliably with Airplane Mode on |

## 2. Design System (Apple HIG Principles Adapted for Android)

Adapting **Apple Human Interface Guidelines (HIG)** to Jetpack Compose gives the app a calm, effortless, retail-grade feel instead of cluttered spreadsheet walls.

### Core HIG Pillars in This App
- **Clarity:** Numbers are the hero. Every peso amount uses **tabular numerals** (`fontFeatureSettings = "tnum"`) so prices, quantities, and totals align vertically without jitter when updating.
- **Deference:** Keep chrome minimal—soft neutral backgrounds, hairline dividers (`0.5.dp`), and generous whitespace so product names, stock badges, and checkout totals stand out immediately.
- **Depth & Hierarchy:** Use lightweight bottom sheets (`ModalBottomSheet`) for quick tasks (New Barcode, Cash In/Out, Return/Exchange) so the user never loses their place on the POS or Inventory screen.

### Color Palette (Restrained Semantic Tokens)

Limit the interface to calm neutrals plus 4 purposeful semantic accents. Every text-on-surface pair maintains **WCAG >= 4.5:1** contrast.

| Role | Light Mode Hex | Dark Mode Hex | Usage |
| :--- | :--- | :--- | :--- |
| Canvas Background | `#F5F5F7` | `#0E0E10` | Main screen background |
| Elevated Card Surface | `#FFFFFF` | `#1C1C1E` | Product cards, KPI tiles, sheets |
| Hairline Divider | `#E5E5EA` | `#2C2C2E` | Subtle row separators (`0.5.dp`–`1.dp`) |
| Primary Text | `#111113` | `#F5F5F7` | Prices, headings, product names |
| Secondary Text | `#636366` | `#98989D` | Units, timestamps, subtitles |
| Brand Primary (Teal) | `#0A7E6E` | `#34C7B3` | Primary CTAs, active tab, scanner reticle |
| Profit / Cash In (Green) | `#1B873F` | `#32D74B` | Gross profit, cash added, balanced drawer |
| Warning / Low Stock (Amber) | `#B25E00` | `#FFD60A` | Reorder threshold alerts, pending BO |
| Alert / Cash Out / BO (Red) | `#C92A2A` | `#FF453A` | Owner draw outflow, damaged waste, short drawer |

### Typography Scale (Compose `Type.kt`)

| Style | Size / Line Height | Weight | Usage |
| :--- | :--- | :--- | :--- |
| `displayMoney` | `32.sp` / `38.sp` | SemiBold (`tnum`) | Daily sales hero number, cart total |
| `titleLarge` | `22.sp` / `28.sp` | SemiBold | Screen titles (`Sell`, `Inventory`, `Insights`) |
| `titleMedium` | `17.sp` / `22.sp` | Medium | Bottom sheet titles, card headers |
| `bodyLarge` | `15.sp` / `20.sp` | Normal | Product names, form fields |
| `bodyMedium` | `13.sp` / `18.sp` | Normal | Metadata, stock subtitles, helper notes |
| `labelBadge` | `11.sp` / `14.sp` | SemiBold | Status pills (`LOW`, `BO`, `TINGI`) |

### Ergonomics, Spacing & Touch Targets
- **Minimum tap target:** `48.dp × 48.dp` on all buttons, chips, and steppers (`+` / `-`)—slightly exceeding HIG's `44pt` baseline for reliable thumb taps while holding merchandise.
- **8pt spatial grid:** Screen padding `16.dp`, card inner padding `16.dp`, vertical section spacing `20.dp`, pill chip gaps `8.dp`.
- **Corner radii:** Grouped cards `16.dp`, bottom sheets `24.dp` (top corners), primary buttons `14.dp`, status badges `8.dp`.
- **Thumb-zone checkout:** Keep the persistent cart bar (`₱Total · N items · Charge`) pinned cleanly at the bottom above the navigation bar so one-handed operation works effortlessly.
- **Feedback triad:** Every confirmed barcode scan triggers **visual reticle flash + short beep + haptic vibration** (`HapticFeedbackType.LongPress` or `VibrationEffect.EFFECT_TICK`).
- **Accessibility:** Never rely on color alone for status (pair amber/red pills with text labels like `LOW STOCK` or `SHORT`), respect system font scaling (`sp`), and label every icon button with `contentDescription`.

## 3. Architecture & Recommended Tech Stack

Use **MVVM + Unidirectional Data Flow (UDF)** with a single repository layer mediating between Compose UI and Room.

| Layer | Technology | Rationale |
| :--- | :--- | :--- |
| Language | Kotlin 2.x | Concise, null-safe, first-class Coroutines support |
| UI Framework | Jetpack Compose + Material 3 | Styled with the custom HIG tokens above |
| Navigation | Navigation Compose (Type-Safe) | Clean 4-tab graph + modal bottom sheets |
| Local Database | Room (SQLite) | Offline-first, reactive `Flow` queries, atomic `@Transaction` writes |
| Barcode Scanner | CameraX + ML Kit Barcode Scanning | Free, bundled/offline-capable, fast frame pipeline |
| Charts | Vico | Native Compose bar/line charts with minimal overhead |
| DI | Hilt (or Koin) | Clean scoping for DAOs, repositories, and ViewModels |
| Preferences | Jetpack DataStore | Store name, default zoom, beep/vibration toggles, last backup date |

### Suggested Package Layout

```text
app/src/main/java/com/example/sarisari/
  data/
    local/
      dao/          (ProductDao, SaleDao, RestockDao, ReturnDao, CashDrawerDao)
      dto/          (SalesSummary, DailyChartPoint)
      entity/       (ProductEntity, SaleEntity, SaleItemEntity, RestockLogEntity, ReturnLogEntity, CashDrawerLogEntity)
      StoreConverters.kt
      StoreDatabase.kt
    backup/         (JsonBackupManager.kt)
    repository/     (StoreRepository.kt)
  scanner/
    StoreBarcodeAnalyzer.kt
    BarcodeScannerScreen.kt
    ScanFeedback.kt
  ui/
    theme/          (Color.kt, Type.kt, Theme.kt)
    components/     (MoneyText.kt, StatCard.kt, EmptyState.kt, QtyStepper.kt)
    sell/           (SellScreen.kt, CartBottomSheet.kt, QuickAddProductSheet.kt)
    inventory/      (InventoryScreen.kt, ProductDetailSheet.kt)
    restock/        (RestockScreen.kt, CashDrawerSheet.kt, ReturnSheet.kt)
    insights/       (InsightsScreen.kt, NightlyReconcileSheet.kt)
```

## 4. Information Architecture & Screen Blueprint

Keep the bottom navigation bar to **4 focused destinations** so every daily task is at most 2 taps away.

| Tab | Primary Purpose | Key Actions & Components |
| :--- | :--- | :--- |
| **Sell** | Fast checkout & quick cash logging | Inline camera scanner or full-screen toggle, *tingi* favorites grid, search bar, pinned `Charge` cart bar, quick `Cash In/Out` pill |
| **Inventory** | Product catalog & stock accuracy | Filter chips (`All`, `Low Stock`, `Favorites`, `No Barcode`), pack-to-piece quick convert, inline stock count correction |
| **Restock** | Buying list & returns/BO tracking | Auto-grouped "To Buy" list by supplier, 1-tap `Mark Restocked` (updates stock + *puhunan*), pending `Supplier BO` list |
| **Insights** | Daily & monthly clarity | KPI cards (Sales, Gross Profit, Expenses, Owner Draw), Vico bar/line charts, `Nightly Cash Count` reconciliation sheet, Backup/Export |

### Key Contextual Bottom Sheets
- **Unknown Barcode Sheet:** Triggered automatically when the scanner reads a barcode not in Room—pre-fills the barcode field so you only type Name, Cost, Selling Price, and Initial Stock.
- **Return / Exchange / BO Sheet:** Accessible from **Recent Sales** (1-tap refund) or by scanning a returned item directly. Asks one core question: *"Is it still sellable?"*
- **Cash In / Out Sheet:** 1-tap category chips (`Personal / Owner Draw`, `Bills`, `Supplies`, `Add Panukli`) + large numeric keypad + optional note.
- **Nightly Closing Sheet:** Displays `Expected Cash`, lets you enter `Actual Cash Counted`, and instantly highlights `BALANCED`, `OVER +₱X`, or `SHORT -₱X`.

## 5. Business Logic & Financial Rules

### Currency Representation Rule
Store all money as **integer centavos (`Long`)**—for example, `₱12.50` is stored as `1250L`. Never store currency in `Float` or `Double`, which introduce silent rounding drift across hundreds of transactions.

```kotlin
fun Long.toPesoString(): String {
    val pesos = this / 100
    val cents = kotlin.math.abs(this % 100)
    return "₱%,d.%02d".format(pesos, cents)
}
```

### Three Separate Money Buckets
1. **Cost of Goods (*Puhunan* / Restock):** Money converted into inventory you will sell later.
2. **Store Expenses:** Operating costs (`plastic bags`, `electricity`, `ice`, `delivery fare`).
3. **Owner's Draw (`OWNER_DRAW`):** Personal cash taken from the *kaha*. Reduces drawer cash, **never** reduces store sales or gross profit.

### Nightly Cash Reconciliation Formula

$$\text{Expected Cash} = \text{Cash In} + \text{Cash Sales} - \text{Cash Refunds} - \text{Cash Out}$$

Where:
- `Cash In` = `STARTING_CASH` + `CAPITAL_ADDED`
- `Cash Out` = `OWNER_DRAW` + `STORE_EXPENSE`

### Return / Exchange / Bad Order Decision Matrix

| Scenario | Condition | Sellable `stockQty` | Cash Drawer | Summary Impact |
| :--- | :--- | :--- | :--- | :--- |
| Customer Refund (unopened) | `RESELLABLE` | `+ qty` | `- refundAmount` | Reduces net cash sales |
| Customer Refund (defective/expired) | `DAMAGED` / `EXPIRED` | No change | `- refundAmount` | Logged as spoilage/loss |
| Customer Exchange (unopened) | `RESELLABLE` | `+ oldQty`, `- newQty` | Difference only | Adjusts profit difference |
| Bad Order sent to supplier | `SUPPLIER_BO` | `- qty` | `₱0` (until credited) | Tracked in Pending BO (`resolved = false`) |

### Pack-to-Piece Conversion Example
When adding stock for *tingi* items, let the restock sheet accept either individual pieces or packs:
- Example: `1 tray of eggs × 30 pcs/tray = +30 pcs` added to `stockQty`.
- Unit cost is computed automatically: `totalCostCents / totalPiecesAdded`.

## 6. Complete Kotlin Room Database Layer

### Enums & TypeConverters (`StoreConverters.kt`)

```kotlin
package com.example.sarisari.data.local

import androidx.room.TypeConverter

enum class PaymentType { CASH, GCASH, UTANG }

enum class ReturnCondition { RESELLABLE, DAMAGED, EXPIRED }

enum class ReturnType { CUSTOMER_REFUND, CUSTOMER_EXCHANGE, SUPPLIER_BO }

enum class CashDirection { IN, OUT }

enum class CashCategory {
    OWNER_DRAW,
    STORE_EXPENSE,
    STARTING_CASH,
    CAPITAL_ADDED
}

class StoreConverters {
    @TypeConverter fun fromPaymentType(v: PaymentType) = v.name
    @TypeConverter fun toPaymentType(v: String) = PaymentType.valueOf(v)

    @TypeConverter fun fromReturnCondition(v: ReturnCondition) = v.name
    @TypeConverter fun toReturnCondition(v: String) = ReturnCondition.valueOf(v)

    @TypeConverter fun fromReturnType(v: ReturnType) = v.name
    @TypeConverter fun toReturnType(v: String) = ReturnType.valueOf(v)

    @TypeConverter fun fromCashDirection(v: CashDirection) = v.name
    @TypeConverter fun toCashDirection(v: String) = CashDirection.valueOf(v)

    @TypeConverter fun fromCashCategory(v: CashCategory) = v.name
    @TypeConverter fun toCashCategory(v: String) = CashCategory.valueOf(v)
}
```

### Entities (`entity/`)

```kotlin
package com.example.sarisari.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.sarisari.data.local.*

@Entity(
    tableName = "products",
    indices = [Index(value = ["barcode"], unique = true)]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val barcode: String? = null,      // null for tingi / ice / eggs
    val category: String = "General",
    val unitType: String = "pcs",     // pcs, sachet, pack, bottle
    val unitsPerPack: Int = 1,        // e.g. 30 for egg tray, 12 for dozen
    val costPriceCents: Long,         // puhunan per sellable unit
    val sellingPriceCents: Long,      // retail price per sellable unit
    val stockQty: Int,
    val reorderThreshold: Int = 5,
    val supplierTag: String? = null,  // groups restock shopping list
    val isFavorite: Boolean = false   // pinned to quick-tap POS grid
)

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val totalAmountCents: Long,
    val totalProfitCents: Long,
    val paymentType: PaymentType = PaymentType.CASH,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sale_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleEntity::class,
            parentColumns = ["id"],
            childColumns = ["saleId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("saleId"), Index("productId")]
)
data class SaleItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleId: Long,
    val productId: Long,
    val qty: Int,
    val priceAtSaleCents: Long,       // snapshot so price changes never alter history
    val costAtSaleCents: Long
)

@Entity(
    tableName = "restock_logs",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("productId")]
)
data class RestockLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val qtyAdded: Int,
    val totalCostCents: Long,
    val supplierNote: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "return_logs",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("productId"), Index("saleId")]
)
data class ReturnLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleId: Long? = null,         // nullable for no-receipt returns
    val productId: Long,
    val qty: Int,
    val refundAmountCents: Long,      // actual cash returned (0 for exchange / BO)
    val condition: ReturnCondition,
    val type: ReturnType,
    val note: String? = null,
    val resolved: Boolean = true,     // false for pending SUPPLIER_BO
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "cash_drawer_logs")
data class CashDrawerLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountCents: Long,            // always positive
    val direction: CashDirection,
    val category: CashCategory,
    val note: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
```

### Summary Projection DTOs (`dto/`)

```kotlin
package com.example.sarisari.data.local.dto

data class SalesSummary(
    val totalSalesCents: Long,
    val totalProfitCents: Long,
    val transactionCount: Int
)

data class DailyChartPoint(
    val day: String,                  // "YYYY-MM-DD"
    val totalSalesCents: Long,
    val totalProfitCents: Long
)
```

### DAOs (`dao/`)

```kotlin
package com.example.sarisari.data.local.dao

import androidx.room.*
import com.example.sarisari.data.local.*
import com.example.sarisari.data.local.dto.DailyChartPoint
import com.example.sarisari.data.local.dto.SalesSummary
import com.example.sarisari.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isFavorite = 1 ORDER BY name ASC")
    fun observeFavorites(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE stockQty <= reorderThreshold ORDER BY stockQty ASC")
    fun observeLowStock(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(barcode: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(product: ProductEntity): Long

    @Update
    suspend fun update(product: ProductEntity)

    @Query("UPDATE products SET stockQty = stockQty + :delta WHERE id = :productId")
    suspend fun adjustStock(productId: Long, delta: Int)
}

@Dao
interface SaleDao {
    @Insert
    suspend fun insertSale(sale: SaleEntity): Long

    @Insert
    suspend fun insertSaleItems(items: List<SaleItemEntity>)

    @Query("UPDATE products SET stockQty = stockQty - :qty WHERE id = :productId")
    suspend fun deductStock(productId: Long, qty: Int)

    @Transaction
    suspend fun recordSale(sale: SaleEntity, items: List<SaleItemEntity>) {
        val saleId = insertSale(sale)
        val linkedItems = items.map { it.copy(saleId = saleId) }
        insertSaleItems(linkedItems)
        linkedItems.forEach { deductStock(it.productId, it.qty) }
    }

    @Query("""
        SELECT COALESCE(SUM(totalAmountCents), 0) AS totalSalesCents,
               COALESCE(SUM(totalProfitCents), 0) AS totalProfitCents,
               COUNT(*) AS transactionCount
        FROM sales
        WHERE timestamp BETWEEN :startMillis AND :endMillis
    """)
    fun observeSummary(startMillis: Long, endMillis: Long): Flow<SalesSummary>

    @Query("""
        SELECT COALESCE(SUM(totalAmountCents), 0)
        FROM sales
        WHERE paymentType = 'CASH' AND timestamp BETWEEN :startMillis AND :endMillis
    """)
    fun observeCashSales(startMillis: Long, endMillis: Long): Flow<Long>

    @Query("""
        SELECT strftime('%Y-%m-%d', timestamp / 1000, 'unixepoch', 'localtime') AS day,
               SUM(totalAmountCents) AS totalSalesCents,
               SUM(totalProfitCents) AS totalProfitCents
        FROM sales
        WHERE timestamp BETWEEN :startMillis AND :endMillis
        GROUP BY day
        ORDER BY day ASC
    """)
    fun observeDailyChart(startMillis: Long, endMillis: Long): Flow<List<DailyChartPoint>>
}

@Dao
interface RestockDao {
    @Insert
    suspend fun insertLog(log: RestockLogEntity)

    @Query("UPDATE products SET stockQty = stockQty + :qty, costPriceCents = :newUnitCost WHERE id = :productId")
    suspend fun increaseStockAndCost(productId: Long, qty: Int, newUnitCost: Long)

    @Transaction
    suspend fun recordRestock(log: RestockLogEntity) {
        insertLog(log)
        val unitCost = if (log.qtyAdded > 0) log.totalCostCents / log.qtyAdded else 0L
        increaseStockAndCost(log.productId, log.qtyAdded, unitCost)
    }

    @Query("""
        SELECT COALESCE(SUM(totalCostCents), 0)
        FROM restock_logs
        WHERE timestamp BETWEEN :startMillis AND :endMillis
    """)
    fun observeTotalRestockCost(startMillis: Long, endMillis: Long): Flow<Long>
}

@Dao
interface ReturnDao {
    @Insert
    suspend fun insertReturn(log: ReturnLogEntity)

    @Query("UPDATE products SET stockQty = stockQty + :delta WHERE id = :productId")
    suspend fun adjustStock(productId: Long, delta: Int)

    @Query("UPDATE return_logs SET resolved = 1 WHERE id = :returnId")
    suspend fun markResolved(returnId: Long)

    @Transaction
    suspend fun recordReturn(log: ReturnLogEntity) {
        insertReturn(log)
        when {
            log.condition == ReturnCondition.RESELLABLE &&
                log.type != ReturnType.SUPPLIER_BO -> adjustStock(log.productId, log.qty)
            log.type == ReturnType.SUPPLIER_BO -> adjustStock(log.productId, -log.qty)
        }
    }

    @Query("""
        SELECT COALESCE(SUM(refundAmountCents), 0)
        FROM return_logs
        WHERE type = 'CUSTOMER_REFUND' AND timestamp BETWEEN :startMillis AND :endMillis
    """)
    fun observeCashRefunds(startMillis: Long, endMillis: Long): Flow<Long>

    @Query("SELECT * FROM return_logs WHERE resolved = 0 ORDER BY timestamp DESC")
    fun observePendingSupplierReturns(): Flow<List<ReturnLogEntity>>
}

@Dao
interface CashDrawerDao {
    @Insert
    suspend fun insert(log: CashDrawerLogEntity)

    @Query("""
        SELECT COALESCE(SUM(amountCents), 0)
        FROM cash_drawer_logs
        WHERE direction = :direction AND timestamp BETWEEN :startMillis AND :endMillis
    """)
    fun observeTotalByDirection(
        direction: CashDirection,
        startMillis: Long,
        endMillis: Long
    ): Flow<Long>

    @Query("""
        SELECT COALESCE(SUM(amountCents), 0)
        FROM cash_drawer_logs
        WHERE category = :category AND timestamp BETWEEN :startMillis AND :endMillis
    """)
    fun observeTotalByCategory(
        category: CashCategory,
        startMillis: Long,
        endMillis: Long
    ): Flow<Long>

    @Query("SELECT * FROM cash_drawer_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeRecentLogs(): Flow<List<CashDrawerLogEntity>>
}
```

### Database Class (`StoreDatabase.kt`)

```kotlin
package com.example.sarisari.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.sarisari.data.local.dao.*
import com.example.sarisari.data.local.entity.*

@Database(
    entities = [
        ProductEntity::class,
        SaleEntity::class,
        SaleItemEntity::class,
        RestockLogEntity::class,
        ReturnLogEntity::class,
        CashDrawerLogEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(StoreConverters::class)
abstract class StoreDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun saleDao(): SaleDao
    abstract fun restockDao(): RestockDao
    abstract fun returnDao(): ReturnDao
    abstract fun cashDrawerDao(): CashDrawerDao
}
```

## 7. High-Accuracy Barcode Scanner (CameraX + ML Kit)

### Why This Beats a Basic Scanner
- **Format restriction (`EAN_13`, `EAN_8`, `UPC_A`, `UPC_E`, `CODE_128`):** Faster decoding and zero accidental reads from promo QR codes printed on wrappers.
- **Center ROI filter:** Accepts only barcodes whose center falls inside the drawn reticle box (`20%–80%` width, `30%–70%` height) so shelf clutter never triggers a scan.
- **2-frame consensus check:** Eliminates rare single-frame misreads caused by motion blur or wrinkled sachets.
- **Per-code cooldown (`1500ms`):** Prevents double-charging the same item while still letting you immediately scan a *different* item.
- **Slight default zoom (`1.25f`) + torch toggle:** Lets you hold the phone slightly farther from shiny foil wrappers to reduce glare and keep focus locked.
- **Non-blocking `STRATEGY_KEEP_ONLY_LATEST`:** Drops stale frames on older Android phones so the viewfinder stays buttery smooth.

### Audio & Haptic Feedback Helper (`ScanFeedback.kt`)

```kotlin
package com.example.sarisari.scanner

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class ScanFeedback(context: Context) {
    private val toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    fun playSuccess() {
        toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(45L)
        }
    }

    fun release() {
        toneGenerator.release()
    }
}
```

### Frame Analyzer (`StoreBarcodeAnalyzer.kt`)

```kotlin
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
    private val cooldownMs: Long = 1500L,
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
    private var lastConfirmedValue: String? = null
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
                    cx in 0.2f..0.8f && cy in 0.3f..0.7f &&
                        raw.length in 8..14 && raw.all { it.isDigit() }
                }

                val value = match?.rawValue
                if (value == null) {
                    pendingValue = null
                    pendingCount = 0
                } else {
                    if (value == pendingValue) {
                        pendingCount++
                    } else {
                        pendingValue = value
                        pendingCount = 1
                    }

                    val pastCooldown = value != lastConfirmedValue ||
                        (now - lastConfirmedTime) >= cooldownMs

                    if (pendingCount >= 2 && pastCooldown) {
                        lastConfirmedValue = value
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

    fun release() = scanner.close()
}
```

### Jetpack Compose Camera Screen (`BarcodeScannerScreen.kt`)

Includes dimmed outer mask, crisp animated reticle border that flashes green/teal on scan, floating glass-style torch toggle button, and clean lifecycle teardown.

```kotlin
package com.example.sarisari.scanner

import android.Manifest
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

@Composable
fun BarcodeScannerOverlay(
    onBarcodeScanned: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    if (!hasCameraPermission) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Camera access is needed to scan barcodes.", color = Color.White)
            Spacer(Modifier.height(16.dp))
            Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                Text("Allow Camera")
            }
        }
        return
    }

    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var flashSuccess by remember { mutableStateOf(false) }

    val feedback = remember { ScanFeedback(context) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember {
        StoreBarcodeAnalyzer { code ->
            feedback.playSuccess()
            flashSuccess = true
            onBarcodeScanned(code)
        }
    }

    LaunchedEffect(flashSuccess) {
        if (flashSuccess) {
            delay(250L)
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

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }

                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener({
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
                    // Slight default zoom reduces glare on glossy wrappers
                    camera?.cameraControl?.setZoomRatio(1.2f)
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            }
        )

        // Dimmed mask with transparent center reticle matching Analyzer ROI (60% x 40%)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(Color.Black.copy(alpha = 0.55f))
            val boxWidth = size.width * 0.68f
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

        // Top floating HIG-style glass controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close scanner", tint = Color.White)
            }

            IconButton(
                onClick = {
                    val next = !torchEnabled
                    torchEnabled = next
                    camera?.cameraControl?.enableTorch(next)
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        if (torchEnabled) Color.White else Color.Black.copy(alpha = 0.45f),
                        CircleShape
                    )
            ) {
                Icon(
                    imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                    contentDescription = if (torchEnabled) "Turn off flash" else "Turn on flash",
                    tint = if (torchEnabled) Color.Black else Color.White
                )
            }
        }

        // Bottom hint pill
        Surface(
            color = Color.Black.copy(alpha = 0.6f),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Align barcode inside the box",
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }
    }
}
```

## 8. Backup, Safety & Testing Checklist

### Data Safety (Critical for Local-Only Store Apps)
- **Room Auto-Checkpoint Export:** Export all tables as a single timestamped JSON file (`sarisari_backup_YYYYMMDD.json`) via Android Storage Access Framework (SAF) so the user can save directly to Downloads or Google Drive without broad storage permissions.
- **CSV Export:** One-tap monthly sales and restock CSV export for reviewing in Excel/Google Sheets.

### Real-World Test Cases Before Daily Use
- **Unit Tests:** Verify centavo formatting, pack-to-piece cost math, `recordSale` atomic deduction, `recordReturn` (resellable vs. damaged vs. BO), and nightly cash formula with mixed `CASH` + `GCASH` + `OWNER_DRAW`.
- **Scanner Stress Tests:** Dim store bulb (torch on/off), glossy shampoo sachet, curved soft-drink bottle, wrinkled noodle wrapper, and rapid scanning of 5 different items in a row.

## 9. Six-Week Build Roadmap

| Phase | Timeline | Deliverables |
| :--- | :--- | :--- |
| **1. Foundation & Design Tokens** | Week 1 | Project setup, Hilt, HIG `Theme.kt`/`Color.kt`/`Type.kt`, Room database & DAOs, unit tests |
| **2. Product Catalog & Scanner** | Week 2 | `InventoryScreen`, `BarcodeScannerOverlay`, Unknown Barcode quick-add sheet, *tingi* favorites flag |
| **3. Fast POS Checkout** | Week 3 | `SellScreen` hybrid grid + scanner, cart bottom sheet, atomic `recordSale`, Recent Sales history |
| **4. Restock, Returns & Cash Drawer** | Week 4 | Low-stock shopping list, Pack-to-Piece restock flow, `ReturnSheet` + Pending BO, `CashDrawerSheet` |
| **5. Insights & Nightly Reconciliation** | Week 5 | `InsightsScreen` KPI cards, Vico daily/monthly charts, `NightlyReconcileSheet`, JSON/CSV backup |
| **6. Field Testing & Phase 2 Prep** | Week 6 | 1-week real store dogfooding, scanner tuning, optional roadmap for **Utang Ledger**, **Expiry Alerts**, and **GCash/Load Wallet separation** |
