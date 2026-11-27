package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Unified Lucide / Phosphor-inspired modern icon set with uniform 2px rounded strokes.
 * Provides both outline (inactive/default) and duotone (active bottom-bar) variants.
 */
object ModernIcons {

    private fun lucideIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(
        strokeWidth: Float = 2f,
        pathData: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit
    ) {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = pathData
        )
    }

    private fun ImageVector.Builder.duotoneFill(
        alpha: Float = 0.22f,
        pathData: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit
    ) {
        path(
            fill = SolidColor(Color.Black),
            fillAlpha = alpha,
            pathFillType = PathFillType.NonZero,
            pathBuilder = pathData
        )
    }

    // === BOTTOM NAVIGATION BAR: OUTLINE & DUOTONE ===

    val HomeOutline: ImageVector by lazy {
        lucideIcon("LucideHomeOutline") {
            strokePath {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                close()
            }
            strokePath {
                moveTo(9f, 21f)
                verticalLineTo(13f)
                arcTo(1f, 1f, 0f, false, true, 10f, 12f)
                horizontalLineTo(14f)
                arcTo(1f, 1f, 0f, false, true, 15f, 13f)
                verticalLineTo(21f)
            }
        }
    }

    val HomeDuotone: ImageVector by lazy {
        lucideIcon("LucideHomeDuotone") {
            duotoneFill(0.24f) {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                close()
            }
            strokePath {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                close()
            }
            strokePath {
                moveTo(9f, 21f)
                verticalLineTo(13f)
                arcTo(1f, 1f, 0f, false, true, 10f, 12f)
                horizontalLineTo(14f)
                arcTo(1f, 1f, 0f, false, true, 15f, 13f)
                verticalLineTo(21f)
            }
        }
    }

    val TruckOutline: ImageVector by lazy {
        lucideIcon("LucideTruckOutline") {
            strokePath {
                moveTo(14f, 18f)
                verticalLineTo(6f)
                arcTo(2f, 2f, 0f, false, false, 12f, 4f)
                horizontalLineTo(4f)
                arcTo(2f, 2f, 0f, false, false, 2f, 6f)
                verticalLineTo(17f)
                arcTo(1f, 1f, 0f, false, false, 3f, 18f)
                horizontalLineTo(5f)
            }
            strokePath {
                moveTo(14f, 8f)
                horizontalLineTo(18f)
                lineTo(22f, 12f)
                verticalLineTo(17f)
                arcTo(1f, 1f, 0f, false, true, 21f, 18f)
                horizontalLineTo(19f)
            }
            strokePath {
                moveTo(9f, 18f)
                horizontalLineTo(15f)
            }
            strokePath {
                moveTo(7f, 16f)
                arcTo(2f, 2f, 0f, true, false, 7f, 20f)
                arcTo(2f, 2f, 0f, true, false, 7f, 16f)
                close()
            }
            strokePath {
                moveTo(17f, 16f)
                arcTo(2f, 2f, 0f, true, false, 17f, 20f)
                arcTo(2f, 2f, 0f, true, false, 17f, 16f)
                close()
            }
        }
    }

    val TruckDuotone: ImageVector by lazy {
        lucideIcon("LucideTruckDuotone") {
            duotoneFill(0.24f) {
                moveTo(2f, 6f)
                arcTo(2f, 2f, 0f, false, true, 4f, 4f)
                horizontalLineTo(12f)
                arcTo(2f, 2f, 0f, false, true, 14f, 6f)
                verticalLineTo(8f)
                horizontalLineTo(18f)
                lineTo(22f, 12f)
                verticalLineTo(17f)
                arcTo(1f, 1f, 0f, false, true, 21f, 18f)
                horizontalLineTo(3f)
                arcTo(1f, 1f, 0f, false, true, 2f, 17f)
                close()
            }
            strokePath {
                moveTo(14f, 18f)
                verticalLineTo(6f)
                arcTo(2f, 2f, 0f, false, false, 12f, 4f)
                horizontalLineTo(4f)
                arcTo(2f, 2f, 0f, false, false, 2f, 6f)
                verticalLineTo(17f)
                arcTo(1f, 1f, 0f, false, false, 3f, 18f)
                horizontalLineTo(5f)
            }
            strokePath {
                moveTo(14f, 8f)
                horizontalLineTo(18f)
                lineTo(22f, 12f)
                verticalLineTo(17f)
                arcTo(1f, 1f, 0f, false, true, 21f, 18f)
                horizontalLineTo(19f)
            }
            strokePath {
                moveTo(9f, 18f)
                horizontalLineTo(15f)
            }
            strokePath {
                moveTo(7f, 16f)
                arcTo(2f, 2f, 0f, true, false, 7f, 20f)
                arcTo(2f, 2f, 0f, true, false, 7f, 16f)
                close()
            }
            strokePath {
                moveTo(17f, 16f)
                arcTo(2f, 2f, 0f, true, false, 17f, 20f)
                arcTo(2f, 2f, 0f, true, false, 17f, 16f)
                close()
            }
        }
    }

    val SalesOutline: ImageVector by lazy {
        lucideIcon("LucideSalesOutline") {
            strokePath {
                moveTo(4f, 2f)
                verticalLineTo(22f)
                lineTo(6.5f, 20f)
                lineTo(9f, 22f)
                lineTo(12f, 20f)
                lineTo(15f, 22f)
                lineTo(17.5f, 20f)
                lineTo(20f, 22f)
                verticalLineTo(2f)
                lineTo(17.5f, 4f)
                lineTo(15f, 2f)
                lineTo(12f, 4f)
                lineTo(9f, 2f)
                lineTo(6.5f, 4f)
                close()
            }
            strokePath {
                moveTo(8f, 9f)
                horizontalLineTo(16f)
            }
            strokePath {
                moveTo(8f, 13f)
                horizontalLineTo(14f)
            }
            strokePath {
                moveTo(8f, 17f)
                horizontalLineTo(11f)
            }
        }
    }

    val SalesDuotone: ImageVector by lazy {
        lucideIcon("LucideSalesDuotone") {
            duotoneFill(0.24f) {
                moveTo(4f, 2f)
                verticalLineTo(22f)
                lineTo(6.5f, 20f)
                lineTo(9f, 22f)
                lineTo(12f, 20f)
                lineTo(15f, 22f)
                lineTo(17.5f, 20f)
                lineTo(20f, 22f)
                verticalLineTo(2f)
                lineTo(17.5f, 4f)
                lineTo(15f, 2f)
                lineTo(12f, 4f)
                lineTo(9f, 2f)
                lineTo(6.5f, 4f)
                close()
            }
            strokePath {
                moveTo(4f, 2f)
                verticalLineTo(22f)
                lineTo(6.5f, 20f)
                lineTo(9f, 22f)
                lineTo(12f, 20f)
                lineTo(15f, 22f)
                lineTo(17.5f, 20f)
                lineTo(20f, 22f)
                verticalLineTo(2f)
                lineTo(17.5f, 4f)
                lineTo(15f, 2f)
                lineTo(12f, 4f)
                lineTo(9f, 2f)
                lineTo(6.5f, 4f)
                close()
            }
            strokePath {
                moveTo(8f, 9f)
                horizontalLineTo(16f)
            }
            strokePath {
                moveTo(8f, 13f)
                horizontalLineTo(14f)
            }
            strokePath {
                moveTo(8f, 17f)
                horizontalLineTo(11f)
            }
        }
    }

    val HistoryOutline: ImageVector by lazy {
        lucideIcon("LucideHistoryOutline") {
            strokePath {
                moveTo(3f, 12f)
                arcTo(9f, 9f, 0f, true, false, 6f, 5.3f)
                lineTo(3f, 8f)
            }
            strokePath {
                moveTo(3f, 3f)
                verticalLineTo(8f)
                horizontalLineTo(8f)
            }
            strokePath {
                moveTo(12f, 7f)
                verticalLineTo(12f)
                lineTo(15.5f, 14f)
            }
        }
    }

    val HistoryDuotone: ImageVector by lazy {
        lucideIcon("LucideHistoryDuotone") {
            duotoneFill(0.24f) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, false, 12f, 21f)
                arcTo(9f, 9f, 0f, true, false, 12f, 3f)
                close()
            }
            strokePath {
                moveTo(3f, 12f)
                arcTo(9f, 9f, 0f, true, false, 6f, 5.3f)
                lineTo(3f, 8f)
            }
            strokePath {
                moveTo(3f, 3f)
                verticalLineTo(8f)
                horizontalLineTo(8f)
            }
            strokePath {
                moveTo(12f, 7f)
                verticalLineTo(12f)
                lineTo(15.5f, 14f)
            }
        }
    }

    val BookOpenOutline: ImageVector by lazy {
        lucideIcon("LucideBookOpenOutline") {
            strokePath {
                moveTo(2f, 4f)
                horizontalLineTo(8f)
                arcTo(4f, 4f, 0f, false, true, 12f, 8f)
                verticalLineTo(20f)
                arcTo(3f, 3f, 0f, false, false, 9f, 17f)
                horizontalLineTo(2f)
                close()
            }
            strokePath {
                moveTo(22f, 4f)
                horizontalLineTo(16f)
                arcTo(4f, 4f, 0f, false, false, 12f, 8f)
                verticalLineTo(20f)
                arcTo(3f, 3f, 0f, false, true, 15f, 17f)
                horizontalLineTo(22f)
                close()
            }
        }
    }

    val BookOpenDuotone: ImageVector by lazy {
        lucideIcon("LucideBookOpenDuotone") {
            duotoneFill(0.24f) {
                moveTo(2f, 4f)
                horizontalLineTo(8f)
                arcTo(4f, 4f, 0f, false, true, 12f, 8f)
                verticalLineTo(20f)
                arcTo(3f, 3f, 0f, false, false, 9f, 17f)
                horizontalLineTo(2f)
                close()
            }
            duotoneFill(0.24f) {
                moveTo(22f, 4f)
                horizontalLineTo(16f)
                arcTo(4f, 4f, 0f, false, false, 12f, 8f)
                verticalLineTo(20f)
                arcTo(3f, 3f, 0f, false, true, 15f, 17f)
                horizontalLineTo(22f)
                close()
            }
            strokePath {
                moveTo(2f, 4f)
                horizontalLineTo(8f)
                arcTo(4f, 4f, 0f, false, true, 12f, 8f)
                verticalLineTo(20f)
                arcTo(3f, 3f, 0f, false, false, 9f, 17f)
                horizontalLineTo(2f)
                close()
            }
            strokePath {
                moveTo(22f, 4f)
                horizontalLineTo(16f)
                arcTo(4f, 4f, 0f, false, false, 12f, 8f)
                verticalLineTo(20f)
                arcTo(3f, 3f, 0f, false, true, 15f, 17f)
                horizontalLineTo(22f)
                close()
            }
        }
    }

    // === ACTION & FEATURE ICONS (UNIFORM 2PX ROUNDED STROKE) ===

    val Plus: ImageVector by lazy {
        lucideIcon("LucidePlus") {
            strokePath {
                moveTo(12f, 5f)
                verticalLineTo(19f)
            }
            strokePath {
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        lucideIcon("LucideMinus") {
            strokePath {
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val Check: ImageVector by lazy {
        lucideIcon("LucideCheck") {
            strokePath(strokeWidth = 2.4f) {
                moveTo(20f, 6f)
                lineTo(9f, 17f)
                lineTo(4f, 12f)
            }
        }
    }

    val Pencil: ImageVector by lazy {
        lucideIcon("LucidePencil") {
            strokePath {
                moveTo(17f, 3f)
                arcTo(2.83f, 2.83f, 0f, true, true, 21f, 7f)
                lineTo(7.5f, 20.5f)
                lineTo(2f, 22f)
                lineTo(3.5f, 16.5f)
                close()
            }
            strokePath {
                moveTo(15f, 5f)
                lineTo(19f, 9f)
            }
        }
    }

    val Trash2: ImageVector by lazy {
        lucideIcon("LucideTrash2") {
            strokePath {
                moveTo(3f, 6f)
                horizontalLineTo(21f)
            }
            strokePath {
                moveTo(19f, 6f)
                verticalLineTo(20f)
                arcTo(2f, 2f, 0f, false, true, 17f, 22f)
                horizontalLineTo(7f)
                arcTo(2f, 2f, 0f, false, true, 5f, 20f)
                verticalLineTo(6f)
            }
            strokePath {
                moveTo(8f, 6f)
                verticalLineTo(4f)
                arcTo(2f, 2f, 0f, false, true, 10f, 2f)
                horizontalLineTo(14f)
                arcTo(2f, 2f, 0f, false, true, 16f, 4f)
                verticalLineTo(6f)
            }
            strokePath {
                moveTo(10f, 11f)
                verticalLineTo(17f)
            }
            strokePath {
                moveTo(14f, 11f)
                verticalLineTo(17f)
            }
        }
    }

    val Store: ImageVector by lazy {
        lucideIcon("LucideStore") {
            strokePath {
                moveTo(3f, 9f)
                lineTo(5f, 3f)
                horizontalLineTo(19f)
                lineTo(21f, 9f)
            }
            strokePath {
                moveTo(3f, 9f)
                arcTo(3f, 3f, 0f, false, false, 9f, 9f)
                arcTo(3f, 3f, 0f, false, false, 15f, 9f)
                arcTo(3f, 3f, 0f, false, false, 21f, 9f)
            }
            strokePath {
                moveTo(5f, 12f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, false, 7f, 21f)
                horizontalLineTo(17f)
                arcTo(2f, 2f, 0f, false, false, 19f, 19f)
                verticalLineTo(12f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        lucideIcon("LucideCalendar") {
            strokePath {
                moveTo(8f, 2f)
                verticalLineTo(6f)
            }
            strokePath {
                moveTo(16f, 2f)
                verticalLineTo(6f)
            }
            strokePath {
                moveTo(5f, 4f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 6f)
                verticalLineTo(20f)
                arcTo(2f, 2f, 0f, false, true, 19f, 22f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 20f)
                verticalLineTo(6f)
                arcTo(2f, 2f, 0f, false, true, 5f, 4f)
                close()
            }
            strokePath {
                moveTo(3f, 10f)
                horizontalLineTo(21f)
            }
        }
    }

    val ShoppingBag: ImageVector by lazy {
        lucideIcon("LucideShoppingBag") {
            strokePath {
                moveTo(6f, 2f)
                lineTo(3f, 6f)
                verticalLineTo(20f)
                arcTo(2f, 2f, 0f, false, false, 5f, 22f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, false, 21f, 20f)
                verticalLineTo(6f)
                lineTo(18f, 2f)
                close()
            }
            strokePath {
                moveTo(3f, 6f)
                horizontalLineTo(21f)
            }
            strokePath {
                moveTo(16f, 10f)
                arcTo(4f, 4f, 0f, false, true, 8f, 10f)
            }
        }
    }

    val PackageBox: ImageVector by lazy {
        lucideIcon("LucidePackage") {
            strokePath {
                moveTo(16.5f, 9.4f)
                lineTo(7.5f, 4.21f)
            }
            strokePath {
                moveTo(21f, 16f)
                verticalLineTo(8f)
                arcTo(2f, 2f, 0f, false, false, 20f, 6.27f)
                lineTo(13f, 2.27f)
                arcTo(2f, 2f, 0f, false, false, 11f, 2.27f)
                lineTo(4f, 6.27f)
                arcTo(2f, 2f, 0f, false, false, 3f, 8f)
                verticalLineTo(16f)
                arcTo(2f, 2f, 0f, false, false, 4f, 17.73f)
                lineTo(11f, 21.73f)
                arcTo(2f, 2f, 0f, false, false, 13f, 21.73f)
                lineTo(20f, 17.73f)
                arcTo(2f, 2f, 0f, false, false, 21f, 16f)
                close()
            }
            strokePath {
                moveTo(3.27f, 6.96f)
                lineTo(12f, 12.01f)
                lineTo(20.73f, 6.96f)
            }
            strokePath {
                moveTo(12f, 22.08f)
                verticalLineTo(12f)
            }
        }
    }

    val Wallet: ImageVector by lazy {
        lucideIcon("LucideWallet") {
            strokePath {
                moveTo(19f, 7f)
                verticalLineTo(5f)
                arcTo(2f, 2f, 0f, false, false, 17f, 3f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, false, 3f, 5f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, false, 5f, 21f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, false, 21f, 19f)
                verticalLineTo(9f)
                arcTo(2f, 2f, 0f, false, false, 19f, 7f)
                horizontalLineTo(5f)
            }
            strokePath {
                moveTo(16f, 14f)
                horizontalLineTo(16.01f)
            }
        }
    }

    val Coins: ImageVector by lazy {
        lucideIcon("LucideCoins") {
            strokePath {
                moveTo(8f, 2f)
                arcToRelative(6f, 6f, 0f, true, false, 0f, 12f)
                arcToRelative(6f, 6f, 0f, true, false, 0f, -12f)
                close()
            }
            strokePath {
                moveTo(18.09f, 10.37f)
                arcTo(6f, 6f, 0f, true, true, 10.34f, 18f)
            }
            strokePath {
                moveTo(7f, 6f)
                horizontalLineTo(9f)
                verticalLineTo(10f)
            }
        }
    }

    val AlertTriangle: ImageVector by lazy {
        lucideIcon("LucideAlertTriangle") {
            strokePath {
                moveTo(10.29f, 3.86f)
                lineTo(1.82f, 18f)
                arcTo(2f, 2f, 0f, false, false, 3.53f, 21f)
                horizontalLineTo(20.47f)
                arcTo(2f, 2f, 0f, false, false, 22.18f, 18f)
                lineTo(13.71f, 3.86f)
                arcTo(2f, 2f, 0f, false, false, 10.29f, 3.86f)
                close()
            }
            strokePath {
                moveTo(12f, 9f)
                verticalLineTo(13f)
            }
            strokePath {
                moveTo(12f, 17f)
                horizontalLineTo(12.01f)
            }
        }
    }

    val BarChart3: ImageVector by lazy {
        lucideIcon("LucideBarChart3") {
            strokePath {
                moveTo(3f, 3f)
                verticalLineTo(21f)
                horizontalLineTo(21f)
            }
            strokePath {
                moveTo(18f, 17f)
                verticalLineTo(9f)
            }
            strokePath {
                moveTo(13f, 17f)
                verticalLineTo(5f)
            }
            strokePath {
                moveTo(8f, 17f)
                verticalLineTo(14f)
            }
        }
    }

    val Search: ImageVector by lazy {
        lucideIcon("LucideSearch") {
            strokePath {
                moveTo(11f, 4f)
                arcToRelative(7f, 7f, 0f, true, false, 0f, 14f)
                arcToRelative(7f, 7f, 0f, true, false, 0f, -14f)
                close()
            }
            strokePath {
                moveTo(21f, 21f)
                lineTo(16.65f, 16.65f)
            }
        }
    }

    val Share2: ImageVector by lazy {
        lucideIcon("LucideShare2") {
            strokePath {
                moveTo(18f, 2f)
                arcToRelative(3f, 3f, 0f, true, false, 0f, 6f)
                arcToRelative(3f, 3f, 0f, true, false, 0f, -6f)
                close()
            }
            strokePath {
                moveTo(6f, 9f)
                arcToRelative(3f, 3f, 0f, true, false, 0f, 6f)
                arcToRelative(3f, 3f, 0f, true, false, 0f, -6f)
                close()
            }
            strokePath {
                moveTo(18f, 16f)
                arcToRelative(3f, 3f, 0f, true, false, 0f, 6f)
                arcToRelative(3f, 3f, 0f, true, false, 0f, -6f)
                close()
            }
            strokePath {
                moveTo(8.59f, 13.51f)
                lineTo(15.42f, 17.49f)
            }
            strokePath {
                moveTo(15.41f, 6.51f)
                lineTo(8.59f, 10.49f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        lucideIcon("LucideChevronLeft") {
            strokePath {
                moveTo(15f, 18f)
                lineTo(9f, 12f)
                lineTo(15f, 6f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        lucideIcon("LucideChevronRight") {
            strokePath {
                moveTo(9f, 18f)
                lineTo(15f, 12f)
                lineTo(9f, 6f)
            }
        }
    }

    val InfoCircle: ImageVector by lazy {
        lucideIcon("LucideInfo") {
            strokePath {
                moveTo(12f, 3f)
                arcToRelative(9f, 9f, 0f, true, false, 0f, 18f)
                arcToRelative(9f, 9f, 0f, true, false, 0f, -18f)
                close()
            }
            strokePath {
                moveTo(12f, 16f)
                verticalLineTo(12f)
            }
            strokePath {
                moveTo(12f, 8f)
                horizontalLineTo(12.01f)
            }
        }
    }

    val UmbrellaHoliday: ImageVector by lazy {
        lucideIcon("LucideUmbrella") {
            strokePath {
                moveTo(22f, 12f)
                arcTo(10.06f, 10.06f, 0f, false, false, 2f, 12f)
                close()
            }
            strokePath {
                moveTo(12f, 12f)
                verticalLineTo(20f)
                arcTo(2f, 2f, 0f, false, false, 16f, 20f)
            }
            strokePath {
                moveTo(12f, 2f)
                verticalLineTo(3f)
            }
        }
    }

    val CreditCard: ImageVector by lazy {
        lucideIcon("LucideCreditCard") {
            strokePath {
                moveTo(3f, 5f)
                horizontalLineTo(21f)
                arcTo(2f, 2f, 0f, false, true, 23f, 7f)
                verticalLineTo(17f)
                arcTo(2f, 2f, 0f, false, true, 21f, 19f)
                horizontalLineTo(3f)
                arcTo(2f, 2f, 0f, false, true, 1f, 17f)
                verticalLineTo(7f)
                arcTo(2f, 2f, 0f, false, true, 3f, 5f)
                close()
            }
            strokePath {
                moveTo(1f, 10f)
                horizontalLineTo(23f)
            }
        }
    }

    val XClose: ImageVector by lazy {
        lucideIcon("LucideX") {
            strokePath {
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
            strokePath {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
            }
        }
    }

    val WalletCards: ImageVector by lazy {
        lucideIcon("LucideWalletCards") {
            strokePath {
                moveTo(3f, 7f)
                arcTo(2f, 2f, 0f, false, true, 5f, 5f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 7f)
                verticalLineTo(17f)
                arcTo(2f, 2f, 0f, false, true, 19f, 19f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 17f)
                close()
            }
            strokePath {
                moveTo(3f, 10f)
                horizontalLineTo(21f)
            }
            strokePath {
                moveTo(7f, 15f)
                horizontalLineTo(11f)
            }
        }
    }

    val ReceiptText: ImageVector by lazy {
        lucideIcon("LucideReceiptText") {
            strokePath {
                moveTo(4f, 2f)
                verticalLineTo(22f)
                lineTo(7f, 20f)
                lineTo(10f, 22f)
                lineTo(12f, 20f)
                lineTo(14f, 22f)
                lineTo(17f, 20f)
                lineTo(20f, 22f)
                verticalLineTo(2f)
                lineTo(17f, 4f)
                lineTo(14f, 2f)
                lineTo(12f, 4f)
                lineTo(10f, 2f)
                lineTo(7f, 4f)
                close()
            }
            strokePath {
                moveTo(8f, 8f)
                horizontalLineTo(16f)
            }
            strokePath {
                moveTo(8f, 12f)
                horizontalLineTo(16f)
            }
            strokePath {
                moveTo(8f, 16f)
                horizontalLineTo(12f)
            }
        }
    }

    val FileText: ImageVector by lazy {
        lucideIcon("LucideFileText") {
            strokePath {
                moveTo(14f, 2f)
                horizontalLineTo(6f)
                arcTo(2f, 2f, 0f, false, false, 4f, 4f)
                verticalLineTo(20f)
                arcTo(2f, 2f, 0f, false, false, 6f, 22f)
                horizontalLineTo(18f)
                arcTo(2f, 2f, 0f, false, false, 20f, 20f)
                verticalLineTo(8f)
                close()
            }
            strokePath {
                moveTo(14f, 2f)
                verticalLineTo(8f)
                horizontalLineTo(20f)
            }
            strokePath {
                moveTo(8f, 13f)
                horizontalLineTo(16f)
            }
            strokePath {
                moveTo(8f, 17f)
                horizontalLineTo(13f)
            }
        }
    }

    val FileSpreadsheet: ImageVector by lazy {
        lucideIcon("LucideFileSpreadsheet") {
            strokePath {
                moveTo(14f, 2f)
                horizontalLineTo(6f)
                arcTo(2f, 2f, 0f, false, false, 4f, 4f)
                verticalLineTo(20f)
                arcTo(2f, 2f, 0f, false, false, 6f, 22f)
                horizontalLineTo(18f)
                arcTo(2f, 2f, 0f, false, false, 20f, 20f)
                verticalLineTo(8f)
                close()
            }
            strokePath {
                moveTo(14f, 2f)
                verticalLineTo(8f)
                horizontalLineTo(20f)
            }
            strokePath {
                moveTo(8f, 13f)
                horizontalLineTo(16f)
            }
            strokePath {
                moveTo(8f, 17f)
                horizontalLineTo(16f)
            }
            strokePath {
                moveTo(12f, 11f)
                verticalLineTo(19f)
            }
        }
    }

    val ImageDown: ImageVector by lazy {
        lucideIcon("LucideImage") {
            strokePath {
                moveTo(5f, 3f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 5f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 5f, 3f)
                close()
            }
            strokePath {
                moveTo(9f, 7.5f)
                arcToRelative(1.5f, 1.5f, 0f, true, false, 0f, 3f)
                arcToRelative(1.5f, 1.5f, 0f, true, false, 0f, -3f)
                close()
            }
            strokePath {
                moveTo(21f, 15f)
                lineTo(16f, 10f)
                lineTo(5f, 21f)
            }
        }
    }

    val Download: ImageVector by lazy {
        lucideIcon("LucideDownload") {
            strokePath {
                moveTo(21f, 15f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(15f)
            }
            strokePath {
                moveTo(7f, 10f)
                lineTo(12f, 15f)
                lineTo(17f, 10f)
            }
            strokePath {
                moveTo(12f, 15f)
                verticalLineTo(3f)
            }
        }
    }

    val TrendingUp: ImageVector by lazy {
        lucideIcon("LucideTrendingUp") {
            strokePath {
                moveTo(22f, 7f)
                lineTo(13.5f, 15.5f)
                lineTo(8.5f, 10.5f)
                lineTo(2f, 17f)
            }
            strokePath {
                moveTo(16f, 7f)
                horizontalLineTo(22f)
                verticalLineTo(13f)
            }
        }
    }

    val SettingsGear: ImageVector by lazy {
        lucideIcon("LucideSettings") {
            strokePath {
                moveTo(12f, 9f)
                arcToRelative(3f, 3f, 0f, true, false, 0f, 6f)
                arcToRelative(3f, 3f, 0f, true, false, 0f, -6f)
                close()
            }
            strokePath {
                moveTo(19.4f, 15f)
                arcTo(1.65f, 1.65f, 0f, false, false, 19.73f, 16.82f)
                lineTo(19.79f, 16.88f)
                arcTo(2f, 2f, 0f, true, true, 16.96f, 19.71f)
                lineTo(16.9f, 19.65f)
                arcTo(1.65f, 1.65f, 0f, false, false, 15.08f, 19.32f)
                arcTo(1.65f, 1.65f, 0f, false, false, 14.08f, 20.83f)
                verticalLineTo(21f)
                arcTo(2f, 2f, 0f, true, true, 10.08f, 21f)
                verticalLineTo(20.91f)
                arcTo(1.65f, 1.65f, 0f, false, false, 9f, 19.4f)
                arcTo(1.65f, 1.65f, 0f, false, false, 7.18f, 19.73f)
                lineTo(7.12f, 19.79f)
                arcTo(2f, 2f, 0f, true, true, 4.29f, 16.96f)
                lineTo(4.35f, 16.9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 4.68f, 15.08f)
                arcTo(1.65f, 1.65f, 0f, false, false, 3.17f, 14.08f)
                horizontalLineTo(3f)
                arcTo(2f, 2f, 0f, true, true, 3f, 10.08f)
                horizontalLineTo(3.09f)
                arcTo(1.65f, 1.65f, 0f, false, false, 4.6f, 9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 4.27f, 7.18f)
                lineTo(4.21f, 7.12f)
                arcTo(2f, 2f, 0f, true, true, 7.04f, 4.29f)
                lineTo(7.1f, 4.35f)
                arcTo(1.65f, 1.65f, 0f, false, false, 8.92f, 4.68f)
                horizontalLineTo(9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 10f, 3.17f)
                verticalLineTo(3f)
                arcTo(2f, 2f, 0f, true, true, 14f, 3f)
                verticalLineTo(3.09f)
                arcTo(1.65f, 1.65f, 0f, false, false, 15f, 4.6f)
                arcTo(1.65f, 1.65f, 0f, false, false, 16.82f, 4.27f)
                lineTo(16.88f, 4.21f)
                arcTo(2f, 2f, 0f, true, true, 19.71f, 7.04f)
                lineTo(19.65f, 7.1f)
                arcTo(1.65f, 1.65f, 0f, false, false, 19.32f, 8.92f)
                verticalLineTo(9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 20.83f, 10f)
                horizontalLineTo(21f)
                arcTo(2f, 2f, 0f, true, true, 21f, 14f)
                horizontalLineTo(20.91f)
                arcTo(1.65f, 1.65f, 0f, false, false, 19.4f, 15f)
                close()
            }
        }
    }
}
