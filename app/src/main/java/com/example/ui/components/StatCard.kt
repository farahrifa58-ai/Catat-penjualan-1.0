package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainerColor: Color? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    compact: Boolean = false,
    subtitle: String? = null,
    valueColor: Color? = null,
    accentBorderColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val radius = if (compact) 15.dp else 17.dp
    Card(
        shape = RoundedCornerShape(radius),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.neumorphicSurface(
            cornerRadius = radius,
            containerColor = containerColor,
            accentBorderColor = accentBorderColor,
            elevationScale = if (compact) 0.7f else 0.85f
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 10.dp else 13.dp,
                    vertical = if (compact) 10.dp else 12.dp
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                PastelIconContainer(
                    icon = icon,
                    accentColor = iconTint,
                    containerColor = iconContainerColor,
                    size = if (compact) 28.dp else 32.dp,
                    iconSize = if (compact) 15.dp else 16.dp,
                    cornerRadius = if (compact) 8.dp else 10.dp
                )
                Spacer(modifier = Modifier.width(if (compact) 7.dp else 8.dp))
                Text(
                    text = title,
                    fontSize = if (compact) 11.sp else 11.5.sp,
                    lineHeight = if (compact) 13.5.sp else 14.5.sp,
                    letterSpacing = (-0.1).sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(if (compact) 6.dp else 8.dp))
            Text(
                text = value,
                fontSize = if (compact) 14.sp else 15.5.sp,
                letterSpacing = (-0.25).sp,
                fontWeight = FontWeight.Bold,
                color = valueColor ?: MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 10.5.sp,
                    lineHeight = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}
