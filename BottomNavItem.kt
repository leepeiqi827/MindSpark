package com.example.mindspark.student
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Describes one tab in the bottom navigation bar
 *
 * @param route internal name of the page, used when navigating (e.g. "home")
 * @param label text shown under the icon
 * @param icon icon shown in the bar
 */
sealed class BottomNavItem(val route: String, val label: String,val icon: ImageVector) {
    object Home: BottomNavItem("home", "Home", Icons.Default.Home)
    object Community: BottomNavItem("community", "Community", Icons.Default.Group)
    object Support : BottomNavItem("support", "Support", Icons.Default.ChatBubble)
    object Habits: BottomNavItem("habit", "Habits", Icons.Default.Checklist)
    object Profile: BottomNavItem("profile", "Profile", Icons.Default.Person)
}

//The tabs in the order they appear in the bottom bar
val bottomNavItems = listOf(BottomNavItem.Home, BottomNavItem.Community, BottomNavItem.Support, BottomNavItem.Habits, BottomNavItem.Profile)
