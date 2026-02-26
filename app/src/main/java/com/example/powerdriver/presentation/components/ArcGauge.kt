package com.example.powerdriver.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.powerdriver.ui.theme.GaugeGreen
import com.example.powerdriver.ui.theme.GaugeRed
import com.example.powerdriver.ui.theme.GaugeTrack
import com.example.powerdriver.ui.theme.GaugeYellow
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextDisabled
import com.example.powerdriver.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin

private const val MAX_RPM = 8000f
private const val GREEN_LIMIT = 3000f
private const val YELLOW_LIMIT = 5500f
private const val ARC_START_ANGLE = 150f
private const val ARC_SWEEP_ANGLE = 240f

@Composable
fun ArcGauge(
    rpm: Int?,
    modifier: Modifier = Modifier,
) {
    val targetFraction = if (rpm != null) (rpm.toFloat() / MAX_RPM).coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f),
        label = "rpm_needle",
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.2f)
                .padding(16.dp)
        ) {
            val strokeWidth = 14.dp.toPx()
            val arcPadding = strokeWidth / 2 + 8.dp.toPx()
            val arcSize = Size(size.width - arcPadding * 2, size.width - arcPadding * 2)
            val topLeft = Offset(arcPadding, (size.height - arcSize.height) / 2)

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

            if (rpm != null) {
                // Green zone
                val greenSweep = (GREEN_LIMIT / MAX_RPM * ARC_SWEEP_ANGLE)
                    .coerceAtMost(animatedFraction * ARC_SWEEP_ANGLE)
                drawArc(
                    color = GaugeGreen,
                    startAngle = ARC_START_ANGLE,
                    sweepAngle = greenSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                // Yellow zone
                if (animatedFraction > GREEN_LIMIT / MAX_RPM) {
                    val yellowStart = GREEN_LIMIT / MAX_RPM * ARC_SWEEP_ANGLE
                    val yellowSweep = ((YELLOW_LIMIT / MAX_RPM * ARC_SWEEP_ANGLE) - yellowStart)
                        .coerceAtMost(animatedFraction * ARC_SWEEP_ANGLE - yellowStart)
                        .coerceAtLeast(0f)
                    drawArc(
                        color = GaugeYellow,
                        startAngle = ARC_START_ANGLE + yellowStart,
                        sweepAngle = yellowSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }

                // Red zone
                if (animatedFraction > YELLOW_LIMIT / MAX_RPM) {
                    val redStart = YELLOW_LIMIT / MAX_RPM * ARC_SWEEP_ANGLE
                    val redSweep = (animatedFraction * ARC_SWEEP_ANGLE - redStart)
                        .coerceAtLeast(0f)
                    drawArc(
                        color = GaugeRed,
                        startAngle = ARC_START_ANGLE + redStart,
                        sweepAngle = redSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }

                // Needle indicator dot
                val needleAngle = Math.toRadians(
                    (ARC_START_ANGLE + animatedFraction * ARC_SWEEP_ANGLE).toDouble()
                )
                val cx = topLeft.x + arcSize.width / 2
                val cy = topLeft.y + arcSize.height / 2
                val radius = arcSize.width / 2
                val dotX = cx + radius * cos(needleAngle).toFloat()
                val dotY = cy + radius * sin(needleAngle).toFloat()
                drawCircle(
                    color = GaugeRed,
                    radius = strokeWidth * 0.6f,
                    center = Offset(dotX, dotY),
                )
            }
        }

        // Center text
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(bottom = 8.dp),
        ) {
            Text(
                text = rpm?.let { "%,d".format(it) } ?: "---",
                style = MaterialTheme.typography.displayMedium,
                color = if (rpm != null) MaterialTheme.colorScheme.onSurface else TextDisabled,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "RPM",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0A)
@Composable
private fun ArcGaugePreview() {
    PowerDriverTheme {
        ArcGauge(rpm = 3450, modifier = Modifier.fillMaxWidth())
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0A)
@Composable
private fun ArcGaugeHighRpmPreview() {
    PowerDriverTheme {
        ArcGauge(rpm = 6200, modifier = Modifier.fillMaxWidth())
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0A)
@Composable
private fun ArcGaugeNoDataPreview() {
    PowerDriverTheme {
        ArcGauge(rpm = null, modifier = Modifier.fillMaxWidth())
    }
}
