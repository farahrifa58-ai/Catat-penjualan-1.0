package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.AppThemeMode
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.TranslationHelper
import com.example.model.UserProfileDoc
import com.example.ui.components.BusinessProfileEditDialog
import com.example.ui.components.ModernIcons
import com.example.ui.components.neumorphicSurface
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.viewmodel.MainViewModel
import com.example.util.AppConfig
import com.example.util.DeviceIdHelper
import com.example.util.FormatUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CardShape2XL = RoundedCornerShape(18.dp)
private val OptionCardShape = RoundedCornerShape(14.dp)
private val IconContainerShape = RoundedCornerShape(13.dp)

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    authProfile: UserProfileDoc,
    onSignOut: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentLang by viewModel.language.collectAsStateWithLifecycle()
    val isEnglish = currentLang == AppLanguage.ENGLISH
    val strings = TranslationHelper.get(currentLang)
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val lastBackupTime by viewModel.lastBackupTime.collectAsStateWithLifecycle()
    val lastSyncTime by viewModel.lastSyncTime.collectAsStateWithLifecycle()
    val hasPendingSync by viewModel.hasPendingSync.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val businessProfile by viewModel.businessProfile.collectAsStateWithLifecycle()
    val allExpenses by viewModel.allExpenses.collectAsStateWithLifecycle()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showThemeLanguageDialog by remember { mutableStateOf(false) }
    var showBackupRestoreDialog by remember { mutableStateOf(false) }
    var showConfirmRestoreDialog by remember { mutableStateOf(false) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var showBackupSuccessDialog by remember { mutableStateOf(false) }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }

    // Launcher for Saving Backup File (Storage Access Framework / Google Drive)
    val createDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = viewModel.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(json.toByteArray(Charsets.UTF_8))
                    }
                    viewModel.recordBackupSuccess()
                    showBackupSuccessDialog = true
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    // Launcher for Reading Backup File (Storage Access Framework / Google Drive)
    val pickDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    }
                    if (!json.isNullOrBlank()) {
                        pendingRestoreJson = json
                        showConfirmRestoreDialog = true
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    val isDarkTheme = themeMode == AppThemeMode.DARK
    val cardBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
    val dateLocale = if (isEnglish) Locale.ENGLISH else Locale("id", "ID")
    val syncTimeFormatted = remember(lastSyncTime) {
        if (lastSyncTime > 0L) SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastSyncTime)) else null
    }
    val cloudSyncStatusText = when {
        isSyncing -> if (isEnglish) "Syncing to cloud..." else "Menyinkronkan ke cloud..."
        hasPendingSync && syncTimeFormatted != null -> if (isEnglish) {
            "Last synced: $syncTimeFormatted • Offline queue"
        } else {
            "Terakhir tersinkronisasi: $syncTimeFormatted • Antrean offline"
        }
        hasPendingSync -> if (isEnglish) {
            "Offline changes queued for sync"
        } else {
            "Antrean offline menunggu koneksi internet"
        }
        syncTimeFormatted != null -> if (isEnglish) {
            "Last synced: $syncTimeFormatted"
        } else {
            "Terakhir tersinkronisasi: $syncTimeFormatted"
        }
        else -> if (isEnglish) {
            "Auto-backup active (real-time & every 1h)"
        } else {
            "Auto-backup aktif (real-time & tiap 1 jam)"
        }
    }
    val backupTimeSummary = if (lastBackupTime > 0 && syncTimeFormatted == null) {
        "${strings.terakhirBackupPrefix} ${SimpleDateFormat("dd MMM yyyy, HH:mm", dateLocale).format(Date(lastBackupTime))}"
    } else {
        cloudSyncStatusText
    }
    val currentThemeName = if (isDarkTheme) strings.temaGelapSingkat else strings.temaTerangSingkat
    val themeLanguageSummary = "$currentThemeName • ${currentLang.displayName}"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Kartu Profil Usaha (Paling Atas Pengaturan)
        item {
            val iconOption = businessProfile.iconOption
            val colorOption = businessProfile.colorOption

            Card(
                onClick = { showEditProfileDialog = true },
                shape = CardShape2XL,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .neumorphicSurface(
                        cornerRadius = 18.dp,
                        accentBorderColor = colorOption.backgroundColor.copy(alpha = 0.25f)
                    )
                    .testTag("settings_business_profile_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(colorOption.backgroundColor)
                    ) {
                        Icon(
                            imageVector = iconOption.icon,
                            contentDescription = businessProfile.displayName,
                            tint = colorOption.contentColor,
                            modifier = Modifier.size(25.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = businessProfile.displayName,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (businessProfile.tagline.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = businessProfile.tagline,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = strings.ketukUntukEditProfil,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    SettingsChevronBox(contentDescription = strings.editProfilUsaha)
                }
            }
        }

        // 2. Kartu Pengeluaran Operasional & Modal (Fitur Baru)
        item {
            val totalExp = allExpenses.sumOf { it.amount }
            val expSubtitle = if (allExpenses.isNotEmpty()) {
                "${allExpenses.size} catatan • ${FormatUtils.formatRupiah(totalExp)}"
            } else {
                strings.pengeluaranOperasionalDanModalDesc
            }
            SettingsMenuCard(
                icon = ModernIcons.WalletCards,
                title = strings.pengeluaranOperasionalDanModal,
                subtitle = expSubtitle,
                subtitleHighlight = allExpenses.isNotEmpty(),
                subtitleColor = if (allExpenses.isNotEmpty()) StatusAmber else null,
                iconBgColor = StatusAmber.copy(alpha = 0.14f),
                iconTint = StatusAmber,
                borderColor = cardBorderColor,
                testTag = "settings_expenses_card",
                onClick = onOpenExpenses
            )
        }

        // 3. Sakelar Cepat Tema Gelap / Terang (Real-time & Permanen)
        item {
            Card(
                onClick = { viewModel.toggleThemeMode() },
                shape = CardShape2XL,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .neumorphicSurface(cornerRadius = 18.dp, elevationScale = 0.85f)
                    .testTag("settings_quick_theme_switch_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(IconContainerShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                            contentDescription = strings.temaTampilan,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnglish) "Dark Mode" else "Tema Gelap (Dark Mode)",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isDarkTheme) {
                                if (isEnglish) "Soft Forest Dark is active" else "Soft Forest Dark sedang aktif"
                            } else {
                                if (isEnglish) "Soft Emerald Daylight is active" else "Soft Emerald Daylight sedang aktif"
                            },
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = { checked ->
                            viewModel.setThemeMode(if (checked) AppThemeMode.DARK else AppThemeMode.LIGHT)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("settings_dark_mode_switch")
                    )
                }
            }
        }

        // 4. Kartu Tema & Bahasa
        item {
            SettingsMenuCard(
                icon = Icons.Outlined.Palette,
                title = strings.temaDanBahasa,
                subtitle = themeLanguageSummary,
                subtitleHighlight = true,
                borderColor = cardBorderColor,
                testTag = "settings_theme_language_card",
                onClick = { showThemeLanguageDialog = true }
            )
        }

        // 4. Kartu Backup & Pemulihan
        item {
            SettingsMenuCard(
                icon = Icons.Outlined.CloudUpload,
                title = strings.backupDanPemulihan,
                subtitle = backupTimeSummary,
                subtitleHighlight = lastSyncTime > 0L || hasPendingSync || isSyncing,
                subtitleColor = when {
                    isSyncing -> StatusBlue
                    hasPendingSync -> StatusAmber
                    lastSyncTime > 0L || lastBackupTime > 0L -> StatusGreen
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                borderColor = cardBorderColor,
                testTag = "settings_backup_restore_card",
                onClick = { showBackupRestoreDialog = true }
            )
        }

        // 5. Kartu Tutorial Singkat
        item {
            SettingsMenuCard(
                icon = Icons.Outlined.MenuBook,
                title = strings.tutorialSingkat,
                subtitle = strings.tutorialSingkatDesc,
                borderColor = cardBorderColor,
                testTag = "settings_tutorial_button",
                onClick = onOpenTutorial
            )
        }

        // 6. Kartu Tentang Aplikasi
        item {
            val statusSubtext = if (AppConfig.IS_TRIAL) {
                "${strings.versiTrialLabel} • ${strings.developerRafline}"
            } else {
                "${strings.fullVersionLabel} • ${strings.developerRafline}"
            }
            SettingsMenuCard(
                icon = Icons.Outlined.Info,
                title = strings.tentangAplikasi,
                subtitle = statusSubtext,
                borderColor = cardBorderColor,
                testTag = "settings_about_button",
                onClick = onOpenAbout
            )
        }

        // 7. Kartu Akun, Lisensi & Kunci 1 Perangkat
        item {
            Card(
                shape = CardShape2XL,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .neumorphicSurface(cornerRadius = 18.dp)
                    .testTag("settings_account_license_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(IconContainerShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = strings.akunDanLisensi,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.akunDanLisensi,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = authProfile.email,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (AppConfig.REQUIRE_LICENSE_ACTIVATION) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.kodeLisensiLabel,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = authProfile.licenseCode.ifBlank { "-" },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.perangkatTerikatLabel,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = DeviceIdHelper.getShortDisplayId(authProfile.registeredDeviceId),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))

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
                                imageVector = Icons.Outlined.CloudDone,
                                contentDescription = cloudSyncStatusText,
                                tint = when {
                                    isSyncing -> StatusBlue
                                    hasPendingSync -> StatusAmber
                                    lastSyncTime > 0L -> StatusGreen
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = cloudSyncStatusText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when {
                                        isSyncing -> StatusBlue
                                        hasPendingSync -> StatusAmber
                                        lastSyncTime > 0L -> StatusGreen
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isEnglish) "Auto-sync real-time & every 1 hour" else "Sinkronisasi real-time & tiap 1 jam",
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.syncNow(showToast = true) },
                            enabled = !isSyncing,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("settings_sync_now_button")
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Sync,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isEnglish) "Sync" else "Sinkron",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showSignOutConfirmDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("settings_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Logout,
                            contentDescription = null,
                            tint = StatusRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.keluarAkun,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusRed
                        )
                    }
                }
            }
        }

        // 7. Footer Versi Aplikasi (teks informasi statis)
        item {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 14.dp)
            ) {
                Text(
                    text = "${strings.versiAplikasi} • ${strings.developerRafline}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }

    // === MODAL 1: EDIT PROFIL USAHA ===
    if (showEditProfileDialog) {
        BusinessProfileEditDialog(
            initialProfile = businessProfile,
            strings = strings,
            isEnglish = isEnglish,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, tagline, iconKey, colorKey ->
                viewModel.updateBusinessProfile(
                    name = name,
                    tagline = tagline,
                    iconKey = iconKey,
                    colorKey = colorKey
                )
                showEditProfileDialog = false
            }
        )
    }

    // === MODAL 2: TEMA & BAHASA ===
    if (showThemeLanguageDialog) {
        ThemeLanguageDialog(
            strings = strings,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onSelectTheme = { viewModel.setThemeMode(it) },
            onSelectLanguage = { viewModel.setLanguage(it) },
            onDismiss = { showThemeLanguageDialog = false }
        )
    }

    // === MODAL 3: BACKUP & PEMULIHAN ===
    if (showBackupRestoreDialog) {
        BackupRestoreDialog(
            strings = strings,
            isEnglish = isEnglish,
            lastBackupTime = lastBackupTime,
            cloudSyncStatusText = cloudSyncStatusText,
            hasCloudSynced = lastSyncTime > 0L,
            hasPendingSync = hasPendingSync,
            isSyncing = isSyncing,
            isDarkTheme = isDarkTheme,
            onSyncCloudNow = { viewModel.syncNow(showToast = true) },
            onBackupToDrive = {
                val fileName = "CatatJualan_Backup_${FormatUtils.getTodayDateIso()}.json"
                createDocumentLauncher.launch(fileName)
            },
            onRestoreData = {
                pickDocumentLauncher.launch("application/json")
            },
            onShareBackup = {
                scope.launch {
                    val json = viewModel.exportBackupJson()
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, json)
                        putExtra(Intent.EXTRA_SUBJECT, "Catat Jualan Backup ${FormatUtils.getTodayDateIso()}")
                        type = "text/plain"
                    }
                    val shareIntent = Intent.createChooser(sendIntent, strings.kirimSimpanBackupChooser)
                    context.startActivity(shareIntent)
                    viewModel.recordBackupSuccess()
                }
            },
            onDismiss = { showBackupRestoreDialog = false }
        )
    }

    // === DIALOG KONFIRMASI RESTORE ===
    if (showConfirmRestoreDialog && pendingRestoreJson != null) {
        AlertDialog(
            onDismissRequest = {
                showConfirmRestoreDialog = false
                pendingRestoreJson = null
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text(strings.konfirmasiPulihkanJudul, fontWeight = FontWeight.Bold) },
            text = { Text(strings.konfirmasiPulihkanDesc, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        val jsonToRestore = pendingRestoreJson
                        showConfirmRestoreDialog = false
                        pendingRestoreJson = null
                        if (jsonToRestore != null) {
                            viewModel.restoreBackup(jsonToRestore) { }
                        }
                    }
                ) {
                    Text(strings.pulihkanSekarang)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showConfirmRestoreDialog = false
                        pendingRestoreJson = null
                    }
                ) {
                    Text(strings.batal)
                }
            }
        )
    }

    // === DIALOG SUKSES BACKUP ===
    if (showBackupSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showBackupSuccessDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.CloudDone,
                    contentDescription = null,
                    tint = StatusGreen
                )
            },
            title = { Text(strings.backupBerhasilDisimpanJudul, fontWeight = FontWeight.Bold) },
            text = { Text(strings.backupBerhasilDisimpanDesc, fontSize = 14.sp) },
            confirmButton = {
                Button(onClick = { showBackupSuccessDialog = false }) {
                    Text(strings.selesai)
                }
            }
        )
    }

    // === DIALOG KONFIRMASI KELUAR AKUN ===
    if (showSignOutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Logout,
                    contentDescription = null,
                    tint = StatusRed
                )
            },
            title = { Text(strings.konfirmasiKeluarJudul, fontWeight = FontWeight.Bold) },
            text = { Text(strings.konfirmasiKeluarDesc, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirmDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                ) {
                    Text(strings.keluarSekarang, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirmDialog = false }) {
                    Text(strings.batal)
                }
            }
        )
    }
}

