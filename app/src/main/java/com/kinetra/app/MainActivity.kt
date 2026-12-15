package com.kinetra.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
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
    private val latestIntentState = mutableStateOf<Intent?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        latestIntentState.value = intent
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Initialize AndroidX SplashScreen for system cold launch
        val splashScreen = installSplashScreen()

        super.onCreate(savedInstanceState)
        latestIntentState.value = intent

        // Dismiss AndroidX system splash view immediately so our Compose splash takes over seamlessly
        splashScreen.setOnExitAnimationListener { splashScreenView ->
            splashScreenView.remove()
        }

        // Restore saved appearance preferences & device-local auth session before first composition
        AppearanceManager.initialize(this)
        SessionManager.initialize(this)
        com.kinetra.app.tracking.audio.AudioCoachingManager.initialize(this)
        com.kinetra.app.tracking.hydration.HydrationPreferencesManager.initialize(this)
        com.kinetra.app.data.RetrofitClient.initConfig(this)

        // Initialize wearable sensor manager, Health Connect, route planner & local workout repository
        WearableManager.initialize(this)
        com.kinetra.app.wearable.healthconnect.HealthConnectRepository.initialize(this)
        com.kinetra.app.tracking.route.RoutePlannerManager.initialize(this)
        WorkoutRepository.initialize(this)
        com.kinetra.app.ui.home.DailyStepGoalManager.initialize(this)
        com.kinetra.app.tracking.service.TrackingForegroundService.recoverIfNeeded(this)
        if (SessionManager.isAuthenticated()) {
            lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { com.kinetra.app.tracking.repository.LiveActivitySyncManager.flushPendingQueue() }
            }
        }

        setContent {
            val destination by splashViewModel.destination.collectAsState()
            val showSplash = destination is SplashDestination.Pending
            val activeIntent = latestIntentState.value ?: intent
            val openEventId = remember(activeIntent) {
                activeIntent?.getIntExtra(
                    com.kinetra.app.ui.notifications.NotificationHelper.EXTRA_OPEN_EVENT_ID,
                    -1
                )?.takeIf { it > 0 }
            }
            val openNotifId = remember(activeIntent) {
                activeIntent?.getIntExtra(
                    com.kinetra.app.ui.notifications.NotificationHelper.EXTRA_NOTIFICATION_ID,
                    -1
                )?.takeIf { it > 0 }
            }
            val openLiveTracking = remember(activeIntent) {
                activeIntent?.getBooleanExtra(
                    com.kinetra.app.ui.notifications.NotificationHelper.EXTRA_OPEN_LIVE_TRACKING,
                    false
                ) == true
            }
            val launchedForHcRationale = remember(activeIntent) {
                activeIntent?.action == "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" ||
                    activeIntent?.action == "android.intent.action.VIEW_PERMISSION_USAGE"
            }
            var showRationaleDialog by remember(launchedForHcRationale) { mutableStateOf(launchedForHcRationale) }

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
                            MainContainer(
                                initialOpenEventId = openEventId,
                                initialNotificationId = openNotifId,
                                initialOpenLiveTracking = openLiveTracking
                            )
                        }
                    }

                    if (showRationaleDialog && !showSplash) {
                        AlertDialog(
                            onDismissRequest = { showRationaleDialog = false },
                            title = { Text("KINETRA Health Connect Privacy") },
                            text = {
                                Text(
                                    "KINETRA requests read-only access to Exercise Sessions, Heart Rate, Steps, Distance, Calories, and Speed in Health Connect so you can view smartwatch data (such as Fastrack Volt S1 via Fastrack Smart or Google Fit) alongside your Phone GPS workouts. Health Connect imports remain locally on your device and are never uploaded automatically."
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = { showRationaleDialog = false }) {
                                    Text("Understood")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
