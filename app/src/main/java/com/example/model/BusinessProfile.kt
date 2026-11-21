package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BakeryDining
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Icecream
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalPizza
import androidx.compose.material.icons.outlined.LunchDining
import androidx.compose.material.icons.outlined.RamenDining
import androidx.compose.material.icons.outlined.RiceBowl
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Crisp Lucide-style UtensilsCrossed vector icon (crossed fork & spoon/knife).
 */
val LucideUtensilsCrossedIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "LucideUtensilsCrossed",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Fork tines + diagonal handle
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(16f, 2f)
            lineTo(13.7f, 4.3f)
            arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = false, 13.7f, 5.7f)
            lineTo(15.3f, 7.3f)
            arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = false, 16.7f, 7.3f)
            lineTo(19f, 5f)
        }
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(21f, 7f)
            lineTo(18f, 10f)
            arcTo(2.12f, 2.12f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15f, 10f)
            lineTo(14f, 9f)
            lineTo(3f, 20f)
        }
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(18.5f, 2.5f)
            lineTo(15.5f, 5.5f)
        }
        // Knife / spoon diagonal
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(21f, 20f)
            lineTo(13f, 12f)
        }
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3f, 4f)
            lineTo(11f, 12f)
            lineTo(8.5f, 14.5f)
            lineTo(3.5f, 9.5f)
            arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3f, 4f)
            close()
        }
    }.build()
}

/**
 * Crisp Lucide-style ChefHat vector icon.
 */
val LucideChefHatIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "LucideChefHat",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(17f, 21f)
            arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = false, 18f, 20f)
            verticalLineTo(14.64f)
            arcTo(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = false, 16.5f, 7f)
            horizontalLineTo(16.1f)
            arcTo(4.5f, 4.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 7.9f, 7f)
            horizontalLineTo(7.5f)
            arcTo(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = false, 6f, 14.64f)
            verticalLineTo(20f)
            arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = false, 7f, 21f)
            close()
        }
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(6f, 17f)
            horizontalLineTo(18f)
        }
    }.build()
}

enum class BusinessIconOption(
    val key: String,
    val labelId: String,
    val labelEn: String,
    val icon: ImageVector
) {
    UTENSILS("utensils", "Alat Makan", "Utensils", LucideUtensilsCrossedIcon),
    CHEF_HAT("chef_hat", "Topi Koki", "Chef Hat", LucideChefHatIcon),
    STORE("store", "Kedai", "Stall", Icons.Outlined.Storefront),
    COFFEE("coffee", "Kopi", "Coffee", Icons.Outlined.LocalCafe),
    BURGER("burger", "Burger", "Burger", Icons.Outlined.LunchDining),
    NOODLES("noodles", "Mie", "Noodles", Icons.Outlined.RamenDining),
    BAKERY("bakery", "Roti", "Bakery", Icons.Outlined.BakeryDining),
    COLD_DRINK("cold_drink", "Minuman", "Drinks", Icons.Outlined.LocalBar),
    CAKE("cake", "Kue", "Cake", Icons.Outlined.Cake),
    PIZZA("pizza", "Pizza", "Pizza", Icons.Outlined.LocalPizza),
    RICE_BOWL("rice_bowl", "Mangkuk", "Bowl", Icons.Outlined.RiceBowl),
    ICE_CREAM("ice_cream", "Es Krim", "Dessert", Icons.Outlined.Icecream);

    fun label(isEnglish: Boolean): String = if (isEnglish) labelEn else labelId

    companion object {
        fun fromKey(key: String?): BusinessIconOption =
            entries.find { it.key == key } ?: UTENSILS
    }
}

enum class BusinessColorOption(
    val key: String,
    val labelId: String,
    val labelEn: String,
    val backgroundColor: Color,
    val contentColor: Color = Color.White
) {
    EMERALD("emerald", "Hijau Emerald", "Emerald Green", Color(0xFF1E5E3A)),
    OCEAN_BLUE("ocean_blue", "Biru Laut", "Ocean Blue", Color(0xFF0369A1)),
    WARM_ORANGE("warm_orange", "Oranye Hangat", "Warm Orange", Color(0xFFEA580C)),
    BRICK_RED("brick_red", "Merah Bata", "Brick Red", Color(0xFFB91C1C)),
    PURPLE("purple", "Ungu", "Purple", Color(0xFF7E22CE)),
    TURMERIC_YELLOW("turmeric_yellow", "Kuning Kunyit", "Turmeric Yellow", Color(0xFFCA8A04)),
    SLATE("slate", "Hitam Slate", "Slate Dark", Color(0xFF1E293B));

    fun label(isEnglish: Boolean): String = if (isEnglish) labelEn else labelId

    companion object {
        fun fromKey(key: String?): BusinessColorOption =
            entries.find { it.key == key } ?: EMERALD
    }
}

data class BusinessProfile(
    val name: String = DEFAULT_NAME,
    val tagline: String = "",
    val iconKey: String = BusinessIconOption.UTENSILS.key,
    val colorKey: String = BusinessColorOption.EMERALD.key
) {
    val iconOption: BusinessIconOption
        get() = BusinessIconOption.fromKey(iconKey)

    val colorOption: BusinessColorOption
        get() = BusinessColorOption.fromKey(colorKey)

    val displayName: String
        get() = name.trim().ifEmpty { DEFAULT_NAME }

    companion object {
        const val DEFAULT_NAME = "Catat Jualan"
    }
}
