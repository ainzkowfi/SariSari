package com.example.sarisari.data.repository

import androidx.room.withTransaction
import com.example.sarisari.data.local.PaymentType
import com.example.sarisari.data.local.StoreDatabase
import com.example.sarisari.data.local.entity.DebtorEntity
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.RestockLogEntity
import com.example.sarisari.data.local.entity.SaleEntity
import com.example.sarisari.data.local.entity.SaleItemEntity
import com.example.sarisari.data.local.entity.UtangPaymentEntity
import java.util.Calendar

data class StarterSeedResult(
    val productsAdded: Int,
    val salesAdded: Int,
    val debtorsAdded: Int,
    val paymentsAdded: Int,
    val restocksAdded: Int
) {
    val hasAnyChanges: Boolean
        get() = productsAdded > 0 || salesAdded > 0 || debtorsAdded > 0 || paymentsAdded > 0 || restocksAdded > 0
}

internal data class SampleSaleLineSpec(
    val productName: String,
    val qty: Int
)

internal data class SampleSaleSpec(
    val daysAgo: Int,
    val hourOfDay: Int,
    val minute: Int,
    val todayMinutesAgo: Long = 0L,
    val paymentType: PaymentType,
    val debtorName: String? = null,
    val partialCashCents: Long? = null,
    val overpayCents: Long = 0L,
    val lines: List<SampleSaleLineSpec>
)

internal data class SamplePaymentSpec(
    val debtorName: String,
    val daysAgo: Int,
    val hourOfDay: Int,
    val minute: Int,
    val amountCents: Long,
    val note: String
)

internal data class SampleRestockSpec(
    val productName: String,
    val qtyAdded: Int,
    val totalCostCents: Long,
    val supplierNote: String,
    val daysAgo: Int,
    val hourOfDay: Int,
    val minute: Int
)

/**
 * Seeds a realistic, idempotent sari-sari store dataset covering Sell (Top Selling +
 * Quick-Tap Grid + Out-of-Stock), Stock (A–Z catalog + healthy/low/out-of-stock),
 * Utang (active, Kulang partial-pay, and settled debtors), Insights (Today, Month,
 * All-time heatmap tiers, Cash/GCash/Utang mix), and Restock logs.
 */
object StarterDataSeeder {

