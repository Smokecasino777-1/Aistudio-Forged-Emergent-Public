package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.ConnectivityHealthLevel
import com.example.ai.EndpointHealthProbe
import com.example.ai.TunnelHealthMonitor
import com.example.ai.TunnelHealthState
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val StatusGreenDot = Color(0xFF00FF66)
private val StatusAmberDot = Color(0xFFFFB300)

/**
 * Master Admin Live Latency & Tunnel Reconnect Sheet.
 * Launched when tapping the Admin-only connectivity badge in AiForgeTopBar.
 */
@Composable
fun ConnectivityDiagnosticsSheet(
    healthState: TunnelHealthState,
    onProbeNow: () -> Unit,
    onReconnectTunnel: () -> Unit,
    onToggleMaintenance: (Boolean) -> Unit,
    onShowAiPowerHub: () -> Unit,
    onDismiss: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val sheetBg = if (isLight) Color(0xFFF8FAFC) else CyberDrawerSurface
    val cardBg = if (isLight) Color.White else CyberSurfaceHighlight
    val headingColor = if (isLight) Color(0xFF0F172A) else Color(0xFFF0F9FF)
    val subTextColor = if (isLight) Color(0xFF475569) else TextSecondary

    val overallDotColor = if (healthState.overallLevel == ConnectivityHealthLevel.ONLINE) {
        StatusGreenDot
    } else {
        StatusAmberDot
    }
    val overallLabelColor = when {
        healthState.overallLevel == ConnectivityHealthLevel.ONLINE && isLight -> Color(0xFF047857)
        healthState.overallLevel == ConnectivityHealthLevel.ONLINE -> StatusGreenDot
        isLight -> Color(0xFFB45309)
        else -> StatusAmberDot
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(
                    width = 1.6.dp,
                    color = SolidEdgeGlow.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(20.dp)
                )
                .testTag("connectivity_diagnostics_sheet"),
            color = sheetBg,
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(overallDotColor.copy(alpha = 0.16f))
                                .border(1.2.dp, overallDotColor, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NetworkCheck,
                                contentDescription = "Firebase AI Logic and App Check diagnostics",
                                tint = overallLabelColor
                            )
                        }
                        Column {
                            Text(
                                text = "Firebase AI & App Check Telemetry",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = headingColor
                            )
                            Text(
                                text = "Master Admin Diagnostics • Latency Ceiling ${TunnelHealthMonitor.HIGH_LATENCY_THRESHOLD_MS}ms",
                                fontSize = 11.sp,
                                color = subTextColor
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("connectivity_sheet_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close connectivity diagnostics",
                            tint = headingColor
                        )
                    }
                }

                // Overall Health Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(overallDotColor.copy(alpha = 0.12f))
                        .border(1.dp, overallDotColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(overallDotColor)
                        )
                        Column {
                            Text(
                                text = "${healthState.overallLevel.displayTitle.uppercase()} • ${healthState.badgeLabel}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = overallLabelColor,
                                modifier = Modifier.testTag("connectivity_overall_status_text")
                            )
                            Text(
                                text = healthState.lastReconnectStatus,
                                fontSize = 11.sp,
                                color = subTextColor
                            )
                        }
                    }

                    if (healthState.isProbing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = NeonCyan
                        )
                    } else {
                        Text(
                            text = "AVG ${healthState.averageLatencyMs}ms",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = headingColor
                        )
                    }
                }

                // Live Latency History Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardBg)
                        .border(1.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "RECENT PROBE RTT HISTORY (MS)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = subTextColor
                    )
                    val maxSample = (healthState.latencyHistoryMs.maxOrNull() ?: 100L).coerceAtLeast(100L)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        healthState.latencyHistoryMs.forEach { sampleMs ->
                            val ratio = (sampleMs.toFloat() / maxSample.toFloat()).coerceIn(0.16f, 1f)
                            val barColor = if (sampleMs >= TunnelHealthMonitor.HIGH_LATENCY_THRESHOLD_MS) {
                                StatusAmberDot
                            } else {
                                StatusGreenDot
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(ratio)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(barColor.copy(alpha = 0.85f))
                            )
                        }
                    }
                }

                // Endpoint Probe Cards
                EndpointProbeCard(
                    probe = healthState.apiProbe,
                    cardBg = cardBg,
                    headingColor = headingColor,
                    subTextColor = subTextColor,
                    isLight = isLight,
                    modifier = Modifier.testTag("probe_card_ai_api")
                )

                EndpointProbeCard(
                    probe = healthState.webSocketProbe,
                    cardBg = cardBg,
                    headingColor = headingColor,
                    subTextColor = subTextColor,
                    isLight = isLight,
                    modifier = Modifier.testTag("probe_card_ws_tunnel")
                )

                // Maintenance Mode Switch (Admin Amber Gate)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardBg)
                        .border(1.dp, StatusAmberDot.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = if (isLight) Color(0xFFB45309) else StatusAmberDot,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Maintenance Mode Override",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = headingColor
                            )
                            Text(
                                text = "Broadcast Amber maintenance status across Admin header",
                                fontSize = 11.sp,
                                color = subTextColor
                            )
                        }
                    }
                    Switch(
                        checked = healthState.isMaintenanceOverride,
                        onCheckedChange = onToggleMaintenance,
                        modifier = Modifier.testTag("connectivity_maintenance_switch")
                    )
                }

                // Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onProbeNow,
                        enabled = !healthState.isProbing,
                        border = BorderStroke(1.2.dp, NeonCyan),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("connectivity_reprobe_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Re-Probe", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    Button(
                        onClick = onReconnectTunnel,
                        enabled = !healthState.isProbing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonGreen,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("connectivity_reconnect_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Router,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Re-Validate", fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onShowAiPowerHub()
                    },
                    border = BorderStroke(1.dp, NeonViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("connectivity_open_power_hub_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = NeonViolet,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Open AI Engine Power Hub",
                        color = if (isLight) Color(0xFF6D28D9) else NeonViolet,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun EndpointProbeCard(
    probe: EndpointHealthProbe,
    cardBg: Color,
    headingColor: Color,
    subTextColor: Color,
    isLight: Boolean,
    modifier: Modifier = Modifier
) {
    val dotColor = if (probe.level == ConnectivityHealthLevel.ONLINE) StatusGreenDot else StatusAmberDot
    val statusTextColor = when {
        probe.level == ConnectivityHealthLevel.ONLINE && isLight -> Color(0xFF047857)
        probe.level == ConnectivityHealthLevel.ONLINE -> StatusGreenDot
        isLight -> Color(0xFFB45309)
        else -> StatusAmberDot
    }
    val checkedTime = if (probe.lastCheckedAtMs > 0L) {
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(probe.lastCheckedAtMs))
    } else {
        "Pending"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(cardBg)
            .border(1.dp, dotColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = probe.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = headingColor
                )
            }
            Text(
                text = "${probe.level.shortCode} • ${probe.latencyMs}ms",
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = statusTextColor
            )
        }
        Text(
            text = probe.endpointLabel,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            color = subTextColor
        )
        Text(
            text = "${probe.statusDetail} • Checked $checkedTime",
            fontSize = 11.sp,
            color = subTextColor
        )
    }
}
