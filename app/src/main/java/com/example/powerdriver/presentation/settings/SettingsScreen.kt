package com.example.powerdriver.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.powerdriver.domain.model.AdapterInfo
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.presentation.components.ConnectionStatusIndicator
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import com.example.powerdriver.ui.theme.AccentBlue
import com.example.powerdriver.ui.theme.CardBorder
import com.example.powerdriver.ui.theme.DarkBackground
import com.example.powerdriver.ui.theme.DarkSurface
import com.example.powerdriver.ui.theme.GaugeYellow
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.StatusConnected
import com.example.powerdriver.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToShiftSettings: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onAdapterSelected = viewModel::onAdapterSelected,
        onPollIntervalChanged = viewModel::onPollIntervalChanged,
        onDemoModeToggled = viewModel::onDemoModeToggled,
        onAutoRecordToggled = viewModel::onAutoRecordToggled,
        onToggleAdapterList = viewModel::onToggleAdapterList,
        onNavigateToShiftSettings = onNavigateToShiftSettings,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsContent(
    uiState: SettingsUiState,
    onNavigateBack: () -> Unit,
    onAdapterSelected: (String) -> Unit,
    onPollIntervalChanged: (Long) -> Unit,
    onDemoModeToggled: (Boolean) -> Unit,
    onAutoRecordToggled: (Boolean) -> Unit,
    onToggleAdapterList: () -> Unit,
    onNavigateToShiftSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        TopAppBar(
            title = { Text("Settings") },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = DarkBackground,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
            ),
        )

        LazyColumn(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            // Connection status
            item {
                ConnectionStatusIndicator(
                    state = uiState.connectionState,
                    ecuResponding = false,
                    onClick = {},
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }

            // Error message
            if (uiState.connectionState is ConnectionState.Error) {
                item {
                    Text(
                        text = (uiState.connectionState as ConnectionState.Error).message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }

            // Demo mode section
            item {
                Text(
                    text = "DEMO MODE",
                    style = MaterialTheme.typography.labelLarge,
                    color = GaugeYellow,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
                val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(DarkSurface)
                        .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Simulate driving data",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Simulate driving data without OBD-II connection",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = uiState.isDemoMode,
                        onCheckedChange = onDemoModeToggled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = GaugeYellow,
                            checkedTrackColor = GaugeYellow.copy(alpha = 0.3f),
                        ),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Recording section
            item {
                Text(
                    text = "RECORDING",
                    style = MaterialTheme.typography.labelLarge,
                    color = AccentBlue,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
                val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(DarkSurface)
                        .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-record trips",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Start/stop recording when ECU connects/disconnects",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = uiState.isAutoRecord,
                        onCheckedChange = onAutoRecordToggled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AccentBlue,
                            checkedTrackColor = AccentBlue.copy(alpha = 0.3f),
                        ),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Adapter section header
            item {
                Text(
                    text = "BLUETOOTH ADAPTER",
                    style = MaterialTheme.typography.labelLarge,
                    color = AccentBlue,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }

            // Connected device card (shown when connected)
            val isConnected = uiState.connectionState is ConnectionState.Connected
            if (isConnected && uiState.connectedAdapterName != null) {
                item {
                    ConnectedAdapterCard(
                        name = uiState.connectedAdapterName,
                        address = uiState.selectedAdapterAddress ?: "",
                    )
                    if (!uiState.isAdapterListExpanded) {
                        Text(
                            text = "Change adapter",
                            style = MaterialTheme.typography.labelMedium,
                            color = AccentBlue,
                            modifier = Modifier
                                .clickable(onClick = onToggleAdapterList)
                                .padding(top = 8.dp, bottom = 4.dp),
                        )
                    }
                }
            }

            // Adapter list (expanded or when not connected)
            if (uiState.isAdapterListExpanded || !isConnected) {
                if (uiState.pairedAdapters.isEmpty()) {
                    item {
                        Text(
                            text = "No paired Bluetooth devices found. Pair your ELM327 adapter in Android Bluetooth settings first.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                }

                if (uiState.suggestedAdapters.isNotEmpty()) {
                    item {
                        Text(
                            text = "SUGGESTED",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                        )
                    }
                    items(uiState.suggestedAdapters) { adapter ->
                        AdapterCard(
                            adapter = adapter,
                            isSelected = adapter.macAddress == uiState.selectedAdapterAddress,
                            onSelect = onAdapterSelected,
                        )
                    }
                }

                if (uiState.otherAdapters.isNotEmpty()) {
                    item {
                        Text(
                            text = "OTHER DEVICES",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                        )
                    }
                    items(uiState.otherAdapters) { adapter ->
                        AdapterCard(
                            adapter = adapter,
                            isSelected = adapter.macAddress == uiState.selectedAdapterAddress,
                            onSelect = onAdapterSelected,
                        )
                    }
                }

                // Collapse button when connected and expanded
                if (isConnected && uiState.isAdapterListExpanded) {
                    item {
                        Text(
                            text = "Collapse",
                            style = MaterialTheme.typography.labelMedium,
                            color = AccentBlue,
                            modifier = Modifier
                                .clickable(onClick = onToggleAdapterList)
                                .padding(top = 8.dp),
                        )
                    }
                }
            }

            // Poll interval section
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "POLL INTERVAL",
                    style = MaterialTheme.typography.labelLarge,
                    color = AccentBlue,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
                Text(
                    text = "${uiState.pollIntervalMs}ms (${1000 / uiState.pollIntervalMs} Hz)",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                Slider(
                    value = uiState.pollIntervalMs.toFloat(),
                    onValueChange = { onPollIntervalChanged(it.toLong()) },
                    valueRange = 100f..1000f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentBlue,
                        activeTrackColor = AccentBlue,
                    ),
                )
                Row {
                    Text("100ms (10Hz)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(modifier = Modifier.weight(1f))
                    Text("1000ms (1Hz)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
            }

            // Shift Logic section
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "SHIFT LOGIC",
                    style = MaterialTheme.typography.labelLarge,
                    color = AccentBlue,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
                val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(DarkSurface)
                        .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
                        .clickable { onNavigateToShiftSettings() }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gear shift settings",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Driving modes, RPM thresholds, alerts",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Open",
                        tint = TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectedAdapterCard(
    name: String,
    address: String,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, AccentBlue, shape)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = address,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(StatusConnected),
            )
            Text(
                text = "Connected",
                style = MaterialTheme.typography.labelMedium,
                color = StatusConnected,
            )
        }
    }
}

@Composable
private fun AdapterCard(
    adapter: AdapterInfo,
    isSelected: Boolean,
    onSelect: (String) -> Unit,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
            .clickable { onSelect(adapter.macAddress) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = adapter.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = adapter.macAddress,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
        }
        RadioButton(
            selected = isSelected,
            onClick = { onSelect(adapter.macAddress) },
            colors = RadioButtonDefaults.colors(selectedColor = AccentBlue),
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
private fun SettingsPreview() {
    PowerDriverTheme {
        SettingsContent(
            uiState = SettingsUiState(
                suggestedAdapters = listOf(
                    AdapterInfo("OBDII", "00:11:22:33:44:55"),
                    AdapterInfo("ELM327 v1.5", "AA:BB:CC:DD:EE:FF"),
                ),
                otherAdapters = listOf(
                    AdapterInfo("JBL Speaker", "11:22:33:44:55:66"),
                ),
                selectedAdapterAddress = "00:11:22:33:44:55",
                pollIntervalMs = 250L,
            ),
            onNavigateBack = {},
            onAdapterSelected = {},
            onPollIntervalChanged = {},
            onDemoModeToggled = {},
            onAutoRecordToggled = {},
            onToggleAdapterList = {},
            onNavigateToShiftSettings = {},
        )
    }
}
