package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.JagoAmber
import com.example.ui.theme.JagoCoral
import com.example.ui.theme.JagoCyan
import com.example.ui.theme.JagoEmerald
import com.example.ui.theme.JagoIndigo
import com.example.ui.theme.JagoOrange
import com.example.ui.theme.JagoPurple
import com.example.ui.theme.JagoRose
import com.example.ui.theme.JagoSlate
import com.example.ui.theme.JagoTeal

object VisualCatalog {
    val colorOptions = listOf(
        "CYAN" to JagoCyan,
        "EMERALD" to JagoEmerald,
        "AMBER" to JagoAmber,
        "INDIGO" to JagoIndigo,
        "ORANGE" to JagoOrange,
        "CORAL" to JagoCoral,
        "PURPLE" to JagoPurple,
        "ROSE" to JagoRose,
        "PINK" to Color(0xFFEC4899),
        "TEAL" to JagoTeal,
        "SLATE" to JagoSlate
    )

    val iconOptions: List<Pair<String, ImageVector>> = listOf(
        "WALLET" to Icons.Rounded.AccountBalanceWallet,
        "CART" to Icons.Rounded.ShoppingCart,
        "FOOD" to Icons.Rounded.Restaurant,
        "BOLT" to Icons.Rounded.Bolt,
        "WIFI" to Icons.Rounded.Wifi,
        "CAR" to Icons.Rounded.DirectionsCar,
        "SCHOOL" to Icons.Rounded.School,
        "HEALTH" to Icons.Rounded.LocalHospital,
        "BILL" to Icons.Rounded.ReceiptLong,
        "PLAY" to Icons.Rounded.SportsEsports,
        "HEART" to Icons.Rounded.Favorite,
        "SHIELD" to Icons.Rounded.Security,
        "WORK" to Icons.Rounded.Work,
        "STORE" to Icons.Rounded.Storefront,
        "GIFT" to Icons.Rounded.CardGiftcard,
        "TRENDING" to Icons.Rounded.TrendingUp,
        "TAG" to Icons.Rounded.LocalOffer
    )

    fun colorFor(key: String): Color =
        colorOptions.firstOrNull { it.first.equals(key, ignoreCase = true) }?.second ?: JagoAmber

    fun darkStripFor(key: String): Color {
        val base = colorFor(key)
        return Color(
            red = (base.red * 0.42f).coerceIn(0f, 1f),
            green = (base.green * 0.42f).coerceIn(0f, 1f),
            blue = (base.blue * 0.42f).coerceIn(0f, 1f),
            alpha = 0.88f
        )
    }

    fun iconFor(key: String): ImageVector =
        iconOptions.firstOrNull { it.first.equals(key, ignoreCase = true) }?.second
            ?: Icons.Rounded.LocalOffer
}
