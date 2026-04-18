package com.example.myapplication

import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest

private enum class AuthMode {
    Login,
    SignUp
}

@Composable
fun LoginScreen(
    isDarkMode: Boolean = false,
    onAuthSuccess: (FirebaseUser) -> Unit,
    modifier: Modifier = Modifier
) {
    var authMode by remember { mutableStateOf(AuthMode.Login) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val auth = remember { FirebaseAuth.getInstance() }
    val textColor = if (isDarkMode) Color(0xFFF6F8FC) else Color(0xFF111827)
    val subTextColor = if (isDarkMode) Color(0xFF98A2B3) else Color(0xFF667085)
    val pageColor = if (isDarkMode) Color(0xFF0E1420) else Color(0xFFF5F7FB)
    val cardColor = if (isDarkMode) Color(0xFF151D2B) else Color.White
    val fieldColor = if (isDarkMode) Color(0xFF1B2535) else Color(0xFFF8FAFC)
    val accent = Color(0xFF2563EB)
    val accentSoft = accent.copy(alpha = if (isDarkMode) 0.18f else 0.10f)
    val borderColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFD8E2F0)
    val titleText = if (authMode == AuthMode.Login) "Welcome back" else "Create your account"
    val subtitleText = if (authMode == AuthMode.Login) {
        "Sign in to continue your learning journey."
    } else {
        "Create an account to start learning with confidence."
    }

    fun clearMessages() {
        errorMessage = null
        infoMessage = null
    }

    fun validateForm(): String? {
        if (authMode == AuthMode.SignUp && name.trim().length < 3) {
            return "Please enter your full name."
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            return "Please enter a valid email address."
        }
        if (password.length < 6) {
            return "Password must be at least 6 characters."
        }
        if (authMode == AuthMode.SignUp && password != confirmPassword) {
            return "Passwords do not match."
        }
        return null
    }

    fun sendPasswordReset() {
        val trimmedEmail = email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            errorMessage = "Enter a valid email address to reset your password."
            infoMessage = null
            return
        }

        isLoading = true
        clearMessages()
        auth.sendPasswordResetEmail(trimmedEmail)
            .addOnCompleteListener { task ->
                isLoading = false
                if (task.isSuccessful) {
                    infoMessage = "A password reset link has been sent to $trimmedEmail."
                } else {
                    errorMessage = mapEmailAuthError(task.exception, isSignup = false)
                }
            }
    }

    fun finishAuth(user: FirebaseUser, successMessage: String) {
        Toast.makeText(context, successMessage, Toast.LENGTH_SHORT).show()
        clearMessages()
        onAuthSuccess(user)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageColor)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AuthHeader(
            title = titleText,
            subtitle = subtitleText,
            isDarkMode = isDarkMode,
            textColor = textColor,
            subTextColor = subTextColor,
            accentSoft = accentSoft
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                AuthModeSwitch(
                    authMode = authMode,
                    onModeChange = { mode ->
                        authMode = mode
                        clearMessages()
                    },
                    accent = accent,
                    textColor = textColor,
                    subTextColor = subTextColor,
                    backgroundColor = if (isDarkMode) Color(0xFF101724) else Color(0xFFF1F5F9),
                    activeTextColor = Color.White
                )

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = titleText,
                    color = textColor,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = subtitleText,
                    color = subTextColor,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(22.dp))

                if (authMode == AuthMode.SignUp) {
                    SimpleAuthField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Full name",
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        textColor = textColor,
                        fieldColor = fieldColor,
                        accent = accent,
                        borderColor = borderColor
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                SimpleAuthField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Email address",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    textColor = textColor,
                    fieldColor = fieldColor,
                    accent = accent,
                    borderColor = borderColor
                )

                Spacer(modifier = Modifier.height(14.dp))

                SimpleAuthField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Password",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = subTextColor
                            )
                        }
                    },
                    textColor = textColor,
                    fieldColor = fieldColor,
                    accent = accent,
                    borderColor = borderColor
                )

                if (authMode == AuthMode.SignUp) {
                    Spacer(modifier = Modifier.height(14.dp))
                    SimpleAuthField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = "Confirm password",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                Icon(
                                    imageVector = if (confirmPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (confirmPasswordVisible) "Hide password" else "Show password",
                                    tint = subTextColor
                                )
                            }
                        },
                        textColor = textColor,
                        fieldColor = fieldColor,
                        accent = accent,
                        borderColor = borderColor
                    )
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    AuthTextMessage(
                        text = errorMessage!!,
                        color = Color(0xFFB42318),
                        backgroundColor = Color(0xFFFEE4E2).copy(alpha = if (isDarkMode) 0.16f else 1f)
                    )
                }

                if (infoMessage != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    AuthTextMessage(
                        text = infoMessage!!,
                        color = accent,
                        backgroundColor = accentSoft
                    )
                }

                if (authMode == AuthMode.Login) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { sendPasswordReset() },
                            enabled = !isLoading,
                            contentPadding = ButtonDefaults.TextButtonContentPadding
                        ) {
                            Text("Forgot password?", color = accent, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        val validationError = validateForm()
                        if (validationError != null) {
                            errorMessage = validationError
                            infoMessage = null
                            return@Button
                        }

                        isLoading = true
                        clearMessages()

                        if (authMode == AuthMode.Login) {
                            auth.signInWithEmailAndPassword(email.trim(), password)
                                .addOnCompleteListener { task ->
                                    isLoading = false
                                    if (task.isSuccessful) {
                                        val user = task.result.user
                                        if (user == null) {
                                            errorMessage = "Unable to load your account."
                                        } else {
                                            finishAuth(user, "Login successful")
                                        }
                                    } else {
                                        errorMessage = mapEmailAuthError(task.exception, isSignup = false)
                                    }
                                }
                        } else {
                            auth.createUserWithEmailAndPassword(email.trim(), password)
                                .addOnCompleteListener { task ->
                                    if (!task.isSuccessful) {
                                        isLoading = false
                                        errorMessage = mapEmailAuthError(task.exception, isSignup = true)
                                        return@addOnCompleteListener
                                    }

                                    val user = task.result.user
                                    if (user == null) {
                                        isLoading = false
                                        errorMessage = "Account created, but profile data could not be loaded."
                                        return@addOnCompleteListener
                                    }

                                    val profileUpdates = UserProfileChangeRequest.Builder()
                                        .setDisplayName(name.trim())
                                        .build()

                                    user.updateProfile(profileUpdates)
                                        .addOnCompleteListener { profileTask ->
                                            isLoading = false
                                            if (!profileTask.isSuccessful) {
                                                errorMessage = profileTask.exception?.localizedMessage
                                                    ?: "Account created, but your profile name could not be saved."
                                            } else {
                                                finishAuth(user, "Account created successfully")
                                            }
                                        }
                                }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        disabledContainerColor = accent.copy(alpha = 0.55f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (authMode == AuthMode.Login) "Log In" else "Create Account",
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            fontSize = 15.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (authMode == AuthMode.Login) {
                            "Do not have an account?"
                        } else {
                            "Already have an account?"
                        },
                        color = subTextColor,
                        fontSize = 14.sp
                    )
                    TextButton(
                        onClick = {
                            authMode = if (authMode == AuthMode.Login) AuthMode.SignUp else AuthMode.Login
                            clearMessages()
                            password = ""
                            confirmPassword = ""
                        }
                    ) {
                        Text(
                            text = if (authMode == AuthMode.Login) "Sign Up" else "Log In",
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthHeader(
    title: String,
    subtitle: String,
    isDarkMode: Boolean,
    textColor: Color,
    subTextColor: Color,
    accentSoft: Color
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .background(accentSoft, CircleShape)
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isDarkMode) Color(0xFF162033) else Color.White,
                        RoundedCornerShape(22.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0),
                        shape = RoundedCornerShape(22.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "App logo",
                    modifier = Modifier.size(34.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Education Hub",
            color = textColor,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = title,
            color = textColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = subtitle,
            color = subTextColor,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AuthModeSwitch(
    authMode: AuthMode,
    onModeChange: (AuthMode) -> Unit,
    accent: Color,
    textColor: Color,
    subTextColor: Color,
    backgroundColor: Color,
    activeTextColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor, RoundedCornerShape(16.dp))
            .padding(4.dp)
    ) {
        AuthModeChip(
            text = "Login",
            selected = authMode == AuthMode.Login,
            onClick = { onModeChange(AuthMode.Login) },
            modifier = Modifier.weight(1f),
            accent = accent,
            selectedTextColor = activeTextColor,
            unselectedTextColor = subTextColor
        )
        Spacer(modifier = Modifier.width(8.dp))
        AuthModeChip(
            text = "Sign Up",
            selected = authMode == AuthMode.SignUp,
            onClick = { onModeChange(AuthMode.SignUp) },
            modifier = Modifier.weight(1f),
            accent = accent,
            selectedTextColor = activeTextColor,
            unselectedTextColor = subTextColor
        )
    }
}

@Composable
private fun AuthModeChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color,
    selectedTextColor: Color,
    unselectedTextColor: Color
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) accent else Color.Transparent,
            contentColor = if (selected) selectedTextColor else unselectedTextColor
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = if (selected) 0.dp else 0.dp)
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun SimpleAuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    textColor: Color,
    fieldColor: Color,
    accent: Color,
    borderColor: Color
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = textColor,
            unfocusedTextColor = textColor,
            focusedContainerColor = fieldColor,
            unfocusedContainerColor = fieldColor,
            focusedBorderColor = accent,
            unfocusedBorderColor = borderColor,
            focusedLabelColor = accent,
            unfocusedLabelColor = Color(0xFF8B95A7),
            focusedLeadingIconColor = accent,
            unfocusedLeadingIconColor = Color(0xFF8B95A7),
            focusedTrailingIconColor = accent,
            unfocusedTrailingIconColor = Color(0xFF8B95A7),
            cursorColor = accent
        )
    )
}

@Composable
private fun AuthTextMessage(
    text: String,
    color: Color,
    backgroundColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            color = color,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
    }
}

private fun mapEmailAuthError(exception: Exception?, isSignup: Boolean): String {
    val code = (exception as? FirebaseAuthException)?.errorCode
    return when (code) {
        "ERROR_OPERATION_NOT_ALLOWED" -> if (isSignup) {
            "Email sign up is not enabled in Firebase yet."
        } else {
            "Email sign in is not enabled in Firebase yet."
        }
        "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
        "ERROR_USER_NOT_FOUND" -> "No account was found for this email address."
        "ERROR_WRONG_PASSWORD" -> "The password is incorrect."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "This email is already registered."
        "ERROR_WEAK_PASSWORD" -> "Password must be at least 6 characters."
        "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please try again later."
        else -> exception?.localizedMessage ?: if (isSignup) "Unable to create your account." else "Unable to log in."
    }
}
