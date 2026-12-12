package com.example.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlassOutlinedButton
import com.example.ui.components.MatrixCinematicBackground
import com.example.ui.components.MatrixGlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.backlitTitleStyle
import com.example.ui.theme.neonEdgeBloom
import kotlinx.coroutines.launch

@Composable
fun AuthGateScreen(
    authManager: CustomerAuthManager,
    onAuthenticated: (CustomerUser) -> Unit,
    onAdminActivated: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenTermsOfService: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isLoading by authManager.isAuthLoading.collectAsState()
    val authError by authManager.authError.collectAsState()

    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var isCreatingAccount by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var localInfoMessage by remember { mutableStateOf<String?>(null) }
    var localIsError by remember { mutableStateOf(false) }
    var logoTapCount by remember { mutableIntStateOf(0) }
    var isAdminPortalMode by remember { mutableStateOf(false) }

    val submitEmailAuth = {
        localInfoMessage = null
        localIsError = false
        authManager.clearError()
        authManager.loginPortalSession(
            emailInput = emailInput,
            passwordInput = passwordInput,
            isAdminPortal = isAdminPortalMode || emailInput.trim().equals(CustomerAuthManager.ADMIN_EMAIL, ignoreCase = true),
            isCreatingNewAccount = isCreatingAccount,
            onSuccess = { user ->
                if (user.isAdmin) {
                    onAdminActivated()
                }
                onAuthenticated(user)
            },
            onError = { err ->
                localInfoMessage = err
                localIsError = true
            }
        )
    }

    MatrixCinematicBackground(showMatrixRain = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("auth_gate_screen"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Brand Emblem
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    CyanPrimary.copy(alpha = 0.25f),
                                    EmeraldAccent.copy(alpha = 0.18f)
                                )
                            )
                        )
                        .border(1.5.dp, CyanPrimary.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                        .clickable {
                            logoTapCount += 1
                            if (logoTapCount >= 3) {
                                isAdminPortalMode = !isAdminPortalMode
                                if (isAdminPortalMode && emailInput.isBlank()) {
                                    emailInput = CustomerAuthManager.ADMIN_EMAIL
                                }
                                logoTapCount = 0
                            }
                        }
                        .testTag("auth_brand_emblem"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "AF",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = CyanPrimary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = backlitTitleStyle(
                            glowColor = EmeraldAccent,
                            blurRadius = 16f,
                            base = MaterialTheme.typography.headlineMedium
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Sign in to unlock your creative studio, cloud sync, and projects.",
                        style = backlitTitleStyle(
                            glowColor = CyanPrimary,
                            blurRadius = 8f,
                            base = MaterialTheme.typography.bodyMedium
                        ),
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                MatrixGlassCard(
                    accent = EmeraldAccent,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    // Sign In / Create Account Mode Selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x4204150D))
                            .border(1.1.dp, OutlineSubtle, RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val tabs = listOf(false to "Sign In", true to "Create Account")
                        tabs.forEach { (creating, label) ->
                            val selected = isCreatingAccount == creating
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) CyanPrimary.copy(alpha = 0.22f) else Color.Transparent,
                                border = if (selected) BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.7f)) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        isCreatingAccount = creating
                                        localInfoMessage = null
                                        authManager.clearError()
                                    }
                                    .testTag(if (creating) "auth_mode_signup" else "auth_mode_signin")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) CyanPrimary else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = {
                            emailInput = it
                            localInfoMessage = null
                            authManager.clearError()
                        },
                        label = { Text("Email address") },
                        leadingIcon = {
                            Icon(Icons.Default.Email, contentDescription = null, tint = CyanPrimary)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldAccent,
                            unfocusedBorderColor = OutlineSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = Color(0x4D04170E),
                            unfocusedContainerColor = Color(0x3803110A),
                            focusedLabelColor = EmeraldAccent,
                            unfocusedLabelColor = TextSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            localInfoMessage = null
                            authManager.clearError()
                        },
                        label = { Text("Password (6+ characters)") },
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = CyanPrimary)
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = TextSecondary
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitEmailAuth() }),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldAccent,
                            unfocusedBorderColor = OutlineSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = Color(0x4D04170E),
                            unfocusedContainerColor = Color(0x3803110A),
                            focusedLabelColor = EmeraldAccent,
                            unfocusedLabelColor = TextSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input")
                    )

                    if (!isCreatingAccount) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        val res = authManager.sendPasswordResetEmailAwait(emailInput)
                                        res.onSuccess { msg ->
                                            localInfoMessage = msg
                                            localIsError = false
                                        }.onFailure { err ->
                                            localInfoMessage = err.message ?: "Unable to send reset link."
                                            localIsError = true
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("auth_forgot_password_button")
                            ) {
                                Text(
                                    text = "Forgot password?",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyanPrimary
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    val displayMessage = localInfoMessage ?: authError
                    if (!displayMessage.isNullOrBlank()) {
                        val bannerColor = if (localIsError || authError != null) ErrorCrimson else EmeraldAccent
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(bannerColor.copy(alpha = 0.14f))
                                .border(1.dp, bannerColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("auth_feedback_banner")
                        ) {
                            Text(
                                text = displayMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (localIsError || authError != null) ErrorCrimson else EmeraldAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    NeonPrimaryButton(
                        text = if (isCreatingAccount) "Create Account & Enter" else "Sign In",
                        onClick = submitEmailAuth,
                        isLoading = isLoading,
                        modifier = Modifier.testTag("auth_submit_button")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = OutlineSubtle)
                        Text(
                            text = "  OR  ",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = OutlineSubtle)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    GlassOutlinedButton(
                        text = "Continue with Google",
                        icon = Icons.Default.AccountCircle,
                        enabled = !isLoading,
                        onClick = {
                            localInfoMessage = null
                            localIsError = false
                            authManager.signInWithGoogle(
                                activityContext = context,
                                onAuthSuccess = { user ->
                                    if (user.isAdmin) {
                                        onAdminActivated()
                                    }
                                    onAuthenticated(user)
                                },
                                onAuthError = { err ->
                                    localInfoMessage = err
                                    localIsError = true
                                }
                            )
                        },
                        modifier = Modifier.testTag("auth_google_button")
                    )
                }

                // Legal links
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onOpenPrivacyPolicy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("auth_privacy_button")
                    ) {
                        Text(
                            text = "Privacy Policy",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                    Text("•", color = TextMuted)
                    TextButton(
                        onClick = onOpenTermsOfService,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("auth_terms_button")
                    ) {
                        Text(
                            text = "Terms of Service",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
