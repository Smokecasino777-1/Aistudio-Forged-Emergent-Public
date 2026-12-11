package com.example.limits

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class DailySparkConsumption(
    val dayLabel: String,
    val tokenCount: Int,
    val costUsd: Double
)

@Composable
fun SparkTokenConsumptionChart(
    modifier: Modifier = Modifier
) {
    val consumptionData = listOf(
        DailySparkConsumption("Mon", 140, 0.14),
        DailySparkConsumption("Tue", 280, 0.28),
        DailySparkConsumption("Wed", 195, 0.20),
        DailySparkConsumption("Thu", 450, 0.45),
        DailySparkConsumption("Fri", 320, 0.32),
        DailySparkConsumption("Sat", 680, 0.68),
        DailySparkConsumption("Sun", 510, 0.51)
    )

    val maxTokens = consumptionData.maxOfOrNull { it.tokenCount }?.toFloat() ?: 800f
    val totalWeeklyTokens = consumptionData.sumOf { it.tokenCount }
    val totalWeeklyCost = consumptionData.sumOf { it.costUsd }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Column {
                        Text(
                            text = "DAILY SPARK TOKEN CONSUMPTION",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "D3 / Recharts-style usage graph (Past 7 Days)",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .background(NeonCyan.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$totalWeeklyTokens Sparks (\$${String.format("%.2f", totalWeeklyCost)})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // D3/Recharts-style Visual Graph Canvas
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.5.dp, CyberBorder)
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = size.width
                        val height = size.height - 24.dp.toPx() // Leave room for X-axis labels
                        val barWidth = width / (consumptionData.size * 2f)
                        val spacing = barWidth

                        // Draw background grid lines
                        for (i in 0..3) {
                            val y = height * (i / 3f)
                            drawLine(
                                color = CyberBorder.copy(alpha = 0.4f),
                                start = Offset(0f, y),
                                end = Offset(width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val points = mutableListOf<Offset>()

                        consumptionData.forEachIndexed { index, data ->
                            val x = spacing + index * (barWidth * 2f) + barWidth / 2f
                            val normalizedHeight = (data.tokenCount / maxTokens) * height
                            val y = height - normalizedHeight

                            points.add(Offset(x, y))

                            // Draw glowing bar
                            drawRect(
                                brush = Brush.verticalGradient(
                                    listOf(NeonCyan, NeonMagenta.copy(alpha = 0.7f)),
                                    startY = y,
                                    endY = height
                                ),
                                topLeft = Offset(x - barWidth / 3f, y),
                                size = Size(barWidth * 2f / 3f, normalizedHeight)
                            )
                        }

                        // Draw trend line (Recharts style)
                        if (points.size > 1) {
                            val path = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 0 until points.size - 1) {
                                    val p1 = points[i]
                                    val p2 = points[i + 1]
                                    val controlPoint1 = Offset((p1.x + p2.x) / 2f, p1.y)
                                    val controlPoint2 = Offset((p1.x + p2.x) / 2f, p2.y)
                                    cubicTo(controlPoint1.x, controlPoint1.y, controlPoint2.x, controlPoint2.y, p2.x, p2.y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = NeonCyan,
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }

                        // Draw data points
                        points.forEach { pt ->
                            drawCircle(
                                color = NeonCyan,
                                radius = 4.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = CyberBackground,
                                radius = 2.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }
            }

            // X-Axis Day Labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                consumptionData.forEach { data ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = data.dayLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "${data.tokenCount}sp",
                            fontSize = 12.sp,
                            color = NeonCyan,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}
