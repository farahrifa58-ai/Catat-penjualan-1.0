package com.example.ui.screens

import android.app.DatePickerDialog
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.entity.DepositItemEntity
import com.example.data.local.entity.StallEntity
import com.example.model.AppLanguage
import com.example.model.LucideUtensilsCrossedIcon
import com.example.model.TranslationHelper
import com.example.ui.components.ModernIcons
import com.example.ui.components.ModernPrimaryButton
import com.example.ui.components.ModernQuantityStepper
import com.example.ui.components.ModernSmallAddSquareButton
import com.example.ui.components.PastelIconContainer
import com.example.ui.components.PaymentStatusChip
import com.example.ui.components.SoftDeleteButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScreenDestination
import com.example.util.FormatUtils
import com.example.util.ImageStorageHelper
import java.util.Calendar

data class DraftDepositItem(
    val tempId: Long,
    val menuId: Long?,
    var menuName: String,
    var priceSnapshot: Double,
    var unit: String,
    var photoUri: String?,
    var quantitySent: Int
)

@Composable
fun DepositScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = TranslationHelper.get(language)
    val isEnglish = language == AppLanguage.ENGLISH

    val activeMenus by viewModel.activeMenuItems.collectAsStateWithLifecycle()
    val activeStalls by viewModel.activeStalls.collectAsStateWithLifecycle()
    val allStallPrices by viewModel.allStallPrices.collectAsStateWithLifecycle()
    val allDeposits by viewModel.allDeposits.collectAsStateWithLifecycle()

    var dateText by remember { mutableStateOf(FormatUtils.getTodayDateIso()) }
    var openedStallId by remember { mutableStateOf<Long?>(null) }
    var notes by remember { mutableStateOf("") }
    var isHolidayMode by remember { mutableStateOf(false) }

    val openedStall = remember(openedStallId, activeStalls) {
        activeStalls.find { it.id == openedStallId }
    }

    val draftItems = remember { mutableStateListOf<DraftDepositItem>() }
    val stallQuantities = remember { mutableStateMapOf<Long, MutableMap<Long, Int>>() }

    fun reloadDraftItemsForStall(stall: StallEntity?) {
        if (stall == null) return
        draftItems.clear()
        val savedQtys = stallQuantities[stall.id] ?: emptyMap()
        activeMenus.forEachIndexed { index, m ->
            val specificPrice = allStallPrices.find { it.stallId == stall.id && it.menuId == m.id }?.price ?: m.price
            val initialQty = savedQtys[m.id] ?: 0
            draftItems.add(
                DraftDepositItem(
                    tempId = index.toLong(),
                    menuId = m.id,
                    menuName = m.name,
                    priceSnapshot = specificPrice,
                    unit = m.unit,
                    photoUri = m.photoUri,
                    quantitySent = initialQty
                )
            )
        }
    }

    LaunchedEffect(openedStall?.id, activeMenus, allStallPrices) {
        openedStall?.let { stall ->
            reloadDraftItemsForStall(stall)
        }
    }

    BackHandler(enabled = openedStall != null) {
        openedStallId = null
        isHolidayMode = false
        notes = ""
    }

    val calendar = Calendar.getInstance()
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            dateText = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val subtleBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

    AnimatedContent(
        targetState = openedStall,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally { it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
            } else {
                (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { it / 4 } + fadeOut())
            }
        },
        label = "DepositScreenTransition",
        modifier = modifier.fillMaxSize()
    ) { currentStall ->
        if (currentStall == null) {
            // === VIEW A: STALL CARDS OVERVIEW ===
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header + Date Picker Card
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
                                text = strings.catatSetoran,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = strings.ketukLapakSetoran,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedTextField(
                                value = FormatUtils.formatDateDisplay(dateText, isEnglish),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.tanggalSetoran) },
                                trailingIcon = {
                                    IconButton(onClick = { datePickerDialog.show() }) {
                                        Icon(
                                            imageVector = ModernIcons.Calendar,
                                            contentDescription = strings.tanggalSetoran,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { datePickerDialog.show() }
                                    .testTag("deposit_form_date")
                            )
                        }
                    }
                }

                // Section Title: Pilih Kartu Lapak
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
                        if (activeStalls.isNotEmpty()) {
                            Text(
                                text = strings.lapakTerdaftarTemplate.format(activeStalls.size),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (activeStalls.isEmpty()) {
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
                                    modifier = Modifier.testTag("deposit_empty_add_stall_button")
                                )
                            }
                        }
                    }
                } else {
                    items(activeStalls, key = { "deposit_stall_card_${it.id}" }) { stall ->
                        val dateDeposits = allDeposits.filter {
                            it.deposit.stallId == stall.id && it.deposit.date == dateText
                        }
                        val todayHoliday = dateDeposits.any { it.isHoliday }
                        val todaySentTotal = dateDeposits.sumOf { it.totalSent }
                        val draftCount = stallQuantities[stall.id]?.values?.sum() ?: 0
                        val stallPhotoModel = remember(stall.photoUri) {
                            ImageStorageHelper.resolvePhotoModel(stall.photoUri)
                        }

                        val accentColor = when {
                            todayHoliday -> StatusAmber
                            todaySentTotal > 0 -> StatusGreen
                            else -> MaterialTheme.colorScheme.primary
                        }

                        Card(
                            onClick = {
                                isHolidayMode = false
                                notes = ""
                                openedStallId = stall.id
                                reloadDraftItemsForStall(stall)
                            },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                width = if (todaySentTotal > 0 || todayHoliday) 1.2.dp else 1.dp,
                                color = if (todaySentTotal > 0) {
                                    StatusGreen.copy(alpha = 0.35f)
                                } else if (todayHoliday) {
                                    StatusAmber.copy(alpha = 0.4f)
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                                }
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("stall_select_${stall.id}")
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
                                        icon = if (todayHoliday) ModernIcons.UmbrellaHoliday else ModernIcons.Store,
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
                                    if (stall.address.isNotBlank()) {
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
                                        todayHoliday -> Triple(
                                            strings.lapakLiburLabel,
                                            StatusAmber,
                                            StatusAmber.copy(alpha = 0.13f)
                                        )
                                        todaySentTotal > 0 -> Triple(
                                            strings.sudahSetorTanggalIniTemplate.format(todaySentTotal),
                                            StatusGreen,
                                            StatusGreen.copy(alpha = 0.12f)
                                        )
                                        draftCount > 0 -> Triple(
                                            strings.draftDipilihTemplate.format(draftCount),
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                        )
                                        else -> Triple(
                                            strings.siapDisetor,
                                            MaterialTheme.colorScheme.onSurfaceVariant,
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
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

                // Saved Deposits List Header
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.listSetoranTitle,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (allDeposits.isEmpty()) {
                    item {
                        Text(
                            text = strings.tidakAdaAktivitas,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(allDeposits.take(5), key = { "recent_dep_${it.deposit.id}" }) { dep ->
                        Card(
                            onClick = { viewModel.selectDepositForDetail(dep) },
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
                                        text = if (dep.deposit.stallName.isNotBlank()) dep.deposit.stallName else strings.setoranLapakDefault,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (dep.isHoliday) {
                                            "${FormatUtils.formatDateDisplay(dep.deposit.date, isEnglish)} • ${strings.lapakLiburLabel}"
                                        } else {
                                            "${FormatUtils.formatDateDisplay(dep.deposit.date, isEnglish)} • ${strings.itemDikirimTemplate.format(dep.totalSent)}"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = if (dep.isHoliday) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (dep.isHoliday) StatusAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                if (dep.isHoliday) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(StatusAmber.copy(alpha = 0.14f))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = strings.liburBadge,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = StatusAmber
                                        )
                                    }
                                } else {
                                    PaymentStatusChip(status = dep.paymentStatus, strings = strings)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // === VIEW B: OPENED STALL DEPOSIT PRODUCT INPUT ===
            val totalFoodCount = draftItems.sumOf { it.quantitySent }
            val stallPhotoModel = remember(currentStall.photoUri) {
                ImageStorageHelper.resolvePhotoModel(currentStall.photoUri)
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                // Stall Header + Back + Date + Mode Toggle Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = subtleBorder,
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Top Bar: Back Button + Stall Info
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    onClick = {
                                        openedStallId = null
                                        isHolidayMode = false
                                        notes = ""
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("deposit_stall_back_button")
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
                                        contentDescription = currentStall.name,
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
                                        text = currentStall.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (currentStall.address.isNotBlank()) currentStall.address else strings.catatSetoran,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Compact Date Selector Row
                            Surface(
                                onClick = { datePickerDialog.show() },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("deposit_detail_date_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = ModernIcons.Calendar,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = strings.tanggalSetoran,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = FormatUtils.formatDateDisplay(dateText, isEnglish),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Activity Mode Toggle: Setor Makanan vs Lapak Libur
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (!isHolidayMode) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .clickable { isHolidayMode = false }
                                        .padding(vertical = 10.dp)
                                        .testTag("deposit_mode_deliver")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = LucideUtensilsCrossedIcon,
                                            contentDescription = null,
                                            tint = if (!isHolidayMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.setorMakanan,
                                            fontSize = 13.sp,
                                            fontWeight = if (!isHolidayMode) FontWeight.Bold else FontWeight.Medium,
                                            color = if (!isHolidayMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (isHolidayMode) StatusAmber else Color.Transparent)
                                        .clickable { isHolidayMode = true }
                                        .padding(vertical = 10.dp)
                                        .testTag("deposit_mode_holiday")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = ModernIcons.UmbrellaHoliday,
                                            contentDescription = null,
                                            tint = if (isHolidayMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.lapakLiburLabel,
                                            fontSize = 13.sp,
                                            fontWeight = if (isHolidayMode) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isHolidayMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (!isHolidayMode) {
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    label = { Text(strings.catatanTambahan) },
                                    placeholder = { Text(strings.catatanHint) },
                                    maxLines = 2,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("deposit_form_notes")
                                )
                            }
                        }
                    }
                }

                if (isHolidayMode) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.45f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("holiday_card")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp)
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
                                    text = strings.pencatatanLapakLibur,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = strings.lapakLiburDescTemplate.format(
                                        currentStall.name,
                                        FormatUtils.formatDateDisplay(dateText, isEnglish)
                                    ),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                OutlinedTextField(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    label = { Text(strings.alasanLiburLabel) },
                                    placeholder = { Text(strings.alasanLiburHint) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("holiday_notes_input")
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                ModernPrimaryButton(
                                    text = strings.simpanStatusLibur,
                                    icon = ModernIcons.UmbrellaHoliday,
                                    gradientColors = listOf(Color(0xFFD97706), Color(0xFFF59E0B)),
                                    shadowColor = StatusAmber,
                                    onClick = {
                                        viewModel.createDeposit(
                                            date = dateText,
                                            stallId = currentStall.id,
                                            stallName = currentStall.name,
                                            notes = notes.ifBlank { strings.lapakLiburLabel },
                                            items = emptyList(),
                                            isHoliday = true,
                                            onSuccess = {
                                                notes = ""
                                                isHolidayMode = false
                                                openedStallId = null
                                            }
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("save_holiday_button")
                                )
                            }
                        }
                    }
                } else {
                    // Total Makanan Dikirim Banner
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    ) {
                                        Icon(
                                            imageVector = LucideUtensilsCrossedIcon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = strings.totalMakananDikirim,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = strings.jenisMakananDipilihTemplate.format(draftItems.size),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "$totalFoodCount ${strings.itemUnit}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Draft Product Items List
                    items(draftItems, key = { "draft_${it.tempId}" }) { item ->
                        val idx = draftItems.indexOf(item)
                        val itemPhotoModel = remember(item.photoUri) {
                            ImageStorageHelper.resolvePhotoModel(item.photoUri)
                        }

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = subtleBorder,
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("draft_item_${item.tempId}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                // Top row: Food Photo/Icon, Food Name, Soft Delete button
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (itemPhotoModel != null) {
                                            AsyncImage(
                                                model = itemPhotoModel,
                                                contentDescription = item.menuName,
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
                                        Text(
                                            text = item.menuName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.5.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    SoftDeleteButton(
                                        onClick = {
                                            item.menuId?.let { mId ->
                                                val qMap = stallQuantities.getOrPut(currentStall.id) { mutableMapOf() }
                                                qMap[mId] = 0
                                            }
                                            draftItems.remove(item)
                                        },
                                        contentDescription = strings.hapusMenu
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Bottom row: Stall Price Badge & Quantity Stepper
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 10.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = "${FormatUtils.formatRupiah(item.priceSnapshot)} / ${item.unit}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    ModernQuantityStepper(
                                        value = item.quantitySent,
                                        onDecrease = {
                                            if (idx >= 0 && item.quantitySent > 0) {
                                                val newQ = item.quantitySent - 1
                                                draftItems[idx] = item.copy(quantitySent = newQ)
                                                item.menuId?.let { mId ->
                                                    val qMap = stallQuantities.getOrPut(currentStall.id) { mutableMapOf() }
                                                    qMap[mId] = newQ
                                                }
                                            }
                                        },
                                        onIncrease = {
                                            if (idx >= 0) {
                                                val newQ = item.quantitySent + 1
                                                draftItems[idx] = item.copy(quantitySent = newQ)
                                                item.menuId?.let { mId ->
                                                    val qMap = stallQuantities.getOrPut(currentStall.id) { mutableMapOf() }
                                                    qMap[mId] = newQ
                                                }
                                            }
                                        }
                                    )
                                }

                                if (item.priceSnapshot <= 0 && idx >= 0) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = strings.masukkanHargaLapak,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        OutlinedTextField(
                                            value = item.priceSnapshot.toLong().toString(),
                                            onValueChange = { str ->
                                                val newP = str.filter { it.isDigit() }.toDoubleOrNull() ?: 0.0
                                                draftItems[idx] = item.copy(priceSnapshot = newP)
                                            },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .width(110.dp)
                                                .height(46.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Add another menu item dropdown button
                    item {
                        var menuExpanded by remember { mutableStateOf(false) }

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { menuExpanded = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("deposit_add_item_button")
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Plus,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.tambahMenuSetoran, fontWeight = FontWeight.SemiBold)
                            }

                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                activeMenus.forEach { menu ->
                                    val stallPrice = allStallPrices.find {
                                        it.stallId == currentStall.id && it.menuId == menu.id
                                    }?.price ?: menu.price

                                    DropdownMenuItem(
                                        text = {
                                            Text("${menu.name} - ${FormatUtils.formatRupiah(stallPrice)} / ${menu.unit}")
                                        },
                                        onClick = {
                                            val existing = draftItems.find { it.menuId == menu.id }
                                            if (existing != null) {
                                                val eIdx = draftItems.indexOf(existing)
                                                val newQ = existing.quantitySent + 1
                                                draftItems[eIdx] = existing.copy(quantitySent = newQ)
                                                val qMap = stallQuantities.getOrPut(currentStall.id) { mutableMapOf() }
                                                qMap[menu.id] = newQ
                                            } else {
                                                val initialQ = 1
                                                draftItems.add(
                                                    DraftDepositItem(
                                                        tempId = System.currentTimeMillis() + draftItems.size,
                                                        menuId = menu.id,
                                                        menuName = menu.name,
                                                        priceSnapshot = stallPrice,
                                                        unit = menu.unit,
                                                        photoUri = menu.photoUri,
                                                        quantitySent = initialQ
                                                    )
                                                )
                                                val qMap = stallQuantities.getOrPut(currentStall.id) { mutableMapOf() }
                                                qMap[menu.id] = initialQ
                                            }
                                            menuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Save Deposit CTA
                    item {
                        ModernPrimaryButton(
                            text = strings.simpanSetoran,
                            icon = ModernIcons.Check,
                            onClick = {
                                val depositItems = draftItems.map {
                                    DepositItemEntity(
                                        depositId = 0,
                                        menuId = it.menuId,
                                        menuName = it.menuName,
                                        priceSnapshot = it.priceSnapshot,
                                        unit = it.unit,
                                        quantitySent = it.quantitySent,
                                        quantitySold = 0,
                                        hasRecordedSale = false,
                                        resaleableQty = 0,
                                        damagedQty = 0,
                                        selfConsumedQty = 0
                                    )
                                }
                                viewModel.createDeposit(
                                    date = dateText,
                                    stallId = currentStall.id,
                                    stallName = currentStall.name,
                                    notes = notes,
                                    items = depositItems,
                                    onSuccess = {
                                        notes = ""
                                        stallQuantities[currentStall.id]?.clear()
                                        openedStallId = null
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("deposit_save_button")
                        )
                    }
                }
            }
        }
    }
}
