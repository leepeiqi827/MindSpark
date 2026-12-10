package com.example.mindspark.consultation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/** All routes of the Stress Assessment module. Add more pages here when needed. */
fun NavGraphBuilder.consultationNavGraph(navController: NavController) {
    composable("consultation") {
        ConsultationFlow(onBack = { navController.popBackStack() })
    }
    // Example: composable("stress_history") { StressHistoryScreen() }
}
