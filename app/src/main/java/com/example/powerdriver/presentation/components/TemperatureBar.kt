package com.example.powerdriver.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.powerdriver.ui.theme.GaugeGreen
import com.example.powerdriver.ui.theme.GaugeRed
import com.example.powerdriver.ui.theme.GaugeRedGlow
import com.example.powerdriver.ui.theme.GaugeTrack
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextDisabled
import com.example.powerdriver.ui.theme.TextSecondary

private const val MIN_TEMP = 40f
private const val MAX_TEMP = 130f
private const val WARNING_TEMP = 100f

@Composable
fun TemperatureBar(
    temperature: Float?,
    modifier: Modifier = Modifier,
) {
    val isWarning = temperature != null && temperature > WARNING_TEMP
    val fraction = if (temperature != null) {
        ((temperature - MIN_TEMP) / (MAX_TEMP - MIN_TEMP)).coerceIn(0f, 1f)
    } else 0f

    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(dampingRatio = 0.8f),
        label = "temp_bar",
    )

    val barColor by animateColorAsState(
        targetValue = if (isWarning) GaugeRed else GaugeGreen,
        animationSpec = tween(300),
        label = "temp_color",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "warning_pulse")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (isWarning) 1f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_alpha",
    )

    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = temperature?.let { "%.0f".format(it) } ?: "---",
            style = MaterialTheme.typography.displaySmall,
            color = when {
                temperature == null -> TextDisabled
                isWarning -> GaugeRed
                else -> MaterialTheme.colorScheme.onSurface
            },
            textAlign = TextAlign.Center,
        )
        Text(
            text = "°C",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
        ) {
            val cornerRadius = CornerRadius(6.dp.toPx())

            // Track
            drawRoundRect(
                color = GaugeTrack,
                size = Size(size.width, size.height),
                cornerRadius = cornerRadius,
            )

            // Fill
            if (temperature != null) {
                drawRoundRect(
                    color = barColor,
                    size = Size(size.width * animatedFraction, size.height),
                    cornerRadius = cornerRadius,
                )

                // Warning glow
                if (isWarning) {
                    drawRoundRect(
                        color = GaugeRedGlow.copy(alpha = glowAlpha * 0.5f),
                        size = Size(size.width * animatedFraction, size.height),
                        cornerRadius = cornerRadius,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "COOLANT",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0A)
@Composable
private fun TemperatureBarNormalPreview() {
    PowerDriverTheme {
        TemperatureBar(temperature = 92f, modifier = Modifier.fillMaxWidth())
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0A)
@Composable
private fun TemperatureBarWarningPreview() {
    PowerDriverTheme {
        TemperatureBar(temperature = 108f, modifier = Modifier.fillMaxWidth())
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0A)
@Composable
private fun TemperatureBarNoDataPreview() {
    PowerDriverTheme {
        TemperatureBar(temperature = null, modifier = Modifier.fillMaxWidth())
    }
}
