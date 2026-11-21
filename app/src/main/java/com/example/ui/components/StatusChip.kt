package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppStrings
import com.example.model.PaymentStatus
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed

@Composable
fun PaymentStatusChip(
    status: PaymentStatus,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val (label, accentColor) = when (status) {
        PaymentStatus.PAID_IN_FULL -> strings.statusLunas to StatusGreen
        PaymentStatus.PARTIALLY_PAID -> strings.statusDibayarSebagian to StatusAmber
        PaymentStatus.UNPAID -> strings.statusBelumLunas to StatusRed
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(accentColor.copy(alpha = 0.13f))
            .border(1.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = accentColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ConditionStatusChip(
    isComplete: Boolean,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val (label, accentColor) = if (isComplete) {
        strings.statusAlokasiSisaLengkap to StatusGreen
    } else {
        strings.statusAlokasiSisaBelumLengkap to StatusAmber
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(accentColor.copy(alpha = 0.13f))
            .border(1.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
