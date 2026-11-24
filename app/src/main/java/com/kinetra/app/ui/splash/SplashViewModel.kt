package com.kinetra.app.ui.splash

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetra.app.data.AuthSessionState
import com.kinetra.app.data.SessionManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Startup navigation destinations resolved during the splash screen.
 */
sealed class SplashDestination {
    /** Splash animation or session verification is in progress. */
    object Pending : SplashDestination()

    /** Session verified — navigate directly to Home dashboard. */
    object Home : SplashDestination()

    /** No valid session — navigate directly to Welcome / Login screen. */
    object Welcome : SplashDestination()
}

/**
 * Orchestrates KINETRA's official startup sequence:
 * 1. Cold launch splash display (black #0A0A0A + maroon K emblem #800020).
 * 2. Subtle white KINETRA wordmark animation (~750 ms minimum display time).
 * 3. Concurrent device-isolated session check via [SessionManager].
 * 4. Seamless direct transition to [SplashDestination.Home] or [SplashDestination.Welcome].
 */
class SplashViewModel : ViewModel() {

    private val _destination = MutableStateFlow<SplashDestination>(SplashDestination.Pending)
    val destination: StateFlow<SplashDestination> = _destination.asStateFlow()

    private var hasStarted = false

    fun startStartupFlow(context: Context) {
        if (hasStarted) return
        hasStarted = true

        viewModelScope.launch {
            // 1. Minimum brand animation duration (1050 ms) to ensure the 2-stage animation
            // (K emblem fade/scale, followed by wordmark fade-in and settle) completes smoothly.
            val animationDelay = launch {
                delay(1050)
            }

            // 2. Concurrently validate authentication session in background
            val sessionCheck = launch {
                val currentAuth = SessionManager.authState.value
                if (currentAuth is AuthSessionState.Checking) {
                    val completed = withTimeoutOrNull(2500L) {
                        SessionManager.validatePersistedSession(context)
                    }

                    // Defensive fallback: If network check times out, use cached profile offline
                    if (completed == null && SessionManager.authState.value is AuthSessionState.Checking) {
                        val cached = SessionManager.currentUser.value
                        val token = SessionManager.getAuthToken()
                        if (cached != null && !token.isNullOrBlank()) {
                            SessionManager.setAuthenticatedOffline(cached, token)
                        } else {
                            SessionManager.clearSession(context)
                        }
                    }
                }
            }

            // Await both the minimum animation time and session validation
            animationDelay.join()
            sessionCheck.join()

            // 3. Resolve destination cleanly based on device authentication state
            val finalAuth = SessionManager.authState.value
            _destination.value = if (finalAuth is AuthSessionState.Authenticated) {
                SplashDestination.Home
            } else {
                SplashDestination.Welcome
            }
        }
    }
}
