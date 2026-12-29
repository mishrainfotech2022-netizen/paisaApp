package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ui.PaisaTrackApp
import com.example.ui.viewmodel.PaisaTrackViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PaisaTrackApplication
        val factory = PaisaTrackViewModel.Factory(
            repository = app.container.repository,
            apkUpdateManager = app.container.apkUpdateManager
        )
        val viewModel = ViewModelProvider(this, factory)[PaisaTrackViewModel::class.java]

        setContent {
            PaisaTrackApp(viewModel = viewModel)
        }
    }
}
