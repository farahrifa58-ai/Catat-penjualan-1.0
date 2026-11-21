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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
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
import com.example.model.LucideUtensilsCrossedIcon
import com.example.model.TranslationHelper
import com.example.ui.components.ModernFilterPill
import com.example.ui.components.ModernIcons
import com.example.ui.components.ModernPrimaryButton
import com.example.ui.components.ModernQuantityStepper
import com.example.ui.components.ModernSmallAddSquareButton
import com.example.ui.components.PastelIconContainer
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScreenDestination
import com.example.util.FormatUtils
import com.example.util.ImageStorageHelper

data class EditableSaleItem(
    val entity: DepositItemEntity,
    var sold: Int
) {
    val remaining: Int
        get() = (entity.quantitySent - sold).coerceAtLeast(0)

    val subtotal: Double
        get() = sold * entity.priceSnapshot
}

@Composable
fun SalesScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = TranslationHelper.get(language)
    val isEnglish = language == AppLanguage.ENGLISH
    val allStalls by viewModel.allStalls.collectAsStateWithLifecycle()
    val activeStalls by viewModel.activeStalls.collectAsStateWithLifecycle()
    val allMenus by viewModel.allMenuItems.collectAsStateWithLifecycle()
    val allDeposits by viewModel.allDeposits.collectAsStateWithLifecycle()
    val preselectedDeposit by viewModel.selectedDepositForSales.collectAsStateWithLifecycle()

    val displayStalls = if (activeStalls.isNotEmpty()) activeStalls else allStalls
    val menuPhotoById = remember(allMenus) { allMenus.associate { it.id to it.photoUri } }

    var openedStallId by remember { mutableStateOf<Long?>(null) }
    var selectedDepositId by remember { mutableStateOf<Long?>(null) }
    var directInputItem by remember { mutableStateOf<Pair<Int, EditableSaleItem>?>(null) }

    val editableItems = remember { mutableStateListOf<EditableSaleItem>() }

    // If navigated from DetailTransactionScreen -> auto-open that stall & deposit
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

    LaunchedEffect(activeDeposit?.deposit?.id, activeDeposit?.items) {
        editableItems.clear()
        activeDeposit?.items?.forEach { item ->
            val initialSold = if (item.hasRecordedSale) item.quantitySold else 0
            editableItems.add(
                EditableSaleItem(
                    entity = item,
                    sold = initialSold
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
            // === VIEW A: STALL CARDS OVERVIEW ===
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Card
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
                                text = strings.inputHasilPenjualan,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = strings.ketukLapakPenjualan,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Section Title
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Text(
                            text = strings.daftarLapakSetoran,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (displayStalls.isNotEmpty()) {
                            Text(
                                text = strings.lapakTerdaftarTemplate.format(displayStalls.size),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (displayStalls.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = subtleBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = strings.belumAdaLapakTerdaftar,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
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
                        val latestDep = stallDeposits.firstOrNull()
                        val hasSale = latestDep?.items?.any { it.hasRecordedSale } == true
                        val isHoliday = latestDep?.isHoliday == true
                        val stallPhotoModel = remember(stall.photoUri) {
                            ImageStorageHelper.resolvePhotoModel(stall.photoUri)
                        }

                        val accentColor = when {
                            isHoliday -> StatusAmber
                            hasSale -> StatusGreen
                            latestDep != null -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Card(
                            onClick = {
                                openedStallId = stall.id
                                selectedDepositId = latestDep?.deposit?.id
                            },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                width = if (hasSale || isHoliday) 1.2.dp else 1.dp,
                                color = when {
                                    hasSale -> StatusGreen.copy(alpha = 0.35f)
                                    isHoliday -> StatusAmber.copy(alpha = 0.4f)
                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                                }
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sales_stall_select_${stall.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                if (stallPhotoModel != null) {
                                    AsyncImage(
                                        model = stallPhotoModel,
                                        contentDescription = stall.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(
                                                1.dp,
                                                accentColor.copy(alpha = 0.25f),
                                                RoundedCornerShape(14.dp)
                                            )
                                    )
                                } else {
                                    PastelIconContainer(
                                        icon = if (isHoliday) ModernIcons.UmbrellaHoliday else ModernIcons.Store,
                                        accentColor = accentColor,
                                        size = 48.dp,
                                        iconSize = 22.dp,
                                        cornerRadius = 14.dp
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stall.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (latestDep != null) {
                                        Text(
                                            text = FormatUtils.formatDateDisplay(latestDep.deposit.date, isEnglish),
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else if (stall.address.isNotBlank()) {
                                        Text(
                                            text = stall.address,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(5.dp))

                                    val (statusText, statusColor, statusBg) = when {
                                        isHoliday -> Triple(
                                            strings.lapakLiburLabel,
                                            StatusAmber,
                                            StatusAmber.copy(alpha = 0.13f)
                                        )
                                        latestDep == null -> Triple(
                                            strings.belumAdaSetoranSingkat,
                                            MaterialTheme.colorScheme.onSurfaceVariant,
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                        )
                                        hasSale -> Triple(
                                            "${strings.sudahDiUpdate} • ${FormatUtils.formatRupiah(latestDep.totalBill)}",
                                            StatusGreen,
                                            StatusGreen.copy(alpha = 0.12f)
                                        )
                                        else -> Triple(
                                            "${strings.itemDikirimTemplate.format(latestDep.totalSent)} • ${strings.perluInputPenjualan}",
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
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
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = statusColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                ) {
                                    Icon(
                                        imageVector = ModernIcons.ChevronRight,
                                        contentDescription = stall.name,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // === VIEW B: OPENED STALL SALES PRODUCT INPUT ===
            val totalCalculatedBill = editableItems.sumOf { it.subtotal }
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                // Stall Header + Back + Deposit Date Pills
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = subtleBorder,
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    onClick = {
                                        openedStallId = null
                                        selectedDepositId = null
                                        viewModel.clearDepositForSales()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("sales_stall_back_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = ModernIcons.ChevronLeft,
                                            contentDescription = strings.kembali,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                if (stallPhotoModel != null) {
                                    AsyncImage(
                                        model = stallPhotoModel,
                                        contentDescription = currentStallName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    PastelIconContainer(
                                        icon = ModernIcons.Store,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        size = 40.dp,
                                        iconSize = 19.dp,
                                        cornerRadius = 12.dp
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentStallName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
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
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = strings.pilihTanggalSetoran,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    depositsForStall.forEach { dep ->
                                        val isDepSelected = (activeDeposit?.deposit?.id == dep.deposit.id)
                                        ModernFilterPill(
                                            label = "${FormatUtils.formatDateDisplay(dep.deposit.date, isEnglish)} (${dep.totalSent})",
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
                            shape = RoundedCornerShape(18.dp),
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
                                        openedStallId = null
                                        selectedDepositId = null
                                        viewModel.clearDepositForSales()
                                        viewModel.navigateTo(ScreenDestination.SETORAN)
                                    }
                                )
                            }
                        }
                    }
                } else if (activeDeposit.isHoliday) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.45f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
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
                                    size = 58.dp,
                                    iconSize = 28.dp,
                                    cornerRadius = 16.dp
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
                    // Formula Info Banner
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                .padding(12.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.InfoCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.sisaOtomatis,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Product Sales Input Cards (Clean — without Kondisi Sisa Makanan)
                    items(editableItems, key = { "sale_item_${it.entity.id}" }) { item ->
                        val idx = editableItems.indexOf(item)
                        val photoUri = item.entity.menuId?.let { menuPhotoById[it] }
                        val itemPhotoModel = remember(photoUri) {
                            ImageStorageHelper.resolvePhotoModel(photoUri)
                        }

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = subtleBorder,
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sales_item_card_${item.entity.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                // Product Header Row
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
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    } else {
                                        PastelIconContainer(
                                            icon = LucideUtensilsCrossedIcon,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            size = 44.dp,
                                            iconSize = 20.dp,
                                            cornerRadius = 12.dp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.entity.menuName,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${FormatUtils.formatRupiah(item.entity.priceSnapshot)} / ${item.entity.unit}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Sent, Sold Stepper, Remaining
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
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = strings.terjual,
                                            fontSize = 11.sp,
                                            color = StatusGreen,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        ModernQuantityStepper(
                                            value = item.sold,
                                            canDecrease = item.sold > 0,
                                            canIncrease = item.sold < item.entity.quantitySent,
                                            accentColor = StatusGreen,
                                            onValueClick = { directInputItem = idx to item },
                                            onDecrease = {
                                                if (item.sold > 0 && idx >= 0) {
                                                    editableItems[idx] = item.copy(sold = item.sold - 1)
                                                }
                                            },
                                            onIncrease = {
                                                if (item.sold < item.entity.quantitySent && idx >= 0) {
                                                    editableItems[idx] = item.copy(sold = item.sold + 1)
                                                }
                                            }
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = strings.sisa,
                                            fontSize = 11.sp,
                                            color = StatusAmber,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${item.remaining}",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = StatusAmber
                                        )
                                    }
                                }

                                // Subtotal Tagihan
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "${strings.tagihanLabel} (${item.sold} × ${FormatUtils.formatRupiah(item.entity.priceSnapshot)})",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = FormatUtils.formatRupiah(item.subtotal),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Live Total Bill Summary Card
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = strings.totalTagihanLapak,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = FormatUtils.formatRupiah(totalCalculatedBill),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.ringkasanTerjualSisaTemplate.format(totalSoldItems, totalRemainingItems),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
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
                                viewModel.saveSalesResults(
                                    items = updatedEntities,
                                    onSuccess = {
                                        openedStallId = null
                                        selectedDepositId = null
                                        viewModel.clearDepositForSales()
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sales_save_button")
                        )
                    }
                }
            }
        }
    }

    // Direct Sold Quantity Input Dialog
    val directItem = directInputItem
    if (directItem != null) {
        val (idx, item) = directItem
        var inputStr by remember(directItem) { mutableStateOf("${item.sold}") }
        AlertDialog(
            onDismissRequest = { directInputItem = null },
            title = { Text("${strings.dialogJumlahTerjualTitle}: ${item.entity.menuName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.dialogTotalDikirimTemplate.format(item.entity.quantitySent, item.entity.unit))
                    OutlinedTextField(
                        value = inputStr,
                        onValueChange = { inputStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.dialogInputTerjualLabelTemplate.format(item.entity.quantitySent)) },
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
                            editableItems[idx] = item.copy(sold = parsed)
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
