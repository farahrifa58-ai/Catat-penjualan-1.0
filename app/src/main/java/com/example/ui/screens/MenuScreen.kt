package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.entity.MenuItemEntity
import com.example.data.local.entity.StallEntity
import com.example.data.local.entity.StallMenuPriceEntity
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.LucideUtensilsCrossedIcon
import com.example.model.TranslationHelper
import com.example.ui.components.ActiveCornerCheckBadge
import com.example.ui.components.CompactRupiahInput
import com.example.ui.components.ModernIcons
import com.example.ui.components.ModernPrimaryFab
import com.example.ui.components.PastelIconContainer
import com.example.ui.components.SoftDeleteButton
import com.example.ui.components.SoftEditButton
import com.example.ui.components.neumorphicSurface
import com.example.ui.theme.MintSelectionDark
import com.example.ui.theme.MintSelectionLight
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.viewmodel.MainViewModel
import com.example.util.FormatUtils
import com.example.util.ImageStorageHelper
import com.example.util.PricingUtils

@Composable
fun MenuScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = TranslationHelper.get(language)
    val isEnglish = language == AppLanguage.ENGLISH
    val menuItems by viewModel.allMenuItems.collectAsStateWithLifecycle()
    val activeMenus by viewModel.activeMenuItems.collectAsStateWithLifecycle()
    val stalls by viewModel.allStalls.collectAsStateWithLifecycle()
    val allPrices by viewModel.allStallPrices.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Tab state: 0 = Daftar Menu, 1 = Daftar Lapak
    var selectedFeatureTab by remember { mutableIntStateOf(0) }

    // Dialog states for Menu
    var showAddEditMenuDialog by remember { mutableStateOf(false) }
    var editingMenuItem by remember { mutableStateOf<MenuItemEntity?>(null) }
    var menuItemToDelete by remember { mutableStateOf<MenuItemEntity?>(null) }

    // Dialog states for Stall
    var showAddEditStallDialog by remember { mutableStateOf(false) }
    var editingStall by remember { mutableStateOf<StallEntity?>(null) }
    var detailStall by remember { mutableStateOf<StallEntity?>(null) }
    var stallToDelete by remember { mutableStateOf<StallEntity?>(null) }

    // Dialog states for Info
    var showMenuInfoDialog by remember { mutableStateOf(false) }
    var showStallInfoDialog by remember { mutableStateOf(false) }
    var showTrialLimitAlert by remember { mutableStateOf<String?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (selectedFeatureTab == 0) {
                ModernPrimaryFab(
                    text = strings.tambahMenuPendek,
                    icon = ModernIcons.Plus,
                    onClick = {
                        if (viewModel.isTrial && menuItems.size >= com.example.util.AppConfig.TRIAL_MAX_PRODUCTS) {
                            showTrialLimitAlert = "menu"
                        } else {
                            editingMenuItem = null
                            showAddEditMenuDialog = true
                        }
                    },
                    modifier = Modifier.testTag("menu_fab_add")
                )
            } else {
                ModernPrimaryFab(
                    text = strings.tambahLapakPendek,
                    icon = ModernIcons.Plus,
                    onClick = {
                        if (viewModel.isTrial && stalls.size >= com.example.util.AppConfig.TRIAL_MAX_STALLS) {
                            showTrialLimitAlert = "stall"
                        } else {
                            editingStall = null
                            showAddEditStallDialog = true
                        }
                    },
                    modifier = Modifier.testTag("stall_fab_add")
                )
            }
        },
        modifier = modifier
    ) { innerPadding ->
        val isDark = MaterialTheme.colorScheme.background.red < 0.2f
        val mintSelectedBg = if (isDark) MintSelectionDark else MintSelectionLight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // === TWO-BUTTON SWITCH BAR: [DAFTAR MENU] | [DAFTAR LAPAK] ===
            Surface(
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val tabShape = RoundedCornerShape(13.dp)

                    // Tab 1: Daftar Menu
                    val isMenuSelected = selectedFeatureTab == 0
                    Box(modifier = Modifier.weight(1f)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .neumorphicSurface(
                                    cornerRadius = 13.dp,
                                    containerColor = if (isMenuSelected) mintSelectedBg else MaterialTheme.colorScheme.surface,
                                    pressed = isMenuSelected,
                                    accentBorderColor = if (isMenuSelected) MaterialTheme.colorScheme.primary else null,
                                    elevationScale = 0.7f
                                )
                                .clip(tabShape)
                                .clickable { selectedFeatureTab = 0 }
                                .padding(horizontal = 10.dp)
                                .testTag("btn_tab_daftar_menu")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isMenuSelected) ModernIcons.BookOpenDuotone else ModernIcons.BookOpenOutline,
                                    contentDescription = null,
                                    tint = if (isMenuSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = strings.tabDaftarMenu,
                                    fontWeight = if (isMenuSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                    color = if (isMenuSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                        if (isMenuSelected) {
                            ActiveCornerCheckBadge(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 3.dp, end = 3.dp)
                            )
                        }
                    }

                    // Tab 2: Daftar Lapak
                    val isStallSelected = selectedFeatureTab == 1
                    Box(modifier = Modifier.weight(1f)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .neumorphicSurface(
                                    cornerRadius = 13.dp,
                                    containerColor = if (isStallSelected) mintSelectedBg else MaterialTheme.colorScheme.surface,
                                    pressed = isStallSelected,
                                    accentBorderColor = if (isStallSelected) MaterialTheme.colorScheme.primary else null,
                                    elevationScale = 0.7f
                                )
                                .clip(tabShape)
                                .clickable { selectedFeatureTab = 1 }
                                .padding(horizontal = 10.dp)
                                .testTag("btn_tab_daftar_lapak")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Store,
                                    contentDescription = null,
                                    tint = if (isStallSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = strings.tabDaftarLapak,
                                    fontWeight = if (isStallSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                    color = if (isStallSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                        if (isStallSelected) {
                            ActiveCornerCheckBadge(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 3.dp, end = 3.dp)
                            )
                        }
                    }
                }
            }

            // === TAB CONTENT ===
            if (selectedFeatureTab == 0) {
                // ==========================================
                // SUB-FEATURE 1: MASTER DAFTAR MENU MAKANAN
                // ==========================================
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.menuMakananJudul,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = strings.jenisMenuTerdaftarTemplate.format(menuItems.size),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { showMenuInfoDialog = true },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                    .testTag("btn_info_menu")
                            ) {
                                Icon(
                                    imageVector = ModernIcons.InfoCircle,
                                    contentDescription = strings.informasiMenu,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (menuItems.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                                    .neumorphicSurface(cornerRadius = 16.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp)
                                ) {
                                    PastelIconContainer(
                                        icon = ModernIcons.BookOpenOutline,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        size = 56.dp,
                                        iconSize = 26.dp,
                                        cornerRadius = 16.dp
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = strings.belumAdaMenuMakanan,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = strings.belumAdaMenuMakananDesc,
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(menuItems, key = { "menu_${it.id}" }) { item ->
                            val menuStallPrices = allPrices.filter { it.menuId == item.id }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .neumorphicSurface(cornerRadius = 16.dp, elevationScale = 0.8f)
                                    .testTag("menu_item_${item.id}")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    // Row 1: Thumbnail, Name/Status & Spaced Actions (Zero Overlap)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val menuPhotoModel = ImageStorageHelper.resolvePhotoModel(item.photoUri)
                                        if (menuPhotoModel != null) {
                                            AsyncImage(
                                                model = menuPhotoModel,
                                                contentDescription = item.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .border(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                                        RoundedCornerShape(11.dp)
                                                    )
                                            )
                                        } else {
                                            PastelIconContainer(
                                                icon = LucideUtensilsCrossedIcon,
                                                accentColor = if (item.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                size = 42.dp,
                                                iconSize = 19.dp,
                                                cornerRadius = 11.dp
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = if (item.isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                            )
                                            Text(
                                                text = "${if (item.isActive) strings.menuAktif else strings.nonaktif} • ${item.unit}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (item.isActive) StatusGreen else MaterialTheme.colorScheme.outline,
                                                maxLines = 1
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Switch(
                                                checked = item.isActive,
                                                onCheckedChange = { viewModel.toggleMenuItemActive(item) },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                                                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                                ),
                                                modifier = Modifier.scale(0.80f)
                                            )

                                            SoftEditButton(
                                                size = 36.dp,
                                                onClick = {
                                                    editingMenuItem = item
                                                    showAddEditMenuDialog = true
                                                },
                                                contentDescription = strings.editMenu
                                            )

                                            SoftDeleteButton(
                                                size = 36.dp,
                                                onClick = { menuItemToDelete = item },
                                                contentDescription = strings.hapusMenu
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Row 2: 2 Clear Base Price Cards (HPP Modal & Harga Jual Konsumen)
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (item.hpp > 0) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                    else StatusAmber.copy(alpha = 0.12f)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Column {
                                                Text(
                                                    text = if (isEnglish) "Production Cost (HPP)" else "HPP / Modal",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = if (item.hpp > 0) FormatUtils.formatRupiah(item.hpp) else strings.belumDiisi,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = if (item.hpp > 0) MaterialTheme.colorScheme.onSurface else StatusAmber,
                                                    maxLines = 1
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (item.price > 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                    else StatusAmber.copy(alpha = 0.12f)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Column {
                                                Text(
                                                    text = if (isEnglish) "Consumer Price" else "Harga Jual Konsumen",
                                                    fontSize = 10.sp,
                                                    color = if (item.price > 0) MaterialTheme.colorScheme.primary else StatusAmber,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = if (item.price > 0) FormatUtils.formatRupiah(item.price) else strings.belumDiisi,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = if (item.price > 0) MaterialTheme.colorScheme.primary else StatusAmber,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    // Row 3: Auto-Computed Deposit Price (Hak Anda) per Partner Stall
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        if (menuStallPrices.isEmpty()) {
                                            Text(
                                                text = if (item.price > 0) {
                                                    if (isEnglish) {
                                                        "Auto deposit price follows each stall's commission"
                                                    } else {
                                                        "Harga Setor (Hak Anda) otomatis mengikuti komisi tiap lapak"
                                                    }
                                                } else {
                                                    strings.belumAdaProdukDiLapak
                                                },
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else {
                                            val stallSummaryLines = menuStallPrices.mapNotNull { sp ->
                                                val stall = stalls.find { it.id == sp.stallId } ?: return@mapNotNull null
                                                val resolved = PricingUtils.resolve(item, stall, sp)
                                                if (resolved.depositPrice > 0) {
                                                    "${stall.name}: Hak ${FormatUtils.formatRupiah(resolved.depositPrice)} (Komisi ${FormatUtils.formatRupiah(resolved.commissionPerItem)})"
                                                } else {
                                                    "${stall.name}: ${strings.belumDiisi}"
                                                }
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = if (isEnglish) "Auto Deposit Price per Stall:" else "Harga Setor (Hak Anda) di Lapak:",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = stallSummaryLines.joinToString(" • "),
                                                    fontSize = 11.sp,
                                                    lineHeight = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // ======================================================
                // SUB-FEATURE 2: DAFTAR LAPAK & POTONGAN KOMISI OTOMATIS
                // ======================================================
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEnglish) "Partner Stalls & Commissions" else "Daftar Lapak & Komisi",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = strings.lapakTerdaftarTemplate.format(stalls.size),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { showStallInfoDialog = true },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                    .testTag("btn_info_stall")
                            ) {
                                Icon(
                                    imageVector = ModernIcons.InfoCircle,
                                    contentDescription = strings.informasiHargaLapak,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (stalls.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                                    .neumorphicSurface(cornerRadius = 16.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp)
                                ) {
                                    PastelIconContainer(
                                        icon = ModernIcons.Store,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        size = 56.dp,
                                        iconSize = 26.dp,
                                        cornerRadius = 16.dp
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = strings.belumAdaLapakTerdaftarJudul,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = strings.belumAdaLapakTerdaftarDesc,
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(stalls, key = { "stall_full_${it.id}" }) { stall ->
                            StallWithMenuPricesCard(
                                stall = stall,
                                activeMenus = activeMenus,
                                allPrices = allPrices,
                                strings = strings,
                                isEnglish = isEnglish,
                                onOpenStallDetail = {
                                    detailStall = stall
                                },
                                onEditStall = {
                                    editingStall = stall
                                    showAddEditStallDialog = true
                                },
                                onDeleteStall = {
                                    stallToDelete = stall
                                },
                                onToggleActive = {
                                    viewModel.toggleStallActive(stall)
                                },
                                onSaveStallCommission = { newCommission ->
                                    viewModel.updateStallCommission(stall, newCommission)
                                },
                                onSaveCustomCommission = { menuId, customCommission, resolvedDepositPrice ->
                                    viewModel.setStallProductCommission(
                                        stallId = stall.id,
                                        menuId = menuId,
                                        customCommission = customCommission,
                                        resolvedDepositPrice = resolvedDepositPrice
                                    )
                                },
                                onAddProduct = { menu ->
                                    val resolved = PricingUtils.resolve(menu, stall, null)
                                    viewModel.setStallPrice(stall.id, menu.id, resolved.depositPrice)
                                },
                                onRemoveProduct = { menuId ->
                                    viewModel.removeStallProduct(stall.id, menuId)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog: Add / Edit Menu Makanan (Simplified: HPP Modal + Harga Jual Konsumen)
    if (showAddEditMenuDialog) {
        val freshEditingMenu = editingMenuItem?.let { target ->
            menuItems.find { it.id == target.id } ?: target
        }
        AddEditMenuFullDialog(
            item = freshEditingMenu,
            stalls = stalls,
            allPrices = allPrices,
            strings = strings,
            isEnglish = isEnglish,
            onDismiss = { showAddEditMenuDialog = false },
            onSave = { name, hpp, unit, consumerPrice, photoUri, selectedStallIds, removedStallIds ->
                val stallPriceMap = selectedStallIds.associateWith { stallId ->
                    val stall = stalls.find { it.id == stallId }
                    val existing = freshEditingMenu?.let { existingMenu ->
                        allPrices.find { it.stallId == stallId && it.menuId == existingMenu.id }
                    }
                    val effectiveComm = existing?.customCommission ?: (stall?.commissionPerItem ?: 0.0)
                    (consumerPrice - effectiveComm).coerceAtLeast(0.0)
                }
                if (freshEditingMenu != null) {
                    viewModel.updateMenuItemFull(
                        item = freshEditingMenu.copy(
                            name = name,
                            hpp = hpp,
                            price = consumerPrice,
                            unit = unit,
                            photoUri = photoUri
                        ),
                        stallPrices = stallPriceMap,
                        removedStallIds = removedStallIds
                    )
                } else {
                    viewModel.addMenuItemFull(
                        name = name,
                        hpp = hpp,
                        unit = unit,
                        defaultPrice = consumerPrice,
                        photoUri = photoUri,
                        stallPrices = stallPriceMap,
                        removedStallIds = removedStallIds
                    )
                }
                showAddEditMenuDialog = false
            }
        )
    }

    // Dialog: Trial Limit Reached
    showTrialLimitAlert?.let { alertType ->
        val isStall = alertType == "stall"
        val limitName = if (isStall) {
            if (isEnglish) "2 Stalls" else "2 Lapak"
        } else {
            if (isEnglish) "2 Products" else "2 Produk"
        }
        AlertDialog(
            onDismissRequest = { showTrialLimitAlert = null },
            title = {
                Text(
                    text = strings.trialLimitTitleTemplate.format(limitName),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column {
                    Text(
                        text = strings.trialLimitDescTemplate.format(limitName),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = com.example.util.AppConfig.DEVELOPER_EMAIL,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:${com.example.util.AppConfig.DEVELOPER_EMAIL}")
                            putExtra(Intent.EXTRA_SUBJECT, "Upgrade Catat Jualan - Full Version")
                        }
                        try {
                            context.startActivity(Intent.createChooser(intent, strings.kirimEmailVia))
                        } catch (_: Exception) {}
                        showTrialLimitAlert = null
                    }
                ) {
                    Text(strings.hubungiViaEmail)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTrialLimitAlert = null }) {
                    Text(strings.tutup)
                }
            }
        )
    }

    // Dialog: Delete Menu Confirmation
    menuItemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { menuItemToDelete = null },
            title = { Text(strings.hapusMenu) },
            text = { Text("${strings.konfirmasiHapusMenu}: ${item.name}?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMenuItem(item.id)
                        menuItemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.hapus)
                }
            },
            dismissButton = {
                TextButton(onClick = { menuItemToDelete = null }) {
                    Text(strings.batal)
                }
            }
        )
    }

    // Dialog: Detail Lapak (Edit WA, Komisi Default, dan Komisi/Harga Khusus per Produk)
    detailStall?.let { selected ->
        val freshStall = stalls.find { it.id == selected.id } ?: selected
        StallDetailCommissionDialog(
            stall = freshStall,
            activeMenus = activeMenus,
            allPrices = allPrices,
            strings = strings,
            isEnglish = isEnglish,
            onDismiss = { detailStall = null },
            onSaveStallInfoAndCommission = { newPhone, newComm ->
                viewModel.updateStallCommission(freshStall.copy(phone = newPhone), newComm)
            },
            onSaveCustomCommission = { menuId, customComm, resolvedPrice ->
                viewModel.setStallProductCommission(
                    stallId = freshStall.id,
                    menuId = menuId,
                    customCommission = customComm,
                    resolvedDepositPrice = resolvedPrice
                )
            },
            onAddProduct = { menu ->
                val resolved = PricingUtils.resolve(menu, freshStall, null)
                viewModel.setStallPrice(freshStall.id, menu.id, resolved.depositPrice)
            },
            onRemoveProduct = { menuId ->
                viewModel.removeStallProduct(freshStall.id, menuId)
            }
        )
    }

    // Dialog: Add / Edit Lapak (With Potongan Komisi Lapak)
    if (showAddEditStallDialog) {
        val freshEditingStall = editingStall?.let { target ->
            stalls.find { it.id == target.id } ?: target
        }
        AddEditStallFullDialog(
            stall = freshEditingStall,
            activeMenus = activeMenus,
            allPrices = allPrices,
            strings = strings,
            isEnglish = isEnglish,
            onDismiss = { showAddEditStallDialog = false },
            onSave = { name, address, phone, notes, photoUri, commissionPerItem, selectedMenuIds, removedMenuIds ->
                val selectedPrices = selectedMenuIds.associateWith { menuId ->
                    val menu = activeMenus.find { it.id == menuId }
                    val existing = freshEditingStall?.let { st ->
                        allPrices.find { it.stallId == st.id && it.menuId == menuId }
                    }
                    val effectiveComm = existing?.customCommission ?: commissionPerItem
                    if (menu != null && menu.price > 0.0) {
                        (menu.price - effectiveComm).coerceAtLeast(0.0)
                    } else {
                        existing?.price ?: 0.0
                    }
                }
                if (freshEditingStall != null) {
                    viewModel.updateStallWithProducts(
                        stall = freshEditingStall.copy(
                            name = name,
                            address = address,
                            phone = phone,
                            notes = notes,
                            photoUri = photoUri,
                            commissionPerItem = commissionPerItem
                        ),
                        selectedMenuPrices = selectedPrices,
                        removedMenuIds = removedMenuIds
                    )
                } else {
                    viewModel.addStall(
                        name = name,
                        address = address,
                        phone = phone,
                        notes = notes,
                        photoUri = photoUri,
                        commissionPerItem = commissionPerItem,
                        initialPrices = selectedPrices
                    )
                }
                showAddEditStallDialog = false
            }
        )
    }

    // Dialog: Delete Stall Confirmation
    stallToDelete?.let { stall ->
        AlertDialog(
            onDismissRequest = { stallToDelete = null },
            title = { Text(strings.hapusLapak) },
            text = { Text("${strings.konfirmasiHapusLapak}: ${stall.name}?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteStall(stall.id)
                        stallToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.hapus)
                }
            },
            dismissButton = {
                TextButton(onClick = { stallToDelete = null }) {
                    Text(strings.batal)
                }
            }
        )
    }

    // Dialog: Info Menu Makanan
    if (showMenuInfoDialog) {
        AlertDialog(
            onDismissRequest = { showMenuInfoDialog = false },
            icon = {
                Icon(
                    imageVector = ModernIcons.InfoCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = strings.informasiMenu,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = if (isEnglish) {
                        "Set only 2 base prices per product: Production Cost (HPP) and Consumer Price. Each stall's deposit price (your share) is calculated automatically after deducting that stall's commission."
                    } else {
                        "Cukup isi 2 harga dasar di tiap produk: HPP / Modal Produksi dan Harga Jual Konsumen. Harga Setor (Hak Anda) di tiap lapak otomatis dihitung dari Harga Jual dikurangi Potongan Komisi Lapak."
                    },
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(onClick = { showMenuInfoDialog = false }) {
                    Text(strings.tutup)
                }
            }
        )
    }

    // Dialog: Info Komisi Lapak
    if (showStallInfoDialog) {
        AlertDialog(
            onDismissRequest = { showStallInfoDialog = false },
            icon = {
                Icon(
                    imageVector = ModernIcons.InfoCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = if (isEnglish) "Stall Commission System" else "Sistem Komisi Lapak Otomatis",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = if (isEnglish) {
                        "Set a default commission (Rp/item) per stall. Deposit Price (Your Share) = Consumer Price - Stall Commission. You can also set a custom commission on any individual product at a stall."
                    } else {
                        "Atur Potongan Komisi Lapak (Rp / item) di setiap kartu lapak. Sistem otomatis menghitung:\n• Hak Anda = Harga Jual Konsumen - Komisi Lapak\n• Untung Bersih = (Hak Anda - HPP) × Terjual\n\nJika ada produk dengan komisi berbeda di lapak tertentu, ketuk 'Komisi Khusus' pada kartu produknya."
                    },
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(onClick = { showStallInfoDialog = false }) {
                    Text(strings.tutup)
                }
            }
        )
    }
}

/**
 * Stall card with automatic Potongan Komisi Lapak (Rp / item) and transparent
 * product pricing breakdown (Jual | Komisi Lapak | Hak Anda).
 */
@Composable
fun StallWithMenuPricesCard(
    stall: StallEntity,
    activeMenus: List<MenuItemEntity>,
    allPrices: List<StallMenuPriceEntity>,
    strings: AppStrings,
    isEnglish: Boolean,
    onOpenStallDetail: () -> Unit = {},
    onEditStall: () -> Unit,
    onDeleteStall: () -> Unit,
    onToggleActive: () -> Unit,
    onSaveStallCommission: (Double) -> Unit,
    onSaveCustomCommission: (menuId: Long, customCommission: Double?, resolvedDepositPrice: Double) -> Unit,
    onAddProduct: (MenuItemEntity) -> Unit,
    onRemoveProduct: (menuId: Long) -> Unit
) {
    val stallPrices = remember(allPrices, stall.id) {
        allPrices.filter { it.stallId == stall.id }
    }
    val assignedMenus = remember(activeMenus, stallPrices) {
        val assignedIds = stallPrices.map { it.menuId }.toSet()
        activeMenus.filter { it.id in assignedIds }
    }
    val unassignedMenus = remember(activeMenus, stallPrices) {
        val assignedIds = stallPrices.map { it.menuId }.toSet()
        activeMenus.filter { it.id !in assignedIds }
    }

    var commissionDigits by remember(stall.id, stall.commissionPerItem) {
        mutableStateOf(if (stall.commissionPerItem > 0) stall.commissionPerItem.toLong().toString() else "")
    }
    var commissionDirty by remember(stall.id, stall.commissionPerItem) { mutableStateOf(false) }
    var addProductDropdownExpanded by remember { mutableStateOf(false) }

    val previewCommission = commissionDigits.toDoubleOrNull() ?: 0.0
    val previewStall = remember(stall, previewCommission) {
        stall.copy(commissionPerItem = previewCommission)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .neumorphicSurface(cornerRadius = 16.dp, elevationScale = 0.85f)
            .testTag("stall_full_card_${stall.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Section 1: Avatar, Name, Address, Status Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val stallPhotoModel = ImageStorageHelper.resolvePhotoModel(stall.photoUri)
                if (stallPhotoModel != null) {
                    AsyncImage(
                        model = stallPhotoModel,
                        contentDescription = stall.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                RoundedCornerShape(11.dp)
                            )
                    )
                } else {
                    PastelIconContainer(
                        icon = ModernIcons.Store,
                        accentColor = if (stall.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        size = 44.dp,
                        iconSize = 20.dp,
                        cornerRadius = 11.dp
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stall.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (stall.isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                    )
                    if (stall.phone.isNotBlank()) {
                        Text(
                            text = "WA: ${stall.phone}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = StatusGreen
                        )
                    }
                    if (stall.address.isNotBlank()) {
                        Text(
                            text = stall.address,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = strings.produkUnitTemplate.format(assignedMenus.size),
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (stall.notes.isNotBlank()) {
                        Text(
                            text = stall.notes,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (stall.isActive) StatusGreen.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (stall.isActive) strings.aktif else strings.nonaktif,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (stall.isActive) StatusGreen else MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Section 2: Clean Spaced Action Bar (Status row + Detail/Edit/Delete row)
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = strings.statusLapakLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (stall.isActive) strings.aktif else strings.nonaktif,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (stall.isActive) StatusGreen else MaterialTheme.colorScheme.outline
                        )
                    }
                    Switch(
                        checked = stall.isActive,
                        onCheckedChange = { onToggleActive() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.scale(0.82f)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onOpenStallDetail,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .testTag("btn_stall_detail_${stall.id}")
                    ) {
                        Text(
                            text = if (isEnglish) "Stall Detail" else "Detail Lapak",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    SoftEditButton(
                        size = 36.dp,
                        onClick = onEditStall,
                        contentDescription = strings.editLapak,
                        label = if (isEnglish) "Edit" else "Edit"
                    )

                    SoftDeleteButton(
                        size = 36.dp,
                        onClick = onDeleteStall,
                        contentDescription = strings.hapusLapak
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Section 3: Potongan Komisi Lapak (Rp / item)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(10.dp)
            ) {
                Text(
                    text = if (isEnglish) "Stall Commission (Rp / item)" else "Potongan Komisi Lapak (Rp / item)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isEnglish) {
                        "Your Share = Consumer Price - Stall Commission"
                    } else {
                        "Hak Anda = Harga Jual Konsumen - Komisi Lapak"
                    },
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompactRupiahInput(
                        digits = commissionDigits,
                        onDigitsChange = {
                            commissionDigits = it
                            commissionDirty = true
                        },
                        placeholder = "0",
                        height = 46.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_stall_commission_${stall.id}")
                    )

                    Button(
                        onClick = {
                            val parsed = commissionDigits.toDoubleOrNull() ?: 0.0
                            onSaveStallCommission(parsed.coerceAtLeast(0.0))
                            commissionDirty = false
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (commissionDirty) MaterialTheme.colorScheme.primary else StatusGreen,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("btn_save_stall_commission_${stall.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = strings.simpan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (commissionDirty) strings.simpan else "OK",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Section 4: Products Supplied to This Stall (Transparent Breakdown)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f))
                    .padding(10.dp)
            ) {
                Text(
                    text = if (isEnglish) "Products at ${stall.name}" else "Rincian Produk di ${stall.name}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (activeMenus.isEmpty()) {
                    Text(
                        text = strings.belumAdaMenuAktifUntukLapak,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (assignedMenus.isEmpty()) {
                    Text(
                        text = strings.belumAdaProdukDiLapak,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    assignedMenus.forEach { menu ->
                        key(stall.id, menu.id) {
                            val savedPriceEntity = stallPrices.find { it.menuId == menu.id }
                            ProductCommissionRowInStall(
                                menu = menu,
                                stall = previewStall,
                                stallPrice = savedPriceEntity,
                                strings = strings,
                                isEnglish = isEnglish,
                                onSaveCustomCommission = { customComm, resolvedDeposit ->
                                    onSaveCustomCommission(menu.id, customComm, resolvedDeposit)
                                },
                                onRemove = { onRemoveProduct(menu.id) }
                            )
                        }
                    }
                }

                if (unassignedMenus.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Box {
                        OutlinedButton(
                            onClick = { addProductDropdownExpanded = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.Plus,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.tambahProdukKeLapak,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        DropdownMenu(
                            expanded = addProductDropdownExpanded,
                            onDismissRequest = { addProductDropdownExpanded = false }
                        ) {
                            unassignedMenus.forEach { m ->
                                val preview = PricingUtils.resolve(m, previewStall, null)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${m.name} (Hak: ${FormatUtils.formatRupiah(preview.depositPrice)})",
                                            fontSize = 13.sp
                                        )
                                    },
                                    onClick = {
                                        onAddProduct(m)
                                        addProductDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Transparent product breakdown row inside a Stall card:
 *   Jual: Rp 10.000 | Komisi Lapak: Rp 2.000 | Hak Anda: Rp 8.000
 * With optional per-product custom commission override and zero overlapping buttons.
 */
@Composable
fun ProductCommissionRowInStall(
    menu: MenuItemEntity,
    stall: StallEntity,
    stallPrice: StallMenuPriceEntity?,
    strings: AppStrings,
    isEnglish: Boolean,
    onSaveCustomCommission: (customCommission: Double?, resolvedDepositPrice: Double) -> Unit,
    onRemove: () -> Unit
) {
    val pricing = remember(menu, stall.commissionPerItem, stallPrice) {
        PricingUtils.resolve(menu, stall, stallPrice)
    }

    var showCustomEditor by remember(menu.id, stall.id) { mutableStateOf(false) }
    var customCommDigits by remember(menu.id, stall.id, stallPrice?.customCommission, stall.commissionPerItem) {
        val initVal = stallPrice?.customCommission ?: stall.commissionPerItem
        mutableStateOf(if (initVal > 0) initVal.toLong().toString() else "")
    }

    val hasValidPricing = pricing.consumerPrice > 0.0 && menu.hpp > 0.0
    val netProfitPerItem = pricing.netProfitPerItem

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .neumorphicSurface(cornerRadius = 12.dp, elevationScale = 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            // Row 1: Product Name + Profit Badge + Delete Button (Proper 8.dp spacing, ZERO overlap)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = menu.name.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() },
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            when {
                                !hasValidPricing -> StatusAmber.copy(alpha = 0.14f)
                                netProfitPerItem > 0 -> StatusGreen.copy(alpha = 0.12f)
                                netProfitPerItem < 0 -> StatusRed.copy(alpha = 0.12f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = when {
                            !hasValidPricing -> strings.isiHppDanHarga
                            netProfitPerItem >= 0 -> "${strings.labaPrefix} +${FormatUtils.formatRupiah(netProfitPerItem)}"
                            else -> "${strings.labaPrefix} ${FormatUtils.formatRupiah(netProfitPerItem)}"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        color = when {
                            !hasValidPricing -> StatusAmber
                            netProfitPerItem > 0 -> StatusGreen
                            netProfitPerItem < 0 -> StatusRed
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                SoftDeleteButton(
                    size = 34.dp,
                    onClick = onRemove,
                    contentDescription = strings.hapusDariLapak
                )
            }

            Spacer(modifier = Modifier.height(7.dp))

            // Row 2: Transparent Auto-Computed Breakdown Strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f))
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (isEnglish) {
                        "Sell: ${FormatUtils.formatRupiah(pricing.consumerPrice)} | Comm: ${FormatUtils.formatRupiah(pricing.commissionPerItem)} | Yours: ${FormatUtils.formatRupiah(pricing.depositPrice)}"
                    } else {
                        "Jual: ${FormatUtils.formatRupiah(pricing.consumerPrice)} | Komisi Lapak: ${FormatUtils.formatRupiah(pricing.commissionPerItem)} | Hak Anda: ${FormatUtils.formatRupiah(pricing.depositPrice)}"
                    },
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 16.sp
                )
                Text(
                    text = if (menu.hpp > 0) {
                        "HPP: ${FormatUtils.formatRupiah(menu.hpp)} / ${menu.unit} • ${if (isEnglish) "Net" else "Untung Bersih"}: ${FormatUtils.formatRupiah(netProfitPerItem)}/${menu.unit}"
                    } else {
                        "HPP: ${strings.belumDiisi} (${menu.unit})"
                    },
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(7.dp))

            // Row 3: Optional Per-Product Custom Commission Toggle & Editor
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (pricing.isCustomCommission) StatusAmber.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        )
                        .clickable { showCustomEditor = !showCustomEditor }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (pricing.isCustomCommission) {
                            if (isEnglish) "Custom Commission: ${FormatUtils.formatRupiah(pricing.commissionPerItem)} (Edit)"
                            else "Komisi Khusus: ${FormatUtils.formatRupiah(pricing.commissionPerItem)} • Ubah"
                        } else {
                            if (isEnglish) "Set Custom Commission" else "Atur Komisi Khusus Produk Ini"
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (pricing.isCustomCommission) StatusAmber else MaterialTheme.colorScheme.primary
                    )
                }

                if (pricing.isCustomCommission && !showCustomEditor) {
                    Text(
                        text = if (isEnglish) "Reset" else "Ikut Lapak",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                val fallbackDeposit = (menu.price - stall.commissionPerItem).coerceAtLeast(0.0)
                                onSaveCustomCommission(null, fallbackDeposit)
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }

            if (showCustomEditor) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompactRupiahInput(
                        digits = customCommDigits,
                        onDigitsChange = { customCommDigits = it },
                        placeholder = "0",
                        height = 46.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_custom_comm_${stall.id}_${menu.id}")
                    )

                    Button(
                        onClick = {
                            val customComm = (customCommDigits.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            val newDeposit = (pricing.consumerPrice - customComm).coerceAtLeast(0.0)
                            onSaveCustomCommission(customComm, newDeposit)
                            showCustomEditor = false
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("btn_save_custom_comm_${stall.id}_${menu.id}")
                    ) {
                        Text(strings.simpan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (pricing.isCustomCommission) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = {
                            val defaultDeposit = (pricing.consumerPrice - stall.commissionPerItem).coerceAtLeast(0.0)
                            onSaveCustomCommission(null, defaultDeposit)
                            showCustomEditor = false
                        },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (isEnglish) "Use Stall Default (${FormatUtils.formatRupiah(stall.commissionPerItem)})"
                            else "Kembalikan ke Komisi Lapak (${FormatUtils.formatRupiah(stall.commissionPerItem)})",
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog for Adding / Editing a Stall with Potongan Komisi Lapak (Rp / item)
 * and clean checklist of active products showing live auto-computed Hak Anda.
 */
@Composable
fun AddEditStallFullDialog(
    stall: StallEntity?,
    activeMenus: List<MenuItemEntity>,
    allPrices: List<StallMenuPriceEntity>,
    strings: AppStrings,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        address: String,
        phone: String,
        notes: String,
        photoUri: String?,
        commissionPerItem: Double,
        selectedMenuIds: Set<Long>,
        removedMenuIds: Set<Long>
    ) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(stall?.name ?: "") }
    var address by remember { mutableStateOf(stall?.address ?: "") }
    var phone by remember { mutableStateOf(stall?.phone ?: "") }
    var notes by remember { mutableStateOf(stall?.notes ?: "") }
    var stallPhotoUri by remember { mutableStateOf(stall?.photoUri) }
    var commissionDigits by remember {
        mutableStateOf(
            if (stall != null && stall.commissionPerItem > 0) stall.commissionPerItem.toLong().toString() else ""
        )
    }

    val selectedMenuMap = remember { mutableStateMapOf<Long, Boolean>() }

    LaunchedEffect(stall, activeMenus) {
        val existingStallPrices = if (stall != null) {
            allPrices.filter { it.stallId == stall.id }
        } else {
            emptyList()
        }
        activeMenus.forEach { m ->
            val existingPriceEntry = existingStallPrices.find { it.menuId == m.id }
            if (!selectedMenuMap.containsKey(m.id)) {
                selectedMenuMap[m.id] = if (stall != null) existingPriceEntry != null else true
            }
        }
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = ImageStorageHelper.saveImageLocally(context, uri, "stall")
            if (saved != null) stallPhotoUri = saved
        }
    }

    val parsedCommission = (commissionDigits.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (stall == null) strings.tambahLapak else strings.editLapak,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Photo Section
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(10.dp)
                    ) {
                        val dialogStallPhotoModel = ImageStorageHelper.resolvePhotoModel(stallPhotoUri)
                        if (dialogStallPhotoModel != null) {
                            AsyncImage(
                                model = dialogStallPhotoModel,
                                contentDescription = strings.fotoLapakOpsional,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.fotoLapakOpsional,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        pickPhotoLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (stallPhotoUri == null) strings.pilihFoto else strings.gantiFoto, fontSize = 12.sp)
                                }

                                if (stallPhotoUri != null) {
                                    OutlinedButton(
                                        onClick = { stallPhotoUri = null },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text(strings.hapus, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                // Nama Lapak
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.namaLapakLabel) },
                    placeholder = { Text(strings.contohLapakHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_stall_name_field")
                )

                // No. WhatsApp Lapak (Opsional — untuk Kirim Nota Otomatis)
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = {
                        Text(
                            if (isEnglish) "Stall Owner WhatsApp (Optional)"
                            else "No. WhatsApp Lapak (Opsional)"
                        )
                    },
                    placeholder = { Text("08123456789") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_stall_phone_field")
                )

                // Potongan Komisi Lapak (Rp / item)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isEnglish) "Stall Commission (Rp / item)" else "Potongan Komisi Lapak (Rp / item)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    CompactRupiahInput(
                        digits = commissionDigits,
                        onDigitsChange = { commissionDigits = it },
                        placeholder = "Contoh: 2.000",
                        height = 48.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_stall_commission_field")
                    )
                    Text(
                        text = if (isEnglish) {
                            "Automatically deducted from each product's consumer price."
                        } else {
                            "Otomatis memotong Harga Jual Konsumen untuk menghitung Hak Anda."
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Alamat / Lokasi Singkat Lapak (Opsional — otomatis tampil di Poster Promosi jika diisi)
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = {
                        Text(
                            if (isEnglish) "Short Stall Address / Location (Optional)"
                            else "Alamat / Lokasi Singkat Lapak (Opsional)"
                        )
                    },
                    placeholder = {
                        Text(
                            if (isEnglish) "e.g. Front of Main Gate, Jl. Pemuda No. 12"
                            else "Contoh: Depan Gerbang SMAN 1, Jl. Pemuda No. 12"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_stall_address_field")
                )

                // Catatan
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.catatanLapakOpsional) },
                    placeholder = { Text(strings.catatanLapakHint) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                // Checklist produk yang disetor + Preview Hak Anda otomatis
                if (activeMenus.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.pilihProdukDisetor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    activeMenus.forEach { menu ->
                        val isChecked = selectedMenuMap[menu.id] ?: false
                        val autoDeposit = (menu.price - parsedCommission).coerceAtLeast(0.0)
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isChecked) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedMenuMap[menu.id] = !isChecked }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked -> selectedMenuMap[menu.id] = checked }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = menu.name.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (menu.price > 0) {
                                            "Jual ${FormatUtils.formatRupiah(menu.price)} • Hak Anda ${FormatUtils.formatRupiah(autoDeposit)}"
                                        } else {
                                            "Harga jual belum diisi"
                                        },
                                        fontSize = 11.sp,
                                        color = if (menu.price > 0) MaterialTheme.colorScheme.primary else StatusAmber
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val selectedIds = mutableSetOf<Long>()
                        val removedIds = mutableSetOf<Long>()
                        activeMenus.forEach { m ->
                            if (selectedMenuMap[m.id] == true) {
                                selectedIds.add(m.id)
                            } else {
                                removedIds.add(m.id)
                            }
                        }
                        onSave(
                            name.trim(),
                            address.trim(),
                            phone.trim(),
                            notes.trim(),
                            stallPhotoUri,
                            parsedCommission,
                            selectedIds,
                            removedIds
                        )
                    }
                },
                modifier = Modifier.testTag("dialog_stall_confirm_btn")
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

/**
 * Simplified Master Menu Dialog:
 * User only fills 2 base prices:
 *   1. HPP / Modal Produksi
 *   2. Harga Jual Konsumen
 * And selects which partner stalls receive this product (with live auto-computed Hak Anda preview).
 */
@Composable
fun AddEditMenuFullDialog(
    item: MenuItemEntity?,
    stalls: List<StallEntity>,
    allPrices: List<StallMenuPriceEntity>,
    strings: AppStrings,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        hpp: Double,
        unit: String,
        consumerPrice: Double,
        photoUri: String?,
        selectedStallIds: Set<Long>,
        removedStallIds: Set<Long>
    ) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(item?.name ?: "") }
    var unit by remember { mutableStateOf(item?.unit ?: "pcs") }
    var hppDigits by remember {
        mutableStateOf(
            if (item != null && item.hpp > 0) item.hpp.toLong().toString() else ""
        )
    }
    var consumerPriceDigits by remember {
        mutableStateOf(
            if (item != null && item.price > 0) item.price.toLong().toString() else ""
        )
    }
    var menuPhotoUri by remember { mutableStateOf(item?.photoUri) }

    val selectedStallMap = remember { mutableStateMapOf<Long, Boolean>() }

    LaunchedEffect(item, stalls) {
        stalls.forEach { s ->
            val existingEntry = if (item != null) {
                allPrices.find { it.stallId == s.id && it.menuId == item.id }
            } else {
                null
            }
            if (!selectedStallMap.containsKey(s.id)) {
                selectedStallMap[s.id] = if (item != null) existingEntry != null else true
            }
        }
    }

    val pickMenuPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = ImageStorageHelper.saveImageLocally(context, uri, "menu")
            if (savedPath != null) {
                menuPhotoUri = savedPath
            }
        }
    }

    val hppAmount = hppDigits.toDoubleOrNull() ?: 0.0
    val consumerAmount = consumerPriceDigits.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (item == null) strings.tambahMenu else strings.editMenuMakanan,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Photo Section
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(10.dp)
                    ) {
                        val dialogMenuPhotoModel = ImageStorageHelper.resolvePhotoModel(menuPhotoUri)
                        if (dialogMenuPhotoModel != null) {
                            AsyncImage(
                                model = dialogMenuPhotoModel,
                                contentDescription = strings.fotoMenuMakanan,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.fotoMenuMakanan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        pickMenuPhotoLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (menuPhotoUri == null) strings.pilihFoto else strings.gantiFoto, fontSize = 12.sp)
                                }

                                if (menuPhotoUri != null) {
                                    OutlinedButton(
                                        onClick = { menuPhotoUri = null },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text(strings.hapus, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                // Nama Makanan
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.namaMenu) },
                    placeholder = { Text(strings.contohMenuHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_menu_name_input")
                )

                // Satuan
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text(strings.satuan) },
                    placeholder = { Text(strings.contohSatuanHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_menu_unit_input")
                )

                // Base Price 1: HPP / Modal Produksi
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isEnglish) "1. Production Cost (HPP)" else "1. HPP / Modal Produksi",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    CompactRupiahInput(
                        digits = hppDigits,
                        onDigitsChange = { hppDigits = it },
                        placeholder = "Contoh: 5.000",
                        height = 48.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_menu_hpp_input")
                    )
                }

                // Base Price 2: Harga Jual Konsumen
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isEnglish) "2. Consumer Selling Price" else "2. Harga Jual Konsumen",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    CompactRupiahInput(
                        digits = consumerPriceDigits,
                        onDigitsChange = { consumerPriceDigits = it },
                        placeholder = "Contoh: 10.000",
                        height = 48.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_menu_default_price_input")
                    )
                }

                // Partner Stalls Checklist (Auto-calculated commission & Hak Anda preview)
                if (stalls.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isEnglish) "Partner Stalls (Auto Deposit Price)" else "Titipkan ke Lapak (Hak Anda Otomatis)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    stalls.forEach { stall ->
                        val isChecked = selectedStallMap[stall.id] ?: false
                        val existingEntry = item?.let { existingMenu ->
                            allPrices.find { it.stallId == stall.id && it.menuId == existingMenu.id }
                        }
                        val effectiveComm = existingEntry?.customCommission ?: stall.commissionPerItem
                        val autoDeposit = (consumerAmount - effectiveComm).coerceAtLeast(0.0)
                        val autoProfit = autoDeposit - hppAmount

                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isChecked) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedStallMap[stall.id] = !isChecked }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked -> selectedStallMap[stall.id] = checked }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stall.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (consumerAmount > 0) {
                                            "Komisi ${FormatUtils.formatRupiah(effectiveComm)} • Hak Anda ${FormatUtils.formatRupiah(autoDeposit)}" +
                                                if (hppAmount > 0) " (Laba ${FormatUtils.formatRupiah(autoProfit)})" else ""
                                        } else {
                                            "Komisi lapak: ${FormatUtils.formatRupiah(effectiveComm)}/item"
                                        },
                                        fontSize = 11.sp,
                                        color = if (consumerAmount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val selectedIds = mutableSetOf<Long>()
                    val removedIds = mutableSetOf<Long>()
                    stalls.forEach { s ->
                        if (selectedStallMap[s.id] == true) {
                            selectedIds.add(s.id)
                        } else {
                            removedIds.add(s.id)
                        }
                    }
                    if (name.isNotBlank()) {
                        onSave(
                            name.trim(),
                            hppAmount.coerceAtLeast(0.0),
                            unit.trim().ifBlank { "pcs" },
                            consumerAmount.coerceAtLeast(0.0),
                            menuPhotoUri,
                            selectedIds,
                            removedIds
                        )
                    }
                },
                modifier = Modifier.testTag("dialog_menu_save_button")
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
