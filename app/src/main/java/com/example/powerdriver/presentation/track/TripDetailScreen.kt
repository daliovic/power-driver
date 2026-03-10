package com.example.powerdriver.presentation.track

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.powerdriver.domain.model.Trip
import com.example.powerdriver.domain.model.TripPoint
import com.example.powerdriver.ui.theme.AccentBlue
import com.example.powerdriver.ui.theme.AccentBlueDim
import com.example.powerdriver.ui.theme.CardBorder
import com.example.powerdriver.ui.theme.DarkBackground
import com.example.powerdriver.ui.theme.DarkSurface
import com.example.powerdriver.ui.theme.DarkSurfaceVariant
import com.example.powerdriver.ui.theme.GaugeGreen
import com.example.powerdriver.ui.theme.GaugeRed
import com.example.powerdriver.ui.theme.GaugeTrack
import com.example.powerdriver.ui.theme.GaugeYellow
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun TripDetailScreen(
    viewModel: TripDetailViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onNavigateBack()
    }

    TripDetailContent(
        uiState = uiState,
        onBack = onNavigateBack,
        onDelete = viewModel::deleteTrip,
    )
}

@Composable
private fun TripDetailContent(
    uiState: TripDetailUiState,
    onBack: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = "Trip Details",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = AccentBlue)
            }
            return
        }

        val trip = uiState.trip ?: return

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            // Summary header
            item {
                TripSummaryHeader(
                    trip = trip,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // Stats grid
            item {
                Spacer(modifier = Modifier.height(12.dp))
                StatsGrid(
                    trip = trip,
                    pointCount = uiState.points.size,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // Speed chart
            if (uiState.points.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    SpeedChart(
                        points = uiState.points,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                // Sensor charts
                val sensorCharts = buildSensorChartData(uiState.points)
                sensorCharts.forEach { chart ->
                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                        SensorChart(
                            title = chart.title,
                            unit = chart.unit,
                            values = chart.values,
                            timestamps = chart.timestamps,
                            lineColor = chart.color,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }

            // Delete button
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onDelete,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GaugeRed.copy(alpha = 0.15f),
                        contentColor = GaugeRed,
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Delete Trip",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun TripSummaryHeader(
    trip: Trip,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(DarkSurfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Route,
                contentDescription = null,
                tint = AccentBlue,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(
                text = formatDetailDate(trip.startTimeMs),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${formatDuration(trip.durationMs)} · ${trip.drivingMode} mode",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun StatsGrid(
    trip: Trip,
    pointCount: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DetailStatCard(
                icon = Icons.Outlined.Route,
                label = "DISTANCE",
                value = "%.2f km".format(trip.distanceKm),
                accentColor = AccentBlue,
                modifier = Modifier.weight(1f),
            )
            DetailStatCard(
                icon = Icons.Outlined.Timer,
                label = "DURATION",
                value = formatDuration(trip.durationMs),
                accentColor = AccentBlue,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DetailStatCard(
                icon = Icons.Outlined.Speed,
                label = "AVG SPEED",
                value = "%.1f km/h".format(trip.avgSpeedKmh),
                accentColor = AccentBlue,
                modifier = Modifier.weight(1f),
            )
            DetailStatCard(
                icon = Icons.Outlined.Speed,
                label = "MAX SPEED",
                value = "%.1f km/h".format(trip.maxSpeedKmh),
                accentColor = GaugeRed,
                modifier = Modifier.weight(1f),
            )
        }
        DetailStatCard(
            icon = Icons.Outlined.Route,
            label = "DATA POINTS",
            value = "%,d recorded".format(pointCount),
            accentColor = AccentBlue,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DetailStatCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                letterSpacing = 1.sp,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun SpeedChart(
    points: List<TripPoint>,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
            .padding(16.dp),
    ) {
        Text(
            text = "SPEED OVER TIME",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            letterSpacing = 1.5.sp,
        )
        Spacer(modifier = Modifier.height(12.dp))

        val lineColor = AccentBlue
        val fillColor = AccentBlue.copy(alpha = 0.15f)
        val gridColor = GaugeTrack

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
        ) {
            if (points.size < 2) return@Canvas

            // Downsample for rendering
            val maxDrawPoints = 200
            val sampled = if (points.size > maxDrawPoints) {
                val step = points.size.toFloat() / maxDrawPoints
                List(maxDrawPoints) { i -> points[(i * step).toInt().coerceAtMost(points.lastIndex)] }
            } else points

            val maxSpeed = sampled.maxOf { it.speedKmh }.coerceAtLeast(10f)
            val minTime = sampled.first().timestampMs.toFloat()
            val timeRange = (sampled.last().timestampMs - sampled.first().timestampMs).toFloat()
                .coerceAtLeast(1f)
            val padding = 4.dp.toPx()
            val chartW = size.width - padding * 2
            val chartH = size.height - padding * 2

            // Grid lines
            for (i in 0..4) {
                val y = padding + chartH * (1f - i / 4f)
                drawLine(
                    color = gridColor,
                    start = Offset(padding, y),
                    end = Offset(size.width - padding, y),
                    strokeWidth = 1f,
                )
            }

            // Build path
            val path = Path()
            val fillPath = Path()
            sampled.forEachIndexed { idx, pt ->
                val x = padding + chartW * ((pt.timestampMs - minTime) / timeRange)
                val y = padding + chartH * (1f - pt.speedKmh / maxSpeed)
                if (idx == 0) {
                    path.moveTo(x, y)
                    fillPath.moveTo(x, padding + chartH)
                    fillPath.lineTo(x, y)
                } else {
                    path.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }

            // Close fill path
            val lastX = padding + chartW * ((sampled.last().timestampMs - minTime) / timeRange)
            fillPath.lineTo(lastX, padding + chartH)
            fillPath.close()

            // Draw fill
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(fillColor, Color.Transparent),
                    startY = padding,
                    endY = padding + chartH,
                ),
            )

            // Draw line
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        // Y-axis labels
        val maxSpeed = points.maxOfOrNull { it.speedKmh }?.toInt() ?: 0
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "0 km/h",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Text(
                text = "$maxSpeed km/h",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
    }
}

private data class SensorChartData(
    val title: String,
    val unit: String,
    val values: List<Float>,
    val timestamps: List<Long>,
    val color: Color,
)

private fun buildSensorChartData(points: List<TripPoint>): List<SensorChartData> {
    val timestamps = points.map { it.timestampMs }

    data class Def(
        val title: String,
        val unit: String,
        val color: Color,
        val extract: (TripPoint) -> Float,
    )

    // Sensors confirmed available on the C1 (from PRD), plus others that auto-hide if no data
    val defs = listOf(
        Def("RPM", "rpm", AccentBlue) { it.rpm.toFloat() },
        Def("ENGINE LOAD", "%", GaugeYellow) { it.engineLoad.toFloat() },
        Def("COOLANT TEMP", "°C", GaugeRed) { it.coolantTemp },
        Def("THROTTLE POSITION", "%", GaugeGreen) { it.throttlePosition },
        Def("INTAKE MANIFOLD PRESSURE", "kPa", AccentBlueDim) { it.intakeManifoldPressure },
        Def("INTAKE AIR TEMP", "°C", GaugeYellow.copy(alpha = 0.8f)) { it.intakeAirTemp },
        Def("SHORT TERM FUEL TRIM", "%", GaugeGreen.copy(alpha = 0.8f)) { it.shortTermFuelTrim },
        Def("MODULE VOLTAGE", "V", AccentBlue) { it.moduleVoltage },
        // Sensors that may not be available on all vehicles — shown only if data exists
        Def("MASS AIR FLOW", "g/s", AccentBlue.copy(alpha = 0.7f)) { it.massAirFlow },
        Def("OIL TEMP", "°C", GaugeRed.copy(alpha = 0.8f)) { it.oilTemp },
        Def("FUEL LEVEL", "%", GaugeGreen) { it.fuelLevel },
        Def("FUEL RATE", "L/h", GaugeYellow) { it.fuelRate },
        Def("TIMING ADVANCE", "°", TextSecondary) { it.timingAdvance },
    )

    return defs.mapNotNull { def ->
        val values = points.map { def.extract(it) }
        // Only include if there's actual non-zero data
        if (values.any { it != 0f && !it.isNaN() }) {
            SensorChartData(def.title, def.unit, values, timestamps, def.color)
        } else null
    }
}

@Composable
private fun SensorChart(
    title: String,
    unit: String,
    values: List<Float>,
    timestamps: List<Long>,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    val fillColor = lineColor.copy(alpha = 0.15f)
    val gridColor = GaugeTrack

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, CardBorder, shape)
            .padding(16.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            letterSpacing = 1.5.sp,
        )
        Spacer(modifier = Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
        ) {
            if (values.size < 2) return@Canvas

            val maxDrawPoints = 200
            val sampled = if (values.size > maxDrawPoints) {
                val step = values.size.toFloat() / maxDrawPoints
                List(maxDrawPoints) { i -> i to (i * step).toInt().coerceAtMost(values.lastIndex) }
            } else {
                values.indices.map { it to it }
            }

            val sampledValues = sampled.map { (_, idx) -> values[idx] }
            val sampledTimestamps = sampled.map { (_, idx) -> timestamps[idx] }
            val cleanValues = sampledValues.map { if (it.isNaN()) 0f else it }

            val maxVal = cleanValues.max().coerceAtLeast(1f)
            val minVal = cleanValues.min().coerceAtMost(0f).let { if (it == maxVal) it - 1f else it }
            val range = maxVal - minVal

            val minTime = sampledTimestamps.first().toFloat()
            val timeRange = (sampledTimestamps.last() - sampledTimestamps.first()).toFloat().coerceAtLeast(1f)
            val padding = 4.dp.toPx()
            val chartW = size.width - padding * 2
            val chartH = size.height - padding * 2

            for (i in 0..4) {
                val y = padding + chartH * (1f - i / 4f)
                drawLine(
                    color = gridColor,
                    start = Offset(padding, y),
                    end = Offset(size.width - padding, y),
                    strokeWidth = 1f,
                )
            }

            val path = Path()
            val fillPath = Path()
            cleanValues.forEachIndexed { idx, v ->
                val x = padding + chartW * ((sampledTimestamps[idx] - minTime) / timeRange)
                val y = padding + chartH * (1f - (v - minVal) / range)
                if (idx == 0) {
                    path.moveTo(x, y)
                    fillPath.moveTo(x, padding + chartH)
                    fillPath.lineTo(x, y)
                } else {
                    path.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }

            val lastX = padding + chartW * ((sampledTimestamps.last() - minTime) / timeRange)
            fillPath.lineTo(lastX, padding + chartH)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(fillColor, Color.Transparent),
                    startY = padding,
                    endY = padding + chartH,
                ),
            )

            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        // Min/Max labels
        val cleanAll = values.map { if (it.isNaN()) 0f else it }
        val minDisplay = cleanAll.min()
        val maxDisplay = cleanAll.max()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatSensorValue(minDisplay, unit),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Text(
                text = formatSensorValue(maxDisplay, unit),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
    }
}

private fun formatSensorValue(value: Float, unit: String): String {
    return if (value == value.toInt().toFloat()) {
        "${value.toInt()} $unit"
    } else {
        "${"%.1f".format(value)} $unit"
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

private val detailDateFormat = SimpleDateFormat("EEEE, MMM d yyyy · HH:mm", Locale.US)

private fun formatDetailDate(timestampMs: Long): String = detailDateFormat.format(Date(timestampMs))

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
private fun TripDetailPreview() {
    val now = System.currentTimeMillis()
    val points = (0..100).map { i ->
        TripPoint(
            id = i.toLong(),
            tripId = 1,
            timestampMs = now - (100 - i) * 1000L,
            latitude = 48.8566 + i * 0.0001,
            longitude = 2.3522 + i * 0.0001,
            speedKmh = (60 + 30 * kotlin.math.sin(i * 0.1)).toFloat(),
        )
    }
    PowerDriverTheme {
        TripDetailContent(
            uiState = TripDetailUiState(
                trip = Trip(
                    id = 1,
                    startTimeMs = now - 3_600_000,
                    endTimeMs = now - 1_800_000,
                    distanceKm = 12.4,
                    avgSpeedKmh = 42.0,
                    maxSpeedKmh = 78.0,
                ),
                points = points,
                isLoading = false,
            ),
            onBack = {},
            onDelete = {},
        )
    }
}
