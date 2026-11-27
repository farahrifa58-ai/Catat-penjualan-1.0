package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.entity.MenuItemEntity
import com.example.data.local.entity.StallEntity
import com.example.data.local.entity.StallMenuPriceEntity
import com.example.model.AppLanguage
import com.example.model.LucideUtensilsCrossedIcon
import com.example.model.TranslationHelper
import com.example.ui.components.ActiveCornerCheckBadge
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
import com.example.ui.viewmodel.MainViewModel
import com.example.util.FormatUtils
import com.example.util.ImageStorageHelper
import java.io.File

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
    var stallToDelete by remember { mutableStateOf<StallEntity?>(null) }

    // Dialog states for Info (tanda i)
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
            // === FLUSH TWO-BUTTON SWITCH BAR: [DAFTAR MENU] | [DAFTAR LAPAK] ===
            Surface(
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Tab 1: Daftar Menu
                    val isMenuSelected = selectedFeatureTab == 0
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            onClick = { selectedFeatureTab = 0 },
                            shape = RoundedCornerShape(13.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .neumorphicSurface(
                                    cornerRadius = 13.dp,
                                    containerColor = if (isMenuSelected) mintSelectedBg else MaterialTheme.colorScheme.surface,
                                    pressed = isMenuSelected,
                                    accentBorderColor = if (isMenuSelected) MaterialTheme.colorScheme.primary else null,
                                    elevationScale = 0.7f
                                )
                                .testTag("btn_tab_daftar_menu")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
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
                        Surface(
                            onClick = { selectedFeatureTab = 1 },
                            shape = RoundedCornerShape(13.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .neumorphicSurface(
                                    cornerRadius = 13.dp,
                                    containerColor = if (isStallSelected) mintSelectedBg else MaterialTheme.colorScheme.surface,
                                    pressed = isStallSelected,
                                    accentBorderColor = if (isStallSelected) MaterialTheme.colorScheme.primary else null,
                                    elevationScale = 0.7f
                                )
                                .testTag("btn_tab_daftar_lapak")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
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
                // SUB-FEATURE 1: COMPACT DAFTAR MENU MAKANAN
                // ==========================================
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 76.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    // Header Title with Clickable Info Button (tanda i)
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
                                    .size(34.dp)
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
                                    modifier = Modifier.fillMaxWidth().padding(28.dp)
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
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        // Compact Soft Neumorphism Menu Cards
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
                                Column(modifier = Modifier.padding(10.dp)) {
                                    // Row 1: Compact Thumbnail, Name & Actions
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
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(11.dp))
                                            )
                                        } else {
                                            PastelIconContainer(
                                                icon = LucideUtensilsCrossedIcon,
                                                accentColor = if (item.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                size = 40.dp,
                                                iconSize = 19.dp,
                                                cornerRadius = 11.dp
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = if (item.isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                            )
                                            Text(
                                                text = if (item.isActive) strings.menuAktif else strings.nonaktif,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (item.isActive) StatusGreen else MaterialTheme.colorScheme.outline
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Switch(
                                                checked = item.isActive,
                                                onCheckedChange = { viewModel.toggleMenuItemActive(item) },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                                                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                                ),
                                                modifier = Modifier.scale(0.82f)
                                            )

                                            SoftEditButton(
                                                size = 32.dp,
                                                onClick = {
                                                    editingMenuItem = item
                                                    showAddEditMenuDialog = true
                                                },
                                                contentDescription = strings.editMenu
                                            )

                                            SoftDeleteButton(
                                                size = 32.dp,
                                                onClick = { menuItemToDelete = item },
                                                contentDescription = strings.hapusMenu
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(7.dp))

                                    // Row 2: Dense 3-Pill Stats
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(0.9f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Column {
                                                Text(text = strings.satuan, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(text = item.unit, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1.3f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (item.hpp > 0) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                    else StatusAmber.copy(alpha = 0.12f)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Column {
                                                Text(text = strings.hppModal, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(
                                                    text = if (item.hpp > 0) FormatUtils.formatRupiah(item.hpp) else strings.belumDiisi,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = if (item.hpp > 0) MaterialTheme.colorScheme.onSurface else StatusAmber,
                                                    maxLines = 1
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1.4f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (item.price > 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                                    else StatusAmber.copy(alpha = 0.12f)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Column {
                                                Text(
                                                    text = strings.hargaStandar,
                                                    fontSize = 9.5.sp,
                                                    color = if (item.price > 0) MaterialTheme.colorScheme.primary else StatusAmber,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = if (item.price > 0) FormatUtils.formatRupiah(item.price) else strings.belumDiisi,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = if (item.price > 0) MaterialTheme.colorScheme.primary else StatusAmber,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    // Row 3: Compact Prices per Stall Strip
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                    ) {
                                        if (menuStallPrices.isEmpty()) {
                                            Text(
                                                text = if (item.price > 0) {
                                                    strings.hargaStandarBerlakuTemplate.format(FormatUtils.formatRupiah(item.price))
                                                } else {
                                                    strings.belumAdaProdukDiLapak
                                                },
                                                fontSize = 10.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else {
                                            val priceBadges = menuStallPrices.mapNotNull { sp ->
                                                val sName = stalls.find { it.id == sp.stallId }?.name ?: return@mapNotNull null
                                                if (sp.price > 0) {
                                                    "$sName: ${FormatUtils.formatRupiah(sp.price)}"
                                                } else {
                                                    strings.hargaDiLapakKosongHint.format(sName)
                                                }
                                            }.joinToString(" • ")
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = strings.hargaKhususDiLapakLabel,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = priceBadges,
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
                // ==========================================
                // SUB-FEATURE 2: COMPACT DAFTAR LAPAK & HARGA
                // ==========================================
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 76.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header Title with Clickable Info Button (tanda i)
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
                                    text = strings.daftarLapakDanHarga,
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
                                    .size(34.dp)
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
                                    modifier = Modifier.fillMaxWidth().padding(28.dp)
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
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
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
                                onSavePrice = { menuId, newPrice ->
                                    viewModel.setStallPrice(stall.id, menuId, newPrice)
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

    // Dialog: Add / Edit Menu Makanan
    if (showAddEditMenuDialog) {
        AddEditMenuFullDialog(
            item = editingMenuItem,
            stalls = stalls,
            allPrices = allPrices,
            strings = strings,
            onDismiss = { showAddEditMenuDialog = false },
            onUpdateStallNameAndPhoto = { stallId, newName, newPhotoUri ->
                viewModel.updateStallNameAndPhoto(stallId, newName, newPhotoUri)
            },
            onAddNewStall = { name, address, notes, photoUri, onCreated ->
                viewModel.addStall(name, address, notes, photoUri, onCreated = onCreated)
            },
            onSave = { name, hpp, unit, defaultPrice, photoUri, stallPrices, removedStallIds ->
                if (editingMenuItem != null) {
                    viewModel.updateMenuItemFull(
                        item = editingMenuItem!!.copy(
                            name = name,
                            hpp = hpp,
                            price = defaultPrice,
                            unit = unit,
                            photoUri = photoUri
                        ),
                        stallPrices = stallPrices,
                        removedStallIds = removedStallIds
                    )
                } else {
                    viewModel.addMenuItemFull(
                        name = name,
                        hpp = hpp,
                        unit = unit,
                        defaultPrice = defaultPrice,
                        photoUri = photoUri,
                        stallPrices = stallPrices,
                        removedStallIds = removedStallIds
                    )
                }
                showAddEditMenuDialog = false
            }
        )
    }

    // Dialog: Trial Limit Reached (Max 2 lapak / 2 produk)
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

    // Dialog: Add / Edit Lapak
    if (showAddEditStallDialog) {
        AddEditStallFullDialog(
            stall = editingStall,
            activeMenus = activeMenus,
            allPrices = allPrices,
            strings = strings,
            onDismiss = { showAddEditStallDialog = false },
            onSave = { name, address, notes, photoUri, selectedPrices, removedMenuIds ->
                if (editingStall != null) {
                    viewModel.updateStallWithProducts(
                        stall = editingStall!!.copy(
                            name = name,
                            address = address,
                            notes = notes,
                            photoUri = photoUri
                        ),
                        selectedMenuPrices = selectedPrices,
                        removedMenuIds = removedMenuIds
                    )
                } else {
                    viewModel.addStall(
                        name = name,
                        address = address,
                        notes = notes,
                        photoUri = photoUri,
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
                    text = strings.informasiMenuDesc,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(onClick = { showMenuInfoDialog = false }) {
                    Text(strings.tutup)
                }
            }
        )
    }

    // Dialog: Info Harga Lapak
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
                    text = strings.informasiHargaLapak,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = strings.informasiHargaLapakDesc,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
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
 * Card component for displaying a Lapak with its full product price list.
 * Allows sellers to view and directly customize the selling price of each product for this stall.
 */
@Composable
fun StallWithMenuPricesCard(
    stall: StallEntity,
    activeMenus: List<MenuItemEntity>,
    allPrices: List<StallMenuPriceEntity>,
    strings: com.example.model.AppStrings,
    onEditStall: () -> Unit,
    onDeleteStall: () -> Unit,
    onToggleActive: () -> Unit,
    onSavePrice: (menuId: Long, newPrice: Double) -> Unit,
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
    var addProductDropdownExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .neumorphicSurface(cornerRadius = 16.dp, elevationScale = 0.85f)
            .testTag("stall_full_card_${stall.id}")
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            // Stall Header: Section 1 (Avatar, Name, Address, Status Badge)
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
                            .size(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(11.dp))
                    )
                } else {
                    PastelIconContainer(
                        icon = ModernIcons.Store,
                        accentColor = if (stall.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        size = 42.dp,
                        iconSize = 20.dp,
                        cornerRadius = 11.dp
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stall.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (stall.isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                    )
                    if (stall.address.isNotBlank()) {
                        Text(
                            text = "📍 ${stall.address}",
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = strings.produkUnitTemplate.format(assignedMenus.size),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (stall.notes.isNotBlank()) {
                        Text(
                            text = "📝 ${stall.notes}",
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Status chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (stall.isActive) StatusGreen.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (stall.isActive) strings.aktif else strings.nonaktif,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (stall.isActive) StatusGreen else MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            // Stall Header: Section 2 (Compact Action Bar with Switch, Edit, Delete)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(horizontal = 9.dp, vertical = 2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = strings.statusLapakLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SoftEditButton(
                        size = 32.dp,
                        onClick = onEditStall,
                        contentDescription = strings.editLapak,
                        label = strings.editLapak
                    )

                    SoftDeleteButton(
                        size = 32.dp,
                        onClick = onDeleteStall,
                        contentDescription = strings.hapusLapak
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Sub-Section: Produk yang Disetor & Harga Produk di Lapak Ini
            val formattedStallLabel = if (strings.hargaProdukDiLapakTemplate.startsWith("Harga") &&
                !stall.name.startsWith("Lapak", ignoreCase = true)
            ) {
                "Lapak ${stall.name}"
            } else {
                stall.name
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f))
                    .padding(9.dp)
            ) {
                Text(
                    text = strings.hargaProdukDiLapakTemplate.format(formattedStallLabel),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.hargaOtomatisSaatSetoran,
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        val savedPriceEntity = stallPrices.find { it.menuId == menu.id }
                        val currentPrice = savedPriceEntity?.price ?: menu.price

                        ProductPriceRowInStall(
                            menu = menu,
                            savedPrice = currentPrice,
                            strings = strings,
                            onSave = { newPrice ->
                                onSavePrice(menu.id, newPrice)
                            },
                            onRemove = {
                                onRemoveProduct(menu.id)
                            }
                        )
                    }
                }

                if (unassignedMenus.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box {
                        OutlinedButton(
                            onClick = { addProductDropdownExpanded = true },
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.Plus,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = strings.tambahProdukKeLapak,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        DropdownMenu(
                            expanded = addProductDropdownExpanded,
                            onDismissRequest = { addProductDropdownExpanded = false }
                        ) {
                            unassignedMenus.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(m.name, fontSize = 13.sp) },
                                    onClick = {
                                        onSavePrice(m.id, m.price.coerceAtLeast(0.0))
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
 * Compact Soft Neumorphic product price row inside a Stall card.
 */
@Composable
fun ProductPriceRowInStall(
    menu: MenuItemEntity,
    savedPrice: Double,
    strings: com.example.model.AppStrings,
    onSave: (Double) -> Unit,
    onRemove: () -> Unit
) {
    var priceDigits by remember(savedPrice) {
        mutableStateOf(if (savedPrice > 0) savedPrice.toLong().toString() else "")
    }
    var isDirty by remember(savedPrice) { mutableStateOf(false) }

    val currentAmount = priceDigits.toDoubleOrNull() ?: 0.0
    val hasValidPrices = menu.hpp > 0 && currentAmount > 0
    val margin = (currentAmount - menu.hpp).coerceAtLeast(0.0)

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .neumorphicSurface(cornerRadius = 12.dp, elevationScale = 0.6f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(9.dp)
        ) {
            // Baris 1: Nama Menu (Kiri), Badge Laba & Tombol Hapus dari Lapak (Kanan)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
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

                Spacer(modifier = Modifier.width(6.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                !hasValidPrices -> StatusAmber.copy(alpha = 0.14f)
                                margin > 0 -> StatusGreen.copy(alpha = 0.12f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (!hasValidPrices) {
                            strings.isiHppDanHarga
                        } else {
                            "${strings.labaPrefix} +${FormatUtils.formatRupiah(margin)}"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            !hasValidPrices -> StatusAmber
                            margin > 0 -> StatusGreen
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                SoftDeleteButton(
                    size = 26.dp,
                    onClick = onRemove,
                    contentDescription = strings.hapusDariLapak
                )
            }

            // Baris 2: Informasi Modal (HPP) dan Satuan
            Text(
                text = if (menu.hpp > 0) {
                    "${strings.modalHppPrefix} ${FormatUtils.formatRupiah(menu.hpp)} / ${menu.unit}"
                } else {
                    "${strings.modalHppPrefix} ${strings.belumDiisi} (${menu.unit})"
                },
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Baris 3: Label, Kolom Input Harga, dan Tombol Simpan
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.hargaPrefix,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.width(6.dp))

                OutlinedTextField(
                    value = if (priceDigits.isEmpty()) "" else FormatUtils.formatNumber(currentAmount),
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }.take(9)
                        priceDigits = digits
                        isDirty = true
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    prefix = {
                        Text(
                            text = "Rp ",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    placeholder = { Text("0", fontSize = 11.5.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("input_stall_price_${menu.id}")
                )

                Spacer(modifier = Modifier.width(6.dp))

                Button(
                    onClick = {
                        val p = priceDigits.toDoubleOrNull() ?: 0.0
                        onSave(p.coerceAtLeast(0.0))
                        isDirty = false
                    },
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDirty || currentAmount <= 0) MaterialTheme.colorScheme.primary else StatusGreen,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("btn_save_price_${menu.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = strings.simpan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (isDirty || currentAmount <= 0) strings.simpan else "OK",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Dialog for Adding / Editing a Stall along with initial prices for all active menus.
 */
@Composable
fun AddEditStallFullDialog(
    stall: StallEntity?,
    activeMenus: List<MenuItemEntity>,
    allPrices: List<StallMenuPriceEntity>,
    strings: com.example.model.AppStrings,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        address: String,
        notes: String,
        photoUri: String?,
        selectedPrices: Map<Long, Double>,
        removedMenuIds: Set<Long>
    ) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(stall?.name ?: "") }
    var address by remember { mutableStateOf(stall?.address ?: "") }
    var notes by remember { mutableStateOf(stall?.notes ?: "") }
    var stallPhotoUri by remember { mutableStateOf(stall?.photoUri) }

    val selectedMenuMap = remember { mutableStateMapOf<Long, Boolean>() }
    val priceMap = remember { mutableStateMapOf<Long, String>() }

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
            if (!priceMap.containsKey(m.id)) {
                val p = existingPriceEntry?.price ?: m.price
                priceMap[m.id] = if (p > 0) p.toLong().toString() else ""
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
                    modifier = Modifier.fillMaxWidth().testTag("dialog_stall_name_field")
                )

                // Alamat Lapak
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.alamatLapak) },
                    placeholder = { Text(strings.lokasiJalanLapakHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_stall_address_field")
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

                // Checklist produk yang disetor + harga di lapak ini
                if (activeMenus.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.pilihProdukDisetor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    activeMenus.forEach { menu ->
                        val isChecked = selectedMenuMap[menu.id] ?: false
                        val currentDigits = priceMap[menu.id] ?: ""
                        val currentAmt = currentDigits.toDoubleOrNull() ?: 0.0
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isChecked) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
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
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (menu.price > 0) {
                                            "${strings.standarPrefix} ${FormatUtils.formatRupiah(menu.price)}"
                                        } else {
                                            "${strings.standarPrefix} ${strings.belumDiisi}"
                                        },
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isChecked) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    OutlinedTextField(
                                        value = if (currentDigits.isEmpty()) "" else FormatUtils.formatNumber(currentAmt),
                                        onValueChange = { str ->
                                            val digits = str.filter { it.isDigit() }.take(9)
                                            priceMap[menu.id] = digits
                                        },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        ),
                                        prefix = {
                                            Text(
                                                text = "Rp ",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        placeholder = { Text("0", fontSize = 11.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.width(120.dp)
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
                        val selectedPrices = mutableMapOf<Long, Double>()
                        val removedIds = mutableSetOf<Long>()
                        activeMenus.forEach { m ->
                            if (selectedMenuMap[m.id] == true) {
                                val parsed = priceMap[m.id]?.toDoubleOrNull() ?: 0.0
                                selectedPrices[m.id] = parsed.coerceAtLeast(0.0)
                            } else {
                                removedIds.add(m.id)
                            }
                        }
                        onSave(name.trim(), address.trim(), notes.trim(), stallPhotoUri, selectedPrices, removedIds)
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
 * Full Add/Edit Menu Dialog with direct Lapak prices configuration.
 */
@Composable
fun AddEditMenuFullDialog(
    item: MenuItemEntity?,
    stalls: List<StallEntity>,
    allPrices: List<StallMenuPriceEntity>,
    strings: com.example.model.AppStrings,
    onDismiss: () -> Unit,
    onUpdateStallNameAndPhoto: (stallId: Long, newName: String, newPhotoUri: String?) -> Unit,
    onAddNewStall: (name: String, address: String, notes: String, photoUri: String?, onCreated: (Long) -> Unit) -> Unit,
    onSave: (
        name: String,
        hpp: Double,
        unit: String,
        defaultPrice: Double,
        photoUri: String?,
        stallPrices: Map<Long, Double>,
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
    var defaultPriceDigits by remember {
        mutableStateOf(
            if (item != null && item.price > 0) item.price.toLong().toString() else ""
        )
    }
    var menuPhotoUri by remember { mutableStateOf(item?.photoUri) }

    val selectedStallMap = remember { mutableStateMapOf<Long, Boolean>() }
    val stallPriceMap = remember { mutableStateMapOf<Long, String>() }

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
            if (!stallPriceMap.containsKey(s.id)) {
                val p = existingEntry?.price ?: (item?.price ?: 0.0)
                stallPriceMap[s.id] = if (p > 0) p.toLong().toString() else ""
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
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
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
                    modifier = Modifier.fillMaxWidth().testTag("dialog_menu_name_input")
                )

                // Satuan
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text(strings.satuan) },
                    placeholder = { Text(strings.contohSatuanHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_menu_unit_input")
                )

                // HPP Modal
                val hppAmount = hppDigits.toDoubleOrNull() ?: 0.0
                OutlinedTextField(
                    value = if (hppDigits.isEmpty()) "" else FormatUtils.formatNumber(hppAmount),
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }
                        hppDigits = digits
                    },
                    label = { Text(strings.hppModalPerPorsi) },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                    placeholder = { Text(strings.contohHppHint) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_menu_hpp_input")
                )

                // Harga Standar
                val defAmount = defaultPriceDigits.toDoubleOrNull() ?: 0.0
                OutlinedTextField(
                    value = if (defaultPriceDigits.isEmpty()) "" else FormatUtils.formatNumber(defAmount),
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }
                        defaultPriceDigits = digits
                    },
                    label = { Text(strings.hargaJualStandar) },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                    placeholder = { Text(strings.contohHargaStandarHint) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_menu_default_price_input")
                )

                // Lapak & Harga Khusus
                if (stalls.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.hargaJualMasingLapak,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    stalls.forEach { stall ->
                        val isChecked = selectedStallMap[stall.id] ?: false
                        val priceRaw = stallPriceMap[stall.id] ?: ""
                        val priceAmount = priceRaw.toDoubleOrNull() ?: 0.0
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isChecked) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedStallMap[stall.id] = !isChecked }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked -> selectedStallMap[stall.id] = checked }
                                )
                                Text(
                                    text = stall.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isChecked) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    OutlinedTextField(
                                        value = if (priceRaw.isEmpty()) "" else FormatUtils.formatNumber(priceAmount),
                                        onValueChange = { str ->
                                            val digits = str.filter { it.isDigit() }.take(9)
                                            stallPriceMap[stall.id] = digits
                                        },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        ),
                                        prefix = {
                                            Text(
                                                text = "Rp ",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        placeholder = { Text("0", fontSize = 11.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.width(120.dp)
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
                    val hpp = hppDigits.toDoubleOrNull() ?: 0.0
                    val defP = defaultPriceDigits.toDoubleOrNull() ?: 0.0
                    val convertedStallPrices = mutableMapOf<Long, Double>()
                    val removedStalls = mutableSetOf<Long>()
                    stalls.forEach { s ->
                        if (selectedStallMap[s.id] == true) {
                            val p = stallPriceMap[s.id]?.toDoubleOrNull() ?: defP
                            convertedStallPrices[s.id] = p.coerceAtLeast(0.0)
                        } else {
                            removedStalls.add(s.id)
                        }
                    }
                    if (name.isNotBlank()) {
                        onSave(name.trim(), hpp, unit.trim(), defP, menuPhotoUri, convertedStallPrices, removedStalls)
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
