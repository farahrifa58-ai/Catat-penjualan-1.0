package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.ExpenseEntity
import com.example.model.AppStrings
import com.example.model.BusinessProfile
import com.example.model.DepositWithDetails
import com.example.model.PaymentStatus
import com.example.model.ReportSummary
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ReportExportFormat(
    val extension: String,
    val mimeType: String
) {
    PDF("pdf", "application/pdf"),
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    PNG("png", "image/png")
}

object ReportExportHelper {

    private fun getExportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun buildBaseFileName(periodLabel: String): String {
        val safePeriod = periodLabel
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "laporan" }
        return "Laporan_CatatJualan_${safePeriod}_${FormatUtils.getTodayDateIso()}"
    }

    fun generateReportFile(
        context: Context,
        format: ReportExportFormat,
        businessProfile: BusinessProfile,
        periodLabel: String,
        stallFilterLabel: String,
        summary: ReportSummary,
        deposits: List<DepositWithDetails>,
        expenses: List<ExpenseEntity>,
        strings: AppStrings,
        isEnglish: Boolean
    ): File {
        val baseName = buildBaseFileName(periodLabel)
        val outFile = File(getExportsDir(context), "$baseName.${format.extension}")
        when (format) {
            ReportExportFormat.PDF -> generatePdfFile(
                outFile, businessProfile, periodLabel, stallFilterLabel, summary, deposits, expenses, strings, isEnglish
            )
            ReportExportFormat.XLSX -> generateXlsxFile(
                outFile, businessProfile, periodLabel, stallFilterLabel, summary, deposits, expenses, strings
            )
            ReportExportFormat.PNG -> generatePngFile(
                outFile, businessProfile, periodLabel, stallFilterLabel, summary, strings, isEnglish
            )
        }
        return outFile
    }

    fun saveReportToMediaStoreQPlus(
        context: Context,
        sourceFile: File,
        format: ReportExportFormat
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val resolver = context.contentResolver
        return try {
            val collection = if (format == ReportExportFormat.PNG) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            val relativePath = if (format == ReportExportFormat.PNG) {
                "${Environment.DIRECTORY_PICTURES}/CatatJualan"
            } else {
                "${Environment.DIRECTORY_DOWNLOADS}/CatatJualan"
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, sourceFile.name)
                put(MediaStore.MediaColumns.MIME_TYPE, format.mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(collection, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } catch (_: Exception) {
            null
        }
    }

    fun copyFileToUri(context: Context, sourceFile: File, targetUri: Uri): Boolean {
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } != null
        } catch (_: Exception) {
            false
        }
    }

    fun shareReportFile(
        context: Context,
        file: File,
        format: ReportExportFormat,
        businessProfile: BusinessProfile,
        periodLabel: String,
        summary: ReportSummary,
        strings: AppStrings
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val caption = buildString {
            append("${businessProfile.displayName} — ${strings.tabLaporan} ($periodLabel)\n")
            append("${strings.totalOmzet}: ${FormatUtils.formatRupiah(summary.totalRevenue)}\n")
            append("${strings.labaBersihLabel}: ${FormatUtils.formatRupiah(summary.netProfit)}")
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            putExtra(Intent.EXTRA_SUBJECT, "${businessProfile.displayName} - ${strings.tabLaporan}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, strings.bagikanLaporan)
        chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(chooser)
    }

    // =========================================================================
    // 1. PDF GENERATOR (A4 Multi-Page via android.graphics.pdf.PdfDocument)
    // =========================================================================
    private fun generatePdfFile(
        outFile: File,
        businessProfile: BusinessProfile,
        periodLabel: String,
        stallFilterLabel: String,
        summary: ReportSummary,
        deposits: List<DepositWithDetails>,
        expenses: List<ExpenseEntity>,
        strings: AppStrings,
        isEnglish: Boolean
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        val pdf = PdfDocument()
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DDF1E6")
            textSize = 10.5f
        }
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#146C43")
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#146C43")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4F5D57")
            textSize = 9.8f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A2421")
            textSize = 10.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3EFE9")
        }
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F4F7F5")
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D0DAD4")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE3DF")
            strokeWidth = 1f
        }

        fun nextPage(): Float {
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            return margin + 12f
        }

        // Top Banner
        canvas.drawRoundRect(
            RectF(margin, margin, pageWidth - margin, margin + 68f),
            12f, 12f, headerBgPaint
        )
        canvas.drawText(businessProfile.displayName, margin + 16f, margin + 28f, titlePaint)
        canvas.drawText(
            "${strings.tabLaporan} • $stallFilterLabel • $periodLabel",
            margin + 16f,
            margin + 48f,
            subtitlePaint
        )

        var y = margin + 88f

        // Financial & Volume Summary Card
        canvas.drawText(strings.summaryTitle, margin, y, sectionPaint)
        y += 10f
        val boxRect = RectF(margin, y, pageWidth - margin, y + 170f)
        canvas.drawRoundRect(boxRect, 10f, 10f, cardFillPaint)
        canvas.drawRoundRect(boxRect, 10f, 10f, cardBorderPaint)

        val col1X = margin + 14f
        val col2X = margin + contentWidth / 2f + 10f
        var rowY = y + 22f

        fun drawStatPair(x: Float, yPos: Float, label: String, value: String, valueColor: Int = Color.parseColor("#1A2421")) {
            canvas.drawText(label, x, yPos, labelPaint)
            valuePaint.color = valueColor
            canvas.drawText(value, x, yPos + 14f, valuePaint)
        }

        drawStatPair(
            col1X, rowY,
            "${strings.totalDikirim} / ${strings.totalTerjual} / ${strings.totalSisa}",
            "${summary.totalSent} / ${summary.totalSold} / ${summary.totalRemaining}"
        )
        drawStatPair(
            col2X, rowY,
            if (isEnglish) "Gross Revenue / Commission" else "Omzet Kotor / Komisi Lapak",
            "${FormatUtils.formatRupiah(summary.totalGrossConsumerRevenue)} (-${FormatUtils.formatRupiah(summary.totalCommission)})",
            Color.parseColor("#0F766E")
        )
        rowY += 36f

        drawStatPair(
            col1X, rowY,
            if (isEnglish) "Net Deposit Bill" else "Total Tagihan Setoran",
            FormatUtils.formatRupiah(summary.totalRevenue),
            Color.parseColor("#146C43")
        )
        drawStatPair(
            col2X, rowY,
            strings.totalUangDiterima,
            FormatUtils.formatRupiah(summary.totalCashReceived),
            Color.parseColor("#1D63B8")
        )
        rowY += 36f

        drawStatPair(
            col1X, rowY,
            strings.sisaPiutang,
            FormatUtils.formatRupiah(summary.totalReceivable),
            if (summary.totalReceivable > 0) Color.parseColor("#DC2626") else Color.parseColor("#146C43")
        )
        drawStatPair(
            col2X, rowY,
            if (isEnglish) "COGS & Expenses" else "Modal HPP & Pengeluaran",
            "${FormatUtils.formatRupiah(summary.totalCogs)} + ${FormatUtils.formatRupiah(summary.totalExpenses)}"
        )
        rowY += 36f

        drawStatPair(
            col1X, rowY,
            strings.labaKotorLabel,
            FormatUtils.formatRupiah(summary.grossProfit),
            Color.parseColor("#146C43")
        )
        drawStatPair(
            col2X, rowY,
            strings.labaBersihLabel,
            FormatUtils.formatRupiah(summary.netProfit),
            if (summary.netProfit >= 0) Color.parseColor("#146C43") else Color.parseColor("#DC2626")
        )

        y += 192f

        // Per-Stall Breakdown Table
        if (summary.stallPerformances.isNotEmpty()) {
            if (y > pageHeight - 110f) y = nextPage()
            canvas.drawText(strings.laporanPerLapak, margin, y, sectionPaint)
            y += 8f
            canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 20f), 6f, 6f, tableHeaderPaint)
            valuePaint.color = Color.parseColor("#146C43")
            canvas.drawText(strings.lapak, margin + 8f, y + 14f, valuePaint)
            canvas.drawText("${strings.kirimSingkat}/${strings.jualSingkat}/${strings.sisa}", margin + 165f, y + 14f, valuePaint)
            canvas.drawText(if (isEnglish) "Billable" else "Setoran", margin + 295f, y + 14f, valuePaint)
            canvas.drawText(strings.sisaPiutang, margin + 415f, y + 14f, valuePaint)
            y += 32f

            summary.stallPerformances.forEach { stall ->
                if (y > pageHeight - 60f) y = nextPage()
                valuePaint.color = Color.parseColor("#1A2421")
                canvas.drawText(stall.stallName.take(24), margin + 8f, y, valuePaint)
                canvas.drawText("${stall.totalSent} / ${stall.totalSold} / ${stall.totalRemaining}", margin + 165f, y, labelPaint)
                canvas.drawText(FormatUtils.formatRupiah(stall.revenue), margin + 295f, y, labelPaint)
                valuePaint.color = if (stall.receivable > 0) Color.parseColor("#DC2626") else Color.parseColor("#146C43")
                canvas.drawText(FormatUtils.formatRupiah(stall.receivable), margin + 415f, y, valuePaint)
                y += 16f
                canvas.drawLine(margin, y - 4f, pageWidth - margin, y - 4f, dividerPaint)
            }
            y += 12f
        }

        // Per-Menu Breakdown Table
        if (summary.bestSellingItems.isNotEmpty()) {
            if (y > pageHeight - 110f) y = nextPage()
            canvas.drawText(if (isEnglish) "Breakdown per Menu" else "Rincian per Menu", margin, y, sectionPaint)
            y += 8f
            canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 20f), 6f, 6f, tableHeaderPaint)
            valuePaint.color = Color.parseColor("#146C43")
            canvas.drawText("Menu", margin + 8f, y + 14f, valuePaint)
            canvas.drawText(strings.terjual, margin + 210f, y + 14f, valuePaint)
            canvas.drawText(strings.sisa, margin + 290f, y + 14f, valuePaint)
            canvas.drawText(if (isEnglish) "Revenue" else "Omzet Setoran", margin + 370f, y + 14f, valuePaint)
            y += 32f

            summary.bestSellingItems.forEach { menuPerf ->
                if (y > pageHeight - 60f) y = nextPage()
                valuePaint.color = Color.parseColor("#1A2421")
                canvas.drawText(menuPerf.menuName.take(28), margin + 8f, y, valuePaint)
                canvas.drawText("${menuPerf.totalSold}", margin + 210f, y, labelPaint)
                canvas.drawText("${menuPerf.totalRemaining}", margin + 290f, y, labelPaint)
                canvas.drawText(FormatUtils.formatRupiah(menuPerf.revenue), margin + 370f, y, valuePaint)
                y += 16f
                canvas.drawLine(margin, y - 4f, pageWidth - margin, y - 4f, dividerPaint)
            }
            y += 12f
        }

        // Expenses Section
        if (expenses.isNotEmpty()) {
            if (y > pageHeight - 90f) y = nextPage()
            canvas.drawText("${strings.pengeluaranOperasionalDanModal} (${expenses.size})", margin, y, sectionPaint)
            y += 14f
            expenses.forEach { exp ->
                if (y > pageHeight - 50f) y = nextPage()
                val catLabel = if (exp.category == ExpenseCategory.MODAL) strings.totalModalBahanLabel else strings.totalBiayaOperasionalLabel
                valuePaint.color = Color.parseColor("#1A2421")
                canvas.drawText("${FormatUtils.formatShortDate(exp.date, isEnglish)} • ${exp.title.take(26)} ($catLabel)", margin + 4f, y, labelPaint)
                valuePaint.color = Color.parseColor("#DC2626")
                canvas.drawText("-${FormatUtils.formatRupiah(exp.amount)}", pageWidth - margin - 110f, y, valuePaint)
                y += 15f
            }
            y += 12f
        }

        // Transactions Section
        if (deposits.isNotEmpty()) {
            if (y > pageHeight - 90f) y = nextPage()
            canvas.drawText("${strings.tabRiwayat} (${deposits.size})", margin, y, sectionPaint)
            y += 14f
            deposits.forEach { d ->
                if (y > pageHeight - 50f) y = nextPage()
                val statusLabel = when {
                    d.isHoliday -> strings.liburBadge
                    d.paymentStatus == PaymentStatus.PAID_IN_FULL -> strings.statusLunas
                    d.paymentStatus == PaymentStatus.PARTIALLY_PAID -> strings.statusDibayarSebagian
                    else -> strings.statusBelumLunas
                }
                val line = "${FormatUtils.formatShortDate(d.deposit.date, isEnglish)} | ${d.deposit.stallName.take(20)} | ${d.totalSold}/${d.totalSent} | ${FormatUtils.formatRupiah(d.totalBill)} ($statusLabel)"
                canvas.drawText(line, margin + 4f, y, labelPaint)
                y += 14f
            }
        }

        pdf.finishPage(page)
        FileOutputStream(outFile).use { fos ->
            pdf.writeTo(fos)
        }
        pdf.close()
    }

    // =========================================================================
    // 2. PNG SUMMARY IMAGE GENERATOR (Sharp 1080px WhatsApp-Ready Card)
    // =========================================================================
    private fun generatePngFile(
        outFile: File,
        businessProfile: BusinessProfile,
        periodLabel: String,
        stallFilterLabel: String,
        summary: ReportSummary,
        strings: AppStrings,
        isEnglish: Boolean
    ) {
        val width = 1080
        val extraStallsHeight = (summary.stallPerformances.take(5).size * 66)
        val height = 1040 + extraStallsHeight
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Soft Neumorphism Light background
        canvas.drawColor(Color.parseColor("#EEF2F0"))

        val pad = 52f
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#146C43") }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F4F7F5") }
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D0DAD4") }
        val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DDF1E6")
            textSize = 26f
        }
        val titleDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A2421")
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4F5D57")
            textSize = 24f
        }
        val metricValue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A2421")
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Top Header Card
        canvas.drawRoundRect(RectF(pad, pad, width - pad, pad + 170f), 32f, 32f, headerPaint)
        canvas.drawText(businessProfile.displayName, pad + 36f, pad + 72f, whiteTitle)
        canvas.drawText("${strings.tabLaporan} • $periodLabel", pad + 36f, pad + 114f, whiteSub)
        canvas.drawText("$stallFilterLabel • ${FormatUtils.formatDateDisplay(FormatUtils.getTodayDateIso(), isEnglish)}", pad + 36f, pad + 148f, whiteSub)

        fun drawNeuTile(left: Float, top: Float, right: Float, bottom: Float, label: String, value: String, valueColor: Int) {
            canvas.drawRoundRect(RectF(left + 6f, top + 6f, right + 6f, bottom + 6f), 28f, 28f, shadowPaint)
            canvas.drawRoundRect(RectF(left, top, right, bottom), 28f, 28f, cardPaint)
            canvas.drawText(label, left + 28f, top + 54f, mutedText)
            metricValue.color = valueColor
            canvas.drawText(value, left + 28f, top + 106f, metricValue)
        }

        val gap = 28f
        val colW = (width - pad * 2 - gap) / 2f
        var curY = pad + 206f

        drawNeuTile(pad, curY, pad + colW, curY + 142f, strings.totalDikirim, "${summary.totalSent} ${strings.itemUnit}", Color.parseColor("#146C43"))
        drawNeuTile(pad + colW + gap, curY, width - pad, curY + 142f, strings.totalTerjual, "${summary.totalSold} ${strings.itemUnit}", Color.parseColor("#198754"))
        curY += 166f

        drawNeuTile(pad, curY, pad + colW, curY + 142f, strings.totalOmzet, FormatUtils.formatRupiah(summary.totalRevenue), Color.parseColor("#146C43"))
        drawNeuTile(pad + colW + gap, curY, width - pad, curY + 142f, strings.totalUangDiterima, FormatUtils.formatRupiah(summary.totalCashReceived), Color.parseColor("#1D63B8"))
        curY += 166f

        drawNeuTile(pad, curY, pad + colW, curY + 142f, strings.hppTerjualLabel, FormatUtils.formatRupiah(summary.totalCogs), Color.parseColor("#0F766E"))
        drawNeuTile(pad + colW + gap, curY, width - pad, curY + 142f, strings.totalPengeluaranLabel, FormatUtils.formatRupiah(summary.totalExpenses), Color.parseColor("#D97706"))
        curY += 172f

        // Highlight Net Profit Card
        val netColor = if (summary.netProfit >= 0) Color.parseColor("#146C43") else Color.parseColor("#DC2626")
        canvas.drawRoundRect(RectF(pad + 6f, curY + 6f, width - pad + 6f, curY + 168f + 6f), 30f, 30f, shadowPaint)
        canvas.drawRoundRect(RectF(pad, curY, width - pad, curY + 168f), 30f, 30f, cardPaint)
        canvas.drawText(strings.labaBersihLabel, pad + 32f, curY + 54f, titleDark)
        metricValue.color = netColor
        metricValue.textSize = 46f
        canvas.drawText(FormatUtils.formatRupiah(summary.netProfit), pad + 32f, curY + 114f, metricValue)
        metricValue.textSize = 34f
        canvas.drawText(strings.rumusLabaBersihHint, pad + 32f, curY + 148f, mutedText)

        curY += 200f

        if (summary.stallPerformances.isNotEmpty()) {
            canvas.drawText(strings.laporanPerLapak, pad, curY, titleDark)
            curY += 24f
            summary.stallPerformances.take(5).forEach { stall ->
                canvas.drawRoundRect(RectF(pad, curY, width - pad, curY + 54f), 16f, 16f, cardPaint)
                canvas.drawText("${stall.stallName} (${stall.totalSold}/${stall.totalSent})", pad + 22f, curY + 36f, mutedText)
                metricValue.textSize = 26f
                metricValue.color = Color.parseColor("#146C43")
                canvas.drawText(FormatUtils.formatRupiah(stall.revenue), width - pad - 240f, curY + 36f, metricValue)
                curY += 64f
            }
        }

        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()
    }

    // =========================================================================
    // 3. PURE-KOTLIN OOXML (.XLSX) MULTI-SHEET WORKBOOK GENERATOR WITH =SUM(...)
    // =========================================================================
    private data class FormulaCell(val formula: String, val cachedValue: Number)
    private data class BoldTextCell(val text: String)

    private fun generateXlsxFile(
        outFile: File,
        businessProfile: BusinessProfile,
        periodLabel: String,
        stallFilterLabel: String,
        summary: ReportSummary,
        deposits: List<DepositWithDetails>,
        expenses: List<ExpenseEntity>,
        strings: AppStrings
    ) {
        // Sheet 1: Ringkasan
        val sheet1Rows = mutableListOf<List<Any>>(
            listOf(BoldTextCell(businessProfile.displayName), "${strings.tabLaporan} ($periodLabel)"),
            listOf(strings.lapak, stallFilterLabel),
            listOf(strings.totalDikirim, summary.totalSent),
            listOf(strings.totalTerjual, summary.totalSold),
            listOf(strings.totalSisa, summary.totalRemaining),
            listOf("Omzet Kotor", summary.totalGrossConsumerRevenue.toLong()),
            listOf("Komisi Lapak", summary.totalCommission.toLong()),
            listOf(strings.totalOmzet, summary.totalRevenue.toLong()),
            listOf(strings.totalUangDiterima, summary.totalCashReceived.toLong()),
            listOf(strings.sisaPiutang, summary.totalReceivable.toLong()),
            listOf(strings.hppTerjualLabel, summary.totalCogs.toLong()),
            listOf(strings.totalBiayaOperasionalLabel, summary.totalOperationalExpense.toLong()),
            listOf(strings.totalModalBahanLabel, summary.totalCapitalExpense.toLong()),
            listOf(strings.totalPengeluaranLabel, summary.totalExpenses.toLong()),
            listOf(strings.labaKotorLabel, summary.grossProfit.toLong()),
            listOf(BoldTextCell(strings.labaBersihLabel), summary.netProfit.toLong())
        )

        // Sheet 2: Per Lapak (with =SUM(...) totals row)
        val sheet2Rows = mutableListOf<List<Any>>(
            listOf(strings.lapak, strings.dikirim, strings.terjual, strings.sisa, strings.totalOmzet, strings.uangDiterima, strings.sisaPiutang, strings.menuTerlarisPerLapak)
        )
        summary.stallPerformances.forEach { sp ->
            sheet2Rows.add(
                listOf(
                    sp.stallName,
                    sp.totalSent,
                    sp.totalSold,
                    sp.totalRemaining,
                    sp.revenue.toLong(),
                    sp.cashReceived.toLong(),
                    sp.receivable.toLong(),
                    sp.topMenuName
                )
            )
        }
        if (summary.stallPerformances.isNotEmpty()) {
            val endRow = summary.stallPerformances.size + 1
            sheet2Rows.add(
                listOf(
                    BoldTextCell("TOTAL"),
                    FormulaCell("SUM(B2:B$endRow)", summary.stallPerformances.sumOf { it.totalSent }),
                    FormulaCell("SUM(C2:C$endRow)", summary.stallPerformances.sumOf { it.totalSold }),
                    FormulaCell("SUM(D2:D$endRow)", summary.stallPerformances.sumOf { it.totalRemaining }),
                    FormulaCell("SUM(E2:E$endRow)", summary.stallPerformances.sumOf { it.revenue.toLong() }),
                    FormulaCell("SUM(F2:F$endRow)", summary.stallPerformances.sumOf { it.cashReceived.toLong() }),
                    FormulaCell("SUM(G2:G$endRow)", summary.stallPerformances.sumOf { it.receivable.toLong() }),
                    ""
                )
            )
        }

        // Sheet 3: Per Menu (with =SUM(...) totals row)
        val sheet3Rows = mutableListOf<List<Any>>(
            listOf(strings.namaMenu, strings.terjual, strings.sisa, "Rusak", strings.totalOmzet)
        )
        summary.bestSellingItems.forEach { mp ->
            sheet3Rows.add(
                listOf(
                    mp.menuName,
                    mp.totalSold,
                    mp.totalRemaining,
                    mp.totalDamaged,
                    mp.revenue.toLong()
                )
            )
        }
        if (summary.bestSellingItems.isNotEmpty()) {
            val endRow = summary.bestSellingItems.size + 1
            sheet3Rows.add(
                listOf(
                    BoldTextCell("TOTAL"),
                    FormulaCell("SUM(B2:B$endRow)", summary.bestSellingItems.sumOf { it.totalSold }),
                    FormulaCell("SUM(C2:C$endRow)", summary.bestSellingItems.sumOf { it.totalRemaining }),
                    FormulaCell("SUM(D2:D$endRow)", summary.bestSellingItems.sumOf { it.totalDamaged }),
                    FormulaCell("SUM(E2:E$endRow)", summary.bestSellingItems.sumOf { it.revenue.toLong() })
                )
            )
        }

        // Sheet 4: Transaksi (with =SUM(...) totals row)
        val sheet4Rows = mutableListOf<List<Any>>(
            listOf(strings.tanggalSetoran, strings.lapak, strings.dikirim, strings.terjual, strings.sisa, "Omzet Kotor", "Komisi Lapak", strings.tagihanLabel, strings.uangDiterima, strings.sisaPiutang, "Status")
        )
        deposits.forEach { d ->
            val statusLabel = when {
                d.isHoliday -> strings.lapakLiburLabel
                d.paymentStatus == PaymentStatus.PAID_IN_FULL -> strings.statusLunas
                d.paymentStatus == PaymentStatus.PARTIALLY_PAID -> strings.statusDibayarSebagian
                else -> strings.statusBelumLunas
            }
            val grossConsumer = d.items.sumOf { it.subtotalConsumerRevenue }.toLong()
            val commission = d.items.sumOf { it.totalCommission }.toLong()
            sheet4Rows.add(
                listOf(
                    d.deposit.date,
                    d.deposit.stallName,
                    d.totalSent,
                    d.totalSold,
                    d.totalRemaining,
                    grossConsumer,
                    commission,
                    d.totalBill.toLong(),
                    d.totalPaid.toLong(),
                    d.remainingBill.toLong(),
                    statusLabel
                )
            )
        }
        if (deposits.isNotEmpty()) {
            val endRow = deposits.size + 1
            sheet4Rows.add(
                listOf(
                    BoldTextCell("TOTAL"),
                    "",
                    FormulaCell("SUM(C2:C$endRow)", deposits.sumOf { it.totalSent }),
                    FormulaCell("SUM(D2:D$endRow)", deposits.sumOf { it.totalSold }),
                    FormulaCell("SUM(E2:E$endRow)", deposits.sumOf { it.totalRemaining }),
                    FormulaCell("SUM(F2:F$endRow)", deposits.sumOf { d -> d.items.sumOf { it.subtotalConsumerRevenue }.toLong() }),
                    FormulaCell("SUM(G2:G$endRow)", deposits.sumOf { d -> d.items.sumOf { it.totalCommission }.toLong() }),
                    FormulaCell("SUM(H2:H$endRow)", deposits.sumOf { it.totalBill.toLong() }),
                    FormulaCell("SUM(I2:I$endRow)", deposits.sumOf { it.totalPaid.toLong() }),
                    FormulaCell("SUM(J2:J$endRow)", deposits.sumOf { it.remainingBill.toLong() }),
                    ""
                )
            )
        }

        // Sheet 5: Pengeluaran (with =SUM(...) totals row)
        val sheet5Rows = mutableListOf<List<Any>>(
            listOf(strings.tanggalPengeluaran, strings.kategoriPengeluaran, strings.judulPengeluaran, strings.nominalPengeluaran, strings.catatanLabel)
        )
        expenses.forEach { exp ->
            val catLabel = if (exp.category == ExpenseCategory.MODAL) strings.kategoriModal else strings.kategoriOperasional
            sheet5Rows.add(listOf(exp.date, catLabel, exp.title, exp.amount.toLong(), exp.notes))
        }
        if (expenses.isNotEmpty()) {
            val endRow = expenses.size + 1
            sheet5Rows.add(
                listOf(
                    BoldTextCell("TOTAL"),
                    "",
                    "",
                    FormulaCell("SUM(D2:D$endRow)", expenses.sumOf { it.amount.toLong() }),
                    ""
                )
            )
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zip ->
            fun putEntry(name: String, xml: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            putEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet4.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet5.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""
            )

            putEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )

            putEntry(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
  <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet4.xml"/>
  <Relationship Id="rId5" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet5.xml"/>
  <Relationship Id="rId6" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
            )

            putEntry(
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE8F5E9"/></patternFill></fill>
  </fills>
  <borders count="1"><border/></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="3">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""
            )

            putEntry(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Ringkasan" sheetId="1" r:id="rId1"/>
    <sheet name="Per Lapak" sheetId="2" r:id="rId2"/>
    <sheet name="Per Menu" sheetId="3" r:id="rId3"/>
    <sheet name="Transaksi" sheetId="4" r:id="rId4"/>
    <sheet name="Pengeluaran" sheetId="5" r:id="rId5"/>
  </sheets>
</workbook>"""
            )

            putEntry("xl/worksheets/sheet1.xml", buildWorksheetXml(sheet1Rows, headerBold = false))
            putEntry("xl/worksheets/sheet2.xml", buildWorksheetXml(sheet2Rows, headerBold = true))
            putEntry("xl/worksheets/sheet3.xml", buildWorksheetXml(sheet3Rows, headerBold = true))
            putEntry("xl/worksheets/sheet4.xml", buildWorksheetXml(sheet4Rows, headerBold = true))
            putEntry("xl/worksheets/sheet5.xml", buildWorksheetXml(sheet5Rows, headerBold = true))
        }
    }

    private fun buildWorksheetXml(rows: List<List<Any>>, headerBold: Boolean): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, cols ->
            val rowNum = rIdx + 1
            sb.append("""<row r="$rowNum">""")
            cols.forEachIndexed { cIdx, cell ->
                val ref = "${colLetter(cIdx)}$rowNum"
                val isHeader = headerBold && rIdx == 0
                val isTotal = headerBold && rIdx > 0 && rIdx == rows.lastIndex && cols.firstOrNull() is BoldTextCell
                val styleAttr = when {
                    isHeader || isTotal -> """ s="2""""
                    cell is BoldTextCell -> """ s="1""""
                    else -> ""
                }
                when (cell) {
                    is FormulaCell -> {
                        val fXml = escapeXml(cell.formula)
                        sb.append("""<c r="$ref"$styleAttr><f>$fXml</f><v>${cell.cachedValue}</v></c>""")
                    }
                    is BoldTextCell -> {
                        val escaped = escapeXml(cell.text)
                        sb.append("""<c r="$ref"$styleAttr t="inlineStr"><is><t>$escaped</t></is></c>""")
                    }
                    is Number -> sb.append("""<c r="$ref"$styleAttr><v>$cell</v></c>""")
                    else -> {
                        val escaped = escapeXml(cell.toString())
                        sb.append("""<c r="$ref"$styleAttr t="inlineStr"><is><t>$escaped</t></is></c>""")
                    }
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun colLetter(index: Int): String {
        var idx = index
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.insert(0, ('A' + (idx % 26)))
            idx = (idx / 26) - 1
        }
        return sb.toString()
    }

    private fun escapeXml(input: String): String = buildString(input.length) {
        input.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }
}
