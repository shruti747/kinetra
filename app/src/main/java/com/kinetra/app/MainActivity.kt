package com.kinetra.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.kinetra.app.data.SessionManager
import com.kinetra.app.tracking.repository.WorkoutRepository
import com.kinetra.app.ui.main.MainContainer
import com.kinetra.app.ui.splash.KinetraSplashScreen
import com.kinetra.app.ui.splash.SplashDestination
import com.kinetra.app.ui.splash.SplashViewModel
import com.kinetra.app.ui.theme.AppearanceManager
import com.kinetra.app.ui.theme.KinetraTheme
import com.kinetra.app.wearable.WearableManager

class MainActivity : ComponentActivity() {

    private val splashViewModel: SplashViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Initialize AndroidX SplashScreen for system cold launch
        val splashScreen = installSplashScreen()

        super.onCreate(savedInstanceState)

        // Dismiss AndroidX system splash view immediately so our Compose splash takes over seamlessly
        splashScreen.setOnExitAnimationListener { splashScreenView ->
            splashScreenView.remove()
        }

        // Restore saved appearance preferences & device-local auth session before first composition
        AppearanceManager.initialize(this)
        SessionManager.initialize(this)
        com.kinetra.app.data.RetrofitClient.initConfig(this)

        // Initialize wearable sensor manager & local workout repository
        WearableManager.initialize(this)
        WorkoutRepository.initialize(this)

        setContent {
            val destination by splashViewModel.destination.collectAsState()
            val showSplash = destination is SplashDestination.Pending

            KinetraTheme(forceDarkSystemBars = showSplash) {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    Crossfade(
                        targetState = showSplash,
                        animationSpec = tween(durationMillis = 320),
                        label = "splash_to_app_crossfade"
                    ) { isSplash ->
                        if (isSplash) {
                            KinetraSplashScreen(viewModel = splashViewModel)
                        } else {
                            MainContainer()
                        }
                    }
                }
            }
        }
    }
}
