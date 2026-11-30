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
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredSize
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
import com.example.ui.theme.EmeraldDarkGradientEnd
import com.example.ui.theme.EmeraldDarkGradientStart
import com.example.ui.theme.EmeraldGradientEnd
import com.example.ui.theme.EmeraldGradientStart
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.NeuShadowDark
import com.example.ui.theme.NeuShadowLight
import com.example.util.FormatUtils

/**
 * Soft Elevated Modern Material 3 surface (NOT Neumorphism):
 * - Rounded corners (default 16.dp)
 * - Subtle real shadow elevation (3.dp–4.dp)
 * - Very thin 0.8.dp border (#2E3A36 in Soft Slate Dark, #DDE6E1 in Soft Warm Alabaster)
 */
fun Modifier.neumorphicSurface(
    cornerRadius: Dp = 16.dp,
    containerColor: Color? = null,
    pressed: Boolean = false,
    accentBorderColor: Color? = null,
    elevationScale: Float = 1f
): Modifier = composed {
    val isDark = LocalIsDarkTheme.current
    val extended = LocalExtendedColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val fill = containerColor ?: MaterialTheme.colorScheme.surface
    val borderColor = if (accentBorderColor != null) {
        if (isDark) accentBorderColor.copy(alpha = accentBorderColor.alpha.coerceIn(0.32f, 0.50f))
        else accentBorderColor.copy(alpha = accentBorderColor.alpha.coerceIn(0.28f, 0.45f))
    } else {
        extended.cardBorder
    }
    val borderWidth = if (accentBorderColor != null) 0.9.dp else 0.8.dp
    val shadowColor = if (isDark) NeuShadowDark else NeuShadowLight
    val targetElevation = if (pressed || elevationScale <= 0f) {
        0.dp
    } else {
        (3.5f * elevationScale.coerceIn(0.5f, 1.2f)).dp
    }

    this
        .then(
            if (targetElevation > 0.dp) {
                Modifier.shadow(
                    elevation = targetElevation,
                    shape = shape,
                    ambientColor = shadowColor.copy(alpha = if (isDark) 0.36f else 0.14f),
                    spotColor = shadowColor.copy(alpha = if (isDark) 0.44f else 0.16f)
                )
            } else {
                Modifier
            }
        )
        .clip(shape)
        .background(fill)
        .border(width = borderWidth, color = borderColor, shape = shape)
}

/**
 * Reusable Soft Elevated Card (Modern Material 3) with subtle real elevation shadow
 * and crisp 0.8.dp hairline border.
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
    val isDark = LocalIsDarkTheme.current
    val extended = LocalExtendedColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = if (accentBorderColor != null) {
        if (isDark) accentBorderColor.copy(alpha = accentBorderColor.alpha.coerceIn(0.32f, 0.50f))
        else accentBorderColor.copy(alpha = accentBorderColor.alpha.coerceIn(0.28f, 0.45f))
    } else {
        extended.cardBorder
    }
    val borderStroke = BorderStroke(
        width = if (accentBorderColor != null) 0.9.dp else 0.8.dp,
        color = borderColor
    )
    val shadowColor = if (isDark) NeuShadowDark else NeuShadowLight
    val elevatedModifier = modifier.shadow(
        elevation = 3.5.dp,
        shape = shape,
        ambientColor = shadowColor.copy(alpha = if (isDark) 0.36f else 0.14f),
        spotColor = shadowColor.copy(alpha = if (isDark) 0.44f else 0.16f)
    )

    if (onClick != null) {
        Card(
            onClick = onClick,
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = borderStroke,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
            modifier = elevatedModifier,
            content = content
        )
    } else {
        Card(
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = borderStroke,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = elevatedModifier,
            content = content
        )
    }
}

/**
 * Primary CTA button using Deep Emerald (#15654B + #FFFFFF text) in Light Mode
 * and Vibrant Emerald (#10B981 + #052E16 dark text) in Dark Mode for crisp contrast.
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
    contentColor: Color? = null
) {
    val isDark = LocalIsDarkTheme.current
    val defaultGradient = if (isDark) {
        listOf(EmeraldDarkGradientStart, EmeraldDarkGradientEnd)
    } else {
        listOf(EmeraldGradientStart, EmeraldGradientEnd)
    }
    val resolvedColors = gradientColors ?: defaultGradient
    val resolvedContentColor = contentColor ?: if (gradientColors != null) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    val resolvedShadow = shadowColor ?: resolvedColors.first()

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "PrimaryButtonScale"
    )

    val shape = RoundedCornerShape(14.dp)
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
                elevation = if (enabled && !isPressed) 5.dp else 1.dp,
                shape = shape,
                ambientColor = resolvedShadow.copy(alpha = 0.30f),
                spotColor = resolvedShadow.copy(alpha = 0.38f)
            )
            .clip(shape)
            .background(Brush.horizontalGradient(effectiveColors))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = resolvedContentColor.copy(alpha = 0.22f)),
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
                    tint = if (enabled) resolvedContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) resolvedContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact rounded-square floating add button (48.dp x 48.dp) using primary emerald token.
 */
