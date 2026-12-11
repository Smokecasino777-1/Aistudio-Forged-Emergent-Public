package com.example.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.components.AnimatedCyberButton
import com.example.ui.components.AnimatedNeonBeaconBadge
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberDrawerSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CustomerLoginSheet(
    authManager: CustomerAuthManager,
    onDismiss: () -> Unit,
    onAdminActivated: () -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val hapticFeedback = LocalHapticFeedback.current
    val currentUser by authManager.currentUser.collectAsState()
    val isLoading by authManager.isAuthLoading.collectAsState()
    val authError by authManager.authError.collectAsState()

    val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val sheetBgColor = if (isLightTheme) Color(0xFFF8FAFC) else CyberDrawerSurface
    val cardBgColor = if (isLightTheme) Color.White else Color(0xFF0D1426)
    val subBoxBgColor = if (isLightTheme) Color(0xFFF1F5F9) else Color(0xFF080E1C)
    val badgeBgColor = if (isLightTheme) Color(0xFFE2E8F0) else Color(0xFF131C33)
    val primaryTextColor = if (isLightTheme) Color(0xFF0F172A) else TextPrimary
    val secondaryTextColor = if (isLightTheme) Color(0xFF475569) else TextSecondary
    val mutedTextColor = if (isLightTheme) Color(0xFF64748B) else TextMuted
    val accentCyan = if (isLightTheme) Color(0xFF007A87) else NeonCyan
    val accentLime = if (isLightTheme) Color(0xFF047857) else NeonLime
    val accentMagenta = if (isLightTheme) Color(0xFFA21CAF) else NeonMagenta
    val accentRed = if (isLightTheme) Color(0xFFDC2626) else NeonRed
    val subtleBorder = if (isLightTheme) Color(0xFFCBD5E1) else CyberBorder.copy(alpha = 0.45f)

    // Admin login UI is hidden from casual view:
    // 1. Signing in via Google Firebase Auth as the owner email unlocks Owner mode.
    // 2. Or tapping the header lock badge 3 times (or long-pressing it) opens the Hidden Owner Vault Spot.
    var hiddenAdminSpotRevealed by remember { mutableStateOf(false) }
    var secretTapCount by remember { mutableIntStateOf(0) }

    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val boundDeviceOwner = authManager.getPrimaryDeviceOwnerEmail()
    val deviceFreeUsed = authManager.getDeviceFreeGensUsed()
    val deviceFingerprint = remember { authManager.getDeviceFingerprint() }

    var isCreateAccountMode by remember {
        mutableStateOf(!currentUser.isLoggedIn && boundDeviceOwner.isBlank())
    }

    val isTypingOwnerEmail = emailInput.trim().equals(CustomerAuthManager.ADMIN_EMAIL, ignoreCase = true)
    val effectiveAdminMode = hiddenAdminSpotRevealed || isTypingOwnerEmail

    val coroutineScope = rememberCoroutineScope()
    var showChangePassword by remember { mutableStateOf(false) }
    var currentPasswordInput by remember { mutableStateOf("") }
    var newPasswordInput by remember { mutableStateOf("") }
    var isChangingPassword by remember { mutableStateOf(false) }

    fun submitPortalLogin() {
        if (isLoading) return
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        statusMessage = null
        val resolvedEmail = if (hiddenAdminSpotRevealed && emailInput.isBlank()) {
            CustomerAuthManager.ADMIN_EMAIL
        } else {
            emailInput
        }
        authManager.loginPortalSession(
            emailInput = resolvedEmail,
            passwordInput = passwordInput,
            isAdminPortal = hiddenAdminSpotRevealed,
            isCreatingNewAccount = isCreateAccountMode,
            onSuccess = { user ->
                if (user.isAdmin) {
                    onAdminActivated()
                }
                statusMessage = "Authenticated as ${user.displayName}"
                onDismiss()
            },
            onError = { _ -> }
        )
    }

    ModalBottomSheet(
        onDismissRequest = {
            authManager.clearError()
            onDismiss()
        },
        containerColor = sheetBgColor,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Sheet Header (Lock/Avatar Badge doubles as Hidden Admin Spot Trigger)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(badgeBgColor, CircleShape)
                            .border(
                                1.5.dp,
                                if (effectiveAdminMode || currentUser.isAdmin) accentMagenta else accentCyan,
                                CircleShape
                            )
                            .combinedClickable(
                                onClick = {
                                    secretTapCount += 1
                                    if (secretTapCount >= 3) {
                                        hiddenAdminSpotRevealed = !hiddenAdminSpotRevealed
                                        secretTapCount = 0
                                        authManager.clearError()
                                        statusMessage = null
                                        if (hiddenAdminSpotRevealed) {
                                            emailInput = CustomerAuthManager.ADMIN_EMAIL
                                            isCreateAccountMode = false
                                        }
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                },
                                onLongClick = {
                                    hiddenAdminSpotRevealed = !hiddenAdminSpotRevealed
                                    secretTapCount = 0
                                    authManager.clearError()
                                    statusMessage = null
                                    if (hiddenAdminSpotRevealed) {
                                        emailInput = CustomerAuthManager.ADMIN_EMAIL
                                        isCreateAccountMode = false
                                    }
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            )
                            .testTag("hidden_admin_spot_trigger"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                currentUser.isAdmin || effectiveAdminMode -> Icons.Default.AdminPanelSettings
                                currentUser.isLoggedIn -> Icons.Default.CloudDone
                                else -> Icons.Default.Lock
                            },
                            contentDescription = "Account Security",
                            tint = when {
                                currentUser.isAdmin || effectiveAdminMode -> accentMagenta
                                currentUser.isLoggedIn -> accentLime
                                else -> accentCyan
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "ACCOUNT & CLOUD SIGN-IN",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "AiForge — Forged With Intelligence • Made By AI",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentCyan
                        )
                        Text(
                            text = if (currentUser.isLoggedIn) {
                                "Signed in as ${currentUser.email}"
                            } else {
                                "Sign in with Google or your AiForge account"
                            },
                            fontSize = 12.sp,
                            color = secondaryTextColor
                        )
                    }
                }

                IconButton(
                    onClick = {
                        authManager.clearError()
                        onDismiss()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = mutedTextColor)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hidden Admin Vault Spot Banner
            AnimatedVisibility(visible = hiddenAdminSpotRevealed) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("hidden_admin_vault_card"),
                    colors = CardDefaults.cardColors(containerColor = accentMagenta.copy(alpha = 0.12f)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accentMagenta)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "ADMINISTRATOR ACCESS • EMAIL & PASSWORD OR GOOGLE",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentMagenta,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Developer Owner: ${CustomerAuthManager.ADMIN_EMAIL}",
                            fontSize = 12.sp,
                            color = primaryTextColor
                        )
                        Text(
                            text = "Sign in with ${CustomerAuthManager.ADMIN_EMAIL} and your password below (tap Create Account on first setup), or sign in with Google to unlock the Admin Dashboard.",
                            fontSize = 11.sp,
                            color = secondaryTextColor
                        )
                    }
                }
            }

            // Current Authenticated Session Card
            if (currentUser.isLoggedIn) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("authenticated_user_card"),
                    colors = CardDefaults.cardColors(containerColor = cardBgColor),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (currentUser.isAdmin) accentMagenta.copy(alpha = 0.7f) else accentLime.copy(alpha = 0.6f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(badgeBgColor)
                                        .border(
                                            1.5.dp,
                                            if (currentUser.isAdmin) accentMagenta else accentCyan,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!currentUser.photoUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = currentUser.photoUrl,
                                            contentDescription = currentUser.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = currentUser.avatarInitials,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (currentUser.isAdmin) accentMagenta else accentCyan,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = currentUser.displayName,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryTextColor
                                    )
                                    Text(
                                        text = currentUser.email,
                                        fontSize = 12.sp,
                                        color = secondaryTextColor
                                    )
                                    Text(
                                        text = "Tier: ${currentUser.planTier}",
                                        fontSize = 12.sp,
                                        color = if (currentUser.isAdmin) accentMagenta else accentLime,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            AnimatedNeonBeaconBadge(
                                text = if (currentUser.isAdmin) "OWNER" else "VERIFIED",
                                color = if (currentUser.isAdmin) accentMagenta else accentLime
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (authManager.isAuthenticatedMasterAdmin()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(subBoxBgColor, RoundedCornerShape(10.dp))
                                    .border(1.dp, accentMagenta.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                                    .testTag("authenticated_master_admin_google_badge")
                            ) {
                                Text(
                                    text = "VERIFIED OWNER SESSION • ${CustomerAuthManager.ADMIN_EMAIL} (${currentUser.authProvider})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentMagenta,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        if (currentUser.isFirebaseAuthenticated) {
                            TextButton(
                                onClick = {
                                    showChangePassword = !showChangePassword
                                    authManager.clearError()
                                    statusMessage = null
                                },
                                modifier = Modifier.testTag("toggle_change_password_button")
                            ) {
                                Text(
                                    text = if (showChangePassword) "Hide Password Settings" else "Set or Change Account Password",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentCyan
                                )
                            }

                            AnimatedVisibility(visible = showChangePassword) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = currentPasswordInput,
                                        onValueChange = { currentPasswordInput = it },
                                        textStyle = TextStyle(fontSize = 14.sp, color = primaryTextColor),
                                        label = { Text("Current Password (blank if first setup)", fontSize = 12.sp) },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("current_password_input")
                                    )
                                    OutlinedTextField(
                                        value = newPasswordInput,
                                        onValueChange = { newPasswordInput = it },
                                        textStyle = TextStyle(fontSize = 14.sp, color = primaryTextColor),
                                        label = { Text("New Password (min 6 chars)", fontSize = 12.sp) },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("new_password_input")
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            if (isChangingPassword) return@OutlinedButton
                                            isChangingPassword = true
                                            statusMessage = null
                                            coroutineScope.launch {
                                                val res = authManager.changeAccountPasswordAwait(
                                                    currentPassword = currentPasswordInput,
                                                    newPassword = newPasswordInput
                                                )
                                                isChangingPassword = false
                                                res.onSuccess {
                                                    currentPasswordInput = ""
                                                    newPasswordInput = ""
                                                    showChangePassword = false
                                                    statusMessage = "Account password updated."
                                                }
                                            }
                                        },
                                        enabled = !isChangingPassword && newPasswordInput.length >= 6,
                                        border = BorderStroke(1.dp, accentCyan),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = accentCyan),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("save_new_password_button")
                                    ) {
                                        Text(
                                            text = if (isChangingPassword) "UPDATING PASSWORD..." else "UPDATE PASSWORD",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    showChangePassword = false
                                    authManager.logout {
                                        statusMessage = "Signed out & cleared session."
                                    }
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = accentRed),
                                border = BorderStroke(1.dp, accentRed.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("sign_out_button")
                            ) {
                                Text("Sign Out", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            ElevatedButton(
                                onClick = onDismiss,
                                colors = ButtonDefaults.elevatedButtonColors(
                                    containerColor = accentCyan,
                                    contentColor = if (isLightTheme) Color.White else CyberBackground
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("Continue", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            // Unified Account Sign-In / Create Account Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cardBgColor),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (effectiveAdminMode) accentMagenta.copy(alpha = 0.65f) else subtleBorder
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = null,
                                tint = if (effectiveAdminMode) accentMagenta else accentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    effectiveAdminMode && isCreateAccountMode -> "ADMIN PASSWORD SETUP"
                                    effectiveAdminMode -> "ADMIN SIGN-IN"
                                    isCreateAccountMode -> "CREATE ACCOUNT"
                                    else -> "ACCOUNT SIGN-IN"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (effectiveAdminMode) accentMagenta else accentCyan,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    isCreateAccountMode = false
                                    authManager.clearError()
                                    statusMessage = null
                                },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (!isCreateAccountMode) accentCyan.copy(alpha = 0.16f) else Color.Transparent,
                                    contentColor = if (!isCreateAccountMode) accentCyan else secondaryTextColor
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (!isCreateAccountMode) accentCyan else subtleBorder
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("auth_mode_signin_tab")
                            ) {
                                Text("Sign In", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    isCreateAccountMode = true
                                    authManager.clearError()
                                    statusMessage = null
                                },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isCreateAccountMode) accentLime.copy(alpha = 0.16f) else Color.Transparent,
                                    contentColor = if (isCreateAccountMode) accentLime else secondaryTextColor
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isCreateAccountMode) accentLime else subtleBorder
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("auth_mode_create_tab")
                            ) {
                                Text("Create Account", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Device Fingerprint & Email Verification Anti-Double-Account Shield Notice (hidden during Owner Vault mode)
                    if (!effectiveAdminMode) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(subBoxBgColor, RoundedCornerShape(8.dp))
                                .border(
                                    0.8.dp,
                                    if (boundDeviceOwner.isNotBlank() && deviceFreeUsed > 0) {
                                        accentMagenta.copy(alpha = 0.6f)
                                    } else {
                                        accentLime.copy(alpha = 0.6f)
                                    },
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(10.dp)
                                .testTag("anti_double_account_shield_box")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (boundDeviceOwner.isNotBlank()) {
                                        "DEVICE FINGERPRINT SHIELD • BOUND: $boundDeviceOwner"
                                    } else {
                                        "FINGERPRINT & EMAIL VERIFICATION SHIELD • 5 FREE GENS"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (boundDeviceOwner.isNotBlank() && deviceFreeUsed > 0) accentMagenta else accentLime,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "HW Fingerprint: $deviceFingerprint • +alias & disposable emails blocked",
                                    fontSize = 11.sp,
                                    color = accentCyan,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.testTag("device_fingerprint_verification_badge")
                                )
                                Text(
                                    text = if (boundDeviceOwner.isNotBlank() && deviceFreeUsed > 0) {
                                        "This device's 5 Free Starter monthly generations ($deviceFreeUsed/5 used) are locked to '$boundDeviceOwner'."
                                    } else {
                                        "Sign in or create an account to receive 5 Free Starter monthly generations."
                                    },
                                    fontSize = 11.sp,
                                    color = secondaryTextColor,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }

                    if (effectiveAdminMode) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(subBoxBgColor, RoundedCornerShape(10.dp))
                                .border(1.dp, accentMagenta.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .padding(12.dp)
                                .testTag("admin_email_password_notice")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "ADMIN ACCOUNT • EMAIL & PASSWORD OR GOOGLE",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentMagenta,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Enter ${CustomerAuthManager.ADMIN_EMAIL} and your password below (use Create Account on first run to set your password), or use Google Sign-In.",
                                    fontSize = 12.sp,
                                    color = secondaryTextColor,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = {
                            emailInput = it
                            authManager.clearError()
                            statusMessage = null
                        },
                        textStyle = TextStyle(fontSize = 15.sp, color = primaryTextColor),
                        label = {
                            Text(
                                text = "Email Address",
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = primaryTextColor,
                            unfocusedTextColor = primaryTextColor,
                            focusedLabelColor = if (effectiveAdminMode) accentMagenta else accentCyan,
                            unfocusedLabelColor = secondaryTextColor,
                            focusedBorderColor = if (effectiveAdminMode) accentMagenta else accentCyan,
                            unfocusedBorderColor = subtleBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("portal_email_input")
                    )

                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            authManager.clearError()
                            statusMessage = null
                        },
                        textStyle = TextStyle(fontSize = 15.sp, color = primaryTextColor),
                        label = {
                            Text(
                                text = "Password (min 6 chars)",
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                submitPortalLogin()
                            }
                        ),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle password visibility",
                                    tint = secondaryTextColor
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = primaryTextColor,
                            unfocusedTextColor = primaryTextColor,
                            focusedLabelColor = if (effectiveAdminMode) accentMagenta else accentCyan,
                            unfocusedLabelColor = secondaryTextColor,
                            focusedBorderColor = if (effectiveAdminMode) accentMagenta else accentCyan,
                            unfocusedBorderColor = subtleBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("portal_password_input")
                    )

                    // Error / Status Banner placed directly above submit CTA so it stays visible above the soft keyboard
                    if (authError != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portal_auth_error_banner"),
                            colors = CardDefaults.cardColors(containerColor = accentRed.copy(alpha = 0.12f)),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accentRed.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = accentRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = authError ?: "",
                                    color = accentRed,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    if (statusMessage != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("portal_auth_status_banner")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = accentLime,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = statusMessage!!,
                                color = accentLime,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    ElevatedButton(
                        onClick = { submitPortalLogin() },
                        enabled = !isLoading,
                        colors = ButtonDefaults.elevatedButtonColors(
                            containerColor = if (effectiveAdminMode) accentMagenta else accentLime,
                            contentColor = if (effectiveAdminMode || isLightTheme) Color.White else CyberBackground
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("portal_login_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = if (effectiveAdminMode || isLightTheme) Color.White else CyberBackground
                            )
                        } else {
                            Icon(
                                imageVector = if (effectiveAdminMode) Icons.Default.AdminPanelSettings else Icons.Default.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                isLoading -> "VERIFYING CREDENTIALS..."
                                effectiveAdminMode && isCreateAccountMode -> "SET ADMIN PASSWORD & SIGN IN"
                                effectiveAdminMode -> "SIGN IN AS ADMIN"
                                isCreateAccountMode -> "CREATE ACCOUNT & UNLOCK"
                                else -> "SIGN IN TO ACCOUNT"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (!isCreateAccountMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    if (isLoading) return@TextButton
                                    val resolvedEmail = if (hiddenAdminSpotRevealed && emailInput.isBlank()) {
                                        CustomerAuthManager.ADMIN_EMAIL
                                    } else {
                                        emailInput
                                    }
                                    statusMessage = null
                                    coroutineScope.launch {
                                        val res = authManager.sendPasswordResetEmailAwait(resolvedEmail)
                                        res.onSuccess { msg -> statusMessage = msg }
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("forgot_password_button")
                            ) {
                                Text(
                                    text = "Forgot Password?",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentCyan
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = subtleBorder)
            Spacer(modifier = Modifier.height(12.dp))

            // Primary Interactive Google Sign-In Button via Credential Manager
            AnimatedCyberButton(
                text = if (currentUser.isLoggedIn) "SWITCH GOOGLE ACCOUNT" else "SIGN IN WITH GOOGLE",
                isLoading = isLoading,
                accentColor = accentCyan,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = if (isLightTheme) Color.White else CyberBackground,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = {
                    statusMessage = null
                    authManager.signInWithGoogle(
                        activityContext = context,
                        onAuthSuccess = { user ->
                            if (user.isAdmin) onAdminActivated()
                            statusMessage = "Signed in as ${user.displayName}"
                            onDismiss()
                        },
                        onAuthError = { _ ->
                            statusMessage = null
                        },
                        onAuthCancelled = {
                            statusMessage = "Google Sign-In was cancelled."
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("google_login_button")
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
