package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["yearMonth"]),
        Index(value = ["dateEpochDay"]),
        Index(value = ["type"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String,
    val amountPaise: Long,
    val title: String,
    val category: String,
    val dateEpochDay: Long,
    val yearMonth: String,
    val paymentMethod: String,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): TransactionItem = TransactionItem(
        id = id,
        type = TransactionType.fromValue(type),
        amountPaise = amountPaise,
        title = title,
        category = category,
        date = LocalDate.ofEpochDay(dateEpochDay),
        yearMonth = YearMonth.parse(yearMonth),
        paymentMethod = paymentMethod,
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
