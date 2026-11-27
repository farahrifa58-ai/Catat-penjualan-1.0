package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppStrings
import com.example.model.BusinessProfile
import com.example.ui.theme.EmeraldDarkGradientEnd
import com.example.ui.theme.EmeraldDarkGradientStart
import com.example.ui.theme.EmeraldGradientEnd
import com.example.ui.theme.EmeraldGradientStart
import com.example.ui.viewmodel.ScreenDestination

@Composable
fun AppTopBar(
    currentScreen: ScreenDestination,
    businessProfile: BusinessProfile,
    strings: AppStrings,
    onNavigateBack: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSubScreen = currentScreen in listOf(
        ScreenDestination.PENGATURAN,
        ScreenDestination.TENTANG,
        ScreenDestination.TUTORIAL,
        ScreenDestination.DETAIL_TRANSAKSI,
        ScreenDestination.ATUR_HARGA,
        ScreenDestination.LAPAK,
        ScreenDestination.PENGELUARAN
    )

    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val headerBrush = if (isDark) {
        Brush.horizontalGradient(listOf(EmeraldDarkGradientStart.copy(alpha = 0.85f), EmeraldDarkGradientEnd.copy(alpha = 0.72f)))
    } else {
        Brush.horizontalGradient(listOf(EmeraldGradientStart, EmeraldGradientEnd))
    }

    val iconOption = businessProfile.iconOption
    val colorOption = businessProfile.colorOption

    Surface(
        color = Color.Transparent,
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .background(headerBrush)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (isSubScreen) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("topbar_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.kembali,
                        tint = Color.White
                    )
                }
            } else {
                val iconShape = RoundedCornerShape(12.dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(iconShape)
                        .background(colorOption.backgroundColor)
                        .border(1.2.dp, Color.White.copy(alpha = 0.45f), iconShape)
                        .testTag("topbar_business_icon")
                ) {
                    Icon(
                        imageVector = iconOption.icon,
                        contentDescription = businessProfile.displayName,
                        tint = colorOption.contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (currentScreen) {
                        ScreenDestination.SPLASH -> businessProfile.displayName
                        ScreenDestination.BERANDA -> businessProfile.displayName
                        ScreenDestination.PENGATURAN -> strings.judulPengaturan
                        ScreenDestination.PENGELUARAN -> strings.pengeluaranOperasionalDanModal
                        ScreenDestination.TENTANG -> strings.tentangCatatJualan
                        ScreenDestination.TUTORIAL -> strings.tutorialSingkat
                        ScreenDestination.DETAIL_TRANSAKSI -> strings.detailTransaksi
                        ScreenDestination.SETORAN -> strings.catatSetoran
                        ScreenDestination.PENJUALAN -> strings.inputHasilPenjualan
                        ScreenDestination.RIWAYAT -> strings.judulRiwayatDanLaporan
                        ScreenDestination.MENU -> "${strings.menu} & ${strings.lapak}"
                        ScreenDestination.LAPAK -> strings.manajemenLapak
                        ScreenDestination.ATUR_HARGA -> strings.aturHargaPerLapak
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("topbar_title")
                )

                if (currentScreen == ScreenDestination.BERANDA && businessProfile.tagline.isNotBlank()) {
                    Text(
                        text = businessProfile.tagline,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("topbar_business_tagline")
                    )
                }
            }

            if (!isSubScreen) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("topbar_settings_button")
                ) {
                    Icon(
                        imageVector = ModernIcons.SettingsGear,
                        contentDescription = strings.pengaturan,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
