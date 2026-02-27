package com.example.powerdriver.presentation.track

import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.powerdriver.domain.model.Trip
import com.example.powerdriver.ui.theme.AccentBlue
import com.example.powerdriver.ui.theme.CardBorder
import com.example.powerdriver.ui.theme.DarkBackground
import com.example.powerdriver.ui.theme.DarkSurface
import com.example.powerdriver.ui.theme.DarkSurfaceVariant
import com.example.powerdriver.ui.theme.GaugeGreen
import com.example.powerdriver.ui.theme.GaugeRed
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun TrackScreen(
    viewModel: TrackViewModel = hiltViewModel(),
    onNavigateToTripDetail: (Long) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var locationGranted by remember { mutableStateOf(false) }
    var pendingStart by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        locationGranted = granted
        if (granted && pendingStart) {
            pendingStart = false
            viewModel.startRecording()
        }
    }

    // Request location permission eagerly so the grant dialog isn't delayed
    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    TrackContent(
        uiState = uiState,
        onStartRecording = {
            if (uiState.isDemoMode || locationGranted) {
                viewModel.startRecording()
            } else {
                pendingStart = true
                permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        },
        onStopRecording = viewModel::stopRecording,
        onDeleteTrip = viewModel::deleteTrip,
        onTripClick = onNavigateToTripDetail,
    )
}

@Composable
private fun TrackContent(
    uiState: TrackUiState,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onDeleteTrip: (Long) -> Unit,
    onTripClick: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Trip Tracking",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            // Recording panel
            item {
                RecordingPanel(
                    isRecording = uiState.isRecording,
                    elapsedMs = uiState.elapsedMs,
                    distanceKm = uiState.distanceKm,
                    currentSpeedKmh = uiState.currentSpeedKmh,
                    avgSpeedKmh = uiState.avgSpeedKmh,
                    maxSpeedKmh = uiState.maxSpeedKmh,
                    pointCount = uiState.pointCount,
                    isDemoMode = uiState.isDemoMode,
                    onStart = onStartRecording,
                    onStop = onStopRecording,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // Trip history header
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "TRIP HISTORY",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        letterSpacing = 1.5.sp,
                    )
                    Text(
                        text = "${uiState.trips.size} trips",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (uiState.trips.isEmpty()) {
                item {
                    EmptyTripsCard(modifier = Modifier.padding(horizontal = 16.dp))
                }
            } else {
                items(uiState.trips, key = { it.id }) { trip ->
                    TripSummaryCard(
                        trip = trip,
                        onClick = { onTripClick(trip.id) },
                        onDelete = { onDeleteTrip(trip.id) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordingPanel(
    isRecording: Boolean,
    elapsedMs: Long,
    distanceKm: Double,
    currentSpeedKmh: Float,
    avgSpeedKmh: Double,
    maxSpeedKmh: Double,
    pointCount: Int,
    isDemoMode: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    val borderColor = if (isRecording) GaugeRed.copy(alpha = 0.5f) else CardBorder

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, borderColor, shape)
            .padding(16.dp),
    ) {
        // Status row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isRecording) {
                    PulsingDot(color = GaugeRed)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "RECORDING",
                        style = MaterialTheme.typography.labelMedium,
                        color = GaugeRed,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(TextSecondary),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "IDLE",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        letterSpacing = 1.5.sp,
                    )
                }
            }
            if (isDemoMode) {
                Text(
                    text = "DEMO",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFEAB308),
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (isRecording) {
            Spacer(modifier = Modifier.height(16.dp))

            // Live stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                LiveStat(
                    label = "TIME",
                    value = formatDuration(elapsedMs),
                    modifier = Modifier.weight(1f),
                )
                LiveStat(
                    label = "DISTANCE",
                    value = "%.2f km".format(distanceKm),
                    modifier = Modifier.weight(1f),
                )
                LiveStat(
                    label = "SPEED",
                    value = "%.0f km/h".format(currentSpeedKmh),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                LiveStat(
                    label = "AVG",
                    value = "%.1f km/h".format(avgSpeedKmh),
                    modifier = Modifier.weight(1f),
                )
                LiveStat(
                    label = "MAX",
                    value = "%.1f km/h".format(maxSpeedKmh),
                    modifier = Modifier.weight(1f),
                )
                LiveStat(
                    label = "POINTS",
                    value = "$pointCount",
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Stop button
            Button(
                onClick = onStop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GaugeRed),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Stop Recording",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        } else {
            Spacer(modifier = Modifier.height(16.dp))

            // Start button
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GaugeGreen),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Start Trip Recording",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun LiveStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            letterSpacing = 1.sp,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PulsingDot(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )
    Box(
        modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha)),
    )
}

@Composable
private fun TripSummaryCard(
    trip: Trip,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Route icon
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(DarkSurfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Route,
                contentDescription = null,
                tint = AccentBlue,
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Trip info
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatDate(trip.startTimeMs),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "%.1f km".format(trip.distanceKm),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = formatDuration(trip.durationMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "%.0f km/h avg".format(trip.avgSpeedKmh),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        // Delete button
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = "Delete trip",
                tint = TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun EmptyTripsCard(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.Timer,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(32.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "No trips recorded yet",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Start your first recording above",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary.copy(alpha = 0.6f),
        )
    }
}

private fun formatDuration(ms: Long): String {
    val hours = TimeUnit.MILLISECONDS.toHours(ms)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(ms) % 60
    val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

private val dateFormat = SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.US)

private fun formatDate(timestampMs: Long): String = dateFormat.format(Date(timestampMs))

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
private fun TrackScreenIdlePreview() {
    val now = System.currentTimeMillis()
    PowerDriverTheme {
        TrackContent(
            uiState = TrackUiState(
                trips = listOf(
                    Trip(
                        id = 1,
                        startTimeMs = now - 3_600_000,
                        endTimeMs = now - 1_800_000,
                        distanceKm = 12.4,
                        avgSpeedKmh = 42.0,
                        maxSpeedKmh = 78.0,
                    ),
                    Trip(
                        id = 2,
                        startTimeMs = now - 86_400_000,
                        endTimeMs = now - 82_800_000,
                        distanceKm = 28.7,
                        avgSpeedKmh = 56.0,
                        maxSpeedKmh = 112.0,
                    ),
                ),
            ),
            onStartRecording = {},
            onStopRecording = {},
            onDeleteTrip = {},
            onTripClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
private fun TrackScreenRecordingPreview() {
    PowerDriverTheme {
        TrackContent(
            uiState = TrackUiState(
                isRecording = true,
                currentTripId = 1,
                elapsedMs = 754_000L,
                distanceKm = 5.23,
                currentSpeedKmh = 62f,
                avgSpeedKmh = 45.2,
                maxSpeedKmh = 88.0,
                pointCount = 754,
                isDemoMode = true,
            ),
            onStartRecording = {},
            onStopRecording = {},
            onDeleteTrip = {},
            onTripClick = {},
        )
    }
}
