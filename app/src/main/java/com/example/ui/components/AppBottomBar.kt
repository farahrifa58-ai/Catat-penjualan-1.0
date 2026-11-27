package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppStrings
import com.example.ui.theme.NeuHighlightDark
import com.example.ui.theme.NeuHighlightLight
import com.example.ui.viewmodel.ScreenDestination

data class NavItem(
    val destination: ScreenDestination,
    val title: (AppStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun AppBottomBar(
    currentScreen: ScreenDestination,
    strings: AppStrings,
    onNavigate: (ScreenDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = remember {
        listOf(
            NavItem(
                destination = ScreenDestination.BERANDA,
                title = { it.beranda },
                selectedIcon = ModernIcons.HomeDuotone,
                unselectedIcon = ModernIcons.HomeOutline,
                testTag = "nav_item_beranda"
            ),
            NavItem(
                destination = ScreenDestination.SETORAN,
                title = { it.setoran },
                selectedIcon = ModernIcons.TruckDuotone,
                unselectedIcon = ModernIcons.TruckOutline,
                testTag = "nav_item_setoran"
            ),
            NavItem(
                destination = ScreenDestination.PENJUALAN,
                title = { it.penjualan },
                selectedIcon = ModernIcons.SalesDuotone,
                unselectedIcon = ModernIcons.SalesOutline,
                testTag = "nav_item_penjualan"
            ),
            NavItem(
                destination = ScreenDestination.RIWAYAT,
                title = { it.riwayat },
                selectedIcon = ModernIcons.HistoryDuotone,
                unselectedIcon = ModernIcons.HistoryOutline,
                testTag = "nav_item_riwayat"
            ),
            NavItem(
                destination = ScreenDestination.MENU,
                title = { it.menu },
                selectedIcon = ModernIcons.BookOpenDuotone,
                unselectedIcon = ModernIcons.BookOpenOutline,
                testTag = "nav_item_menu"
            )
        )
    }

    val isDark = MaterialTheme.colorScheme.background.red < 0.2f

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = (if (isDark) NeuHighlightDark else NeuHighlightLight).copy(alpha = 0.7f)
            )
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                items.forEach { item ->
                    val isSelected = currentScreen == item.destination
                    val indicatorColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.12f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(200),
                        label = "NavPillIndicator"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                        },
                        animationSpec = tween(200),
                        label = "NavContentColor"
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true, color = MaterialTheme.colorScheme.primary),
                                onClick = { onNavigate(item.destination) }
                            )
                            .padding(vertical = 3.dp)
                            .testTag(item.testTag)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(52.dp)
                                .height(30.dp)
                                .then(
                                    if (isSelected) {
                                        Modifier.neumorphicSurface(
                                            cornerRadius = 15.dp,
                                            containerColor = indicatorColor,
                                            pressed = true,
                                            elevationScale = 0.5f
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.title(strings),
                                tint = contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.title(strings),
                            fontSize = 10.sp,
                            letterSpacing = (-0.1).sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
