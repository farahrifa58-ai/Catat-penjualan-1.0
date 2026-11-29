package com.example.ui.screens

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.ExpenseEntity
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.ExpenseTemplate
import com.example.model.TranslationHelper
import com.example.ui.components.AddOrEditExpenseDialog
import com.example.ui.components.ExpenseDetailDialog
import com.example.ui.components.ManageExpenseTemplatesDialog
import com.example.ui.components.ModernFilterPill
import com.example.ui.components.ModernIcons
import com.example.ui.components.ModernPrimaryButton
import com.example.ui.components.ModernPrimaryFab
import com.example.ui.components.NeumorphicCard
import com.example.ui.components.PastelIconContainer
import com.example.ui.components.SoftDeleteButton
import com.example.ui.components.StatCard
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.MainViewModel
import com.example.util.FormatUtils

@Composable
fun ExpenseScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = TranslationHelper.get(language)
    val isEnglish = language == AppLanguage.ENGLISH
    val allExpenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val templates by viewModel.expenseTemplates.collectAsStateWithLifecycle()
    val extended = LocalExtendedColors.current

    var selectedCategory by remember { mutableStateOf<String?>(null) } // null = All
    var dateFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }
    var prefillTemplate by remember { mutableStateOf<ExpenseTemplate?>(null) }
    var selectedExpenseForDetail by remember { mutableStateOf<ExpenseEntity?>(null) }
    var expenseToEdit by remember { mutableStateOf<ExpenseEntity?>(null) }
    var expenseToDelete by remember { mutableStateOf<ExpenseEntity?>(null) }
    var showManageTemplatesDialog by remember { mutableStateOf(false) }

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
                onClick = {
                    prefillTemplate = null
                    showAddDialog = true
                },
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
            // Soft Elevated Summary Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard(
                        title = strings.totalPengeluaranLabel,
                        value = FormatUtils.formatRupiah(totalAmount),
                        icon = ModernIcons.WalletCards,
                        iconTint = extended.expenseContent,
                        iconContainerColor = extended.expenseContainer,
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
                            iconTint = extended.warningContent,
                            iconContainerColor = extended.warningContainer,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = strings.totalModalBahanLabel,
                            value = FormatUtils.formatRupiah(capitalAmount),
                            icon = ModernIcons.PackageBox,
                            iconTint = extended.infoContent,
                            iconContainerColor = extended.infoContainer,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Template Cepat (1-Klik) Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEnglish) "Quick Templates (1-Tap)" else "Template Cepat (1-Klik)",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (isEnglish) "Tap card to edit & save, or tap + to record instantly"
                                else "Ketuk kartu untuk isi cepat, atau ketuk + untuk langsung catat",
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        val manageShape = RoundedCornerShape(50)
                        Box(
                            modifier = Modifier
                                .clip(manageShape)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                                .border(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), manageShape)
                                .clickable { showManageTemplatesDialog = true }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("expense_manage_templates_button")
                        ) {
                            Text(
                                text = if (isEnglish) "+ Manage" else "+ Kelola Template",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 2.dp)
                    ) {
                        templates.forEach { tpl ->
                            QuickExpenseTemplateCard(
                                template = tpl,
                                onOpenPrefilled = {
                                    prefillTemplate = tpl
                                    showAddDialog = true
                                },
                                onInstantRecord = {
                                    if (tpl.defaultAmount > 0.0) {
                                        viewModel.addExpense(
                                            title = tpl.title,
                                            category = tpl.category,
                                            amount = tpl.defaultAmount,
                                            date = todayIso,
                                            notes = tpl.defaultNotes
                                        )
                                    } else {
                                        prefillTemplate = tpl
                                        showAddDialog = true
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Category & Date Filter Pills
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
                        cornerRadius = 16.dp,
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
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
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
                                onClick = {
                                    prefillTemplate = null
                                    showAddDialog = true
                                },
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
                        onClick = { selectedExpenseForDetail = exp },
                        onDelete = { expenseToDelete = exp }
                    )
                }
            }
        }
    }

    // Expense Detail Modal (Full Info & Complete Notes)
    val detailExpense = selectedExpenseForDetail
    if (detailExpense != null) {
        val latestExpense = allExpenses.find { it.id == detailExpense.id } ?: detailExpense
        ExpenseDetailDialog(
            expense = latestExpense,
            strings = strings,
            isEnglish = isEnglish,
            onDismiss = { selectedExpenseForDetail = null },
            onEdit = {
                selectedExpenseForDetail = null
                expenseToEdit = latestExpense
            },
            onDelete = {
                selectedExpenseForDetail = null
                expenseToDelete = latestExpense
            }
        )
    }

    // Add Expense Dialog (Blank or Pre-filled from Template)
    if (showAddDialog) {
        AddOrEditExpenseDialog(
            strings = strings,
            isEnglish = isEnglish,
            defaultDate = todayIso,
            templates = templates,
            prefillTemplate = prefillTemplate,
            onDismiss = {
                showAddDialog = false
                prefillTemplate = null
            },
            onSave = { title, category, amount, date, notes ->
                viewModel.addExpense(
                    title = title,
                    category = category,
                    amount = amount,
                    date = date,
                    notes = notes,
                    onSuccess = {
                        showAddDialog = false
                        prefillTemplate = null
                    }
                )
            }
        )
    }

    // Edit Existing Expense Dialog
    val editTarget = expenseToEdit
    if (editTarget != null) {
        AddOrEditExpenseDialog(
            strings = strings,
            isEnglish = isEnglish,
            defaultDate = editTarget.date,
            templates = templates,
            editingExpense = editTarget,
            onDismiss = { expenseToEdit = null },
            onSave = { title, category, amount, date, notes ->
                viewModel.updateExpense(
                    expense = editTarget.copy(
                        title = title,
                        category = category,
                        amount = amount,
                        date = date,
                        notes = notes
                    ),
                    onSuccess = { expenseToEdit = null }
                )
            }
        )
    }

    // Manage Quick Templates Dialog
    if (showManageTemplatesDialog) {
        ManageExpenseTemplatesDialog(
            templates = templates,
            strings = strings,
            isEnglish = isEnglish,
            onDismiss = { showManageTemplatesDialog = false },
            onAddTemplate = { title, category, amount, notes ->
                viewModel.addExpenseTemplate(title, category, amount, notes)
            },
            onUpdateTemplate = { updated ->
                viewModel.updateExpenseTemplate(updated)
            },
            onDeleteTemplate = { id ->
                viewModel.deleteExpenseTemplate(id)
            }
        )
    }

    // Delete Expense Confirmation Dialog
    if (expenseToDelete != null) {
        AlertDialog(
            onDismissRequest = { expenseToDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            title = { Text(strings.hapus, fontWeight = FontWeight.Bold) },
            text = { Text("${strings.konfirmasiHapusPengeluaran}\n\"${expenseToDelete?.title}\"") },
            confirmButton = {
                Button(
                    onClick = {
                        expenseToDelete?.let { viewModel.deleteExpense(it.id) }
                        expenseToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.expenseContent,
                        contentColor = if (extended.isDark) Color(0xFF1F0E0E) else Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(strings.hapus, fontWeight = FontWeight.Bold)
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
private fun QuickExpenseTemplateCard(
    template: ExpenseTemplate,
    onOpenPrefilled: () -> Unit,
    onInstantRecord: () -> Unit
) {
    val extended = LocalExtendedColors.current
    val isCapital = template.category == ExpenseCategory.MODAL
    val accent = if (isCapital) extended.infoContent else extended.warningContent
    val accentBg = if (isCapital) extended.infoContainer else extended.warningContainer

    NeumorphicCard(
        cornerRadius = 14.dp,
        onClick = onOpenPrefilled,
        modifier = Modifier
            .widthIn(min = 142.dp, max = 195.dp)
            .testTag("expense_template_card_${template.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
        ) {
            PastelIconContainer(
                icon = if (isCapital) ModernIcons.PackageBox else ModernIcons.ReceiptText,
                accentColor = accent,
                containerColor = accentBg,
                size = 32.dp,
                iconSize = 15.dp,
                cornerRadius = 9.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = template.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (template.defaultAmount > 0.0) {
                        FormatUtils.formatRupiah(template.defaultAmount)
                    } else {
                        "Isi nominal"
                    },
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onInstantRecord)
                    .testTag("expense_template_quick_add_${template.id}")
            ) {
                Icon(
                    imageVector = ModernIcons.Plus,
                    contentDescription = "Catat cepat ${template.title}",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpenseRowCard(
    expense: ExpenseEntity,
    strings: AppStrings,
    isEnglish: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val extended = LocalExtendedColors.current
    val isCapital = expense.category == ExpenseCategory.MODAL
    val accent = if (isCapital) extended.infoContent else extended.warningContent
    val accentBg = if (isCapital) extended.infoContainer else extended.warningContainer
    val categoryLabel = if (isCapital) strings.totalModalBahanLabel else strings.totalBiayaOperasionalLabel

    NeumorphicCard(
        cornerRadius = 16.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expense_card_${expense.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            PastelIconContainer(
                icon = if (isCapital) ModernIcons.PackageBox else ModernIcons.ReceiptText,
                accentColor = accent,
                containerColor = accentBg,
                size = 40.dp,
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
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$categoryLabel • ${FormatUtils.formatShortDate(expense.date, isEnglish)}",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (expense.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = expense.notes,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "-${FormatUtils.formatRupiah(expense.amount)}",
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = extended.expenseContent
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
