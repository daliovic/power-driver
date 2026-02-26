package com.example.powerdriver.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.powerdriver.domain.model.ConnectionState
import com.example.powerdriver.domain.model.DrivingMode
import com.example.powerdriver.ui.theme.AccentBlue
import com.example.powerdriver.ui.theme.CardBorder
import com.example.powerdriver.ui.theme.DarkBackground
import com.example.powerdriver.ui.theme.DarkSurface
import com.example.powerdriver.ui.theme.GaugeGreen
import com.example.powerdriver.ui.theme.GaugeRed
import com.example.powerdriver.ui.theme.GaugeYellow
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextSecondary

@Composable
fun ShiftSettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToProfiles: () -> Unit = {},
    viewModel: ShiftSettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ShiftSettingsContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onNavigateToProfiles = onNavigateToProfiles,
        onDrivingModeSelected = viewModel::onDrivingModeSelected,
        onUpshiftRpmChanged = viewModel::onUpshiftRpmChanged,
        onDownshiftRpmChanged = viewModel::onDownshiftRpmChanged,
        onRedlineRpmChanged = viewModel::onRedlineRpmChanged,
        onAudibleAlertToggled = viewModel::onAudibleAlertToggled,
        onAlertVolumeChanged = viewModel::onAlertVolumeChanged,
        onResetToDefaults = viewModel::onResetToDefaults,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShiftSettingsContent(
    uiState: ShiftSettingsUiState,
    onNavigateBack: () -> Unit,
    onNavigateToProfiles: () -> Unit,
    onDrivingModeSelected: (DrivingMode) -> Unit,
    onUpshiftRpmChanged: (Int) -> Unit,
    onDownshiftRpmChanged: (Int) -> Unit,
    onRedlineRpmChanged: (Int) -> Unit,
    onAudibleAlertToggled: (Boolean) -> Unit,
    onAlertVolumeChanged: (Float) -> Unit,
    onResetToDefaults: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        TopAppBar(
            title = { Text("Shift Logic") },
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
            // Vehicle profile card
            item {
                VehicleProfileCard(
                    profileName = uiState.activeProfileName,
                    connectionState = uiState.connectionState,
                    onClick = onNavigateToProfiles,
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Feedback settings section
            item {
                SectionHeader(text = "FEEDBACK SETTINGS")
                FeedbackSection(
                    audibleAlert = uiState.audibleAlert,
                    alertVolume = uiState.alertVolume,
                    onAudibleAlertToggled = onAudibleAlertToggled,
                    onAlertVolumeChanged = onAlertVolumeChanged,
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Driving mode selector
            item {
                SectionHeader(text = "DRIVING MODE")
                DrivingModeSelector(
                    currentMode = uiState.drivingMode,
                    onModeSelected = onDrivingModeSelected,
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            // RPM thresholds
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "RPM THRESHOLDS (${uiState.drivingMode.label.uppercase()})",
                        style = MaterialTheme.typography.labelLarge,
                        color = AccentBlue,
                    )
                    Text(
                        text = "Reset to Default",
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentBlue,
                        modifier = Modifier.clickable { onResetToDefaults() },
                    )
                }
                ThresholdsList(
                    upshiftRpm = uiState.upshiftRpm,
                    downshiftRpm = uiState.downshiftRpm,
                    redlineRpm = uiState.redlineRpm,
                    onUpshiftRpmChanged = onUpshiftRpmChanged,
                    onDownshiftRpmChanged = onDownshiftRpmChanged,
                    onRedlineRpmChanged = onRedlineRpmChanged,
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Calibrate button
            item {
                val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(DarkSurface)
                        .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Calibrate Gear Ratios",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = "Use calibration if the displayed gear does not match your actual gear while driving.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 8.dp, start = 8.dp, end = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = AccentBlue,
        modifier = Modifier.padding(bottom = 12.dp),
    )
}

@Composable
private fun VehicleProfileCard(
    profileName: String?,
    connectionState: ConnectionState,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(CardBorder),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.DirectionsCar,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "ACTIVE PROFILE",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                letterSpacing = 1.sp,
            )
            Text(
                text = profileName ?: "No profile selected",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val statusText = when (connectionState) {
                is ConnectionState.Connected -> "Connected · OBD-II Ready"
                else -> "Not connected"
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = AccentBlue,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = "Manage profiles",
            tint = TextSecondary,
        )
    }
}

@Composable
private fun FeedbackSection(
    audibleAlert: Boolean,
    alertVolume: Float,
    onAudibleAlertToggled: (Boolean) -> Unit,
    onAlertVolumeChanged: (Float) -> Unit,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape),
    ) {
        // Audible toggle row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onAudibleAlertToggled(!audibleAlert) }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AccentBlue.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                    contentDescription = null,
                    tint = AccentBlue,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Audible Shift Alert",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Beep when RPM threshold is met",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            androidx.compose.material3.Switch(
                checked = audibleAlert,
                onCheckedChange = onAudibleAlertToggled,
                colors = androidx.compose.material3.SwitchDefaults.colors(
                    checkedThumbColor = AccentBlue,
                    checkedTrackColor = AccentBlue.copy(alpha = 0.3f),
                ),
            )
        }

        // Volume slider
        if (audibleAlert) {
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Alert Volume",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${(alertVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AccentBlue,
                    )
                }
                Slider(
                    value = alertVolume,
                    onValueChange = onAlertVolumeChanged,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentBlue,
                        activeTrackColor = AccentBlue,
                    ),
                )
            }
        }
    }
}

