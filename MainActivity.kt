package com.example.mindspark
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.*
import com.example.mindspark.auth.PersonalizeScreen
import com.example.mindspark.community.communityNavGraph
import com.example.mindspark.consultation.consultationNavGraph
import com.example.mindspark.data.CommunityRepository
import com.example.mindspark.data.ProfileRepository
import com.example.mindspark.data.ProfileRow
import com.example.mindspark.habit.habitNavGraph
import com.example.mindspark.mood.moodNavGraph
import com.example.mindspark.stress.stressNavGraph
import com.example.mindspark.video.videoNavGraph
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Main container of the app after login
 * It keeps the bottom navigation bar fixed at the bottom and shows the
 * page that matches the selected tab in the area above it.
 */
@Composable
fun MainScreen() {
    //Controls navigation between pages and remembers the current page
    val navController = rememberNavController()
    //Route of the page currently shown, used to highlight the selected page
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    Scaffold(
        //Bottom navigation bar, always visible
        bottomBar = {
            NavigationBar{
                bottomNavItems.forEach{ item ->
                    NavigationBarItem(
                        //Keep the Profile tab highlighted while editing details
                        selected = currentRoute == item.route ||
                                (item.route == BottomNavItem.Profile.route && currentRoute == "edit_details"),
                        onClick = {
                            navController.navigate(item.route) {
                                //Standard options so that switching tabs does not stack up duplicate pages and keeps each tab's state
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = false
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ){
            padding ->
        //Content area: shows the page that matches the current route
        NavHost(
            navController = navController,
            startDestination = BottomNavItem.Home.route, //first page when the app opens
            modifier = Modifier.padding(padding) //keeps content above the bottom
        ) {
            //Bottom bar pages
            composable(BottomNavItem.Home.route) {
                HomeScreen(onNavigate = { route -> navController.navigate(route) })
            }

            composable(BottomNavItem.Profile.route) {
                val scope = rememberCoroutineScope()
                var profile by remember { mutableStateOf<ProfileRow?>(null) }
                var friends by remember { mutableStateOf(0) }
                var communities by remember { mutableStateOf(0) }
                var loaded by remember { mutableStateOf(false) }

                //Loads the real details every time the Profile page opens
                LaunchedEffect(Unit) {
                    profile = ProfileRepository.getMyProfile()
                    friends = ProfileRepository.friendsCount()
                    communities = CommunityRepository.communitiesCount()
                    loaded = true
                }

                if (loaded) {
                    val thisYear = Calendar.getInstance().get(Calendar.YEAR)
                    ProfileScreen(
                        userName = profile?.username ?: "Student",
                        friendsCount = friends,
                        communitiesCount = communities,
                        ageText = profile?.birthYear?.let { (thisYear - it).toString() },
                        state = profile?.state,
                        goals = profile?.goals ?: emptyList(),
                        onEditDetails = { navController.navigate("edit_details") },
                        onNameChange = { scope.launch { ProfileRepository.updateUsername(it) } }
                    )
                }
            }

            //Edit age / state / goals (same screen as the first-time setup)
            composable("edit_details") {
                val scope = rememberCoroutineScope()
                var profile by remember { mutableStateOf<ProfileRow?>(null) }
                var loaded by remember { mutableStateOf(false) }
                var isLoading by remember { mutableStateOf(false) }
                var error by remember { mutableStateOf<String?>(null) }

                LaunchedEffect(Unit) {
                    profile = ProfileRepository.getMyProfile()
                    loaded = true
                }

                if (loaded) {
                    PersonalizeScreen(
                        initialGoals = profile?.goals ?: emptyList(),
                        initialBirthYear = profile?.birthYear,
                        initialState = profile?.state ?: "",
                        isEditing = true,
                        isLoading = isLoading,
                        error = error,
                        onComplete = { goals, birthYear, state ->
                            scope.launch {
                                isLoading = true
                                error = null
                                ProfileRepository.save(goals, birthYear, state).fold(
                                    onSuccess = { navController.popBackStack() },
                                    onFailure = { error = it.message ?: "Could not save" }
                                )
                                isLoading = false
                            }
                        },
                        onSkip = { navController.popBackStack() }
                    )
                }
            }

            composable(BottomNavItem.Support.route) {
                PlaceholderScreen("Support")
            }

            // Module screens: each teammate edits only their own graph file
            stressNavGraph(navController)
            habitNavGraph(navController)
            moodNavGraph(navController)
            consultationNavGraph(navController)
            videoNavGraph(navController)
            communityNavGraph(navController)
        }
    }
}
//Temporary empty page that only shows the page name, until the real screen is built
@Composable
fun PlaceholderScreen(name: String){
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center){
        Text(name)
    }

}
