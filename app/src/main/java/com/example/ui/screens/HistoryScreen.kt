package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.util.ReportExportFormat
import com.example.util.ReportExportHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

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
    val allMenuItems by viewModel.allMenuItems.collectAsStateWithLifecycle()
    val allExpenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val businessProfile by viewModel.businessProfile.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Riwayat, 1: Laporan
    var searchQuery by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf(HistoryFilter.ALL) }
    var selectedStallId by remember { mutableStateOf<Long?>(null) } // null = Semua Lapak
    val initialCal = remember { Calendar.getInstance() }
    var selectedYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH) + 1) } // 1..12
    var showMonthYearPicker by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var pendingSafExport by remember { mutableStateOf<Pair<File, ReportExportFormat>?>(null) }

    val selectedYearMonth = remember(selectedYear, selectedMonth) {
        String.format(Locale.US, "%04d-%02d", selectedYear, selectedMonth)
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { targetUri: Uri? ->
        val pending = pendingSafExport
        if (targetUri != null && pending != null) {
            val ok = ReportExportHelper.copyFileToUri(context, pending.first, targetUri)
            if (ok) {
                viewModel.emitMessage("${strings.laporanTersimpanPrefix} ${pending.first.name}")
            } else {
                viewModel.emitMessage(strings.gagalMembuatLaporan)
            }
        }
        pendingSafExport = null
    }

    val todayIso = FormatUtils.getTodayDateIso()

    val filteredDeposits = remember(allDeposits, filterType, searchQuery, selectedStallId, todayIso, selectedYearMonth) {
        allDeposits.filter { dep ->
            val matchSearch = searchQuery.isBlank() ||
                    dep.deposit.stallName.contains(searchQuery, ignoreCase = true) ||
                    dep.deposit.date.contains(searchQuery)

            val matchFilter = when (filterType) {
                HistoryFilter.ALL -> true
                HistoryFilter.TODAY -> dep.deposit.date == todayIso
                HistoryFilter.WEEK -> dep.deposit.date >= FormatUtils.shiftDays(todayIso, -7)
                HistoryFilter.MONTH -> dep.deposit.date.take(7) == selectedYearMonth
            }

            val matchStall = selectedStallId == null || dep.deposit.stallId == selectedStallId

            matchSearch && matchFilter && matchStall
        }
    }

    val filteredExpenses = remember(allExpenses, filterType, todayIso, selectedYearMonth) {
        allExpenses.filter { exp ->
            when (filterType) {
                HistoryFilter.ALL -> true
                HistoryFilter.TODAY -> exp.date == todayIso
                HistoryFilter.WEEK -> exp.date >= FormatUtils.shiftDays(todayIso, -7)
                HistoryFilter.MONTH -> exp.date.take(7) == selectedYearMonth
            }
        }
    }

    val reportSummary = remember(
        filteredDeposits,
        selectedStallId,
        strings.lapak,
        allMenuItems,
        filteredExpenses
    ) {
        ReportSummary.calculate(
            deposits = filteredDeposits,
            filterStallId = selectedStallId,
            defaultStallName = strings.lapak,
            menuItems = allMenuItems,
            expenses = filteredExpenses
        )
    }

    val monthYearDisplay = remember(selectedYear, selectedMonth, isEnglish) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, (selectedMonth - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val locale = if (isEnglish) Locale.ENGLISH else Locale("id", "ID")
        SimpleDateFormat("MMM yyyy", locale).format(c.time)
    }

    val periodLabel = when (filterType) {
        HistoryFilter.ALL -> strings.filterSemua
        HistoryFilter.TODAY -> strings.filterHariIni
        HistoryFilter.WEEK -> strings.filterMingguIni
        HistoryFilter.MONTH -> monthYearDisplay
    }
    val stallFilterLabel = selectedStallId?.let { id ->
        allStalls.find { it.id == id }?.name
    } ?: strings.semuaLapak

    fun handleExport(
        format: ReportExportFormat,
        shareDirectly: Boolean,
        alsoSaveDownloads: Boolean = false
    ) {
        try {
            val file = ReportExportHelper.generateReportFile(
                context = context,
                format = format,
                businessProfile = businessProfile,
                periodLabel = periodLabel,
                stallFilterLabel = stallFilterLabel,
                summary = reportSummary,
                deposits = filteredDeposits,
                expenses = filteredExpenses,
                strings = strings,
                isEnglish = isEnglish
            )
            if (alsoSaveDownloads && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ReportExportHelper.saveReportToMediaStoreQPlus(context, file, format)
            }
            if (shareDirectly) {
                showExportDialog = false
                ReportExportHelper.shareReportFile(
                    context = context,
                    file = file,
                    format = format,
                    businessProfile = businessProfile,
                    periodLabel = periodLabel,
                    summary = reportSummary,
                    strings = strings
                )
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val savedUri = ReportExportHelper.saveReportToMediaStoreQPlus(context, file, format)
                    showExportDialog = false
                    if (savedUri != null) {
                        viewModel.emitMessage("${strings.laporanTersimpanPrefix} ${file.name}")
                    } else {
                        viewModel.emitMessage(strings.gagalMembuatLaporan)
                    }
                } else {
                    showExportDialog = false
                    pendingSafExport = file to format
                    createDocumentLauncher.launch(file.name)
                }
            }
        } catch (_: Exception) {
            showExportDialog = false
            viewModel.emitMessage(strings.gagalMembuatLaporan)
        }
    }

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
                        Icon(ModernIcons.HistoryOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = strings.tabRiwayat, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                },
                modifier = Modifier.testTag("tab_history")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(ModernIcons.BarChart3, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = strings.tabLaporan, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                },
                modifier = Modifier.testTag("tab_report")
            )
        }

        // Sleek Soft Neumorphic Filter Chips Bar (generous vertical separation)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(top = 10.dp, bottom = 10.dp)
        ) {
            // Row 1: Stall Filter Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 3.dp)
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

            // Row 2: Date Filter Pills (Semua, Hari Ini, 7 Hari Terakhir, Ikon Kalender Pilih Bulan & Tahun)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 3.dp)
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
                    label = if (filterType == HistoryFilter.MONTH) monthYearDisplay else if (isEnglish) "Month & Year" else "Pilih Bulan",
                    selected = filterType == HistoryFilter.MONTH,
                    icon = ModernIcons.Calendar,
                    activeContainerColor = MaterialTheme.colorScheme.secondary,
                    activeContentColor = MaterialTheme.colorScheme.onSecondary,
                    onClick = {
                        filterType = HistoryFilter.MONTH
                        showMonthYearPicker = true
                    },
                    modifier = Modifier.testTag("filter_month_year")
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (filterType == HistoryFilter.MONTH) MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        )
                        .border(
                            1.dp,
                            if (filterType == HistoryFilter.MONTH) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            filterType = HistoryFilter.MONTH
                            showMonthYearPicker = true
                        }
                        .testTag("filter_calendar_picker_button")
                ) {
                    Icon(
                        imageVector = ModernIcons.Calendar,
                        contentDescription = if (isEnglish) "Pick Month & Year" else "Pilih Bulan & Tahun",
                        tint = if (filterType == HistoryFilter.MONTH) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (selectedTab == 0) {
            // === TAB 1: RIWAYAT TRANSAKSI ===
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                modifier = Modifier.size(18.dp)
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
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .neumorphicSurface(cornerRadius = 16.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp)
                            ) {
                                PastelIconContainer(
                                    icon = ModernIcons.SalesOutline,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    size = 54.dp,
                                    iconSize = 25.dp,
                                    cornerRadius = 15.dp
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = strings.belumAdaRiwayatTransaksi,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.tidakAdaAktivitas,
                                    fontSize = 12.5.sp,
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
            // === TAB 2: LAPORAN USAHA & MULTI-LAPAK + 3-FORMAT DOWNLOAD/SHARE ===
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.transaksiTerfilterTemplate.format(filteredDeposits.size),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            onClick = { showExportDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("report_export_menu_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Download,
                                    contentDescription = strings.unduhDanBagikan,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.unduhDanBagikan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }

                // Direct 1-Tap Action Row: Cetak PDF (A4) & Ekspor Excel (.xlsx) wired to Period Filter
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                handleExport(
                                    format = ReportExportFormat.PDF,
                                    shareDirectly = true,
                                    alsoSaveDownloads = true
                                )
                            },
                            shape = RoundedCornerShape(13.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFDC2626),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("report_quick_pdf_button")
                        ) {
                            Icon(
                                imageVector = ModernIcons.FileText,
                                contentDescription = if (isEnglish) "Print PDF" else "Cetak PDF",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isEnglish) "Print PDF (A4)" else "Cetak PDF",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = {
                                handleExport(
                                    format = ReportExportFormat.XLSX,
                                    shareDirectly = true,
                                    alsoSaveDownloads = true
                                )
                            },
                            shape = RoundedCornerShape(13.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StatusGreen,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("report_quick_xlsx_button")
                        ) {
                            Icon(
                                imageVector = ModernIcons.FileSpreadsheet,
                                contentDescription = if (isEnglish) "Export Excel" else "Ekspor Excel",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isEnglish) "Export Excel" else "Ekspor Excel",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Quick Promo Poster Generator Button inside Laporan Usaha
                item {
                    val extended = LocalExtendedColors.current
                    Card(
                        onClick = { viewModel.navigateTo(ScreenDestination.POSTER_PROMOSI) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .neumorphicSurface(
                                cornerRadius = 14.dp,
                                accentBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                elevationScale = 0.7f
                            )
                            .testTag("report_create_poster_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 13.dp, vertical = 10.dp)
                        ) {
                            PastelIconContainer(
                                icon = Icons.Outlined.AutoAwesome,
                                accentColor = extended.incomeContent,
                                containerColor = extended.incomeContainer,
                                size = 36.dp,
                                iconSize = 18.dp,
                                cornerRadius = 10.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEnglish) "Create Promo Poster" else "Buat Poster Promosi",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isEnglish) "Auto-generate ready-to-share daily menu poster" else "1 klik jadi poster daftar menu & lapak hari ini",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = ModernIcons.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Summary Numbers Grid (Zero-truncation StatCards: Omzet Kotor, Komisi Lapak, Tagihan, Diterima, Modal HPP, Pengeluaran)
                item {
                    val extended = LocalExtendedColors.current
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard(
                            title = if (isEnglish) "Gross Sales" else "Omzet Kotor",
                            value = FormatUtils.formatRupiah(reportSummary.totalGrossConsumerRevenue),
                            icon = ModernIcons.Coins,
                            iconTint = extended.incomeContent,
                            iconContainerColor = extended.incomeContainer,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = if (isEnglish) "Stall Commission" else "Komisi Lapak",
                            value = FormatUtils.formatRupiah(reportSummary.totalCommission),
                            icon = ModernIcons.Store,
                            iconTint = extended.warningContent,
                            iconContainerColor = extended.warningContainer,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    val extended = LocalExtendedColors.current
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard(
                            title = if (isEnglish) "Deposit Bill" else "Total Tagihan",
                            value = FormatUtils.formatRupiah(reportSummary.totalRevenue),
                            icon = ModernIcons.ReceiptText,
                            iconTint = extended.incomeContent,
                            iconContainerColor = extended.incomeContainer,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = strings.totalUangDiterima,
                            value = FormatUtils.formatRupiah(reportSummary.totalCashReceived),
                            icon = ModernIcons.Wallet,
                            iconTint = extended.infoContent,
                            iconContainerColor = extended.infoContainer,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    val extended = LocalExtendedColors.current
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard(
                            title = if (isEnglish) "COGS Capital" else "Modal HPP",
                            value = FormatUtils.formatRupiah(reportSummary.totalCogs),
                            icon = ModernIcons.PackageBox,
                            iconTint = extended.infoContent,
                            iconContainerColor = extended.infoContainer,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = strings.totalPengeluaranLabel,
                            value = FormatUtils.formatRupiah(reportSummary.totalExpenses),
                            icon = ModernIcons.WalletCards,
                            iconTint = extended.expenseContent,
                            iconContainerColor = extended.expenseContainer,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    val extended = LocalExtendedColors.current
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard(
                            title = strings.totalDikirim,
                            value = "${reportSummary.totalSent} ${strings.itemUnit}",
                            icon = ModernIcons.TruckOutline,
                            iconTint = extended.infoContent,
                            iconContainerColor = extended.infoContainer,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = strings.totalTerjual,
                            value = "${reportSummary.totalSold} ${strings.itemUnit}",
                            icon = ModernIcons.ShoppingBag,
                            iconTint = extended.incomeContent,
                            iconContainerColor = extended.incomeContainer,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    val extended = LocalExtendedColors.current
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard(
                            title = strings.sisaPiutang,
                            value = FormatUtils.formatRupiah(reportSummary.totalReceivable),
                            icon = ModernIcons.SalesOutline,
                            iconTint = if (reportSummary.totalReceivable > 0) extended.expenseContent else extended.incomeContent,
                            iconContainerColor = if (reportSummary.totalReceivable > 0) extended.expenseContainer else extended.incomeContainer,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = if (isEnglish) "Damaged / Return" else "Rusak / Retur",
                            value = "${reportSummary.totalDamaged} ${strings.itemUnit}",
                            icon = ModernIcons.AlertTriangle,
                            iconTint = extended.expenseContent,
                            iconContainerColor = extended.expenseContainer,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Net Profit Highlighted Card — natural wrap_content height, crisp big nominal, wrapping formula
                item {
                    val extended = LocalExtendedColors.current
                    val isPositive = reportSummary.netProfit >= 0
                    val netAccent = if (isPositive) extended.incomeContent else extended.expenseContent
                    val netBg = if (isPositive) extended.incomeContainer else extended.expenseContainer
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .neumorphicSurface(
                                cornerRadius = 16.dp,
                                accentBorderColor = netAccent.copy(alpha = 0.35f)
                            )
                            .testTag("report_net_profit_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                PastelIconContainer(
                                    icon = ModernIcons.TrendingUp,
                                    accentColor = netAccent,
                                    containerColor = netBg,
                                    size = 42.dp,
                                    iconSize = 21.dp,
                                    cornerRadius = 12.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.labaBersihLabel,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = FormatUtils.formatRupiah(reportSummary.netProfit),
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = netAccent,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = strings.rumusLabaBersihHint,
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        softWrap = true
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(extended.incomeContainer.copy(alpha = 0.55f))
                                        .padding(horizontal = 8.dp, vertical = 7.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = strings.labaKotorLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            softWrap = true,
                                            overflow = TextOverflow.Clip
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = FormatUtils.formatRupiah(reportSummary.grossProfit),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = extended.incomeContent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(extended.warningContainer.copy(alpha = 0.65f))
                                        .padding(horizontal = 8.dp, vertical = 7.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = strings.totalBiayaOperasionalLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = extended.warningContent,
                                            maxLines = 2,
                                            softWrap = true,
                                            overflow = TextOverflow.Clip
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = FormatUtils.formatRupiah(reportSummary.totalOperationalExpense),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = extended.warningContent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(extended.expenseContainer.copy(alpha = 0.65f))
                                        .padding(horizontal = 8.dp, vertical = 7.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = strings.totalModalBahanLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = extended.expenseContent,
                                            maxLines = 2,
                                            softWrap = true,
                                            overflow = TextOverflow.Clip
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = FormatUtils.formatRupiah(reportSummary.totalCapitalExpense),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = extended.expenseContent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Performance Breakdown Per Lapak
                if (reportSummary.stallPerformances.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = strings.laporanPerLapak,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    items(reportSummary.stallPerformances, key = { "stall_perf_${it.stallName}" }) { stallPerf ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .neumorphicSurface(cornerRadius = 16.dp, elevationScale = 0.8f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        PastelIconContainer(
                                            icon = ModernIcons.Store,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            size = 34.dp,
                                            iconSize = 17.dp,
                                            cornerRadius = 10.dp
                                        )
                                        Spacer(modifier = Modifier.width(9.dp))
                                        Text(
                                            text = stallPerf.stallName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Text(
                                        text = FormatUtils.formatRupiah(stallPerf.revenue),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = StatusGreen
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${strings.kirimSingkat}: ${stallPerf.totalSent} • ${strings.jualSingkat}: ${stallPerf.totalSold} • ${strings.sisa}: ${stallPerf.totalRemaining}",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (stallPerf.receivable > 0) {
                                        Text(
                                            text = "${strings.sisaPiutang}: ${FormatUtils.formatRupiah(stallPerf.receivable)}",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = StatusRed
                                        )
                                    } else {
                                        Text(
                                            text = strings.statusLunas,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = StatusGreen
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${strings.menuTerlarisPerLapak}: ${stallPerf.topMenuName}",
                                    fontSize = 11.5.sp,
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
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .neumorphicSurface(cornerRadius = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = strings.grafikPenjualan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            if (reportSummary.dailyTrends.isEmpty()) {
                                Text(
                                    text = strings.belumAdaPenjualan,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                val trends = reportSummary.dailyTrends
                                val maxRev = trends.maxOfOrNull { it.revenue }?.coerceAtLeast(1.0) ?: 1.0
                                val barColor = MaterialTheme.colorScheme.primary

                                Column {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(130.dp)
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
                                                color = barColor,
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
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                items(reportSummary.bestSellingItems.take(5)) { perf ->
                    Card(
                        shape = RoundedCornerShape(15.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .neumorphicSurface(cornerRadius = 15.dp, elevationScale = 0.75f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = perf.menuName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${strings.totalTerjual}: ${perf.totalSold} ${strings.itemUnit} • ${strings.totalOmzet}: ${FormatUtils.formatRupiah(perf.revenue)}",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${perf.totalSold}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = StatusGreen
                            )
                        }
                    }
                }
            }
        }
    }

    // 3-Format Download & Share Modal Dialog (PDF, Excel .xlsx, Image .png)
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = {
                Text(
                    text = strings.pilihFormatLaporan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.pilihFormatLaporanDesc,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    ExportFormatOptionCard(
                        title = strings.formatPdfJudul,
                        subtitle = strings.formatPdfDesc,
                        icon = ModernIcons.FileText,
                        accentColor = Color(0xFFDC2626),
                        saveLabel = strings.simpanKePerangkat,
                        shareLabel = strings.bagikanSekarang,
                        onSave = { handleExport(ReportExportFormat.PDF, shareDirectly = false) },
                        onShare = { handleExport(ReportExportFormat.PDF, shareDirectly = true) },
                        testTagPrefix = "export_pdf"
                    )

                    ExportFormatOptionCard(
                        title = strings.formatExcelJudul,
                        subtitle = strings.formatExcelDesc,
                        icon = ModernIcons.FileSpreadsheet,
                        accentColor = StatusGreen,
                        saveLabel = strings.simpanKePerangkat,
                        shareLabel = strings.bagikanSekarang,
                        onSave = { handleExport(ReportExportFormat.XLSX, shareDirectly = false) },
                        onShare = { handleExport(ReportExportFormat.XLSX, shareDirectly = true) },
                        testTagPrefix = "export_xlsx"
                    )

                    ExportFormatOptionCard(
                        title = strings.formatGambarJudul,
                        subtitle = strings.formatGambarDesc,
                        icon = ModernIcons.ImageDown,
                        accentColor = StatusBlue,
                        saveLabel = strings.simpanKePerangkat,
                        shareLabel = strings.bagikanSekarang,
                        onSave = { handleExport(ReportExportFormat.PNG, shareDirectly = false) },
                        onShare = { handleExport(ReportExportFormat.PNG, shareDirectly = true) },
                        testTagPrefix = "export_png"
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text(strings.tutup)
                }
            }
        )
    }

    if (showMonthYearPicker) {
        MonthYearPickerDialog(
            initialYear = selectedYear,
            initialMonth = selectedMonth,
            isEnglish = isEnglish,
            strings = strings,
            onDismiss = { showMonthYearPicker = false },
            onApply = { year, month ->
                selectedYear = year
                selectedMonth = month
                filterType = HistoryFilter.MONTH
                showMonthYearPicker = false
            }
        )
    }
}

@Composable
private fun MonthYearPickerDialog(
    initialYear: Int,
    initialMonth: Int,
    isEnglish: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onApply: (year: Int, month: Int) -> Unit
) {
    var pickedYear by remember(initialYear) { mutableIntStateOf(initialYear) }
    var pickedMonth by remember(initialMonth) { mutableIntStateOf(initialMonth) }
    val monthNames = remember(isEnglish) {
        if (isEnglish) {
            listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        } else {
            listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEnglish) "Select Month & Year" else "Pilih Bulan & Tahun",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Year selector row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    IconButton(onClick = { pickedYear -= 1 }) {
                        Icon(ModernIcons.ChevronLeft, contentDescription = "Previous year")
                    }
                    Text(
                        text = pickedYear.toString(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = { pickedYear += 1 }) {
                        Icon(ModernIcons.ChevronRight, contentDescription = "Next year")
                    }
                }

                // 3x4 Month Grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in 0 until 4) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (col in 0 until 3) {
                                val monthNum = row * 3 + col + 1
                                val selected = pickedMonth == monthNum
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { pickedMonth = monthNum }
                                        .testTag("month_picker_$monthNum")
                                ) {
                                    Text(
                                        text = monthNames[monthNum - 1],
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(pickedYear, pickedMonth) },
                modifier = Modifier.testTag("month_picker_apply_button")
            ) {
                Text(if (isEnglish) "Apply" else "Terapkan")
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
private fun ExportFormatOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    saveLabel: String,
    shareLabel: String,
    onSave: () -> Unit,
    onShare: () -> Unit,
    testTagPrefix: String
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .neumorphicSurface(cornerRadius = 14.dp, elevationScale = 0.65f)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PastelIconContainer(
                    icon = icon,
                    accentColor = accentColor,
                    size = 36.dp,
                    iconSize = 18.dp,
                    cornerRadius = 10.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onSave,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .testTag("${testTagPrefix}_save")
                ) {
                    Icon(ModernIcons.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(saveLabel, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onShare,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .testTag("${testTagPrefix}_share")
                ) {
                    Icon(ModernIcons.Share2, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(shareLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun HistoryItemCard(
    deposit: DepositWithDetails,
    strings: AppStrings,
    isEnglish: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .neumorphicSurface(cornerRadius = 16.dp, elevationScale = 0.85f)
            .testTag("history_item_card_${deposit.deposit.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    PastelIconContainer(
                        icon = if (deposit.isHoliday) ModernIcons.UmbrellaHoliday else ModernIcons.Store,
                        accentColor = if (deposit.isHoliday) StatusAmber else MaterialTheme.colorScheme.primary,
                        size = 38.dp,
                        iconSize = 18.dp,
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
                                fontSize = 11.5.sp,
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
                            .padding(horizontal = 9.dp, vertical = 3.dp)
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
                        .clip(RoundedCornerShape(10.dp))
                        .background(StatusAmber.copy(alpha = 0.1f))
                        .padding(9.dp)
                ) {
                    Icon(
                        imageVector = ModernIcons.UmbrellaHoliday,
                        contentDescription = null,
                        tint = StatusAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (deposit.deposit.notes.isNotBlank() && deposit.deposit.notes != "Lapak Libur" && deposit.deposit.notes != "Stall Closed") {
                            "${strings.lapakLiburLabel}: \"${deposit.deposit.notes}\""
                        } else {
                            strings.lapakLiburHistoryNoDeposit
                        },
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(9.dp))

                // 3-Column Pill Box: Kirim | Terjual | Sisa
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(vertical = 5.dp, horizontal = 4.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = strings.kirimSingkat, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "${deposit.totalSent}", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(StatusGreen.copy(alpha = 0.11f))
                            .padding(vertical = 5.dp, horizontal = 4.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = strings.terjual, fontSize = 10.sp, color = StatusGreen, fontWeight = FontWeight.SemiBold)
                            Text(text = "${deposit.totalSold}", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = StatusGreen)
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(StatusAmber.copy(alpha = 0.12f))
                            .padding(vertical = 5.dp, horizontal = 4.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = strings.sisa, fontSize = 10.sp, color = StatusAmber, fontWeight = FontWeight.SemiBold)
                            Text(text = "${deposit.totalRemaining}", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = StatusAmber)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Financial Summary Bar & Arrow
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.tagihanLabel}: ${FormatUtils.formatRupiah(deposit.totalBill)}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${strings.dibayarPrefix} ${FormatUtils.formatRupiah(deposit.totalPaid)}" +
                                    if (deposit.remainingBill > 0) " • ${strings.sisaPiutang}: ${FormatUtils.formatRupiah(deposit.remainingBill)}" else " • ${strings.statusLunas}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (deposit.remainingBill > 0) StatusRed else StatusGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = strings.detailLabel, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = ModernIcons.ChevronRight,
                            contentDescription = strings.detailLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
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
