package com.healthapp.liftiq.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.healthapp.liftiq.data.health.AndroidHealthConnectDataSource
import com.healthapp.liftiq.data.timer.RestTimerState
import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.ui.components.ImportBackupModeDialog
import com.healthapp.liftiq.ui.components.StatusPill
import com.healthapp.liftiq.ui.components.formatDurationMmSs
import com.healthapp.liftiq.ui.components.formatWeightWithUnit
import com.healthapp.liftiq.ui.screens.HealthAiScreen
import com.healthapp.liftiq.ui.screens.HistoryScreen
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
        subtitle = "Routines & Training",
        icon = Icons.Rounded.FitnessCenter
    ),
    HISTORY(
        route = "history",
        label = "History",
        subtitle = "Completed Workouts",
        icon = Icons.Rounded.History
    ),
    PROGRESS(
        route = "progress",
        label = "Progress",
        subtitle = "Volume & Muscle Breakdown",
        icon = Icons.AutoMirrored.Rounded.ShowChart
    ),
    HEALTH_AI(
        route = "health_ai",
        label = "Health & AI",
        subtitle = "Recovery, Units, Goal & AI",
        icon = Icons.Rounded.AutoAwesome
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiftIqApp(
    viewModel: LiftIqViewModel,
    onOpenPrivacyPolicy: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LiftIqTheme(palette = uiState.selectedPalette) {
        val snackbarHostState = remember { SnackbarHostState() }
        val saveableStateHolder = rememberSaveableStateHolder()
        var currentDestination by rememberSaveable { mutableStateOf(LiftIqDestination.WORKOUT) }
        val isFullScreenActiveWorkout =
            currentDestination == LiftIqDestination.WORKOUT &&
                uiState.activeSession != null &&
                !uiState.isActiveWorkoutMinimized

        BackHandler(enabled = currentDestination != LiftIqDestination.WORKOUT) {
            currentDestination = LiftIqDestination.WORKOUT
        }
        BackHandler(enabled = isFullScreenActiveWorkout) {
            viewModel.setActiveWorkoutMinimized(true)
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
            viewModel.checkCoachStatus(skipIfDownloading = true)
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
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (!isFullScreenActiveWorkout) {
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
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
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
                    val activeSession = uiState.activeSession
                    var lastSessionTitle by remember { mutableStateOf("") }
                    var lastSetCount by remember { mutableIntStateOf(0) }
                    var lastTotalVolumeKg by remember { mutableDoubleStateOf(0.0) }
                    if (activeSession != null) {
                        lastSessionTitle = activeSession.title
                        lastSetCount = uiState.sessionSets.size
                        lastTotalVolumeKg = uiState.sessionSets.sumOf { it.weightKg * it.reps }
                    }

                    AnimatedVisibility(
                        visible = activeSession != null && !isFullScreenActiveWorkout,
                        enter = slideInVertically(
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                        ) { it } + fadeIn(animationSpec = tween(durationMillis = 180)),
                        exit = slideOutVertically(
                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                        ) { it } + fadeOut(animationSpec = tween(durationMillis = 140))
                    ) {
                        MinimizedActiveWorkoutBar(
                            sessionTitle = activeSession?.title ?: lastSessionTitle,
                            setCount = if (activeSession != null) uiState.sessionSets.size else lastSetCount,
                            totalVolumeKg = if (activeSession != null) {
                                uiState.sessionSets.sumOf { it.weightKg * it.reps }
                            } else {
                                lastTotalVolumeKg
                            },
                            weightUnit = uiState.weightUnit,
                            onResume = {
                                currentDestination = LiftIqDestination.WORKOUT
                                viewModel.setActiveWorkoutMinimized(false)
                            }
                        )
                    }

                    if (!isFullScreenActiveWorkout) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.background,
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
                                onStartEmptySession = { viewModel.startSession() },
                                onStartRoutine = viewModel::startRoutine,
                                onStartWorkoutWithExercise = { ex ->
                                    viewModel.startWorkoutWithExercises(
                                        title = ex.name,
                                        exerciseIds = listOf(ex.id)
                                    )
                                },
                                onSaveRoutine = viewModel::saveRoutine,
                                onDeleteRoutine = viewModel::deleteRoutine,
                                onFinishSession = viewModel::finishSession,
                                onDiscardSession = viewModel::discardActiveSession,
                                onMinimizeActiveWorkout = { viewModel.setActiveWorkoutMinimized(true) },
                                onAddExerciseToWorkout = viewModel::addExerciseToActiveWorkout,
                                onRemoveExerciseFromWorkout = viewModel::removeExerciseFromActiveWorkout,
                                onSetExerciseRestSeconds = viewModel::setExerciseRestSeconds,
                                onLogSetForExercise = viewModel::logSetForExercise,
                                onUpdateLoggedSet = viewModel::updateLoggedSet,
                                onDeleteSet = viewModel::deleteSet,
                                onAskCoachForExercise = viewModel::generateCoachingNoteForExercise,
                                onAddRestSeconds = viewModel::addRestSeconds,
                                onToggleRestPause = viewModel::toggleRestPause,
                                onStopRestTimer = viewModel::stopRestTimer,
                                onStartRestTimer = viewModel::startRestTimer,
                                onCreateCustomExercise = { draft, onCreated ->
                                    viewModel.addCustomExercise(
                                        name = draft.name,
                                        muscleGroup = draft.muscleGroup,
                                        equipment = draft.equipment,
                                        movementPattern = draft.movementPattern,
                                        primaryTargets = draft.primaryTargets,
                                        emphasis = draft.emphasis,
                                        instructions = draft.instructions,
                                        parentExerciseId = draft.parentExerciseId,
                                        variationLabel = draft.variationLabel,
                                        onCreated = onCreated
                                    )
                                },
                                onSelectTrainingGoal = viewModel::setTrainingGoal,
                                onOpenHealthTab = {
                                    currentDestination = LiftIqDestination.HEALTH_AI
                                }
                            )
                        }

                        LiftIqDestination.HISTORY -> {
                            HistoryScreen(
                                uiState = uiState,
                                onRepeatWorkout = { title, ids ->
                                    viewModel.startWorkoutWithExercises(
                                        title = title,
                                        exerciseIds = ids
                                    )
                                    currentDestination = LiftIqDestination.WORKOUT
                                },
                                onDeleteSession = viewModel::deleteCompletedSession
                            )
                        }

                        LiftIqDestination.PROGRESS -> {
                            ProgressScreen(
                                uiState = uiState,
                                onStartWorkoutWithExercise = { ex ->
                                    viewModel.startWorkoutWithExercises(
                                        title = ex.name,
                                        exerciseIds = listOf(ex.id)
                                    )
                                    currentDestination = LiftIqDestination.WORKOUT
                                }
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
                                onSelectPalette = viewModel::setPalette,
                                onSelectWeightUnit = viewModel::setWeightUnit,
                                onSelectTrainingGoal = viewModel::setTrainingGoal,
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
private fun MinimizedActiveWorkoutBar(
    sessionTitle: String,
    setCount: Int,
    totalVolumeKg: Double,
    weightUnit: WeightUnit,
    onResume: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "ActiveWorkoutDotPulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ActiveWorkoutDotAlpha"
    )

    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Surface(
            onClick = onResume,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .alpha(dotAlpha)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = sessionTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$setCount sets · ${formatWeightWithUnit(totalVolumeKg, weightUnit)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    onClick = onResume,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Resume",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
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
    val readinessColors = MaterialTheme.readinessColors
    val isUrgent = timer.isRunning && !timer.isPaused && timer.remainingSeconds in 1..5
    val containerColor by animateColorAsState(
        targetValue = when {
            timer.isRunning && (timer.isPaused || isUrgent) -> readinessColors.moderateContainer
            else -> MaterialTheme.colorScheme.primaryContainer
        },
        animationSpec = tween(durationMillis = 250),
        label = "TopBarRestPillContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            timer.isRunning && (timer.isPaused || isUrgent) -> readinessColors.onModerateContainer
            else -> MaterialTheme.colorScheme.onPrimaryContainer
        },
        animationSpec = tween(durationMillis = 250),
        label = "TopBarRestPillContent"
    )
    if (timer.isRunning) {
        StatusPill(
            label = formatDurationMmSs(timer.remainingSeconds),
            containerColor = containerColor,
            contentColor = contentColor,
            icon = Icons.Rounded.Timer,
            modifier = Modifier.padding(end = 12.dp)
        )
    }
}