@Composable
private fun DrivingModeSelector(
    currentMode: DrivingMode,
    onModeSelected: (DrivingMode) -> Unit,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DrivingMode.entries.forEach { mode ->
            val selected = mode == currentMode
            val modeShape = RoundedCornerShape(8.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(modeShape)
                    .background(if (selected) AccentBlue else Color.Transparent)
                    .clickable { onModeSelected(mode) }
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) Color.White else TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun ThresholdsList(
    upshiftRpm: Int,
    downshiftRpm: Int,
    redlineRpm: Int,
    onUpshiftRpmChanged: (Int) -> Unit,
    onDownshiftRpmChanged: (Int) -> Unit,
    onRedlineRpmChanged: (Int) -> Unit,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape),
    ) {
        ThresholdRow(
            icon = Icons.Outlined.KeyboardArrowUp,
            iconColor = GaugeGreen,
            title = "Upshift Point",
            description = "Optimal for fuel & power balance",
            rpm = upshiftRpm,
            onRpmChanged = onUpshiftRpmChanged,
            rpmRange = 1500..5000,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(1.dp)
                .background(CardBorder),
        )
        ThresholdRow(
            icon = Icons.Outlined.KeyboardArrowDown,
            iconColor = GaugeRed,
            title = "Downshift Point",
            description = "Prevent lugging engine",
            rpm = downshiftRpm,
            onRpmChanged = onDownshiftRpmChanged,
            rpmRange = 800..3000,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(1.dp)
                .background(CardBorder),
        )
        ThresholdRow(
            icon = Icons.Outlined.Warning,
            iconColor = GaugeYellow,
            title = "Redline Warning",
            description = "Aggressive flashing alert",
            rpm = redlineRpm,
            onRpmChanged = onRedlineRpmChanged,
            rpmRange = 5000..8000,
        )
    }
}

@Composable
private fun ThresholdRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    description: String,
    rpm: Int,
    onRpmChanged: (Int) -> Unit,
    rpmRange: IntRange,
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Text(
                text = "%,d".format(rpm),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "RPM",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Slider(
            value = rpm.toFloat(),
            onValueChange = { onRpmChanged(it.toInt()) },
            valueRange = rpmRange.first.toFloat()..rpmRange.last.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = iconColor,
                activeTrackColor = iconColor,
            ),
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 900)
@Composable
private fun ShiftSettingsPreview() {
    PowerDriverTheme {
        ShiftSettingsContent(
            uiState = ShiftSettingsUiState(
                connectionState = ConnectionState.Connected("DEMO"),
                activeProfileName = "Citroën C1 1.0L",
            ),
            onNavigateBack = {},
            onNavigateToProfiles = {},
            onDrivingModeSelected = {},
            onUpshiftRpmChanged = {},
            onDownshiftRpmChanged = {},
            onRedlineRpmChanged = {},
            onAudibleAlertToggled = {},
            onAlertVolumeChanged = {},
            onResetToDefaults = {},
        )
    }
}
