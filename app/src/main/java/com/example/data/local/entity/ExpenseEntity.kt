package com.example.data.local.entity

object ExpenseCategory {
    const val OPERASIONAL = "OPERASIONAL"
    const val MODAL = "MODAL"
}

data class ExpenseEntity(
    val id: Long = 0,
    val title: String,
    val category: String = ExpenseCategory.OPERASIONAL,
    val amount: Double,
    val date: String,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