    internal fun buildStarterProducts(): List<ProductEntity> = listOf(
        // Original 10 staples (kept with identical names/barcodes to stay duplicate-free)
        ProductEntity(
            name = "Ice (Tub)",
            barcode = null,
            unitsPerPack = 1,
            costPriceCents = 150L,
            sellingPriceCents = 500L,
            stockQty = 20,
            reorderThreshold = 5,
            isFavorite = true
        ),
        ProductEntity(
            name = "Egg (Medium)",
            barcode = null,
            unitsPerPack = 30,
            costPriceCents = 750L,
            sellingPriceCents = 900L,
            stockQty = 18,
            reorderThreshold = 10,
            isFavorite = true
        ),
        ProductEntity(
            name = "Lucky Me! Pancit Canton Original",
            barcode = "4807770270017",
            unitsPerPack = 12,
            costPriceCents = 1350L,
            sellingPriceCents = 1800L,
            stockQty = 14,
            reorderThreshold = 6,
            isFavorite = true
        ),
        ProductEntity(
            name = "Kopiko Blanca Twin Pack",
            barcode = "4800016644801",
            unitsPerPack = 10,
            costPriceCents = 1300L,
            sellingPriceCents = 1700L,
            stockQty = 4,
            reorderThreshold = 5,
            isFavorite = false
        ),
        ProductEntity(
            name = "Great Taste White Twin",
            barcode = "4800016645112",
            unitsPerPack = 10,
            costPriceCents = 1250L,
            sellingPriceCents = 1600L,
            stockQty = 12,
            reorderThreshold = 5,
            isFavorite = false
        ),
        ProductEntity(
            name = "Coca-Cola Mismo 295ml",
            barcode = "4801981116003",
            unitsPerPack = 12,
            costPriceCents = 1600L,
            sellingPriceCents = 2200L,
            stockQty = 3,
            reorderThreshold = 6,
            isFavorite = true
        ),
        ProductEntity(
            name = "Silver Swan Soy Sauce 100ml",
            barcode = "4800010011104",
            unitsPerPack = 12,
            costPriceCents = 800L,
            sellingPriceCents = 1100L,
            stockQty = 9,
            reorderThreshold = 4,
            isFavorite = false
        ),
        ProductEntity(
            name = "Surf Powder Cherry Blossom",
            barcode = "4800888140111",
            unitsPerPack = 12,
            costPriceCents = 650L,
            sellingPriceCents = 900L,
            stockQty = 2,
            reorderThreshold = 6,
            isFavorite = false
        ),
        ProductEntity(
            name = "Safeguard Pure White 60g",
            barcode = "4902430861120",
            unitsPerPack = 12,
            costPriceCents = 2100L,
            sellingPriceCents = 2800L,
            stockQty = 7,
            reorderThreshold = 3,
            isFavorite = false
        ),
        ProductEntity(
            name = "Bear Brand Swak 33g",
            barcode = "4800361392242",
            unitsPerPack = 12,
            costPriceCents = 1100L,
            sellingPriceCents = 1400L,
            stockQty = 15,
            reorderThreshold = 5,
            isFavorite = false
        ),

        // Extended A–Z sari-sari catalog (healthy, low-stock, and out-of-stock states)
        ProductEntity(
            name = "Alaska Condensada 168ml",
            barcode = "4800194123015",
            unitsPerPack = 12,
            costPriceCents = 3400L,
            sellingPriceCents = 4200L,
            stockQty = 10,
            reorderThreshold = 4,
            isFavorite = false
        ),
        ProductEntity(
            name = "C2 Solo Apple 230ml",
            barcode = "4800016105104",
            unitsPerPack = 24,
            costPriceCents = 1100L,
            sellingPriceCents = 1500L,
            stockQty = 16,
            reorderThreshold = 6,
            isFavorite = true
        ),
        ProductEntity(
            name = "Datu Puti Vinegar 100ml",
            barcode = "4800010012200",
            unitsPerPack = 12,
            costPriceCents = 750L,
            sellingPriceCents = 1000L,
            stockQty = 11,
            reorderThreshold = 4,
            isFavorite = false
        ),
        ProductEntity(
            name = "Gardenia Classic Loaf (Half)",
            barcode = "4800111002218",
            unitsPerPack = 1,
            costPriceCents = 4100L,
            sellingPriceCents = 4800L,
            stockQty = 0,
            reorderThreshold = 3,
            isFavorite = false
        ),
        ProductEntity(
            name = "Halls Menthol (Tingi)",
            barcode = null,
            unitsPerPack = 100,
            costPriceCents = 100L,
            sellingPriceCents = 200L,
            stockQty = 60,
            reorderThreshold = 20,
            isFavorite = true
        ),
        ProductEntity(
            name = "Milo Energy Drink 24g",
            barcode = "4800361394116",
            unitsPerPack = 12,
            costPriceCents = 1050L,
            sellingPriceCents = 1400L,
            stockQty = 22,
            reorderThreshold = 6,
            isFavorite = true
        ),
        ProductEntity(
            name = "Nescafe Original Twin Pack",
            barcode = "4800361395021",
            unitsPerPack = 10,
            costPriceCents = 1300L,
            sellingPriceCents = 1700L,
            stockQty = 5,
            reorderThreshold = 5,
            isFavorite = false
        ),
        ProductEntity(
            name = "Oishi Prawn Crackers 60g",
            barcode = "4800194155108",
            unitsPerPack = 10,
            costPriceCents = 1200L,
            sellingPriceCents = 1600L,
            stockQty = 8,
            reorderThreshold = 4,
            isFavorite = false
        ),
        ProductEntity(
            name = "Piattos Cheese 40g",
            barcode = "4800016602122",
            unitsPerPack = 10,
            costPriceCents = 1500L,
            sellingPriceCents = 2000L,
            stockQty = 13,
            reorderThreshold = 4,
            isFavorite = false
        ),
        ProductEntity(
            name = "Rice Sinandomeng (1 kg)",
            barcode = null,
            unitsPerPack = 25,
            costPriceCents = 4800L,
            sellingPriceCents = 5600L,
            stockQty = 25,
            reorderThreshold = 8,
            isFavorite = true
        ),
        ProductEntity(
            name = "SkyFlakes Crackers",
            barcode = "4800092110214",
            unitsPerPack = 10,
            costPriceCents = 600L,
            sellingPriceCents = 800L,
            stockQty = 30,
            reorderThreshold = 8,
            isFavorite = true
        ),
        ProductEntity(
            name = "Tide Powder Original 44g",
            barcode = "4902430512107",
            unitsPerPack = 12,
            costPriceCents = 750L,
            sellingPriceCents = 1000L,
            stockQty = 0,
            reorderThreshold = 6,
            isFavorite = false
        ),
        ProductEntity(
            name = "White Sugar (1/4 kg)",
            barcode = null,
            unitsPerPack = 20,
            costPriceCents = 1750L,
            sellingPriceCents = 2200L,
            stockQty = 14,
            reorderThreshold = 5,
            isFavorite = true
        ),
        ProductEntity(
            name = "Yakult Cultured Milk 80ml",
            barcode = "4800016900012",
            unitsPerPack = 5,
            costPriceCents = 950L,
            sellingPriceCents = 1300L,
            stockQty = 4,
            reorderThreshold = 5,
            isFavorite = false
        ),

        // Explicit placeholder items (no-SKU, pre-pinned to Quick-Tap Grid for preview & easy replacement)
        ProductEntity(
            name = "Placeholder — Cold Drink",
            barcode = null,
            unitsPerPack = 12,
            costPriceCents = 1400L,
            sellingPriceCents = 2000L,
            stockQty = 15,
            reorderThreshold = 5,
            isFavorite = true
        ),
        ProductEntity(
            name = "Placeholder — Repacked Snack",
            barcode = null,
            unitsPerPack = 10,
            costPriceCents = 850L,
            sellingPriceCents = 1200L,
            stockQty = 18,
            reorderThreshold = 5,
            isFavorite = true
        ),
        ProductEntity(
            name = "Placeholder — Tingi Condiment",
            barcode = null,
            unitsPerPack = 24,
            costPriceCents = 300L,
            sellingPriceCents = 500L,
            stockQty = 24,
            reorderThreshold = 6,
            isFavorite = true
        ),
        ProductEntity(
            name = "Placeholder — Everyday Staple",
            barcode = null,
            unitsPerPack = 10,
            costPriceCents = 2600L,
            sellingPriceCents = 3500L,
            stockQty = 6,
            reorderThreshold = 5,
            isFavorite = true
        )
    )

