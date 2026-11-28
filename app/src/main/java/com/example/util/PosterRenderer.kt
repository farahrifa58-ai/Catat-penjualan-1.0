package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.Color
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

enum class PosterAspectRatio(
    val label: String,
    val ratioFloat: Float,
    val exportWidth: Int,
    val exportHeight: Int
) {
    RATIO_4_5("4:5 Feed", 4f / 5f, 1080, 1350),
    RATIO_9_16("9:16 Story", 9f / 16f, 1080, 1920)
}

enum class PosterTemplate(
    val displayName: String,
    val bgStart: Color,
    val bgEnd: Color,
    val accentColor: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val titleColor: Color,
    val subtitleColor: Color,
    val stallNameColor: Color,
    val addressColor: Color,
    val itemTextColor: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val isDarkStyle: Boolean
) {
    SOFT_EMERALD(
        displayName = "Soft Emerald Modern",
        bgStart = Color(0xFF15654B),
        bgEnd = Color(0xFF0D4433),
        accentColor = Color(0xFF34D399),
        cardBg = Color(0xF5FFFFFF),
        cardBorder = Color(0xFFDCE5E0),
        titleColor = Color(0xFFFFFFFF),
        subtitleColor = Color(0xFFD1FAE5),
        stallNameColor = Color(0xFF15654B),
        addressColor = Color(0xFF475569),
        itemTextColor = Color(0xFF0F172A),
        badgeBg = Color(0xFFDCFCE7),
        badgeText = Color(0xFF15803D),
        isDarkStyle = true
    ),
    WARM_CREAM(
        displayName = "Warm Cream Kuliner",
        bgStart = Color(0xFFFFF8EC),
        bgEnd = Color(0xFFFDE9C9),
        accentColor = Color(0xFFB45309),
        cardBg = Color(0xFAFFFFFF),
        cardBorder = Color(0xFFF3D5A5),
        titleColor = Color(0xFF78350F),
        subtitleColor = Color(0xFF92400E),
        stallNameColor = Color(0xFFB45309),
        addressColor = Color(0xFF78716C),
        itemTextColor = Color(0xFF292524),
        badgeBg = Color(0xFFFEF3C7),
        badgeText = Color(0xFFB45309),
        isDarkStyle = false
    ),
    SUNSET_ORANGE(
        displayName = "Sunset Orange Segar",
        bgStart = Color(0xFFEA580C),
        bgEnd = Color(0xFFC2410C),
        accentColor = Color(0xFFFDE047),
        cardBg = Color(0xF5FFFFFF),
        cardBorder = Color(0xFFFED7AA),
        titleColor = Color(0xFFFFFFFF),
        subtitleColor = Color(0xFFFFEDD5),
        stallNameColor = Color(0xFFC2410C),
        addressColor = Color(0xFF57534E),
        itemTextColor = Color(0xFF1C1917),
        badgeBg = Color(0xFFFFEDD5),
        badgeText = Color(0xFFC2410C),
        isDarkStyle = true
    ),
    DARK_GOLD(
        displayName = "Dark Elegant Gold",
        bgStart = Color(0xFF111816),
        bgEnd = Color(0xFF1C2723),
        accentColor = Color(0xFFF5C542),
        cardBg = Color(0xEB1A2420),
        cardBorder = Color(0x66F5C542),
        titleColor = Color(0xFFF5C542),
        subtitleColor = Color(0xFFE2E8F0),
        stallNameColor = Color(0xFFF5C542),
        addressColor = Color(0xFFCBD5E1),
        itemTextColor = Color(0xFFF8FAFC),
        badgeBg = Color(0x33F5C542),
        badgeText = Color(0xFFFDE68A),
        isDarkStyle = true
    ),
    MINIMALIST_WHITE(
        displayName = "Minimalist Putih Bersih",
        bgStart = Color(0xFFFFFFFF),
        bgEnd = Color(0xFFF2F6F4),
        accentColor = Color(0xFF15654B),
        cardBg = Color(0xFFFFFFFF),
        cardBorder = Color(0xFFDCE5E0),
        titleColor = Color(0xFF0F172A),
        subtitleColor = Color(0xFF475569),
        stallNameColor = Color(0xFF15654B),
        addressColor = Color(0xFF64748B),
        itemTextColor = Color(0xFF0F172A),
        badgeBg = Color(0xFFE6EFEA),
        badgeText = Color(0xFF15654B),
        isDarkStyle = false
    ),
    PASTEL_MINT(
        displayName = "Pastel Mint",
        bgStart = Color(0xFFD8F3E5),
        bgEnd = Color(0xFFEBF9F1),
        accentColor = Color(0xFF0F766E),
        cardBg = Color(0xF7FFFFFF),
        cardBorder = Color(0xFFB7E4CD),
        titleColor = Color(0xFF0F4C3A),
        subtitleColor = Color(0xFF1E604B),
        stallNameColor = Color(0xFF0F766E),
        addressColor = Color(0xFF475569),
        itemTextColor = Color(0xFF0F172A),
        badgeBg = Color(0xFFCCFBF1),
        badgeText = Color(0xFF0F766E),
        isDarkStyle = false
    )
}

