/*
* Author: Lee Pei Qi
* Counsellor main container: bottom navigation and NavHost
*/
package com.example.mindspark.counsellor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.mindspark.PlaceholderScreen

/**
 * Main container for counsellors after login.
 * Keeps the bottom navigation bar fixed at the bottom and shows the page
 * that matches the selected tab in the area above it.
 */
@Composable
fun CounsellorMainScreen(){
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    //Switch to another tab without stacking up duplicate pages
    val goToTab: (String) -> Unit = { route ->
        navController.navigate(route){
            popUpTo(navController.graph.startDestinationId){ saveState = true}
            launchSingleTop = true
            restoreState = true
        }
    }
    Scaffold(
        bottomBar ={
            NavigationBar(containerColor = Color.White){
                counsellorNavItems.forEach{ item ->
                    NavigationBarItem(
                        selected = currentRoute == item.route,
                        onClick = { goToTab(item.route) },
                        icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                        label = { Text(text = item.label, fontSize = 9.sp) }
                    )
                }
            }
        }
    ){ padding ->
        NavHost(
            navController = navController,
            startDestination = CounsellorNavItem.Home.route,
            modifier = Modifier.padding(padding)
        ){
            composable(CounsellorNavItem.Home.route){
                CounsellorHomeScreen(
                    onNavigate = goToTab,
                    //"Review" on a risk alert opens the Students tab (high-risk list)
                    onOpenHighRisk = { goToTab(CounsellorNavItem.Student.route) }
                )
            }
            composable(CounsellorNavItem.Student.route){
                CounsellorHighRiskScreen()
            }
            //TODO: replace these placeholders with the real pages
            composable(CounsellorNavItem.Schedule.route){ PlaceholderScreen("Schedule") }
            composable(CounsellorNavItem.Video.route){ CounsellorVideoScreen(onBack = { goToTab(CounsellorNavItem.Home.route) }) }
            composable(CounsellorNavItem.Profile.route){ CounsellorProfileScreen() }
        }


    }
}