    internal fun buildSampleDebtorNames(): List<String> = listOf(
        "Aling Rosa",
        "Mang Jun",
        "Ate Joy",
        "Kuya Ben",
        "Tita Linda"
    )

    /**
     * Ordered so Top 4 Selling items (all-time units sold) are unambiguously:
     * 1. Ice (Tub)  2. Lucky Me! Pancit Canton Original  3. SkyFlakes Crackers  4. Coca-Cola Mismo 295ml
     */
    internal fun buildSampleSaleSpecs(): List<SampleSaleSpec> = listOf(
        // --- Today (safe relative minutes ago so timestamps never land in the future) ---
        SampleSaleSpec(
            daysAgo = 0, hourOfDay = 0, minute = 0, todayMinutesAgo = 18L,
            paymentType = PaymentType.CASH, overpayCents = 4000L,
            lines = listOf(
                SampleSaleLineSpec("Ice (Tub)", 4),
                SampleSaleLineSpec("Coca-Cola Mismo 295ml", 2),
                SampleSaleLineSpec("SkyFlakes Crackers", 3)
            )
        ),
        SampleSaleSpec(
            daysAgo = 0, hourOfDay = 0, minute = 0, todayMinutesAgo = 55L,
            paymentType = PaymentType.GCASH,
            lines = listOf(
                SampleSaleLineSpec("Rice Sinandomeng (1 kg)", 2),
                SampleSaleLineSpec("Egg (Medium)", 6),
                SampleSaleLineSpec("Lucky Me! Pancit Canton Original", 3)
            )
        ),
        SampleSaleSpec(
            daysAgo = 0, hourOfDay = 0, minute = 0, todayMinutesAgo = 110L,
            paymentType = PaymentType.UTANG,
            debtorName = "Ate Joy",
            lines = listOf(
                SampleSaleLineSpec("Milo Energy Drink 24g", 3),
                SampleSaleLineSpec("SkyFlakes Crackers", 4),
                SampleSaleLineSpec("Placeholder — Repacked Snack", 2)
            )
        ),
        SampleSaleSpec(
            daysAgo = 0, hourOfDay = 0, minute = 0, todayMinutesAgo = 175L,
            paymentType = PaymentType.CASH, overpayCents = 1000L,
            lines = listOf(
                SampleSaleLineSpec("Kopiko Blanca Twin Pack", 2),
                SampleSaleLineSpec("Lucky Me! Pancit Canton Original", 2),
                SampleSaleLineSpec("Halls Menthol (Tingi)", 5)
            )
        ),

        // --- Past 28 days (varied totals for heatmap tiers 1–3 & rich Daily History) ---
        SampleSaleSpec(
            daysAgo = 1, hourOfDay = 9, minute = 20,
            paymentType = PaymentType.CASH, overpayCents = 500L,
            lines = listOf(
                SampleSaleLineSpec("Ice (Tub)", 6),
                SampleSaleLineSpec("Lucky Me! Pancit Canton Original", 5),
                SampleSaleLineSpec("Bear Brand Swak 33g", 3)
            )
        ),
        SampleSaleSpec(
            daysAgo = 1, hourOfDay = 15, minute = 45,
            paymentType = PaymentType.UTANG,
            debtorName = "Aling Rosa",
            partialCashCents = 5000L, // Kulang checkout paired payment
            lines = listOf(
                SampleSaleLineSpec("Rice Sinandomeng (1 kg)", 2),
                SampleSaleLineSpec("Silver Swan Soy Sauce 100ml", 2),
                SampleSaleLineSpec("Datu Puti Vinegar 100ml", 2),
                SampleSaleLineSpec("White Sugar (1/4 kg)", 1)
            )
        ),
        SampleSaleSpec(
            daysAgo = 2, hourOfDay = 11, minute = 10,
            paymentType = PaymentType.GCASH,
            lines = listOf(
                SampleSaleLineSpec("Alaska Condensada 168ml", 2),
                SampleSaleLineSpec("Coca-Cola Mismo 295ml", 4),
                SampleSaleLineSpec("Piattos Cheese 40g", 3)
            )
        ),
        SampleSaleSpec(
            daysAgo = 2, hourOfDay = 18, minute = 30,
            paymentType = PaymentType.CASH,
            lines = listOf(
                SampleSaleLineSpec("Ice (Tub)", 5),
                SampleSaleLineSpec("SkyFlakes Crackers", 5),
                SampleSaleLineSpec("Placeholder — Cold Drink", 2)
            )
        ),
        SampleSaleSpec(
            daysAgo = 3, hourOfDay = 10, minute = 5,
            paymentType = PaymentType.UTANG,
            debtorName = "Mang Jun",
            lines = listOf(
                SampleSaleLineSpec("Lucky Me! Pancit Canton Original", 4),
                SampleSaleLineSpec("Coca-Cola Mismo 295ml", 3),
                SampleSaleLineSpec("Egg (Medium)", 6)
            )
        ),
        SampleSaleSpec(
            daysAgo = 3, hourOfDay = 16, minute = 20,
            paymentType = PaymentType.CASH, overpayCents = 2000L,
            lines = listOf(
                SampleSaleLineSpec("Safeguard Pure White 60g", 2),
                SampleSaleLineSpec("Surf Powder Cherry Blossom", 4),
                SampleSaleLineSpec("Placeholder — Everyday Staple", 1)
            )
        ),
        SampleSaleSpec(
            daysAgo = 4, hourOfDay = 8, minute = 40,
            paymentType = PaymentType.CASH,
            lines = listOf(
                SampleSaleLineSpec("Great Taste White Twin", 4),
                SampleSaleLineSpec("Ice (Tub)", 3),
                SampleSaleLineSpec("SkyFlakes Crackers", 2)
            )
        ),
        SampleSaleSpec(
            daysAgo = 5, hourOfDay = 12, minute = 15,
            paymentType = PaymentType.GCASH,
            lines = listOf(
                SampleSaleLineSpec("Rice Sinandomeng (1 kg)", 4),
                SampleSaleLineSpec("Egg (Medium)", 12),
                SampleSaleLineSpec("White Sugar (1/4 kg)", 2),
                SampleSaleLineSpec("Ice (Tub)", 5),
                SampleSaleLineSpec("Coca-Cola Mismo 295ml", 5)
            )
        ),
        SampleSaleSpec(
            daysAgo = 5, hourOfDay = 19, minute = 5,
            paymentType = PaymentType.CASH,
            lines = listOf(
                SampleSaleLineSpec("C2 Solo Apple 230ml", 4),
                SampleSaleLineSpec("Oishi Prawn Crackers 60g", 3),
                SampleSaleLineSpec("Lucky Me! Pancit Canton Original", 4)
            )
        ),
        SampleSaleSpec(
            daysAgo = 6, hourOfDay = 14, minute = 0,
            paymentType = PaymentType.CASH, overpayCents = 1500L,
            lines = listOf(
                SampleSaleLineSpec("Ice (Tub)", 4),
                SampleSaleLineSpec("Placeholder — Tingi Condiment", 4),
                SampleSaleLineSpec("Yakult Cultured Milk 80ml", 2)
            )
        ),
        SampleSaleSpec(
            daysAgo = 7, hourOfDay = 10, minute = 50,
            paymentType = PaymentType.UTANG,
            debtorName = "Kuya Ben",
            lines = listOf(
                SampleSaleLineSpec("Rice Sinandomeng (1 kg)", 2),
                SampleSaleLineSpec("Milo Energy Drink 24g", 4),
                SampleSaleLineSpec("Lucky Me! Pancit Canton Original", 3)
            )
        ),
        SampleSaleSpec(
            daysAgo = 8, hourOfDay = 17, minute = 10,
            paymentType = PaymentType.CASH,
            lines = listOf(
                SampleSaleLineSpec("Nescafe Original Twin Pack", 4),
                SampleSaleLineSpec("Bear Brand Swak 33g", 4),
                SampleSaleLineSpec("SkyFlakes Crackers", 4)
            )
        ),
        SampleSaleSpec(
            daysAgo = 10, hourOfDay = 13, minute = 35,
            paymentType = PaymentType.GCASH,
            lines = listOf(
                SampleSaleLineSpec("Ice (Tub)", 8),
                SampleSaleLineSpec("Coca-Cola Mismo 295ml", 6),
                SampleSaleLineSpec("Piattos Cheese 40g", 5),
                SampleSaleLineSpec("C2 Solo Apple 230ml", 5)
            )
        ),
        SampleSaleSpec(
            daysAgo = 11, hourOfDay = 9, minute = 30,
            paymentType = PaymentType.UTANG,
            debtorName = "Tita Linda",
            lines = listOf(
                SampleSaleLineSpec("Rice Sinandomeng (1 kg)", 1),
                SampleSaleLineSpec("Alaska Condensada 168ml", 2),
                SampleSaleLineSpec("Egg (Medium)", 5)
            )
        ),
        SampleSaleSpec(
            daysAgo = 12, hourOfDay = 16, minute = 50,
            paymentType = PaymentType.CASH,
            lines = listOf(
                SampleSaleLineSpec("Lucky Me! Pancit Canton Original", 6),
                SampleSaleLineSpec("Ice (Tub)", 6),
                SampleSaleLineSpec("SkyFlakes Crackers", 5)
            )
        ),
        SampleSaleSpec(
            daysAgo = 14, hourOfDay = 11, minute = 25,
            paymentType = PaymentType.UTANG,
            debtorName = "Aling Rosa",
            lines = listOf(
                SampleSaleLineSpec("Surf Powder Cherry Blossom", 5),
                SampleSaleLineSpec("Safeguard Pure White 60g", 2),
                SampleSaleLineSpec("Tide Powder Original 44g", 4)
            )
        ),
        SampleSaleSpec(
            daysAgo = 15, hourOfDay = 18, minute = 15,
            paymentType = PaymentType.GCASH,
            lines = listOf(
                SampleSaleLineSpec("Ice (Tub)", 7),
                SampleSaleLineSpec("Coca-Cola Mismo 295ml", 5),
                SampleSaleLineSpec("Lucky Me! Pancit Canton Original", 5),
                SampleSaleLineSpec("SkyFlakes Crackers", 6)
            )
        ),
        SampleSaleSpec(
            daysAgo = 17, hourOfDay = 10, minute = 15,
            paymentType = PaymentType.CASH,
            lines = listOf(
                SampleSaleLineSpec("Gardenia Classic Loaf (Half)", 2),
                SampleSaleLineSpec("Milo Energy Drink 24g", 4),
                SampleSaleLineSpec("Kopiko Blanca Twin Pack", 3)
            )
        ),
        SampleSaleSpec(
            daysAgo = 19, hourOfDay = 15, minute = 40,
            paymentType = PaymentType.CASH,
            lines = listOf(
                SampleSaleLineSpec("Ice (Tub)", 6),
                SampleSaleLineSpec("SkyFlakes Crackers", 5),
                SampleSaleLineSpec("Placeholder — Repacked Snack", 3),
                SampleSaleLineSpec("Placeholder — Cold Drink", 2)
            )
        ),
        SampleSaleSpec(
            daysAgo = 21, hourOfDay = 12, minute = 5,
            paymentType = PaymentType.UTANG,
            debtorName = "Mang Jun",
            lines = listOf(
                SampleSaleLineSpec("Rice Sinandomeng (1 kg)", 2),
                SampleSaleLineSpec("Silver Swan Soy Sauce 100ml", 2),
                SampleSaleLineSpec("Lucky Me! Pancit Canton Original", 4)
            )
        ),
        SampleSaleSpec(
            daysAgo = 23, hourOfDay = 14, minute = 55,
            paymentType = PaymentType.GCASH,
            lines = listOf(
                SampleSaleLineSpec("Ice (Tub)", 8),
                SampleSaleLineSpec("Coca-Cola Mismo 295ml", 4),
                SampleSaleLineSpec("Oishi Prawn Crackers 60g", 4),
                SampleSaleLineSpec("C2 Solo Apple 230ml", 4)
            )
        ),
        SampleSaleSpec(
            daysAgo = 25, hourOfDay = 10, minute = 40,
            paymentType = PaymentType.CASH,
            lines = listOf(
                SampleSaleLineSpec("Bear Brand Swak 33g", 5),
                SampleSaleLineSpec("Yakult Cultured Milk 80ml", 3),
                SampleSaleLineSpec("Great Taste White Twin", 4)
            )
        ),
        SampleSaleSpec(
            daysAgo = 27, hourOfDay = 16, minute = 10,
            paymentType = PaymentType.CASH,
            lines = listOf(
                SampleSaleLineSpec("Ice (Tub)", 5),
                SampleSaleLineSpec("Lucky Me! Pancit Canton Original", 4),
                SampleSaleLineSpec("SkyFlakes Crackers", 4),
                SampleSaleLineSpec("Placeholder — Everyday Staple", 1)
            )
        )
    )

