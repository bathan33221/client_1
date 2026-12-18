package com.safi.business.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safi.business.BuildConfig
import com.safi.business.data.ApiClient
import com.safi.business.data.LoginRequest
import com.safi.business.data.MeResponse
import com.safi.business.data.RegisterRequest
import com.safi.business.data.SessionManager
import com.safi.business.ui.components.SafiCard
import com.safi.business.ui.components.SafiErrorBanner
import com.safi.business.ui.components.SafiPrimaryButton
import com.safi.business.ui.components.SafiSecondaryButton
import com.safi.business.ui.components.SafiStatusPill
import com.safi.business.ui.components.ThemeToggleButton
import com.safi.business.ui.theme.SafiThemeTokens
import kotlinx.coroutines.launch

@Composable
private fun SplitShieldLogo(modifier: Modifier = Modifier) {
    val red = Color(0xFFE11D2E)
    val blue = Color(0xFF1E40AF)
    val lightBlue = Color(0xFF2563EB)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        // Left Red Half
        val leftPath = Path().apply {
            moveTo(cx, 0f)
            lineTo(w * 0.1f, h * 0.16f)
            lineTo(w * 0.1f, h * 0.48f)
            cubicTo(w * 0.1f, h * 0.76f, cx * 0.65f, h * 0.9f, cx, h)
            close()
        }
        drawPath(leftPath, color = red)

        // Right Blue Half
        val rightPath = Path().apply {
            moveTo(cx, 0f)
            lineTo(w * 0.9f, h * 0.16f)
            lineTo(w * 0.9f, h * 0.48f)
            cubicTo(w * 0.9f, h * 0.76f, cx + cx * 0.35f, h * 0.9f, cx, h)
            close()
        }
        drawPath(
            rightPath,
            brush = Brush.verticalGradient(listOf(lightBlue, blue))
        )
    }
}

