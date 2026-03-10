package com.example.powerdriver.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.ui.theme.CardBorder
import com.example.powerdriver.ui.theme.DarkSurface
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.StatusConnected
import com.example.powerdriver.ui.theme.StatusConnecting
import com.example.powerdriver.ui.theme.StatusDisconnected
import com.example.powerdriver.ui.theme.TextDisabled
import com.example.powerdriver.ui.theme.TextPrimary
import com.example.powerdriver.ui.theme.TextSecondary

@Composable
fun ConnectionStatusCard(
    connectionState: ConnectionState,
    ecuResponding: Boolean,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)

    val elmConnected = connectionState is ConnectionState.Connected ||
        connectionState is ConnectionState.Initializing
    val elmPulsing = connectionState is ConnectionState.Connecting ||
        connectionState is ConnectionState.Initializing
    val ecuPulsing = elmConnected && !ecuResponding

    val elmColor by animateColorAsState(
        targetValue = when (connectionState) {
            is ConnectionState.Connected -> StatusConnected
            is ConnectionState.Connecting, is ConnectionState.Initializing -> StatusConnecting
            is ConnectionState.Disconnected, is ConnectionState.Error -> StatusDisconnected
        },
        animationSpec = tween(300),
        label = "card_elm_color",
    )

    val ecuColor by animateColorAsState(
        targetValue = when {
            ecuResponding -> StatusConnected
            elmConnected -> StatusConnecting
            else -> TextDisabled
        },
        animationSpec = tween(300),
        label = "card_ecu_color",
    )

    val elmStatusText = when (connectionState) {
        is ConnectionState.Disconnected -> "Disconnected"
        is ConnectionState.Connecting -> "Connecting…"
        is ConnectionState.Initializing -> "Initializing…"
        is ConnectionState.Connected -> "Connected"
        is ConnectionState.Error -> connectionState.message
    }

    val ecuStatusText = when {
        ecuResponding -> "Connected"
        elmConnected -> "Waiting for ECU…"
        else -> "–"
    }

    Surface(
        modifier = modifier
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
            .clickable(onClick = onRetryClick),
        shape = shape,
        color = DarkSurface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatusCardRow(
                label = "ELM",
                statusText = elmStatusText,
                dotColor = elmColor,
                pulsing = elmPulsing,
                isError = connectionState is ConnectionState.Error,
            )
            StatusCardRow(
                label = "ECU",
                statusText = ecuStatusText,
                dotColor = ecuColor,
                pulsing = ecuPulsing,
                isError = false,
            )
        }
    }
}

@Composable
private fun StatusCardRow(
    label: String,
    statusText: String,
    dotColor: androidx.compose.ui.graphics.Color,
    pulsing: Boolean,
    isError: Boolean,
) {
    val pulseAlpha = if (pulsing) {
        val transition = rememberInfiniteTransition(label = "${label}_pulse")
        val alpha by transition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(800),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "${label}_pulse_alpha",
        )
        alpha
    } else {
        1f
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .alpha(pulseAlpha)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = statusText,
            color = if (isError) StatusDisconnected else TextPrimary,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun CardDisconnectedPreview() {
    PowerDriverTheme {
        ConnectionStatusCard(
            connectionState = ConnectionState.Disconnected,
            ecuResponding = false,
            onRetryClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun CardConnectingPreview() {
    PowerDriverTheme {
        ConnectionStatusCard(
            connectionState = ConnectionState.Connecting,
            ecuResponding = false,
            onRetryClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun CardElmConnectedPreview() {
    PowerDriverTheme {
        ConnectionStatusCard(
            connectionState = ConnectionState.Connected("00:11:22"),
            ecuResponding = false,
            onRetryClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun CardBothConnectedPreview() {
    PowerDriverTheme {
        ConnectionStatusCard(
            connectionState = ConnectionState.Connected("00:11:22"),
            ecuResponding = true,
            onRetryClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun CardErrorPreview() {
    PowerDriverTheme {
        ConnectionStatusCard(
            connectionState = ConnectionState.Error("Connection reset by peer"),
            ecuResponding = false,
            onRetryClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
