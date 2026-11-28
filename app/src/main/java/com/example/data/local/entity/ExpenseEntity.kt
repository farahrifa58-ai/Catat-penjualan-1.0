package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

object ExpenseCategory {
    const val OPERASIONAL = "OPERASIONAL"
    const val MODAL = "MODAL"
}

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val category: String = ExpenseCategory.OPERASIONAL,
    val amount: Double,
    val date: String,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
