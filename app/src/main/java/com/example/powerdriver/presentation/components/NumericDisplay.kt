package com.example.powerdriver.presentation.components

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextDisabled
import com.example.powerdriver.ui.theme.TextSecondary

@Composable
fun NumericDisplay(
    value: Int?,
    unit: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val animatedValue by animateIntAsState(
        targetValue = value ?: 0,
        animationSpec = tween(durationMillis = 200),
        label = "numeric_value",
    )

    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = if (value != null) "$animatedValue" else "---",
            style = MaterialTheme.typography.displaySmall,
            color = if (value != null) MaterialTheme.colorScheme.onSurface else TextDisabled,
            textAlign = TextAlign.Center,
        )
        Text(
            text = unit,
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun NumericDisplayPreview() {
    PowerDriverTheme {
        NumericDisplay(value = 78, unit = "km/h", label = "SPEED")
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun NumericDisplayNoDataPreview() {
    PowerDriverTheme {
        NumericDisplay(value = null, unit = "km/h", label = "SPEED")
    }
}
