package com.example.powerdriver.presentation.data

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.presentation.components.SensorLineChart
import com.example.powerdriver.ui.theme.AccentBlue
import com.example.powerdriver.ui.theme.CardBorder
import com.example.powerdriver.ui.theme.DarkBackground
import com.example.powerdriver.ui.theme.DarkSurface
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextSecondary

private val ChartOrange = Color(0xFFF97316)

@Composable
fun DataScreen(
    onNavigateToAllSensors: () -> Unit = {},
    viewModel: DataViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DataContent(
        uiState = uiState,
        onTimeWindowSelected = viewModel::onTimeWindowSelected,
        onTogglePause = viewModel::onTogglePause,
        onReset = viewModel::onReset,
        onAllSensorsClick = onNavigateToAllSensors,
    )
}

@Composable
private fun DataContent(
    uiState: DataUiState,
    onTimeWindowSelected: (TimeWindow) -> Unit,
    onTogglePause: () -> Unit,
    onReset: () -> Unit,
    onAllSensorsClick: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Sensor Graphs",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onAllSensorsClick) {
                Icon(
                    imageVector = Icons.Outlined.Sensors,
                    contentDescription = "All Sensors",
                    tint = AccentBlue,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            // Metric cards
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MetricCard(
                        label = "ENGINE RPM",
                        value = uiState.currentRpm?.let { "%,d".format(it) } ?: "---",
                        accentColor = AccentBlue,
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        label = "SPEED",
                        value = uiState.currentSpeed?.let { "$it km/h" } ?: "---",
                        accentColor = ChartOrange,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Chart
            item {
                SensorLineChart(
                    rpmData = uiState.rpmHistory,
                    speedData = uiState.speedHistory,
                    timeWindow = uiState.timeWindow,
                    isPaused = uiState.isPaused,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }

            // Playback controls
            item {
                PlaybackControls(
                    timeWindow = uiState.timeWindow,
                    isPaused = uiState.isPaused,
                    onTimeWindowSelected = onTimeWindowSelected,
                    onTogglePause = onTogglePause,
                    onReset = onReset,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // Stats row
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatCard(
                        label = "MAX RPM",
                        value = if (uiState.maxRpm > 0) "%,d".format(uiState.maxRpm) else "---",
                        modifier = Modifier.weight(1f),
                    )
                    StatCard(
                        label = "AVG SPEED",
                        value = if (uiState.avgSpeed > 0) "${uiState.avgSpeed} km/h" else "---",
                        modifier = Modifier.weight(1f),
                    )
                    StatCard(
                        label = "COOLANT",
                        value = uiState.coolantTemp?.let { "%.0f°C".format(it) } ?: "---",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    Row(
        modifier = modifier
            .clip(shape)
            .background(DarkSurface)
            .border(
                width = PowerDriverDimens.cardBorderWidth,
                color = CardBorder,
                shape = shape,
            ),
    ) {
        // Left accent bar
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(72.dp)
                .background(accentColor),
        )
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Speed,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    letterSpacing = 1.sp,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun PlaybackControls(
    timeWindow: TimeWindow,
    isPaused: Boolean,
    onTimeWindowSelected: (TimeWindow) -> Unit,
    onTogglePause: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
            .padding(16.dp),
    ) {
        // Time window selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Playback Window",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(DarkBackground)
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                TimeWindow.entries.forEach { window ->
                    val selected = window == timeWindow
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) DarkSurface else Color.Transparent)
                            .clickable { onTimeWindowSelected(window) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = window.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else TextSecondary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Pause/Reset buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onTogglePause,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                    contentDescription = if (isPaused) "Resume" else "Pause",
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isPaused) "Resume Feed" else "Pause Feed",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            IconButton(
                onClick = onReset,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkBackground),
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = "Reset",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(DarkSurface)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            letterSpacing = 1.sp,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
private fun DataScreenPreview() {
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
        DataContent(
            uiState = DataUiState(
                currentRpm = 3450,
                currentSpeed = 124,
                coolantTemp = 92f,
                rpmHistory = rpmData,
                speedHistory = speedData,
                maxRpm = 5200,
                avgSpeed = 95,
                connectionState = ConnectionState.Connected("DEMO"),
                isDemoMode = true,
            ),
            onTimeWindowSelected = {},
            onTogglePause = {},
            onReset = {},
            onAllSensorsClick = {},
        )
    }
}
