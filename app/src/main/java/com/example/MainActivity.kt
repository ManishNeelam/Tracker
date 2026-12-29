package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.ClassTrackRoot
import com.example.ui.ClassTrackViewModel
import com.example.ui.theme.ClassTrackTheme

class MainActivity : ComponentActivity() {
    private val viewModel: ClassTrackViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            ClassTrackTheme(darkTheme = uiState.isDarkMode) {
                ClassTrackRoot(
                    uiState = uiState,
                    viewModel = viewModel,
                )
            }
        }
    }
}
