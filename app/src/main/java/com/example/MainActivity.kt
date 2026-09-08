package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppDashboard
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AkilliPatiViewModel
import com.google.android.gms.maps.MapsInitializer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            MapsInitializer.initialize(applicationContext, MapsInitializer.Renderer.LATEST) { renderer ->
                Log.d("MainActivity", "Google Maps initialized with renderer: $renderer")
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Google Maps initialization error", e)
        }
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val akilliPatiViewModel: AkilliPatiViewModel = viewModel()
                    AppDashboard(viewModel = akilliPatiViewModel)
                }
            }
        }
    }
}
