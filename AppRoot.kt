package com.example.mindspark.auth
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindspark.R
import com.example.mindspark.data.AuthRepository
import androidx.compose.foundation.clickable
import kotlinx.coroutines.launch
import androidx.compose.material.icons.automirrored.filled.ArrowBack

private val HeaderTeal = Color(0xFF5FC9BF)
private val MintLight = Color(0xFFCFF1EC)
private val DarkTeal = Color(0xFF0F6B72)
private val ButtonBlue = Color(0xFF45AFC4)

/**
 * Login page (Figma "Log in").
 *
 * @param selectedRole the card the user tapped on the startup screen ("Student" or "Counsellor")
 * @param onLoginSuccess called with the account's real role ("Student" or "Counsellor")
 * @param onRegister called when the user taps Sign up
 */
@Composable
fun LoginScreen(
    selectedRole: String = "Student",
    onLoginSuccess: (role: String) -> Unit,
    onRegister: () -> Unit,
    onForgotPassword: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
    ) {
        // ----- Teal header with wave -----
        Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // light mint wave (behind)
                val mint = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.85f)
                    cubicTo(w * 0.75f, h * 0.65f, w * 0.35f, h * 1.05f, 0f, h * 0.82f)
                    close()
                }
                drawPath(mint, MintLight)

                // teal wave (front)
                val teal = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.72f)
                    cubicTo(w * 0.75f, h * 0.55f, w * 0.35f, h * 0.95f, 0f, h * 0.70f)
                    close()
                }
                drawPath(teal, HeaderTeal)
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(R.drawable.mindspark_logo),
                    contentDescription = "MindSpark logo",
                    modifier = Modifier.size(110.dp)
                )
                Text(
                    text = "MINDSPARK",
                    color = Color.White,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 4.dp, top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

        }

        // ----- Form -----
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; error = null },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Email Address") },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; error = null },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Password") },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                trailingIcon = {
                    TextButton(onClick = { showPassword = !showPassword }) {
                        Text(if (showPassword) "Hide" else "Show", fontSize = 12.sp)
                    }
                },
                visualTransformation =
                    if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )

            Text(
                text = "Forgot Password?",
                color = DarkTeal,
                fontSize = 12.sp,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 8.dp)
                    .clickable { onForgotPassword() }
            )

            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    if (email.isBlank() || password.isBlank()) {
                        error = "Please enter your email and password"
                    } else {
                        scope.launch {
                            isLoading = true
                            error = null
                            AuthRepository.signIn(email.trim(), password, selectedRole).fold(
                                onSuccess = { actualRole ->
                                    if (actualRole.equals(selectedRole, ignoreCase = true)) {
                                        onLoginSuccess(actualRole)
                                    } else {
                                        // Right password, but the wrong role card was chosen
                                        val label =
                                            if (actualRole == "Counsellor") "Counselor" else "Student"
                                        error = "This is a $label account. " +
                                                "Please go back and choose $label."
                                        AuthRepository.signOut()
                                    }
                                },
                                onFailure = { error = it.message ?: "Login failed" }
                            )
                            isLoading = false
                        }
                    }
                },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ButtonBlue)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("LOG IN", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Don't have an account?",
                color = DarkTeal,
                fontSize = 12.sp,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .align(Alignment.Start)
                    .clickable { onRegister() }
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onRegister,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, ButtonBlue)
            ) {
                Text("SIGN UP", color = ButtonBlue, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun LoginScreenPreview() {
    LoginScreen(onLoginSuccess = {}, onRegister = {})
}
