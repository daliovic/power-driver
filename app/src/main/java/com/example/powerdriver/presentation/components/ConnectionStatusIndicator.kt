package com.example.powerdriver.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.ui.theme.DarkSurfaceVariant
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.StatusConnected
import com.example.powerdriver.ui.theme.StatusConnecting
import com.example.powerdriver.ui.theme.StatusDisconnected
import com.example.powerdriver.ui.theme.TextSecondary

@Composable
fun ConnectionStatusIndicator(
    state: ConnectionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dotColor by animateColorAsState(
        targetValue = when (state) {
            is ConnectionState.Connected -> StatusConnected
            is ConnectionState.Connecting, is ConnectionState.Initializing -> StatusConnecting
            is ConnectionState.Disconnected, is ConnectionState.Error -> StatusDisconnected
        },
        animationSpec = tween(300),
        label = "status_dot",
    )

    val statusText = when (state) {
        is ConnectionState.Connected -> "Connected"
        is ConnectionState.Connecting -> "Connecting..."
        is ConnectionState.Initializing -> "Initializing..."
        is ConnectionState.Disconnected -> "Disconnected"
        is ConnectionState.Error -> "Error"
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(DarkSurfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0A)
@Composable
private fun StatusConnectedPreview() {
    PowerDriverTheme {
        ConnectionStatusIndicator(
            state = ConnectionState.Connected("00:11:22:33:44:55"),
            onClick = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0A)
@Composable
private fun StatusDisconnectedPreview() {
    PowerDriverTheme {
        ConnectionStatusIndicator(
            state = ConnectionState.Disconnected,
            onClick = {},
        )
    }
}
