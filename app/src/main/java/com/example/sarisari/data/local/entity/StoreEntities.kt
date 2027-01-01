package com.example.sarisari.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.sarisari.data.local.PaymentType

@Entity(
    tableName = "products",
    indices = [Index(value = ["barcode"], unique = true)]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val barcode: String? = null,      // null for tingi / ice / eggs
    val unitsPerPack: Int = 1,        // e.g. 30 for egg tray, 12 for dozen
    val costPriceCents: Long,         // puhunan per sellable unit
    val sellingPriceCents: Long,      // retail price per sellable unit
    val stockQty: Int,
    val reorderThreshold: Int = 5,
    val isFavorite: Boolean = false,  // user-defined Quick-Tap Grid flag
    val imagePath: String? = null     // local app-internal product image path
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

@Entity(tableName = "stocking_lists")
data class StockingListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "stocking_list_items",
    foreignKeys = [
        ForeignKey(
            entity = StockingListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("listId"), Index("productId")]
)
data class StockingListItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listId: Long = 0L,
    val productId: Long? = null,
    val name: String,
    val plannedQty: Int = 1,
    val unitCostCents: Long = 0L,
    val isPersonal: Boolean = false,
    val isChecked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val unitCost: Double get() = unitCostCents / 100.0
    val lineTotalCents: Long get() = unitCostCents * plannedQty.coerceAtLeast(0)
}
