package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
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

    // Calculate summary statistics for the selected date
    val summary = ReportSummary.calculate(todayDeposits, defaultStallName = strings.lapak)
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

    // Hitung total HPP (modal produk yang dikirim) pada tanggal yang dipilih
    val totalHpp = remember(todayDeposits, allMenuItems) {
        val menuMap = allMenuItems.associateBy { it.id }
        val menuNameMap = allMenuItems.associateBy { it.name.trim().lowercase() }
        todayDeposits.sumOf { d ->
            d.items.sumOf { item ->
                val h = (item.menuId?.let { menuMap[it]?.hpp }
                    ?: menuNameMap[item.menuName.trim().lowercase()]?.hpp) ?: 0.0
                item.quantitySent * h
            }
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

    val subtleBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // 1. Date Selector Banner
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = subtleBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = { viewModel.shiftSelectedDate(-1) },
                        modifier = Modifier.testTag("date_prev_button")
                    ) {
                        Icon(
                            imageVector = ModernIcons.ChevronLeft,
                            contentDescription = "Previous Day",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { datePickerDialog.show() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Calendar,
                            contentDescription = "Select Date",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = FormatUtils.formatDateDisplay(selectedDate, isEnglish),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (selectedDate == FormatUtils.getTodayDateIso()) {
                                Text(
                                    text = strings.hariIni,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { viewModel.shiftSelectedDate(1) },
                        modifier = Modifier.testTag("date_next_button")
                    ) {
                        Icon(
                            imageVector = ModernIcons.ChevronRight,
                            contentDescription = "Next Day",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // 2. Summary Grid (Ringkasan Usaha)
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = strings.summaryTitle,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(vertical = 6.dp)
                )

                // Row 1: Lapak Dikirim & Total Makanan Dikirim
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = strings.totalLapakDikirim,
                        value = "$deliveredStallsCount ${strings.lapakUnit}",
                        icon = ModernIcons.Store,
                        iconTint = Color(0xFF6D28D9),
                        modifier = Modifier.weight(1f).testTag("stat_card_stalls_delivered")
                    )
                    StatCard(
                        title = strings.totalDikirim,
                        value = FormatUtils.formatNumber(summary.totalSent),
                        icon = ModernIcons.TruckOutline,
                        iconTint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f).testTag("stat_card_sent")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Row 2: Total Terjual & Total Sisa
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = strings.totalTerjual,
                        value = FormatUtils.formatNumber(summary.totalSold),
                        icon = ModernIcons.ShoppingBag,
                        iconTint = StatusGreen,
                        modifier = Modifier.weight(1f).testTag("stat_card_sold")
                    )
                    StatCard(
                        title = strings.totalSisa,
                        value = FormatUtils.formatNumber(summary.totalRemaining),
                        icon = ModernIcons.AlertTriangle,
                        iconTint = StatusAmber,
                        modifier = Modifier.weight(1f).testTag("stat_card_remaining")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Row 3: Total HPP (Modal) & Total Omzet (Pendapatan)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = strings.totalHpp,
                        value = FormatUtils.formatRupiah(totalHpp),
                        icon = ModernIcons.PackageBox,
                        iconTint = Color(0xFF0F766E),
                        modifier = Modifier.weight(1f).testTag("stat_card_hpp")
                    )
                    StatCard(
                        title = strings.totalOmzet,
                        value = FormatUtils.formatRupiah(summary.totalRevenue),
                        icon = ModernIcons.Coins,
                        iconTint = StatusGreen,
                        modifier = Modifier.weight(1f).testTag("stat_card_revenue")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Row 4: Total Uang Diterima & Sisa Tagihan Lapak
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = strings.totalUangDiterima,
                        value = FormatUtils.formatRupiah(summary.totalCashReceived),
                        icon = ModernIcons.Wallet,
                        iconTint = StatusBlue,
                        modifier = Modifier.weight(1f).testTag("stat_card_cash")
                    )
                    StatCard(
                        title = strings.sisaTagihanLapak,
                        value = FormatUtils.formatRupiah(summary.totalReceivable),
                        icon = ModernIcons.SalesOutline,
                        iconTint = if (summary.totalReceivable > 0) StatusAmber else StatusGreen,
                        modifier = Modifier.weight(1f).testTag("stat_card_receivable")
                    )
                }
            }
        }

        // 3. Quick Action Primary CTA (Catat Setoran Baru — single clean plus icon, gradient, scale-95)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                ModernPrimaryButton(
                    text = strings.buatSetoranPertama,
                    icon = ModernIcons.Plus,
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
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${strings.setoranHariIni} (${todayDeposits.size})",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (todayDeposits.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = subtleBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp)
                    ) {
                        PastelIconContainer(
                            icon = ModernIcons.TruckOutline,
                            accentColor = MaterialTheme.colorScheme.primary,
                            size = 56.dp,
                            iconSize = 26.dp,
                            cornerRadius = 16.dp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.belumAdaSetoranHariIni,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = { viewModel.navigateTo(ScreenDestination.SETORAN) },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.Plus,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.catatSetoran, fontWeight = FontWeight.SemiBold)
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
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        // 5. Menu Paling Laris Hari Ini
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = strings.menuTerlaris,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = subtleBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (bestSeller != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            PastelIconContainer(
                                icon = LucideUtensilsCrossedIcon,
                                accentColor = MaterialTheme.colorScheme.primary,
                                size = 46.dp,
                                iconSize = 22.dp,
                                cornerRadius = 14.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bestSeller.menuName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${strings.totalTerjual}: ${bestSeller.totalSold} • ${strings.totalOmzet}: ${FormatUtils.formatRupiah(bestSeller.revenue)}",
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Text(
                            text = strings.belumAdaPenjualan,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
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
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = strings.aktivitasTerakhir,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = subtleBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val recentDeposits = allDeposits.take(3)
                    if (recentDeposits.isEmpty()) {
                        Text(
                            text = strings.tidakAdaAktivitas,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        Column(modifier = Modifier.padding(12.dp)) {
                            recentDeposits.forEachIndexed { index, dep ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewModel.selectDepositForDetail(dep) }
                                        .padding(vertical = 8.dp, horizontal = 6.dp)
                                ) {
                                    PastelIconContainer(
                                        icon = ModernIcons.SalesOutline,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        size = 36.dp,
                                        iconSize = 17.dp,
                                        cornerRadius = 11.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (dep.deposit.stallName.isNotBlank()) dep.deposit.stallName else strings.setoranLapakDefault,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${FormatUtils.formatShortDate(dep.deposit.date, isEnglish)} • ${dep.totalSent} ${strings.itemUnit} • ${FormatUtils.formatRupiah(dep.totalBill)}",
                                            fontSize = 12.sp,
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
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (index < recentDeposits.size - 1) {
                                    Spacer(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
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
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("deposit_item_${deposit.deposit.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                        size = 40.dp,
                        iconSize = 20.dp,
                        cornerRadius = 12.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (deposit.deposit.stallName.isNotBlank()) deposit.deposit.stallName else strings.setoranLapakDefault,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = FormatUtils.formatDateDisplay(deposit.deposit.date, isEnglish),
                            fontSize = 12.sp,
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
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = strings.liburBadge,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusAmber
                        )
                    }
                } else {
                    PaymentStatusChip(status = deposit.paymentStatus, strings = strings)
                }
            }

            if (deposit.isHoliday) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StatusAmber.copy(alpha = 0.1f))
                        .padding(12.dp)
                ) {
                    Icon(
                        imageVector = ModernIcons.UmbrellaHoliday,
                        contentDescription = null,
                        tint = StatusAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (deposit.deposit.notes.isNotBlank() && deposit.deposit.notes != "Lapak Libur" && deposit.deposit.notes != "Stall Closed") {
                            "${strings.lapakLiburLabel}: \"${deposit.deposit.notes}\""
                        } else {
                            strings.lapakLiburNoDelivery
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(12.dp))

                // Stat pills row: Dikirim, Terjual, Sisa
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Column {
                            Text(text = strings.dikirim, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "${deposit.totalSent}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StatusGreen.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Column {
                            Text(text = strings.terjual, fontSize = 11.sp, color = StatusGreen, fontWeight = FontWeight.Medium)
                            Text(text = "${deposit.totalSold}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = StatusGreen)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StatusAmber.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Column {
                            Text(text = strings.sisa, fontSize = 11.sp, color = StatusAmber, fontWeight = FontWeight.Medium)
                            Text(text = "${deposit.totalRemaining}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = StatusAmber)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Financial Summary
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = strings.totalTagihanLapak,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtils.formatRupiah(deposit.totalBill),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (deposit.remainingBill > 0) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = strings.sisaTagihanLapak,
                                fontSize = 11.sp,
                                color = StatusRed
                            )
                            Text(
                                text = FormatUtils.formatRupiah(deposit.remainingBill),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = StatusRed
                            )
                        }
                    } else if (deposit.paymentStatus == PaymentStatus.PAID_IN_FULL) {
                        Text(
                            text = strings.pembayaranLunas,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusGreen
                        )
                    }
                }

                // Action button
                if (!deposit.isSaleRecorded) {
                    Spacer(modifier = Modifier.height(12.dp))
                    ModernPrimaryButton(
                        text = strings.inputHasilPenjualan,
                        icon = ModernIcons.SalesOutline,
                        onClick = onRecordSalesClick,
                        height = 42.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