@Composable
fun ModernPrimaryFab(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val gradColors = if (isDark) {
        listOf(EmeraldDarkGradientStart, EmeraldDarkGradientEnd)
    } else {
        listOf(EmeraldGradientStart, EmeraldGradientEnd)
    }
    val iconTint = MaterialTheme.colorScheme.onPrimary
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
                ambientColor = gradColors.first().copy(alpha = 0.40f),
                spotColor = gradColors.first().copy(alpha = 0.48f)
            )
            .clip(shape)
            .background(Brush.linearGradient(gradColors))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = iconTint.copy(alpha = 0.25f)),
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = iconTint,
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
    val isDark = LocalIsDarkTheme.current
    val gradColors = if (isDark) {
        listOf(EmeraldDarkGradientStart, EmeraldDarkGradientEnd)
    } else {
        listOf(EmeraldGradientStart, EmeraldGradientEnd)
    }
    val iconTint = MaterialTheme.colorScheme.onPrimary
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
                indication = ripple(color = iconTint.copy(alpha = 0.25f)),
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = ModernIcons.Plus,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(19.dp)
        )
    }
}

/**
 * Semantic icon badge supporting both explicit soft container color and auto-tinted pastel mode.
 */
@Composable
fun PastelIconContainer(
    icon: ImageVector,
    accentColor: Color,
    contentDescription: String? = null,
    size: Dp = 38.dp,
    iconSize: Dp = 18.dp,
    cornerRadius: Dp = 12.dp,
    containerColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedBg = containerColor ?: accentColor.copy(alpha = if (isDark) 0.20f else 0.13f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(resolvedBg)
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
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(11.dp)
        )
    }
}

/**
 * Filter Pill with Soft Emerald active state (#15654B/#FFFFFF Light, #10B981/#052E16 Dark)
 * and harmonious secondary inactive state (#E6EFEA/#1E3A2F Light, #1E2B26/#CBD5E1 Dark).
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
    val extended = LocalExtendedColors.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) activeContainerColor else extended.inactivePillContainer,
        animationSpec = tween(180),
        label = "FilterPillBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) activeContentColor else extended.inactivePillContent,
        animationSpec = tween(180),
        label = "FilterPillContent"
    )

    val pillShape = RoundedCornerShape(50)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(36.dp)
            .clip(pillShape)
            .background(bgColor)
            .border(
                width = 1.dp,
                color = if (selected) activeContainerColor else extended.cardBorder,
                shape = pillShape
            )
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
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tactile thumb-friendly Counter (- 0 +).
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
    val extended = LocalExtendedColors.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(buttonSize)
                .clip(btnShape)
                .background(
                    if (canDecrease) extended.inactivePillContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                )
                .border(1.dp, extended.cardBorder, btnShape)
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
                            .background(accentColor.copy(alpha = 0.12f))
                            .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(9.dp))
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
                tint = if (canIncrease) {
                    if (accentColor == MaterialTheme.colorScheme.primary) MaterialTheme.colorScheme.onPrimary else Color.White
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                },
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
        targetValue = if (selected) semanticColor else semanticColor.copy(alpha = 0.10f),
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
 * Soft-styled square action buttons for Edit and Delete with full Light & Dark contrast.
 */
@Composable
fun SoftEditButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    size: Dp = 36.dp
) {
    val extended = LocalExtendedColors.current
    val shape = RoundedCornerShape(10.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = (if (label == null) modifier.requiredSize(size) else modifier.requiredHeight(size))
            .clip(shape)
            .background(extended.editContainer)
            .border(1.dp, extended.editContent.copy(alpha = 0.25f), shape)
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
                tint = extended.editContent,
                modifier = Modifier.size(16.dp)
            )
            if (label != null) {
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = extended.editContent,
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
    val extended = LocalExtendedColors.current
    val shape = RoundedCornerShape(10.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .requiredSize(size)
            .clip(shape)
            .background(extended.deleteContainer)
            .border(1.dp, extended.deleteContent.copy(alpha = 0.25f), shape)
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = ModernIcons.Trash2,
            contentDescription = contentDescription,
            tint = extended.deleteContent,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * Clean, non-clipping 46.dp Rupiah numeric input field.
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
    val extended = LocalExtendedColors.current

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
                color = extended.cardBorder,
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
