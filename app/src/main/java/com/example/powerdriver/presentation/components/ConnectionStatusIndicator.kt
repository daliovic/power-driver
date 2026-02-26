package com.example.powerdriver.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.StatusConnected
import com.example.powerdriver.ui.theme.StatusConnecting
import com.example.powerdriver.ui.theme.StatusDisconnected
import com.example.powerdriver.ui.theme.TextSecondary

@Composable
fun ConnectionStatusIndicator(
    state: ConnectionState,
    ecuResponding: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val elmColor by animateColorAsState(
        targetValue = when (state) {
            is ConnectionState.Connected -> StatusConnected
            is ConnectionState.Connecting, is ConnectionState.Initializing -> StatusConnecting
            is ConnectionState.Disconnected, is ConnectionState.Error -> StatusDisconnected
        },
        animationSpec = tween(300),
        label = "elm_color",
    )

    val ecuColor by animateColorAsState(
        targetValue = if (ecuResponding) StatusConnected else StatusDisconnected,
        animationSpec = tween(300),
        label = "ecu_color",
    )

    Column(
        modifier = modifier.clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        StatusRow(label = "ELM", color = elmColor)
        StatusRow(label = "ECU", color = ecuColor)
    }
}

@Composable
private fun StatusRow(
    label: String,
    color: androidx.compose.ui.graphics.Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun StatusBothConnectedPreview() {
    PowerDriverTheme {
        ConnectionStatusIndicator(
            state = ConnectionState.Connected("00:11:22"),
            ecuResponding = true,
            onClick = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun StatusElmOnlyPreview() {
    PowerDriverTheme {
        ConnectionStatusIndicator(
            state = ConnectionState.Connected("00:11:22"),
            ecuResponding = false,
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
            ecuResponding = false,
            onClick = {},
        )
    }
}
