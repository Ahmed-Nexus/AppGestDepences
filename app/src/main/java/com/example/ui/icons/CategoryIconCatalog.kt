package com.example.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object CategoryIconCatalog {

    val allIcons: List<CategoryIconOption> = listOf(
        CategoryIconOption("groceries", "Groceries", Icons.Rounded.LocalGroceryStore),
        CategoryIconOption("dining", "Dining", Icons.Rounded.Restaurant),
        CategoryIconOption("coffee", "Coffee", Icons.Rounded.Coffee),
        CategoryIconOption("transport", "Transport", Icons.Rounded.DirectionsCar),
        CategoryIconOption("housing", "Housing", Icons.Rounded.Home),
        CategoryIconOption("utilities", "Utilities", Icons.Rounded.Bolt),
        CategoryIconOption("health", "Health", Icons.Rounded.MedicalServices),
        CategoryIconOption("fitness", "Fitness", Icons.Rounded.FitnessCenter),
        CategoryIconOption("shopping", "Shopping", Icons.Rounded.ShoppingBag),
        CategoryIconOption("entertainment", "Fun", Icons.Rounded.Movie),
        CategoryIconOption("subscriptions", "Subs", Icons.Rounded.Subscriptions),
        CategoryIconOption("travel", "Travel", Icons.Rounded.Flight),
        CategoryIconOption("education", "Study", Icons.Rounded.School),
        CategoryIconOption("pets", "Pets", Icons.Rounded.Pets),
        CategoryIconOption("gifts", "Gifts", Icons.Rounded.CardGiftcard),
        CategoryIconOption("finance", "Bank", Icons.Rounded.AccountBalance),
        CategoryIconOption("lifestyle", "Personal", Icons.Rounded.AutoAwesome),
        CategoryIconOption("receipt", "Other", Icons.Rounded.ReceiptLong)
    )

    val colorSwatches: List<Long> = listOf(
        0xFF0F766EL, // Deep Teal
        0xFF0E6245L, // Pine Emerald
        0xFF059669L, // Vivid Mint
        0xFF0891B2L, // Cyan
        0xFF2563EBL, // Cobalt
        0xFF4F46E5L, // Indigo
        0xFF7C3AEDL, // Violet
        0xFFDB2777L, // Rose Pink
        0xFFE11D48L, // Crimson
        0xFFD97706L, // Amber
        0xFFEA580CL, // Burnt Orange
        0xFF475569L  // Slate
    )

    fun resolve(key: String): ImageVector =
        allIcons.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.ReceiptLong
}
