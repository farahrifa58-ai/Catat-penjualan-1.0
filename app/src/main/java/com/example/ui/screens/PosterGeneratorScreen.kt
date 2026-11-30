package com.example.ui.screens

import android.app.DatePickerDialog
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.model.AppLanguage
import com.example.ui.components.ModernFilterPill
import com.example.ui.components.ModernIcons
import com.example.ui.components.ModernPrimaryButton
import com.example.ui.components.neumorphicSurface
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScreenDestination
import com.example.util.FormatUtils
import com.example.util.PosterAspectRatio
import com.example.util.PosterConfig
import com.example.util.PosterMenuLine
import com.example.util.PosterRenderer
import com.example.util.PosterStallBlock
import com.example.util.PosterTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

@Composable
fun PosterGeneratorScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extended = LocalExtendedColors.current

    val language by viewModel.language.collectAsStateWithLifecycle()
    val isEnglish = language == AppLanguage.ENGLISH
    val businessProfile by viewModel.businessProfile.collectAsStateWithLifecycle()
    val allDeposits by viewModel.allDeposits.collectAsStateWithLifecycle()
    val allStalls by viewModel.allStalls.collectAsStateWithLifecycle()
    val allMenuItems by viewModel.allMenuItems.collectAsStateWithLifecycle()

    // Default to today's date so today's deposits populate automatically
    var selectedDate by remember { mutableStateOf(FormatUtils.getTodayDateIso()) }
    var selectedTemplate by remember { mutableStateOf(PosterTemplate.SOFT_EMERALD) }
    var customPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var aspectRatio by remember { mutableStateOf(PosterAspectRatio.RATIO_4_5) }
    var showStock by remember { mutableStateOf(true) }
    var headerTitle by remember { mutableStateOf("READY HARI INI!") }
    var footerContact by remember { mutableStateOf("") }
    var isExporting by remember { mutableStateOf(false) }
    var pendingLegacySaveFile by remember { mutableStateOf<File?>(null) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            customPhotoUri = uri
        }
    }

    // Legacy Android 9- save fallback via SAF
    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { targetUri ->
        val source = pendingLegacySaveFile
        pendingLegacySaveFile = null
        if (targetUri != null && source != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(targetUri)?.use { out ->
                            source.inputStream().use { input -> input.copyTo(out) }
                        } != null
                    } catch (_: Exception) {
                        false
                    }
                }
                Toast.makeText(
                    context,
                    if (ok) "Poster berhasil disimpan ke galeri!" else "Gagal menyimpan poster.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Build automatic sequential stall blocks from selected date's deposits
    val stallBlocks = remember(allDeposits, allStalls, allMenuItems, selectedDate) {
        val stallMap = allStalls.associateBy { it.id }
        val menuMap = allMenuItems.associateBy { it.id }
        val dateDeposits = allDeposits
            .filter { it.deposit.date == selectedDate && !it.isHoliday && it.items.isNotEmpty() }

        // Group deposits by stall so multiple deliveries to same stall merge cleanly
        val grouped = linkedMapOf<String, Triple<String, String, MutableList<PosterMenuLine>>>()
        for (dep in dateDeposits) {
            val stallEntity = dep.deposit.stallId?.let { stallMap[it] }
                ?: allStalls.firstOrNull { it.name.equals(dep.deposit.stallName.trim(), ignoreCase = true) }
            val stallName = stallEntity?.name?.takeIf { it.isNotBlank() }
                ?: dep.deposit.stallName.ifBlank { "Lapak" }
            val stallAddress = stallEntity?.address?.trim() ?: ""
            val groupKey = stallEntity?.id?.let { "id_$it" } ?: "name_${stallName.lowercase()}"
            val entry = grouped.getOrPut(groupKey) { Triple(stallName, stallAddress, mutableListOf()) }
            for (item in dep.items) {
                val qty = if (dep.isSaleRecorded && item.remainingQty > 0) item.remainingQty else item.quantitySent
                if (qty <= 0) continue
                val unit = item.unit.takeIf { it.isNotBlank() }
                    ?: item.menuId?.let { menuMap[it]?.unit }?.takeIf { it.isNotBlank() }
                    ?: "porsi"
                val existingIdx = entry.third.indexOfFirst { it.name.equals(item.menuName, ignoreCase = true) }
                if (existingIdx >= 0) {
                    val prev = entry.third[existingIdx]
                    entry.third[existingIdx] = prev.copy(availableQty = prev.availableQty + qty)
                } else {
                    entry.third.add(PosterMenuLine(name = item.menuName, availableQty = qty, unit = unit))
                }
            }
        }
        grouped.values
            .filter { it.third.isNotEmpty() }
            .sortedBy { it.first.lowercase() }
            .map { (name, address, items) ->
                PosterStallBlock(stallName = name, stallAddress = address, items = items)
            }
    }

    val dateDisplay = remember(selectedDate, isEnglish) {
        FormatUtils.formatDateDisplay(selectedDate, isEnglish)
    }

    val posterConfig = remember(
        businessProfile.displayName,
        headerTitle,
        footerContact,
        dateDisplay,
        showStock,
        selectedTemplate,
        customPhotoUri,
        aspectRatio,
        stallBlocks
    ) {
        PosterConfig(
            businessName = businessProfile.displayName,
            headerTitle = headerTitle,
            footerContact = footerContact,
            dateDisplay = dateDisplay,
            showStock = showStock,
            template = selectedTemplate,
            customPhotoUri = customPhotoUri,
            aspectRatio = aspectRatio,
            blocks = stallBlocks
        )
    }

    val calendar = Calendar.getInstance()
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            selectedDate = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Date selector bar for poster source data
        item {
            Card(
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
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    IconButton(
                        onClick = { selectedDate = FormatUtils.shiftDays(selectedDate, -1) },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.ChevronLeft,
                            contentDescription = "Sebelumnya",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { datePickerDialog.show() }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Calendar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = dateDisplay,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (stallBlocks.isEmpty()) "Belum ada setoran tanggal ini" else "${stallBlocks.size} lapak siap dipromosikan",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (stallBlocks.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = { selectedDate = FormatUtils.shiftDays(selectedDate, 1) },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.ChevronRight,
                            contentDescription = "Berikutnya",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // 2. Live WYSIWYG Poster Preview
        item {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                PosterLivePreviewCard(
                    config = posterConfig,
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .testTag("poster_live_preview")
                )
            }
        }

        // Empty hint with quick link to Catat Setoran
        if (stallBlocks.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .neumorphicSurface(
                            cornerRadius = 14.dp,
                            containerColor = extended.warningContainer,
                            accentBorderColor = extended.warningContent.copy(alpha = 0.35f)
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Belum ada setoran pada tanggal ini. Pilih tanggal lain atau catat setoran dulu.",
                            fontSize = 12.sp,
                            color = extended.warningContent,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.navigateTo(ScreenDestination.SETORAN) },
                            border = BorderStroke(1.dp, extended.warningContent),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Setoran", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = extended.warningContent)
                        }
                    }
                }
            }
        }

        // 3. Action Buttons (Simpan ke Galeri HP & Bagikan Langsung)
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ModernPrimaryButton(
                    text = if (isExporting) "Memproses..." else "Simpan ke Galeri HP",
                    icon = ModernIcons.Download,
                    enabled = !isExporting,
                    height = 48.dp,
                    onClick = {
                        scope.launch {
                            isExporting = true
                            try {
                                val bitmap = withContext(Dispatchers.Default) {
                                    PosterRenderer.renderPosterBitmap(context, posterConfig)
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    val savedUri = withContext(Dispatchers.IO) {
                                        PosterRenderer.savePosterToGalleryQPlus(context, bitmap)
                                    }
                                    bitmap.recycle()
                                    Toast.makeText(
                                        context,
                                        if (savedUri != null) "Poster tersimpan di Galeri (Pictures/CatatJualan)!" else "Gagal menyimpan poster.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } else {
                                    val file = withContext(Dispatchers.IO) {
                                        PosterRenderer.writeBitmapToCachePng(context, bitmap)
                                    }
                                    bitmap.recycle()
                                    pendingLegacySaveFile = file
                                    createDocumentLauncher.launch(file.name)
                                }
                            } finally {
                                isExporting = false
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("poster_save_gallery_button")
                )

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            isExporting = true
                            try {
                                val file = withContext(Dispatchers.Default) {
                                    val bmp = PosterRenderer.renderPosterBitmap(context, posterConfig)
                                    val out = PosterRenderer.writeBitmapToCachePng(context, bmp)
                                    bmp.recycle()
                                    out
                                }
                                val caption = buildString {
                                    append("${headerTitle.ifBlank { "READY HARI INI!" }} — ${businessProfile.displayName}\n")
                                    append(dateDisplay)
                                    if (footerContact.isNotBlank()) append("\n$footerContact")
                                }
                                PosterRenderer.sharePosterFile(context, file, caption)
                            } catch (_: Exception) {
                                Toast.makeText(context, "Gagal membagikan poster.", Toast.LENGTH_SHORT).show()
                            } finally {
                                isExporting = false
                            }
                        }
                    },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("poster_share_button")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Bagikan Langsung",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Bagikan Langsung",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 4. Customization Panel
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .neumorphicSurface(cornerRadius = 16.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Kustomisasi Poster",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Aspect Ratio Pills
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Ukuran Rasio Poster",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            PosterAspectRatio.entries.forEach { ratio ->
                                ModernFilterPill(
                                    label = ratio.label,
                                    selected = aspectRatio == ratio,
                                    onClick = { aspectRatio = ratio },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("poster_ratio_${ratio.name}")
                                )
                            }
                        }
                    }

                    // 6 Built-in Background Templates
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Pilih Template Background (6 Tema)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            PosterTemplate.entries.forEach { tpl ->
                                val isSelected = customPhotoUri == null && selectedTemplate == tpl
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(86.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            customPhotoUri = null
                                            selectedTemplate = tpl
                                        }
                                        .padding(2.dp)
                                        .testTag("poster_template_${tpl.name}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Brush.linearGradient(listOf(tpl.bgStart, tpl.bgEnd)))
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else extended.cardBorder,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(tpl.accentColor)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = tpl.displayName,
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Upload Custom Photo from Gallery (Zero-permission Photo Picker)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("poster_pick_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddPhotoAlternate,
                                contentDescription = "Pilih Foto dari Galeri",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (customPhotoUri != null) "Ganti Foto dari Galeri" else "Pilih Foto dari Galeri",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (customPhotoUri != null) {
                            Surface(
                                onClick = { customPhotoUri = null },
                                shape = RoundedCornerShape(12.dp),
                                color = extended.expenseContainer,
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("poster_clear_photo_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Hapus foto",
                                        tint = extended.expenseContent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Reset",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = extended.expenseContent
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = extended.cardBorder)

                    // Switch: Tampilkan Jumlah Stok di Setiap Lapak
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(extended.inactivePillContainer.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tampilkan Jumlah Stok di Setiap Lapak",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (showStock) "Contoh: • Burger Spesial (Tersedia 10 porsi)" else "Contoh: • Burger Spesial",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = showStock,
                            onCheckedChange = { showStock = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("poster_show_stock_switch")
                        )
                    }

                    // Optional Header & Footer Custom Text Inputs
                    OutlinedTextField(
                        value = headerTitle,
                        onValueChange = { headerTitle = it },
                        label = { Text("Judul Poster (Opsional)") },
                        placeholder = { Text("READY HARI INI!") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("poster_header_input")
                    )

                    OutlinedTextField(
                        value = footerContact,
                        onValueChange = { footerContact = it },
                        label = { Text("Kontak / Catatan Bawah (Opsional)") },
                        placeholder = { Text("Contoh: Order WA 0812-3456-7890 • Buka 06.00 - Habis") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("poster_footer_input")
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterLivePreviewCard(
    config: PosterConfig,
    modifier: Modifier = Modifier
) {
    val tpl = config.template
    val hasPhoto = config.customPhotoUri != null

    val titleColor = if (hasPhoto) Color.White else tpl.titleColor
    val subtitleColor = if (hasPhoto) Color(0xE6E2FCEE) else tpl.subtitleColor
    val accentColor = if (hasPhoto) Color(0xFF34D399) else tpl.accentColor
    val cardBg = if (hasPhoto) Color(0xF2FFFFFF) else tpl.cardBg
    val cardBorder = if (hasPhoto) Color(0x5ADCE5E0) else tpl.cardBorder
    val stallColor = if (hasPhoto) Color(0xFF15654B) else tpl.stallNameColor
    val addrColor = if (hasPhoto) Color(0xFF475569) else tpl.addressColor
    val itemColor = if (hasPhoto) Color(0xFF0F172A) else tpl.itemTextColor
    val badgeBg = if (hasPhoto) Color(0xFFDCFCE7) else tpl.badgeBg
    val badgeText = if (hasPhoto) Color(0xFF15803D) else tpl.badgeText

    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .aspectRatio(config.aspectRatio.ratioFloat)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
    ) {
        if (hasPhoto) {
            AsyncImage(
                model = config.customPhotoUri,
                contentDescription = "Foto Background Poster",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xB8081611),
                                Color(0x960A1813),
                                Color(0xC408140F)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(tpl.bgStart, tpl.bgEnd)))
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            // Business Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (hasPhoto || tpl.isDarkStyle) Color.White.copy(alpha = 0.18f)
                        else tpl.badgeBg
                    )
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = config.businessName.uppercase(),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = if (hasPhoto || tpl.isDarkStyle) Color.White else tpl.stallNameColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Header Title
            Text(
                text = config.headerTitle.trim().ifBlank { "READY HARI INI!" },
                fontSize = 19.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = titleColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = config.dateDisplay,
                fontSize = 10.sp,
                color = subtitleColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accentColor)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Sequential Stall Cards
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (config.blocks.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(cardBg)
                            .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Belum ada setoran menu untuk tanggal ini",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = addrColor,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    config.blocks.take(5).forEach { block ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(cardBg)
                                .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = stallColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = block.stallName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = stallColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (block.stallAddress.isNotBlank()) {
                                Text(
                                    text = block.stallAddress,
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    color = addrColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 18.dp, top = 1.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(5.dp))
                            HorizontalDivider(color = cardBorder, thickness = 0.8.dp)
                            Spacer(modifier = Modifier.height(5.dp))

                            block.items.take(6).forEach { line ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 1.5.dp)
                                ) {
                                    Text(
                                        text = "• ${line.name}",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = itemColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (config.showStock) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(badgeBg)
                                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                        ) {
                                            Text(
                                                text = "Tersedia ${line.availableQty} ${line.unit}",
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeText,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Footer Banner
            if (config.footerContact.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (hasPhoto || tpl.isDarkStyle) Color.White.copy(alpha = 0.22f)
                            else tpl.stallNameColor
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = config.footerContact.trim(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
