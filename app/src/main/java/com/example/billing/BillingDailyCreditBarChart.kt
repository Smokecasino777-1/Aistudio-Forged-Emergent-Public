package com.example.billing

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.backlitTitleStyle
import com.example.ui.theme.neonEdgeBloom
import com.example.ui.theme.rememberAiEdgePulse
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottomAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStartAxis
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import java.util.Locale

/**
 * Vico Bar Chart displaying daily Forge Credit consumption over the last 30 days
 * inside the Billing Modal, Upgrade Subscription Screen, and Billing Ledger.
 */
@Composable
fun BillingDailyCreditBarChart(
    modifier: Modifier = Modifier,
    compactMode: Boolean = false
) {
    val context = LocalContext.current
    val creditTxManager = remember { CreditTransactionManager.getInstance(context) }
    val transactions by creditTxManager.transactions.collectAsState()

    val summary = remember(transactions) {
        build30DayCreditConsumptionSummary(transactions)
    }

    val columnModelProducer = remember { CartesianChartModelProducer() }

    LaunchedEffect(summary) {
        columnModelProducer.runTransaction {
            columnSeries {
                series(summary.points.map { it.creditsUsed })
            }
        }
    }

    val aiPulse = rememberAiEdgePulse(idleAlpha = 0.80f)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .neonEdgeBloom(
                cornerRadius = 16.dp,
                primaryAccent = EmeraldAccent,
                secondaryAccent = NeonViolet,
                intensity = 0.82f + 0.30f * aiPulse.stormFlashIntensity,
                isPulsing = aiPulse.isActive
            )
            .testTag("billing_vico_credit_bar_chart_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0x4004140D)),
        border = BorderStroke(1.4.dp, aiPulse.edgeBrush(EmeraldAccent, NeonViolet))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compactMode) 14.dp else 18.dp),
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
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(NeonViolet.copy(alpha = 0.20f))
                            .border(1.dp, NeonViolet, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = "30-Day Credit Consumption Bar Chart",
                            tint = NeonViolet,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "DAILY CREDIT CONSUMPTION (LAST 30 DAYS)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = NeonCyan,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = "${summary.points.first().dayLabel} – ${summary.points.last().dayLabel} • Vico Bar Chart Ledger",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .background(NeonLime.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                        .border(1.dp, NeonLime.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${summary.activeDaysCount}/30 ACTIVE DAYS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = NeonLime
                    )
                }
            }

            // 30-Day Summary KPIs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(CyberSurfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                        .testTag("billing_vico_30d_total_credits")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("30D USED", fontSize = 10.sp, color = TextMuted, fontFamily = FontFamily.Monospace)
                    }
                    Text(
                        text = "${summary.totalCredits30Days} CR",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(CyberSurfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .border(1.dp, NeonViolet.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                        .testTag("billing_vico_daily_avg_credits")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("DAILY AVG", fontSize = 10.sp, color = TextMuted, fontFamily = FontFamily.Monospace)
                    }
                    Text(
                        text = String.format(Locale.US, "%.1f CR/d", summary.averageDailyCredits),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(CyberSurfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .border(1.dp, NeonLime.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                        .testTag("billing_vico_peak_day_credits")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = NeonLime, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PEAK (${summary.peakDayLabel.uppercase()})", fontSize = 10.sp, color = TextMuted, fontFamily = FontFamily.Monospace)
                    }
                    Text(
                        text = "${summary.peakCreditsUsed} CR",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonLime
                    )
                }
            }

            // Vico Column/Bar CartesianChartHost
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0x52020B07), RoundedCornerShape(12.dp))
                    .border(1.dp, CyberBorder.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                    .padding(10.dp)
                    .testTag("billing_vico_credit_bar_chart_host")
            ) {
                CartesianChartHost(
                    chart = rememberCartesianChart(
                        rememberColumnCartesianLayer(),
                        startAxis = rememberStartAxis(),
                        bottomAxis = rememberBottomAxis()
                    ),
                    modelProducer = columnModelProducer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compactMode) 150.dp else 190.dp)
                )
            }
        }
    }
}