    internal fun buildSampleFollowUpPayments(): List<SamplePaymentSpec> = listOf(
        SamplePaymentSpec(
            debtorName = "Aling Rosa",
            daysAgo = 6, hourOfDay = 18, minute = 20,
            amountCents = 8000L,
            note = "Partial cash bayad"
        ),
        SamplePaymentSpec(
            debtorName = "Kuya Ben",
            daysAgo = 2, hourOfDay = 17, minute = 45,
            amountCents = 10000L,
            note = "Partial GCash bayad"
        ),
        // Exact total of Tita Linda's sale (56 + 84 + 45 = ₱185.00) so she shows as settled!
        SamplePaymentSpec(
            debtorName = "Tita Linda",
            daysAgo = 4, hourOfDay = 19, minute = 0,
            amountCents = 18500L,
            note = "Settled in full"
        )
    )

    internal fun buildSampleRestockSpecs(): List<SampleRestockSpec> = listOf(
        SampleRestockSpec(
            productName = "Rice Sinandomeng (1 kg)",
            qtyAdded = 25,
            totalCostCents = 120000L,
            supplierNote = "Public Market Rice Dealer",
            daysAgo = 2, hourOfDay = 7, minute = 30
        ),
        SampleRestockSpec(
            productName = "Coca-Cola Mismo 295ml",
            qtyAdded = 24,
            totalCostCents = 38400L,
            supplierNote = "Beverage Distributor",
            daysAgo = 4, hourOfDay = 8, minute = 15
        ),
        SampleRestockSpec(
            productName = "Lucky Me! Pancit Canton Original",
            qtyAdded = 36,
            totalCostCents = 48600L,
            supplierNote = "Puregold Delivery",
            daysAgo = 6, hourOfDay = 9, minute = 0
        ),
        SampleRestockSpec(
            productName = "Egg (Medium)",
            qtyAdded = 30,
            totalCostCents = 22500L,
            supplierNote = "Poultry Supplier (1 tray)",
            daysAgo = 9, hourOfDay = 7, minute = 45
        ),
        SampleRestockSpec(
            productName = "SkyFlakes Crackers",
            qtyAdded = 40,
            totalCostCents = 24000L,
            supplierNote = "Divisoria Wholesale",
            daysAgo = 13, hourOfDay = 10, minute = 20
        ),
        SampleRestockSpec(
            productName = "Milo Energy Drink 24g",
            qtyAdded = 24,
            totalCostCents = 25200L,
            supplierNote = "Puregold Delivery",
            daysAgo = 16, hourOfDay = 9, minute = 10
        ),
        SampleRestockSpec(
            productName = "C2 Solo Apple 230ml",
            qtyAdded = 24,
            totalCostCents = 26400L,
            supplierNote = "Beverage Distributor",
            daysAgo = 20, hourOfDay = 8, minute = 30
        ),
        SampleRestockSpec(
            productName = "White Sugar (1/4 kg)",
            qtyAdded = 20,
            totalCostCents = 35000L,
            supplierNote = "SM Hypermarket",
            daysAgo = 24, hourOfDay = 11, minute = 0
        )
    )

