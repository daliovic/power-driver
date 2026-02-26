package com.example.powerdriver.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import com.example.powerdriver.ui.theme.DarkSurface
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.PowerDriverTheme

@Composable
fun GaugeGrid(
    rpm: Int?,
    speed: Int?,
    coolantTemp: Float?,
    modifier: Modifier = Modifier,
) {
    val spacing = PowerDriverDimens.gridSpacing
    val cornerRadius = PowerDriverDimens.widgetCornerRadius
    val shape = RoundedCornerShape(cornerRadius)

    Column(
        modifier = modifier.padding(spacing),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        // RPM arc gauge — takes top portion
        ArcGauge(
            rpm = rpm,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.2f)
                .clip(shape)
                .background(DarkSurface),
        )

        // Speed and Coolant — side by side at bottom
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.8f),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            NumericDisplay(
                value = speed,
                unit = "km/h",
                label = "SPEED",
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(DarkSurface),
            )
            TemperatureBar(
                temperature = coolantTemp,
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(DarkSurface),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0A, widthDp = 400, heightDp = 700)
@Composable
private fun GaugeGridPreview() {
    PowerDriverTheme {
        GaugeGrid(
            rpm = 3450,
            speed = 78,
            coolantTemp = 92f,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0A, widthDp = 400, heightDp = 700)
@Composable
private fun GaugeGridNoDataPreview() {
    PowerDriverTheme {
        GaugeGrid(
            rpm = null,
            speed = null,
            coolantTemp = null,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
