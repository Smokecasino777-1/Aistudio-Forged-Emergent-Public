package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.billing.DigitalGoodActionType
import com.example.billing.PreFlightCreditConfirmationDialog
import com.example.billing.TokenCostQuote
import com.example.billing.TokenPricingEngine
import com.example.data.AllowanceManager
import com.example.data.TokenPackage
import com.example.ui.theme.*

@Composable
fun AllIntegrationsAndPerformanceHub(
    allowanceManager: AllowanceManager,
    onInjectPromptAndMode: (prompt: String, targetModeName: String, actionType: DigitalGoodActionType) -> Unit,
    onOpenVideoEditor: () -> Unit,
    onOpen3dViewer: () -> Unit,
    onOpenLimitsAndPackages: () -> Unit,
    onLaunchPhotoPicker: () -> Unit = {},
    onTriggerVoicePrompt: () -> Unit = {},
    onOpenCloudAndAuth: () -> Unit = onOpenLimitsAndPackages,
    onScrollToTop: () -> Unit = {},
    isMasterAdmin: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allowanceState by allowanceManager.state.collectAsState()

    var selectedWebMode by remember { mutableStateOf<WebViewRenderMode?>(null) }
    var showBillingAndCountsMatrix by remember { mutableStateOf(false) }
    var googleSearchGroundingEnabled by remember { mutableStateOf(true) }
    var pendingHubQuote by remember { mutableStateOf<TokenCostQuote?>(null) }
    var pendingHubAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var statusBannerText by remember {
        mutableStateOf("CREATIVE QUICK LAUNCH READY")
    }

    LaunchedEffect(isMasterAdmin) {
        if (!isMasterAdmin && selectedWebMode == WebViewRenderMode.DESKTOP_WEB_CONSOLE) {
            selectedWebMode = null
        }
    }

    val totalCreditsCharged = remember(allowanceState) { allowanceManager.getTotalCreditsCharged() }
    val allowedWebModes = remember(isMasterAdmin) {
        if (isMasterAdmin) {
            listOf(
                WebViewRenderMode.THREE_JS_3D_CAD,
                WebViewRenderMode.AIFORGE_STARSHIP,
                WebViewRenderMode.DESKTOP_WEB_CONSOLE,
                WebViewRenderMode.PLAYABLE_3D_GAME,
                WebViewRenderMode.REMOTION_VIDEO_PLAYER
            )
        } else {
            listOf(
                WebViewRenderMode.THREE_JS_3D_CAD,
                WebViewRenderMode.AIFORGE_STARSHIP,
                WebViewRenderMode.PLAYABLE_3D_GAME,
                WebViewRenderMode.REMOTION_VIDEO_PLAYER
            )
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                clip = false
            }
            .border(
                width = 1.6.dp,
                color = SolidEdgeGlow.copy(alpha = 0.88f),
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("all_integrations_performance_hub"),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF040812).copy(alpha = 0.82f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Clean Consumer Header
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "CREATIVE QUICK LAUNCH",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = NeonBlue,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "Music • 3D Game • 3D STL Studio • Starship 3D • Video • Photo Edit • Web Search • Voice",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    lineHeight = 16.sp
                )
            }

            // Live Web Search Grounding Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = googleSearchGroundingEnabled,
                    onClick = {
                        googleSearchGroundingEnabled = !googleSearchGroundingEnabled
                        statusBannerText = if (googleSearchGroundingEnabled) {
                            "GOOGLE SEARCH LIVE DATA GROUNDING ENABLED (+2 CR / QUERY)"
                        } else {
                            "GOOGLE SEARCH DATA GROUNDING PAUSED"
                        }
                    },
                    label = {
                        Text(
                            text = if (googleSearchGroundingEnabled) "Web Search Data: ON (2 CR)" else "Web Search Data: OFF",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonBlue.copy(alpha = 0.24f),
                        selectedLabelColor = NeonBlue,
                        selectedLeadingIconColor = NeonBlue,
                        containerColor = Color.Black.copy(alpha = 0.18f),
                        labelColor = TextSecondary
                    )
                )
            }

            // User-Facing Creative Shortcuts (Scrollable Pills)
            Text(
                text = "Tap any shortcut to launch or load into Create:",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = NeonViolet
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CapabilityPill(
                    title = "Generate Music",
                    subtitle = "AiForge Studio Clip/Pro (5–12 CR)",
                    accentColor = NeonRed,
                    modifier = Modifier.testTag("hub_pill_music"),
                    onClick = {
                        onInjectPromptAndMode(
                            "Cinematic dark synthwave anthem with pulsing 808 sub-bass and crystalline arpeggios, 128 BPM",
                            "MUSIC",
                            DigitalGoodActionType.STUDIO_MUSIC_FLOW
                        )
                        onScrollToTop()
                        statusBannerText = "AIFORGE MUSIC ENGINE READY • PROMPT LOADED AT TOP"
                    }
                )
                CapabilityPill(
                    title = "Create a Game",
                    subtitle = "3D WebGL Game (12 CR)",
                    accentColor = NeonGreen,
                    modifier = Modifier.testTag("hub_pill_game"),
                    onClick = {
                        if (selectedWebMode == WebViewRenderMode.PLAYABLE_3D_GAME) {
                            selectedWebMode = null
                        } else {
                            pendingHubQuote = TokenPricingEngine.calculateQuote(
                                context = context,
                                actionType = DigitalGoodActionType.CREATE_AI_GAME,
                                customDescription = "3D WebGL Cyber-Runner Game Engine"
                            )
                            pendingHubAction = {
                                selectedWebMode = WebViewRenderMode.PLAYABLE_3D_GAME
                                statusBannerText = "PLAYABLE 3D WEBGL CYBER-RUNNER GAME LAUNCHED BELOW"
                            }
                        }
                    }
                )
                CapabilityPill(
                    title = "3D STL Scene Studio",
                    subtitle = "WebGL PBR + STL (8 CR)",
                    accentColor = NeonBlue,
                    modifier = Modifier.testTag("hub_pill_threejs"),
                    onClick = {
                        if (selectedWebMode == WebViewRenderMode.THREE_JS_3D_CAD) {
                            selectedWebMode = null
                        } else {
                            pendingHubQuote = TokenPricingEngine.calculateQuote(
                                context = context,
                                actionType = DigitalGoodActionType.THREE_JS_SCENE,
                                customDescription = "AiForge PBR 3D Scene Studio"
                            )
                            pendingHubAction = {
                                selectedWebMode = WebViewRenderMode.THREE_JS_3D_CAD
                                statusBannerText = "3D STL SCENE STUDIO ACTIVE BELOW"
                            }
                        }
                    }
                )
                CapabilityPill(
                    title = "AiForge Starship",
                    subtitle = "3D Bloom Cinema",
                    accentColor = NeonCyan,
                    modifier = Modifier.testTag("hub_pill_starship"),
                    onClick = {
                        if (selectedWebMode == WebViewRenderMode.AIFORGE_STARSHIP) {
                            selectedWebMode = null
                        } else {
                            selectedWebMode = WebViewRenderMode.AIFORGE_STARSHIP
                            statusBannerText = "AIFORGE INTERSTELLAR SPACESHIP 3D BLOOM CINEMA ACTIVE BELOW"
                        }
                    }
                )
                CapabilityPill(
                    title = "Text → Video",
                    subtitle = "Cinema (16:9 / 9:16)",
                    accentColor = NeonAmber,
                    modifier = Modifier.testTag("hub_pill_text_to_video"),
                    onClick = {
                        onInjectPromptAndMode(
                            "Cinematic golden-hour aerial shot flying over ocean cliffs and glowing city skyline, smooth camera glide",
                            "VIDEOS",
                            DigitalGoodActionType.CREATE_SHORT_VIDEO
                        )
                        onScrollToTop()
                        statusBannerText = "AI TEXT-TO-VIDEO READY AT TOP (16:9 OR 9:16)"
                    }
                )
                CapabilityPill(
                    title = "Animate Image → Video",
                    subtitle = "Pick Photo → Motion (12–32 CR)",
                    accentColor = NeonViolet,
                    modifier = Modifier.testTag("hub_pill_animate_video"),
                    onClick = {
                        onInjectPromptAndMode(
                            "Animate uploaded photo with smooth cinematic camera motion and natural lighting",
                            "VIDEOS",
                            DigitalGoodActionType.ANIMATE_IMAGE_TO_VIDEO
                        )
                        onScrollToTop()
                        onLaunchPhotoPicker()
                        statusBannerText = "IMAGE-TO-VIDEO ARMED • SELECT A PHOTO TO ANIMATE"
                    }
                )
                CapabilityPill(
                    title = "Create & Edit Images",
                    subtitle = "Upload to Fix or Recreate (5–6 CR)",
                    accentColor = NeonBlue,
                    modifier = Modifier.testTag("hub_pill_edit_image"),
                    onClick = {
                        onInjectPromptAndMode(
                            "Fix and enhance uploaded image lighting, clarity, and natural detail",
                            "IMAGES",
                            DigitalGoodActionType.EDIT_REMIX_IMAGE
                        )
                        onScrollToTop()
                        onLaunchPhotoPicker()
                        statusBannerText = "IMAGE FIX & RECREATE ARMED • SELECT A PHOTO TO EDIT"
                    }
                )
                CapabilityPill(
                    title = "Live Web Search",
                    subtitle = "Grounded Prompt (2 CR)",
                    accentColor = NeonGreen,
                    modifier = Modifier.testTag("hub_pill_google_search"),
                    onClick = {
                        onInjectPromptAndMode(
                            "[Web Search Grounded: 2026 Photorealistic Architecture & Design] Modern sunlit glass pavilion overlooking mountains",
                            "IMAGES",
                            DigitalGoodActionType.GOOGLE_SEARCH_GROUNDING
                        )
                        onScrollToTop()
                        statusBannerText = "WEB SEARCH LIVE GROUNDING INJECTED INTO PROMPT"
                    }
                )
                CapabilityPill(
                    title = "Voice Conversations",
                    subtitle = "Speak AI Prompt (Live Mic)",
                    accentColor = NeonRed,
                    modifier = Modifier.testTag("hub_pill_voice"),
                    onClick = {
                        onScrollToTop()
                        onTriggerVoicePrompt()
                        statusBannerText = "SPEAK-TO-CREATE VOICE MIC LAUNCHED"
                    }
                )
                CapabilityPill(
                    title = "Transcribe Audio",
                    subtitle = "Voice → Text Prompt",
                    accentColor = NeonAmber,
                    modifier = Modifier.testTag("hub_pill_transcribe"),
                    onClick = {
                        onScrollToTop()
                        onTriggerVoicePrompt()
                        statusBannerText = "VOICE TRANSCRIPTION LAUNCHED INTO PROMPT BOX"
                    }
                )
            }

            // Expandable Interactive WebGL Preview (Three.js 3D Scene / Playable 3D Game / Starship)
            AnimatedVisibility(visible = selectedWebMode != null) {
                selectedWebMode?.let { mode ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Web3dCadAndVideoWebView(
                            mode = mode,
                            allowedModes = allowedWebModes
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                onClick = onOpen3dViewer,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Open Full 3D STL Studio", color = NeonBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = onOpenVideoEditor,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Open Full Video Editor", color = NeonViolet, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = { selectedWebMode = null },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Close Preview", color = NeonRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Plans & Credit Usage Trigger Bar (Graphics/GPU controls removed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.16f))
                    .border(1.dp, NeonOrange.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CreditCard,
                        contentDescription = null,
                        tint = NeonOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "${allowanceState.activePlan.displayName} • ${
                                if (allowanceState.isUnlimitedAdmin) "Unlimited"
                                else "${allowanceState.remainingPlanAllowance} Plan + ${allowanceState.sparkTokens} Spark"
                            }",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "View credit costs, token packs & usage counts",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { showBillingAndCountsMatrix = !showBillingAndCountsMatrix },
                    border = BorderStroke(1.dp, NeonOrange),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("hub_plans_counts_button")
                ) {
                    Text(
                        if (showBillingAndCountsMatrix) "Hide Plans" else "Plans & Usage",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonOrange
                    )
                }
            }

            // Expandable Subscription Plans, Spark Token Packages & Credit Usage Breakdown
            AnimatedVisibility(visible = showBillingAndCountsMatrix) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.18f))
                        .border(1.5.dp, NeonViolet, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PLANS, TOKEN PACKS & CREDIT USAGE",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeonOrange,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Used: $totalCreditsCharged CR",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeonGreen,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Text(
                        text = "• Active Plan: ${allowanceState.activePlan.displayName} (${allowanceState.activePlan.priceLabel}) — Remaining: ${if (allowanceState.isUnlimitedAdmin) "UNLIMITED (ADMIN)" else "${allowanceState.remainingPlanAllowance}/${allowanceState.activePlan.monthlyLimit} Plan + ${allowanceState.sparkTokens} Spark Tokens"}",
                        fontSize = 12.sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = "• Plans: Free Starter (5 CR, $0) • Pro Plus (100 CR/mo, $9.99, -10% cost) • Creator Pro (800 CR/mo, $49.99, -20% cost) • Enterprise Sovereign (5,000 CR/mo, $199.99, -25% cost)",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )

                    Text(
                        text = "• Token Packs: ${TokenPackage.entries.size} Packs ($2.99 / 50 CR up to $500.00 / 20,000 CR non-expiring)",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )

                    HorizontalDivider(color = NeonBlue.copy(alpha = 0.35f))

                    // Per-Capability Live Credit Cost & Usage Counter Table
                    DigitalGoodActionType.entries.take(12).chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { action ->
                                val quote = TokenPricingEngine.calculateQuote(
                                    context = context,
                                    actionType = action,
                                    durationSeconds = if (action.featureSlotKey == "VIDEO") 15 else 0
                                )
                                val count = allowanceManager.getCapabilityUsageCount(action.name)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = 0.22f))
                                        .border(0.8.dp, NeonBlue.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                        .padding(6.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = action.title.take(26),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${if (quote.isAdminExempt) "0 CR (Admin)" else "${quote.finalCreditCost} CR"} • Uses: $count",
                                            fontSize = 12.sp,
                                            color = NeonGreen,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ElevatedButton(
                        onClick = onOpenLimitsAndPackages,
                        colors = ButtonDefaults.elevatedButtonColors(
                            containerColor = NeonBlue,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                    ) {
                        Text(
                            text = "OPEN FULL SUBSCRIPTION & SPARK TOKEN STORE",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Master Admin Only Developer & Infrastructure Tools Strip (Hidden from regular users)
            if (isMasterAdmin) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(NeonAmber.copy(alpha = 0.08f))
                        .border(1.2.dp, NeonAmber.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                        .testTag("hub_admin_tools_section"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Admin tools",
                            tint = NeonAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "ADMIN DEV & INFRASTRUCTURE TOOLS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = NeonAmber,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CapabilityPill(
                            title = "Web Console 60FPS",
                            subtitle = "Desktop Web Studio",
                            accentColor = NeonGreen,
                            modifier = Modifier.testTag("hub_pill_web_console"),
                            onClick = {
                                if (selectedWebMode == WebViewRenderMode.DESKTOP_WEB_CONSOLE) {
                                    selectedWebMode = null
                                } else {
                                    selectedWebMode = WebViewRenderMode.DESKTOP_WEB_CONSOLE
                                    statusBannerText = "AIFORGE 60FPS WEB CONSOLE ACTIVE BELOW"
                                }
                            }
                        )
                        CapabilityPill(
                            title = "Database & Auth",
                            subtitle = "Firestore + Google Auth",
                            accentColor = NeonViolet,
                            modifier = Modifier.testTag("hub_pill_firestore_auth"),
                            onClick = {
                                onOpenCloudAndAuth()
                                statusBannerText = "OPENED ACCOUNT, CLOUD FIRESTORE SYNC & ALLOWANCE INSPECTOR"
                            }
                        )
                        CapabilityPill(
                            title = "SQL Database",
                            subtitle = "Room SQLite + Cloud Sync",
                            accentColor = NeonBlue,
                            modifier = Modifier.testTag("hub_pill_sql_db"),
                            onClick = {
                                onOpenCloudAndAuth()
                                statusBannerText = "OPENED LOCAL ROOM SQLITE & CLOUD SYNC STATUS"
                            }
                        )
                    }

                    Text(
                        text = "STATUS :: $statusBannerText",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonGreen,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }

    pendingHubQuote?.let { quote ->
        PreFlightCreditConfirmationDialog(
            quote = quote,
            onConfirmProceed = {
                val action = pendingHubAction
                pendingHubQuote = null
                pendingHubAction = null
                action?.invoke()
            },
            onCancel = {
                pendingHubQuote = null
                pendingHubAction = null
            },
            onNavigateToUpgradeOrTokens = {
                pendingHubQuote = null
                pendingHubAction = null
                onOpenLimitsAndPackages()
            }
        )
    }
}

@Composable
private fun CapabilityPill(
    title: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.16f))
            .border(1.6.dp, accentColor.copy(alpha = 0.88f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = TextSecondary
            )
        }
    }
}
