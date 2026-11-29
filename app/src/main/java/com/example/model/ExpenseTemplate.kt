package com.example.model

import com.example.data.local.entity.ExpenseCategory

data class ExpenseTemplate(
    val id: String,
    val title: String,
    val category: String = ExpenseCategory.OPERASIONAL,
    val defaultAmount: Double = 0.0,
    val defaultNotes: String = ""
) {
    companion object {
        fun defaultTemplates(): List<ExpenseTemplate> = listOf(
            ExpenseTemplate(
                id = "tpl_gas_elpiji",
                title = "Gas Elpiji",
                category = ExpenseCategory.OPERASIONAL,
                defaultAmount = 21000.0,
                defaultNotes = "Tabung gas elpiji 3kg"
            ),
            ExpenseTemplate(
                id = "tpl_bbm_bensin",
                title = "BBM / Bensin",
                category = ExpenseCategory.OPERASIONAL,
                defaultAmount = 50000.0,
                defaultNotes = "Bensin operasional antar lapak"
            ),
            ExpenseTemplate(
                id = "tpl_saos_sambal",
                title = "Saos Sambal",
                category = ExpenseCategory.MODAL,
                defaultAmount = 25000.0,
                defaultNotes = "Bahan saos sambal"
            ),
            ExpenseTemplate(
                id = "tpl_saos_keju",
                title = "Saos Keju",
                category = ExpenseCategory.MODAL,
                defaultAmount = 23000.0,
                defaultNotes = "Bahan saos keju"
            ),
            ExpenseTemplate(
                id = "tpl_plastik_kemasan",
                title = "Plastik & Kemasan",
                category = ExpenseCategory.MODAL,
                defaultAmount = 15000.0,
                defaultNotes = "Plastik, mika, atau kemasan produk"
            )
        )
    }
}
