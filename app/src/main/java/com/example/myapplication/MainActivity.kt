package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import java.time.LocalDate
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }
            val appPreferences by remember(context) {
                AppPreferencesRepository.observe(context)
            }.collectAsState(initial = AppUiPreferences())
            val isDarkMode = appPreferences.isDarkMode
            val today = remember { LocalDate.now().toString() }

            MyApplicationTheme(darkTheme = isDarkMode, dynamicColor = false) {
                val auth = remember { FirebaseAuth.getInstance() }
                var currentUser by remember { mutableStateOf(auth.currentUser) }
                var forceQuoteAfterAuth by rememberSaveable { mutableStateOf(false) }
                var showQuoteSlider by rememberSaveable(currentUser?.uid) {
                    mutableStateOf(false)
                }

                LaunchedEffect(currentUser?.uid, appPreferences.lastSeenQuoteDate, forceQuoteAfterAuth) {
                    showQuoteSlider = currentUser != null && (
                        forceQuoteAfterAuth || appPreferences.lastSeenQuoteDate != today
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = if (isDarkMode) {
                                    listOf(Color(0xFF050816), Color(0xFF1A2238))
                                } else {
                                    listOf(Color(0xFF1A237E), Color(0xFF3F51B5))
                                }
                            )
                        )
                ) {
                    if (currentUser != null) {
                        if (showQuoteSlider) {
                                DailyQuoteSliderScreen(
                                userName = currentUser!!.displayNameOrFallback(),
                                isDarkMode = isDarkMode,
                                onContinue = {
                                    showQuoteSlider = false
                                    forceQuoteAfterAuth = false
                                    scope.launch {
                                        AppPreferencesRepository.setLastSeenQuoteDate(context, today)
                                    }
                                }
                            )
                        } else {
                            HomeScreen(
                                currentUser = currentUser!!,
                                isDarkMode = isDarkMode,
                                onDarkModeChange = { enabled ->
                                    scope.launch {
                                        AppPreferencesRepository.setDarkMode(context, enabled)
                                    }
                                },
                                onLogout = {
                                    scope.launch {
                                        runCatching {
                                            credentialManager.clearCredentialState(ClearCredentialStateRequest())
                                        }
                                        auth.signOut()
                                        currentUser = null
                                        forceQuoteAfterAuth = false
                                        showQuoteSlider = false
                                    }
                                }
                            )
                        }
                    } else {
                        LoginScreen(
                            isDarkMode = isDarkMode,
                            onAuthSuccess = { user ->
                                currentUser = user
                                forceQuoteAfterAuth = true
                                showQuoteSlider = true
                            }
                        )
                    }
                }
            }
        }
    }
}

fun FirebaseUser.displayNameOrFallback(): String {
    val name = displayName?.trim()
    if (!name.isNullOrEmpty()) return name

    val emailPrefix = email
        ?.substringBefore("@")
        ?.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    return emailPrefix?.takeIf { it.isNotBlank() } ?: "Learner"
}
