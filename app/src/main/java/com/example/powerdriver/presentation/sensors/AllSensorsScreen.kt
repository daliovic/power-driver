package com.example.powerdriver.presentation.sensors

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.model.SensorCategory
import com.example.powerdriver.ui.theme.AccentBlue
import com.example.powerdriver.ui.theme.CardBorder
import com.example.powerdriver.ui.theme.DarkBackground
import com.example.powerdriver.ui.theme.DarkSurface
import com.example.powerdriver.ui.theme.GaugeGreen
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.StatusConnected
import com.example.powerdriver.ui.theme.StatusConnecting
import com.example.powerdriver.ui.theme.StatusDisconnected
import com.example.powerdriver.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllSensorsScreen(
    onNavigateBack: () -> Unit,
    viewModel: AllSensorsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "All Sensors",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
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

        // Connection status bar
        ConnectionStatusBar(
            connectionState = uiState.connectionState,
            isDemoMode = uiState.isDemoMode,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SensorCategory.entries.forEach { category ->
                val sensors = uiState.sensorsByCategory[category]
                if (!sensors.isNullOrEmpty()) {
                    item(key = "header_${category.name}") {
                        CategoryHeader(category)
                    }
                    items(sensors, key = { it.def.pid }) { item ->
                        SensorRow(item)
                    }
                    item(key = "spacer_${category.name}") {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ConnectionStatusBar(
    connectionState: ConnectionState,
    isDemoMode: Boolean,
) {
    val (statusColor, statusText) = when {
        isDemoMode -> StatusConnecting to "Demo Mode"
        connectionState is ConnectionState.Connected -> StatusConnected to "Connected: ${connectionState.adapterAddress}"
        connectionState is ConnectionState.Connecting -> StatusConnecting to "Connecting…"
        connectionState is ConnectionState.Initializing -> StatusConnecting to "Initializing: ${connectionState.step}"
        connectionState is ConnectionState.Error -> StatusDisconnected to "Error: ${connectionState.message}"
        else -> StatusDisconnected to "Disconnected"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(statusColor),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
    }
}

@Composable
private fun CategoryHeader(category: SensorCategory) {
    Text(
        text = category.label.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = AccentBlue,
        letterSpacing = 1.5.sp,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun SensorRow(item: SensorItem) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    val reading = item.reading
    val hasData = reading != null && reading.isValid

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Status dot
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (hasData) GaugeGreen else TextSecondary),
        )
        Spacer(modifier = Modifier.width(12.dp))

        // Sensor name
        Text(
            text = item.def.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )

        // Value + unit
        val displayValue = if (hasData) {
            item.def.format(reading!!.value)
        } else {
            "N/A"
        }
        Text(
            text = displayValue,
            style = MaterialTheme.typography.titleMedium,
            color = if (hasData) MaterialTheme.colorScheme.onSurface else TextSecondary,
        )
        if (hasData) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = item.def.unit,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}
