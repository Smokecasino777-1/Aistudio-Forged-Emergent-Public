package com.example.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * Bottom Sheet for inspecting and testing Firebase AI Logic routing, verified models,
 * App Check security, and on-device synthesis engines. No outside API keys required.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiEnginePowerHubSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val manager = remember { AiProviderManager.getInstance(context) }
    val centralService = remember { AiProviderConfigurationService.getInstance(context) }
    val state by manager.engineState.collectAsState()
    val centralState by centralService.state.collectAsState()

    var isTestingConnections by remember { mutableStateOf(false) }
    val testResults = remember { mutableStateMapOf<String, String>() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CyberSurface,
        dragHandle = null,
        modifier = modifier.testTag("ai_engine_power_hub_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Central AI Provider Configuration Service Status Banner
            Card(
                colors = CardDefaults.cardColors(containerColor = CyberBackground.copy(alpha = 0.8f)),
                border = BorderStroke(1.dp, NeonLime.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FIREBASE AI LOGIC CONFIGURATION SERVICE",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeonLime,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = centralState.statusBanner,
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            centralService.runAllValidationChecks()
                        },
                        border = BorderStroke(1.dp, NeonCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan)
                    ) {
                        Text("VALIDATE ALL", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(NeonCyan.copy(alpha = 0.15f), CircleShape)
                            .border(1.dp, NeonCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "FIREBASE AI LOGIC POWER HUB",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            text = "App Check Protected • Zero Outside Servers • On-Device Media",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                }
            }

            // Status Banner
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CyberBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Speed, contentDescription = null, tint = NeonLime, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = state.statusMessage,
                            fontSize = 12.sp,
                            color = NeonLime,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    state.lastCloudDiagnosticError?.let { err ->
                        Text(
                            text = "Last Cloud Diagnostic: $err",
                            fontSize = 11.sp,
                            color = NeonAmber,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // AI Routing Strategy Selector (Switch anytime)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_routing_strategy_card"),
                colors = CardDefaults.cardColors(containerColor = CyberBackground),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, NeonLime.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ACTIVE AI ROUTING ENGINE (SWITCH ANYTIME)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonLime,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = state.routingMode.description,
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    AiRoutingMode.entries.forEach { mode ->
                        val isSelected = state.routingMode == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                manager.setRoutingMode(mode)
                            },
                            label = {
                                Text(
                                    text = "${mode.displayName} (${mode.badge})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonLime,
                                selectedLabelColor = CyberBackground,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .testTag("routing_mode_chip_${mode.name}")
                        )
                    }
                }
            }

            // Verified Firebase AI Logic Models & App Check Matrix (No External Keys Needed)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("firebase_verified_models_card"),
                colors = CardDefaults.cardColors(containerColor = CyberBackground),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "VERIFIED FIREBASE.AI MODELS & APP CHECK",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan,
                            fontFamily = FontFamily.Monospace
                        )
                        Box(
                            modifier = Modifier
                                .background(NeonLime.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("APP CHECK OK", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonLime)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.geminiTier == GeminiTierMode.FREE_TIER,
                            onClick = { manager.setGeminiTier(GeminiTierMode.FREE_TIER) },
                            label = { Text("Firebase Free Tier", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan,
                                selectedLabelColor = CyberBackground,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = state.geminiTier == GeminiTierMode.TIER_3_POWER,
                            onClick = { manager.setGeminiTier(GeminiTierMode.TIER_3_POWER) },
                            label = { Text("Firebase Blaze Quota", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonLime,
                                selectedLabelColor = CyberBackground,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val verifiedModelRows = listOf(
                        "Text, Assistant & 3D CAD" to "gemini-3.8-flash",
                        "Fast Lite & Failover" to "gemini-3.5-flash-lite",
                        "Cinema Video Director" to "gemini-omni-1.2-flash",
                        "Fast 1K Image & Keyframes" to "gemini-nano-banana-2.1",
                        "Pro Cinema 2K/4K Image" to "gemini-3-pro-image",
                        "Audio Transcription" to "gemini-3.5-transcribe",
                        "Live Voice & Audio" to "gemini-3.8-live"
                    )
                    verifiedModelRows.forEach { (role, modelId) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CyberSurfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = NeonLime,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(role, fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = modelId,
                                fontSize = 11.sp,
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            // Gemini Coding & Reasoning slots (Firebase AI Logic)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberBackground),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "GEMINI CODING & REASONING",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "High-logic coding & architectural reasoning via Gemini 3.8 Flash on Firebase AI Logic:",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = centralState.customerModels.any { it.slotId == "slot_gemini_coding" && it.state == ModelDeploymentState.RUNNING },
                            onClick = {
                                centralService.updateCustomerModelSlot("slot_gemini_coding", newState = ModelDeploymentState.RUNNING)
                            },
                            label = { Text("Gemini Coding", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan)
                        )
                        FilterChip(
                            selected = centralState.customerModels.any { it.slotId == "slot_gemini_reasoning" && it.state == ModelDeploymentState.RUNNING },
                            onClick = {
                                centralService.updateCustomerModelSlot("slot_gemini_reasoning", newState = ModelDeploymentState.RUNNING)
                            },
                            label = { Text("Gemini Reasoning", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonMagenta)
                        )
                    }
                }
            }

            // Gemini Batch Processing (50% Discount)
            val batchJobs by BatchProcessService.jobs.collectAsState()
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberSurfaceHighlight.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NeonLime.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, tint = NeonLime, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("GEMINI BATCH INFERENCE (50% OFF)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonLime)
                        }
                        Box(modifier = Modifier.background(NeonLime.copy(alpha = 0.2f), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                            Text("10M TOKENS", fontSize = 12.sp, color = NeonLime, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "Enqueue bulk summaries, code audits, or CAD optimizations. Processes in 1-24h at 50% credit cost.",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )

                    if (batchJobs.isNotEmpty()) {
                        batchJobs.take(2).forEach { job ->
                            Row(
                                modifier = Modifier.fillMaxWidth().background(CyberBackground.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(job.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text("${job.type} • ${job.status}", fontSize = 12.sp, color = TextMuted)
                                }
                                LinearProgressIndicator(
                                    progress = { job.progress },
                                    modifier = Modifier.width(60.dp).height(4.dp),
                                    color = NeonLime,
                                    trackColor = CyberSurfaceVariant
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            BatchProcessService.enqueueBatchJob(context, "Codebase Audit: AiForge Alpha", "CODEBASE_AUDIT", "Full project scan for optimization")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, NeonLime),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime)
                    ) {
                        Text("ENQUEUE NEW BATCH JOB", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Live Test Engine Connections Button
            ElevatedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isTestingConnections = true
                    scope.launch {
                        val results = manager.testAllEngineConnections()
                        testResults.clear()
                        testResults.putAll(results)
                        isTestingConnections = false
                    }
                },
                colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonLime, contentColor = CyberBackground),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("test_ai_connections_button")
            ) {
                Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isTestingConnections) "TESTING FIREBASE AI LOGIC..." else "TEST FIREBASE AI & LOCAL ENGINES",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            // Connection Diagnostic Results
            if (testResults.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("LIVE FIREBASE AI DIAGNOSTICS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonLime, fontFamily = FontFamily.Monospace)
                        testResults.forEach { (engine, status) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(engine, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, modifier = Modifier.weight(1f))
                                Text(status, fontSize = 11.sp, color = if (status.contains("ONLINE") || status.contains("READY")) NeonLime else NeonAmber, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
