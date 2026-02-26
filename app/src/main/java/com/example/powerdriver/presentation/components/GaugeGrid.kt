package com.example.powerdriver.presentation.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.powerdriver.ui.theme.GaugeGreen
import com.example.powerdriver.ui.theme.GaugeRed
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextDisabled

private const val MIN_TEMP = 40f
private const val MAX_TEMP = 130f

@Composable
fun GaugeGrid(
    rpm: Int?,
    speed: Int?,
    coolantTemp: Float?,
    coolantWarning: Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing = PowerDriverDimens.gridSpacing

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // ArcGauge — no card background, just the gauge
        ArcGauge(
            speed = speed,
            rpm = rpm,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(spacing))

        // Widget cards row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            // Coolant sensor card
            val coolantProgress = if (coolantTemp != null) {
                ((coolantTemp - MIN_TEMP) / (MAX_TEMP - MIN_TEMP)).coerceIn(0f, 1f)
            } else null

            SensorCard(
                icon = Icons.Outlined.Thermostat,
                label = "Coolant",
                value = coolantTemp?.let { "%.0f".format(it) } ?: "---",
                unit = "°C",
                progress = coolantProgress,
                progressColor = if (coolantWarning) GaugeRed else GaugeGreen,
                isWarning = coolantWarning,
                modifier = Modifier.weight(1f),
            )

            // Placeholder card (dashed border, "+" icon)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(140.dp)
                    .border(
                        width = PowerDriverDimens.cardBorderWidth,
                        color = TextDisabled,
                        shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add Widget",
                        tint = TextDisabled,
                        modifier = Modifier.size(32.dp),
                    )
                    Text(
                        text = "Add Widget",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextDisabled,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22, widthDp = 400, heightDp = 700)
@Composable
private fun GaugeGridPreview() {
    PowerDriverTheme {
        GaugeGrid(
            rpm = 3450,
            speed = 124,
            coolantTemp = 92f,
            coolantWarning = false,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22, widthDp = 400, heightDp = 700)
@Composable
private fun GaugeGridNoDataPreview() {
    PowerDriverTheme {
        GaugeGrid(
            rpm = null,
            speed = null,
            coolantTemp = null,
            coolantWarning = false,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
