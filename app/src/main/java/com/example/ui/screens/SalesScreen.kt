package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.entity.DepositItemEntity
import com.example.model.AppLanguage
import com.example.model.DepositWithDetails
import com.example.model.LucideUtensilsCrossedIcon
import com.example.model.PaymentStatus
import com.example.model.TranslationHelper
import com.example.ui.components.ModernFilterPill
import com.example.ui.components.ModernIcons
import com.example.ui.components.ModernPrimaryButton
import com.example.ui.components.ModernQuantityStepper
import com.example.ui.components.ModernSmallAddSquareButton
import com.example.ui.components.PastelIconContainer
import com.example.ui.components.neumorphicSurface
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScreenDestination
import com.example.util.FormatUtils
import com.example.util.ImageStorageHelper
import com.example.util.PricingUtils

data class EditableSaleItem(
    val entity: DepositItemEntity,
    var remaining: Int,
    val hpp: Double
) {
    val sold: Int
        get() = (entity.quantitySent - remaining).coerceIn(0, entity.quantitySent)

    val subtotal: Double
        get() = sold * entity.priceSnapshot

    val commissionTotal: Double
        get() = sold * entity.commissionSnapshot

    val netProfit: Double
        get() = (entity.priceSnapshot - hpp) * sold
}

@Composable
fun SalesScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = TranslationHelper.get(language)
    val isEnglish = language == AppLanguage.ENGLISH
    val allStalls by viewModel.allStalls.collectAsStateWithLifecycle()
    val activeStalls by viewModel.activeStalls.collectAsStateWithLifecycle()
    val allMenus by viewModel.allMenuItems.collectAsStateWithLifecycle()
    val allDeposits by viewModel.allDeposits.collectAsStateWithLifecycle()
    val businessProfile by viewModel.businessProfile.collectAsStateWithLifecycle()
    val preselectedDeposit by viewModel.selectedDepositForSales.collectAsStateWithLifecycle()

    val displayStalls = if (activeStalls.isNotEmpty()) activeStalls else allStalls
    val menuPhotoById = remember(allMenus) { allMenus.associate { it.id to it.photoUri } }
    val menuHppById = remember(allMenus) { allMenus.associate { it.id to it.hpp } }
    val menuHppByName = remember(allMenus) { allMenus.associate { it.name.trim().lowercase() to it.hpp } }

    var openedStallId by remember { mutableStateOf<Long?>(null) }
    var selectedDepositId by remember { mutableStateOf<Long?>(null) }
    var directInputItem by remember { mutableStateOf<Pair<Int, EditableSaleItem>?>(null) }
    var markAsPaid by remember { mutableStateOf(false) }
    var paymentMethod by remember { mutableStateOf("Tunai") }
    var savedDepositIdForReceipt by remember { mutableStateOf<Long?>(null) }
    val savedDepositForReceipt = remember(savedDepositIdForReceipt, allDeposits) {
        savedDepositIdForReceipt?.let { targetId -> allDeposits.find { it.deposit.id == targetId } }
    }

    val editableItems = remember { mutableStateListOf<EditableSaleItem>() }

    // If navigated from HomeScreen / DepositScreen / DetailTransactionScreen -> auto-open that stall & deposit
    LaunchedEffect(preselectedDeposit) {
        if (preselectedDeposit != null) {
            openedStallId = preselectedDeposit?.deposit?.stallId
            selectedDepositId = preselectedDeposit?.deposit?.id
        }
    }

    val openedStall = remember(openedStallId, displayStalls, allStalls) {
        displayStalls.find { it.id == openedStallId } ?: allStalls.find { it.id == openedStallId }
    }

    val depositsForStall = remember(openedStallId, allDeposits) {
        if (openedStallId != null) {
            allDeposits.filter { it.deposit.stallId == openedStallId }
        } else {
            emptyList()
        }
    }

    val activeDeposit = remember(depositsForStall, selectedDepositId) {
        if (selectedDepositId != null) {
            depositsForStall.find { it.deposit.id == selectedDepositId } ?: depositsForStall.firstOrNull()
        } else {
            depositsForStall.firstOrNull()
        }
    }

    LaunchedEffect(activeDeposit?.deposit?.id, activeDeposit?.items, activeDeposit?.payments, allMenus) {
        editableItems.clear()
        markAsPaid = activeDeposit?.paymentStatus == PaymentStatus.PAID_IN_FULL
        activeDeposit?.items?.forEach { item ->
            val hpp = item.menuId?.let { menuHppById[it] }
                ?: menuHppByName[item.menuName.trim().lowercase()]
                ?: 0.0
            // When not yet recorded, start with remaining = quantitySent so user enters Sisa or taps "Laku Semua / Sisa 0"
            val initialRemaining = if (item.hasRecordedSale) item.remainingQty else item.quantitySent
            editableItems.add(
                EditableSaleItem(
                    entity = item,
                    remaining = initialRemaining.coerceIn(0, item.quantitySent),
                    hpp = hpp
                )
            )
        }
    }

    BackHandler(enabled = openedStallId != null) {
        openedStallId = null
        selectedDepositId = null
        viewModel.clearDepositForSales()
    }

    val subtleBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

    AnimatedContent(
        targetState = openedStallId,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally { it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
            } else {
                (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { it / 4 } + fadeOut())
            }
        },
        label = "SalesScreenTransition",
        modifier = modifier.fillMaxSize()
    ) { currentStallId ->
        if (currentStallId == null) {
            // === VIEW A: UNIFIED 3-STATE STALL CARDS OVERVIEW ===
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .neumorphicSurface(cornerRadius = 16.dp, elevationScale = 0.85f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = strings.inputHasilPenjualan,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isEnglish) {
                                    "Enter remaining items (Sisa) to auto-calculate bill, commission & net profit"
                                } else {
                                    "Cukup masukkan Sisa, sistem otomatis hitung terjual, komisi lapak, tagihan & untung bersih"
                                },
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    ) {
                        Text(
                            text = strings.daftarLapakSetoran,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (displayStalls.isNotEmpty()) {
                            Text(
                                text = strings.lapakTerdaftarTemplate.format(displayStalls.size),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (displayStalls.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(15.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .neumorphicSurface(cornerRadius = 15.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = strings.belumAdaLapakTerdaftar,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                ModernSmallAddSquareButton(
                                    contentDescription = strings.tambahLapakPendek,
                                    onClick = { viewModel.navigateTo(ScreenDestination.MENU) },
                                    modifier = Modifier.testTag("sales_empty_add_stall_button")
                                )
                            }
                        }
                    }
                } else {
                    items(displayStalls, key = { "sales_stall_card_${it.id}" }) { stall ->
                        val stallDeposits = allDeposits.filter { it.deposit.stallId == stall.id }
                        val pendingDep = stallDeposits.firstOrNull { !it.isHoliday && !it.isSaleRecorded }
                        val latestDep = pendingDep ?: stallDeposits.firstOrNull()
                        val isHoliday = latestDep?.isHoliday == true
                        val isCompleted = latestDep != null && !isHoliday && latestDep.isSaleRecorded
                        val stallPhotoModel = remember(stall.photoUri) {
                            ImageStorageHelper.resolvePhotoModel(stall.photoUri)
                        }

                        val accentColor = when {
                            isHoliday -> StatusAmber
                            pendingDep != null -> StatusBlue
                            isCompleted -> StatusGreen
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        val accentBorder = when {
                            pendingDep != null -> StatusBlue.copy(alpha = 0.45f)
                            isCompleted -> StatusGreen.copy(alpha = 0.45f)
                            isHoliday -> StatusAmber.copy(alpha = 0.45f)
                            else -> null
                        }

                        Card(
                            onClick = {
                                if (latestDep == null) {
                                    // Belum Setor -> langsung buka form input setoran lapak ini!
                                    viewModel.selectStallForDeposit(stall.id)
                                } else {
                                    openedStallId = stall.id
                                    selectedDepositId = latestDep.deposit.id
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .neumorphicSurface(
                                    cornerRadius = 16.dp,
                                    accentBorderColor = accentBorder,
                                    elevationScale = 0.8f
                                )
                                .testTag("sales_stall_select_${stall.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (stallPhotoModel != null) {
                                        AsyncImage(
                                            model = stallPhotoModel,
                                            contentDescription = stall.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .border(
                                                    1.dp,
                                                    accentColor.copy(alpha = 0.25f),
                                                    RoundedCornerShape(11.dp)
                                                )
                                        )
                                    } else {
                                        PastelIconContainer(
                                            icon = if (isHoliday) ModernIcons.UmbrellaHoliday else ModernIcons.Store,
                                            accentColor = accentColor,
                                            size = 42.dp,
                                            iconSize = 19.dp,
                                            cornerRadius = 11.dp
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stall.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val (statusText, statusColor, statusBg) = when {
                                            isHoliday -> Triple(
                                                strings.lapakLiburLabel,
                                                StatusAmber,
                                                StatusAmber.copy(alpha = 0.14f)
                                            )
                                            pendingDep != null -> Triple(
                                                if (isEnglish) "On Consignment • ${pendingDep.totalSent} pcs"
                                                else "Sedang Dititipkan • ${pendingDep.totalSent} pcs",
                                                StatusBlue,
                                                StatusBlue.copy(alpha = 0.13f)
                                            )
                                            isCompleted -> {
                                                val payTag = if (latestDep!!.paymentStatus == PaymentStatus.PAID_IN_FULL) {
                                                    if (isEnglish) "Paid" else "Lunas"
                                                } else {
                                                    if (isEnglish) "Unpaid" else "Belum Bayar"
                                                }
                                                Triple(
                                                    if (isEnglish) "Completed • $payTag" else "Selesai • $payTag",
                                                    StatusGreen,
                                                    StatusGreen.copy(alpha = 0.13f)
                                                )
                                            }
                                            else -> Triple(
                                                if (isEnglish) "Not Delivered • Tap to Deliver" else "Belum Setor • Ketuk untuk Setor",
                                                MaterialTheme.colorScheme.onSurfaceVariant,
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(statusBg)
                                                .padding(horizontal = 9.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = statusText,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    ) {
                                        Icon(
                                            imageVector = ModernIcons.ChevronRight,
                                            contentDescription = stall.name,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                // Completed summary strip + Kirim Nota WA button
                                if (isCompleted && latestDep != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(StatusGreen.copy(alpha = 0.09f))
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${FormatUtils.formatShortDate(latestDep.deposit.date, isEnglish)} • Terjual ${latestDep.totalSold} • Sisa ${latestDep.totalRemaining}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Tagihan: ${FormatUtils.formatRupiah(latestDep.totalBill)}",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = StatusGreen
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(StatusGreen)
                                                .clickable {
                                                    val msg = PricingUtils.buildWhatsAppRecapText(
                                                        businessName = businessProfile.displayName,
                                                        deposit = latestDep,
                                                        isEnglish = isEnglish
                                                    )
                                                    PricingUtils.shareViaWhatsApp(context, msg, stall.phone)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .testTag("sales_wa_recap_${stall.id}")
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = ModernIcons.Share2,
                                                    contentDescription = "Kirim Nota WA",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = if (isEnglish) "Send WA" else "Nota WA",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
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
        } else {
            // === VIEW B: FAST SISA-FIRST SALES INPUT & LIVE AUTO-CALCULATION ===
            val totalCalculatedBill = editableItems.sumOf { it.subtotal }
            val totalCommission = editableItems.sumOf { it.commissionTotal }
            val totalNetProfit = editableItems.sumOf { it.netProfit }
            val totalSoldItems = editableItems.sumOf { it.sold }
            val totalRemainingItems = editableItems.sumOf { it.remaining }
            val currentStallName = openedStall?.name
                ?: activeDeposit?.deposit?.stallName?.takeIf { it.isNotBlank() }
                ?: strings.tokoIniFallback
            val stallPhotoModel = remember(openedStall?.photoUri) {
                ImageStorageHelper.resolvePhotoModel(openedStall?.photoUri)
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Stall Header + Back + Deposit Date Pills
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .neumorphicSurface(cornerRadius = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                        .clickable {
                                            openedStallId = null
                                            selectedDepositId = null
                                            viewModel.clearDepositForSales()
                                        }
                                        .testTag("sales_stall_back_button")
                                ) {
                                    Icon(
                                        imageVector = ModernIcons.ChevronLeft,
                                        contentDescription = strings.kembali,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                if (stallPhotoModel != null) {
                                    AsyncImage(
                                        model = stallPhotoModel,
                                        contentDescription = currentStallName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                    )
                                } else {
                                    PastelIconContainer(
                                        icon = ModernIcons.Store,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        size = 40.dp,
                                        iconSize = 19.dp,
                                        cornerRadius = 11.dp
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentStallName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = activeDeposit?.let {
                                            FormatUtils.formatDateDisplay(it.deposit.date, isEnglish)
                                        } ?: strings.inputHasilPenjualan,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (depositsForStall.size > 1) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = strings.pilihTanggalSetoran,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(vertical = 3.dp)
                                ) {
                                    depositsForStall.forEach { dep ->
                                        val isDepSelected = (activeDeposit?.deposit?.id == dep.deposit.id)
                                        ModernFilterPill(
                                            label = "${FormatUtils.formatShortDate(dep.deposit.date, isEnglish)} (${dep.totalSent})",
                                            selected = isDepSelected,
                                            icon = ModernIcons.Calendar,
                                            onClick = { selectedDepositId = dep.deposit.id }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeDeposit == null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = subtleBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp)
                            ) {
                                Text(
                                    text = strings.belumAdaSetoranUntukLapakTemplate.format(currentStallName),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                ModernPrimaryButton(
                                    text = strings.catatSetoran,
                                    icon = ModernIcons.Plus,
                                    height = 46.dp,
                                    onClick = {
                                        val targetId = openedStallId
                                        openedStallId = null
                                        selectedDepositId = null
                                        viewModel.clearDepositForSales()
                                        if (targetId != null) {
                                            viewModel.selectStallForDeposit(targetId)
                                        } else {
                                            viewModel.navigateTo(ScreenDestination.SETORAN)
                                        }
                                    }
                                )
                            }
                        }
                    }
                } else if (activeDeposit.isHoliday) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp)
                            ) {
                                PastelIconContainer(
                                    icon = ModernIcons.UmbrellaHoliday,
                                    accentColor = StatusAmber,
                                    size = 56.dp,
                                    iconSize = 26.dp,
                                    cornerRadius = 15.dp
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = strings.lapakSedangLibur,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = strings.lapakLiburSalesDescTemplate.format(
                                        currentStallName,
                                        FormatUtils.formatDateDisplay(activeDeposit.deposit.date, isEnglish)
                                    ),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (activeDeposit.deposit.notes.isNotBlank() &&
                                    activeDeposit.deposit.notes != "Lapak Libur" &&
                                    activeDeposit.deposit.notes != "Stall Closed"
                                ) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "${strings.catatanPrefix} \"${activeDeposit.deposit.notes}\"",
                                        fontSize = 12.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Quick Action Bar: "Laku Semua / Sisa 0" 1-Tap Button
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    for (i in editableItems.indices) {
                                        editableItems[i] = editableItems[i].copy(remaining = 0)
                                    }
                                },
                                shape = RoundedCornerShape(13.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StatusGreen,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("sales_sold_all_button")
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isEnglish) "Sold All / Remaining 0" else "Laku Semua / Sisa 0",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    for (i in editableItems.indices) {
                                        val item = editableItems[i]
                                        editableItems[i] = item.copy(remaining = item.entity.quantitySent)
                                    }
                                },
                                shape = RoundedCornerShape(13.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Text(
                                    text = if (isEnglish) "Reset" else "Reset",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Sisa-First Product Cards
                    items(editableItems, key = { "sale_item_${it.entity.id}" }) { item ->
                        val idx = editableItems.indexOf(item)
                        val photoUri = item.entity.menuId?.let { menuPhotoById[it] }
                        val itemPhotoModel = remember(photoUri) {
                            ImageStorageHelper.resolvePhotoModel(photoUri)
                        }
                        val consumerDisplay = if (item.entity.consumerPriceSnapshot > 0.0) {
                            item.entity.consumerPriceSnapshot
                        } else {
                            item.entity.priceSnapshot + item.entity.commissionSnapshot
                        }

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .neumorphicSurface(cornerRadius = 16.dp, elevationScale = 0.85f)
                                .testTag("sales_item_card_${item.entity.id}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                // Product Header Row + Quick "Sisa 0" Pill
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (itemPhotoModel != null) {
                                        AsyncImage(
                                            model = itemPhotoModel,
                                            contentDescription = item.entity.menuName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                        )
                                    } else {
                                        PastelIconContainer(
                                            icon = LucideUtensilsCrossedIcon,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            size = 42.dp,
                                            iconSize = 19.dp,
                                            cornerRadius = 11.dp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.entity.menuName,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (item.entity.commissionSnapshot > 0) {
                                                "Jual ${FormatUtils.formatRupiah(consumerDisplay)} | Komisi ${FormatUtils.formatRupiah(item.entity.commissionSnapshot)} | Hak ${FormatUtils.formatRupiah(item.entity.priceSnapshot)}"
                                            } else {
                                                "Hak Anda: ${FormatUtils.formatRupiah(item.entity.priceSnapshot)} / ${item.entity.unit}"
                                            },
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (item.remaining == 0) StatusGreen
                                                else StatusGreen.copy(alpha = 0.12f)
                                            )
                                            .clickable {
                                                if (idx >= 0) {
                                                    editableItems[idx] = item.copy(remaining = 0)
                                                }
                                            }
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = if (isEnglish) "Rem 0" else "Sisa 0",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (item.remaining == 0) Color.White else StatusGreen
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Sisa-First Row: Dikirim | Input Sisa (Stepper) | Terjual (Auto)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Text(
                                            text = strings.dikirim,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${item.entity.quantitySent}",
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = if (isEnglish) "Remaining (Input)" else "Jumlah Sisa",
                                            fontSize = 11.sp,
                                            color = StatusAmber,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        ModernQuantityStepper(
                                            value = item.remaining,
                                            canDecrease = item.remaining > 0,
                                            canIncrease = item.remaining < item.entity.quantitySent,
                                            accentColor = StatusAmber,
                                            onValueClick = { directInputItem = idx to item },
                                            onDecrease = {
                                                if (item.remaining > 0 && idx >= 0) {
                                                    editableItems[idx] = item.copy(remaining = item.remaining - 1)
                                                }
                                            },
                                            onIncrease = {
                                                if (item.remaining < item.entity.quantitySent && idx >= 0) {
                                                    editableItems[idx] = item.copy(remaining = item.remaining + 1)
                                                }
                                            }
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = strings.terjual,
                                            fontSize = 11.sp,
                                            color = StatusGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${item.sold}",
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = StatusGreen
                                        )
                                    }
                                }

                                // Auto Breakdown Footer (Tagihan, Komisi, Untung Bersih)
                                Spacer(modifier = Modifier.height(10.dp))
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Tagihan (${item.sold} × ${FormatUtils.formatRupiah(item.entity.priceSnapshot)})",
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = FormatUtils.formatRupiah(item.subtotal),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (item.commissionTotal > 0) {
                                                "Komisi Lapak: ${FormatUtils.formatRupiah(item.commissionTotal)}"
                                            } else {
                                                "HPP Terjual: ${FormatUtils.formatRupiah(item.hpp * item.sold)}"
                                            },
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Untung: ${FormatUtils.formatRupiah(item.netProfit)}",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (item.netProfit >= 0) StatusGreen else StatusRed
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Live Comprehensive Summary Card
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isEnglish) "Total Bill to Stall (Yours)" else "Total Tagihan ke Lapak",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = FormatUtils.formatRupiah(totalCalculatedBill),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isEnglish) "Your Net Profit" else "Untung Bersih Anda",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = FormatUtils.formatRupiah(totalNetProfit),
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (totalNetProfit >= 0) StatusGreen else StatusRed
                                    )
                                }

                                if (totalCommission > 0) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isEnglish) "Total Stall Commission" else "Potongan Komisi Lapak",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                        )
                                        Text(
                                            text = FormatUtils.formatRupiah(totalCommission),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }

                                Text(
                                    text = strings.ringkasanTerjualSisaTemplate.format(totalSoldItems, totalRemainingItems),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    // Payment Status Picker: Lunas vs Belum Bayar
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .neumorphicSurface(cornerRadius = 16.dp, elevationScale = 0.75f)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    text = if (isEnglish) "Payment Status" else "Status Pembayaran Lapak",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (markAsPaid) StatusGreen
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            )
                                            .clickable { markAsPaid = true }
                                            .testTag("sales_pay_status_lunas")
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (markAsPaid) {
                                                Icon(
                                                    imageVector = ModernIcons.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                            }
                                            Text(
                                                text = if (isEnglish) "Paid (Lunas)" else "Lunas",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (markAsPaid) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (!markAsPaid) StatusAmber
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            )
                                            .clickable { markAsPaid = false }
                                            .testTag("sales_pay_status_unpaid")
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (!markAsPaid) {
                                                Icon(
                                                    imageVector = ModernIcons.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                            }
                                            Text(
                                                text = if (isEnglish) "Unpaid" else "Belum Bayar",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (!markAsPaid) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                if (markAsPaid) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp)
                                    ) {
                                        listOf("Tunai", "Transfer", "QRIS").forEach { method ->
                                            ModernFilterPill(
                                                label = method,
                                                selected = paymentMethod == method,
                                                onClick = { paymentMethod = method },
                                                activeContainerColor = StatusGreen,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Save Sales Results Primary CTA Button
                    item {
                        ModernPrimaryButton(
                            text = strings.simpanHasilPenjualan,
                            icon = ModernIcons.Check,
                            onClick = {
                                val updatedEntities = editableItems.map {
                                    it.entity.copy(
                                        quantitySold = it.sold,
                                        hasRecordedSale = true,
                                        resaleableQty = 0,
                                        damagedQty = 0,
                                        selfConsumedQty = 0
                                    )
                                }
                                viewModel.saveSalesWithPaymentStatus(
                                    depositId = activeDeposit.deposit.id,
                                    items = updatedEntities,
                                    markAsPaid = markAsPaid,
                                    existingPaidAmount = activeDeposit.totalPaid,
                                    paymentDate = FormatUtils.getTodayDateIso(),
                                    paymentMethod = paymentMethod,
                                    onSuccess = { updatedDeposit ->
                                        if (updatedDeposit != null) {
                                            savedDepositIdForReceipt = updatedDeposit.deposit.id
                                        } else {
                                            openedStallId = null
                                            selectedDepositId = null
                                            viewModel.clearDepositForSales()
                                        }
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sales_save_button")
                        )
                    }

                    // Direct WhatsApp Recap button when viewing an already-recorded deposit
                    if (activeDeposit.isSaleRecorded) {
                        item {
                            OutlinedButton(
                                onClick = {
                                    val msg = PricingUtils.buildWhatsAppRecapText(
                                        businessName = businessProfile.displayName,
                                        deposit = activeDeposit,
                                        isEnglish = isEnglish
                                    )
                                    PricingUtils.shareViaWhatsApp(context, msg, openedStall?.phone)
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, StatusGreen),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("sales_share_wa_existing_button")
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Share2,
                                    contentDescription = null,
                                    tint = StatusGreen,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isEnglish) "Send Recap via WhatsApp" else "Kirim Nota Rekap via WhatsApp",
                                    fontWeight = FontWeight.Bold,
                                    color = StatusGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Post-Save Receipt Dialog with 1-Tap WhatsApp Share
    savedDepositForReceipt?.let { savedDep ->
        AlertDialog(
            onDismissRequest = {
                savedDepositIdForReceipt = null
                openedStallId = null
                selectedDepositId = null
                viewModel.clearDepositForSales()
            },
            title = {
                Text(
                    text = if (isEnglish) "Sales Recap Saved!" else "Rekap Penjualan Tersimpan!",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = savedDep.deposit.stallName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Terjual: ${savedDep.totalSold} • Sisa: ${savedDep.totalRemaining}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Total Tagihan: ${FormatUtils.formatRupiah(savedDep.totalBill)}",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (savedDep.paymentStatus == PaymentStatus.PAID_IN_FULL) {
                            "Status: LUNAS"
                        } else {
                            "Status: BELUM BAYAR"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (savedDep.paymentStatus == PaymentStatus.PAID_IN_FULL) StatusGreen else StatusAmber
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetStallPhone = (allStalls.find { it.id == savedDep.deposit.stallId } ?: openedStall)?.phone
                        val msg = PricingUtils.buildWhatsAppRecapText(
                            businessName = businessProfile.displayName,
                            deposit = savedDep,
                            isEnglish = isEnglish
                        )
                        PricingUtils.shareViaWhatsApp(context, msg, targetStallPhone)
                        savedDepositIdForReceipt = null
                        openedStallId = null
                        selectedDepositId = null
                        viewModel.clearDepositForSales()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusGreen)
                ) {
                    Icon(
                        imageVector = ModernIcons.Share2,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isEnglish) "Send WhatsApp" else "Kirim Nota WA")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        savedDepositIdForReceipt = null
                        openedStallId = null
                        selectedDepositId = null
                        viewModel.clearDepositForSales()
                    }
                ) {
                    Text(if (isEnglish) "Done" else "Selesai")
                }
            }
        )
    }

    // Direct Remaining (Sisa) Input Dialog
    val directItem = directInputItem
    if (directItem != null) {
        val (idx, item) = directItem
        var inputStr by remember(directItem) { mutableStateOf("${item.remaining}") }
        AlertDialog(
            onDismissRequest = { directInputItem = null },
            title = {
                Text(
                    text = if (isEnglish) "Remaining Qty: ${item.entity.menuName}" else "Jumlah Sisa: ${item.entity.menuName}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.dialogTotalDikirimTemplate.format(item.entity.quantitySent, item.entity.unit))
                    OutlinedTextField(
                        value = inputStr,
                        onValueChange = { inputStr = it.filter { ch -> ch.isDigit() } },
                        label = {
                            Text(
                                if (isEnglish) "Remaining (0 - ${item.entity.quantitySent})"
                                else "Jumlah Sisa (0 - ${item.entity.quantitySent})"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = inputStr.toIntOrNull()?.coerceIn(0, item.entity.quantitySent) ?: 0
                        if (idx in editableItems.indices) {
                            editableItems[idx] = item.copy(remaining = parsed)
                        }
                        directInputItem = null
                    }
                ) {
                    Text(strings.simpan)
                }
            },
            dismissButton = {
                TextButton(onClick = { directInputItem = null }) {
                    Text(strings.batal)
                }
            }
        )
    }
}
