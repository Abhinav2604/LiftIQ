package com.healthapp.liftiq.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.healthapp.liftiq.data.health.AndroidHealthConnectDataSource
import com.healthapp.liftiq.data.timer.RestTimerState
import com.healthapp.liftiq.ui.components.ImportBackupModeDialog
import com.healthapp.liftiq.ui.components.StatusPill
import com.healthapp.liftiq.ui.components.formatDurationMmSs
import com.healthapp.liftiq.ui.screens.ExercisesScreen
import com.healthapp.liftiq.ui.screens.HealthAiScreen
import com.healthapp.liftiq.ui.screens.ProgressScreen
import com.healthapp.liftiq.ui.screens.WorkoutScreen
import com.healthapp.liftiq.ui.theme.LiftIqTheme
import com.healthapp.liftiq.ui.theme.readinessColors
import com.healthapp.liftiq.ui.viewmodel.LiftIqViewModel
import kotlinx.coroutines.flow.StateFlow

enum class LiftIqDestination(
    val route: String,
    val label: String,
    val subtitle: String,
    val icon: ImageVector
) {
    WORKOUT(
        route = "workout",
        label = "Workout",
        subtitle = "Adaptive Progression",
        icon = Icons.Rounded.FitnessCenter
    ),
    EXERCISES(
        route = "exercises",
        label = "Exercises",
        subtitle = "Movement Library",
        icon = Icons.AutoMirrored.Rounded.List
    ),
    PROGRESS(
        route = "progress",
        label = "Progress",
        subtitle = "e1RM & Weekly Volume",
        icon = Icons.AutoMirrored.Rounded.ShowChart
    ),
    HEALTH_AI(
        route = "health_ai",
        label = "Health & AI",
        subtitle = "Recovery, Gemini Nano & Live Updates",
        icon = Icons.Rounded.AutoAwesome
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiftIqApp(
    viewModel: LiftIqViewModel,
    onOpenPrivacyPolicy: () -> Unit = {}
) {
    LiftIqTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }
        val saveableStateHolder = rememberSaveableStateHolder()
        var currentDestination by rememberSaveable { mutableStateOf(LiftIqDestination.WORKOUT) }

        BackHandler(enabled = currentDestination != LiftIqDestination.WORKOUT) {
            currentDestination = LiftIqDestination.WORKOUT
        }

        val healthPermissionLauncher = rememberLauncherForActivityResult(
            contract = AndroidHealthConnectDataSource.createPermissionContract()
        ) { granted ->
            viewModel.onHealthPermissionsResult(granted)
        }

        val notificationPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) {
            viewModel.refreshNotificationStatus()
        }

        val exportBackupLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            if (uri != null) {
                viewModel.exportData(uri.toString())
            }
        }

        val importBackupLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                viewModel.previewImport(uri.toString())
            }
        }

        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            viewModel.refreshNotificationStatus()
            viewModel.syncHealthConnect(force = false)
            viewModel.refreshWeeklyVolumeWindow()
        }

        LaunchedEffect(uiState.snackbarMessage) {
            val message = uiState.snackbarMessage
            if (message != null) {
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short
                )
                viewModel.clearSnackbar()
            }
        }

        Scaffold(
            containerColor = Color.Black,
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "LiftIQ",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                MaterialTheme.readinessColors.accentFor(
                                                    uiState.recommendation.readinessState
                                                )
                                            )
                                    )
                                }
                                Text(
                                    text = currentDestination.subtitle.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        actions = {
                            TopBarRestTimerPill(
                                restTimerState = viewModel.restTimerState,
                                visible = currentDestination != LiftIqDestination.WORKOUT
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Black,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        actionColor = MaterialTheme.colorScheme.primary
                    )
                }
            },
            bottomBar = {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(
                        containerColor = Color.Black,
                        tonalElevation = 0.dp
                    ) {
                        LiftIqDestination.entries.forEach { destination ->
                            NavigationBarItem(
                                selected = currentDestination == destination,
                                onClick = { currentDestination = destination },
                                icon = {
                                    Icon(
                                        imageVector = destination.icon,
                                        contentDescription = destination.label
                                    )
                                },
                                label = { Text(destination.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Crossfade(
                targetState = currentDestination,
                modifier = Modifier.padding(innerPadding),
                label = "LiftIqTabTransition"
            ) { destination ->
                saveableStateHolder.SaveableStateProvider(destination.route) {
                    when (destination) {
                        LiftIqDestination.WORKOUT -> {
                            WorkoutScreen(
                                uiState = uiState,
                                restTimerState = viewModel.restTimerState,
                                onSelectExercise = viewModel::selectExercise,
                                onCreateCustomExercise = { draft, onCreated ->
                                    viewModel.addCustomExercise(
                                        name = draft.name,
                                        muscleGroup = draft.muscleGroup,
                                        equipment = draft.equipment,
                                        movementPattern = draft.movementPattern,
                                        primaryTargets = draft.primaryTargets,
                                        instructions = draft.instructions,
                                        onCreated = onCreated
                                    )
                                },
                                onStartSession = { viewModel.startSession() },
                                onStartRoutine = viewModel::startRoutine,
                                onSaveRoutine = viewModel::saveRoutine,
                                onDeleteRoutine = viewModel::deleteRoutine,
                                onFinishSession = viewModel::finishSession,
                                onDiscardSession = viewModel::discardActiveSession,
                                onLogSet = viewModel::logSet,
                                onDeleteSet = viewModel::deleteSet,
                                onAskCoach = viewModel::generateCoachingNote,
                                onSelectDefaultRest = viewModel::setDefaultRestSeconds,
                                onStartRestTimer = viewModel::startRestTimer,
                                onAddRestSeconds = viewModel::addRestSeconds,
                                onToggleRestPause = viewModel::toggleRestPause,
                                onStopRestTimer = viewModel::stopRestTimer
                            )
                        }

                        LiftIqDestination.EXERCISES -> {
                            ExercisesScreen(
                                uiState = uiState,
                                onSelectExerciseAndTrain = { exerciseId ->
                                    viewModel.selectExercise(exerciseId)
                                    currentDestination = LiftIqDestination.WORKOUT
                                },
                                onAddCustomExercise = { draft ->
                                    viewModel.addCustomExercise(
                                        name = draft.name,
                                        muscleGroup = draft.muscleGroup,
                                        equipment = draft.equipment,
                                        movementPattern = draft.movementPattern,
                                        primaryTargets = draft.primaryTargets,
                                        instructions = draft.instructions
                                    )
                                }
                            )
                        }

                        LiftIqDestination.PROGRESS -> {
                            ProgressScreen(
                                uiState = uiState,
                                onSelectExercise = viewModel::selectExercise
                            )
                        }

                        LiftIqDestination.HEALTH_AI -> {
                            HealthAiScreen(
                                uiState = uiState,
                                onRequestHealthPermissions = {
                                    healthPermissionLauncher.launch(viewModel.requiredHealthPermissions)
                                },
                                onSyncHealthConnect = { viewModel.syncHealthConnect(force = true) },
                                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                                onApplyManualRecovery = viewModel::applyManualRecovery,
                                onClearManualRecovery = viewModel::clearManualRecovery,
                                onCheckCoachStatus = viewModel::checkCoachStatus,
                                onDownloadCoachModel = viewModel::downloadCoachModel,
                                onGenerateCoachingNote = viewModel::generateCoachingNote,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.refreshNotificationStatus()
                                    }
                                },
                                onTestLiveTimer = {
                                    viewModel.startRestTimer(30)
                                },
                                onExportData = {
                                    exportBackupLauncher.launch(viewModel.suggestedBackupFileName())
                                },
                                onImportData = {
                                    importBackupLauncher.launch(
                                        arrayOf("application/json", "text/plain", "application/octet-stream")
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        uiState.pendingImport?.let { pending ->
            ImportBackupModeDialog(
                preview = pending.preview,
                onSelectMode = { mode ->
                    viewModel.importData(pending.uriString, mode)
                },
                onDismiss = viewModel::cancelImport
            )
        }
    }
}

@Composable
private fun TopBarRestTimerPill(
    restTimerState: StateFlow<RestTimerState>,
    visible: Boolean
) {
    if (!visible) return
    val timer by restTimerState.collectAsStateWithLifecycle()
    if (timer.isRunning) {
        StatusPill(
            label = formatDurationMmSs(timer.remainingSeconds),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            icon = Icons.Rounded.Timer,
            modifier = Modifier.padding(end = 12.dp)
        )
    }
}
