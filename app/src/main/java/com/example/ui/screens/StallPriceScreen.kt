package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.MenuItemEntity
import com.example.data.local.entity.StallEntity
import com.example.model.TranslationHelper
import com.example.ui.components.ModernIcons
import com.example.ui.components.PastelIconContainer
import com.example.ui.theme.StatusGreen
import com.example.ui.viewmodel.MainViewModel
import com.example.util.FormatUtils

@Composable
fun StallPriceScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = TranslationHelper.get(language)
    val activeMenus by viewModel.activeMenuItems.collectAsStateWithLifecycle()
    val stalls by viewModel.activeStalls.collectAsStateWithLifecycle()
    val allPrices by viewModel.allStallPrices.collectAsStateWithLifecycle()

    var selectedMenuIndex by remember { mutableIntStateOf(0) }

    val currentMenu: MenuItemEntity? = activeMenus.getOrNull(selectedMenuIndex)

    Column(modifier = modifier.fillMaxSize()) {
        // Notice Info
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp)
            ) {
                Icon(
                    imageVector = ModernIcons.InfoCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = strings.infoAturHargaNotice,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (activeMenus.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(strings.menuKosong, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return
        }

        // Horizontal Menu Selector Tabs
        ScrollableTabRow(
            selectedTabIndex = selectedMenuIndex.coerceIn(0, (activeMenus.size - 1).coerceAtLeast(0)),
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            activeMenus.forEachIndexed { index, menu ->
                Tab(
                    selected = selectedMenuIndex == index,
                    onClick = { selectedMenuIndex = index },
                    text = {
                        Text(
                            text = menu.name,
                            fontWeight = if (selectedMenuIndex == index) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    modifier = Modifier.testTag("price_tab_menu_${menu.id}")
                )
            }
        }

        currentMenu?.let { menu ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = strings.hargaUntukMenuTemplate.format(menu.name, FormatUtils.formatRupiah(menu.price), menu.unit),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                if (stalls.isEmpty()) {
                    item {
                        Text(strings.lapakKosong, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(stalls, key = { "stall_${it.id}" }) { stall ->
                        val savedPriceEntity = allPrices.find { it.stallId == stall.id && it.menuId == menu.id }
                        val currentPrice = savedPriceEntity?.price ?: menu.price

                        StallPriceRowCard(
                            stall = stall,
                            menu = menu,
                            savedPrice = currentPrice,
                            saveLabel = strings.simpan,
                            onSavePrice = { newPrice ->
                                viewModel.setStallPrice(stall.id, menu.id, newPrice)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StallPriceRowCard(
    stall: StallEntity,
    menu: MenuItemEntity,
    savedPrice: Double,
    saveLabel: String,
    onSavePrice: (Double) -> Unit
) {
    var priceText by remember(savedPrice) {
        mutableStateOf(if (savedPrice > 0) savedPrice.toLong().toString() else "")
    }
    var isDirty by remember(savedPrice) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier.fillMaxWidth().testTag("price_row_stall_${stall.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            PastelIconContainer(
                icon = ModernIcons.Store,
                accentColor = MaterialTheme.colorScheme.primary,
                size = 42.dp,
                iconSize = 20.dp,
                cornerRadius = 12.dp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stall.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (stall.address.isNotBlank()) {
                    Text(
                        text = stall.address,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = priceText,
                onValueChange = {
                    priceText = it.filter { ch -> ch.isDigit() }
                    isDirty = true
                },
                placeholder = { Text("0", fontSize = 12.sp) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                prefix = { Text("Rp ", fontSize = 12.sp) },
                modifier = Modifier
                    .width(130.dp)
                    .testTag("price_input_stall_${stall.id}")
            )

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = {
                    val p = priceText.toDoubleOrNull() ?: 0.0
                    onSavePrice(p.coerceAtLeast(0.0))
                    isDirty = false
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDirty) MaterialTheme.colorScheme.primary else StatusGreen
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("price_save_stall_${stall.id}")
            ) {
                Icon(
                    imageVector = ModernIcons.Check,
                    contentDescription = saveLabel,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
