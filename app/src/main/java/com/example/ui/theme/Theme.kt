package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

@Immutable
data class CatatJualanExtendedColors(
    val isDark: Boolean,
    val cardBorder: Color,
    val surfaceElevated: Color,
    val topBarContainer: Color,
    val topBarContent: Color,
    val inactivePillContainer: Color,
    val inactivePillContent: Color,
    val incomeContainer: Color,
    val incomeContent: Color,
    val expenseContainer: Color,
    val expenseContent: Color,
    val infoContainer: Color,
    val infoContent: Color,
    val warningContainer: Color,
    val warningContent: Color,
    val editContainer: Color,
    val editContent: Color,
    val deleteContainer: Color,
    val deleteContent: Color
)

private val LightExtendedColors = CatatJualanExtendedColors(
    isDark = false,
    cardBorder = GreenOutlineLight,
    surfaceElevated = GreenSurfaceElevatedLight,
    topBarContainer = TopBarLightBg,
    topBarContent = TopBarLightContent,
    inactivePillContainer = GreenSecondaryContainerLight,
    inactivePillContent = GreenOnSecondaryContainerLight,
    incomeContainer = IncomeBgLight,
    incomeContent = IncomeIconLight,
    expenseContainer = ExpenseBgLight,
    expenseContent = ExpenseIconLight,
    infoContainer = InfoBgLight,
    infoContent = InfoIconLight,
    warningContainer = WarningBgLight,
    warningContent = WarningIconLight,
    editContainer = SoftEditBgLight,
    editContent = SoftEditIcon,
    deleteContainer = SoftDeleteBgLight,
    deleteContent = SoftDeleteIcon
)

private val DarkExtendedColors = CatatJualanExtendedColors(
    isDark = true,
    cardBorder = GreenOutlineDark,
    surfaceElevated = GreenSurfaceElevatedDark,
    topBarContainer = TopBarDarkBg,
    topBarContent = TopBarDarkContent,
    inactivePillContainer = GreenSecondaryContainerDark,
    inactivePillContent = GreenOnSecondaryContainerDark,
    incomeContainer = IncomeBgDark,
    incomeContent = IncomeIconDark,
    expenseContainer = ExpenseBgDark,
    expenseContent = ExpenseIconDark,
    infoContainer = InfoBgDark,
    infoContent = InfoIconDark,
    warningContainer = WarningBgDark,
    warningContent = WarningIconDark,
    editContainer = SoftEditBgDark,
    editContent = SoftEditIconDark,
    deleteContainer = SoftDeleteBgDark,
    deleteContent = SoftDeleteIconDark
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }
val LocalIsDarkTheme = compositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = GreenPrimaryLight,
    onPrimary = GreenOnPrimaryLight,
    primaryContainer = GreenPrimaryContainerLight,
    onPrimaryContainer = GreenOnPrimaryContainerLight,
    secondary = GreenSecondaryLight,
    onSecondary = GreenOnSecondaryLight,
    secondaryContainer = GreenSecondaryContainerLight,
    onSecondaryContainer = GreenOnSecondaryContainerLight,
    tertiary = GreenTertiaryLight,
    onTertiary = GreenOnTertiaryLight,
    tertiaryContainer = GreenTertiaryContainerLight,
    onTertiaryContainer = GreenOnTertiaryContainerLight,
    background = GreenBackgroundLight,
    onBackground = GreenOnBackgroundLight,
    surface = GreenSurfaceLight,
    onSurface = GreenOnSurfaceLight,
    surfaceVariant = GreenSurfaceVariantLight,
    onSurfaceVariant = GreenOnSurfaceVariantLight,
    outline = GreenOutlineLight,
    outlineVariant = GreenOutlineLight,
    error = ExpenseIconLight,
    onError = Color.White,
    errorContainer = ExpenseBgLight,
    onErrorContainer = ExpenseIconLight
)

private val DarkColorScheme = darkColorScheme(
    primary = GreenPrimaryDark,
    onPrimary = GreenOnPrimaryDark,
    primaryContainer = GreenPrimaryContainerDark,
    onPrimaryContainer = GreenOnPrimaryContainerDark,
    secondary = GreenSecondaryDark,
    onSecondary = GreenOnSecondaryDark,
    secondaryContainer = GreenSecondaryContainerDark,
    onSecondaryContainer = GreenOnSecondaryContainerDark,
    tertiary = GreenTertiaryDark,
    onTertiary = GreenOnTertiaryDark,
    tertiaryContainer = GreenTertiaryContainerDark,
    onTertiaryContainer = GreenOnTertiaryContainerDark,
    background = GreenBackgroundDark,
    onBackground = GreenOnBackgroundDark,
    surface = GreenSurfaceDark,
    onSurface = GreenOnSurfaceDark,
    surfaceVariant = GreenSurfaceVariantDark,
    onSurfaceVariant = GreenOnSurfaceVariantDark,
    outline = GreenOutlineDark,
    outlineVariant = GreenOutlineDark,
    error = ExpenseIconDark,
    onError = Color(0xFF2A1212),
    errorContainer = ExpenseBgDark,
    onErrorContainer = ExpenseIconDark
)

@Composable
fun CatatJualanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val currentDensity = LocalDensity.current
    val lockedFontDensity = Density(
        density = currentDensity.density,
        fontScale = 1.0f
    )

    CompositionLocalProvider(
        LocalDensity provides lockedFontDensity,
        LocalIsDarkTheme provides darkTheme,
        LocalExtendedColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
