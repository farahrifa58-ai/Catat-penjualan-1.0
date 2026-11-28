package com.example.ui.screens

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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.TranslationHelper
import com.example.ui.components.ModernIcons
import com.example.ui.components.ModernPrimaryButton
import com.example.ui.components.PastelIconContainer
import com.example.ui.components.PaymentStatusChip
import com.example.ui.components.SoftDeleteButton
import com.example.ui.components.neumorphicSurface
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.SoftDeleteIcon
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.viewmodel.MainViewModel
import com.example.util.FormatUtils
import com.example.util.PricingUtils

@Composable
fun DetailTransactionScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = TranslationHelper.get(language)
    val isEnglish = language == AppLanguage.ENGLISH
    val depositWithDetails by viewModel.selectedDepositForDetail.collectAsStateWithLifecycle()
    val allStalls by viewModel.allStalls.collectAsStateWithLifecycle()
    val businessProfile by viewModel.businessProfile.collectAsStateWithLifecycle()
    val extended = LocalExtendedColors.current

    var showPaymentDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val deposit = depositWithDetails
    if (deposit == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(strings.tidakAdaTransaksiDipilih)
        }
        return
    }

    val matchedStall = remember(allStalls, deposit.deposit.stallId, deposit.deposit.stallName) {
        allStalls.find { s ->
            (deposit.deposit.stallId != null && s.id == deposit.deposit.stallId) ||
                s.name.equals(deposit.deposit.stallName, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Transaction Overview Header Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .neumorphicSurface(cornerRadius = 18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PastelIconContainer(
                                icon = ModernIcons.Store,
                                accentColor = MaterialTheme.colorScheme.primary,
                                size = 44.dp,
                                iconSize = 21.dp,
                                cornerRadius = 13.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (deposit.deposit.stallName.isNotBlank()) deposit.deposit.stallName else strings.setoranLapakDefault,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = FormatUtils.formatDateDisplay(deposit.deposit.date, isEnglish),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (deposit.isHoliday) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(StatusAmber.copy(alpha = 0.15f))
                                    .border(1.dp, StatusAmber.copy(alpha = 0.3f), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = ModernIcons.UmbrellaHoliday,
                                        contentDescription = null,
                                        tint = StatusAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = strings.liburBadge,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusAmber
                                    )
                                }
                            }
                        } else {
                            PaymentStatusChip(status = deposit.paymentStatus, strings = strings)
                        }
                    }

                    if (deposit.deposit.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${strings.catatanPrefix} ${deposit.deposit.notes}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (deposit.isHoliday) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(StatusAmber.copy(alpha = 0.12f))
                                .padding(14.dp)
                        ) {
                            PastelIconContainer(
                                icon = ModernIcons.UmbrellaHoliday,
                                accentColor = StatusAmber,
                                size = 40.dp,
                                iconSize = 20.dp,
                                cornerRadius = 11.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = strings.lapakSedangLibur,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = strings.lapakLiburDetailDesc,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(14.dp))

                        // Stats breakdown row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(8.dp)
                            ) {
                                Column {
                                    Text(text = strings.dikirim, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(text = "${deposit.totalSent}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(extended.incomeContainer.copy(alpha = 0.7f))
                                    .padding(8.dp)
                            ) {
                                Column {
                                    Text(text = strings.terjual, fontSize = 11.sp, color = extended.incomeContent)
                                    Text(text = "${deposit.totalSold}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = extended.incomeContent)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(extended.warningContainer.copy(alpha = 0.7f))
                                    .padding(8.dp)
                            ) {
                                Column {
                                    Text(text = strings.sisa, fontSize = 11.sp, color = extended.warningContent)
                                    Text(text = "${deposit.totalRemaining}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = extended.warningContent)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Tagihan vs Pembayaran Box
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(text = strings.totalTagihanLapak, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = FormatUtils.formatRupiah(deposit.totalBill),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                val remColor = if (deposit.remainingBill > 0) extended.expenseContent else extended.incomeContent
                                Text(text = strings.sisaTagihanLapak, fontSize = 12.sp, color = remColor)
                                Text(
                                    text = FormatUtils.formatRupiah(deposit.remainingBill),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = remColor
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Action Buttons (Record/Update Sales, Add Payment) only if not holiday
        if (!deposit.isHoliday) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernPrimaryButton(
                        text = strings.inputPenjualanSingkat,
                        icon = ModernIcons.Pencil,
                        onClick = { viewModel.selectDepositForSales(deposit) },
                        height = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_edit_sales_button")
                    )

                    ModernPrimaryButton(
                        text = strings.catatBayarSingkat,
                        icon = ModernIcons.CreditCard,
                        onClick = { showPaymentDialog = true },
                        height = 48.dp,
                        gradientColors = listOf(Color(0xFF0F766E), Color(0xFF14B8A6)),
                        shadowColor = Color(0xFF0F766E),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_add_payment_button")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                ModernPrimaryButton(
                    text = if (isEnglish) "Send Receipt to Stall WhatsApp" else "Kirim Nota ke WhatsApp",
                    icon = ModernIcons.Share2,
                    onClick = {
                        val msg = PricingUtils.buildWhatsAppRecapText(
                            businessName = businessProfile.displayName,
                            deposit = deposit,
                            isEnglish = isEnglish
                        )
                        PricingUtils.shareViaWhatsApp(context, msg, matchedStall?.phone)
                    },
                    height = 46.dp,
                    gradientColors = listOf(Color(0xFF15803D), Color(0xFF16A34A)),
                    shadowColor = Color(0xFF15803D),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_whatsapp_recap_button")
                )
            }

            // 3. Itemized Food Details Section (Section 8)
            item {
                Text(
                    text = strings.rincianMenu,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

        items(deposit.items, key = { "det_item_${it.id}" }) { item ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .neumorphicSurface(cornerRadius = 12.dp, elevationScale = 0.7f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = item.menuName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = FormatUtils.formatRupiah(item.subtotalBill),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${strings.hargaPrefix} ${FormatUtils.formatRupiah(item.priceSnapshot)} / ${item.unit} • ${strings.dikirim}: ${item.quantitySent} • ${strings.terjual}: ${item.quantitySold} • ${strings.sisa}: ${item.remainingQty}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4. Payment History (Riwayat Pembayaran)
        item {
            Text(
                text = "${strings.riwayatPembayaran} (${deposit.payments.size})",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (deposit.payments.isEmpty()) {
            item {
                Text(
                    text = strings.belumAdaPembayaran,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(deposit.payments, key = { "det_pay_${it.id}" }) { payment ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .neumorphicSurface(cornerRadius = 12.dp, elevationScale = 0.7f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Column {
                            Text(
                                text = FormatUtils.formatRupiah(payment.amountPaid),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = extended.incomeContent
                            )
                            Text(
                                text = "${FormatUtils.formatDateDisplay(payment.paymentDate, isEnglish)} • ${strings.metodePrefix} ${localizePaymentMethod(payment.paymentMethod, strings)}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (payment.notes.isNotBlank()) {
                                Text(
                                    text = "${strings.catatanPrefix} ${payment.notes}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        SoftDeleteButton(
                            onClick = { viewModel.deletePayment(payment.id, deposit.deposit.id) },
                            contentDescription = strings.hapusPembayaran
                        )
                    }
                }
            }
        }
    }

        // 5. Delete Transaction Button
        item {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { showDeleteConfirmDialog = true },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, SoftDeleteIcon.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftDeleteIcon),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("detail_delete_deposit_button")
            ) {
                Icon(ModernIcons.Trash2, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.hapusTransaksi, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    // Payment Dialog
    if (showPaymentDialog) {
        AddPaymentDialog(
            remainingBill = deposit.remainingBill,
            strings = strings,
            onDismiss = { showPaymentDialog = false },
            onConfirm = { amount, date, method, notes ->
                viewModel.recordPayment(
                    depositId = deposit.deposit.id,
                    amount = amount,
                    date = date,
                    method = method,
                    notes = notes,
                    onSuccess = { showPaymentDialog = false }
                )
            }
        )
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text(strings.konfirmasiHapusTransaksi) },
            text = { Text(strings.konfirmasiHapusDesc) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.deleteDeposit(deposit.deposit.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.hapus)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(strings.batal)
                }
            }
        )
    }
}

private fun localizePaymentMethod(rawMethod: String, strings: AppStrings): String {
    return when (rawMethod.trim().lowercase()) {
        "tunai", "cash" -> strings.tunai
        "transfer", "bank transfer" -> strings.transfer
        "qris" -> strings.qris
        else -> rawMethod
    }
}

@Composable
fun AddPaymentDialog(
    remainingBill: Double,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, date: String, method: String, notes: String) -> Unit
) {
    var amountText by remember { mutableStateOf(if (remainingBill > 0) remainingBill.toLong().toString() else "0") }
    var method by remember { mutableStateOf("Tunai") }
    var notes by remember { mutableStateOf("") }
    val paymentDate = remember { FormatUtils.getTodayDateIso() }
    val methodOptions = listOf(
        "Tunai" to strings.tunai,
        "Transfer" to strings.transfer,
        "QRIS" to strings.qris
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.catatPembayaran) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${strings.sisaTagihanPrefix} ${FormatUtils.formatRupiah(remainingBill)}",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                val parsedAmt = amountText.toDoubleOrNull() ?: 0.0
                OutlinedTextField(
                    value = if (amountText.isEmpty()) "" else FormatUtils.formatNumber(parsedAmt),
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(strings.uangDiterima) },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                )

                Text(text = strings.metodePembayaran, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { method = key }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                                .testTag("payment_method_$key")
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.catatanLabel) },
                    placeholder = { Text(strings.catatanBayarHint) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    if (amount > 0) {
                        onConfirm(amount, paymentDate, method, notes)
                    }
                },
                modifier = Modifier.testTag("payment_save_confirm_button")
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
