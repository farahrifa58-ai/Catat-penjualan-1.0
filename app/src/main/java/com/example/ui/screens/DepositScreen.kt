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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.entity.DepositItemEntity
import com.example.data.local.entity.StallEntity
import com.example.model.AppLanguage
import com.example.model.DepositWithDetails
import com.example.model.LucideUtensilsCrossedIcon
import com.example.model.PaymentStatus
import com.example.model.TranslationHelper
import com.example.ui.components.CompactRupiahInput
import com.example.ui.components.ModernIcons
import com.example.ui.components.ModernPrimaryButton
import com.example.ui.components.ModernQuantityStepper
import com.example.ui.components.ModernSmallAddSquareButton
import com.example.ui.components.PastelIconContainer
import com.example.ui.components.PaymentStatusChip
import com.example.ui.components.SoftDeleteButton
import com.example.ui.components.neumorphicSurface
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusGreen
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScreenDestination
import com.example.util.FormatUtils
import com.example.util.ImageStorageHelper
import com.example.util.PricingUtils
import java.util.Calendar

data class DraftDepositItem(
    val tempId: Long,
    val existingItemId: Long = 0L,
    val menuId: Long?,
    var menuName: String,
    var priceSnapshot: Double,
    var consumerPriceSnapshot: Double,
    var commissionSnapshot: Double,
    var unit: String,
    var photoUri: String?,
    var quantitySent: Int,
    val needsPriceInput: Boolean = false
)

