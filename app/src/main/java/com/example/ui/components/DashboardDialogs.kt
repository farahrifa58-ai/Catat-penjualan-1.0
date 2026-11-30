package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppStrings
import com.example.model.DepositWithDetails
import com.example.ui.theme.LocalExtendedColors
import com.example.util.FormatUtils

enum class QuantityBreakdownType {
    SENT,
    SOLD,
    REMAINING
}

private data class BreakdownProductRow(
    val menuName: String,
    val unit: String,
    val sentQty: Int,
    val soldQty: Int,
    val remainingQty: Int,
    val subtotalBill: Double
)

private data class BreakdownStallGroup(
    val stallName: String,
    val primaryDeposit: DepositWithDetails,
    val isSaleRecorded: Boolean,
    val totalFocusQty: Int,
    val products: List<BreakdownProductRow>
)

@Composable
fun QuantityBreakdownDialog(
    type: QuantityBreakdownType,
    selectedDateIso: String,
    deposits: List<DepositWithDetails>,
    totalSent: Int,
    totalSold: Int,
    totalRemaining: Int,
    strings: AppStrings,
    isEnglish: Boolean,
    onOpenDepositDetail: (DepositWithDetails) -> Unit,
    onDismiss: () -> Unit
) {
    val extended = LocalExtendedColors.current

    val title = when (type) {
        QuantityBreakdownType.SENT -> if (isEnglish) "Delivered Items Breakdown" else "Rincian Barang Dikirim"
        QuantityBreakdownType.SOLD -> if (isEnglish) "Sold Items Breakdown" else "Rincian Barang Terjual"
        QuantityBreakdownType.REMAINING -> if (isEnglish) "Remaining Items Breakdown" else "Rincian Barang Sisa"
    }

    val accentColor = when (type) {
        QuantityBreakdownType.SENT -> extended.infoContent
        QuantityBreakdownType.SOLD -> extended.incomeContent
        QuantityBreakdownType.REMAINING -> extended.warningContent
    }
    val containerColor = when (type) {
        QuantityBreakdownType.SENT -> extended.infoContainer
        QuantityBreakdownType.SOLD -> extended.incomeContainer
        QuantityBreakdownType.REMAINING -> extended.warningContainer
    }
    val headerIcon = when (type) {
        QuantityBreakdownType.SENT -> ModernIcons.TruckOutline
        QuantityBreakdownType.SOLD -> ModernIcons.ShoppingBag
        QuantityBreakdownType.REMAINING -> ModernIcons.AlertTriangle
    }
    val totalFocusCount = when (type) {
        QuantityBreakdownType.SENT -> totalSent
        QuantityBreakdownType.SOLD -> totalSold
        QuantityBreakdownType.REMAINING -> totalRemaining
    }

    val stallGroups = remember(deposits, type, strings.setoranLapakDefault) {
        deposits
            .filter { !it.isHoliday && it.items.isNotEmpty() }
            .groupBy { dep ->
                dep.deposit.stallId?.let { "id_$it" }
                    ?: "name_${dep.deposit.stallName.trim().lowercase()}"
            }
            .values
            .mapNotNull { stallDeps ->
                val sample = stallDeps.first()
                val stallName = sample.deposit.stallName.ifBlank { strings.setoranLapakDefault }
                val allRecorded = stallDeps.all { it.isSaleRecorded }

                // Aggregate same products across deposits on the same date for this stall
                val productRows = stallDeps
                    .flatMap { it.items }
                    .groupBy { it.menuName.trim() }
                    .map { (menuName, groupedItems) ->
                        val sentQty = groupedItems.sumOf { it.quantitySent.coerceAtLeast(0) }
                        val soldQty = groupedItems.sumOf { it.quantitySold.coerceIn(0, it.quantitySent.coerceAtLeast(0)) }
                        val remQty = (sentQty - soldQty).coerceAtLeast(0)
                        val unit = groupedItems.firstOrNull()?.unit?.ifBlank { "pcs" } ?: "pcs"
                        val bill = groupedItems.sumOf { it.subtotalBill }
                        BreakdownProductRow(
                            menuName = menuName,
                            unit = unit,
                            sentQty = sentQty,
                            soldQty = soldQty,
                            remainingQty = remQty,
                            subtotalBill = bill
                        )
                    }
                    .filter { row ->
                        when (type) {
                            QuantityBreakdownType.SENT -> row.sentQty > 0
                            QuantityBreakdownType.SOLD -> row.soldQty > 0
                            QuantityBreakdownType.REMAINING -> row.remainingQty > 0
                        }
                    }
                    .sortedByDescending { row ->
                        when (type) {
                            QuantityBreakdownType.SENT -> row.sentQty
                            QuantityBreakdownType.SOLD -> row.soldQty
                            QuantityBreakdownType.REMAINING -> row.remainingQty
                        }
                    }

                if (productRows.isEmpty()) {
                    null
                } else {
                    val focusSum = productRows.sumOf { row ->
                        when (type) {
                            QuantityBreakdownType.SENT -> row.sentQty
                            QuantityBreakdownType.SOLD -> row.soldQty
                            QuantityBreakdownType.REMAINING -> row.remainingQty
                        }
                    }
                    BreakdownStallGroup(
                        stallName = stallName,
                        primaryDeposit = sample,
                        isSaleRecorded = allRecorded,
                        totalFocusQty = focusSum,
                        products = productRows
                    )
                }
            }
            .sortedByDescending { it.totalFocusQty }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                PastelIconContainer(
                    icon = headerIcon,
                    accentColor = accentColor,
                    containerColor = containerColor,
                    size = 38.dp,
                    iconSize = 19.dp,
                    cornerRadius = 11.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = FormatUtils.formatDateDisplay(selectedDateIso, isEnglish),
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(containerColor)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${FormatUtils.formatNumber(totalFocusCount)} ${strings.itemUnit}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("dashboard_quantity_breakdown_dialog")
            ) {
                // Consistent real-time formula bar: Dikirim - Terjual = Sisa
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (isEnglish) {
                            "Sent $totalSent − Sold $totalSold = Remaining $totalRemaining"
                        } else {
                            "Dikirim $totalSent − Terjual $totalSold = Sisa $totalRemaining"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (stallGroups.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(containerColor.copy(alpha = 0.4f))
                            .padding(vertical = 22.dp, horizontal = 14.dp)
                    ) {
                        val emptyText = when (type) {
                            QuantityBreakdownType.REMAINING -> if (totalSent > 0) {
                                if (isEnglish) "All delivered items have been sold!" else "Semua barang terjual habis, tidak ada sisa!"
                            } else {
                                if (isEnglish) "No deliveries recorded on this date." else "Belum ada pengiriman pada tanggal ini."
                            }
                            QuantityBreakdownType.SOLD -> if (isEnglish) {
                                "No sales recorded yet for this date."
                            } else {
                                "Belum ada penjualan tercatat pada tanggal ini."
                            }
                            QuantityBreakdownType.SENT -> if (isEnglish) {
                                "No items delivered on this date."
                            } else {
                                "Belum ada barang dikirim pada tanggal ini."
                            }
                        }
                        Text(
                            text = emptyText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    stallGroups.forEach { group ->
                        val cardShape = RoundedCornerShape(14.dp)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(extended.surfaceElevated)
                                .border(0.8.dp, extended.cardBorder, cardShape)
                                .clickable {
                                    onDismiss()
                                    onOpenDepositDetail(group.primaryDeposit)
                                }
                                .padding(horizontal = 11.dp, vertical = 9.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = ModernIcons.Store,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = group.stallName,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (type == QuantityBreakdownType.REMAINING && !group.isSaleRecorded) {
                                            Text(
                                                text = if (isEnglish) "Sales not recapped yet" else "Belum rekap penjualan",
                                                fontSize = 10.sp,
                                                color = extended.warningContent,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${group.totalFocusQty} ${strings.itemUnit}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accentColor
                                )
                            }

                            HorizontalDivider(
                                thickness = 0.7.dp,
                                color = extended.cardBorder
                            )

                            group.products.forEach { prod ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prod.menuName,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = when (type) {
                                                QuantityBreakdownType.REMAINING ->
                                                    if (isEnglish) "Sent ${prod.sentQty} • Sold ${prod.soldQty}"
                                                    else "Kirim ${prod.sentQty} • Terjual ${prod.soldQty}"
                                                QuantityBreakdownType.SOLD ->
                                                    if (isEnglish) "Of ${prod.sentQty} sent • ${FormatUtils.formatRupiah(prod.subtotalBill)}"
                                                    else "Dari ${prod.sentQty} kirim • ${FormatUtils.formatRupiah(prod.subtotalBill)}"
                                                QuantityBreakdownType.SENT ->
                                                    if (isEnglish) "Sold ${prod.soldQty} • Left ${prod.remainingQty}"
                                                    else "Terjual ${prod.soldQty} • Sisa ${prod.remainingQty}"
                                            },
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val qtyValue = when (type) {
                                        QuantityBreakdownType.SENT -> prod.sentQty
                                        QuantityBreakdownType.SOLD -> prod.soldQty
                                        QuantityBreakdownType.REMAINING -> prod.remainingQty
                                    }
                                    val qtyLabel = when (type) {
                                        QuantityBreakdownType.SENT -> if (isEnglish) "$qtyValue ${prod.unit}" else "$qtyValue ${prod.unit}"
                                        QuantityBreakdownType.SOLD -> "$qtyValue ${prod.unit}"
                                        QuantityBreakdownType.REMAINING -> if (isEnglish) "Left $qtyValue" else "Sisa $qtyValue"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(containerColor.copy(alpha = 0.7f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = qtyLabel,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dashboard_breakdown_close_button")
            ) {
                Text(
                    text = if (isEnglish) "Close" else "Tutup",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
