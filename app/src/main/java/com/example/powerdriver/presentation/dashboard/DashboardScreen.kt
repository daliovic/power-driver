package com.example.powerdriver.presentation.dashboard

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.presentation.components.ConnectionStatusIndicator
import com.example.powerdriver.presentation.components.GaugeGrid
import com.example.powerdriver.ui.theme.DarkBackground
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextSecondary

@Composable
fun DashboardScreen(
    onNavigateToSettings: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Request Bluetooth permissions on API 31+
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions(),
        ) { /* permissions granted or denied — connection will fail gracefully if denied */ }

        LaunchedEffect(Unit) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                )
            )
        }
    }

    DashboardContent(
        uiState = uiState,
        onStatusClick = onNavigateToSettings,
        onSettingsClick = onNavigateToSettings,
    )
}

@Composable
private fun DashboardContent(
    uiState: DashboardUiState,
    onStatusClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        // Top bar with connection status and settings
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ConnectionStatusIndicator(
                state = uiState.connectionState,
                onClick = onStatusClick,
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = TextSecondary,
                )
            }
        }

        // Gauges
        GaugeGrid(
            rpm = uiState.rpm,
            speed = uiState.speed,
            coolantTemp = uiState.coolantTemp,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
private fun DashboardPreview() {
    PowerDriverTheme {
        DashboardContent(
            uiState = DashboardUiState(
                rpm = 3450,
                speed = 78,
                coolantTemp = 92f,
                connectionState = ConnectionState.Connected("00:11:22"),
            ),
            onStatusClick = {},
            onSettingsClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
private fun DashboardDisconnectedPreview() {
    PowerDriverTheme {
        DashboardContent(
            uiState = DashboardUiState(),
            onStatusClick = {},
            onSettingsClick = {},
        )
    }
}
