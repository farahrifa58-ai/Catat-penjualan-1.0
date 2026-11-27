package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.FormatUtils
import com.example.ui.theme.EmeraldDarkGradientEnd
import com.example.ui.theme.EmeraldDarkGradientStart
import com.example.ui.theme.EmeraldGradientEnd
import com.example.ui.theme.EmeraldGradientStart
import com.example.ui.theme.NeuHighlightDark
import com.example.ui.theme.NeuHighlightLight
import com.example.ui.theme.NeuShadowDark
import com.example.ui.theme.NeuShadowLight
import com.example.ui.theme.SoftDeleteBgDark
import com.example.ui.theme.SoftDeleteBgLight
import com.example.ui.theme.SoftDeleteIcon
import com.example.ui.theme.SoftEditBgDark
import com.example.ui.theme.SoftEditBgLight
import com.example.ui.theme.SoftEditIcon

/**
 * Soft Neumorphism surface modifier with subtle top-left highlight, soft bottom-right shadow,
 * and smooth bevel border tuned automatically for Light Mode (#EEF2F0 / #F4F7F5) and
 * Dark Mode (#141A18 / #1C2421).
 */
fun Modifier.neumorphicSurface(
    cornerRadius: Dp = 16.dp,
    containerColor: Color? = null,
    pressed: Boolean = false,
    accentBorderColor: Color? = null,
    elevationScale: Float = 1f
): Modifier = composed {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val fill = containerColor ?: MaterialTheme.colorScheme.surface
    val topHighlight = if (isDark) NeuHighlightDark else NeuHighlightLight
    val bottomShadow = if (isDark) NeuShadowDark else NeuShadowLight

    this.drawBehind {
        val radiusPx = cornerRadius.toPx()
        val cr = CornerRadius(radiusPx, radiusPx)

        if (!pressed) {
            val offsetPrimary = (3.dp.toPx()) * elevationScale
            val offsetSoft = (1.5.dp.toPx()) * elevationScale

            // Outer soft dark shadow (bottom-right)
            drawRoundRect(
                color = bottomShadow.copy(alpha = if (isDark) 0.55f else 0.72f),
                topLeft = Offset(offsetPrimary, offsetPrimary),
                size = Size(size.width, size.height),
                cornerRadius = cr
            )
            // Outer soft light highlight (top-left)
            drawRoundRect(
                color = topHighlight.copy(alpha = if (isDark) 0.42f else 0.85f),
                topLeft = Offset(-offsetSoft, -offsetSoft),
                size = Size(size.width, size.height),
                cornerRadius = cr
            )
        }

        // Surface body
        drawRoundRect(
            color = fill,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = cr
        )

        // Subtle inner-bevel highlight border (or accented border when selected)
        if (accentBorderColor != null) {
            drawRoundRect(
                color = accentBorderColor,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = cr,
                style = Stroke(width = 1.5.dp.toPx())
            )
        } else {
            val strokeColor1 = if (pressed) bottomShadow.copy(alpha = 0.5f) else topHighlight.copy(alpha = if (isDark) 0.55f else 0.9f)
            val strokeColor2 = if (pressed) topHighlight.copy(alpha = 0.3f) else bottomShadow.copy(alpha = if (isDark) 0.65f else 0.45f)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(strokeColor1, strokeColor2),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                ),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = cr,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

/**
 * Reusable Soft Neumorphic Card container with zero native Material shadow clipping.
 */
@Composable
fun NeumorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    accentBorderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    if (onClick != null) {
        Card(
            onClick = onClick,
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
            modifier = modifier.neumorphicSurface(
                cornerRadius = cornerRadius,
                containerColor = containerColor,
                accentBorderColor = accentBorderColor
            ),
            content = content
        )
    } else {
        Card(
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = modifier.neumorphicSurface(
                cornerRadius = cornerRadius,
                containerColor = containerColor,
                accentBorderColor = accentBorderColor
            ),
            content = content
        )
    }
}

/**
 * Primary CTA button with subtle emerald gradient, soft neumorphic shadow,
 * 16.dp radius, and tactile scale-95 press animation.
 */
@Composable
fun ModernPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    gradientColors: List<Color>? = null,
    shadowColor: Color? = null,
    contentColor: Color = Color.White
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val defaultGradient = if (isDark) {
        listOf(EmeraldDarkGradientStart, EmeraldDarkGradientEnd)
    } else {
        listOf(EmeraldGradientStart, EmeraldGradientEnd)
    }
    val resolvedColors = gradientColors ?: defaultGradient
    val resolvedShadow = shadowColor ?: resolvedColors.first()

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "PrimaryButtonScale"
    )

    val shape = RoundedCornerShape(16.dp)
    val effectiveColors = if (enabled) {
        resolvedColors
    } else {
        listOf(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.surfaceVariant
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .height(height)
            .shadow(
                elevation = if (enabled && !isPressed) 6.dp else 1.dp,
                shape = shape,
                ambientColor = resolvedShadow.copy(alpha = 0.40f),
                spotColor = resolvedShadow.copy(alpha = 0.48f)
            )
            .clip(shape)
            .background(Brush.horizontalGradient(effectiveColors))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (enabled) 0.18f else 0.06f),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.25f)),
                onClick = onClick
            )
            .padding(horizontal = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact rounded-square floating add button (48.dp × 48.dp) with emerald gradient,
 * soft neumorphic shadow, and tactile press animation.
 */
@Composable
fun ModernPrimaryFab(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val gradColors = if (isDark) {
        listOf(EmeraldDarkGradientStart, EmeraldDarkGradientEnd)
    } else {
        listOf(EmeraldGradientStart, EmeraldGradientEnd)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "PrimaryFabScale"
    )
    val shape = RoundedCornerShape(15.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .size(48.dp)
            .shadow(
                elevation = if (isPressed) 2.dp else 7.dp,
                shape = shape,
                ambientColor = gradColors.first().copy(alpha = 0.45f),
                spotColor = gradColors.first().copy(alpha = 0.55f)
            )
            .clip(shape)
            .background(Brush.linearGradient(gradColors))
            .border(1.dp, Color.White.copy(alpha = 0.2f), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.28f)),
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Compact inline rounded-square "+" button for tight rows (e.g., empty stall card).
 */
@Composable
fun ModernSmallAddSquareButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val gradColors = if (isDark) {
        listOf(EmeraldDarkGradientStart, EmeraldDarkGradientEnd)
    } else {
        listOf(EmeraldGradientStart, EmeraldGradientEnd)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "SmallAddSquareScale"
    )
    val shape = RoundedCornerShape(11.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(gradColors))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.28f)),
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = ModernIcons.Plus,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(19.dp)
        )
    }
}

