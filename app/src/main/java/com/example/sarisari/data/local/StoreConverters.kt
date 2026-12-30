package com.example.sarisari.data.local

import androidx.room.TypeConverter

enum class PaymentType { CASH, GCASH, UTANG }

class StoreConverters {
    @TypeConverter fun fromPaymentType(v: PaymentType): String = v.name
    @TypeConverter fun toPaymentType(v: String): PaymentType = PaymentType.valueOf(v)
}
