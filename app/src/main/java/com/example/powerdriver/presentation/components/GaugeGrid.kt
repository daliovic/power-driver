package com.example.powerdriver.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.powerdriver.ui.theme.GaugeGreen
import com.example.powerdriver.ui.theme.GaugeRed
import com.example.powerdriver.ui.theme.GaugeYellow
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextDisabled

private const val MIN_TEMP = 40f
private const val MAX_TEMP = 130f
private const val MIN_GAUGE_SPLIT = 0.4f
private const val MAX_GAUGE_SPLIT = 1.0f

@Composable
fun GaugeGrid(
    rpm: Int?,
    speed: Int?,
    coolantTemp: Float?,
    coolantWarning: Boolean,
    engineLoad: Int? = null,
    currentGear: Int? = null,
    suggestedGear: Int? = null,
    gaugeSplit: Float = 0.65f,
    onGaugeSplitChange: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val spacing = PowerDriverDimens.gridSpacing
    val shiftScale = 1f + (1f - gaugeSplit)

    // Track parent width for drag-to-split-ratio conversion
    var parentWidthPx by remember { mutableIntStateOf(1) }

    Column(
        modifier = modifier
            .onSizeChanged { parentWidthPx = it.width.coerceAtLeast(1) }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // ArcGauge — scales with gaugeSplit
        ArcGauge(
            speed = speed,
            rpm = rpm,
            modifier = Modifier.fillMaxWidth(gaugeSplit.coerceIn(MIN_GAUGE_SPLIT, MAX_GAUGE_SPLIT)),
        )

        // Drag handle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        val change = delta / parentWidthPx
                        onGaugeSplitChange(
                            (gaugeSplit + change).coerceIn(MIN_GAUGE_SPLIT, MAX_GAUGE_SPLIT),
                        )
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(TextDisabled),
            )
        }

        // Shift advisor card (full width, scaled text)
        ShiftAdvisorCard(
            currentGear = currentGear,
            suggestedGear = suggestedGear,
            scale = shiftScale,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(spacing))

        // Widget cards row: Coolant + Engine Load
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
                unit = "\u00b0C",
                progress = coolantProgress,
                progressColor = if (coolantWarning) GaugeRed else GaugeGreen,
                isWarning = coolantWarning,
                modifier = Modifier.weight(1f),
            )

            // Engine load sensor card
            val loadProgress = engineLoad?.let { it / 100f }

            SensorCard(
                icon = Icons.Outlined.Speed,
                label = "Load",
                value = engineLoad?.toString() ?: "---",
                unit = "%",
                progress = loadProgress,
                progressColor = when {
                    engineLoad == null -> GaugeGreen
                    engineLoad > 80 -> GaugeRed
                    engineLoad > 50 -> GaugeYellow
                    else -> GaugeGreen
                },
                modifier = Modifier.weight(1f),
            )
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
            engineLoad = 45,
            currentGear = 3,
            suggestedGear = 4,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22, widthDp = 400, heightDp = 700)
@Composable
private fun GaugeGridSmallGaugePreview() {
    PowerDriverTheme {
        GaugeGrid(
            rpm = 3450,
            speed = 124,
            coolantTemp = 92f,
            coolantWarning = false,
            engineLoad = 45,
            currentGear = 3,
            suggestedGear = 4,
            gaugeSplit = 0.45f,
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
