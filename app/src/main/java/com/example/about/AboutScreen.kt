package com.example.about

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class LegalDialogType {
    PRIVACY_POLICY,
    TERMS_OF_SERVICE,
    SUBSCRIPTION_BILLING_TERMS,
    AI_SAFETY_DMCA_POLICY,
    OPEN_SOURCE_LICENSES
}

@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToPrivacyPolicy: (() -> Unit)? = null,
    onNavigateToTermsOfService: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeDialog by remember { mutableStateOf<LegalDialogType?>(null) }

    AnimatedCyberBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp)
                .testTag("about_screen_root"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .background(CyberSurfaceHighlight, CircleShape)
                            .border(1.dp, NeonCyan.copy(alpha = 0.5f), CircleShape)
                            .testTag("about_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "ABOUT AIFORGE",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "Version, Open-Source Licenses & Legal Policies",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                AnimatedNeonBeaconBadge(
                    text = "v${BuildConfig.VERSION_NAME}",
                    color = NeonCyan
                )
            }

            // App Identity & Version Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_version_card"),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CyberBackground)
                                .border(1.5.dp, NeonCyan, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "AF",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = NeonCyan
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "AiForge Creative Suite",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Verified Build",
                                    tint = NeonLime,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "Forged With Intelligence • Made By AI",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NeonCyan
                            )
                            Text(
                                text = "Made By AiForge • Made With AiForge • Use With AiForge",
                                fontSize = 10.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Version & Build Metadata Grid
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberSurfaceVariant, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VersionMetadataRow(label = "App Version", value = "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
                        VersionMetadataRow(label = "Application ID", value = BuildConfig.APPLICATION_ID)
                        VersionMetadataRow(label = "Target Android SDK", value = "Android 16 (API 36)")
                        VersionMetadataRow(label = "Cloud Database", value = "Cloud Firestore Enterprise (Zero-Trust)")
                        VersionMetadataRow(label = "Auth Provider", value = "Google Sign-In (Jetpack Credential Manager)")
                    }
                }
            }

            // Privacy Policy & Terms of Service Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_legal_links_card"),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, CyberBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PrivacyTip,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "PRIVACY POLICY & TERMS OF SERVICE",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                    }

                    Text(
                        text = "Review how AiForge handles creation metadata, local device media storage, and user rights under Google Play Developer Program policies.",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp
                    )

                    // Privacy Policy Item (opens dedicated PrivacyPolicyScreen)
                    LegalLinkRow(
                        title = "Privacy Policy Screen",
                        subtitle = "Data collection, metadata sync transparency & account deletion",
                        icon = Icons.Default.PrivacyTip,
                        accentColor = NeonCyan,
                        testTag = "privacy_policy_link_button",
                        onReadInApp = {
                            if (onNavigateToPrivacyPolicy != null) {
                                onNavigateToPrivacyPolicy()
                            } else {
                                activeDialog = LegalDialogType.PRIVACY_POLICY
                            }
                        },
                        onOpenWeb = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://aiforge-15b38.web.app/privacy.html")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            try { context.startActivity(intent) } catch (_: Exception) {}
                        }
                    )

                    // Terms of Service Item (opens dedicated TermsOfServiceScreen)
                    LegalLinkRow(
                        title = "Terms of Service Screen",
                        subtitle = "Acceptable use, AI generation ownership & commercial rights",
                        icon = Icons.Default.Gavel,
                        accentColor = NeonMagenta,
                        testTag = "terms_of_service_link_button",
                        onReadInApp = {
                            if (onNavigateToTermsOfService != null) {
                                onNavigateToTermsOfService()
                            } else {
                                activeDialog = LegalDialogType.TERMS_OF_SERVICE
                            }
                        },
                        onOpenWeb = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://policies.google.com/terms")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            try { context.startActivity(intent) } catch (_: Exception) {}
                        }
                    )

                    // Subscription & Token Package Billing Terms
                    LegalLinkRow(
                        title = "Subscription & Token Billing Terms",
                        subtitle = "Packages ($0–$199.99/mo), Spark Token packs, auto-renewal & refunds",
                        icon = Icons.Default.Description,
                        accentColor = NeonLime,
                        testTag = "billing_terms_link_button",
                        onReadInApp = { activeDialog = LegalDialogType.SUBSCRIPTION_BILLING_TERMS },
                        onOpenWeb = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://play.google.com/store/account/subscriptions")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            try { context.startActivity(intent) } catch (_: Exception) {}
                        }
                    )

                    // AI Content Safety, DMCA & Regulatory Compliance
                    LegalLinkRow(
                        title = "AI Safety, DMCA & GDPR/CCPA Rights",
                        subtitle = "AI content moderation, copyright reporting & privacy rights",
                        icon = Icons.Default.Verified,
                        accentColor = NeonAmber,
                        testTag = "ai_safety_dmca_link_button",
                        onReadInApp = { activeDialog = LegalDialogType.AI_SAFETY_DMCA_POLICY },
                        onOpenWeb = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://support.google.com/googleplay")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            try { context.startActivity(intent) } catch (_: Exception) {}
                        }
                    )
                }
            }

            // License Information Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_license_card"),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, CyberBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = NeonAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LICENSE INFORMATION",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonAmber
                        )
                    }

                    Text(
                        text = "AiForge Application License: Copyright © 2026 AiForge Studio. All rights reserved. Users retain full ownership of prompts, 3D STL meshes, and media assets generated within their workspace.",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberSurfaceVariant, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "OPEN-SOURCE LIBRARIES (APACHE LICENSE 2.0)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = NeonLime
                        )
                        LicenseItemRow("Jetpack Compose & Material 3", "Apache License 2.0")
                        LicenseItemRow("AndroidX CameraX (Core, Camera2, Lifecycle, View)", "Apache License 2.0")
                        LicenseItemRow("AndroidX Room Persistence & Navigation Compose", "Apache License 2.0")
                        LicenseItemRow("Jetpack Credential Manager & Google Identity", "Apache License 2.0")
                        LicenseItemRow("Firebase Android SDK (Auth, Firestore, AI Logic)", "Apache License 2.0")
                        LicenseItemRow("Square Retrofit 2, OkHttp 4 & Moshi Kotlin", "Apache License 2.0")
                        LicenseItemRow("Coil Compose Image Loader", "Apache License 2.0")
                    }

                    OutlinedButton(
                        onClick = { activeDialog = LegalDialogType.OPEN_SOURCE_LICENSES },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonAmber.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("view_open_source_licenses_button")
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("View Full Apache 2.0 License Text", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // In-App Legal & License Reader Dialog
        if (activeDialog != null) {
            val (title, bodyText, webUrl) = when (activeDialog!!) {
                LegalDialogType.PRIVACY_POLICY -> Triple(
                    "AiForge Privacy Policy",
                    "Effective Date: November 2026\n\n" +
                    "1. Data Collection & Transparency\n" +
                    "AiForge stores your creations (images, videos, 3D STL models, music parameters, and avatars) locally in an encrypted SQLite/Room database on your device.\n\n" +
                    "2. Optional Cloud Metadata Synchronization\n" +
                    "When Cloud Synchronization is enabled in Settings, only lightweight creation metadata (~0.8 KB per record: title, content type, prompt text, parameters, and timestamps) is synchronized to your isolated Cloud Firestore collection (/users/{uid}/creations). You can pause or disable Cloud Sync at any time using the toggle in Settings or the Side Navigation Drawer.\n\n" +
                    "3. Camera & Media Privacy\n" +
                    "Photos captured via CameraX are saved strictly to your app's private internal storage (/files/captures). AiForge uses the zero-permission Android Photo Picker and never requests broad external storage access.\n\n" +
                    "4. Account & Data Deletion\n" +
                    "You may revoke Google Sign-In credentials and permanently delete both local and cloud records at any time from the Profile & Settings screen.",
                    "https://policies.google.com/privacy"
                )
                LegalDialogType.TERMS_OF_SERVICE -> Triple(
                    "AiForge Terms of Service",
                    "Effective Date: November 2026\n\n" +
                    "1. Acceptance of Terms\n" +
                    "By accessing or using AiForge, you agree to comply with these Terms of Service and all applicable Google Play Developer Program policies.\n\n" +
                    "2. Content Ownership & Commercial Licensing\n" +
                    "You retain full ownership and commercial usage rights of all creative prompts, camera captures, 3D STL meshes, and generated outputs created in your workspace.\n\n" +
                    "3. Package Plans & Spark Token Allowances\n" +
                    "Generation limits correspond to your selected Subscription Package Plan (Free Starter: 5/mo, Creator Plus $9.99: 100/mo, Pro Studio $29.99: 400/mo, Ultra Agency $79.99: 1,500/mo, Enterprise Sovereign $199.99: 5,000/mo) plus any non-expiring Pay-As-You-Go Spark Token Packages purchased.\n\n" +
                    "4. Service Availability\n" +
                    "Cloud synchronization and AI synthesis endpoints are provided with full local offline fallback for 3D STL inspection and library management.",
                    "https://policies.google.com/terms"
                )
                LegalDialogType.SUBSCRIPTION_BILLING_TERMS -> Triple(
                    "Subscription & Token Billing Terms",
                    "Effective Date: November 2026\n\n" +
                    "1. Monthly Subscription Packages ($0.00 to $199.99/mo)\n" +
                    "• Free Starter ($0.00/mo): 5 generations per UTC month.\n" +
                    "• Creator Plus ($9.99/mo): 100 generations per UTC month.\n" +
                    "• Pro Studio ($29.99/mo): 400 generations per UTC month.\n" +
                    "• Ultra Agency ($79.99/mo): 1,500 generations per UTC month.\n" +
                    "• Enterprise Sovereign ($199.99/mo): 5,000 generations per UTC month.\n\n" +
                    "2. Pay-As-You-Go Token Packages (Sparks — No Subscription Required)\n" +
                    "Users may purchase one-time Spark Token Packs (100 Sparks for $4.99, 500 Sparks for $19.99, 1,500 Sparks for $49.99, or 5,000 Sparks for $129.99) without subscribing to a monthly plan. Spark tokens never expire and are consumed only after any active monthly plan allowance is exhausted.\n\n" +
                    "3. Auto-Renewal, Cancellation & Refunds\n" +
                    "Paid monthly plans renew automatically unless cancelled at least 24 hours before the end of the billing cycle in Google Play Subscriptions. Unused monthly allowances do not roll over, while purchased Spark tokens remain in your balance until used or until account deletion.",
                    "https://play.google.com/store/account/subscriptions"
                )
                LegalDialogType.AI_SAFETY_DMCA_POLICY -> Triple(
                    "AI Content Safety, DMCA & GDPR/CCPA Rights",
                    "Effective Date: November 2026\n\n" +
                    "1. Google Play AI-Generated Content Policy Compliance\n" +
                    "AiForge enforces strict prompt filtering and safety guardrails prohibiting non-consensual sexual content, hate speech, deceptive deepfakes, or illegal activities. Users can report inappropriate AI outputs through AiForge Support on Google Play.\n\n" +
                    "2. DMCA & Intellectual Property Notice\n" +
                    "If you believe any content infringes your copyright or trademark rights, please submit a written notice to AiForge Support through the Google Play Store app listing.\n\n" +
                    "3. GDPR, CCPA & CPRA Privacy Rights\n" +
                    "You have the right to access, export, pause cloud metadata synchronization, and permanently erase all personal data and local/cloud creations at any time using the 'Delete Account & All Data' button in Account Settings or via AiForge Support on Google Play.",
                    "https://support.google.com/googleplay"
                )
                LegalDialogType.OPEN_SOURCE_LICENSES -> Triple(
                    "Apache License, Version 2.0",
                    "Licensed under the Apache License, Version 2.0 (the \"License\"); you may not use these files except in compliance with the License.\n\n" +
                    "You may obtain a copy of the License at:\n" +
                    "https://www.apache.org/licenses/LICENSE-2.0\n\n" +
                    "Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an \"AS IS\" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License.",
                    "https://www.apache.org/licenses/LICENSE-2.0"
                )
            }

            AlertDialog(
                onDismissRequest = { activeDialog = null },
                containerColor = CyberSurface,
                title = {
                    Text(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = bodyText,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            lineHeight = 18.sp
                        )
                    }
                },
                confirmButton = {
                    ElevatedButton(
                        onClick = { activeDialog = null },
                        colors = ButtonDefaults.elevatedButtonColors(
                            containerColor = NeonCyan,
                            contentColor = CyberBackground
                        )
                    ) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            try { context.startActivity(intent) } catch (_: Exception) {}
                        }
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open in Browser", color = NeonCyan, fontSize = 12.sp)
                    }
                }
            )
        }
    }
}

@Composable
private fun VersionMetadataRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.sp, color = TextMuted)
        Text(
            text = value,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
    }
}

@Composable
private fun LicenseItemRow(library: String, license: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = library, fontSize = 12.sp, color = TextPrimary, modifier = Modifier.weight(1f))
        Text(
            text = license,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            color = NeonAmber
        )
    }
}

@Composable
private fun LegalLinkRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: androidx.compose.ui.graphics.Color,
    testTag: String,
    onReadInApp: () -> Unit,
    onOpenWeb: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(CyberSurfaceVariant)
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .clickable(onClick = onReadInApp)
            .padding(12.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(accentColor.copy(alpha = 0.15f), CircleShape)
                    .border(1.dp, accentColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(text = subtitle, fontSize = 12.sp, color = TextSecondary)
            }
        }

        IconButton(onClick = onOpenWeb, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Default.OpenInBrowser,
                contentDescription = "Open $title in Browser",
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