    suspend fun seed(db: StoreDatabase, nowMillis: Long = System.currentTimeMillis()): StarterSeedResult {
        val productDao = db.productDao()
        val debtorDao = db.debtorDao()
        val saleDao = db.saleDao()
        val restockDao = db.restockDao()

        return db.withTransaction {
            val existingProducts = productDao.getAllSnapshot()
            val existingBarcodes = existingProducts.mapNotNull { it.barcode?.trim()?.takeIf(String::isNotEmpty) }.toSet()
            val existingNoSkuNames = existingProducts
                .filter { it.barcode.isNullOrBlank() }
                .map { it.name.trim().lowercase() }
                .toSet()

            val missingProducts = buildStarterProducts().filter { candidate ->
                val barcode = candidate.barcode?.trim()?.takeIf(String::isNotEmpty)
                if (barcode != null) {
                    barcode !in existingBarcodes
                } else {
                    candidate.name.trim().lowercase() !in existingNoSkuNames
                }
            }
            if (missingProducts.isNotEmpty()) {
                productDao.insertAllIgnore(missingProducts)
            }

            val allProducts = productDao.getAllSnapshot()
            val productByName = allProducts.associateBy { it.name.trim().lowercase() }

            var debtorsAdded = 0
            var salesAdded = 0
            var paymentsAdded = 0
            var restocksAdded = 0

            val existingSales = saleDao.getAllSalesSnapshot()
            val existingDebtors = debtorDao.getAllSnapshot()
            if (existingSales.isEmpty() && existingDebtors.isEmpty()) {
                val debtorMap = mutableMapOf<String, DebtorEntity>()
                val debtorLatestTimestamp = mutableMapOf<String, Long>()

                buildSampleDebtorNames().forEach { name ->
                    val normalized = name.trim().lowercase()
                    val created = resolveTimestamp(nowMillis, daysAgo = 25, hourOfDay = 9, minute = 0)
                    val id = debtorDao.insert(
                        DebtorEntity(
                            name = name,
                            normalizedName = normalized,
                            createdAt = created,
                            updatedAt = created
                        )
                    )
                    debtorMap[normalized] = DebtorEntity(
                        id = id,
                        name = name,
                        normalizedName = normalized,
                        createdAt = created,
                        updatedAt = created
                    )
                    debtorLatestTimestamp[normalized] = created
                    debtorsAdded++
                }

                buildSampleSaleSpecs().forEach { spec ->
                    val resolvedLines = spec.lines.mapNotNull { line ->
                        val product = productByName[line.productName.trim().lowercase()] ?: return@mapNotNull null
                        product to line.qty
                    }
                    if (resolvedLines.isEmpty()) return@forEach

                    val totalAmount = resolvedLines.sumOf { (p, qty) -> p.sellingPriceCents * qty }
                    val totalProfit = resolvedLines.sumOf { (p, qty) -> (p.sellingPriceCents - p.costPriceCents) * qty }
                    val timestamp = if (spec.daysAgo == 0) {
                        resolveTodayTimestamp(nowMillis, spec.todayMinutesAgo)
                    } else {
                        resolveTimestamp(nowMillis, spec.daysAgo, spec.hourOfDay, spec.minute)
                    }

                    val debtor = spec.debtorName?.let { debtorMap[it.trim().lowercase()] }
                    val partialCash = spec.partialCashCents?.coerceIn(0L, totalAmount)
                    val tendered = when (spec.paymentType) {
                        PaymentType.UTANG -> partialCash?.takeIf { it > 0L }
                        PaymentType.CASH -> totalAmount + spec.overpayCents.coerceAtLeast(0L)
                        PaymentType.GCASH -> totalAmount
                    }
                    val change = when (spec.paymentType) {
                        PaymentType.UTANG -> 0L
                        PaymentType.CASH -> spec.overpayCents.coerceAtLeast(0L)
                        PaymentType.GCASH -> 0L
                    }

                    val saleId = saleDao.insertSale(
                        SaleEntity(
                            totalAmountCents = totalAmount,
                            totalProfitCents = totalProfit,
                            paymentType = spec.paymentType,
                            debtorId = debtor?.id,
                            debtorName = debtor?.name,
                            amountTenderedCents = tendered,
                            changeCents = change,
                            timestamp = timestamp
                        )
                    )
                    val items = resolvedLines.map { (product, qty) ->
                        SaleItemEntity(
                            saleId = saleId,
                            productId = product.id,
                            productNameSnapshot = product.name,
                            qty = qty,
                            priceAtSaleCents = product.sellingPriceCents,
                            costAtSaleCents = product.costPriceCents
                        )
                    }
                    saleDao.insertSaleItems(items)
                    salesAdded++

                    if (debtor != null) {
                        val norm = debtor.normalizedName
                        debtorLatestTimestamp[norm] = maxOf(debtorLatestTimestamp[norm] ?: 0L, timestamp)
                        if (spec.paymentType == PaymentType.UTANG && partialCash != null && partialCash > 0L) {
                            debtorDao.insertPayment(
                                UtangPaymentEntity(
                                    debtorId = debtor.id,
                                    amountCents = partialCash,
                                    note = "Cash paid at checkout (Ticket #$saleId)",
                                    timestamp = timestamp
                                )
                            )
                            paymentsAdded++
                        }
                    }
                }

                buildSampleFollowUpPayments().forEach { payment ->
                    val debtor = debtorMap[payment.debtorName.trim().lowercase()] ?: return@forEach
                    val timestamp = resolveTimestamp(nowMillis, payment.daysAgo, payment.hourOfDay, payment.minute)
                    debtorDao.insertPayment(
                        UtangPaymentEntity(
                            debtorId = debtor.id,
                            amountCents = payment.amountCents,
                            note = payment.note,
                            timestamp = timestamp
                        )
                    )
                    val norm = debtor.normalizedName
                    debtorLatestTimestamp[norm] = maxOf(debtorLatestTimestamp[norm] ?: 0L, timestamp)
                    paymentsAdded++
                }

                debtorLatestTimestamp.forEach { (norm, latestTs) ->
                    val debtor = debtorMap[norm] ?: return@forEach
                    debtorDao.touchUpdatedAt(debtor.id, latestTs)
                }
            }

            if (restockDao.getAllSnapshot().isEmpty()) {
                val logs = buildSampleRestockSpecs().mapNotNull { spec ->
                    val product = productByName[spec.productName.trim().lowercase()] ?: return@mapNotNull null
                    RestockLogEntity(
                        productId = product.id,
                        qtyAdded = spec.qtyAdded,
                        totalCostCents = spec.totalCostCents,
                        supplierNote = spec.supplierNote,
                        timestamp = resolveTimestamp(nowMillis, spec.daysAgo, spec.hourOfDay, spec.minute)
                    )
                }
                if (logs.isNotEmpty()) {
                    restockDao.insertAll(logs)
                    restocksAdded = logs.size
                }
            }

            StarterSeedResult(
                productsAdded = missingProducts.size,
                salesAdded = salesAdded,
                debtorsAdded = debtorsAdded,
                paymentsAdded = paymentsAdded,
                restocksAdded = restocksAdded
            )
        }
    }

    internal fun resolveTodayTimestamp(nowMillis: Long, minutesAgo: Long): Long {
        val startOfDay = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val elapsedTodayMs = (nowMillis - startOfDay).coerceAtLeast(1_000L)
        val requestedOffsetMs = (minutesAgo * 60_000L).coerceAtLeast(1_000L)
        return nowMillis - minOf(requestedOffsetMs, elapsedTodayMs - 1_000L).coerceAtLeast(0L)
    }

    internal fun resolveTimestamp(nowMillis: Long, daysAgo: Int, hourOfDay: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -daysAgo)
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis.coerceAtMost(nowMillis)
    }
}
