package com.example.mindspark.mood

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mindspark.MoodTrackerScreen

/** All routes of the Stress Assessment module. Add more pages here when needed. */
fun NavGraphBuilder.moodNavGraph(navController: NavController) {
    composable("mood") {
        MoodTrackerScreen(onBack = { navController.popBackStack() })
    }
    // Example: composable("stress_history") { StressHistoryScreen() }
}
