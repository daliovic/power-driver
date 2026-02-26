package com.example.powerdriver.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.powerdriver.ui.theme.AccentBlue
import com.example.powerdriver.ui.theme.CardBorder
import com.example.powerdriver.ui.theme.DarkSurface
import com.example.powerdriver.ui.theme.GaugeGreen
import com.example.powerdriver.ui.theme.GaugeRed
import com.example.powerdriver.ui.theme.GaugeTrack
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextSecondary

@Composable
fun SensorCard(
    icon: ImageVector,
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    progressColor: Color = AccentBlue,
    isWarning: Boolean = false,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    val displayColor by animateColorAsState(
        targetValue = if (isWarning) GaugeRed else progressColor,
        animationSpec = tween(300),
        label = "sensor_color",
    )

    Surface(
        modifier = modifier
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape),
        shape = shape,
        color = DarkSurface,
    ) {
        Column(
            modifier = Modifier.padding(PowerDriverDimens.widgetPadding),
        ) {
            // Header: icon + label
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Value + unit
            Row(
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.displaySmall,
                    color = if (isWarning) GaugeRed else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = " $unit",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }

            // Mini progress bar
            if (progress != null) {
                val animatedProgress by animateFloatAsState(
                    targetValue = progress.coerceIn(0f, 1f),
                    animationSpec = spring(dampingRatio = 0.8f),
                    label = "sensor_progress",
                )

                Spacer(modifier = Modifier.height(10.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                ) {
                    val cornerRadius = CornerRadius(3.dp.toPx())
                    drawRoundRect(
                        color = GaugeTrack,
                        size = Size(size.width, size.height),
                        cornerRadius = cornerRadius,
                    )
                    if (animatedProgress > 0f) {
                        drawRoundRect(
                            color = displayColor,
                            size = Size(size.width * animatedProgress, size.height),
                            cornerRadius = cornerRadius,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun SensorCardPreview() {
    PowerDriverTheme {
        SensorCard(
            icon = Icons.Outlined.Thermostat,
            label = "Coolant",
            value = "92",
            unit = "°C",
            progress = 0.58f,
            progressColor = GaugeGreen,
            modifier = Modifier.padding(16.dp),
        )
    }
}
