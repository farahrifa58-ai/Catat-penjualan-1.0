package com.example.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.ExpenseEntity
import com.example.model.AppStrings
import com.example.model.ExpenseTemplate
import com.example.ui.theme.LocalExtendedColors
import com.example.util.FormatUtils
import java.util.Calendar

@Composable
fun ExpenseDetailDialog(
    expense: ExpenseEntity,
    strings: AppStrings,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extended = LocalExtendedColors.current
    val isCapital = expense.category == ExpenseCategory.MODAL
    val categoryAccent = if (isCapital) extended.infoContent else extended.warningContent
    val categoryBg = if (isCapital) extended.infoContainer else extended.warningContainer
    val categoryLabel = if (isCapital) strings.kategoriModal else strings.kategoriOperasional

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                PastelIconContainer(
                    icon = if (isCapital) ModernIcons.PackageBox else ModernIcons.ReceiptText,
                    accentColor = categoryAccent,
                    containerColor = categoryBg,
                    size = 40.dp,
                    iconSize = 19.dp,
                    cornerRadius = 12.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEnglish) "Expense Details" else "Detail Pengeluaran",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = categoryLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = categoryAccent
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Highlight Nominal Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(extended.expenseContainer.copy(alpha = 0.7f))
                        .border(
                            0.8.dp,
                            extended.expenseContent.copy(alpha = 0.25f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = if (isEnglish) "Item / Expense Name" else "Nama Barang / Bahan",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = expense.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "-${FormatUtils.formatRupiah(expense.amount)}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = extended.expenseContent
                    )
                }

                // Category & Full Date/Time rows
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(extended.surfaceElevated)
                        .border(0.8.dp, extended.cardBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    DetailInfoRow(
                        label = strings.kategoriPengeluaran,
                        value = categoryLabel,
                        valueColor = categoryAccent
                    )
                    HorizontalDivider(color = extended.cardBorder, thickness = 0.8.dp)
                    DetailInfoRow(
                        label = if (isEnglish) "Full Date & Time" else "Tanggal & Waktu Lengkap",
                        value = FormatUtils.formatDateTimeFull(
                            isoDate = expense.date,
                            createdAtMillis = expense.createdAt,
                            isEnglish = isEnglish
                        ),
                        valueColor = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Full Notes Container (no truncation)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(extended.surfaceElevated)
                        .border(0.8.dp, extended.cardBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (isEnglish) "Full Notes" else "Catatan Lengkap",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = expense.notes.ifBlank {
                            if (isEnglish) "No additional notes recorded." else "Tidak ada catatan tambahan."
                        },
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        color = if (expense.notes.isBlank()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }

                // Quick Edit & Delete action row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val btnShape = RoundedCornerShape(12.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(btnShape)
                            .background(extended.editContainer)
                            .border(0.8.dp, extended.editContent.copy(alpha = 0.30f), btnShape)
                            .clickable(onClick = onEdit)
                            .testTag("expense_detail_edit_button")
                    ) {
                        Icon(
                            imageVector = ModernIcons.Pencil,
                            contentDescription = null,
                            tint = extended.editContent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isEnglish) "Edit" else "Edit",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = extended.editContent
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(btnShape)
                            .background(extended.deleteContainer)
                            .border(0.8.dp, extended.deleteContent.copy(alpha = 0.30f), btnShape)
                            .clickable(onClick = onDelete)
                            .testTag("expense_detail_delete_button")
                    ) {
                        Icon(
                            imageVector = ModernIcons.Trash2,
                            contentDescription = null,
                            tint = extended.deleteContent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.hapus,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = extended.deleteContent
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("expense_detail_close_button")
            ) {
                Text(
                    text = strings.tutup,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    )
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
fun AddOrEditExpenseDialog(
    strings: AppStrings,
    isEnglish: Boolean,
    defaultDate: String,
    templates: List<ExpenseTemplate>,
    editingExpense: ExpenseEntity? = null,
    prefillTemplate: ExpenseTemplate? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, amount: Double, date: String, notes: String) -> Unit
) {
    val context = LocalContext.current
    val extended = LocalExtendedColors.current
    val isEditing = editingExpense != null

    var title by remember(editingExpense?.id, prefillTemplate?.id) {
        mutableStateOf(editingExpense?.title ?: prefillTemplate?.title ?: "")
    }
    var category by remember(editingExpense?.id, prefillTemplate?.id) {
        mutableStateOf(editingExpense?.category ?: prefillTemplate?.category ?: ExpenseCategory.OPERASIONAL)
    }
    var amountStr by remember(editingExpense?.id, prefillTemplate?.id) {
        val initialAmt = editingExpense?.amount ?: prefillTemplate?.defaultAmount ?: 0.0
        mutableStateOf(if (initialAmt > 0.0) initialAmt.toLong().toString() else "")
    }
    var dateIso by remember(editingExpense?.id) {
        mutableStateOf(editingExpense?.date ?: defaultDate)
    }
    var notes by remember(editingExpense?.id, prefillTemplate?.id) {
        mutableStateOf(editingExpense?.notes ?: prefillTemplate?.defaultNotes ?: "")
    }

    val calendar = Calendar.getInstance()
    val datePicker = DatePickerDialog(
        context,
        { _, y, m, d -> dateIso = String.format("%04d-%02d-%02d", y, m + 1, d) },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val parsedAmount = amountStr.replace(".", "").replace(",", "").toDoubleOrNull() ?: 0.0
    val canSave = title.isNotBlank() && parsedAmount > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (isEditing) {
                    if (isEnglish) "Edit Expense" else "Edit Pengeluaran"
                } else {
                    strings.tambahPengeluaran
                },
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (!isEditing && templates.isNotEmpty()) {
                    Text(
                        text = if (isEnglish) "Quick Templates (1-Tap Fill)" else "Template Cepat (1-Klik Isi)",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        templates.forEach { tpl ->
                            val isSelected = title.equals(tpl.title, ignoreCase = true)
                            val tplShape = RoundedCornerShape(10.dp)
                            Box(
                                modifier = Modifier
                                    .clip(tplShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else extended.surfaceElevated
                                    )
                                    .border(
                                        0.8.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else extended.cardBorder,
                                        tplShape
                                    )
                                    .clickable {
                                        title = tpl.title
                                        category = tpl.category
                                        amountStr = if (tpl.defaultAmount > 0) tpl.defaultAmount.toLong().toString() else ""
                                        if (tpl.defaultNotes.isNotBlank()) {
                                            notes = tpl.defaultNotes
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (tpl.defaultAmount > 0) {
                                        "${tpl.title} • ${FormatUtils.formatRupiah(tpl.defaultAmount)}"
                                    } else {
                                        tpl.title
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Text(
                    text = strings.kategoriPengeluaran,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernFilterPill(
                        label = strings.totalBiayaOperasionalLabel,
                        selected = category == ExpenseCategory.OPERASIONAL,
                        icon = ModernIcons.ReceiptText,
                        onClick = { category = ExpenseCategory.OPERASIONAL },
                        modifier = Modifier.weight(1f)
                    )
                    ModernFilterPill(
                        label = strings.totalModalBahanLabel,
                        selected = category == ExpenseCategory.MODAL,
                        icon = ModernIcons.PackageBox,
                        onClick = { category = ExpenseCategory.MODAL },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.judulPengeluaran, fontSize = 12.sp) },
                    placeholder = { Text(strings.judulPengeluaranHint, fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_title_input")
                )

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { input -> amountStr = input.filter { it.isDigit() } },
                    label = { Text(strings.nominalPengeluaran, fontSize = 12.sp) },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input")
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(extended.surfaceElevated)
                        .border(0.8.dp, extended.cardBorder, RoundedCornerShape(12.dp))
                        .clickable { datePicker.show() }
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
                        Column {
                            Text(
                                text = strings.tanggalPengeluaran,
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FormatUtils.formatDateDisplay(dateIso, isEnglish),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = {
                        Text(
                            text = "${strings.catatanLabel} (${if (isEnglish) "Optional" else "Opsional"})",
                            fontSize = 12.sp
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_notes_input")
                )
            }
        },
        confirmButton = {
            ModernPrimaryButton(
                text = strings.simpan,
                enabled = canSave,
                onClick = { onSave(title, category, parsedAmount, dateIso, notes) },
                height = 42.dp,
                modifier = Modifier.testTag("expense_save_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.batal)
            }
        }
    )
}

@Composable
fun ManageExpenseTemplatesDialog(
    templates: List<ExpenseTemplate>,
    strings: AppStrings,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onAddTemplate: (title: String, category: String, defaultAmount: Double, defaultNotes: String) -> Unit,
    onUpdateTemplate: (ExpenseTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit
) {
    val extended = LocalExtendedColors.current
    var showCreateEditor by remember { mutableStateOf(false) }
    var editingTemplate by remember { mutableStateOf<ExpenseTemplate?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Column {
                Text(
                    text = if (isEnglish) "Manage Quick Templates" else "Kelola Template Pengeluaran",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.5.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isEnglish) "Add, edit, or delete recurring items & default amounts"
                    else "Tambah, ubah, atau hapus item rutin beserta nominal default",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (templates.isEmpty()) {
                    Text(
                        text = if (isEnglish) "No templates yet. Tap Add Template below."
                        else "Belum ada template. Ketuk Tambah Template di bawah.",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    templates.forEach { tpl ->
                        val isCapital = tpl.category == ExpenseCategory.MODAL
                        val catAccent = if (isCapital) extended.infoContent else extended.warningContent
                        val catBg = if (isCapital) extended.infoContainer else extended.warningContainer
                        val catLabel = if (isCapital) strings.totalModalBahanLabel else strings.totalBiayaOperasionalLabel

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(extended.surfaceElevated)
                                .border(0.8.dp, extended.cardBorder, RoundedCornerShape(13.dp))
                                .padding(horizontal = 10.dp, vertical = 9.dp)
                        ) {
                            PastelIconContainer(
                                icon = if (isCapital) ModernIcons.PackageBox else ModernIcons.ReceiptText,
                                accentColor = catAccent,
                                containerColor = catBg,
                                size = 34.dp,
                                iconSize = 16.dp,
                                cornerRadius = 10.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tpl.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$catLabel • ${FormatUtils.formatRupiah(tpl.defaultAmount)}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            SoftEditButton(
                                onClick = { editingTemplate = tpl },
                                contentDescription = "Edit ${tpl.title}",
                                size = 32.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            SoftDeleteButton(
                                onClick = { onDeleteTemplate(tpl.id) },
                                contentDescription = "${strings.hapus} ${tpl.title}",
                                size = 32.dp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                ModernPrimaryButton(
                    text = if (isEnglish) "+ Add New Template" else "+ Tambah Template Baru",
                    icon = ModernIcons.Plus,
                    onClick = { showCreateEditor = true },
                    height = 42.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_template_add_new_button")
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.tutup, fontWeight = FontWeight.Bold)
            }
        }
    )

    if (showCreateEditor || editingTemplate != null) {
        EditExpenseTemplateDialog(
            initial = editingTemplate,
            strings = strings,
            isEnglish = isEnglish,
            onDismiss = {
                showCreateEditor = false
                editingTemplate = null
            },
            onSave = { title, category, amount, notes ->
                val current = editingTemplate
                if (current != null) {
                    onUpdateTemplate(
                        current.copy(
                            title = title,
                            category = category,
                            defaultAmount = amount,
                            defaultNotes = notes
                        )
                    )
                } else {
                    onAddTemplate(title, category, amount, notes)
                }
                showCreateEditor = false
                editingTemplate = null
            }
        )
    }
}

@Composable
private fun EditExpenseTemplateDialog(
    initial: ExpenseTemplate?,
    strings: AppStrings,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, defaultAmount: Double, defaultNotes: String) -> Unit
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var category by remember(initial?.id) { mutableStateOf(initial?.category ?: ExpenseCategory.OPERASIONAL) }
    var amountStr by remember(initial?.id) {
        val amt = initial?.defaultAmount ?: 0.0
        mutableStateOf(if (amt > 0.0) amt.toLong().toString() else "")
    }
    var notes by remember(initial?.id) { mutableStateOf(initial?.defaultNotes ?: "") }

    val parsedAmount = amountStr.replace(".", "").replace(",", "").toDoubleOrNull() ?: 0.0
    val canSave = title.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = if (initial != null) {
                    if (isEnglish) "Edit Template" else "Edit Template"
                } else {
                    if (isEnglish) "New Expense Template" else "Template Pengeluaran Baru"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ModernFilterPill(
                        label = strings.totalBiayaOperasionalLabel,
                        selected = category == ExpenseCategory.OPERASIONAL,
                        icon = ModernIcons.ReceiptText,
                        onClick = { category = ExpenseCategory.OPERASIONAL },
                        modifier = Modifier.weight(1f)
                    )
                    ModernFilterPill(
                        label = strings.totalModalBahanLabel,
                        selected = category == ExpenseCategory.MODAL,
                        icon = ModernIcons.PackageBox,
                        onClick = { category = ExpenseCategory.MODAL },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isEnglish) "Template Name" else "Nama Template", fontSize = 12.sp) },
                    placeholder = { Text("Contoh: Gas Elpiji / Saos Sambal", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_title_input")
                )

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { input -> amountStr = input.filter { it.isDigit() } },
                    label = { Text(if (isEnglish) "Default Amount" else "Nominal Default", fontSize = 12.sp) },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_amount_input")
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isEnglish) "Default Notes (Optional)" else "Catatan Default (Opsional)", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, category, parsedAmount, notes) },
                enabled = canSave,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("template_save_button")
            ) {
                Text(strings.simpan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.batal)
            }
        }
    )
}
