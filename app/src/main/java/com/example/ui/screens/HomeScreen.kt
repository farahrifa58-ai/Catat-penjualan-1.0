package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.DepositWithDetails
import com.example.model.LucideUtensilsCrossedIcon
import com.example.model.PaymentStatus
import com.example.model.TranslationHelper
import com.example.ui.components.ModernIcons
import com.example.ui.components.ModernPrimaryButton
import com.example.ui.components.PastelIconContainer
import com.example.ui.components.PaymentStatusChip
import com.example.ui.components.QuantityBreakdownDialog
import com.example.ui.components.QuantityBreakdownType
import com.example.ui.components.StatCard
import com.example.ui.components.neumorphicSurface
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.StatusAmber
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScreenDestination
import com.example.util.FormatUtils
import java.util.Calendar

private data class UnpaidStallSummary(
    val stallKey: String,
    val stallId: Long?,
    val stallName: String,
    val unpaidDepositCount: Int,
    val totalRemainingBill: Double,
    val oldestDate: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = TranslationHelper.get(language)
    val isEnglish = language == AppLanguage.ENGLISH

    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val todayDeposits by viewModel.selectedDateDeposits.collectAsStateWithLifecycle()
    val allDeposits by viewModel.allDeposits.collectAsStateWithLifecycle()
    val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshingHome.collectAsStateWithLifecycle()

    val unpaidStallSummaries = remember(allDeposits, strings.setoranLapakDefault) {
        allDeposits
            .filter { !it.isHoliday && it.remainingBill > 0.0 }
            .groupBy { dep ->
                dep.deposit.stallId?.let { "id_$it" }
                    ?: "name_${dep.deposit.stallName.trim().lowercase()}"
            }
            .map { (key, deps) ->
                val sample = deps.first()
                UnpaidStallSummary(
                    stallKey = key,
                    stallId = sample.deposit.stallId,
                    stallName = sample.deposit.stallName.ifBlank { strings.setoranLapakDefault },
                    unpaidDepositCount = deps.size,
                    totalRemainingBill = deps.sumOf { it.remainingBill },
                    oldestDate = deps.minOf { it.deposit.date }
                )
            }
            .sortedByDescending { it.totalRemainingBill }
    }
    var settlingStall by remember { mutableStateOf<UnpaidStallSummary?>(null) }
    var activeBreakdownType by remember { mutableStateOf<QuantityBreakdownType?>(null) }

    val bestSeller = summary.bestSellingItems.firstOrNull { it.totalSold > 0 }

    // Hitung total lapak yang dikirim & jumlah lapak yang sudah lunas pada tanggal terpilih
    val stallSettlementProgress = remember(todayDeposits) {
        val nonHoliday = todayDeposits.filter { !it.isHoliday }
        val groupedByStall = nonHoliday.groupBy { dep ->
            dep.deposit.stallId?.let { "id_$it" }
                ?: "name_${dep.deposit.stallName.trim().lowercase()}"
        }
        val activeCount = groupedByStall.size
        val paidCount = groupedByStall.values.count { deps ->
            val bill = deps.sumOf { it.totalBill }
            val paid = deps.sumOf { it.totalPaid }
            bill > 0.0 && paid >= bill
        }
        paidCount to activeCount
    }
    val paidStallsToday = stallSettlementProgress.first
    val activeStallsToday = stallSettlementProgress.second

    val deliveredStallsCount = remember(todayDeposits) {
        val nonBlankStalls = todayDeposits.mapNotNull { it.deposit.stallId }.distinct()
        if (nonBlankStalls.isNotEmpty()) {
            nonBlankStalls.size
        } else {
            todayDeposits.map { it.deposit.stallName }.filter { it.isNotBlank() }.distinct().size
        }
    }

    // Date picker dialog
    val calendar = Calendar.getInstance()
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val formattedDate = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth)
            viewModel.setSelectedDate(formattedDate)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refreshDashboard() },
        modifier = modifier
            .fillMaxSize()
            .testTag("home_pull_to_refresh")
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // 1. Compact Date Selector Banner (Soft Elevated)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 5.dp)
                    .neumorphicSurface(cornerRadius = 16.dp, elevationScale = 0.85f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    IconButton(
                        onClick = { viewModel.shiftSelectedDate(-1) },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("date_prev_button")
                    ) {
                        Icon(
                            imageVector = ModernIcons.ChevronLeft,
                            contentDescription = "Previous Day",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { datePickerDialog.show() }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Calendar,
                            contentDescription = "Select Date",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = FormatUtils.formatDateDisplay(selectedDate, isEnglish),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (selectedDate == FormatUtils.getTodayDateIso()) {
                                Text(
                                    text = strings.hariIni,
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { viewModel.shiftSelectedDate(1) },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("date_next_button")
                    ) {
                        Icon(
                            imageVector = ModernIcons.ChevronRight,
                            contentDescription = "Next Day",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 2. Informative Summary Hierarchy (Ringkasan Usaha)
        item {
            Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 0.dp, bottom = 5.dp)
                ) {
                    Text(
                        text = strings.summaryTitle,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (deliveredStallsCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                                .padding(horizontal = 10.dp, vertical = 2.5.dp)
                        ) {
                            Text(
                                text = "$deliveredStallsCount ${strings.lapakUnit}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Baris 1 (2 kartu utama): Total Tagihan Setoran (dengan progres pelunasan) & Laba Bersih (dengan rumus transparan)
                val extended = LocalExtendedColors.current
                val isProfitPositive = summary.netProfit >= 0.0
                val netProfitColor = if (isProfitPositive) extended.incomeContent else extended.expenseContent
                val netProfitBg = if (isProfitPositive) extended.incomeContainer else extended.expenseContainer
                val settlementRatio = if (summary.totalRevenue > 0.0) {
                    (summary.totalCashReceived / summary.totalRevenue).toFloat().coerceIn(0f, 1f)
                } else {
                    0f
                }
                val netProfitFormulaText = remember(summary, isEnglish) {
                    val revStr = FormatUtils.formatRupiah(summary.totalRevenue)
                    val hppStr = FormatUtils.formatRupiah(summary.totalCogs)
                    val opsStr = FormatUtils.formatRupiah(summary.totalOperationalExpense)
                    val capStr = FormatUtils.formatRupiah(summary.totalCapitalExpense)
                    if (summary.totalCapitalExpense > 0.0) {
                        if (isEnglish) {
                            "Net Bill $revStr − COGS $hppStr − Ops $opsStr − Capital $capStr"
                        } else {
                            "Setoran $revStr − HPP $hppStr − Ops $opsStr − Modal $capStr"
                        }
                    } else {
                        if (isEnglish) {
                            "Net Bill $revStr − COGS $hppStr − Ops $opsStr"
                        } else {
                            "Setoran Bersih $revStr − HPP $hppStr − Biaya Ops $opsStr"
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatCard(
                        title = if (isEnglish) "Net Deposit Bill" else "Total Tagihan Setoran",
                        value = FormatUtils.formatRupiah(summary.totalRevenue),
                        icon = ModernIcons.Coins,
                        iconTint = extended.incomeContent,
                        iconContainerColor = extended.incomeContainer,
                        valueColor = MaterialTheme.colorScheme.primary,
                        accentBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        compact = false,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("stat_card_revenue"),
                        extraContent = {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                LinearProgressIndicator(
                                    progress = { settlementRatio },
                                    color = extended.incomeContent,
                                    trackColor = extended.incomeContainer,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50))
                                        .testTag("stat_card_revenue_progress")
                                )
                                Text(
                                    text = if (activeStallsToday > 0) {
                                        if (isEnglish) {
                                            "$paidStallsToday of $activeStallsToday stalls paid"
                                        } else {
                                            "$paidStallsToday dari $activeStallsToday lapak lunas"
                                        }
                                    } else {
                                        if (isEnglish) "No deliveries yet" else "Belum ada setoran"
                                    },
                                    fontSize = 10.sp,
                                    lineHeight = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeStallsToday > 0 && paidStallsToday == activeStallsToday) {
                                        extended.incomeContent
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (summary.totalRevenue > 0.0) {
                                    Text(
                                        text = if (isEnglish) {
                                            "Paid ${FormatUtils.formatRupiah(summary.totalCashReceived)} • Due ${FormatUtils.formatRupiah(summary.totalReceivable)}"
                                        } else {
                                            "Lunas ${FormatUtils.formatRupiah(summary.totalCashReceived)} • Sisa ${FormatUtils.formatRupiah(summary.totalReceivable)}"
                                        },
                                        fontSize = 9.sp,
                                        lineHeight = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    )
                    StatCard(
                        title = if (isEnglish) "Net Profit" else "Laba Bersih",
                        value = FormatUtils.formatRupiah(summary.netProfit),
                        icon = ModernIcons.TrendingUp,
                        iconTint = netProfitColor,
                        iconContainerColor = netProfitBg,
                        valueColor = netProfitColor,
                        accentBorderColor = netProfitColor.copy(alpha = 0.42f),
                        compact = false,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("stat_card_net_profit"),
                        extraContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f))
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = netProfitFormulaText,
                                    fontSize = 9.sp,
                                    lineHeight = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("stat_card_net_profit_formula")
                                )
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(7.dp))

                // Baris 2 (Omzet Kotor & Modal HPP)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatCard(
                        title = if (isEnglish) "Gross Revenue" else "Omzet Kotor",
                        value = FormatUtils.formatRupiah(summary.totalGrossConsumerRevenue),
                        icon = ModernIcons.BarChart3,
                        iconTint = extended.incomeContent,
                        iconContainerColor = extended.incomeContainer,
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        compact = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_card_gross_revenue")
                    )
                    StatCard(
                        title = if (isEnglish) "COGS Capital" else "Modal HPP",
                        value = FormatUtils.formatRupiah(summary.totalCogs),
                        icon = ModernIcons.PackageBox,
                        iconTint = extended.infoContent,
                        iconContainerColor = extended.infoContainer,
                        valueColor = extended.infoContent,
                        compact = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_card_cogs")
                    )
                }

                Spacer(modifier = Modifier.height(7.dp))

                // Baris 3 (Komisi Lapak & Sudah Diterima)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatCard(
                        title = if (isEnglish) "Stall Commission" else "Komisi Lapak",
                        value = FormatUtils.formatRupiah(summary.totalCommission),
                        icon = ModernIcons.Store,
                        iconTint = extended.warningContent,
                        iconContainerColor = extended.warningContainer,
                        valueColor = extended.warningContent,
                        compact = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_card_commission")
                    )
                    StatCard(
                        title = if (isEnglish) "Received (Paid)" else "Sudah Diterima (Lunas)",
                        value = FormatUtils.formatRupiah(summary.totalCashReceived),
                        icon = ModernIcons.Wallet,
                        iconTint = extended.infoContent,
                        iconContainerColor = extended.infoContainer,
                        valueColor = extended.infoContent,
                        compact = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_card_cash")
                    )
                }

                Spacer(modifier = Modifier.height(7.dp))

                // Baris 4 (3 kartu kuantitas sejajar & bisa diketuk): Dikirim, Terjual, Sisa
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    HomeQuantityMiniCard(
                        title = strings.dikirim,
                        value = FormatUtils.formatNumber(summary.totalSent),
                        icon = ModernIcons.TruckOutline,
                        accentColor = extended.infoContent,
                        containerColor = extended.infoContainer,
                        onClick = { activeBreakdownType = QuantityBreakdownType.SENT },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_card_sent")
                    )
                    HomeQuantityMiniCard(
                        title = strings.terjual,
                        value = FormatUtils.formatNumber(summary.totalSold),
                        icon = ModernIcons.ShoppingBag,
                        accentColor = extended.incomeContent,
                        containerColor = extended.incomeContainer,
                        onClick = { activeBreakdownType = QuantityBreakdownType.SOLD },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_card_sold")
                    )
                    HomeQuantityMiniCard(
                        title = strings.sisa,
                        value = FormatUtils.formatNumber(summary.totalRemaining),
                        icon = ModernIcons.AlertTriangle,
                        accentColor = extended.warningContent,
                        containerColor = extended.warningContainer,
                        onClick = { activeBreakdownType = QuantityBreakdownType.REMAINING },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_card_remaining")
                    )
                }

                Spacer(modifier = Modifier.height(7.dp))

                // Baris 5: Sisa Tagihan Hari Ini
                StatCard(
                    title = if (isEnglish) "Unpaid Balance (Selected Date)" else "Sisa Tagihan Hari Ini",
                    value = FormatUtils.formatRupiah(summary.totalReceivable),
                    icon = ModernIcons.SalesOutline,
                    iconTint = if (summary.totalReceivable > 0) extended.expenseContent else extended.incomeContent,
                    iconContainerColor = if (summary.totalReceivable > 0) extended.expenseContainer else extended.incomeContainer,
                    valueColor = if (summary.totalReceivable > 0) extended.expenseContent else extended.incomeContent,
                    accentBorderColor = if (summary.totalReceivable > 0) extended.expenseContent.copy(alpha = 0.35f) else null,
                    compact = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stat_card_receivable")
                )

                // Kartu Pantauan Tagihan Belum Lunas per Lapak (Semua Tanggal)
                if (unpaidStallSummaries.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(7.dp))
                    val totalAllUnpaid = unpaidStallSummaries.sumOf { it.totalRemainingBill }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .neumorphicSurface(
                                cornerRadius = 16.dp,
                                accentBorderColor = extended.expenseContent.copy(alpha = 0.42f),
                                elevationScale = 0.85f
                            )
                            .testTag("home_unpaid_bills_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(13.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    PastelIconContainer(
                                        icon = ModernIcons.CreditCard,
                                        accentColor = extended.expenseContent,
                                        containerColor = extended.expenseContainer,
                                        size = 34.dp,
                                        iconSize = 17.dp,
                                        cornerRadius = 10.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = if (isEnglish) "Unpaid Stall Bills" else "Tagihan Belum Lunas per Lapak",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isEnglish) "Tap a stall to record payment" else "Ketuk lapak untuk langsung melunasi",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = FormatUtils.formatRupiah(totalAllUnpaid),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = extended.expenseContent
                                )
                            }

                            unpaidStallSummaries.forEach { unpaid ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(extended.expenseContainer.copy(alpha = 0.42f))
                                        .clickable { settlingStall = unpaid }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("home_unpaid_stall_${unpaid.stallId ?: unpaid.stallName}")
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = unpaid.stallName,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isEnglish) {
                                                "${unpaid.unpaidDepositCount} unpaid note(s) • Since ${FormatUtils.formatShortDate(unpaid.oldestDate, true)}"
                                            } else {
                                                "${unpaid.unpaidDepositCount} nota belum lunas • Sejak ${FormatUtils.formatShortDate(unpaid.oldestDate, false)}"
                                            },
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = FormatUtils.formatRupiah(unpaid.totalRemainingBill),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = extended.expenseContent
                                        )
                                        Text(
                                            text = if (isEnglish) "Settle" else "Lunasi",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Kartu Pintasan: Buat Poster Promosi (1 Klik Jadi Poster)
                Card(
                    onClick = { viewModel.navigateTo(ScreenDestination.POSTER_PROMOSI) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .neumorphicSurface(
                            cornerRadius = 16.dp,
                            accentBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                            elevationScale = 0.8f
                        )
                        .testTag("home_poster_promosi_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        PastelIconContainer(
                            icon = Icons.Outlined.AutoAwesome,
                            accentColor = extended.incomeContent,
                            containerColor = extended.incomeContainer,
                            size = 40.dp,
                            iconSize = 19.dp,
                            cornerRadius = 11.dp
                        )
                        Spacer(modifier = Modifier.width(11.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEnglish) "Create Promo Poster" else "Buat Poster Promosi",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isEnglish) "1-click poster of today's menu & stalls for WA/IG" else "1 klik jadi poster menu & lokasi lapak hari ini",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(extended.inactivePillContainer)
                        ) {
                            Icon(
                                imageVector = ModernIcons.ChevronRight,
                                contentDescription = "Buat Poster Promosi",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Kartu Pintasan: Pengeluaran & Modal
                Card(
                    onClick = { viewModel.navigateTo(ScreenDestination.PENGELUARAN) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .neumorphicSurface(
                            cornerRadius = 16.dp,
                            accentBorderColor = extended.expenseContent.copy(alpha = 0.25f),
                            elevationScale = 0.8f
                        )
                        .testTag("home_expense_shortcut_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        PastelIconContainer(
                            icon = ModernIcons.WalletCards,
                            accentColor = extended.expenseContent,
                            containerColor = extended.expenseContainer,
                            size = 40.dp,
                            iconSize = 19.dp,
                            cornerRadius = 11.dp
                        )
                        Spacer(modifier = Modifier.width(11.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEnglish) "Expenses & Capital" else "Pengeluaran & Modal",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (summary.totalExpenses > 0) {
                                    "Ops: ${FormatUtils.formatRupiah(summary.totalOperationalExpense)} • Modal: ${FormatUtils.formatRupiah(summary.totalCapitalExpense)}"
                                } else {
                                    if (isEnglish) "Track operational costs & raw material capital" else "Catat biaya operasional & belanja modal bahan"
                                },
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(extended.inactivePillContainer)
                        ) {
                            Icon(
                                imageVector = ModernIcons.ChevronRight,
                                contentDescription = if (isEnglish) "Expenses & Capital" else "Pengeluaran & Modal",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Quick Action Primary CTA
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                ModernPrimaryButton(
                    text = strings.buatSetoranPertama,
                    icon = ModernIcons.Plus,
                    height = 46.dp,
                    onClick = { viewModel.navigateTo(ScreenDestination.SETORAN) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_add_deposit_button")
                )
            }
        }

        // 4. Today's Setoran List
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${strings.setoranHariIni} (${todayDeposits.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (todayDeposits.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .neumorphicSurface(cornerRadius = 16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        PastelIconContainer(
                            icon = ModernIcons.TruckOutline,
                            accentColor = MaterialTheme.colorScheme.primary,
                            size = 48.dp,
                            iconSize = 22.dp,
                            cornerRadius = 14.dp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = strings.belumAdaSetoranHariIni,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { viewModel.navigateTo(ScreenDestination.SETORAN) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.Plus,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.catatSetoran, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        } else {
            items(todayDeposits, key = { "home_dep_${it.deposit.id}" }) { deposit ->
                DepositCardItem(
                    deposit = deposit,
                    strings = strings,
                    isEnglish = isEnglish,
                    onDetailClick = { viewModel.selectDepositForDetail(deposit) },
                    onRecordSalesClick = { viewModel.selectDepositForSales(deposit) },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }
        }

        // 5. Menu Paling Laris Hari Ini
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = strings.menuTerlaris,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .neumorphicSurface(cornerRadius = 16.dp)
                ) {
                    if (bestSeller != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(13.dp)
                        ) {
                            PastelIconContainer(
                                icon = LucideUtensilsCrossedIcon,
                                accentColor = MaterialTheme.colorScheme.primary,
                                size = 42.dp,
                                iconSize = 20.dp,
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bestSeller.menuName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${strings.totalTerjual}: ${bestSeller.totalSold} • ${strings.totalOmzet}: ${FormatUtils.formatRupiah(bestSeller.revenue)}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Text(
                            text = strings.belumAdaPenjualan,
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }

        // 6. Aktivitas Terakhir
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    text = strings.aktivitasTerakhir,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .neumorphicSurface(cornerRadius = 16.dp)
                ) {
                    val recentDeposits = allDeposits.take(3)
                    if (recentDeposits.isEmpty()) {
                        Text(
                            text = strings.tidakAdaAktivitas,
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    } else {
                        Column(modifier = Modifier.padding(10.dp)) {
                            recentDeposits.forEachIndexed { index, dep ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(11.dp))
                                        .clickable { viewModel.selectDepositForDetail(dep) }
                                        .padding(vertical = 7.dp, horizontal = 6.dp)
                                ) {
                                    PastelIconContainer(
                                        icon = ModernIcons.SalesOutline,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        size = 34.dp,
                                        iconSize = 16.dp,
                                        cornerRadius = 10.dp
                                    )
                                    Spacer(modifier = Modifier.width(9.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (dep.deposit.stallName.isNotBlank()) dep.deposit.stallName else strings.setoranLapakDefault,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${FormatUtils.formatShortDate(dep.deposit.date, isEnglish)} • ${dep.totalSent} ${strings.itemUnit} • ${FormatUtils.formatRupiah(dep.totalBill)}",
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    PaymentStatusChip(status = dep.paymentStatus, strings = strings)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = ModernIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (index < recentDeposits.size - 1) {
                                    Spacer(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    activeBreakdownType?.let { breakdownType ->
        QuantityBreakdownDialog(
            type = breakdownType,
            selectedDateIso = selectedDate,
            deposits = todayDeposits,
            totalSent = summary.totalSent,
            totalSold = summary.totalSold,
            totalRemaining = summary.totalRemaining,
            strings = strings,
            isEnglish = isEnglish,
            onOpenDepositDetail = { dep -> viewModel.selectDepositForDetail(dep) },
            onDismiss = { activeBreakdownType = null }
        )
    }

    settlingStall?.let { targetStall ->
        SettleStallBillDialog(
            stallName = targetStall.stallName,
            totalRemainingBill = targetStall.totalRemainingBill,
            strings = strings,
            isEnglish = isEnglish,
            onDismiss = { settlingStall = null },
            onConfirm = { amount, method, notes ->
                viewModel.settleStallUnpaidDeposits(
                    stallId = targetStall.stallId,
                    stallName = targetStall.stallName,
                    amount = amount,
                    date = FormatUtils.getTodayDateIso(),
                    method = method,
                    notes = notes.ifBlank { "Pelunasan tagihan ${targetStall.stallName}" },
                    onSuccess = { settlingStall = null }
                )
            }
        )
    }
}

@Composable
private fun SettleStallBillDialog(
    stallName: String,
    totalRemainingBill: Double,
    strings: AppStrings,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, method: String, notes: String) -> Unit
) {
    var amountDigits by remember(totalRemainingBill) {
        mutableStateOf(if (totalRemainingBill > 0) totalRemainingBill.toLong().toString() else "0")
    }
    var method by remember { mutableStateOf("Tunai") }
    var notes by remember { mutableStateOf("") }
    val methodOptions = listOf(
        "Tunai" to strings.tunai,
        "Transfer" to strings.transfer,
        "QRIS" to strings.qris
    )
    val parsedAmount = amountDigits.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEnglish) "Settle Bill: $stallName" else "Lunasi Tagihan: $stallName",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${strings.sisaTagihanPrefix} ${FormatUtils.formatRupiah(totalRemainingBill)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = if (amountDigits.isEmpty()) "" else FormatUtils.formatNumber(parsedAmount),
                    onValueChange = { amountDigits = it.filter { ch -> ch.isDigit() } },
                    label = { Text(strings.uangDiterima) },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_settle_amount_input")
                )

                Text(
                    text = strings.metodePembayaran,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    methodOptions.forEach { (key, label) ->
                        val isSelected = method == key
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                                .clickable { method = key }
                                .padding(vertical = 9.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.catatanLabel) },
                    placeholder = { Text(strings.catatanBayarHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedAmount > 0.0) {
                        onConfirm(parsedAmount, method, notes)
                    }
                },
                modifier = Modifier.testTag("home_settle_confirm_button")
            ) {
                Text(strings.simpanPembayaran)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.batal)
            }
        }
    )
}

@Composable
fun DepositCardItem(
    deposit: DepositWithDetails,
    strings: AppStrings,
    isEnglish: Boolean,
    onDetailClick: () -> Unit,
    onRecordSalesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onDetailClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .neumorphicSurface(cornerRadius = 16.dp, elevationScale = 0.85f)
            .testTag("deposit_item_${deposit.deposit.id}")
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    PastelIconContainer(
                        icon = if (deposit.isHoliday) ModernIcons.UmbrellaHoliday else ModernIcons.Store,
                        accentColor = if (deposit.isHoliday) StatusAmber else MaterialTheme.colorScheme.primary,
                        size = 38.dp,
                        iconSize = 19.dp,
                        cornerRadius = 11.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (deposit.deposit.stallName.isNotBlank()) deposit.deposit.stallName else strings.setoranLapakDefault,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = FormatUtils.formatDateDisplay(deposit.deposit.date, isEnglish),
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (deposit.isHoliday) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(StatusAmber.copy(alpha = 0.14f))
                            .padding(horizontal = 9.dp, vertical = 3.5.dp)
                    ) {
                        Text(
                            text = strings.liburBadge,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusAmber
                        )
                    }
                } else {
                    PaymentStatusChip(status = deposit.paymentStatus, strings = strings)
                }
            }

            if (deposit.isHoliday) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StatusAmber.copy(alpha = 0.1f))
                        .padding(10.dp)
                ) {
                    Icon(
                        imageVector = ModernIcons.UmbrellaHoliday,
                        contentDescription = null,
                        tint = StatusAmber,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (deposit.deposit.notes.isNotBlank() && deposit.deposit.notes != "Lapak Libur" && deposit.deposit.notes != "Stall Closed") {
                            "${strings.lapakLiburLabel}: \"${deposit.deposit.notes}\""
                        } else {
                            strings.lapakLiburNoDelivery
                        },
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                val cardExt = LocalExtendedColors.current
                Spacer(modifier = Modifier.height(10.dp))

                // Stat pills row: Dikirim, Terjual, Sisa
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                    ) {
                        Column {
                            Text(text = strings.dikirim, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            Text(text = "${deposit.totalSent}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(cardExt.incomeContainer.copy(alpha = 0.7f))
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                    ) {
                        Column {
                            Text(text = strings.terjual, fontSize = 10.5.sp, color = cardExt.incomeContent, fontWeight = FontWeight.Medium, maxLines = 1)
                            Text(text = "${deposit.totalSold}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = cardExt.incomeContent)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(cardExt.warningContainer.copy(alpha = 0.7f))
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                    ) {
                        Column {
                            Text(text = strings.sisa, fontSize = 10.5.sp, color = cardExt.warningContent, fontWeight = FontWeight.Medium, maxLines = 1)
                            Text(text = "${deposit.totalRemaining}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = cardExt.warningContent)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Financial Summary
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = strings.totalTagihanLapak,
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtils.formatRupiah(deposit.totalBill),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (deposit.remainingBill > 0) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = strings.sisaTagihanLapak,
                                fontSize = 10.5.sp,
                                color = cardExt.expenseContent
                            )
                            Text(
                                text = FormatUtils.formatRupiah(deposit.remainingBill),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = cardExt.expenseContent
                            )
                        }
                    } else if (deposit.paymentStatus == PaymentStatus.PAID_IN_FULL) {
                        Text(
                            text = strings.pembayaranLunas,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cardExt.incomeContent
                        )
                    }
                }

                // Action button
                if (!deposit.isSaleRecorded) {
                    Spacer(modifier = Modifier.height(10.dp))
                    ModernPrimaryButton(
                        text = strings.inputHasilPenjualan,
                        icon = ModernIcons.SalesOutline,
                        onClick = onRecordSalesClick,
                        height = 40.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeQuantityMiniCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    containerColor: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.neumorphicSurface(
            cornerRadius = 15.dp,
            accentBorderColor = accentColor.copy(alpha = 0.24f),
            elevationScale = 0.78f
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            PastelIconContainer(
                icon = icon,
                accentColor = accentColor,
                containerColor = containerColor,
                size = 28.dp,
                iconSize = 14.dp,
                cornerRadius = 9.dp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(1.dp))
                Icon(
                    imageVector = ModernIcons.ChevronRight,
                    contentDescription = null,
                    tint = accentColor.copy(alpha = 0.65f),
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