private data class CancelStallDepositTarget(
    val stallName: String,
    val depositIds: List<Long>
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
    val allStalls by viewModel.allStalls.collectAsStateWithLifecycle()
    val activeStalls by viewModel.activeStalls.collectAsStateWithLifecycle()
    val allStallPrices by viewModel.allStallPrices.collectAsStateWithLifecycle()
    val allDeposits by viewModel.allDeposits.collectAsStateWithLifecycle()
    val businessProfile by viewModel.businessProfile.collectAsStateWithLifecycle()
    val preselectedStallForDeposit by viewModel.selectedStallForDeposit.collectAsStateWithLifecycle()

    var dateText by remember { mutableStateOf(FormatUtils.getTodayDateIso()) }
    var openedStallId by remember { mutableStateOf<Long?>(null) }
    var editingDepositId by remember { mutableStateOf<Long?>(null) }
    var notes by remember { mutableStateOf("") }
    var isHolidayMode by remember { mutableStateOf(false) }
    var stallToCancelDeposit by remember { mutableStateOf<CancelStallDepositTarget?>(null) }
    val extended = LocalExtendedColors.current

    LaunchedEffect(preselectedStallForDeposit) {
        if (preselectedStallForDeposit != null) {
            editingDepositId = null
            openedStallId = preselectedStallForDeposit
            isHolidayMode = false
            notes = ""
            viewModel.clearStallForDeposit()
        }
    }

    val openedStall = remember(openedStallId, activeStalls, allStalls) {
        activeStalls.find { it.id == openedStallId } ?: allStalls.find { it.id == openedStallId }
    }

    val draftItems = remember { mutableStateListOf<DraftDepositItem>() }
    val stallQuantities = remember { mutableStateMapOf<Long, MutableMap<Long, Int>>() }

    fun reloadDraftItemsForStall(stall: StallEntity?, existingDeposit: DepositWithDetails? = null) {
        if (stall == null) return
        draftItems.clear()
        val savedQtys = stallQuantities[stall.id] ?: emptyMap()
        val stallPriceEntries = allStallPrices.filter { it.stallId == stall.id }
        val menusForStall = if (stallPriceEntries.isNotEmpty()) {
            val assignedIds = stallPriceEntries.map { it.menuId }.toSet()
            activeMenus.filter { it.id in assignedIds }
        } else {
            activeMenus
        }
        val existingItems = existingDeposit?.items ?: emptyList()
        val matchedExistingIds = mutableSetOf<Long>()

        menusForStall.forEachIndexed { index, m ->
            val spEntry = stallPriceEntries.find { it.menuId == m.id }
            val resolved = PricingUtils.resolve(m, stall, spEntry)
            val matchedExisting = existingItems.find {
                it.menuId == m.id || (it.menuId == null && it.menuName.equals(m.name.trim(), ignoreCase = true))
            }
            if (matchedExisting != null) {
                matchedExistingIds.add(matchedExisting.id)
            }
            val initialQty = if (existingDeposit != null) {
                savedQtys[m.id] ?: matchedExisting?.quantitySent ?: 0
            } else {
                savedQtys[m.id] ?: 0
            }
            draftItems.add(
                DraftDepositItem(
                    tempId = index.toLong(),
                    existingItemId = matchedExisting?.id ?: 0L,
                    menuId = m.id,
                    menuName = m.name,
                    priceSnapshot = resolved.depositPrice,
                    consumerPriceSnapshot = resolved.consumerPrice,
                    commissionSnapshot = resolved.commissionPerItem,
                    unit = m.unit,
                    photoUri = m.photoUri,
                    quantitySent = initialQty,
                    needsPriceInput = resolved.depositPrice <= 0.0
                )
            )
        }

        // Preserve any extra items already present in the edited deposit that aren't in the default stall list
        existingItems
            .filter { it.id !in matchedExistingIds }
            .forEachIndexed { extraIdx, ex ->
                val matchedMenu = ex.menuId?.let { mId -> activeMenus.find { it.id == mId } }
                    ?: activeMenus.find { it.name.equals(ex.menuName.trim(), ignoreCase = true) }
                val spEntry = matchedMenu?.let { m -> stallPriceEntries.find { it.menuId == m.id } }
                val resolved = matchedMenu?.let { m -> PricingUtils.resolve(m, stall, spEntry) }
                val effectivePrice = resolved?.depositPrice ?: ex.priceSnapshot
                draftItems.add(
                    DraftDepositItem(
                        tempId = 10000L + extraIdx.toLong(),
                        existingItemId = ex.id,
                        menuId = matchedMenu?.id ?: ex.menuId,
                        menuName = matchedMenu?.name ?: ex.menuName,
                        priceSnapshot = effectivePrice,
                        consumerPriceSnapshot = resolved?.consumerPrice ?: ex.consumerPriceSnapshot,
                        commissionSnapshot = resolved?.commissionPerItem ?: ex.commissionSnapshot,
                        unit = matchedMenu?.unit ?: ex.unit,
                        photoUri = matchedMenu?.photoUri,
                        quantitySent = (matchedMenu?.id ?: ex.menuId)?.let { savedQtys[it] } ?: ex.quantitySent,
                        needsPriceInput = effectivePrice <= 0.0
                    )
                )
            }
    }

    LaunchedEffect(openedStall?.id, openedStall?.name, openedStall?.commissionPerItem, activeMenus, allStallPrices, editingDepositId) {
        openedStall?.let { stall ->
            val liveEditDep = editingDepositId?.let { id -> allDeposits.find { it.deposit.id == id } }
            reloadDraftItemsForStall(stall, liveEditDep)
        }
    }

    BackHandler(enabled = openedStall != null) {
        openedStallId = null
        editingDepositId = null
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
            // === VIEW A: UNIFIED 3-STATE STALL CARDS OVERVIEW ===
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header + Date Selector Card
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
                                text = strings.catatSetoran,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isEnglish) {
                                    "Tap Belum Setor to deliver, or Sedang Dititipkan to record sales"
                                } else {
                                    "Ketuk Belum Setor untuk titip barang, atau Sedang Dititipkan untuk rekap penjualan"
                                },
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .neumorphicSurface(
                                        cornerRadius = 12.dp,
                                        containerColor = MaterialTheme.colorScheme.background,
                                        pressed = true,
                                        elevationScale = 0.55f
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { datePickerDialog.show() }
                                    .padding(horizontal = 12.dp)
                                    .testTag("deposit_form_date")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Text(
                                        text = strings.tanggalSetoran,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = FormatUtils.formatDateDisplay(dateText, isEnglish),
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = ModernIcons.Calendar,
                                            contentDescription = strings.tanggalSetoran,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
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
                            .padding(top = 2.dp)
                    ) {
                        Text(
                            text = strings.daftarLapakSetoran,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (activeStalls.isNotEmpty()) {
                            Text(
                                text = strings.lapakTerdaftarTemplate.format(activeStalls.size),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (activeStalls.isEmpty()) {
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
                        val activeNonHolidayDeposits = dateDeposits.filter { !it.isHoliday }
                        val todayHoliday = dateDeposits.any { it.isHoliday }
                        val pendingDep = activeNonHolidayDeposits.firstOrNull { !it.isSaleRecorded }
                        val completedDep = activeNonHolidayDeposits.firstOrNull { it.isSaleRecorded }
                        val stallPhotoModel = remember(stall.photoUri) {
                            ImageStorageHelper.resolvePhotoModel(stall.photoUri)
                        }

                        val accentColor = when {
                            todayHoliday -> extended.warningContent
                            pendingDep != null -> extended.infoContent
                            completedDep != null -> extended.incomeContent
                            else -> MaterialTheme.colorScheme.primary
                        }

                        val accentContainerColor = when {
                            todayHoliday -> extended.warningContainer
                            pendingDep != null -> extended.infoContainer
                            completedDep != null -> extended.incomeContainer
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }

                        val accentBorder = when {
                            pendingDep != null -> extended.infoContent.copy(alpha = 0.36f)
                            completedDep != null -> extended.incomeContent.copy(alpha = 0.36f)
                            todayHoliday -> extended.warningContent.copy(alpha = 0.36f)
                            else -> null
                        }

                        Card(
                            onClick = {
                                when {
                                    pendingDep != null -> {
                                        // Sedang Dititipkan -> langsung masuk form Input Hasil Penjualan!
                                        viewModel.selectDepositForSales(pendingDep)
                                    }
                                    completedDep != null -> {
                                        // Selesai -> buka detail rekap transaksi
                                        viewModel.selectDepositForDetail(completedDep)
                                    }
                                    else -> {
                                        // Belum Setor -> langsung input jumlah barang titipan hari ini
                                        editingDepositId = null
                                        isHolidayMode = false
                                        notes = ""
                                        openedStallId = stall.id
                                        reloadDraftItemsForStall(stall, null)
                                    }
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
                                    elevationScale = 0.95f
                                )
                                .testTag("stall_select_${stall.id}")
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
                                                    0.8.dp,
                                                    accentColor.copy(alpha = 0.25f),
                                                    RoundedCornerShape(11.dp)
                                                )
                                        )
                                    } else {
                                        PastelIconContainer(
                                            icon = if (todayHoliday) ModernIcons.UmbrellaHoliday else ModernIcons.Store,
                                            accentColor = accentColor,
                                            containerColor = accentContainerColor,
                                            size = 42.dp,
                                            iconSize = 19.dp,
                                            cornerRadius = 11.dp
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = stall.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.5.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (stall.commissionPerItem > 0) {
                                                Text(
                                                    text = "• Komisi ${FormatUtils.formatRupiah(stall.commissionPerItem)}",
                                                    fontSize = 10.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        val (statusLabel, statusColor, statusBg) = when {
                                            todayHoliday -> Triple(
                                                strings.lapakLiburLabel,
                                                extended.warningContent,
                                                extended.warningContainer
                                            )
                                            pendingDep != null -> Triple(
                                                if (isEnglish) "On Consignment • ${pendingDep.totalSent} pcs"
                                                else "Sedang Dititipkan • ${pendingDep.totalSent} pcs",
                                                extended.infoContent,
                                                extended.infoContainer
                                            )
                                            completedDep != null -> {
                                                val payTag = if (completedDep.paymentStatus == PaymentStatus.PAID_IN_FULL) {
                                                    if (isEnglish) "Paid" else "Lunas"
                                                } else {
                                                    if (isEnglish) "Unpaid" else "Belum Bayar"
                                                }
                                                Triple(
                                                    if (isEnglish) "Completed • $payTag" else "Selesai • $payTag",
                                                    extended.incomeContent,
                                                    extended.incomeContainer
                                                )
                                            }
                                            else -> Triple(
                                                if (isEnglish) "Not Delivered" else "Belum Setor",
                                                MaterialTheme.colorScheme.onSurfaceVariant,
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(statusBg)
                                                .padding(horizontal = 9.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = statusLabel,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    if (pendingDep != null || completedDep != null) {
                                        val editableDep = pendingDep ?: completedDep!!
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            // Edit existing deposit in place (updates original record by ID)
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(extended.infoContainer.copy(alpha = 0.85f))
                                                    .clickable {
                                                        isHolidayMode = false
                                                        editingDepositId = editableDep.deposit.id
                                                        dateText = editableDep.deposit.date
                                                        notes = editableDep.deposit.notes
                                                        val qMap = stallQuantities.getOrPut(stall.id) { mutableMapOf() }
                                                        qMap.clear()
                                                        editableDep.items.forEach { itItem ->
                                                            itItem.menuId?.let { mId -> qMap[mId] = itItem.quantitySent }
                                                        }
                                                        openedStallId = stall.id
                                                        reloadDraftItemsForStall(stall, editableDep)
                                                    }
                                                    .testTag("deposit_edit_button_${stall.id}")
                                            ) {
                                                Icon(
                                                    imageVector = ModernIcons.Pencil,
                                                    contentDescription = if (isEnglish) "Edit Delivery" else "Edit Setoran",
                                                    tint = extended.infoContent,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            // Quick "+ Setor" secondary button for adding another deposit on the same day
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f))
                                                    .clickable {
                                                        editingDepositId = null
                                                        isHolidayMode = false
                                                        notes = ""
                                                        stallQuantities[stall.id]?.clear()
                                                        openedStallId = stall.id
                                                        reloadDraftItemsForStall(stall, null)
                                                    }
                                                    .testTag("deposit_extra_add_${stall.id}")
                                            ) {
                                                Icon(
                                                    imageVector = ModernIcons.Plus,
                                                    contentDescription = strings.catatSetoran,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                        ) {
                                            Icon(
                                                imageVector = ModernIcons.ChevronRight,
                                                contentDescription = stall.name,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                // Contextual action strip for Sedang Dititipkan / Selesai
                                if (pendingDep != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(extended.infoContainer.copy(alpha = 0.65f))
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = if (isEnglish) "Tap to enter sales & remaining qty" else "Ketuk kartu untuk input hasil penjualan",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = extended.infoContent
                                        )
                                        Icon(
                                            imageVector = ModernIcons.ChevronRight,
                                            contentDescription = null,
                                            tint = extended.infoContent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                } else if (completedDep != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(extended.incomeContainer.copy(alpha = 0.65f))
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Terjual ${completedDep.totalSold} • Sisa ${completedDep.totalRemaining}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Tagihan: ${FormatUtils.formatRupiah(completedDep.totalBill)}",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = extended.incomeContent
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(MaterialTheme.colorScheme.primary)
                                                .clickable {
                                                    val msg = PricingUtils.buildWhatsAppRecapText(
                                                        businessName = businessProfile.displayName,
                                                        deposit = completedDep,
                                                        isEnglish = isEnglish
                                                    )
                                                    PricingUtils.shareViaWhatsApp(context, msg, stall.phone)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .testTag("deposit_wa_recap_${stall.id}")
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = ModernIcons.Share2,
                                                    contentDescription = "Kirim Nota WA",
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = if (isEnglish) "Send WA" else "Nota WA",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                            }
                                        }
                                    }
                                }

                                // Secondary soft-red "Batalkan Setoran" button for Sedang Dititipkan / Selesai
                                if (pendingDep != null || completedDep != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val cancelShape = RoundedCornerShape(10.dp)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(38.dp)
                                            .clip(cancelShape)
                                            .background(extended.expenseContainer.copy(alpha = 0.85f))
                                            .border(
                                                width = 0.8.dp,
                                                color = extended.expenseContent.copy(alpha = 0.35f),
                                                shape = cancelShape
                                            )
                                            .clickable {
                                                stallToCancelDeposit = CancelStallDepositTarget(
                                                    stallName = stall.name,
                                                    depositIds = activeNonHolidayDeposits.map { it.deposit.id }
                                                )
                                            }
                                            .padding(horizontal = 12.dp)
                                            .testTag("deposit_cancel_button_${stall.id}")
                                    ) {
                                        Icon(
                                            imageVector = ModernIcons.XClose,
                                            contentDescription = null,
                                            tint = extended.expenseContent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isEnglish) "Cancel Delivery" else "Batalkan Setoran",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = extended.expenseContent,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Saved Deposits List Header
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.listSetoranTitle,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (allDeposits.isEmpty()) {
                    item {
                        Text(
                            text = strings.tidakAdaAktivitas,
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(allDeposits.take(5), key = { "recent_dep_${it.deposit.id}" }) { dep ->
                        Card(
                            onClick = { viewModel.selectDepositForDetail(dep) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .neumorphicSurface(cornerRadius = 14.dp, elevationScale = 0.7f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (dep.deposit.stallName.isNotBlank()) dep.deposit.stallName else strings.setoranLapakDefault,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (dep.isHoliday) {
                                            "${FormatUtils.formatDateDisplay(dep.deposit.date, isEnglish)} • ${strings.lapakLiburLabel}"
                                        } else {
                                            "${FormatUtils.formatDateDisplay(dep.deposit.date, isEnglish)} • ${strings.itemDikirimTemplate.format(dep.totalSent)}"
                                        },
                                        fontSize = 11.5.sp,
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
                                            .padding(horizontal = 9.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = strings.liburBadge,
                                            fontSize = 10.5.sp,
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
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Stall Header + Back + Date + Mode Toggle Card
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
                                        .neumorphicSurface(
                                            cornerRadius = 11.dp,
                                            containerColor = MaterialTheme.colorScheme.background,
                                            elevationScale = 0.6f
                                        )
                                        .clip(RoundedCornerShape(11.dp))
                                        .clickable {
                                            openedStallId = null
                                            editingDepositId = null
                                            isHolidayMode = false
                                            notes = ""
                                        }
                                        .testTag("deposit_stall_back_button")
                                ) {
                                    Icon(
                                        imageVector = ModernIcons.ChevronLeft,
                                        contentDescription = strings.kembali,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                if (stallPhotoModel != null) {
                                    AsyncImage(
                                        model = stallPhotoModel,
                                        contentDescription = currentStall.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                    )
                                } else {
                                    PastelIconContainer(
                                        icon = ModernIcons.Store,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        size = 38.dp,
                                        iconSize = 18.dp,
                                        cornerRadius = 11.dp
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentStall.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (editingDepositId != null) {
                                            if (isEnglish) "Edit Delivery Quantities" else "Edit Jumlah Setoran Lapak"
                                        } else if (currentStall.commissionPerItem > 0) {
                                            "Komisi lapak: ${FormatUtils.formatRupiah(currentStall.commissionPerItem)}/item"
                                        } else if (currentStall.address.isNotBlank()) {
                                            currentStall.address
                                        } else {
                                            strings.catatSetoran
                                        },
                                        fontSize = 11.5.sp,
                                        color = if (editingDepositId != null) extended.infoContent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (editingDepositId != null) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Compact Date Selector Row
                            Surface(
                                onClick = { datePickerDialog.show() },
                                shape = RoundedCornerShape(11.dp),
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
                                        .padding(horizontal = 11.dp, vertical = 9.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = ModernIcons.Calendar,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(7.dp))
                                        Text(
                                            text = strings.tanggalSetoran,
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = FormatUtils.formatDateDisplay(dateText, isEnglish),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Activity Mode Toggle: Setor Makanan vs Lapak Libur
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (!isHolidayMode) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .clickable { isHolidayMode = false }
                                        .padding(vertical = 8.dp)
                                        .testTag("deposit_mode_deliver")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = LucideUtensilsCrossedIcon,
                                            contentDescription = null,
                                            tint = if (!isHolidayMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.setorMakanan,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (!isHolidayMode) FontWeight.Bold else FontWeight.Medium,
                                            color = if (!isHolidayMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (isHolidayMode) StatusAmber else Color.Transparent)
                                        .clickable { isHolidayMode = true }
                                        .padding(vertical = 8.dp)
                                        .testTag("deposit_mode_holiday")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = ModernIcons.UmbrellaHoliday,
                                            contentDescription = null,
                                            tint = if (isHolidayMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.lapakLiburLabel,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isHolidayMode) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isHolidayMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (!isHolidayMode) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    label = { Text(strings.catatanTambahan, fontSize = 12.sp) },
                                    placeholder = { Text(strings.catatanHint, fontSize = 12.sp) },
                                    maxLines = 2,
                                    shape = RoundedCornerShape(12.dp),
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
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .neumorphicSurface(
                                    cornerRadius = 16.dp,
                                    accentBorderColor = StatusAmber.copy(alpha = 0.5f)
                                )
                                .testTag("holiday_card")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp)
                            ) {
                                PastelIconContainer(
                                    icon = ModernIcons.UmbrellaHoliday,
                                    accentColor = StatusAmber,
                                    size = 52.dp,
                                    iconSize = 24.dp,
                                    cornerRadius = 14.dp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = strings.pencatatanLapakLibur,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.lapakLiburDescTemplate.format(
                                        currentStall.name,
                                        FormatUtils.formatDateDisplay(dateText, isEnglish)
                                    ),
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    label = { Text(strings.alasanLiburLabel) },
                                    placeholder = { Text(strings.alasanLiburHint) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("holiday_notes_input")
                                )

                                Spacer(modifier = Modifier.height(12.dp))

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
                            shape = RoundedCornerShape(15.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    ) {
                                        Icon(
                                            imageVector = LucideUtensilsCrossedIcon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = strings.totalMakananDikirim,
                                            fontSize = 12.5.sp,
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
                                        .padding(horizontal = 11.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "$totalFoodCount ${strings.itemUnit}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // 1-Click "Salin Setoran Kemarin" Productivity Button
                    item {
                        val latestDeposit = remember(allDeposits, currentStall.id, currentStall.name) {
                            viewModel.getLatestDepositForStall(currentStall.id, currentStall.name)
                        }
                        val copyLabel = if (latestDeposit != null) {
                            val dateHint = FormatUtils.formatShortDate(latestDeposit.deposit.date, isEnglish)
                            if (isEnglish) "Copy Last Deposit ($dateHint)" else "Salin Setoran Kemarin ($dateHint)"
                        } else {
                            if (isEnglish) "Copy Last Deposit" else "Salin Setoran Kemarin"
                        }

                        OutlinedButton(
                            onClick = {
                                val latest = viewModel.getLatestDepositForStall(currentStall.id, currentStall.name)
                                if (latest == null || latest.items.isEmpty()) {
                                    viewModel.emitMessage(
                                        if (isEnglish) "No previous deposit found for ${currentStall.name}"
                                        else "Belum ada riwayat setoran sebelumnya untuk ${currentStall.name}"
                                    )
                                } else {
                                    val qMap = stallQuantities.getOrPut(currentStall.id) { mutableMapOf() }
                                    qMap.clear()

                                    // Reset existing draft items first
                                    for (i in draftItems.indices) {
                                        draftItems[i] = draftItems[i].copy(quantitySent = 0)
                                    }

                                    var copiedCount = 0
                                    latest.items.forEach { prevItem ->
                                        val matchedMenu = activeMenus.find { m ->
                                            (prevItem.menuId != null && m.id == prevItem.menuId) ||
                                                m.name.equals(prevItem.menuName.trim(), ignoreCase = true)
                                        }
                                        val existingIdx = draftItems.indexOfFirst { d ->
                                            (prevItem.menuId != null && d.menuId == prevItem.menuId) ||
                                                (matchedMenu != null && d.menuId == matchedMenu.id) ||
                                                d.menuName.equals(prevItem.menuName.trim(), ignoreCase = true)
                                        }

                                        if (existingIdx >= 0) {
                                            val cur = draftItems[existingIdx]
                                            draftItems[existingIdx] = cur.copy(quantitySent = prevItem.quantitySent)
                                            cur.menuId?.let { qMap[it] = prevItem.quantitySent }
                                            copiedCount += prevItem.quantitySent
                                        } else if (prevItem.quantitySent > 0) {
                                            val spEntry = matchedMenu?.let { m ->
                                                allStallPrices.find { it.stallId == currentStall.id && it.menuId == m.id }
                                            }
                                            val resolved = matchedMenu?.let { m ->
                                                PricingUtils.resolve(m, currentStall, spEntry)
                                            }
                                            val resolvedDepositPrice = resolved?.depositPrice ?: prevItem.priceSnapshot
                                            val resolvedConsumerPrice = resolved?.consumerPrice ?: prevItem.consumerPriceSnapshot
                                            val resolvedCommission = resolved?.commissionPerItem ?: prevItem.commissionSnapshot
                                            val targetMenuId = matchedMenu?.id ?: prevItem.menuId
                                            draftItems.add(
                                                DraftDepositItem(
                                                    tempId = System.currentTimeMillis() + draftItems.size,
                                                    menuId = targetMenuId,
                                                    menuName = matchedMenu?.name ?: prevItem.menuName,
                                                    priceSnapshot = resolvedDepositPrice,
                                                    consumerPriceSnapshot = resolvedConsumerPrice,
                                                    commissionSnapshot = resolvedCommission,
                                                    unit = matchedMenu?.unit ?: prevItem.unit,
                                                    photoUri = matchedMenu?.photoUri,
                                                    quantitySent = prevItem.quantitySent,
                                                    needsPriceInput = resolvedDepositPrice <= 0.0
                                                )
                                            )
                                            targetMenuId?.let { qMap[it] = prevItem.quantitySent }
                                            copiedCount += prevItem.quantitySent
                                        }
                                    }

                                    val shortDate = FormatUtils.formatShortDate(latest.deposit.date, isEnglish)
                                    viewModel.emitMessage(
                                        if (isEnglish) "Copied $copiedCount items from $shortDate"
                                        else "Menyalin $copiedCount item dari setoran $shortDate"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(13.dp),
                            border = BorderStroke(
                                1.dp,
                                if (latestDeposit != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("deposit_copy_yesterday_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = copyLabel,
                                tint = if (latestDeposit != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = copyLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (latestDeposit != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Draft Product Items List
                    items(draftItems, key = { "draft_${it.tempId}" }) { item ->
                        val idx = draftItems.indexOf(item)
                        val itemPhotoModel = remember(item.photoUri) {
                            ImageStorageHelper.resolvePhotoModel(item.photoUri)
                        }

                        Card(
                            shape = RoundedCornerShape(15.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .neumorphicSurface(cornerRadius = 15.dp, elevationScale = 0.8f)
                                .testTag("draft_item_${item.tempId}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                // Top row: Photo/Icon, Product Name, Soft Delete button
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
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                        } else {
                                            PastelIconContainer(
                                                icon = LucideUtensilsCrossedIcon,
                                                accentColor = MaterialTheme.colorScheme.primary,
                                                size = 38.dp,
                                                iconSize = 18.dp,
                                                cornerRadius = 10.dp
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.menuName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.5.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.consumerPriceSnapshot > 0.0) {
                                                Text(
                                                    text = "Jual ${FormatUtils.formatRupiah(item.consumerPriceSnapshot)} | Komisi ${FormatUtils.formatRupiah(item.commissionSnapshot)}",
                                                    fontSize = 10.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    SoftDeleteButton(
                                        size = 34.dp,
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

                                Spacer(modifier = Modifier.height(8.dp))

                                // Bottom row: Hak Anda Price Badge & Quantity Stepper
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 10.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(
                                                if (item.priceSnapshot > 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                                else StatusAmber.copy(alpha = 0.14f)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = if (item.priceSnapshot > 0) {
                                                "Hak Anda: ${FormatUtils.formatRupiah(item.priceSnapshot)} / ${item.unit}"
                                            } else {
                                                "${strings.belumDiisi} (${item.unit})"
                                            },
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (item.priceSnapshot > 0) MaterialTheme.colorScheme.primary else StatusAmber,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    ModernQuantityStepper(
                                        value = item.quantitySent,
                                        compact = true,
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

                                if ((item.needsPriceInput || item.priceSnapshot <= 0) && idx >= 0) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = strings.masukkanHargaLapak,
                                            fontSize = 11.sp,
                                            color = if (item.priceSnapshot <= 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        CompactRupiahInput(
                                            digits = if (item.priceSnapshot > 0) item.priceSnapshot.toLong().toString() else "",
                                            onDigitsChange = { digits ->
                                                val newP = digits.toDoubleOrNull() ?: 0.0
                                                draftItems[idx] = item.copy(
                                                    priceSnapshot = newP,
                                                    consumerPriceSnapshot = newP + item.commissionSnapshot
                                                )
                                            },
                                            placeholder = "0",
                                            height = 46.dp,
                                            modifier = Modifier.width(136.dp)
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
                                    val spEntry = allStallPrices.find {
                                        it.stallId == currentStall.id && it.menuId == menu.id
                                    }
                                    val resolved = PricingUtils.resolve(menu, currentStall, spEntry)

                                    DropdownMenuItem(
                                        text = {
                                            Text("${menu.name} - Hak ${FormatUtils.formatRupiah(resolved.depositPrice)} / ${menu.unit}")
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
                                                        priceSnapshot = resolved.depositPrice,
                                                        consumerPriceSnapshot = resolved.consumerPrice,
                                                        commissionSnapshot = resolved.commissionPerItem,
                                                        unit = menu.unit,
                                                        photoUri = menu.photoUri,
                                                        quantitySent = initialQ,
                                                        needsPriceInput = resolved.depositPrice <= 0.0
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
                        val activeEditId = editingDepositId
                        ModernPrimaryButton(
                            text = if (activeEditId != null) {
                                if (isEnglish) "Save Delivery Changes" else "Simpan Perubahan Setoran"
                            } else {
                                strings.simpanSetoran
                            },
                            icon = ModernIcons.Check,
                            onClick = {
                                val depositItems = draftItems.map {
                                    DepositItemEntity(
                                        id = it.existingItemId,
                                        depositId = activeEditId ?: 0L,
                                        menuId = it.menuId,
                                        menuName = it.menuName,
                                        priceSnapshot = it.priceSnapshot,
                                        consumerPriceSnapshot = it.consumerPriceSnapshot,
                                        commissionSnapshot = it.commissionSnapshot,
                                        unit = it.unit,
                                        quantitySent = it.quantitySent,
                                        quantitySold = 0,
                                        hasRecordedSale = false,
                                        resaleableQty = 0,
                                        damagedQty = 0,
                                        selfConsumedQty = 0
                                    )
                                }
                                if (activeEditId != null) {
                                    viewModel.updateDeposit(
                                        depositId = activeEditId,
                                        date = dateText,
                                        stallName = currentStall.name,
                                        notes = notes,
                                        items = depositItems,
                                        onSuccess = {
                                            notes = ""
                                            editingDepositId = null
                                            stallQuantities[currentStall.id]?.clear()
                                            openedStallId = null
                                        }
                                    )
                                } else {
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
                                }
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

    val cancelTarget = stallToCancelDeposit
    if (cancelTarget != null) {
        AlertDialog(
            onDismissRequest = { stallToCancelDeposit = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = if (isEnglish) "Cancel Delivery" else "Batalkan Setoran",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = if (isEnglish) {
                        "Cancel and withdraw delivery for stall ${cancelTarget.stallName}? Delivery and sales recap data for this stall on the selected date will be removed and status will return to Not Delivered."
                    } else {
                        "Batalkan dan tarik kembali setoran untuk lapak ${cancelTarget.stallName}? Data pengiriman dan rekap penjualan lapak ini pada tanggal tersebut akan dihapus dan status kembali ke Belum Setor."
                    },
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelStallDepositsForDate(
                            stallName = cancelTarget.stallName,
                            depositIds = cancelTarget.depositIds
                        )
                        stallToCancelDeposit = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.expenseContent,
                        contentColor = if (extended.isDark) Color(0xFF1F0E0E) else Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("confirm_cancel_deposit_button")
                ) {
                    Text(
                        text = if (isEnglish) "Yes, Cancel" else "Batalkan Setoran",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { stallToCancelDeposit = null }) {
                    Text(
                        text = strings.batal,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }
}