/**
 * Soft Neumorphic icon badge with subtle pastel tint and top-left light rim.
 */
@Composable
fun PastelIconContainer(
    icon: ImageVector,
    accentColor: Color,
    contentDescription: String? = null,
    size: Dp = 38.dp,
    iconSize: Dp = 18.dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (isDark) 0.22f else 0.16f),
                        accentColor.copy(alpha = if (isDark) 0.10f else 0.07f)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = if (isDark) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.75f),
                shape = shape
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Corner checkmark badge placed at top-right of selected stall cards / tabs.
 */
@Composable
fun ActiveCornerCheckBadge(
    modifier: Modifier = Modifier,
    badgeColor: Color = MaterialTheme.colorScheme.primary
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(19.dp)
            .clip(CircleShape)
            .background(badgeColor)
            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
    ) {
        Icon(
            imageVector = ModernIcons.Check,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(11.dp)
        )
    }
}

/**
 * Soft Neumorphic rounded-full capsule Filter Chip.
 */
@Composable
fun ModernFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    activeContainerColor: Color = MaterialTheme.colorScheme.primary,
    activeContentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) activeContainerColor else MaterialTheme.colorScheme.surface,
        animationSpec = tween(180),
        label = "FilterPillBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) activeContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "FilterPillContent"
    )

    val pillShape = RoundedCornerShape(50)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(38.dp)
            .neumorphicSurface(
                cornerRadius = 19.dp,
                containerColor = bgColor,
                pressed = selected,
                accentBorderColor = if (selected) activeContainerColor else null,
                elevationScale = 0.55f
            )
            .clip(pillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tactile thumb-friendly Counter (- 0 +) with soft neumorphic buttons.
 */
@Composable
fun ModernQuantityStepper(
    value: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    onValueClick: (() -> Unit)? = null,
    canDecrease: Boolean = value > 0,
    canIncrease: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    compact: Boolean = false
) {
    val buttonSize = if (compact) 34.dp else 38.dp
    val iconSize = if (compact) 15.dp else 17.dp
    val corner = if (compact) 10.dp else 11.dp
    val numSize = if (compact) 14.sp else 16.sp
    val btnShape = RoundedCornerShape(corner)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(buttonSize)
                .neumorphicSurface(
                    cornerRadius = corner,
                    containerColor = if (canDecrease) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    pressed = !canDecrease,
                    elevationScale = 0.55f
                )
                .clip(btnShape)
                .clickable(enabled = canDecrease, onClick = onDecrease)
        ) {
            Icon(
                imageVector = ModernIcons.Minus,
                contentDescription = "-",
                tint = if (canDecrease) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                },
                modifier = Modifier.size(iconSize)
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .widthIn(min = if (compact) 30.dp else 36.dp)
                .height(buttonSize)
                .clip(RoundedCornerShape(9.dp))
                .then(
                    if (onValueClick != null) {
                        Modifier
                            .background(accentColor.copy(alpha = 0.10f))
                            .border(1.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(9.dp))
                            .clickable(onClick = onValueClick)
                            .padding(horizontal = 8.dp)
                    } else {
                        Modifier.padding(horizontal = 4.dp)
                    }
                )
        ) {
            Text(
                text = "$value",
                fontWeight = FontWeight.Bold,
                fontSize = numSize,
                color = if (value > 0) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(buttonSize)
                .clip(btnShape)
                .background(if (canIncrease) accentColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                .clickable(enabled = canIncrease, onClick = onIncrease)
        ) {
            Icon(
                imageVector = ModernIcons.Plus,
                contentDescription = "+",
                tint = if (canIncrease) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Semantic pill button for Remaining Food Condition quick-presets.
 */
@Composable
fun SemanticConditionPill(
    label: String,
    selected: Boolean,
    semanticColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) semanticColor else semanticColor.copy(alpha = 0.08f),
        animationSpec = tween(180),
        label = "CondPillBg"
    )
    val txtColor by animateColorAsState(
        targetValue = if (selected) Color.White else semanticColor,
        animationSpec = tween(180),
        label = "CondPillTxt"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) semanticColor else semanticColor.copy(alpha = 0.35f)
        ),
        modifier = modifier.height(31.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = ModernIcons.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = txtColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Soft-neumorphic square action buttons for Edit and Delete.
 * Uses Box + clickable to avoid Material 3 Surface minimumInteractiveComponentSize visual overlap.
 */
@Composable
fun SoftEditButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    size: Dp = 36.dp
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val bgColor = if (isDark) SoftEditBgDark else SoftEditBgLight
    val shape = RoundedCornerShape(10.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = (if (label == null) modifier.size(size) else modifier.height(size))
            .neumorphicSurface(
                cornerRadius = 10.dp,
                containerColor = bgColor,
                accentBorderColor = SoftEditIcon.copy(alpha = 0.26f),
                elevationScale = 0.45f
            )
            .clip(shape)
            .clickable(onClick = onClick)
            .padding(horizontal = if (label == null) 0.dp else 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = ModernIcons.Pencil,
                contentDescription = contentDescription,
                tint = SoftEditIcon,
                modifier = Modifier.size(16.dp)
            )
            if (label != null) {
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SoftEditIcon,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun SoftDeleteButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val bgColor = if (isDark) SoftDeleteBgDark else SoftDeleteBgLight
    val shape = RoundedCornerShape(10.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .neumorphicSurface(
                cornerRadius = 10.dp,
                containerColor = bgColor,
                accentBorderColor = SoftDeleteIcon.copy(alpha = 0.26f),
                elevationScale = 0.45f
            )
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = ModernIcons.Trash2,
            contentDescription = contentDescription,
            tint = SoftDeleteIcon,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * Clean, non-clipping 48.dp Rupiah numeric input field.
 * Uses BasicTextField inside a bordered container so numbers never clip vertically.
 */
@Composable
fun CompactRupiahInput(
    digits: String,
    onDigitsChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "0",
    height: Dp = 46.dp,
    enabled: Boolean = true
) {
    val numericValue = digits.toDoubleOrNull() ?: 0.0
    val displayValue = if (digits.isEmpty()) "" else FormatUtils.formatNumber(numericValue)
    val shape = RoundedCornerShape(10.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(
                if (enabled) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = shape
            )
            .padding(horizontal = 10.dp)
    ) {
        Text(
            text = "Rp",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.weight(1f)
        ) {
            if (displayValue.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    maxLines = 1
                )
            }
            BasicTextField(
                value = displayValue,
                onValueChange = { input ->
                    val clean = input.filter { it.isDigit() }.take(9)
                    onDigitsChange(clean)
                },
                enabled = enabled,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                textStyle = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