data class PosterMenuLine(
    val name: String,
    val availableQty: Int,
    val unit: String
)

data class PosterStallBlock(
    val stallName: String,
    val stallAddress: String,
    val items: List<PosterMenuLine>
)

data class PosterConfig(
    val businessName: String,
    val headerTitle: String,
    val footerContact: String,
    val dateDisplay: String,
    val showStock: Boolean,
    val template: PosterTemplate,
    val customPhotoUri: Uri?,
    val aspectRatio: PosterAspectRatio,
    val blocks: List<PosterStallBlock>
)

object PosterRenderer {

    private fun Color.toArgbInt(): Int {
        return AndroidColor.argb(
            (alpha * 255f + 0.5f).toInt(),
            (red * 255f + 0.5f).toInt(),
            (green * 255f + 0.5f).toInt(),
            (blue * 255f + 0.5f).toInt()
        )
    }

    fun renderPosterBitmap(context: Context, config: PosterConfig): Bitmap {
        val width = config.aspectRatio.exportWidth
        val height = config.aspectRatio.exportHeight
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val template = config.template
        val hasCustomPhoto = config.customPhotoUri != null

        // 1. Background (Custom Gallery Photo + Contrast Scrim OR Selected Template Gradient)
        var drewPhoto = false
        if (config.customPhotoUri != null) {
            val photoBitmap = loadScaledBitmap(context, config.customPhotoUri, width, height)
            if (photoBitmap != null) {
                drawCenterCrop(canvas, photoBitmap, width, height)
                photoBitmap.recycle()
                // Smooth translucent dark scrim so poster text is always super sharp & readable
                val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, height.toFloat(),
                        intArrayOf(
                            AndroidColor.argb(185, 8, 22, 17),
                            AndroidColor.argb(150, 10, 24, 19),
                            AndroidColor.argb(195, 8, 20, 15)
                        ),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)
                drewPhoto = true
            }
        }

