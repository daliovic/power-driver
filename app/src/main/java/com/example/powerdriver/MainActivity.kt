package com.example.powerdriver

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.powerdriver.data.trip.TripRecordingManager
import com.example.powerdriver.presentation.navigation.PowerDriverNavGraph
import com.example.powerdriver.ui.theme.PowerDriverTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // Eagerly initialize so auto-record works without visiting the Track screen
    @Inject lateinit var tripRecordingManager: TripRecordingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            PowerDriverTheme {
                BatteryOptimizationPrompt()
                PowerDriverNavGraph()
            }
        }
    }
}

@Composable
private fun BatteryOptimizationPrompt() {
    val context = LocalContext.current
    var showDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isIgnoringBatteryOptimizations(context.packageName)) {
            showDialog = true
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Disable Battery Optimization") },
            text = {
                Text(
                    "Power Driver needs to maintain a Bluetooth connection in the background. " +
                        "Please disable battery optimization so the connection isn't interrupted."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDialog = false
                    val intent = Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${context.packageName}"),
                    )
                    context.startActivity(intent)
                }) {
                    Text("Disable")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Not Now")
                }
            },
        )
    }
}
