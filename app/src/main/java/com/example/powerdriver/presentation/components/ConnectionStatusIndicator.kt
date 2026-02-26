package com.example.powerdriver.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.BluetoothSearching
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.ui.theme.AccentBlue
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.StatusConnected
import com.example.powerdriver.ui.theme.StatusConnecting
import com.example.powerdriver.ui.theme.StatusDisconnected

@Composable
fun ConnectionStatusIndicator(
    state: ConnectionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColor by animateColorAsState(
        targetValue = when (state) {
            is ConnectionState.Connected -> StatusConnected
            is ConnectionState.Connecting, is ConnectionState.Initializing -> StatusConnecting
            is ConnectionState.Disconnected, is ConnectionState.Error -> StatusDisconnected
        },
        animationSpec = tween(300),
        label = "status_color",
    )

    val statusText = when (state) {
        is ConnectionState.Connected -> "CONNECTED"
        is ConnectionState.Connecting -> "CONNECTING..."
        is ConnectionState.Initializing -> "INITIALIZING..."
        is ConnectionState.Disconnected -> "DISCONNECTED"
        is ConnectionState.Error -> "ERROR"
    }

    val icon = when (state) {
        is ConnectionState.Connected -> Icons.Outlined.Bluetooth
        is ConnectionState.Connecting, is ConnectionState.Initializing -> Icons.AutoMirrored.Outlined.BluetoothSearching
        is ConnectionState.Disconnected, is ConnectionState.Error -> Icons.Outlined.BluetoothDisabled
    }

    Row(
        modifier = modifier.clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = statusText,
            tint = statusColor,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = statusText,
            color = statusColor,
            fontSize = 14.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            letterSpacing = 1.sp,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun StatusConnectedPreview() {
    PowerDriverTheme {
        ConnectionStatusIndicator(
            state = ConnectionState.Connected("00:11:22:33:44:55"),
            onClick = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun StatusDisconnectedPreview() {
    PowerDriverTheme {
        ConnectionStatusIndicator(
            state = ConnectionState.Disconnected,
            onClick = {},
        )
    }
}
