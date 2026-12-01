package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.SpendPulseApp
import com.example.ui.SpendPulseViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: SpendPulseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SpendPulseApp(viewModel = viewModel)
        }
    }
}
