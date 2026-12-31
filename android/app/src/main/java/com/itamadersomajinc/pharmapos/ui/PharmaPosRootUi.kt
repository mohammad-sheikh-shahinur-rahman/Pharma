package com.itamadersomajinc.pharmapos.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itamadersomajinc.pharmapos.ui.login.LoginScreen
import com.itamadersomajinc.pharmapos.ui.onboarding.OnboardingScreen
import com.itamadersomajinc.pharmapos.ui.shell.MainShell
import com.itamadersomajinc.pharmapos.ui.theme.PharmaPosTheme

@Composable
fun PharmaPosRootUi(rootViewModel: RootViewModel = hiltViewModel()) {
    val state by rootViewModel.state.collectAsStateWithLifecycle()
    PharmaPosTheme(themeMode = state.themeMode) {
        Surface(modifier = Modifier.fillMaxSize()) {
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                !state.setupCompleted -> OnboardingScreen(
                    onCompleteSetup = rootViewModel::completeOnboarding,
                    onSkipToDemo = rootViewModel::startDemoMode
                )
                state.currentUser == null -> LoginScreen(
                    users = state.users,
                    profile = state.profile,
                    onLogin = rootViewModel::login,
                    onRerunOnboarding = rootViewModel::rerunOnboarding
                )
                else -> MainShell(
                    state = state,
                    onLogout = rootViewModel::logout,
                    onSwitchRole = rootViewModel::switchUserRole,
                    onRerunOnboarding = rootViewModel::rerunOnboarding,
                    onSetTheme = rootViewModel::setTheme,
                    onShowToast = rootViewModel::showToast,
                    onClearToast = rootViewModel::clearToast
                )
            }
            LaunchedEffect(state.toast) {
                if (state.toast != null) {
                    kotlinx.coroutines.delay(4000)
                    rootViewModel.clearToast()
                }
            }
        }
    }
}
