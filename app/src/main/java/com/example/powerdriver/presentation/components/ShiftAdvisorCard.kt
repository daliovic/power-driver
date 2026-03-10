package com.example.powerdriver.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.powerdriver.ui.theme.CardBorder
import com.example.powerdriver.ui.theme.DarkSurface
import com.example.powerdriver.ui.theme.GaugeGreen
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextDisabled
import com.example.powerdriver.ui.theme.TextSecondary

@Composable
fun ShiftAdvisorCard(
    currentGear: Int?,
    suggestedGear: Int?,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    val hasRecommendation = currentGear != null && suggestedGear != null

    // Scale font sizes based on scale factor
    val gearFontSize = (36 * scale).sp      // displaySmall baseline ~36sp
    val arrowFontSize = (28 * scale).sp     // headlineMedium baseline ~28sp
    val okFontSize = (28 * scale).sp
    val okSubFontSize = (22 * scale).sp     // titleMedium baseline ~22sp
    val noDataFontSize = (28 * scale).sp
    val iconSize = (48 * scale).dp
    val iconFontSize = (22 * scale).sp

    Surface(
        modifier = modifier
            .border(
                width = if (hasRecommendation) 2.dp else PowerDriverDimens.cardBorderWidth,
                color = if (hasRecommendation) GaugeGreen.copy(alpha = 0.5f) else CardBorder,
                shape = shape,
            ),
        shape = shape,
        color = DarkSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(PowerDriverDimens.widgetPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SHIFT ADVISOR",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
                if (hasRecommendation) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((8 * scale).dp),
                    ) {
                        Text(
                            text = "$currentGear",
                            fontSize = gearFontSize,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "\u2192",
                            fontSize = arrowFontSize,
                            color = GaugeGreen,
                        )
                        Text(
                            text = "$suggestedGear",
                            fontSize = gearFontSize,
                            color = GaugeGreen,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else if (currentGear != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Gear $currentGear",
                            fontSize = okFontSize,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "\u00b7 OK",
                            fontSize = okSubFontSize,
                            color = TextSecondary,
                        )
                    }
                } else {
                    Text(
                        text = "---",
                        fontSize = noDataFontSize,
                        color = TextDisabled,
                    )
                }
            }

            // Gear icon circle
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(CircleShape)
                    .background(
                        if (hasRecommendation) GaugeGreen.copy(alpha = 0.15f)
                        else CardBorder.copy(alpha = 0.3f),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "\u2699",
                    fontSize = iconFontSize,
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun ShiftAdvisorUpshiftPreview() {
    PowerDriverTheme {
        ShiftAdvisorCard(
            currentGear = 3,
            suggestedGear = 4,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun ShiftAdvisorScaledPreview() {
    PowerDriverTheme {
        ShiftAdvisorCard(
            currentGear = 3,
            suggestedGear = 4,
            scale = 1.6f,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun ShiftAdvisorOkPreview() {
    PowerDriverTheme {
        ShiftAdvisorCard(
            currentGear = 4,
            suggestedGear = null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101C22)
@Composable
private fun ShiftAdvisorNoDataPreview() {
    PowerDriverTheme {
        ShiftAdvisorCard(
            currentGear = null,
            suggestedGear = null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        )
    }
}
