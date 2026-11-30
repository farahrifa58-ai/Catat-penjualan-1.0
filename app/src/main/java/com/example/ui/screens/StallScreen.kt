package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.MenuItemEntity
import com.example.data.local.entity.StallEntity
import com.example.data.local.entity.StallMenuPriceEntity
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.TranslationHelper
import com.example.ui.components.CompactRupiahInput
import com.example.ui.components.ModernIcons
import com.example.ui.components.ModernPrimaryFab
import com.example.ui.components.PastelIconContainer
import com.example.ui.components.SoftDeleteButton
import com.example.ui.components.SoftEditButton
import com.example.ui.components.neumorphicSurface
import com.example.ui.theme.StatusGreen
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScreenDestination
import com.example.util.FormatUtils
import com.example.util.PricingUtils

@Composable
fun StallScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = TranslationHelper.get(language)
    val isEnglish = language == AppLanguage.ENGLISH
    val stalls by viewModel.allStalls.collectAsStateWithLifecycle()
    val activeMenus by viewModel.activeMenuItems.collectAsStateWithLifecycle()
    val allPrices by viewModel.allStallPrices.collectAsStateWithLifecycle()

    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingStall by remember { mutableStateOf<StallEntity?>(null) }
    var detailStall by remember { mutableStateOf<StallEntity?>(null) }
    var stallToDelete by remember { mutableStateOf<StallEntity?>(null) }
    var showTrialLimitAlert by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ModernPrimaryFab(
                text = strings.tambahLapak,
                icon = ModernIcons.Plus,
                onClick = {
                    if (viewModel.isTrial && stalls.size >= com.example.util.AppConfig.TRIAL_MAX_STALLS) {
                        showTrialLimitAlert = true
                    } else {
                        editingStall = null
                        showAddEditDialog = true
                    }
                },
                modifier = Modifier.testTag("stall_fab_add")
            )
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Action banner: Go to Set Prices per Stall
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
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
                                text = strings.hargaKhususLapak,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = strings.aturHargaBerbedaDesc,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.navigateTo(ScreenDestination.ATUR_HARGA) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("stall_btn_manage_prices")
                        ) {
                            Icon(ModernIcons.Coins, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = strings.aturSingkat, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (stalls.isEmpty()) {
                item {
                    Text(
                        text = strings.lapakKosong,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items(stalls, key = { "stall_${it.id}" }) { stall ->
                    Card(
                        onClick = { detailStall = stall },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .neumorphicSurface(cornerRadius = 16.dp)
                            .testTag("stall_item_${stall.id}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Section 1: Top info row
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                PastelIconContainer(
                                    icon = ModernIcons.Store,
                                    accentColor = if (stall.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    size = 46.dp,
                                    iconSize = 22.dp,
                                    cornerRadius = 14.dp
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stall.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = if (stall.isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                    )
                                    if (stall.phone.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "WA: ${stall.phone}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = StatusGreen
                                        )
                                    }
                                    if (stall.address.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "📍 ${stall.address}",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (stall.commissionPerItem > 0) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Komisi: ${FormatUtils.formatRupiah(stall.commissionPerItem)}/item",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (stall.notes.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "📝 ${stall.notes}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Status badge chip
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (stall.isActive) StatusGreen.copy(alpha = 0.12f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (stall.isActive) strings.aktif else strings.nonaktif,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (stall.isActive) StatusGreen else MaterialTheme.colorScheme.outline
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Section 2: Clean action bar with divider
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${strings.statusPrefix} ${if (stall.isActive) strings.aktif else strings.nonaktif}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Switch(
                                        checked = stall.isActive,
                                        onCheckedChange = { viewModel.toggleStallActive(stall) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                                            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                        )
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { detailStall = stall },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .testTag("stall_detail_button_${stall.id}")
                                    ) {
                                        Text(
                                            text = if (isEnglish) "Prices & Commission" else "Harga & Komisi",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    SoftEditButton(
                                        onClick = {
                                            editingStall = stall
                                            showAddEditDialog = true
                                        },
                                        contentDescription = strings.editLapak,
                                        label = strings.editSingkat
                                    )

                                    SoftDeleteButton(
                                        onClick = { stallToDelete = stall },
                                        contentDescription = strings.hapusLapak
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Stall Dialog
    if (showAddEditDialog) {
        AddEditStallDialog(
            stall = editingStall,
            strings = strings,
            isEnglish = isEnglish,
            onDismiss = { showAddEditDialog = false },
            onSave = { name, address, phone, notes ->
                if (editingStall != null) {
                    viewModel.updateStall(
                        editingStall!!.copy(
                            name = name,
                            address = address,
                            phone = phone,
                            notes = notes
                        )
                    )
                } else {
                    viewModel.addStall(name = name, address = address, phone = phone, notes = notes)
                }
                showAddEditDialog = false
            }
        )
    }

    // Detail Lapak & Edit Komisi/Harga Khusus Dialog
    detailStall?.let { selected ->
        val freshStall = stalls.find { it.id == selected.id } ?: selected
        StallDetailCommissionDialog(
            stall = freshStall,
            activeMenus = activeMenus,
            allPrices = allPrices,
            strings = strings,
            isEnglish = isEnglish,
            onDismiss = { detailStall = null },
            onSaveStallInfoAndCommission = { newPhone, newComm ->
                if (newPhone != freshStall.phone) {
                    viewModel.updateStall(freshStall.copy(phone = newPhone, commissionPerItem = newComm))
                }
                viewModel.updateStallCommission(freshStall.copy(phone = newPhone), newComm)
            },
            onSaveCustomCommission = { menuId, customComm, resolvedPrice ->
                viewModel.setStallProductCommission(
                    stallId = freshStall.id,
                    menuId = menuId,
                    customCommission = customComm,
                    resolvedDepositPrice = resolvedPrice
                )
            },
            onAddProduct = { menu ->
                val resolved = PricingUtils.resolve(menu, freshStall, null)
                viewModel.setStallPrice(freshStall.id, menu.id, resolved.depositPrice)
            },
            onRemoveProduct = { menuId ->
                viewModel.removeStallProduct(freshStall.id, menuId)
            }
        )
    }

    // Delete Confirmation Dialog
    stallToDelete?.let { stall ->
        AlertDialog(
            onDismissRequest = { stallToDelete = null },
            title = { Text(strings.hapusLapak) },
            text = { Text("${strings.konfirmasiHapusLapak}: ${stall.name}?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteStall(stall.id)
                        stallToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.hapus)
                }
            },
            dismissButton = {
                TextButton(onClick = { stallToDelete = null }) {
                    Text(strings.batal)
                }
            }
        )
    }

    if (showTrialLimitAlert) {
        val limitName = "2 ${strings.lapakUnit}"
        AlertDialog(
            onDismissRequest = { showTrialLimitAlert = false },
            title = {
                Text(
                    text = strings.trialLimitTitleTemplate.format(limitName),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column {
                    Text(
                        text = strings.trialLimitDescTemplate.format(limitName),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = com.example.util.AppConfig.DEVELOPER_EMAIL,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:${com.example.util.AppConfig.DEVELOPER_EMAIL}")
                            putExtra(Intent.EXTRA_SUBJECT, "Upgrade Catat Jualan - Full Version")
                        }
                        try {
                            context.startActivity(Intent.createChooser(intent, strings.kirimEmailVia))
                        } catch (_: Exception) {}
                        showTrialLimitAlert = false
                    }
                ) {
                    Text(strings.hubungiViaEmail)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTrialLimitAlert = false }) {
                    Text(strings.tutup)
                }
            }
        )
    }
}

@Composable
fun AddEditStallDialog(
    stall: StallEntity?,
    strings: AppStrings,
    isEnglish: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (name: String, address: String, phone: String, notes: String) -> Unit
) {
    var name by remember { mutableStateOf(stall?.name ?: "") }
    var address by remember { mutableStateOf(stall?.address ?: "") }
    var phone by remember { mutableStateOf(stall?.phone ?: "") }
    var notes by remember { mutableStateOf(stall?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (stall == null) strings.tambahLapak else strings.editLapak) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.namaLapakLabel) },
                    placeholder = { Text(strings.contohLapakHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_stall_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (isEnglish) "WhatsApp Number (Optional)" else "No. WhatsApp Lapak (Opsional)") },
                    placeholder = { Text("08123456789") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_stall_phone_input")
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.alamatLapak) },
                    placeholder = { Text(strings.lokasiJalanLapakHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_stall_address_input")
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.catatanTambahan) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim(), address.trim(), phone.trim(), notes.trim())
                    }
                },
                modifier = Modifier.testTag("dialog_stall_save_button")
            ) {
                Text(strings.simpan)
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
fun StallDetailCommissionDialog(
    stall: StallEntity,
    activeMenus: List<MenuItemEntity>,
    allPrices: List<StallMenuPriceEntity>,
    strings: AppStrings,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSaveStallInfoAndCommission: (phone: String, commissionPerItem: Double) -> Unit,
    onSaveCustomCommission: (menuId: Long, customCommission: Double?, resolvedDepositPrice: Double) -> Unit,
    onAddProduct: (MenuItemEntity) -> Unit,
    onRemoveProduct: (menuId: Long) -> Unit
) {
    var phoneText by remember(stall.id, stall.phone) { mutableStateOf(stall.phone) }
    var commissionDigits by remember(stall.id, stall.commissionPerItem) {
        mutableStateOf(if (stall.commissionPerItem > 0) stall.commissionPerItem.toLong().toString() else "")
    }
    val previewComm = commissionDigits.toDoubleOrNull() ?: 0.0
    val previewStall = remember(stall, previewComm) { stall.copy(commissionPerItem = previewComm) }
    val stallPrices = remember(allPrices, stall.id) { allPrices.filter { it.stallId == stall.id } }
    val assignedIds = remember(stallPrices) { stallPrices.map { it.menuId }.toSet() }
    val assignedMenus = remember(activeMenus, assignedIds) { activeMenus.filter { it.id in assignedIds } }
    val unassignedMenus = remember(activeMenus, assignedIds) { activeMenus.filter { it.id !in assignedIds } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = stall.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isEnglish) "Stall Detail & Custom Pricing" else "Detail Lapak, WA & Komisi Khusus",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = phoneText,
                    onValueChange = { phoneText = it },
                    label = { Text(if (isEnglish) "WhatsApp Number" else "No. WhatsApp Lapak") },
                    placeholder = { Text("08123456789") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_stall_phone_input")
                )

                Text(
                    text = if (isEnglish) "Default Stall Commission (Rp / item)" else "Komisi Default Lapak (Rp / item)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompactRupiahInput(
                        digits = commissionDigits,
                        onDigitsChange = { commissionDigits = it },
                        placeholder = "0",
                        height = 46.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_stall_commission_input")
                    )
                    Button(
                        onClick = {
                            onSaveStallInfoAndCommission(phoneText.trim(), previewComm.coerceAtLeast(0.0))
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("detail_stall_save_commission_btn")
                    ) {
                        Text(strings.simpan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    text = if (isEnglish) "Products & Custom Commission" else "Produk & Komisi Khusus di Lapak Ini",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (assignedMenus.isEmpty()) {
                    Text(
                        text = strings.belumAdaProdukDiLapak,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    assignedMenus.forEach { menu ->
                        val spEntry = stallPrices.find { it.menuId == menu.id }
                        ProductCommissionRowInStall(
                            menu = menu,
                            stall = previewStall,
                            stallPrice = spEntry,
                            strings = strings,
                            isEnglish = isEnglish,
                            onSaveCustomCommission = { customComm, resolvedDep ->
                                onSaveCustomCommission(menu.id, customComm, resolvedDep)
                            },
                            onRemove = { onRemoveProduct(menu.id) }
                        )
                    }
                }

                if (unassignedMenus.isNotEmpty()) {
                    Text(
                        text = if (isEnglish) "Add product to this stall:" else "Tambah produk ke lapak ini:",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    unassignedMenus.forEach { m ->
                        val preview = PricingUtils.resolve(m, previewStall, null)
                        OutlinedButton(
                            onClick = { onAddProduct(m) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(ModernIcons.Plus, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${m.name} (Hak ${FormatUtils.formatRupiah(preview.depositPrice)})",
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (phoneText.trim() != stall.phone || previewComm != stall.commissionPerItem) {
                        onSaveStallInfoAndCommission(phoneText.trim(), previewComm.coerceAtLeast(0.0))
                    }
                    onDismiss()
                },
                modifier = Modifier.testTag("detail_stall_done_btn")
            ) {
                Text(strings.selesai)
            }
        }
    )
}
