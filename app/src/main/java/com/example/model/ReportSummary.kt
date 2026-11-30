package com.example.model

import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.MenuItemEntity

data class MenuItemPerformance(
    val menuName: String,
    val totalSold: Int,
    val totalRemaining: Int,
    val totalDamaged: Int,
    val revenue: Double
)

data class StallPerformance(
    val stallName: String,
    val totalSent: Int,
    val totalSold: Int,
    val totalRemaining: Int,
    val revenue: Double,
    val cashReceived: Double,
    val receivable: Double,
    val topMenuName: String
)

data class DailyTrend(
    val date: String,
    val displayLabel: String,
    val revenue: Double,
    val soldCount: Int
)

data class ReportSummary(
    val totalSent: Int,
    val totalSold: Int,
    val totalRemaining: Int,
    val totalRevenue: Double,
    val totalGrossConsumerRevenue: Double = totalRevenue,
    val totalCommission: Double = 0.0,
    val totalCashReceived: Double,
    val totalReceivable: Double,
    val totalDamaged: Int,
    val totalCogs: Double = 0.0,
    val totalOperationalExpense: Double = 0.0,
    val totalCapitalExpense: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val grossProfit: Double = totalRevenue - totalCogs,
    val netProfit: Double = totalRevenue - totalCogs - totalExpenses,
    val expensesList: List<ExpenseEntity> = emptyList(),
    val bestSellingItems: List<MenuItemPerformance>,
    val mostRemainingItems: List<MenuItemPerformance>,
    val stallPerformances: List<StallPerformance>,
    val dailyTrends: List<DailyTrend>
) {
    companion object {
        fun calculate(
            deposits: List<DepositWithDetails>,
            filterStallId: Long? = null,
            filterMenuName: String? = null,
            defaultStallName: String = "Stall",
            menuItems: List<MenuItemEntity> = emptyList(),
            expenses: List<ExpenseEntity> = emptyList()
        ): ReportSummary {
            var sent = 0
            var sold = 0
            var remaining = 0
            var revenue = 0.0
            var grossConsumer = 0.0
            var totalComm = 0.0
            var cash = 0.0
            var damaged = 0
            var cogs = 0.0

            val menuById = menuItems.associateBy { it.id }
            val menuByName = menuItems.associateBy { it.name.trim().lowercase() }

            val menuMap = mutableMapOf<String, MutablePerformance>()
            val dateTrendMap = mutableMapOf<String, MutableTrend>()
            val stallMap = mutableMapOf<String, MutableStallPerformance>()

            // Filter deposits if filterStallId is specified
            val targetDeposits = deposits.filter { d ->
                filterStallId == null || d.deposit.stallId == filterStallId
            }

            targetDeposits.forEach { d ->
                if (d.isHoliday) return@forEach

                val stallName = if (d.deposit.stallName.isNotBlank()) d.deposit.stallName else defaultStallName
                val stallPerf = stallMap.getOrPut(stallName) {
                    MutableStallPerformance(stallName, 0, 0, 0, 0.0, 0.0, mutableMapOf())
                }
                stallPerf.cash += d.totalPaid

                cash += d.totalPaid

                val dateKey = d.deposit.date
                val trend = dateTrendMap.getOrPut(dateKey) { MutableTrend(dateKey, 0.0, 0) }

                d.items.forEach { item ->
                    if (filterMenuName == null || item.menuName.equals(filterMenuName, ignoreCase = true)) {
                        val itemSent = item.quantitySent.coerceAtLeast(0)
                        val itemSold = item.quantitySold.coerceIn(0, itemSent)
                        val itemRemaining = (itemSent - itemSold).coerceAtLeast(0)

                        sent += itemSent
                        sold += itemSold
                        remaining += itemRemaining
                        revenue += item.subtotalBill
                        grossConsumer += item.subtotalConsumerRevenue
                        totalComm += item.totalCommission
                        damaged += item.damagedQty

                        val unitHpp = (item.menuId?.let { menuById[it]?.hpp }
                            ?: menuByName[item.menuName.trim().lowercase()]?.hpp) ?: 0.0
                        cogs += itemSold * unitHpp

                        trend.revenue += item.subtotalBill
                        trend.soldCount += itemSold

                        stallPerf.sent += itemSent
                        stallPerf.sold += itemSold
                        stallPerf.remaining += itemRemaining
                        stallPerf.revenue += item.subtotalBill
                        stallPerf.menuSales[item.menuName] =
                            (stallPerf.menuSales[item.menuName] ?: 0) + itemSold

                        val perf = menuMap.getOrPut(item.menuName) {
                            MutablePerformance(item.menuName, 0, 0, 0, 0.0)
                        }
                        perf.sold += itemSold
                        perf.remaining += itemRemaining
                        perf.damaged += item.damagedQty
                        perf.revenue += item.subtotalBill
                    }
                }
            }

            // Always derive remaining directly from sent - sold so Sisa never drifts out of sync
            val computedRemaining = (sent - sold).coerceAtLeast(0)
            val receivables = (revenue - cash).coerceAtLeast(0.0)

            val operationalExpense = expenses
                .filter { it.category != ExpenseCategory.MODAL }
                .sumOf { it.amount }
            val capitalExpense = expenses
                .filter { it.category == ExpenseCategory.MODAL }
                .sumOf { it.amount }
            val totalExp = operationalExpense + capitalExpense
            val gross = revenue - cogs
            val net = revenue - cogs - totalExp

            val performances = menuMap.values.map {
                MenuItemPerformance(
                    menuName = it.name,
                    totalSold = it.sold,
                    totalRemaining = it.remaining,
                    totalDamaged = it.damaged,
                    revenue = it.revenue
                )
            }

            val bestSelling = performances.sortedByDescending { it.totalSold }
            val mostRemaining = performances.sortedByDescending { it.totalRemaining }

            val stallList = stallMap.values.map { s ->
                val topMenu = s.menuSales.maxByOrNull { it.value }?.key ?: "-"
                StallPerformance(
                    stallName = s.name,
                    totalSent = s.sent,
                    totalSold = s.sold,
                    totalRemaining = (s.sent - s.sold).coerceAtLeast(0),
                    revenue = s.revenue,
                    cashReceived = s.cash,
                    receivable = (s.revenue - s.cash).coerceAtLeast(0.0),
                    topMenuName = topMenu
                )
            }.sortedByDescending { it.revenue }

            val dailyTrends = dateTrendMap.values
                .sortedBy { it.date }
                .takeLast(7)
                .map {
                    val label = if (it.date.length >= 10) it.date.substring(5) else it.date
                    DailyTrend(
                        date = it.date,
                        displayLabel = label,
                        revenue = it.revenue,
                        soldCount = it.soldCount
                    )
                }

            return ReportSummary(
                totalSent = sent,
                totalSold = sold,
                totalRemaining = computedRemaining,
                totalRevenue = revenue,
                totalGrossConsumerRevenue = grossConsumer,
                totalCommission = totalComm,
                totalCashReceived = cash,
                totalReceivable = receivables,
                totalDamaged = damaged,
                totalCogs = cogs,
                totalOperationalExpense = operationalExpense,
                totalCapitalExpense = capitalExpense,
                totalExpenses = totalExp,
                grossProfit = gross,
                netProfit = net,
                expensesList = expenses,
                bestSellingItems = bestSelling,
                mostRemainingItems = mostRemaining,
                stallPerformances = stallList,
                dailyTrends = dailyTrends
            )
        }
    }

    private class MutablePerformance(
        val name: String,
        var sold: Int,
        var remaining: Int,
        var damaged: Int,
        var revenue: Double
    )

    private class MutableStallPerformance(
        val name: String,
        var sent: Int,
        var sold: Int,
        var remaining: Int,
        var revenue: Double,
        var cash: Double,
        val menuSales: MutableMap<String, Int>
    )

    private class MutableTrend(
        val date: String,
        var revenue: Double,
        var soldCount: Int
    )
}
