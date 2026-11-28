package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.local.entity.MenuItemEntity
import com.example.data.local.entity.StallEntity
import com.example.data.local.entity.StallMenuPriceEntity
import com.example.model.DepositWithDetails
import com.example.model.PaymentStatus
import java.net.URLEncoder

data class StallProductPricing(
    val consumerPrice: Double,
    val commissionPerItem: Double,
    val depositPrice: Double,
    val hpp: Double,
    val netProfitPerItem: Double,
    val isCustomCommission: Boolean
)

object PricingUtils {

    /**
     * Resolves transparent consignment pricing for a product at a specific stall:
     *   Harga Setor (Hak Anda) = Harga Jual Konsumen - Komisi Lapak
     *   Untung Bersih / item   = Harga Setor - HPP Modal
     *
     * Supports per-product custom commission override at a stall, falling back to
     * the stall's default commissionPerItem, and stays backward-compatible with
     * legacy stall_prices records where menu.price was 0.
     */
    fun resolve(
        menu: MenuItemEntity,
        stall: StallEntity?,
        stallPrice: StallMenuPriceEntity?
    ): StallProductPricing {
        val defaultCommission = (stall?.commissionPerItem ?: 0.0).coerceAtLeast(0.0)
        val hasCustomCommission = stallPrice?.customCommission != null
        val effectiveCommission = (stallPrice?.customCommission ?: defaultCommission).coerceAtLeast(0.0)

        return if (menu.price > 0.0) {
            val consumer = menu.price.coerceAtLeast(0.0)
            val deposit = (consumer - effectiveCommission).coerceAtLeast(0.0)
            StallProductPricing(
                consumerPrice = consumer,
                commissionPerItem = effectiveCommission,
                depositPrice = deposit,
                hpp = menu.hpp.coerceAtLeast(0.0),
                netProfitPerItem = deposit - menu.hpp.coerceAtLeast(0.0),
                isCustomCommission = hasCustomCommission
            )
        } else if (stallPrice != null && stallPrice.price > 0.0) {
            // Legacy fallback: stall had a manual price before master consumer price was filled
            val deposit = stallPrice.price.coerceAtLeast(0.0)
            val consumer = deposit + effectiveCommission
            StallProductPricing(
                consumerPrice = consumer,
                commissionPerItem = effectiveCommission,
                depositPrice = deposit,
                hpp = menu.hpp.coerceAtLeast(0.0),
                netProfitPerItem = deposit - menu.hpp.coerceAtLeast(0.0),
                isCustomCommission = hasCustomCommission
            )
        } else {
            StallProductPricing(
                consumerPrice = 0.0,
                commissionPerItem = effectiveCommission,
                depositPrice = 0.0,
                hpp = menu.hpp.coerceAtLeast(0.0),
                netProfitPerItem = 0.0 - menu.hpp.coerceAtLeast(0.0),
                isCustomCommission = hasCustomCommission
            )
        }
    }

