package com.example.powerdriver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.powerdriver.presentation.navigation.PowerDriverNavGraph
import com.example.powerdriver.ui.theme.PowerDriverTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PowerDriverTheme {
                PowerDriverNavGraph()
            }
        }
    }
}