@Composable
private fun SettingsMenuCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit,
    subtitleHighlight: Boolean = false,
    subtitleColor: Color? = null,
    iconBgColor: Color = MaterialTheme.colorScheme.primaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.primary
) {
    val resolvedSubtitleColor = subtitleColor ?: if (subtitleHighlight) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        onClick = onClick,
        shape = CardShape2XL,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .neumorphicSurface(cornerRadius = 18.dp, elevationScale = 0.85f)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(IconContainerShape)
                    .background(iconBgColor)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    fontWeight = if (subtitleHighlight) FontWeight.SemiBold else FontWeight.Normal,
                    color = resolvedSubtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            SettingsChevronBox(contentDescription = title)
        }
    }
}

@Composable
private fun SettingsChevronBox(contentDescription: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ThemeLanguageDialog(
    strings: AppStrings,
    currentLang: AppLanguage,
    isDarkTheme: Boolean,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val currentDensity = LocalDensity.current
    val cardBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
    val selectedOptionTint = MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.18f else 0.08f)
    val unselectedOptionBg = if (isDarkTheme) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.background
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(
            LocalDensity provides Density(density = currentDensity.density, fontScale = 1.0f)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .padding(vertical = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 620.dp)
                ) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = strings.temaDanBahasa,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.temaDanBahasa,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.temaDanBahasaDesc,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.tutup,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                    ) {
                        // Tema Tampilan
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SubOptionLabel(
                                icon = if (isDarkTheme) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                                text = strings.temaTampilan
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ThemeOptionPill(
                                    label = strings.temaTerangSingkat,
                                    icon = Icons.Outlined.LightMode,
                                    isSelected = !isDarkTheme,
                                    selectedBg = selectedOptionTint,
                                    unselectedBg = unselectedOptionBg,
                                    borderColor = cardBorderColor,
                                    onClick = { onSelectTheme(AppThemeMode.LIGHT) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_option_light")
                                )
                                ThemeOptionPill(
                                    label = strings.temaGelapSingkat,
                                    icon = Icons.Outlined.DarkMode,
                                    isSelected = isDarkTheme,
                                    selectedBg = selectedOptionTint,
                                    unselectedBg = unselectedOptionBg,
                                    borderColor = cardBorderColor,
                                    onClick = { onSelectTheme(AppThemeMode.DARK) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_option_dark")
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))

                        // Bahasa Aplikasi
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SubOptionLabel(
                                icon = Icons.Outlined.Language,
                                text = strings.pilihanBahasa
                            )
                            AppLanguage.entries.forEach { lang ->
                                val isSelected = currentLang == lang
                                val subtitle = if (lang == AppLanguage.INDONESIAN) {
                                    strings.bahasaIndonesiaDesc
                                } else {
                                    strings.bahasaEnglishDesc
                                }
                                val langBadge = if (lang == AppLanguage.INDONESIAN) "ID" else "EN"

                                Surface(
                                    onClick = { onSelectLanguage(lang) },
                                    shape = OptionCardShape,
                                    color = if (isSelected) selectedOptionTint else unselectedOptionBg,
                                    shadowElevation = 0.dp,
                                    tonalElevation = 0.dp,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else cardBorderColor
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lang_option_${lang.code}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isSelected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                                    }
                                                )
                                        ) {
                                            Text(
                                                text = langBadge,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = lang.displayName,
                                                fontSize = 14.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = subtitle,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))
                                        SelectionCheckCircle(isSelected = isSelected)
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text(strings.selesai, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupRestoreDialog(
    strings: AppStrings,
    isEnglish: Boolean,
    lastBackupTime: Long,
    cloudSyncStatusText: String,
    hasCloudSynced: Boolean,
    hasPendingSync: Boolean,
    isSyncing: Boolean,
    isDarkTheme: Boolean,
    onSyncCloudNow: () -> Unit,
    onBackupToDrive: () -> Unit,
    onRestoreData: () -> Unit,
    onShareBackup: () -> Unit,
    onDismiss: () -> Unit
) {
    val currentDensity = LocalDensity.current
    val cardBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
    val unselectedOptionBg = if (isDarkTheme) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.background
    }
    val dateLocale = if (isEnglish) Locale.ENGLISH else Locale("id", "ID")
    val backupTimeStr = if (lastBackupTime > 0) {
        SimpleDateFormat("dd MMMM yyyy, HH:mm", dateLocale).format(Date(lastBackupTime))
    } else {
        strings.belumPernahDicadangkan
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(
            LocalDensity provides Density(density = currentDensity.density, fontScale = 1.0f)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .padding(vertical = 20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = strings.backupDanPemulihan,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.backupDanPemulihan,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.backupDanPemulihanDesc,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.tutup,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                    ) {
                        // Indikator Auto-Sync Cloud
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isSyncing -> StatusBlue.copy(alpha = 0.12f)
                                hasPendingSync -> StatusAmber.copy(alpha = 0.12f)
                                hasCloudSynced -> StatusGreen.copy(alpha = 0.10f)
                                else -> unselectedOptionBg
                            },
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudDone,
                                        contentDescription = null,
                                        tint = when {
                                            isSyncing -> StatusBlue
                                            hasPendingSync -> StatusAmber
                                            hasCloudSynced -> StatusGreen
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = cloudSyncStatusText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = when {
                                                isSyncing -> StatusBlue
                                                hasPendingSync -> StatusAmber
                                                hasCloudSynced -> StatusGreen
                                                else -> MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${strings.terakhirBackupPrefix} $backupTimeStr",
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                TextButton(
                                    onClick = onSyncCloudNow,
                                    enabled = !isSyncing,
                                    modifier = Modifier.testTag("btn_sync_cloud_now")
                                ) {
                                    Text(
                                        text = if (isEnglish) "Sync" else "Sinkron",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Tombol 1: Backup ke Google Drive
                        Button(
                            onClick = onBackupToDrive,
                            shape = RoundedCornerShape(14.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_backup_drive")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.backupKeGoogleDrive,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Tombol 2: Pemulihan Data (full width agar tidak pernah terpotong)
                        OutlinedButton(
                            onClick = onRestoreData,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_restore_drive")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.pemulihanData,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Tombol 3: Bagikan Backup (full width agar tidak pernah terpotong)
                        OutlinedButton(
                            onClick = onShareBackup,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, cardBorderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_share_backup")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.bagikanBackup,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(strings.tutup, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubOptionLabel(
    icon: ImageVector,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ThemeOptionPill(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    selectedBg: Color,
    unselectedBg: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = OptionCardShape,
        color = if (isSelected) selectedBg else unselectedBg,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else borderColor
        ),
        modifier = modifier.height(50.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isSelected) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionCheckCircle(isSelected: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            }
        ),
        modifier = Modifier.size(22.dp)
    ) {
        if (isSelected) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
