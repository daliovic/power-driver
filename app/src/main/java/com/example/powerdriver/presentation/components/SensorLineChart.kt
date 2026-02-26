package com.example.powerdriver.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.powerdriver.presentation.data.ChartPoint
import com.example.powerdriver.presentation.data.TimeWindow
import com.example.powerdriver.ui.theme.AccentBlue
import com.example.powerdriver.ui.theme.CardBorder
import com.example.powerdriver.ui.theme.DarkSurface
import com.example.powerdriver.ui.theme.GaugeRed
import com.example.powerdriver.ui.theme.GaugeTrack
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextSecondary

private val ChartOrange = Color(0xFFF97316)

@Composable
fun SensorLineChart(
    rpmData: List<ChartPoint>,
    speedData: List<ChartPoint>,
    timeWindow: TimeWindow,
    isPaused: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    val now = if (rpmData.isNotEmpty() || speedData.isNotEmpty()) {
        maxOf(
            rpmData.maxOfOrNull { it.timestampMs } ?: 0L,
            speedData.maxOfOrNull { it.timestampMs } ?: 0L,
        )
    } else System.currentTimeMillis()
    val windowStart = now - timeWindow.durationMs
    // Pre-scale speed data to RPM range outside draw lambda
    val scaledSpeedData = speedData.map { ChartPoint(it.timestampMs, it.value * 35f) }

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(shape)
                .background(DarkSurface.copy(alpha = 0.5f))
                .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape),
        ) {
            // Y-axis labels
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 8.dp, bottom = 12.dp)
                    .height(256.dp),
            ) {
                val labels = listOf("8k", "6k", "4k", "2k", "0")
                labels.forEachIndexed { index, label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    if (index < labels.size - 1) {
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 8.dp, end = 32.dp, top = 12.dp, bottom = 12.dp),
            ) {
                val maxY = 8000f // RPM scale max
                val chartWidth = size.width
                val chartHeight = size.height

                // Grid lines
                for (i in 0..4) {
                    val y = chartHeight * i / 4f
                    drawLine(
                        color = GaugeTrack.copy(alpha = 0.3f),
                        start = Offset(0f, y),
                        end = Offset(chartWidth, y),
                        strokeWidth = 1f,
                    )
                }

                // Draw RPM line (blue, solid)
                drawSensorLine(
                    data = rpmData,
                    windowStart = windowStart,
                    windowEnd = now,
                    maxY = maxY,
                    chartWidth = chartWidth,
                    chartHeight = chartHeight,
                    lineColor = AccentBlue,
                    fillColor = AccentBlue,
                    dashed = false,
                )

                // Draw Speed line (orange, dashed) — pre-scaled to RPM range
                drawSensorLine(
                    data = scaledSpeedData,
                    windowStart = windowStart,
                    windowEnd = now,
                    maxY = maxY,
                    chartWidth = chartWidth,
                    chartHeight = chartHeight,
                    lineColor = ChartOrange,
                    fillColor = ChartOrange,
                    dashed = true,
                )

                // Live indicator line
                if (!isPaused && (rpmData.isNotEmpty() || speedData.isNotEmpty())) {
                    val liveX = chartWidth * 0.98f
                    drawLine(
                        color = GaugeRed,
                        start = Offset(liveX, 0f),
                        end = Offset(liveX, chartHeight),
                        strokeWidth = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)),
                    )
                }
            }

            // LIVE badge
            if (!isPaused && (rpmData.isNotEmpty() || speedData.isNotEmpty())) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 40.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(GaugeRed)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "LIVE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White,
                    )
                }
            }
        }

        // X-axis time labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 4.dp),
        ) {
            val labels = when (timeWindow) {
                TimeWindow.THIRTY_SECONDS -> listOf("-30s", "-20s", "-10s", "Now")
                TimeWindow.ONE_MINUTE -> listOf("-60s", "-40s", "-20s", "Now")
                TimeWindow.FIVE_MINUTES -> listOf("-5m", "-3m", "-1m", "Now")
            }
            labels.forEachIndexed { index, label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                if (index < labels.size - 1) {
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private const val MAX_DRAW_POINTS = 150

private fun DrawScope.drawSensorLine(
    data: List<ChartPoint>,
    windowStart: Long,
    windowEnd: Long,
    maxY: Float,
    chartWidth: Float,
    chartHeight: Float,
    lineColor: Color,
    fillColor: Color,
    dashed: Boolean,
) {
    if (data.size < 2) return
    val windowDuration = (windowEnd - windowStart).toFloat().coerceAtLeast(1f)

    // Downsample if we have more points than pixels warrant
    val sampled = if (data.size > MAX_DRAW_POINTS) {
        val step = data.size.toFloat() / MAX_DRAW_POINTS
        List(MAX_DRAW_POINTS) { i -> data[(i * step).toInt().coerceAtMost(data.lastIndex)] }
    } else data

    // Map to screen coordinates in one pass, building both paths
    val fillPath = Path()
    val linePath = Path()
    var first = true

    for (pt in sampled) {
        val x = (((pt.timestampMs - windowStart).toFloat() / windowDuration) * chartWidth)
            .coerceIn(0f, chartWidth)
        val y = ((1f - pt.value / maxY) * chartHeight).coerceIn(0f, chartHeight)
        if (first) {
            fillPath.moveTo(x, chartHeight)
            fillPath.lineTo(x, y)
            linePath.moveTo(x, y)
            first = false
        } else {
            fillPath.lineTo(x, y)
            linePath.lineTo(x, y)
        }
    }

    // Close fill path
    val lastPt = sampled.last()
    val lastX = (((lastPt.timestampMs - windowStart).toFloat() / windowDuration) * chartWidth)
        .coerceIn(0f, chartWidth)
    fillPath.lineTo(lastX, chartHeight)
    fillPath.close()

    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            colors = listOf(fillColor.copy(alpha = 0.25f), fillColor.copy(alpha = 0f)),
        ),
    )

    val strokeStyle = if (dashed) {
        Stroke(
            width = 2.5f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 4f)),
        )
    } else {
        Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    }
    drawPath(path = linePath, color = lineColor, style = strokeStyle)
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun SensorLineChartPreview() {
    val now = System.currentTimeMillis()
    val rpmData = (0..30).map { i ->
        ChartPoint(
            now - (30 - i) * 1000L,
            (3000 + 2000 * kotlin.math.sin(i * 0.3)).toFloat(),
        )
    }
    val speedData = (0..30).map { i ->
        ChartPoint(
            now - (30 - i) * 1000L,
            (80 + 40 * kotlin.math.sin(i * 0.3)).toFloat(),
        )
    }
    PowerDriverTheme {
        SensorLineChart(
            rpmData = rpmData,
            speedData = speedData,
            timeWindow = TimeWindow.THIRTY_SECONDS,
            isPaused = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        )
    }
}
