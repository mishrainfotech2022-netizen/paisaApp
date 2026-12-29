package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryVisual(
    val icon: ImageVector,
    val tint: Color,
    val background: Color
)

object CategoryStyle {
    fun forCategory(category: String): CategoryVisual = when (category) {
        // Income
        "Salary" -> CategoryVisual(Icons.Outlined.AccountBalanceWallet, Color(0xFF0B7A4B), Color(0xFFDFF5EA))
        "Business Income" -> CategoryVisual(Icons.Outlined.Storefront, Color(0xFF147D75), Color(0xFFDDF3F1))
        "Bonus" -> CategoryVisual(Icons.Outlined.Star, Color(0xFFBA7A06), Color(0xFFFEF3D9))
        "Gift" -> CategoryVisual(Icons.Outlined.CardGiftcard, Color(0xFFA63E74), Color(0xFFFCE6F0))
        "Other Income" -> CategoryVisual(Icons.Outlined.AttachMoney, Color(0xFF2874A6), Color(0xFFE1F0FA))

        // Expense
        "Food" -> CategoryVisual(Icons.Outlined.Fastfood, Color(0xFFD15B17), Color(0xFFFCECE2))
        "Travel" -> CategoryVisual(Icons.Outlined.DirectionsCar, Color(0xFF2A6DB0), Color(0xFFE3EEF9))
        "Shopping" -> CategoryVisual(Icons.Outlined.ShoppingBag, Color(0xFFB3397A), Color(0xFFFCE6F2))
        "Bills" -> CategoryVisual(Icons.AutoMirrored.Outlined.ReceiptLong, Color(0xFF6A4FB3), Color(0xFFEEE9FA))
        "Medical" -> CategoryVisual(Icons.Outlined.MedicalServices, Color(0xFFCC3336), Color(0xFFFCE7E8))
        "Education" -> CategoryVisual(Icons.Outlined.School, Color(0xFF1E7E7E), Color(0xFFDEF3F3))
        "Fuel" -> CategoryVisual(Icons.Outlined.LocalGasStation, Color(0xFF8C5B20), Color(0xFFF6ECE0))
        "Entertainment" -> CategoryVisual(Icons.Outlined.Movie, Color(0xFF8B3FB0), Color(0xFFF2E6F9))
        "Household" -> CategoryVisual(Icons.Outlined.Home, Color(0xFF2F7D4E), Color(0xFFE2F3E8))
        "Other" -> CategoryVisual(Icons.Outlined.MoreHoriz, Color(0xFF53666F), Color(0xFFE9EEF0))
        else -> CategoryVisual(Icons.Outlined.Category, Color(0xFF53666F), Color(0xFFE9EEF0))
    }

    fun forPaymentMethod(method: String): ImageVector = when (method) {
        "UPI" -> Icons.Outlined.Smartphone
        "Cash" -> Icons.Outlined.Payments
        "Bank Transfer" -> Icons.Outlined.AccountBalance
        "Credit Card", "Debit Card" -> Icons.Outlined.CreditCard
        else -> Icons.Outlined.AccountBalanceWallet
    }
}
