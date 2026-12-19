package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.PocketScreenApp
import com.example.ui.WorkspaceViewModel
import com.example.ui.theme.DevicePulseTheme

class MainActivity : ComponentActivity() {

    private val workspaceViewModel: WorkspaceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by workspaceViewModel.uiState.collectAsStateWithLifecycle()
            DevicePulseTheme(darkTheme = true) {
                PocketScreenApp(
                    state = uiState,
                    viewModel = workspaceViewModel
                )
            }
        }
    }
}
