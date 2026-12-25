package com.example.sarisari.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.sarisari.data.local.PaymentType
import com.example.sarisari.data.local.ReturnCondition
import com.example.sarisari.data.local.ReturnType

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
    val isFavorite: Boolean = false   // user-defined Quick-Tap Grid flag
)

@Entity(tableName = "debtors")
data class DebtorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedName: String,       // lowercase trimmed key for case-insensitive append
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sales",
    indices = [Index("debtorId")]
)
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val totalAmountCents: Long,
    val totalProfitCents: Long,
    val paymentType: PaymentType = PaymentType.CASH,
    val debtorId: Long? = null,           // linked when paymentType == UTANG
    val debtorName: String? = null,       // snapshot for quick display
    val amountTenderedCents: Long? = null,// money given by customer
    val changeCents: Long? = null,        // change / sukli returned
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
    val productNameSnapshot: String = "",
    val qty: Int,
    val priceAtSaleCents: Long,       // snapshot so price changes never alter history
    val costAtSaleCents: Long
)

@Entity(
    tableName = "utang_payments",
    foreignKeys = [
        ForeignKey(
            entity = DebtorEntity::class,
            parentColumns = ["id"],
            childColumns = ["debtorId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("debtorId")]
)
data class UtangPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val debtorId: Long,
    val amountCents: Long,
    val note: String? = null,
    val timestamp: Long = System.currentTimeMillis()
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
