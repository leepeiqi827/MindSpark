package com.example.mindspark.community

import android.net.Uri
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.mindspark.AddFriendsRoute
import com.example.mindspark.ChatDmRoute
import com.example.mindspark.ChatRoomRoute
import com.example.mindspark.CommunityRoute
import com.example.mindspark.OtherUserProfileRoute

/** All routes of the Community module. Add more pages here when needed. */
fun NavGraphBuilder.communityNavGraph(navController: NavController) {
    // Friends + requests + community chats (opens from the Community tab)
    composable("community") {
        CommunityRoute(
            onBack = { navController.popBackStack() },
            onAddFriends = { navController.navigate("add_friends") },
            onMessage = { id, name -> navController.navigate("chat_dm/$id/${Uri.encode(name)}") },
            onJoinRoom = { id, title -> navController.navigate("chat_room/$id/${Uri.encode(title)}") },
            onOpenProfile = { id -> navController.navigate("user_profile/$id") },
        )
    }

    composable("add_friends") {
        AddFriendsRoute(
            onBack = { navController.popBackStack() },
            onProfile = { user -> navController.navigate("user_profile/${user.id}") }
        )
    }

    composable(
        route = "user_profile/{userId}",
        arguments = listOf(navArgument("userId") { type = NavType.StringType })
    ) { entry ->
        OtherUserProfileRoute(
            userId = entry.arguments?.getString("userId") ?: "",
            onBack = { navController.popBackStack() },
            onMessage = { id, name -> navController.navigate("chat_dm/$id/${Uri.encode(name)}") }
        )
    }
    // Community room chat
    composable(
        route = "chat_room/{roomId}/{title}",
        arguments = listOf(
            navArgument("roomId") { type = NavType.StringType },
            navArgument("title") { type = NavType.StringType }
        )
    ) { entry ->
        ChatRoomRoute(
            roomId = entry.arguments?.getString("roomId") ?: "",
            title = entry.arguments?.getString("title") ?: "Chat",
            onBack = { navController.popBackStack() }
        )
    }

    // Private chat with a friend
    composable(
        route = "chat_dm/{friendId}/{name}",
        arguments = listOf(
            navArgument("friendId") { type = NavType.StringType },
            navArgument("name") { type = NavType.StringType }
        )
    ) { entry ->
        ChatDmRoute(
            friendId = entry.arguments?.getString("friendId") ?: "",
            friendName = entry.arguments?.getString("name") ?: "Chat",
            onBack = { navController.popBackStack() }
        )
    }
}
