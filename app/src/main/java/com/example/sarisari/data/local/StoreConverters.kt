package com.example.sarisari.data.local

import androidx.room.TypeConverter

enum class PaymentType { CASH, GCASH, UTANG }

enum class ReturnCondition { RESELLABLE, DAMAGED, EXPIRED }

enum class ReturnType { CUSTOMER_REFUND, CUSTOMER_EXCHANGE, SUPPLIER_BO }

class StoreConverters {
    @TypeConverter fun fromPaymentType(v: PaymentType): String = v.name
    @TypeConverter fun toPaymentType(v: String): PaymentType = PaymentType.valueOf(v)

    @TypeConverter fun fromReturnCondition(v: ReturnCondition): String = v.name
    @TypeConverter fun toReturnCondition(v: String): ReturnCondition = ReturnCondition.valueOf(v)

    @TypeConverter fun fromReturnType(v: ReturnType): String = v.name
    @TypeConverter fun toReturnType(v: String): ReturnType = ReturnType.valueOf(v)
}
