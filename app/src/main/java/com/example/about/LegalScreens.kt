package com.example.about

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.components.AnimatedNeonBeaconBadge
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Dedicated full-screen Privacy Policy screen linked from the About screen for Google Play store distribution compliance.
 */
@Composable
fun PrivacyPolicyScreen(
    onNavigateBack: () -> Unit,
    onNavigateToProfileSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    BackHandler {
        onNavigateBack()
    }

    AnimatedCyberBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp)
                .testTag("privacy_policy_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .background(CyberSurfaceHighlight, CircleShape)
                            .border(1.dp, NeonCyan.copy(alpha = 0.5f), CircleShape)
                            .testTag("privacy_policy_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to About",
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "PRIVACY POLICY",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            text = "Effective: November 2026 • v${BuildConfig.VERSION_NAME}",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                AnimatedNeonBeaconBadge(
                    text = "PLAY COMPLIANT",
                    color = NeonLime
                )
            }

            // Summary Banner Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PrivacyTip,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "PRIVACY-BY-DESIGN & DATA TRANSPARENCY",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "AiForge (${BuildConfig.APPLICATION_ID}) is engineered with strict data minimization. Your generated images, 3D STL meshes, videos, and camera captures remain stored locally on your device unless you explicitly export or share them.",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp
                    )
                }
            }

            PolicySectionCard(
                number = "01",
                title = "Information We Collect & Local Storage",
                icon = Icons.Default.Lock,
                accentColor = NeonCyan,
                bullets = listOf(
                    "Account Identity: When you sign in with Google via Jetpack Credential Manager or the Account Portal, we process your display name, email address, and unique user identifier (UID) solely to authenticate your session.",
                    "Local Creation Database: All prompts, synthesis parameters, 3D STL meshes, and rendered PNG/MP4/WAV files are stored locally in your device's sandboxed Room SQLite database and internal app directory (/files/creations and /files/captures).",
                    "Zero Broad Storage Permissions: AiForge never requests READ_EXTERNAL_STORAGE or MANAGE_EXTERNAL_STORAGE. Exporting to your device Gallery uses the zero-permission Android MediaStore API."
                )
            )

            PolicySectionCard(
                number = "02",
                title = "Optional Cloud Metadata Synchronization",
                icon = Icons.Default.Security,
                accentColor = NeonMagenta,
                bullets = listOf(
                    "User-Controlled Sync Toggle: You can enable or disable Cloud Metadata Synchronization at any time in Account Settings or the Side Navigation Drawer.",
                    "Metadata-Only Payload: When enabled, only lightweight text metadata (~420 bytes per creation: title, content type, prompt text, synthesis parameters, and timestamp) is synced to your isolated Cloud Firestore path (/users/{uid}/creations).",
                    "Raw Media Stays Local: High-resolution camera photos and generated media files are never uploaded to third-party cloud buckets without your action."
                )
            )

            PolicySectionCard(
                number = "03",
                title = "Camera & Hardware Permissions",
                icon = Icons.Default.VerifiedUser,
                accentColor = NeonLime,
                bullets = listOf(
                    "Camera Access (android.permission.CAMERA): Requested at runtime only when you open the CameraX studio screen to capture reference media for AI synthesis.",
                    "No Background Tracking: AiForge never collects location data, contacts, microphone recordings in the background, or advertising identifiers (AD_ID)."
                )
            )

            PolicySectionCard(
                number = "04",
                title = "Account Deletion & GDPR / CCPA Data Rights",
                icon = Icons.Default.DeleteForever,
                accentColor = NeonRed,
                bullets = listOf(
                    "Immediate In-App Account & Data Deletion: You can permanently delete your account, wipe all local Room database records, delete all saved media files, and revoke authentication tokens at any time in Account & Sync Settings.",
                    "Right to Access & Portability: You can export any creation to your device Gallery (1080×1080 PNG) or share full creation metadata via the Android ShareSheet.",
                    "Data Protection & Support: For GDPR, CCPA, CPRA, or regulatory data inquiries and deletion requests, email jraycwalker@gmail.com or use the in-app Manage Sync & Deletion controls."
                )
            )

            // Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ElevatedButton(
                        onClick = onNavigateToProfileSettings,
                        colors = ButtonDefaults.elevatedButtonColors(
                            containerColor = NeonCyan,
                            contentColor = CyberBackground
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("privacy_manage_data_button")
                    ) {
                        Text("Manage Sync & Deletion", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://aiforge-15b38.web.app/privacy.html")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(intent) }
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("privacy_contact_dpo_button")
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hosted Policy", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = {
                        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:jraycwalker@gmail.com?subject=AiForge%20Data%20Deletion%20Request")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(emailIntent) }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed),
                    border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("privacy_email_deletion_button")
                ) {
                    Icon(Icons.Default.MailOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeonRed)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Email Deletion Request (jraycwalker@gmail.com)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonRed)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Dedicated full-screen Terms of Service screen linked from the About screen for Google Play store distribution compliance.
 */
@Composable
fun TermsOfServiceScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSubscriptions: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    BackHandler {
        onNavigateBack()
    }

    AnimatedCyberBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp)
                .testTag("terms_of_service_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .background(CyberSurfaceHighlight, CircleShape)
                            .border(1.dp, NeonMagenta.copy(alpha = 0.5f), CircleShape)
                            .testTag("terms_of_service_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to About",
                            tint = NeonMagenta,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "TERMS OF SERVICE",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            text = "User Agreement & Billing Terms • v${BuildConfig.VERSION_NAME}",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                AnimatedNeonBeaconBadge(
                    text = "LEGAL VERIFIED",
                    color = NeonMagenta
                )
            }

            // Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Gavel,
                            contentDescription = null,
                            tint = NeonMagenta,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AIFORGE SERVICE AGREEMENT & COMMERCIAL RIGHTS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonMagenta,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "By using AiForge, you agree to these Terms of Service. You retain 100% ownership and commercial rights to all images, videos, 3D STL models, music tracks, and code snippets generated in your workspace.",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp
                    )
                }
            }

            PolicySectionCard(
                number = "01",
                title = "Subscription Tiers ($0.00 to $199.99/mo)",
                icon = Icons.Default.WorkspacePremium,
                accentColor = NeonLime,
                bullets = listOf(
                    "Free Starter ($0.00/mo): Includes 5 complimentary generations per UTC month across all AI studio modes.",
                    "Pro Plus ($9.99/mo): Includes 100 generations per UTC month with high-resolution 1080p exports and priority queue.",
                    "Creator Pro ($49.99/mo): Includes 800 generations per UTC month with fast 3D STL & video synthesis and commercial rights.",
                    "Enterprise Sovereign ($199.99/mo): Includes 5,000 generations per UTC month, dedicated GPU lanes, and unlimited 3D STL & 4K exports."
                )
            )
 
            PolicySectionCard(
                number = "02",
                title = "Pay-As-You-Go Token Packages (No Subscription Required)",
                icon = Icons.Default.CheckCircle,
                accentColor = NeonCyan,
                bullets = listOf(
                    "Standalone Token Purchases: When a paid monthly subscription is not active (or when your monthly plan limit is reached), you may purchase one-time Spark Token Packages ($2.99 for 50 Sparks, $9.99 for 200 Sparks, or $39.99 for 1,000 Sparks).",
                    "Non-Expiring Balance: Purchased Spark tokens never expire and roll over indefinitely across months until consumed.",
                    "Consumption Order: Monthly subscription allowances are always consumed first before any purchased Spark tokens are deducted. Failed generations never deduct from your quota or token balance."
                )
            )

            PolicySectionCard(
                number = "03",
                title = "Acceptable Use, AI Safety & DMCA Policy",
                icon = Icons.Default.VerifiedUser,
                accentColor = NeonAmber,
                bullets = listOf(
                    "Prohibited Content: Users may not generate non-consensual sexual content, CSAM, hate speech, illegal weapons, or deceptive impersonation media.",
                    "Role-Based Access: Administrative management features are restricted to authorized system administrators.",
                    "Copyright & DMCA Inquiries: Submit copyright or legal notices to AiForge Support through the Google Play Store app listing."
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ElevatedButton(
                    onClick = onNavigateToSubscriptions,
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = NeonLime,
                        contentColor = CyberBackground
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("terms_view_plans_button")
                ) {
                    Text("View Plans & Token Packs", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://policies.google.com/terms")
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonMagenta),
                    border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("terms_open_browser_button")
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play Store Terms", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PolicySectionCard(
    number: String,
    title: String,
    icon: ImageVector,
    accentColor: Color,
    bullets: List<String>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CyberBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(accentColor.copy(alpha = 0.16f), CircleShape)
                        .border(1.dp, accentColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = number,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            bullets.forEach { bullet ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "•",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(end = 8.dp, top = 1.dp)
                    )
                    Text(
                        text = bullet,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
