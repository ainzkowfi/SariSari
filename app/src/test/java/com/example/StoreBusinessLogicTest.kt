package com.example

import com.example.sarisari.data.local.PaymentType
import com.example.sarisari.data.local.dto.parsePesoToCents
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.DebtorEntity
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.SaleEntity
import com.example.sarisari.data.local.entity.SaleItemEntity
import com.example.sarisari.data.local.entity.StockingListEntity
import com.example.sarisari.data.local.entity.StockingListItemEntity
import com.example.sarisari.data.local.entity.UtangPaymentEntity
import com.example.sarisari.data.local.shouldShowInitialOnboarding
import com.example.sarisari.data.repository.StarterDataSeeder
import com.example.sarisari.ui.restock.computeStockingSubtotals
import com.example.sarisari.ui.restock.filterSuggestedRestockProducts
import com.example.sarisari.ui.restock.formatFullStockingTimestamp
import com.example.sarisari.ui.restock.fuzzyMatchProducts
import com.example.sarisari.ui.restock.groupStockingHistory
import com.example.sarisari.ui.restock.levenshteinDistance
import com.example.sarisari.ui.DailyItemSalesSummary
import com.example.sarisari.ui.DailySalesGroup
import com.example.sarisari.ui.DebtorLedgerSummary
import com.example.sarisari.ui.PeriodFinancials
import com.example.sarisari.ui.UtangEntryRecord
import com.example.sarisari.ui.buildDailyReceiptNumbers
import com.example.sarisari.ui.buildDailySalesGroups
import com.example.sarisari.ui.buildDebtorLedgerSummary
import com.example.sarisari.ui.components.buildReceiptShareFileName
import com.example.sarisari.ui.insights.HottestPeriod
import com.example.sarisari.ui.insights.buildLast7DaysSeries
import com.example.sarisari.ui.insights.buildTopHottestProducts
import com.example.sarisari.ui.insights.computeMonthHeatmapSummary
import com.example.sarisari.ui.sell.filterQuickTapProducts
import com.example.sarisari.ui.sell.resolveTopSellingProducts
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreBusinessLogicTest {

    @Test
    fun pesoFormatting_usesExactCentavos() {
        assertEquals("₱0.00", 0L.toPesoString())
        assertEquals("₱12.50", 1250L.toPesoString())
        assertEquals("₱1,250.75", 125075L.toPesoString())
        assertEquals("-₱50.00", (-5000L).toPesoString())
        assertEquals("+₱20.25", 2025L.toPesoString(includeSign = true))
    }

    @Test
    fun parsePesoToCents_handlesValidAndInvalidInputs() {
        assertEquals(1250L, parsePesoToCents("12.50"))
        assertEquals(150000L, parsePesoToCents("₱1,500"))
        assertEquals(999L, parsePesoToCents("9.99"))
        assertNull(parsePesoToCents(""))
        assertNull(parsePesoToCents("abc"))
        assertNull(parsePesoToCents("-5"))
    }

    @Test
    fun periodFinancials_computesSalesAndNetAfterRestock() {
        val financials = PeriodFinancials(
            cashSalesCents = 135050L,      // ₱1,350.50
            gcashSalesCents = 40000L,      // ₱400.00
            utangSalesCents = 15000L,      // ₱150.00
            restockCostCents = 80000L      // -₱800.00
        )
        // Total sales = 1350.50 + 400.00 + 150.00 = 1900.50
        assertEquals(190050L, financials.totalSalesCents)
        // Net after restock = 1900.50 - 800.00 = 1100.50
        assertEquals(110050L, financials.netAfterRestockCents)
    }

    @Test
    fun debtorLedgerSummary_tracksAppendedEntriesAndPartialPayments() {
        val debtor = DebtorEntity(
            id = 1L,
            name = "Ate Anna",
            normalizedName = "ate anna",
            createdAt = 1000L,
            updatedAt = 3000L
        )
        val firstSale = SaleEntity(
            id = 10L,
            totalAmountCents = 4500L,
            totalProfitCents = 900L,
            paymentType = PaymentType.UTANG,
            debtorId = 1L,
            debtorName = "Ate Anna",
            timestamp = 1000L
        )
        val secondSale = SaleEntity(
            id = 11L,
            totalAmountCents = 7500L,
            totalProfitCents = 1500L,
            paymentType = PaymentType.UTANG,
            debtorId = 1L,
            debtorName = "Ate Anna",
            timestamp = 2000L
        )
        val entries = listOf(
            UtangEntryRecord(
                sale = firstSale,
                items = listOf(
                    SaleItemEntity(
                        id = 1L,
                        saleId = 10L,
                        productId = 1L,
                        productNameSnapshot = "Lucky Me Pancit Canton",
                        qty = 3,
                        priceAtSaleCents = 1500L,
                        costAtSaleCents = 1200L
                    )
                )
            ),
            UtangEntryRecord(
                sale = secondSale,
                items = listOf(
                    SaleItemEntity(
                        id = 2L,
                        saleId = 11L,
                        productId = 2L,
                        productNameSnapshot = "Coke Mismo",
                        qty = 5,
                        priceAtSaleCents = 1500L,
                        costAtSaleCents = 1200L
                    )
                )
            )
        )
        val payment = UtangPaymentEntity(
            id = 1L,
            debtorId = 1L,
            amountCents = 5000L,
            note = "Partial bayad",
            timestamp = 3000L
        )

        val summary = DebtorLedgerSummary(
            debtor = debtor,
            totalUtangCents = entries.sumOf { it.sale.totalAmountCents },
            totalPaidCents = payment.amountCents,
            entries = entries,
            payments = listOf(payment),
            lastActivityMillis = 3000L
        )

        assertEquals(2, summary.entries.size)
        assertEquals(12000L, summary.totalUtangCents)
        assertEquals(7000L, summary.balanceCents)
        assertFalse(summary.isPaidOff)
    }

    @Test
    fun debtorLedgerSummary_marksPaidOffAndClampsOverpaymentToZero() {
        val debtor = DebtorEntity(
            id = 2L,
            name = "Kuya Ben",
            normalizedName = "kuya ben",
            createdAt = 1000L,
            updatedAt = 2000L
        )

        val paidExactly = DebtorLedgerSummary(
            debtor = debtor,
            totalUtangCents = 10000L,
            totalPaidCents = 10000L,
            entries = emptyList(),
            payments = emptyList(),
            lastActivityMillis = 2000L
        )
        assertEquals(0L, paidExactly.balanceCents)
        assertTrue(paidExactly.isPaidOff)

        val overpaid = DebtorLedgerSummary(
            debtor = debtor,
            totalUtangCents = 10000L,
            totalPaidCents = 12500L,
            entries = emptyList(),
            payments = emptyList(),
            lastActivityMillis = 2000L
        )
        assertEquals(0L, overpaid.balanceCents)
        assertTrue(overpaid.isPaidOff)
    }

    @Test
    fun buildDailySalesGroups_aggregatesItemsPerDayAndPreservesTicketChange() {
        val todayNoon = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val yesterdayNoon = todayNoon - 86_400_000L

        val products = listOf(
            ProductEntity(
                id = 1L,
                name = "Pancit Canton",
                costPriceCents = 1200L,
                sellingPriceCents = 1500L,
                stockQty = 10
            ),
            ProductEntity(
                id = 2L,
                name = "Coke Mismo",
                costPriceCents = 1600L,
                sellingPriceCents = 2200L,
                stockQty = 10
            )
        )

        val sales = listOf(
            SaleEntity(
                id = 1L,
                totalAmountCents = 5200L,
                totalProfitCents = 1200L,
                paymentType = PaymentType.CASH,
                amountTenderedCents = 10000L,
                changeCents = 4800L,
                timestamp = todayNoon
            ),
            SaleEntity(
                id = 2L,
                totalAmountCents = 3000L,
                totalProfitCents = 600L,
                paymentType = PaymentType.CASH,
                amountTenderedCents = 5000L,
                changeCents = 2000L,
                timestamp = todayNoon + 60_000L
            ),
            SaleEntity(
                id = 3L,
                totalAmountCents = 2200L,
                totalProfitCents = 600L,
                paymentType = PaymentType.GCASH,
                amountTenderedCents = 2200L,
                changeCents = 0L,
                timestamp = yesterdayNoon
            )
        )

        val items = listOf(
            SaleItemEntity(id = 1L, saleId = 1L, productId = 1L, productNameSnapshot = "Pancit Canton", qty = 2, priceAtSaleCents = 1500L, costAtSaleCents = 1200L),
            SaleItemEntity(id = 2L, saleId = 1L, productId = 2L, productNameSnapshot = "Coke Mismo", qty = 1, priceAtSaleCents = 2200L, costAtSaleCents = 1600L),
            SaleItemEntity(id = 3L, saleId = 2L, productId = 1L, productNameSnapshot = "Pancit Canton", qty = 2, priceAtSaleCents = 1500L, costAtSaleCents = 1200L),
            SaleItemEntity(id = 4L, saleId = 3L, productId = 2L, productNameSnapshot = "Coke Mismo", qty = 1, priceAtSaleCents = 2200L, costAtSaleCents = 1600L)
        )

        val groups = buildDailySalesGroups(sales, items, products, nowMillis = todayNoon)
        assertEquals(2, groups.size)

        val today = groups[0]
        assertTrue(today.displayLabel.startsWith("Today"))
        assertEquals(8200L, today.totalSalesCents)
        assertEquals(2, today.transactionCount)
        assertEquals(4, today.itemsSold.first { it.productName == "Pancit Canton" }.totalQty)
        assertEquals(6000L, today.itemsSold.first { it.productName == "Pancit Canton" }.totalRevenueCents)
        assertEquals(1, today.itemsSold.first { it.productName == "Coke Mismo" }.totalQty)
        assertEquals(4800L, today.tickets.first { it.sale.id == 1L }.sale.changeCents)

        val yesterday = groups[1]
        assertTrue(yesterday.displayLabel.startsWith("Yesterday"))
        assertEquals(2200L, yesterday.totalSalesCents)
    }

    @Test
    fun buildDebtorLedgerSummary_mergesKulangCheckoutCashIntoSingleEntry() {
        val debtor = DebtorEntity(
            id = 5L,
            name = "Ate Liza",
            normalizedName = "ate liza",
            createdAt = 1000L,
            updatedAt = 2000L
        )
        val eggSale = SaleEntity(
            id = 20L,
            totalAmountCents = 4500L,
            totalProfitCents = 1000L,
            paymentType = PaymentType.UTANG,
            debtorId = 5L,
            debtorName = "Ate Liza",
            amountTenderedCents = 4000L,
            timestamp = 1000L
        )
        val eggItem = SaleItemEntity(
            id = 10L,
            saleId = 20L,
            productId = 99L,
            productNameSnapshot = "Egg Medium",
            qty = 5,
            priceAtSaleCents = 900L,
            costAtSaleCents = 700L
        )
        val checkoutCash = UtangPaymentEntity(
            id = 100L,
            debtorId = 5L,
            amountCents = 4000L,
            note = "Cash paid at checkout (Ticket #20)",
            timestamp = 1000L
        )

        val beforeFollowUp = buildDebtorLedgerSummary(
            debtor = debtor,
            rawSales = listOf(eggSale),
            rawPayments = listOf(checkoutCash),
            itemsBySale = mapOf(20L to listOf(eggItem))
        )

        assertEquals(1, beforeFollowUp.entries.size)
        assertTrue(beforeFollowUp.payments.isEmpty())
        assertTrue(beforeFollowUp.entries.single().isKulang)
        assertEquals(4000L, beforeFollowUp.entries.single().cashPaidAtCheckoutCents)
        assertEquals(500L, beforeFollowUp.entries.single().netDebtCents)
        assertEquals(500L, beforeFollowUp.totalUtangCents)
        assertEquals(0L, beforeFollowUp.totalPaidCents)
        assertEquals(500L, beforeFollowUp.balanceCents)
        assertFalse(beforeFollowUp.isPaidOff)

        val followUpBayad = UtangPaymentEntity(
            id = 101L,
            debtorId = 5L,
            amountCents = 500L,
            note = null,
            timestamp = 2000L
        )
        val afterFollowUp = buildDebtorLedgerSummary(
            debtor = debtor,
            rawSales = listOf(eggSale),
            rawPayments = listOf(checkoutCash, followUpBayad),
            itemsBySale = mapOf(20L to listOf(eggItem))
        )

        assertEquals(1, afterFollowUp.entries.size)
        assertEquals(1, afterFollowUp.payments.size)
        assertEquals(500L, afterFollowUp.totalUtangCents)
        assertEquals(500L, afterFollowUp.totalPaidCents)
        assertEquals(0L, afterFollowUp.balanceCents)
        assertTrue(afterFollowUp.isPaidOff)
    }

    @Test
    fun buildDebtorLedgerSummary_mergesLegacyNotesAndKeepsUnmatchedPayments() {
        val debtor = DebtorEntity(
            id = 6L,
            name = "Kuya Marco",
            normalizedName = "kuya marco",
            createdAt = 1000L,
            updatedAt = 5000L
        )
        val legacyTicketSale = SaleEntity(
            id = 21L,
            totalAmountCents = 3000L,
            totalProfitCents = 600L,
            paymentType = PaymentType.UTANG,
            debtorId = 6L,
            debtorName = "Kuya Marco",
            amountTenderedCents = 2000L,
            timestamp = 1000L
        )
        val legacyNoTicketIdSale = SaleEntity(
            id = 22L,
            totalAmountCents = 5000L,
            totalProfitCents = 1000L,
            paymentType = PaymentType.UTANG,
            debtorId = 6L,
            debtorName = "Kuya Marco",
            amountTenderedCents = 3000L,
            timestamp = 2000L
        )
        val legacyTicketPayment = UtangPaymentEntity(
            id = 201L,
            debtorId = 6L,
            amountCents = 2000L,
            note = "Partial cash paid at checkout (Ticket #21)",
            timestamp = 1000L
        )
        val legacyFallbackPayment = UtangPaymentEntity(
            id = 202L,
            debtorId = 6L,
            amountCents = 3000L,
            note = "Partial cash paid at checkout",
            timestamp = 2000L
        )
        val unmatchedPayment = UtangPaymentEntity(
            id = 203L,
            debtorId = 6L,
            amountCents = 1000L,
            note = "Cash paid at checkout (Ticket #999)",
            timestamp = 3000L
        )

        val summary = buildDebtorLedgerSummary(
            debtor = debtor,
            rawSales = listOf(legacyTicketSale, legacyNoTicketIdSale),
            rawPayments = listOf(legacyTicketPayment, legacyFallbackPayment, unmatchedPayment),
            itemsBySale = emptyMap()
        )

        assertEquals(2, summary.entries.size)
        val entry21 = summary.entries.first { it.sale.id == 21L }
        val entry22 = summary.entries.first { it.sale.id == 22L }
        assertEquals(1000L, entry21.netDebtCents)
        assertEquals(2000L, entry22.netDebtCents)
        assertEquals(3000L, summary.totalUtangCents)
        assertEquals(1, summary.payments.size)
        assertEquals(203L, summary.payments.single().id)
        assertEquals(1000L, summary.totalPaidCents)
        assertEquals(2000L, summary.balanceCents)
    }

    @Test
    fun buildLast7DaysSeries_fillsMissingDaysAndEndsToday() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 30, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayMillis = cal.timeInMillis
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        val todayKey = keyFmt.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -3)
        val threeDaysAgoKey = keyFmt.format(cal.time)

        val salesByDay = mapOf(
            threeDaysAgoKey to DailySalesGroup(
                dayKey = threeDaysAgoKey,
                displayLabel = "3 days ago",
                totalSalesCents = 42000L,
                transactionCount = 3,
                itemsSold = emptyList(),
                tickets = emptyList()
            ),
            todayKey to DailySalesGroup(
                dayKey = todayKey,
                displayLabel = "Today",
                totalSalesCents = 85000L,
                transactionCount = 5,
                itemsSold = emptyList(),
                tickets = emptyList()
            )
        )

        val series = buildLast7DaysSeries(salesByDay, nowMillis = todayMillis)
        assertEquals(7, series.size)
        assertEquals("2026-12-24", series.first().dayKey)
        assertEquals("2026-12-30", series.last().dayKey)
        assertEquals(0L, series[0].salesCents)
        assertEquals(42000L, series[3].salesCents)
        assertEquals(0L, series[4].salesCents)
        assertEquals(85000L, series.last().salesCents)
    }

    @Test
    fun computeMonthHeatmapSummary_calculatesMonthTotalsActiveDaysAndPeak() {
        val salesByDay = mapOf(
            "2026-11-30" to DailySalesGroup("2026-11-30", "Nov 30", 90000L, 4, emptyList(), emptyList()),
            "2026-12-05" to DailySalesGroup("2026-12-05", "Dec 5", 25000L, 2, emptyList(), emptyList()),
            "2026-12-12" to DailySalesGroup("2026-12-12", "Dec 12", 0L, 0, emptyList(), emptyList()),
            "2026-12-20" to DailySalesGroup("2026-12-20", "Dec 20", 65000L, 5, emptyList(), emptyList())
        )

        val decSummary = computeMonthHeatmapSummary(2026, Calendar.DECEMBER, salesByDay)
        assertEquals(90000L, decSummary.totalSalesCents)
        assertEquals(2, decSummary.activeDays)
        assertEquals(65000L, decSummary.maxDaySalesCents)

        val janSummary = computeMonthHeatmapSummary(2026, Calendar.JANUARY, salesByDay)
        assertEquals(0L, janSummary.totalSalesCents)
        assertEquals(0, janSummary.activeDays)
        assertEquals(0L, janSummary.maxDaySalesCents)
    }

    @Test
    fun buildTopHottestProducts_aggregatesFiltersAndBreaksTiesByRevenue() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 30, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowMillis = cal.timeInMillis

        val groups = listOf(
            DailySalesGroup(
                dayKey = "2026-12-30",
                displayLabel = "Today",
                totalSalesCents = 10000L,
                transactionCount = 2,
                itemsSold = listOf(
                    DailyItemSalesSummary(1L, "Egg Medium", 10, 9000L),
                    DailyItemSalesSummary(2L, "Coke Mismo", 5, 11000L),
                    DailyItemSalesSummary(3L, "Pancit Canton", 5, 7500L)
                ),
                tickets = emptyList()
            ),
            DailySalesGroup(
                dayKey = "2026-12-15",
                displayLabel = "Dec 15",
                totalSalesCents = 20000L,
                transactionCount = 3,
                itemsSold = listOf(
                    DailyItemSalesSummary(3L, "Pancit Canton", 20, 30000L),
                    DailyItemSalesSummary(4L, "Kopiko Blanca", 12, 18000L),
                    DailyItemSalesSummary(5L, "Soy Sauce", 8, 12000L),
                    DailyItemSalesSummary(6L, "Vinegar", 6, 9000L),
                    DailyItemSalesSummary(7L, "Candy", 2, 400L)
                ),
                tickets = emptyList()
            ),
            DailySalesGroup(
                dayKey = "2026-11-28",
                displayLabel = "Nov 28",
                totalSalesCents = 50000L,
                transactionCount = 4,
                itemsSold = listOf(
                    DailyItemSalesSummary(7L, "Candy", 40, 8000L)
                ),
                tickets = emptyList()
            )
        )

        val todayTop = buildTopHottestProducts(groups, HottestPeriod.TODAY, limit = 5, nowMillis = nowMillis)
        assertEquals(3, todayTop.size)
        assertEquals("Egg Medium", todayTop[0].productName)
        assertEquals(1.0f, todayTop[0].ratioToTop)
        // Tie at 5 pcs broken by higher revenue: Coke Mismo (11000) before Pancit Canton (7500)
        assertEquals("Coke Mismo", todayTop[1].productName)
        assertEquals("Pancit Canton", todayTop[2].productName)

        val monthTop = buildTopHottestProducts(groups, HottestPeriod.MONTH, limit = 5, nowMillis = nowMillis)
        assertEquals(5, monthTop.size)
        assertEquals("Pancit Canton", monthTop[0].productName)
        assertEquals(25, monthTop[0].totalQty)
        assertEquals("Kopiko Blanca", monthTop[1].productName)
        assertEquals("Egg Medium", monthTop[2].productName)

        val allTop = buildTopHottestProducts(groups, HottestPeriod.ALL, limit = 5, nowMillis = nowMillis)
        assertEquals(5, allTop.size)
        assertEquals("Candy", allTop[0].productName)
        assertEquals(42, allTop[0].totalQty)
    }

    @Test
    fun buildDailyReceiptNumbers_startsAtOnePerDayAndResetsNextDay() {
        val dayOneMorning = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 29, 8, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val dayOneAfternoon = dayOneMorning + 4 * 3_600_000L
        val dayTwoMorning = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 30, 7, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val sales = listOf(
            SaleEntity(id = 42L, totalAmountCents = 1500L, totalProfitCents = 300L, paymentType = PaymentType.CASH, timestamp = dayOneAfternoon),
            SaleEntity(id = 41L, totalAmountCents = 1000L, totalProfitCents = 200L, paymentType = PaymentType.CASH, timestamp = dayOneMorning),
            SaleEntity(id = 43L, totalAmountCents = 2200L, totalProfitCents = 500L, paymentType = PaymentType.CASH, timestamp = dayTwoMorning)
        )

        val numbers = buildDailyReceiptNumbers(sales)
        assertEquals(1, numbers[41L])
        assertEquals(2, numbers[42L])
        assertEquals(1, numbers[43L])
    }

    @Test
    fun buildReceiptShareFileName_sanitizesTicketAndDateIdentifiers() {
        assertEquals(
            "receipt_0001.png",
            buildReceiptShareFileName("receipt", "#0001")
        )
        assertEquals(
            "daily_sales_2026-12-30.png",
            buildReceiptShareFileName("Daily Sales", "2026-12-30")
        )
        assertEquals(
            "receipt_ticket.png",
            buildReceiptShareFileName("   ", "###")
        )
    }

    @Test
    fun shouldShowInitialOnboarding_showsOnlyForFreshInstallsOrIncompleteFlag() {
        assertTrue(
            shouldShowInitialOnboarding(
                onboardingFlag = null,
                hasExistingProducts = false,
                hasExistingSales = false,
                hasCustomizedSettings = false
            )
        )
        assertFalse(
            shouldShowInitialOnboarding(
                onboardingFlag = null,
                hasExistingProducts = true,
                hasExistingSales = false,
                hasCustomizedSettings = false
            )
        )
        assertFalse(
            shouldShowInitialOnboarding(
                onboardingFlag = null,
                hasExistingProducts = false,
                hasExistingSales = true,
                hasCustomizedSettings = false
            )
        )
        assertFalse(
            shouldShowInitialOnboarding(
                onboardingFlag = null,
                hasExistingProducts = false,
                hasExistingSales = false,
                hasCustomizedSettings = true
            )
        )
        assertFalse(
            shouldShowInitialOnboarding(
                onboardingFlag = true,
                hasExistingProducts = false,
                hasExistingSales = false,
                hasCustomizedSettings = false
            )
        )
        assertTrue(
            shouldShowInitialOnboarding(
                onboardingFlag = false,
                hasExistingProducts = true,
                hasExistingSales = true,
                hasCustomizedSettings = true
            )
        )
    }

    @Test
    fun filterQuickTapProducts_allowsNoSkuItemsToBeToggledOff() {
        val iceAutoOn = ProductEntity(
            id = 1L,
            name = "Ice (Tub)",
            barcode = null,
            costPriceCents = 150L,
            sellingPriceCents = 500L,
            stockQty = 10,
            isFavorite = true
        )
        val eggToggledOff = ProductEntity(
            id = 2L,
            name = "Egg (Medium)",
            barcode = null,
            costPriceCents = 750L,
            sellingPriceCents = 900L,
            stockQty = 12,
            isFavorite = false
        )
        val cokePinned = ProductEntity(
            id = 3L,
            name = "Coca-Cola Mismo",
            barcode = "4801981116003",
            costPriceCents = 1200L,
            sellingPriceCents = 1600L,
            stockQty = 8,
            isFavorite = true
        )

        val quickTap = filterQuickTapProducts(listOf(iceAutoOn, eggToggledOff, cokePinned))
        assertEquals(listOf("Coca-Cola Mismo", "Ice (Tub)"), quickTap.map { it.name })
    }

    @Test
    fun resolveTopSellingProducts_returnsTopFourLiveProductsAndSkipsDeleted() {
        val catalog = (1L..5L).map { id ->
            ProductEntity(
                id = id,
                name = "Item $id",
                costPriceCents = 500L,
                sellingPriceCents = 1000L,
                stockQty = 10
            )
        }
        val group = DailySalesGroup(
            dayKey = "2026-12-30",
            displayLabel = "Dec 30, 2026",
            totalSalesCents = 10000L,
            transactionCount = 1,
            tickets = emptyList(),
            itemsSold = listOf(
                DailyItemSalesSummary(99L, "Deleted Top", totalQty = 50, totalRevenueCents = 50000L),
                DailyItemSalesSummary(3L, "Item 3", totalQty = 20, totalRevenueCents = 20000L),
                DailyItemSalesSummary(1L, "Item 1", totalQty = 15, totalRevenueCents = 15000L),
                DailyItemSalesSummary(5L, "Item 5", totalQty = 12, totalRevenueCents = 12000L),
                DailyItemSalesSummary(2L, "Item 2", totalQty = 9, totalRevenueCents = 9000L),
                DailyItemSalesSummary(4L, "Item 4", totalQty = 4, totalRevenueCents = 4000L)
            )
        )

        val topFour = resolveTopSellingProducts(catalog, listOf(group), limit = 4)
        assertEquals(listOf(3L, 1L, 5L, 2L), topFour.map { it.id })
        assertTrue(resolveTopSellingProducts(catalog, emptyList(), limit = 4).isEmpty())
    }

    @Test
    fun starterDataSeeder_specsAreConsistentAndPopulateTopFour() {
        val products = StarterDataSeeder.buildStarterProducts()
        val barcodes = products.mapNotNull { it.barcode }
        assertEquals("Barcodes must be unique", barcodes.size, barcodes.toSet().size)
        val noSkuNames = products.filter { it.barcode == null }.map { it.name.trim().lowercase() }
        assertEquals("No-SKU names must be unique", noSkuNames.size, noSkuNames.toSet().size)

        val productByName = products.associateBy { it.name }
        assertTrue(products.any { it.stockQty == 0 })
        assertTrue(products.any { it.stockQty in 1..it.reorderThreshold })
        assertTrue(products.any { it.name.startsWith("Placeholder") })

        val debtors = StarterDataSeeder.buildSampleDebtorNames().toSet()
        val sales = StarterDataSeeder.buildSampleSaleSpecs()
        val unitsSold = mutableMapOf<String, Int>()
        sales.forEach { sale ->
            if (sale.paymentType == PaymentType.UTANG) {
                assertTrue("Unknown debtor ${sale.debtorName}", sale.debtorName in debtors)
            }
            sale.lines.forEach { line ->
                assertTrue("Unknown product ${line.productName}", line.productName in productByName)
                unitsSold[line.productName] = (unitsSold[line.productName] ?: 0) + line.qty
            }
        }

        val topFourNames = unitsSold.entries
            .sortedByDescending { it.value }
            .take(4)
            .map { it.key }
        assertEquals(
            listOf(
                "Ice (Tub)",
                "Lucky Me! Pancit Canton Original",
                "SkyFlakes Crackers",
                "Coca-Cola Mismo 295ml"
            ),
            topFourNames
        )

        val titaLindaSalesTotal = sales
            .filter { it.debtorName == "Tita Linda" }
            .sumOf { sale -> sale.lines.sumOf { line -> productByName.getValue(line.productName).sellingPriceCents * line.qty } }
        val titaLindaPaid = StarterDataSeeder.buildSampleFollowUpPayments()
            .filter { it.debtorName == "Tita Linda" }
            .sumOf { it.amountCents }
        assertEquals("Tita Linda should be settled in full", titaLindaSalesTotal, titaLindaPaid)

        StarterDataSeeder.buildSampleRestockSpecs().forEach { log ->
            assertTrue("Unknown restock product ${log.productName}", log.productName in productByName)
        }

        val now = System.currentTimeMillis()
        val todayTs = StarterDataSeeder.resolveTodayTimestamp(now, minutesAgo = 180L)
        assertTrue(todayTs <= now)
    }

    @Test
    fun stockingListHelpers_fuzzySearchSuggestionsAndSubtotals() {
        val products = listOf(
            ProductEntity(id = 1L, name = "Coca-Cola Mismo 295ml", costPriceCents = 1600L, sellingPriceCents = 2200L, stockQty = 2),
            ProductEntity(id = 2L, name = "Lucky Me! Pancit Canton", costPriceCents = 1350L, sellingPriceCents = 1800L, stockQty = 4),
            ProductEntity(id = 3L, name = "Bear Brand Swak", costPriceCents = 1100L, sellingPriceCents = 1400L, stockQty = 12),
            ProductEntity(id = 4L, name = "C2 Solo Apple", costPriceCents = 1100L, sellingPriceCents = 1500L, stockQty = 0)
        )

        // Exact prefix, word-start, substring, and typo tolerance (Levenshtein <= 2)
        assertEquals(1L, fuzzyMatchProducts(products, "coca").first().id)
        assertEquals(2L, fuzzyMatchProducts(products, "canton").first().id)
        assertEquals(2L, fuzzyMatchProducts(products, "canto").first().id)
        assertEquals(3L, fuzzyMatchProducts(products, "brnd").first().id)
        assertTrue(levenshteinDistance("pancit", "panct") == 1)
        assertTrue(levenshteinDistance("canton", "canto") == 1)

        // Suggestions exclude already-listed Store items (checked or unchecked), keep Personal separate
        val activeItems = listOf(
            StockingListItemEntity(id = 1L, productId = 1L, name = "Coca-Cola Mismo 295ml", plannedQty = 6, unitCostCents = 1600L, isPersonal = false, isChecked = true),
            StockingListItemEntity(id = 2L, productId = 2L, name = "Lucky Me! Pancit Canton", plannedQty = 12, unitCostCents = 1350L, isPersonal = false, isChecked = false),
            StockingListItemEntity(id = 3L, productId = null, name = "Lunchbox", plannedQty = 1, unitCostCents = 15000L, isPersonal = true, isChecked = true),
            StockingListItemEntity(id = 4L, productId = 4L, name = "C2 Solo Apple", plannedQty = 4, unitCostCents = 1100L, isPersonal = true, isChecked = false)
        )
        val lowStock = products.filter { it.stockQty <= 5 }
        val suggestedIds = filterSuggestedRestockProducts(lowStock, activeItems).map { it.id }
        assertEquals(listOf(4L), suggestedIds)

        // Checked total sums only picked Store items
        val subtotals = computeStockingSubtotals(activeItems)
        assertEquals(24600L, subtotals.checkedTotalCents)
        assertEquals(2, subtotals.checkedCount)
        assertEquals(4, subtotals.totalCount)
    }

    @Test
    fun stockingHistory_groupsItemsAndFormatsFullWordTimestamp() {
        val activeList = StockingListEntity(id = 10L, createdAt = 1000L, updatedAt = 2000L, isCompleted = false)
        val pastList = StockingListEntity(id = 5L, createdAt = 500L, updatedAt = 600L, completedAt = 1798810980000L, isCompleted = true)
        val items = listOf(
            StockingListItemEntity(id = 1L, listId = 10L, name = "Coffee", plannedQty = 2, unitCostCents = 1000L, isChecked = false),
            StockingListItemEntity(id = 2L, listId = 10L, name = "Sugar", plannedQty = 1, unitCostCents = 3500L, isChecked = true),
            StockingListItemEntity(id = 3L, listId = 5L, name = "Ice", plannedQty = 3, unitCostCents = 500L, isChecked = true)
        )

        val grouped = groupStockingHistory(listOf(activeList, pastList), items)
        assertEquals(2, grouped.size)
        assertEquals(2, grouped[0].itemCount)
        assertEquals(1, grouped[0].unpickedCount)
        assertEquals(5500L, grouped[0].totalEstimateCents)
        assertEquals(3500L, grouped[0].checkedTotalCents)
        assertEquals(1, grouped[1].itemCount)
        assertEquals(1500L, grouped[1].totalEstimateCents)
        assertEquals(1798810980000L, grouped[1].displayTimestampMillis)

        // Full weekday and month words (never abbreviated)
        val formatted = formatFullStockingTimestamp(1798810980000L)
        val fullWeekdays = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
        val fullMonths = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        assertTrue(fullWeekdays.any { formatted.startsWith(it) })
        assertTrue(fullMonths.any { formatted.contains(it) })
        assertTrue(formatted.contains("2027"))
    }
}

