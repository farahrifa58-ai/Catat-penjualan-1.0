package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.ExpenseEntity
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.TranslationHelper
import com.example.ui.components.ModernFilterPill
import com.example.ui.components.ModernIcons
import com.example.ui.components.ModernPrimaryButton
import com.example.ui.components.ModernPrimaryFab
import com.example.ui.components.NeumorphicCard
import com.example.ui.components.PastelIconContainer
import com.example.ui.components.SoftDeleteButton
import com.example.ui.components.StatCard
import com.example.ui.components.neumorphicSurface
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusRed
import com.example.ui.viewmodel.MainViewModel
import com.example.util.FormatUtils
import java.util.Calendar

@Composable
fun ExpenseScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = TranslationHelper.get(language)
    val isEnglish = language == AppLanguage.ENGLISH
    val allExpenses by viewModel.allExpenses.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf<String?>(null) } // null = All
    var dateFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }
    var expenseToDelete by remember { mutableStateOf<ExpenseEntity?>(null) }

    val todayIso = FormatUtils.getTodayDateIso()

    val filteredExpenses = remember(allExpenses, selectedCategory, dateFilter) {
        allExpenses.filter { exp ->
            val matchCat = selectedCategory == null || exp.category == selectedCategory
            val matchDate = when (dateFilter) {
                HistoryFilter.ALL -> true
                HistoryFilter.TODAY -> exp.date == todayIso
                HistoryFilter.WEEK -> exp.date >= FormatUtils.shiftDays(todayIso, -7)
                HistoryFilter.MONTH -> exp.date.take(7) == todayIso.take(7)
            }
            matchCat && matchDate
        }
    }

    val totalAmount = remember(filteredExpenses) { filteredExpenses.sumOf { it.amount } }
    val operationalAmount = remember(filteredExpenses) {
        filteredExpenses.filter { it.category == ExpenseCategory.OPERASIONAL }.sumOf { it.amount }
    }
    val capitalAmount = remember(filteredExpenses) {
        filteredExpenses.filter { it.category == ExpenseCategory.MODAL }.sumOf { it.amount }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ModernPrimaryFab(
                text = strings.tambahPengeluaran,
                icon = ModernIcons.Plus,
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("expense_add_fab")
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact Neumorphic Summary Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard(
                        title = strings.totalPengeluaranLabel,
                        value = FormatUtils.formatRupiah(totalAmount),
                        icon = ModernIcons.WalletCards,
                        iconTint = StatusRed,
                        compact = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatCard(
                            title = strings.totalBiayaOperasionalLabel,
                            value = FormatUtils.formatRupiah(operationalAmount),
                            icon = ModernIcons.ReceiptText,
                            iconTint = StatusAmber,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = strings.totalModalBahanLabel,
                            value = FormatUtils.formatRupiah(capitalAmount),
                            icon = ModernIcons.PackageBox,
                            iconTint = StatusBlue,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Category & Date Filter Pills (clean vertical separation)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 3.dp)
                    ) {
                        ModernFilterPill(
                            label = strings.filterSemua,
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null }
                        )
                        ModernFilterPill(
                            label = strings.kategoriOperasional,
                            selected = selectedCategory == ExpenseCategory.OPERASIONAL,
                            icon = ModernIcons.ReceiptText,
                            onClick = { selectedCategory = ExpenseCategory.OPERASIONAL }
                        )
                        ModernFilterPill(
                            label = strings.kategoriModal,
                            selected = selectedCategory == ExpenseCategory.MODAL,
                            icon = ModernIcons.PackageBox,
                            onClick = { selectedCategory = ExpenseCategory.MODAL }
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 3.dp)
                    ) {
                        ModernFilterPill(
                            label = strings.filterSemua,
                            selected = dateFilter == HistoryFilter.ALL,
                            icon = ModernIcons.Calendar,
                            activeContainerColor = MaterialTheme.colorScheme.secondary,
                            activeContentColor = MaterialTheme.colorScheme.onSecondary,
                            onClick = { dateFilter = HistoryFilter.ALL }
                        )
                        ModernFilterPill(
                            label = strings.filterHariIni,
                            selected = dateFilter == HistoryFilter.TODAY,
                            icon = ModernIcons.Calendar,
                            activeContainerColor = MaterialTheme.colorScheme.secondary,
                            activeContentColor = MaterialTheme.colorScheme.onSecondary,
                            onClick = { dateFilter = HistoryFilter.TODAY }
                        )
                        ModernFilterPill(
                            label = strings.filterMingguIni,
                            selected = dateFilter == HistoryFilter.WEEK,
                            icon = ModernIcons.Calendar,
                            activeContainerColor = MaterialTheme.colorScheme.secondary,
                            activeContentColor = MaterialTheme.colorScheme.onSecondary,
                            onClick = { dateFilter = HistoryFilter.WEEK }
                        )
                        ModernFilterPill(
                            label = strings.filterBulanIni,
                            selected = dateFilter == HistoryFilter.MONTH,
                            icon = ModernIcons.Calendar,
                            activeContainerColor = MaterialTheme.colorScheme.secondary,
                            activeContentColor = MaterialTheme.colorScheme.onSecondary,
                            onClick = { dateFilter = HistoryFilter.MONTH }
                        )
                    }
                }
            }

            if (filteredExpenses.isEmpty()) {
                item {
                    NeumorphicCard(
                        cornerRadius = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp)
                        ) {
                            PastelIconContainer(
                                icon = ModernIcons.WalletCards,
                                accentColor = MaterialTheme.colorScheme.primary,
                                size = 50.dp,
                                iconSize = 24.dp,
                                cornerRadius = 14.dp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = strings.belumAdaPengeluaran,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            ModernPrimaryButton(
                                text = strings.tambahPengeluaran,
                                icon = ModernIcons.Plus,
                                onClick = { showAddDialog = true },
                                height = 42.dp
                            )
                        }
                    }
                }
            } else {
                items(filteredExpenses, key = { "exp_${it.id}" }) { exp ->
                    ExpenseRowCard(
                        expense = exp,
                        strings = strings,
                        isEnglish = isEnglish,
                        onDelete = { expenseToDelete = exp }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddExpenseDialog(
            strings = strings,
            isEnglish = isEnglish,
            defaultDate = todayIso,
            onDismiss = { showAddDialog = false },
            onSave = { title, category, amount, date, notes ->
                viewModel.addExpense(
                    title = title,
                    category = category,
                    amount = amount,
                    date = date,
                    notes = notes,
                    onSuccess = { showAddDialog = false }
                )
            }
        )
    }

    if (expenseToDelete != null) {
        AlertDialog(
            onDismissRequest = { expenseToDelete = null },
            title = { Text(strings.hapus, fontWeight = FontWeight.Bold) },
            text = { Text("${strings.konfirmasiHapusPengeluaran}\n\"${expenseToDelete?.title}\"") },
            confirmButton = {
                Button(
                    onClick = {
                        expenseToDelete?.let { viewModel.deleteExpense(it.id) }
                        expenseToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                ) {
                    Text(strings.hapus, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { expenseToDelete = null }) {
                    Text(strings.batal)
                }
            }
        )
    }
}

@Composable
private fun ExpenseRowCard(
    expense: ExpenseEntity,
    strings: AppStrings,
    isEnglish: Boolean,
    onDelete: () -> Unit
) {
    val isCapital = expense.category == ExpenseCategory.MODAL
    val accent = if (isCapital) StatusBlue else StatusAmber
    val categoryLabel = if (isCapital) strings.totalModalBahanLabel else strings.totalBiayaOperasionalLabel

    NeumorphicCard(
        cornerRadius = 15.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expense_card_${expense.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            PastelIconContainer(
                icon = if (isCapital) ModernIcons.PackageBox else ModernIcons.ReceiptText,
                accentColor = accent,
                size = 38.dp,
                iconSize = 18.dp,
                cornerRadius = 11.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$categoryLabel • ${FormatUtils.formatShortDate(expense.date, isEnglish)}" +
                            if (expense.notes.isNotBlank()) " • ${expense.notes}" else "",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "-${FormatUtils.formatRupiah(expense.amount)}",
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = StatusRed
            )
            Spacer(modifier = Modifier.width(8.dp))
            SoftDeleteButton(
                onClick = onDelete,
                contentDescription = strings.hapus,
                size = 32.dp
            )
        }
    }
}

@Composable
private fun AddExpenseDialog(
    strings: AppStrings,
    isEnglish: Boolean,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, amount: Double, date: String, notes: String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExpenseCategory.OPERASIONAL) }
    var amountStr by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(defaultDate) }
    var notes by remember { mutableStateOf("") }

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
                text = strings.tambahPengeluaran,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        .neumorphicSurface(cornerRadius = 12.dp, elevationScale = 0.6f)
                        .clip(RoundedCornerShape(12.dp))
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
                    label = { Text("${strings.catatanLabel} (${strings.batal.let { if (isEnglish) "Optional" else "Opsional" }})", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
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
