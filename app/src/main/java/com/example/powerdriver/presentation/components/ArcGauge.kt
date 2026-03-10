package com.example.powerdriver.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.powerdriver.ui.theme.AccentBlue
import com.example.powerdriver.ui.theme.GaugeGreen
import com.example.powerdriver.ui.theme.GaugeRed
import com.example.powerdriver.ui.theme.GaugeTrack
import com.example.powerdriver.ui.theme.GaugeYellow
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextDisabled
import com.example.powerdriver.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin

private const val MAX_SPEED = 220f
private const val ARC_START_ANGLE = 150f
private const val ARC_SWEEP_ANGLE = 240f
private const val REDLINE_START = 0.85f // Speed fraction where redline ticks start

@Composable
fun ArcGauge(
    speed: Int?,
    rpm: Int?,
    modifier: Modifier = Modifier,
) {
    val targetFraction = if (speed != null) (speed.toFloat() / MAX_SPEED).coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f),
        label = "speed_arc",
    )

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        // Scale text relative to gauge width (baseline: 400dp)
        val scale = (maxWidth / 400.dp).coerceIn(0.5f, 1.5f)
        val speedFontSize = (57 * scale).sp   // displayLarge baseline
        val kmhFontSize = (14 * scale).sp     // labelLarge baseline
        val rpmLabelFontSize = (14 * scale).sp
        val rpmFontSize = (28 * scale).sp     // headlineMedium baseline
        val textSpacing = (12 * scale).dp

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .padding(16.dp)
        ) {
            val strokeWidth = 14.dp.toPx()
            val arcPadding = strokeWidth / 2 + 8.dp.toPx()
            val arcSize = Size(size.width - arcPadding * 2, size.width - arcPadding * 2)
            val topLeft = Offset(arcPadding, (size.height - arcSize.height) / 2)
            val cx = topLeft.x + arcSize.width / 2
            val cy = topLeft.y + arcSize.height / 2
            val radius = arcSize.width / 2

            // Track arc
            drawArc(
                color = GaugeTrack,
                startAngle = ARC_START_ANGLE,
                sweepAngle = ARC_SWEEP_ANGLE,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )

            if (speed != null && animatedFraction > 0.001f) {
                // Gradient arc fill using sweep gradient
                // Map color stops to the 240° arc range
                val gradientBrush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0f to AccentBlue,
                        ARC_START_ANGLE / 360f to AccentBlue,
                        (ARC_START_ANGLE + ARC_SWEEP_ANGLE * 0.25f) / 360f to GaugeGreen,
                        (ARC_START_ANGLE + ARC_SWEEP_ANGLE * 0.6f) / 360f to GaugeYellow,
                        (ARC_START_ANGLE + ARC_SWEEP_ANGLE * 0.85f) / 360f to GaugeRed,
                        (ARC_START_ANGLE + ARC_SWEEP_ANGLE) / 360f to GaugeRed,
                        1f to AccentBlue,
                    ),
                    center = Offset(cx, cy),
                )

                drawArc(
                    brush = gradientBrush,
                    startAngle = ARC_START_ANGLE,
                    sweepAngle = animatedFraction * ARC_SWEEP_ANGLE,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }

            // Redline ticks at the high end
            val tickCount = 3
            val tickLength = strokeWidth * 1.2f
            val tickStroke = 2.dp.toPx()
            for (i in 0 until tickCount) {
                val tickFraction = REDLINE_START + (1f - REDLINE_START) * i / (tickCount - 1)
                val tickAngle = Math.toRadians(
                    (ARC_START_ANGLE + tickFraction * ARC_SWEEP_ANGLE).toDouble()
                )
                val innerRadius = radius - strokeWidth / 2 - 4.dp.toPx()
                val outerRadius = innerRadius - tickLength
                val startX = cx + innerRadius * cos(tickAngle).toFloat()
                val startY = cy + innerRadius * sin(tickAngle).toFloat()
                val endX = cx + outerRadius * cos(tickAngle).toFloat()
                val endY = cy + outerRadius * sin(tickAngle).toFloat()
                drawLine(
                    color = GaugeRed.copy(alpha = 0.6f),
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = tickStroke,
                    cap = StrokeCap.Round,
                )
            }
        }

        // Center text
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(bottom = (8 * scale).dp),
        ) {
            // Speed (hero)
            Text(
                text = speed?.toString() ?: "---",
                fontSize = speedFontSize,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Normal,
                color = if (speed != null) MaterialTheme.colorScheme.onSurface else TextDisabled,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "KM/H",
                fontSize = kmhFontSize,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(textSpacing))
            // RPM (secondary)
            Text(
                text = "RPM",
                fontSize = rpmLabelFontSize,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = rpm?.let { "%,d".format(it) } ?: "---",
                fontSize = rpmFontSize,
                color = if (rpm != null) AccentBlue else TextDisabled,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun ArcGaugePreview() {
    PowerDriverTheme {
        ArcGauge(speed = 124, rpm = 3450, modifier = Modifier.fillMaxWidth())
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun ArcGaugeHighSpeedPreview() {
    PowerDriverTheme {
        ArcGauge(speed = 195, rpm = 6200, modifier = Modifier.fillMaxWidth())
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun ArcGaugeNoDataPreview() {
    PowerDriverTheme {
        ArcGauge(speed = null, rpm = null, modifier = Modifier.fillMaxWidth())
    }
}
