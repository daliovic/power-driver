package com.example.powerdriver.presentation.dashboard

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.model.DrivingMode
import com.example.powerdriver.presentation.components.ConnectionStatusCard
import com.example.powerdriver.presentation.components.ConnectionStatusIndicator
import com.example.powerdriver.presentation.components.DrivingModeChip
import com.example.powerdriver.presentation.components.GaugeGrid
import com.example.powerdriver.ui.theme.BackgroundGlow
import com.example.powerdriver.ui.theme.DarkBackground
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextSecondary
import kotlinx.coroutines.delay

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

    val context = LocalContext.current

    // Show error toast immediately when connection enters Error state
    val connectionState = uiState.connectionState
    LaunchedEffect(connectionState) {
        if (connectionState is ConnectionState.Error) {
            Toast.makeText(context, connectionState.message, Toast.LENGTH_LONG).show()
        }
    }

    // Show toast for recording events (auto-record start/stop)
    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    DashboardContent(
        uiState = uiState,
        onStatusClick = {
            val state = uiState.connectionState
            if (state is ConnectionState.Connecting || state is ConnectionState.Initializing) return@DashboardContent
            viewModel.onRetryConnection()
            if (state !is ConnectionState.Error) {
                Toast.makeText(context, "Reconnecting…", Toast.LENGTH_SHORT).show()
            }
        },
        onSettingsClick = onNavigateToSettings,
        onCycleDrivingMode = viewModel::onCycleDrivingMode,
        onGaugeSplitChange = viewModel::onGaugeSplitChange,
    )
}

@Composable
private fun DashboardContent(
    uiState: DashboardUiState,
    onStatusClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onCycleDrivingMode: () -> Unit = {},
    onGaugeSplitChange: (Float) -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
    ) {
        // Background glow behind gauge area
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 120.dp)
                .size(PowerDriverDimens.backgroundGlowSize)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(BackgroundGlow, Color.Transparent),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            // Header: ConnectionStatus (left) | DrivingModeChip (center) | Settings (right)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                ConnectionStatusIndicator(
                    state = uiState.connectionState,
                    ecuResponding = uiState.ecuResponding,
                    onClick = onStatusClick,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                DrivingModeChip(
                    drivingMode = uiState.drivingMode,
                    isDemoMode = uiState.isDemoMode,
                    onClick = onCycleDrivingMode,
                    modifier = Modifier.align(Alignment.Center),
                )
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = TextSecondary,
                    )
                }
            }

            // Connection status card (auto-hides once fully connected)
            val fullyConnected = uiState.connectionState is ConnectionState.Connected
                && uiState.ecuResponding
            var cardDismissed by remember { mutableStateOf(false) }

            LaunchedEffect(fullyConnected) {
                if (fullyConnected) {
                    delay(3000)
                    cardDismissed = true
                } else {
                    cardDismissed = false
                }
            }

            AnimatedVisibility(
                visible = !uiState.isDemoMode && !cardDismissed,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
            ) {
                ConnectionStatusCard(
                    connectionState = uiState.connectionState,
                    ecuResponding = uiState.ecuResponding,
                    onRetryClick = onStatusClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            // Gauges
            GaugeGrid(
                rpm = uiState.rpm,
                speed = uiState.speed,
                coolantTemp = uiState.coolantTemp,
                coolantWarning = uiState.coolantWarning,
                engineLoad = uiState.engineLoad,
                currentGear = uiState.currentGear,
                suggestedGear = uiState.suggestedGear,
                gaugeSplit = uiState.gaugeSplit,
                onGaugeSplitChange = onGaugeSplitChange,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
private fun DashboardPreview() {
    PowerDriverTheme {
        DashboardContent(
            uiState = DashboardUiState(
                rpm = 3450,
                speed = 124,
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
