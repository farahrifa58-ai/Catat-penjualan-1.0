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
import com.example.ui.theme.LocalExtendedColors

@Composable
fun PaymentStatusChip(
    status: PaymentStatus,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val extended = LocalExtendedColors.current
    val (label, accentColor, bgColor) = when (status) {
        PaymentStatus.PAID_IN_FULL -> Triple(strings.statusLunas, extended.incomeContent, extended.incomeContainer)
        PaymentStatus.PARTIALLY_PAID -> Triple(strings.statusDibayarSebagian, extended.warningContent, extended.warningContainer)
        PaymentStatus.UNPAID -> Triple(strings.statusBelumLunas, extended.expenseContent, extended.expenseContainer)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(0.8.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(50))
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
    val extended = LocalExtendedColors.current
    val (label, accentColor, bgColor) = if (isComplete) {
        Triple(strings.statusAlokasiSisaLengkap, extended.incomeContent, extended.incomeContainer)
    } else {
        Triple(strings.statusAlokasiSisaBelumLengkap, extended.warningContent, extended.warningContainer)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(0.8.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(50))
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
