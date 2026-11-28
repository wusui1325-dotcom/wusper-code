package com.wusper.code

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wusper.code.ui.WusperRoot
import com.wusper.code.ui.theme.WusperCodeTheme
import com.wusper.code.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val uiState by vm.uiState.collectAsState()

            LaunchedEffect(uiState.isAgentRunning, uiState.settings.keepScreenOnWhileRunning) {
                if (uiState.isAgentRunning && uiState.settings.keepScreenOnWhileRunning) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(uiState.settings.secureScreenFlag) {
                if (uiState.settings.secureScreenFlag) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            WusperCodeTheme(
                themeMode = uiState.settings.themeMode,
                fontScale = uiState.settings.uiFontScale
            ) {
                WusperRoot(vm = vm, state = uiState)
            }
        }
    }
}
