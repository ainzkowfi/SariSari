package com.example

import com.example.sarisari.data.local.PaymentType
import com.example.sarisari.data.local.dto.parsePesoToCents
import com.example.sarisari.data.local.dto.toPesoString
import com.example.sarisari.data.local.entity.DebtorEntity
import com.example.sarisari.data.local.entity.ProductEntity
import com.example.sarisari.data.local.entity.SaleEntity
import com.example.sarisari.data.local.entity.SaleItemEntity
import com.example.sarisari.data.local.entity.UtangPaymentEntity
import com.example.sarisari.ui.DebtorLedgerSummary
import com.example.sarisari.ui.PeriodFinancials
import com.example.sarisari.ui.UtangEntryRecord
import com.example.sarisari.ui.buildDailySalesGroups
import java.util.Calendar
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
            cashRefundsCents = 2500L,      // -₱25.00
            restockCostCents = 80000L      // -₱800.00
        )
        // Total sales = 1350.50 + 400.00 + 150.00 = 1900.50
        assertEquals(190050L, financials.totalSalesCents)
        // Net after restock & refunds = 1900.50 - 25.00 - 800.00 = 1075.50
        assertEquals(107550L, financials.netAfterRestockCents)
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
}