    /**
     * Builds a transparent, easy-to-read consignment settlement note for WhatsApp.
     */
    fun buildWhatsAppRecapText(
        businessName: String,
        deposit: DepositWithDetails,
        isEnglish: Boolean = false
    ): String {
        val stallName = deposit.deposit.stallName.ifBlank { if (isEnglish) "Partner Stall" else "Lapak Mitra" }
        val dateDisplay = FormatUtils.formatDateDisplay(deposit.deposit.date, isEnglish)
        val totalCommission = deposit.items.sumOf { it.totalCommission }
        val totalConsumer = deposit.items.sumOf { it.subtotalConsumerRevenue }
        val paymentLabel = when (deposit.paymentStatus) {
            PaymentStatus.PAID_IN_FULL -> if (isEnglish) "PAID IN FULL" else "LUNAS"
            PaymentStatus.PARTIALLY_PAID -> if (isEnglish) {
                "PARTIAL (Due: ${FormatUtils.formatRupiah(deposit.remainingBill)})"
            } else {
                "BAYAR SEBAGIAN (Sisa: ${FormatUtils.formatRupiah(deposit.remainingBill)})"
            }
            PaymentStatus.UNPAID -> if (isEnglish) "UNPAID" else "BELUM BAYAR"
        }

        return buildString {
            appendLine(if (isEnglish) "*CONSIGNMENT SETTLEMENT NOTE*" else "*NOTA REKAP TITIP JUAL*")
            appendLine("*$businessName*")
            appendLine("${if (isEnglish) "Stall" else "Lapak"}: $stallName")
            appendLine("${if (isEnglish) "Date" else "Tanggal"}: $dateDisplay")
            appendLine("----------------------------")
            deposit.items.forEachIndexed { idx, item ->
                val consumer = item.effectiveConsumerUnitPrice
                appendLine("${idx + 1}. *${item.menuName}*")
                if (isEnglish) {
                    appendLine("   Initial: ${item.quantitySent} | Sold: ${item.quantitySold} | Leftover/Return: ${item.remainingQty} ${item.unit}")
                    if (item.commissionSnapshot > 0.0) {
                        appendLine("   Sell: ${FormatUtils.formatRupiah(consumer)} | Comm: ${FormatUtils.formatRupiah(item.commissionSnapshot)} | Net: ${FormatUtils.formatRupiah(item.priceSnapshot)}")
                    } else {
                        appendLine("   Deposit Price: ${FormatUtils.formatRupiah(item.priceSnapshot)} / ${item.unit}")
                    }
                    appendLine("   Subtotal Deposit: *${FormatUtils.formatRupiah(item.subtotalBill)}*")
                } else {
                    appendLine("   Titipan Awal: ${item.quantitySent} | Terjual: ${item.quantitySold} | Sisa/Retur: ${item.remainingQty} ${item.unit}")
                    if (item.commissionSnapshot > 0.0) {
                        appendLine("   Harga Jual: ${FormatUtils.formatRupiah(consumer)} | Komisi Lapak: ${FormatUtils.formatRupiah(item.commissionSnapshot)} | Harga Setor: ${FormatUtils.formatRupiah(item.priceSnapshot)}")
                    } else {
                        appendLine("   Harga Setor: ${FormatUtils.formatRupiah(item.priceSnapshot)} / ${item.unit}")
                    }
                    appendLine("   Subtotal Setoran: *${FormatUtils.formatRupiah(item.subtotalBill)}*")
                }
            }
            appendLine("----------------------------")
            if (isEnglish) {
                appendLine("Initial Stock: ${deposit.totalSent} | Sold: ${deposit.totalSold} | Leftover/Return: ${deposit.totalRemaining}")
                if (totalCommission > 0.0) {
                    appendLine("Gross Sales: ${FormatUtils.formatRupiah(totalConsumer)}")
                    appendLine("Stall Commission Deduction: -${FormatUtils.formatRupiah(totalCommission)}")
                }
                appendLine("*Total Deposit Due: ${FormatUtils.formatRupiah(deposit.totalBill)}*")
                appendLine("Paid: ${FormatUtils.formatRupiah(deposit.totalPaid)} | Balance: ${FormatUtils.formatRupiah(deposit.remainingBill)}")
                appendLine("Status: *$paymentLabel*")
                appendLine("")
                append("Thank you for your partnership!")
            } else {
                appendLine("Titipan Awal: ${deposit.totalSent} | Terjual: ${deposit.totalSold} | Sisa/Retur: ${deposit.totalRemaining}")
                if (totalCommission > 0.0) {
                    appendLine("Omzet Jual Konsumen: ${FormatUtils.formatRupiah(totalConsumer)}")
                    appendLine("Potongan Komisi Lapak: -${FormatUtils.formatRupiah(totalCommission)}")
                }
                appendLine("*Total Uang Setoran: ${FormatUtils.formatRupiah(deposit.totalBill)}*")
                appendLine("Sudah Dibayar: ${FormatUtils.formatRupiah(deposit.totalPaid)} | Sisa Tagihan: ${FormatUtils.formatRupiah(deposit.remainingBill)}")
                appendLine("Status Bayar: *$paymentLabel*")
                appendLine("")
                append("Terima kasih atas kerja samanya!")
            }
        }
    }

    /**
     * Normalizes an Indonesian or international phone number into WhatsApp wa.me digits (e.g., 62812...).
     */
    fun normalizeWhatsAppPhone(rawPhone: String?): String? {
        if (rawPhone.isNullOrBlank()) return null
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.length < 8) return null
        return when {
            digits.startsWith("0") -> "62${digits.drop(1)}"
            digits.startsWith("62") -> digits
            else -> digits
        }
    }

    /**
     * Opens WhatsApp directly to the stall's WA number (if provided) with pre-filled recap message,
     * falling back to generic wa.me or Android Share sheet.
     */
    fun shareViaWhatsApp(context: Context, message: String, phone: String? = null) {
        try {
            val encoded = URLEncoder.encode(message, "UTF-8")
            val normalizedPhone = normalizeWhatsAppPhone(phone)
            val url = if (normalizedPhone != null) {
                "https://wa.me/$normalizedPhone?text=$encoded"
            } else {
                "https://wa.me/?text=$encoded"
            }
            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(waIntent)
        } catch (_: Exception) {
            try {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                }
                val chooser = Intent.createChooser(shareIntent, "Kirim Nota").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            } catch (_: Exception) {
                // Ignore if no target app is available
            }
        }
    }
}
