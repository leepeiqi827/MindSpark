package com.example.mindspark.video

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

/** All routes of the Relaxation Video module. */
fun NavGraphBuilder.videoNavGraph(navController: NavController) {
    // Full list with search + filter ("See All" on the home screen)
    composable("video") {
        VideoScreen(
            onBack = { navController.popBackStack() },
            onPlay = { navController.navigate("video_play/${it.id}") }
        )
    }

    // Now Playing ("Watch Video" on the home screen goes straight here)
    composable(
        route = "video_play/{videoId}",
        arguments = listOf(navArgument("videoId") { type = NavType.StringType })
    ) { entry ->
        NowPlayingScreen(
            videoId = entry.arguments?.getString("videoId") ?: "",
            onBack = { navController.popBackStack() },
            // picking a video from "What's Next?" replaces this page, so Back doesn't pile up
            onPlay = { video ->
                navController.navigate("video_play/${video.id}") {
                    popUpTo("video_play/{videoId}") { inclusive = true }
                }
            }
        )
    }
}
