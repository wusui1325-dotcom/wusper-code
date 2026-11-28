package com.wusper.code

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.wusper.code.core.auth.GoogleDriveOAuth
import com.wusper.code.ui.WusperRoot
import com.wusper.code.ui.theme.WusperCodeTheme
import com.wusper.code.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (GoogleDriveOAuth.isOAuthRedirect(data)) {
            vm.handleGoogleDriveOAuthRedirect(data)
        }
    }
}
