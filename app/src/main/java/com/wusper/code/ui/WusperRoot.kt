package com.wusper.code.ui

import androidx.compose.runtime.Composable
import com.wusper.code.ui.onboarding.OnboardingScreen
import com.wusper.code.ui.screens.SettingsScreen
import com.wusper.code.ui.screens.ToolsManagerScreen
import com.wusper.code.ui.screens.WorkspaceScreen
import com.wusper.code.ui.viewmodel.AppScreen
import com.wusper.code.ui.viewmodel.MainUiState
import com.wusper.code.ui.viewmodel.MainViewModel

@Composable
fun WusperRoot(
    vm: MainViewModel,
    state: MainUiState
) {
    when (state.screen) {
        AppScreen.ONBOARDING -> OnboardingScreen(vm = vm, state = state)
        AppScreen.WORKSPACE -> WorkspaceScreen(vm = vm, state = state)
        AppScreen.TOOLS -> ToolsManagerScreen(vm = vm, state = state)
        AppScreen.SETTINGS -> SettingsScreen(vm = vm, state = state)
    }
}
