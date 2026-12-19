package com.fitpulse.bento

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import com.fitpulse.bento.ui.ExportManager
import com.fitpulse.bento.ui.WorkoutViewModel
import com.fitpulse.bento.ui.screens.ActiveWorkoutScreen
import com.fitpulse.bento.ui.screens.AnalyticsScreen
import com.fitpulse.bento.ui.screens.ProfileScreen
import com.fitpulse.bento.ui.screens.RoutinesScreen
import com.fitpulse.bento.ui.screens.TodayScreen
import com.fitpulse.bento.ui.screens.OnboardingScreen
import com.fitpulse.bento.ui.screens.GreetingSplashScreen
import com.fitpulse.bento.ui.theme.Canvas
import com.fitpulse.bento.ui.theme.FitPulseTheme
import com.fitpulse.bento.workers.ReminderScheduler
import kotlinx.coroutines.launch

private enum class AppTab(val label: String) {
    Today("Today"), Workout("Workout"), Routines("Routines"), Progress("Progress"), Profile("Profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(11, 13, 16)
        window.navigationBarColor = android.graphics.Color.rgb(11, 13, 16)
        setContent {
            FitPulseTheme {
                val context = LocalContext.current
                val viewModel: WorkoutViewModel = viewModel()
                val state by viewModel.state.collectAsStateWithLifecycle()
                var tab by remember { mutableStateOf(AppTab.Today) }
                var profileEditing by rememberSaveable { mutableStateOf(false) }
                var greetingVisible by rememberSaveable { mutableStateOf(false) }
                var greetingShown by rememberSaveable { mutableStateOf(false) }
                val snackbarHost = remember { SnackbarHostState() }
                val coroutineScope = rememberCoroutineScope()
                val healthLauncher = rememberLauncherForActivityResult(
                    PermissionController.createRequestPermissionResultContract()
                ) { granted ->
                    val manager = (application as FitPulseApplication).repository.healthConnect
                    val connected = manager.permissions.all { it in granted }
                    viewModel.setHealthConnected(connected)
                    if (connected) viewModel.syncHealthData()
                }
                val notificationLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { allowed ->
                    if (allowed) ReminderScheduler.schedule(context)
                    else Toast.makeText(context, "Notifications are off; reminders stay disabled.", Toast.LENGTH_SHORT).show()
                }

                LaunchedEffect(Unit) { ReminderScheduler.schedule(context) }
                LaunchedEffect(state.profileLoaded, state.profile.onboardingComplete) {
                    if (state.profileLoaded && state.profile.onboardingComplete && !greetingShown) {
                        greetingShown = true
                        greetingVisible = true
                    }
                }
                LaunchedEffect(state.errorMessage) {
                    state.errorMessage?.let { snackbarHost.showSnackbar(it); viewModel.clearError() }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Canvas,
                    snackbarHost = { SnackbarHost(snackbarHost) },
                    bottomBar = {
                        if (state.profileLoaded && state.profile.onboardingComplete && !greetingVisible && !profileEditing) {
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                AppTab.entries.forEach { destination ->
                                    val icon = when (destination) {
                                        AppTab.Today -> Icons.Outlined.Home
                                        AppTab.Workout -> Icons.Filled.FitnessCenter
                                        AppTab.Routines -> Icons.Outlined.ViewList
                                        AppTab.Progress -> Icons.Outlined.Analytics
                                        AppTab.Profile -> Icons.Outlined.Person
                                    }
                                    NavigationBarItem(
                                        selected = tab == destination,
                                        onClick = { tab = destination },
                                        icon = { androidx.compose.material3.Icon(icon, contentDescription = destination.label) },
                                        label = { androidx.compose.material3.Text(destination.label) }
                                    )
                                }
                            }
                        }
                    }
                ) { padding ->
                    when {
                        !state.profileLoaded -> Box(
                            Modifier.fillMaxSize().padding(padding),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                        !state.profile.onboardingComplete -> Column(
                            Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp)
                        ) {
                            OnboardingScreen(
                                initialProfile = state.profile,
                                onSave = { profile -> viewModel.saveProfile(profile) }
                            )
                        }
                        greetingVisible -> GreetingSplashScreen(
                            name = state.profile.name,
                            onDismiss = { greetingVisible = false }
                        )
                        profileEditing -> Column(
                            Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp)
                        ) {
                            OnboardingScreen(
                                initialProfile = state.profile,
                                isEditing = true,
                                onSave = { profile -> viewModel.saveProfile(profile) { profileEditing = false } },
                                onCancel = { profileEditing = false }
                            )
                        }
                        else -> Column(
                            Modifier
                                .fillMaxSize()
                                .padding(padding)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 18.dp)
                        ) {
                            when (tab) {
                                AppTab.Today -> TodayScreen(
                                    state = state,
                                    onSelectDay = viewModel::selectDay,
                                    onAddWater = viewModel::addWater,
                                    onStartWorkout = { viewModel.startWorkout(); tab = AppTab.Workout },
                                    onConnectHealth = {
                                        val manager = (application as FitPulseApplication).repository.healthConnect
                                        when (manager.availability()) {
                                            HealthConnectClient.SDK_AVAILABLE -> healthLauncher.launch(manager.permissions)
                                            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                                                Toast.makeText(context, "Install or update Health Connect to sync activity.", Toast.LENGTH_LONG).show()
                                            else -> Toast.makeText(context, "Health Connect is not available on this device.", Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    onOpenRoutines = { tab = AppTab.Routines }
                                )
                                AppTab.Workout -> ActiveWorkoutScreen(
                                    state = state,
                                    availableExercises = viewModel.availableExercises(),
                                    onStart = viewModel::startWorkout,
                                    onSet = viewModel::addSet,
                                    onSwap = viewModel::swapExercise,
                                    onNotes = viewModel::updateNotes,
                                    onAddRest = viewModel::addRestTime,
                                    onSkipRest = { viewModel.startRestTimer(0) },
                                    onFinish = viewModel::finishWorkout,
                                    onUnitChange = viewModel::setUnitPounds
                                )
                                AppTab.Routines -> RoutinesScreen(
                                    selectedDay = state.selectedDay,
                                    exercises = viewModel.availableExercises(),
                                    onSelectDay = viewModel::selectDay,
                                    onStart = { viewModel.startWorkout(); tab = AppTab.Workout }
                                )
                                AppTab.Progress -> AnalyticsScreen(state)
                                AppTab.Profile -> ProfileScreen(
                                    state = state,
                                    onEditProfile = { profileEditing = true },
                                    onExport = { format ->
                                        coroutineScope.launch {
                                            try {
                                                ExportManager.share(context, (application as FitPulseApplication).database.dao(), format)
                                            } catch (error: Exception) {
                                                snackbarHost.showSnackbar(error.localizedMessage ?: "Export failed")
                                            }
                                        }
                                    },
                                    onReminders = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            ReminderScheduler.schedule(context)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