        if (!drewPhoto) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat() * 0.4f, height.toFloat(),
                    template.bgStart.toArgbInt(),
                    template.bgEnd.toArgbInt(),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Subtle decorative geometric glow circles
            val decoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = template.accentColor.copy(alpha = if (template.isDarkStyle) 0.12f else 0.10f).toArgbInt()
            }
            canvas.drawCircle(width * 0.92f, height * 0.08f, width * 0.30f, decoPaint)
            canvas.drawCircle(width * 0.08f, height * 0.92f, width * 0.26f, decoPaint)
        }

        val effectiveTitleColor = if (drewPhoto) AndroidColor.WHITE else template.titleColor.toArgbInt()
        val effectiveSubtitleColor = if (drewPhoto) AndroidColor.argb(230, 226, 252, 238) else template.subtitleColor.toArgbInt()
        val effectiveAccentColor = if (drewPhoto) AndroidColor.rgb(52, 211, 153) else template.accentColor.toArgbInt()
        val effectiveCardBg = if (drewPhoto) AndroidColor.argb(242, 255, 255, 255) else template.cardBg.toArgbInt()
        val effectiveCardBorder = if (drewPhoto) AndroidColor.argb(90, 220, 229, 224) else template.cardBorder.toArgbInt()
        val effectiveStallColor = if (drewPhoto) AndroidColor.rgb(21, 101, 75) else template.stallNameColor.toArgbInt()
        val effectiveAddressColor = if (drewPhoto) AndroidColor.rgb(71, 85, 105) else template.addressColor.toArgbInt()
        val effectiveItemColor = if (drewPhoto) AndroidColor.rgb(15, 23, 42) else template.itemTextColor.toArgbInt()
        val effectiveBadgeBg = if (drewPhoto) AndroidColor.rgb(220, 252, 231) else template.badgeBg.toArgbInt()
        val effectiveBadgeText = if (drewPhoto) AndroidColor.rgb(21, 128, 61) else template.badgeText.toArgbInt()

        val padX = 68f
        val contentWidth = width - padX * 2f
        var cursorY = if (config.aspectRatio == PosterAspectRatio.RATIO_9_16) 110f else 76f

        // 2. Top Business Name Pill Badge
        val bizText = config.businessName.trim().ifBlank { "Catat Jualan" }.uppercase()
        val bizPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (drewPhoto || template.isDarkStyle) AndroidColor.WHITE else template.stallNameColor.toArgbInt()
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val bizTextWidth = bizPaint.measureText(bizText)
        val pillWidth = (bizTextWidth + 68f).coerceAtMost(contentWidth)
        val pillHeight = 56f
        val pillLeft = (width - pillWidth) / 2f
        val pillRect = RectF(pillLeft, cursorY, pillLeft + pillWidth, cursorY + pillHeight)
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (drewPhoto || template.isDarkStyle) {
                AndroidColor.argb(46, 255, 255, 255)
            } else {
                template.badgeBg.toArgbInt()
            }
        }
        canvas.drawRoundRect(pillRect, 28f, 28f, pillBgPaint)
        val bizBaseline = pillRect.centerY() - (bizPaint.descent() + bizPaint.ascent()) / 2f
        canvas.drawText(
            truncateText(bizText, bizPaint, pillWidth - 44f),
            width / 2f - bizPaint.measureText(truncateText(bizText, bizPaint, pillWidth - 44f)) / 2f,
            bizBaseline,
            bizPaint
        )
        cursorY += pillHeight + 34f

        // 3. Main Poster Headline
        val titleText = config.headerTitle.trim().ifBlank { "READY HARI INI!" }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveTitleColor
            textSize = 64f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val wrappedTitles = wrapText(titleText, titlePaint, contentWidth, maxLines = 2)
        for (line in wrappedTitles) {
            cursorY += 66f
            canvas.drawText(line, width / 2f, cursorY, titlePaint)
        }
        cursorY += 20f

        // 4. Date Subtitle + Accent Divider
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveSubtitleColor
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        cursorY += 32f
        canvas.drawText(config.dateDisplay, width / 2f, cursorY, datePaint)
        cursorY += 24f

        val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveAccentColor
        }
        canvas.drawRoundRect(
            RectF(width / 2f - 70f, cursorY, width / 2f + 70f, cursorY + 7f),
            4f, 4f, accentBarPaint
        )
        cursorY += 42f

        // 5. Compute Dynamic Density Scale for Stall Blocks so content fits cleanly
        val footerReserve = if (config.footerContact.isNotBlank()) 150f else 90f
        val availableHeight = (height - cursorY - footerReserve).coerceAtLeast(360f)

        val totalItems = config.blocks.sumOf { it.items.size }
        val totalBlocks = config.blocks.size.coerceAtLeast(1)
        val estimatedRawHeight = totalBlocks * 155f + totalItems * 52f
        val densityScale = (availableHeight / estimatedRawHeight.coerceAtLeast(1f)).coerceIn(0.68f, 1.08f)

        val stallNameSize = 35f * densityScale
        val addressSize = 24f * densityScale
        val itemSize = 29f * densityScale
        val cardPadV = 28f * densityScale
        val cardPadH = 34f * densityScale
        val blockGap = 24f * densityScale
        val lineGap = 15f * densityScale

        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = effectiveCardBg }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveCardBorder
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val stallNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveStallColor
            textSize = stallNameSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val addressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveAddressColor
            textSize = addressSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val itemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveItemColor
            textSize = itemSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val stockBadgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = effectiveBadgeBg }
        val stockBadgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveBadgeText
            textSize = 22f * densityScale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bulletPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = effectiveStallColor }

        if (config.blocks.isEmpty()) {
            val emptyRect = RectF(padX, cursorY, width - padX, cursorY + 200f)
            canvas.drawRoundRect(emptyRect, 28f, 28f, cardBgPaint)
            canvas.drawRoundRect(emptyRect, 28f, 28f, cardBorderPaint)
            val emptyTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = effectiveAddressColor
                textSize = 32f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Belum ada setoran menu pada tanggal ini", width / 2f, emptyRect.centerY() + 10f, emptyTextPaint)
        } else {
            val maxBottomY = height - footerReserve
            for (block in config.blocks) {
                if (cursorY >= maxBottomY - 80f) break

                val hasAddress = block.stallAddress.isNotBlank()
                val addressLines = if (hasAddress) {
                    wrapText(block.stallAddress.trim(), addressPaint, contentWidth - cardPadH * 2f - 40f, maxLines = 2)
                } else emptyList()

                // Calculate height of this stall card
                var cardH = cardPadV * 2f + stallNameSize + 14f * densityScale
                if (hasAddress) {
                    cardH += addressLines.size * (addressSize + 6f * densityScale) + 8f * densityScale
                }
                cardH += 16f * densityScale // divider gap
                val maxItemsFit = ((maxBottomY - cursorY - cardH) / (itemSize + lineGap)).toInt().coerceAtLeast(1)
                val visibleItems = block.items.take(maxItemsFit)
                cardH += visibleItems.size * (itemSize + lineGap)

                val cardRect = RectF(padX, cursorY, width - padX, cursorY + cardH)
                canvas.drawRoundRect(cardRect, 28f, 28f, cardBgPaint)
                canvas.drawRoundRect(cardRect, 28f, 28f, cardBorderPaint)

                // Draw location pin icon + Stall Name
                var innerY = cursorY + cardPadV
                val pinCenterX = padX + cardPadH + 14f * densityScale
                val pinCenterY = innerY + stallNameSize * 0.45f
                drawLocationPin(canvas, pinCenterX, pinCenterY, 15f * densityScale, effectiveStallColor)

                val textStartX = padX + cardPadH + 38f * densityScale
                canvas.drawText(
                    truncateText(block.stallName, stallNamePaint, contentWidth - cardPadH * 2f - 40f),
                    textStartX,
                    innerY + stallNameSize * 0.85f,
                    stallNamePaint
                )
                innerY += stallNameSize + 10f * densityScale

                // Optional Address directly under stall name
                if (hasAddress) {
                    for (addrLine in addressLines) {
                        innerY += addressSize + 4f * densityScale
                        canvas.drawText(addrLine, textStartX, innerY, addressPaint)
                    }
                    innerY += 8f * densityScale
                }

                // Subtle divider inside card
                innerY += 8f * densityScale
                val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = effectiveCardBorder
                    strokeWidth = 2f
                }
                canvas.drawLine(padX + cardPadH, innerY, width - padX - cardPadH, innerY, dividerPaint)
                innerY += 16f * densityScale

                // Menu items list
                for (item in visibleItems) {
                    val rowCenterY = innerY + itemSize * 0.55f
                    // Bullet dot
                    canvas.drawCircle(padX + cardPadH + 10f * densityScale, rowCenterY, 5.5f * densityScale, bulletPaint)

                    val stockLabel = if (config.showStock) {
                        "Tersedia ${item.availableQty} ${item.unit}"
                    } else null

                    val badgeSpace = if (stockLabel != null) {
                        stockBadgeTextPaint.measureText(stockLabel) + 34f * densityScale + 16f
                    } else 0f

                    val itemTextX = padX + cardPadH + 30f * densityScale
                    val maxNameW = (contentWidth - cardPadH * 2f - 34f * densityScale - badgeSpace).coerceAtLeast(180f)
                    canvas.drawText(
                        truncateText(item.name, itemPaint, maxNameW),
                        itemTextX,
                        innerY + itemSize * 0.85f,
                        itemPaint
                    )

                    if (stockLabel != null) {
                        val badgeW = stockBadgeTextPaint.measureText(stockLabel) + 28f * densityScale
                        val badgeH = 34f * densityScale
                        val badgeRight = width - padX - cardPadH
                        val badgeLeft = badgeRight - badgeW
                        val badgeTop = rowCenterY - badgeH / 2f
                        val badgeRect = RectF(badgeLeft, badgeTop, badgeRight, badgeTop + badgeH)
                        canvas.drawRoundRect(badgeRect, badgeH / 2f, badgeH / 2f, stockBadgeBgPaint)
                        val badgeBaseY = badgeRect.centerY() - (stockBadgeTextPaint.descent() + stockBadgeTextPaint.ascent()) / 2f
                        canvas.drawText(stockLabel, badgeLeft + 14f * densityScale, badgeBaseY, stockBadgeTextPaint)
                    }

                    innerY += itemSize + lineGap
                }

                cursorY += cardH + blockGap
            }
        }

        // 6. Footer Contact / Order Banner
        if (config.footerContact.isNotBlank()) {
            val footerH = 74f
            val footerTop = height - footerH - 42f
            val footerRect = RectF(padX, footerTop, width - padX, footerTop + footerH)
            val footerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (drewPhoto || template.isDarkStyle) {
                    AndroidColor.argb(60, 255, 255, 255)
                } else {
                    template.stallNameColor.toArgbInt()
                }
            }
            canvas.drawRoundRect(footerRect, 22f, 22f, footerBgPaint)

            val footerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.WHITE
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val footerText = truncateText(config.footerContact.trim(), footerTextPaint, contentWidth - 48f)
            val footerBaseY = footerRect.centerY() - (footerTextPaint.descent() + footerTextPaint.ascent()) / 2f
            canvas.drawText(footerText, width / 2f, footerBaseY, footerTextPaint)
        } else {
            val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = effectiveSubtitleColor
                alpha = 180
                textSize = 22f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(config.businessName, width / 2f, height - 38f, watermarkPaint)
        }

        return bitmap
    }

    private fun drawLocationPin(canvas: Canvas, cx: Float, cy: Float, radius: Float, colorInt: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            style = Paint.Style.FILL
        }
        val path = Path().apply {
            val topY = cy - radius * 0.2f
            addCircle(cx, topY, radius * 0.68f, Path.Direction.CW)
            moveTo(cx - radius * 0.52f, topY + radius * 0.35f)
            lineTo(cx, cy + radius * 1.15f)
            lineTo(cx + radius * 0.52f, topY + radius * 0.35f)
            close()
        }
        canvas.drawPath(path, paint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy - radius * 0.2f, radius * 0.26f, dotPaint)
    }

    private fun loadScaledBitmap(context: Context, uri: Uri, reqW: Int, reqH: Int): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sampleSize = 1
            while (opts.outWidth / sampleSize > reqW * 2 || opts.outHeight / sampleSize > reqH * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        } catch (_: Exception) {
            null
        }
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dstW: Int, dstH: Int) {
        val srcRatio = src.width.toFloat() / src.height.toFloat().coerceAtLeast(1f)
        val dstRatio = dstW.toFloat() / dstH.toFloat()
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (src.height * dstRatio).toInt()
            val left = (src.width - cropW) / 2
            Rect(left, 0, left + cropW, src.height)
        } else {
            val cropH = (src.width / dstRatio).toInt()
            val top = (src.height - cropH) / 2
            Rect(0, top, src.width, top + cropH)
        }
        canvas.drawBitmap(src, srcRect, Rect(0, 0, dstW, dstH), Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun truncateText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end).trimEnd() + "…"
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
                if (lines.size == maxLines - 1) break
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(truncateText(current, paint, maxWidth))
        }
        return lines
    }

    fun writeBitmapToCachePng(context: Context, bitmap: Bitmap): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        val fileName = "Poster_CatatJualan_${FormatUtils.getTodayDateIso()}_${System.currentTimeMillis() % 10000}.png"
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { os ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, os)
        }
        return outFile
    }

    fun savePosterToGalleryQPlus(context: Context, bitmap: Bitmap): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return try {
            val fileName = "Poster_CatatJualan_${FormatUtils.getTodayDateIso()}_${System.currentTimeMillis() % 10000}.png"
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CatatJualan")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val uri = resolver.insert(collection, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } catch (_: Exception) {
            null
        }
    }

    fun sharePosterFile(context: Context, file: File, caption: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Bagikan Poster Promosi")
        chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(chooser)
    }
}
