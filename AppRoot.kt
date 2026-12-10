package com.example.mindspark

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.mindspark.auth.ForgotPasswordScreen
import com.example.mindspark.auth.LoginScreen
import com.example.mindspark.auth.RegisterScreen
import com.example.mindspark.auth.ROLE_COUNSELLOR
import com.example.mindspark.auth.ROLE_STUDENT
import com.example.mindspark.auth.StartupScreen
import com.example.mindspark.counsellor.CounsellorMainScreen
import com.example.mindspark.data.AuthRepository
import kotlinx.coroutines.launch
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.mindspark.data.ProfileRepository
import com.example.mindspark.screen.MainScreen

/**
 * Top-level navigation of the whole app.
 *
 * Flow:  startup (pick role) -> login/{role} -> student OR counsellor home
 *                            -> register/{role} -> back to login/{role}
 */

val LocalLogout = staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
fun AppRoot() {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    CompositionLocalProvider(
        LocalLogout provides {
            scope.launch {
                ProfileRepository.signOut()
                navController.navigate("startup") {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            }
        }
    )

    {NavHost(
        navController = navController,
        startDestination = "startup"
    ) {
        // ----- 1. Role selection -----
        composable("startup") {
            StartupScreen(
                onSelectCounselor = { navController.navigate("login/$ROLE_COUNSELLOR") },
                onSelectStudent = { navController.navigate("login/$ROLE_STUDENT") },
                onCreateAccount = { role -> navController.navigate("register/$role") }
            )
        }

        // ----- 2. Login (checks the account's real role against the card that was tapped) -----
        composable(
            route = "login/{role}",
            arguments = listOf(navArgument("role") { type = NavType.StringType })
        ) { backStackEntry ->
            val selectedRole = backStackEntry.arguments?.getString("role") ?: ROLE_STUDENT

            LoginScreen(
                selectedRole = selectedRole,
                onBack = { navController.popBackStack() },
                onLoginSuccess = { role ->
                    // Go to the student or counsellor side and clear everything before it
                    val destination = if (role == "Counsellor") "counsellor" else "student"
                    navController.navigate(destination) {
                        popUpTo("startup") { inclusive = true }
                    }
                },
                onRegister = { navController.navigate("register/$selectedRole") },
                onForgotPassword = { navController.navigate("forgot") }
            )
        }

        // ----- 3. Register (creates the account with the chosen role) -----
        composable(
            route = "register/{role}",
            arguments = listOf(navArgument("role") { type = NavType.StringType })
        ) { backStackEntry ->
            val selectedRole = backStackEntry.arguments?.getString("role") ?: ROLE_STUDENT
            val scope = rememberCoroutineScope()
            var isLoading by remember { mutableStateOf(false) }
            var serverError by remember { mutableStateOf<String?>(null) }

            RegisterScreen(
                isLoading = isLoading,
                serverError = serverError,
                // "LOG IN" / "Already have an account?" -> login page for the same role
                onLogin = {
                    navController.navigate("login/$selectedRole") {
                        popUpTo("startup")
                    }
                },
                onSignUp = { username, email, password ->
                    scope.launch {
                        isLoading = true
                        serverError = null
                        AuthRepository.signUp(username, email, password, selectedRole).fold(
                            onSuccess = {
                                // Account created -> send them to log in
                                navController.navigate("login/$selectedRole") {
                                    popUpTo("startup")
                                }
                            },
                            onFailure = { serverError = it.message ?: "Sign up failed" }
                        )
                        isLoading = false
                    }
                }
            )
        }

        // ----- Forgot password (email -> code -> new password), then back to login -----
        composable("forgot") {
            ForgotPasswordScreen(
                onBack = { navController.popBackStack() },
                onDone = { navController.popBackStack() }
            )
        }

        // ----- 4. The two home areas -----
        composable("student") { MainScreen() }
        composable("counsellor") { CounsellorMainScreen() }
    }
}

}
