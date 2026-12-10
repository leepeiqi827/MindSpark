/*
* Author: Lee Pei Qi
* Counsellor bottom navigation tabs
*/
package com.example.mindspark.counsellor

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Describes one tab in the counsellor bottom navigation bar
 *
 * @param route internal name of the page, used when navigating
 * @param label text shown under the icon
 * @param icon icon shown in the bar
 */
sealed class CounsellorNavItem(val route: String,val label: String, val icon: ImageVector){
    object Home: CounsellorNavItem("home", "Home", Icons.Default.Home)
    object Schedule: CounsellorNavItem("schedule", "Schedule", Icons.Default.Schedule)
    object Video: CounsellorNavItem("video", "Video", Icons.Default.Videocam)
    object Student: CounsellorNavItem("student", "Students", Icons.Default.Groups)
    object Profile: CounsellorNavItem("profile", "Profile", Icons.Default.Person)
}

//The tabs in the order they appear in the bottom bar
val counsellorNavItems = listOf(CounsellorNavItem.Home, CounsellorNavItem.Schedule, CounsellorNavItem.Video, CounsellorNavItem.Student, CounsellorNavItem.Profile)
