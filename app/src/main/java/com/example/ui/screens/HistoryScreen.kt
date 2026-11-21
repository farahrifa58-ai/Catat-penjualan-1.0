package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.DepositWithDetails
import com.example.model.ReportSummary
import com.example.model.TranslationHelper
import com.example.ui.components.ModernFilterPill
import com.example.ui.components.ModernIcons
import com.example.ui.components.PastelIconContainer
import com.example.ui.components.PaymentStatusChip
import com.example.ui.components.StatCard
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.viewmodel.MainViewModel
import com.example.util.FormatUtils

enum class HistoryFilter {
    ALL,
    TODAY,
    WEEK,
    MONTH
}

@Composable
fun HistoryScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = TranslationHelper.get(language)
    val isEnglish = language == AppLanguage.ENGLISH
    val allDeposits by viewModel.allDeposits.collectAsStateWithLifecycle()
    val allStalls by viewModel.allStalls.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Riwayat, 1: Laporan
    var searchQuery by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf(HistoryFilter.ALL) }
    var selectedStallId by remember { mutableStateOf<Long?>(null) } // null = Semua Lapak

    val todayIso = FormatUtils.getTodayDateIso()

    val filteredDeposits = remember(allDeposits, filterType, searchQuery, selectedStallId) {
        allDeposits.filter { dep ->
            val matchSearch = searchQuery.isBlank() ||
                    dep.deposit.stallName.contains(searchQuery, ignoreCase = true) ||
                    dep.deposit.date.contains(searchQuery)

            val matchFilter = when (filterType) {
                HistoryFilter.ALL -> true
                HistoryFilter.TODAY -> dep.deposit.date == todayIso
                HistoryFilter.WEEK -> dep.deposit.date >= FormatUtils.shiftDays(todayIso, -7)
                HistoryFilter.MONTH -> dep.deposit.date.take(7) == todayIso.take(7)
            }

            val matchStall = selectedStallId == null || dep.deposit.stallId == selectedStallId

            matchSearch && matchFilter && matchStall
        }
    }

    val reportSummary = remember(filteredDeposits, selectedStallId, strings.lapak) {
        ReportSummary.calculate(filteredDeposits, filterStallId = selectedStallId, defaultStallName = strings.lapak)
    }

    val subtleBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

    Column(modifier = modifier.fillMaxSize()) {
        // Tab Row: [Riwayat Transaksi] | [Laporan Usaha]
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(ModernIcons.HistoryOutline, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = strings.tabRiwayat, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                },
                modifier = Modifier.testTag("tab_history")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(ModernIcons.BarChart3, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = strings.tabLaporan, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                },
                modifier = Modifier.testTag("tab_report")
            )
        }

        // Sleek Rounded-Full Capsule Filter Chips Bar
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(top = 10.dp, bottom = 10.dp)
        ) {
            // Row 1: Stall Filter Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                ModernFilterPill(
                    label = strings.semuaLapak,
                    selected = selectedStallId == null,
                    icon = ModernIcons.Store,
                    onClick = { selectedStallId = null }
                )
                allStalls.forEach { stall ->
                    ModernFilterPill(
                        label = stall.name,
                        selected = selectedStallId == stall.id,
                        icon = ModernIcons.Store,
                        onClick = { selectedStallId = stall.id }
                    )
                }
            }

            // Row 2: Date Filter Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                ModernFilterPill(
                    label = strings.filterSemua,
                    selected = filterType == HistoryFilter.ALL,
                    icon = ModernIcons.Calendar,
                    activeContainerColor = MaterialTheme.colorScheme.secondary,
                    activeContentColor = MaterialTheme.colorScheme.onSecondary,
                    onClick = { filterType = HistoryFilter.ALL }
                )
                ModernFilterPill(
                    label = strings.filterHariIni,
                    selected = filterType == HistoryFilter.TODAY,
                    icon = ModernIcons.Calendar,
                    activeContainerColor = MaterialTheme.colorScheme.secondary,
                    activeContentColor = MaterialTheme.colorScheme.onSecondary,
                    onClick = { filterType = HistoryFilter.TODAY }
                )
                ModernFilterPill(
                    label = strings.filterMingguIni,
                    selected = filterType == HistoryFilter.WEEK,
                    icon = ModernIcons.Calendar,
                    activeContainerColor = MaterialTheme.colorScheme.secondary,
                    activeContentColor = MaterialTheme.colorScheme.onSecondary,
                    onClick = { filterType = HistoryFilter.WEEK }
                )
                ModernFilterPill(
                    label = strings.filterBulanIni,
                    selected = filterType == HistoryFilter.MONTH,
                    icon = ModernIcons.Calendar,
                    activeContainerColor = MaterialTheme.colorScheme.secondary,
                    activeContentColor = MaterialTheme.colorScheme.onSecondary,
                    onClick = { filterType = HistoryFilter.MONTH }
                )
            }
        }

        if (selectedTab == 0) {
            // === TAB 1: RIWAYAT TRANSAKSI ===
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Search Field
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.cariLapak, fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                ModernIcons.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(ModernIcons.XClose, contentDescription = "Clear search", modifier = Modifier.size(17.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_field")
                    )
                }

                if (filteredDeposits.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = subtleBorder,
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp)
                            ) {
                                PastelIconContainer(
                                    icon = ModernIcons.SalesOutline,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    size = 60.dp,
                                    iconSize = 28.dp,
                                    cornerRadius = 16.dp
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = strings.belumAdaRiwayatTransaksi,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = strings.tidakAdaAktivitas,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filteredDeposits, key = { "hist_dep_${it.deposit.id}" }) { dep ->
                        HistoryItemCard(
                            deposit = dep,
                            strings = strings,
                            isEnglish = isEnglish,
                            onClick = { viewModel.selectDepositForDetail(dep) }
                        )
                    }
                }
            }
        } else {
            // === TAB 2: LAPORAN USAHA & MULTI-LAPAK ===
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (selectedStallId != null) {
                                    val sName = allStalls.find { it.id == selectedStallId }?.name ?: ""
                                    "${strings.laporanPrefix} $sName"
                                } else strings.tabLaporan,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.transaksiTerfilterTemplate.format(filteredDeposits.size),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val csv = generateCsvReport(filteredDeposits, strings)
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                    type = "text/plain"
                                }
                                val shareIntent = Intent.createChooser(sendIntent, strings.bagikanLaporan)
                                context.startActivity(shareIntent)
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("report_export_csv_button")
                        ) {
                            Icon(ModernIcons.Share2, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.eksporCsv, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Summary Numbers Grid with Pastel Modern Icons
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard(
                            title = strings.totalDikirim,
                            value = "${reportSummary.totalSent} ${strings.itemUnit}",
                            icon = ModernIcons.TruckOutline,
                            iconTint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = strings.totalTerjual,
                            value = "${reportSummary.totalSold} ${strings.itemUnit}",
                            icon = ModernIcons.ShoppingBag,
                            iconTint = StatusGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard(
                            title = strings.totalOmzet,
                            value = FormatUtils.formatRupiah(reportSummary.totalRevenue),
                            icon = ModernIcons.Coins,
                            iconTint = StatusGreen,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = strings.totalUangDiterima,
                            value = FormatUtils.formatRupiah(reportSummary.totalCashReceived),
                            icon = ModernIcons.Wallet,
                            iconTint = StatusBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard(
                            title = strings.sisaPiutang,
                            value = FormatUtils.formatRupiah(reportSummary.totalReceivable),
                            icon = ModernIcons.SalesOutline,
                            iconTint = if (reportSummary.totalReceivable > 0) StatusRed else StatusGreen,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = strings.makananRusak,
                            value = "${reportSummary.totalDamaged} ${strings.itemUnit}",
                            icon = ModernIcons.AlertTriangle,
                            iconTint = StatusAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Performance Breakdown Per Lapak
                if (reportSummary.stallPerformances.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.laporanPerLapak,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    items(reportSummary.stallPerformances, key = { "stall_perf_${it.stallName}" }) { stallPerf ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = subtleBorder,
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        PastelIconContainer(
                                            icon = ModernIcons.Store,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            size = 38.dp,
                                            iconSize = 19.dp,
                                            cornerRadius = 11.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = stallPerf.stallName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Text(
                                        text = FormatUtils.formatRupiah(stallPerf.revenue),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = StatusGreen
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${strings.kirimSingkat}: ${stallPerf.totalSent} • ${strings.jualSingkat}: ${stallPerf.totalSold} • ${strings.sisa}: ${stallPerf.totalRemaining}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (stallPerf.receivable > 0) {
                                        Text(
                                            text = "${strings.sisaPiutang}: ${FormatUtils.formatRupiah(stallPerf.receivable)}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = StatusRed
                                        )
                                    } else {
                                        Text(
                                            text = strings.statusLunas,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = StatusGreen
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${strings.menuTerlarisPerLapak}: ${stallPerf.topMenuName}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Sales Trend Chart
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = subtleBorder,
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = strings.grafikPenjualan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            if (reportSummary.dailyTrends.isEmpty()) {
                                Text(
                                    text = strings.belumAdaPenjualan,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                val trends = reportSummary.dailyTrends
                                val maxRev = trends.maxOfOrNull { it.revenue }?.coerceAtLeast(1.0) ?: 1.0

                                Column {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        val barCount = trends.size
                                        val totalWidth = size.width
                                        val totalHeight = size.height
                                        val slotWidth = totalWidth / barCount
                                        val barWidth = (slotWidth * 0.45f).coerceAtMost(40f)

                                        trends.forEachIndexed { i, t ->
                                            val fraction = (t.revenue / maxRev).toFloat()
                                            val barHeight = (fraction * (totalHeight - 20f)).coerceAtLeast(6f)
                                            val left = i * slotWidth + (slotWidth - barWidth) / 2
                                            val top = totalHeight - barHeight

                                            drawRoundRect(
                                                color = Color(0xFF1F7A46),
                                                topLeft = Offset(left, top),
                                                size = Size(barWidth, barHeight),
                                                cornerRadius = CornerRadius(8f, 8f)
                                            )
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp)
                                    ) {
                                        trends.forEach {
                                            Text(
                                                text = it.displayLabel,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Best Selling Foods
                item {
                    Text(
                        text = strings.menuTerlaris,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                items(reportSummary.bestSellingItems.take(5)) { perf ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = subtleBorder,
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = perf.menuName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${strings.totalTerjual}: ${perf.totalSold} ${strings.itemUnit} • ${strings.totalOmzet}: ${FormatUtils.formatRupiah(perf.revenue)}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${perf.totalSold}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = StatusGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryItemCard(
    deposit: DepositWithDetails,
    strings: com.example.model.AppStrings,
    isEnglish: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_item_card_${deposit.deposit.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    PastelIconContainer(
                        icon = if (deposit.isHoliday) ModernIcons.UmbrellaHoliday else ModernIcons.Store,
                        accentColor = if (deposit.isHoliday) StatusAmber else MaterialTheme.colorScheme.primary,
                        size = 40.dp,
                        iconSize = 19.dp,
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                ModernIcons.Calendar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = FormatUtils.formatDateDisplay(deposit.deposit.date, isEnglish),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
                            strings.lapakLiburHistoryNoDeposit
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(12.dp))

                // 3-Column Pill Box: Kirim | Terjual | Sisa
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(vertical = 7.dp, horizontal = 4.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = strings.kirimSingkat, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "${deposit.totalSent}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StatusGreen.copy(alpha = 0.11f))
                            .padding(vertical = 7.dp, horizontal = 4.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = strings.terjual, fontSize = 10.sp, color = StatusGreen, fontWeight = FontWeight.SemiBold)
                            Text(text = "${deposit.totalSold}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = StatusGreen)
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StatusAmber.copy(alpha = 0.12f))
                            .padding(vertical = 7.dp, horizontal = 4.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = strings.sisa, fontSize = 10.sp, color = StatusAmber, fontWeight = FontWeight.SemiBold)
                            Text(text = "${deposit.totalRemaining}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = StatusAmber)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Financial Summary Bar & Arrow
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.tagihanLabel}: ${FormatUtils.formatRupiah(deposit.totalBill)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${strings.dibayarPrefix} ${FormatUtils.formatRupiah(deposit.totalPaid)}" +
                                    if (deposit.remainingBill > 0) " • ${strings.sisaPiutang}: ${FormatUtils.formatRupiah(deposit.remainingBill)}" else " • ${strings.statusLunas}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (deposit.remainingBill > 0) StatusRed else StatusGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = strings.detailLabel, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = ModernIcons.ChevronRight,
                            contentDescription = strings.detailLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

fun generateCsvReport(deposits: List<DepositWithDetails>, strings: AppStrings): String {
    val sb = StringBuilder()
    sb.append(strings.csvHeader)
    deposits.forEach { d ->
        val statusLabel = when {
            d.isHoliday -> strings.lapakLiburLabel
            d.paymentStatus == com.example.model.PaymentStatus.PAID_IN_FULL -> strings.statusLunas
            d.paymentStatus == com.example.model.PaymentStatus.PARTIALLY_PAID -> strings.statusDibayarSebagian
            else -> strings.statusBelumLunas
        }
        sb.append("${d.deposit.date},")
        sb.append("\"${d.deposit.stallName.replace("\"", "\"\"")}\",")
        sb.append("${d.totalSent},")
        sb.append("${d.totalSold},")
        sb.append("${d.totalRemaining},")
        sb.append("${d.totalBill.toLong()},")
        sb.append("${d.totalPaid.toLong()},")
        sb.append("$statusLabel\n")
    }
    return sb.toString()
}