@Composable
fun AuthScreen(
    session: SessionManager,
    onAuthenticated: (MeResponse) -> Unit
) {
    val colors = SafiThemeTokens.colors
    var isLogin by remember { mutableStateOf(true) }
    var fullNameInput by remember { mutableStateOf("") }
    var usernameInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    fun submitAuth() {
        errorMessage = null
        val cleanUser = usernameInput.trim()
        val cleanName = fullNameInput.trim()

        if (!isLogin && cleanName.length < 2) {
            errorMessage = "Please enter your full name (minimum 2 characters)."
            return
        }
        if (cleanUser.length < 3) {
            errorMessage = "Username must be at least 3 characters."
            return
        }
        if (passwordInput.length < 4) {
            errorMessage = "Password must be at least 4 characters."
            return
        }
        if (!ApiClient.isNetworkAvailable(context)) {
            errorMessage = "No internet connection. Please check your network and retry."
            return
        }

        focusManager.clearFocus()
        loading = true
        scope.launch {
            try {
                val api = ApiClient.build(session)
                val authRes = if (isLogin) {
                    api.login(LoginRequest(cleanUser, passwordInput))
                } else {
                    api.register(RegisterRequest(cleanName, cleanUser, passwordInput))
                }
                session.token = authRes.token
                val me = api.getMe()
                Toast.makeText(context, "Welcome, ${me.firstName}!", Toast.LENGTH_SHORT).show()
                onAuthenticated(me)
            } catch (e: Exception) {
                errorMessage = ApiClient.parseError(e)
            } finally {
                loading = false
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.bgCanvas
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Top-Left Red Swoosh Wave (Pure Canvas - 0% memory/server overhead)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .align(Alignment.TopCenter)
            ) {
                val redWave = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width * 0.62f, 0f)
                    cubicTo(
                        size.width * 0.35f, size.height * 0.45f,
                        size.width * 0.12f, size.height * 0.65f,
                        0f, size.height * 0.92f
                    )
                    close()
                }
                drawPath(redWave, color = Color(0xFFE11D2E))
            }

            // Bottom Red + Royal Blue Wave Accent
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .align(Alignment.BottomCenter)
            ) {
                val redBack = Path().apply {
                    moveTo(0f, size.height * 0.65f)
                    cubicTo(
                        size.width * 0.25f, size.height * 0.20f,
                        size.width * 0.55f, size.height * 0.72f,
                        size.width, size.height * 0.18f
                    )
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(redBack, color = Color(0xFFE11D2E))

                val blueFront = Path().apply {
                    moveTo(0f, size.height * 0.92f)
                    cubicTo(
                        size.width * 0.35f, size.height * 0.45f,
                        size.width * 0.72f, size.height * 0.75f,
                        size.width, size.height * 0.32f
                    )
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(blueFront, color = Color(0xFF1E40AF))
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .imePadding()
            ) {
                // Top Bar with Version & Light/Dark Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SafiStatusPill(
                        text = "v${BuildConfig.VERSION_NAME}",
                        accent = Color.White
                    )
                    ThemeToggleButton()
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 68.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Split Red + Blue Shield Emblem
                    SplitShieldLogo(modifier = Modifier.size(62.dp))

                    Spacer(Modifier.height(14.dp))

                    // Two-tone Brand Title
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = Color(0xFFE11D2E))) {
                                append("GUJJAR ")
                            }
                            withStyle(SpanStyle(color = if (colors.isDark) Color.White else Color(0xFF1E40AF))) {
                                append("BUSINESS")
                            }
                        },
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Enterprise SMS & Number Operations",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )

                    Spacer(Modifier.height(24.dp))

                    SafiCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 24.dp,
                        borderColor = colors.borderSubtle,
                        contentPadding = PaddingValues(22.dp)
                    ) {
                        AnimatedContent(
                            targetState = isLogin,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                            label = "auth_header_anim"
                        ) { loginMode ->
                            Column {
                                Text(
                                    text = if (loginMode) "Sign In" else "Create Client Account",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.textPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (loginMode) {
                                        "Enter your credentials to access your workspace."
                                    } else {
                                        "Register your account for Master Admin approval."
                                    },
                                    fontSize = 12.sp,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        if (!isLogin) {
                            OutlinedTextField(
                                value = fullNameInput,
                                onValueChange = {
                                    fullNameInput = it
                                    errorMessage = null
                                },
                                label = { Text("Full Name") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Badge, contentDescription = null, tint = colors.textSecondary)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.cyan,
                                    unfocusedBorderColor = colors.borderSubtle,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(12.dp))
                        }

                        OutlinedTextField(
                            value = usernameInput,
                            onValueChange = {
                                usernameInput = it
                                errorMessage = null
                            },
                            label = { Text("Username") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = colors.textSecondary)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                imeAction = ImeAction.Next
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.cyan,
                                unfocusedBorderColor = colors.borderSubtle,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(12.dp))

                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = {
                                passwordInput = it
                                errorMessage = null
                            },
                            label = { Text("Password") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.textSecondary)
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                        tint = colors.textSecondary
                                    )
                                }
                            },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { submitAuth() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.cyan,
                                unfocusedBorderColor = colors.borderSubtle,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(14.dp))
                            SafiErrorBanner(message = errorMessage!!)
                        }

                        Spacer(Modifier.height(20.dp))

                        SafiPrimaryButton(
                            text = if (isLogin) "Sign In" else "Register Account",
                            icon = Icons.Rounded.ArrowForward,
                            containerColor = colors.emerald,
                            contentColor = Color.White,
                            onClick = { submitAuth() },
                            enabled = usernameInput.isNotBlank() && passwordInput.isNotBlank(),
                            loading = loading,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(10.dp))

                        TextButton(
                            enabled = !loading,
                            onClick = {
                                isLogin = !isLogin
                                errorMessage = null
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = if (isLogin) {
                                    "New client? Create an account"
                                } else {
                                    "Already registered? Sign In"
                                },
                                color = colors.cyan,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PendingApprovalScreen(
    me: MeResponse,
    refreshing: Boolean,
    onRefreshStatus: () -> Unit,
    onLogout: () -> Unit
) {
    val colors = SafiThemeTokens.colors
    val isSuspended = me.suspended
    val statusAccent = if (isSuspended) colors.danger else colors.warning
    val statusIcon = if (isSuspended) Icons.Rounded.Block else Icons.Rounded.Schedule

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.bgCanvas
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.End
            ) {
                ThemeToggleButton()
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SafiCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = statusAccent.copy(alpha = 0.45f),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(statusAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = statusAccent,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        SafiStatusPill(
                            text = if (isSuspended) "ACCOUNT SUSPENDED" else "PENDING APPROVAL",
                            accent = statusAccent
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = if (isSuspended) "Access Temporarily Suspended" else "Awaiting Admin Verification",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = if (isSuspended) {
                                "Hello ${me.firstName}, your account access is currently suspended. Contact the administrator for reactivation."
                            } else {
                                "Hello ${me.firstName}, your registration has been received. Once the Master Admin approves your account, tap refresh below."
                            },
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(16.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.bgElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Account: ${me.appUsername}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Client ID: ${me.userId}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        SafiPrimaryButton(
                            text = "Check Account Status",
                            onClick = onRefreshStatus,
                            loading = refreshing,
                            icon = Icons.Rounded.Refresh,
                            containerColor = colors.cyan,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(10.dp))

                        SafiSecondaryButton(
                            text = "Sign Out",
                            onClick = onLogout,
                            icon = Icons.Rounded.Logout,
                            accentColor = colors.danger,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
