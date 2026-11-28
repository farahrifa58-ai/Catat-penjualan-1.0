package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.DepositWithDetails
import com.example.model.LucideUtensilsCrossedIcon
import com.example.model.PaymentStatus
import com.example.model.ReportSummary
import com.example.model.TranslationHelper
import com.example.ui.components.ModernIcons
import com.example.ui.components.ModernPrimaryButton
import com.example.ui.components.PastelIconContainer
import com.example.ui.components.PaymentStatusChip
import com.example.ui.components.StatCard
import com.example.ui.components.neumorphicSurface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScreenDestination
import com.example.util.FormatUtils
import java.util.Calendar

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
    val allMenuItems by viewModel.allMenuItems.collectAsStateWithLifecycle()
    val allExpenses by viewModel.allExpenses.collectAsStateWithLifecycle()

    val todayExpenses = remember(allExpenses, selectedDate) {
        allExpenses.filter { it.date == selectedDate }
    }

    // Calculate summary statistics for the selected date including COGS & expenses
    val summary = remember(todayDeposits, allMenuItems, todayExpenses, strings.lapak) {
        ReportSummary.calculate(
            deposits = todayDeposits,
            defaultStallName = strings.lapak,
            menuItems = allMenuItems,
            expenses = todayExpenses
        )
    }
    val bestSeller = summary.bestSellingItems.firstOrNull { it.totalSold > 0 }

    // Hitung total lapak yang dikirim pada tanggal yang dipilih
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

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Compact Date Selector Banner (Soft Neumorphic)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .neumorphicSurface(cornerRadius = 16.dp, elevationScale = 0.85f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 3.dp)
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
                        .padding(top = 2.dp, bottom = 8.dp)
                ) {
                    Text(
                        text = strings.summaryTitle,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (deliveredStallsCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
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

                // Baris 1 (2 kartu utama): Total Tagihan Setoran & Untung Bersih
                val extended = LocalExtendedColors.current
                val isProfitPositive = summary.netProfit >= 0.0
                val netProfitColor = if (isProfitPositive) extended.incomeContent else extended.expenseContent
                val netProfitBg = if (isProfitPositive) extended.incomeContainer else extended.expenseContainer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = if (isEnglish) "Total Billable" else "Total Tagihan Setoran",
                        value = FormatUtils.formatRupiah(summary.totalRevenue),
                        subtitle = if (isEnglish) "Net receivable from stalls" else "Hak bersih dari semua lapak",
                        icon = ModernIcons.Coins,
                        iconTint = extended.incomeContent,
                        iconContainerColor = extended.incomeContainer,
                        valueColor = MaterialTheme.colorScheme.primary,
                        accentBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        compact = false,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_card_revenue")
                    )
                    StatCard(
                        title = if (isEnglish) "Net Profit" else "Untung Bersih",
                        value = FormatUtils.formatRupiah(summary.netProfit),
                        subtitle = "HPP ${FormatUtils.formatRupiah(summary.totalCogs)}",
                        icon = ModernIcons.TrendingUp,
                        iconTint = netProfitColor,
                        iconContainerColor = netProfitBg,
                        valueColor = netProfitColor,
                        accentBorderColor = netProfitColor.copy(alpha = 0.28f),
                        compact = false,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_card_net_profit")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Baris 2 (3 kartu kuantitas sejajar): Dikirim, Terjual, Sisa
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeQuantityMiniCard(
                        title = strings.dikirim,
                        value = FormatUtils.formatNumber(summary.totalSent),
                        icon = ModernIcons.TruckOutline,
                        accentColor = extended.infoContent,
                        containerColor = extended.infoContainer,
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_card_remaining")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Baris 3 (2 kartu status bayar): Sudah Diterima (Lunas) & Sisa Tagihan (Belum Bayar)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                    StatCard(
                        title = if (isEnglish) "Unpaid Balance" else "Sisa Tagihan (Belum Bayar)",
                        value = FormatUtils.formatRupiah(summary.totalReceivable),
                        icon = ModernIcons.SalesOutline,
                        iconTint = if (summary.totalReceivable > 0) extended.expenseContent else extended.incomeContent,
                        iconContainerColor = if (summary.totalReceivable > 0) extended.expenseContainer else extended.incomeContainer,
                        valueColor = if (summary.totalReceivable > 0) extended.expenseContent else extended.incomeContent,
                        compact = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_card_receivable")
                    )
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
                            .background(StatusGreen.copy(alpha = 0.10f))
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                    ) {
                        Column {
                            Text(text = strings.terjual, fontSize = 10.5.sp, color = StatusGreen, fontWeight = FontWeight.Medium, maxLines = 1)
                            Text(text = "${deposit.totalSold}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = StatusGreen)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(StatusAmber.copy(alpha = 0.10f))
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                    ) {
                        Column {
                            Text(text = strings.sisa, fontSize = 10.5.sp, color = StatusAmber, fontWeight = FontWeight.Medium, maxLines = 1)
                            Text(text = "${deposit.totalRemaining}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = StatusAmber)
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
                                color = StatusRed
                            )
                            Text(
                                text = FormatUtils.formatRupiah(deposit.remainingBill),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = StatusRed
                            )
                        }
                    } else if (deposit.paymentStatus == PaymentStatus.PAID_IN_FULL) {
                        Text(
                            text = strings.pembayaranLunas,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusGreen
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
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.neumorphicSurface(
            cornerRadius = 15.dp,
            accentBorderColor = accentColor.copy(alpha = 0.22f),
            elevationScale = 0.75f
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            PastelIconContainer(
                icon = icon,
                accentColor = accentColor,
                containerColor = containerColor,
                size = 30.dp,
                iconSize = 15.dp,
                cornerRadius = 9.dp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = title,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

