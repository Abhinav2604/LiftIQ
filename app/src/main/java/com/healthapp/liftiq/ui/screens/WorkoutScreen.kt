package com.healthapp.liftiq.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.healthapp.liftiq.data.ai.CoachModelStatus
import com.healthapp.liftiq.data.ai.CoachResult
import com.healthapp.liftiq.data.timer.RestTimerState
import com.healthapp.liftiq.domain.catalog.StarterExercises
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.ExerciseRecommendation
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.ReadinessState
import com.healthapp.liftiq.domain.model.Routine
import com.healthapp.liftiq.domain.model.RoutineExercise
import com.healthapp.liftiq.domain.model.WorkoutSession
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.ui.components.AddCustomExerciseDialog
import com.healthapp.liftiq.ui.components.CustomExerciseDraft
import com.healthapp.liftiq.ui.components.ExerciseHowTo
import com.healthapp.liftiq.ui.components.ExerciseSelectorDropdown
import com.healthapp.liftiq.ui.components.LiftCard
import com.healthapp.liftiq.ui.components.MovementTag
import com.healthapp.liftiq.ui.components.ReadinessBadge
import com.healthapp.liftiq.ui.components.RestTimerStrip
import com.healthapp.liftiq.ui.components.SectionLabel
import com.healthapp.liftiq.ui.components.StatusPill
import com.healthapp.liftiq.ui.components.VarietyNudgeCard
import com.healthapp.liftiq.ui.components.formatElapsedTime
import com.healthapp.liftiq.ui.components.formatOneDecimal
import com.healthapp.liftiq.ui.components.formatRelativeTime
import com.healthapp.liftiq.ui.components.formatWeightKg
import com.healthapp.liftiq.ui.theme.LiftIqTheme
import com.healthapp.liftiq.ui.theme.readinessColors
import com.healthapp.liftiq.ui.viewmodel.CoachUiState
import com.healthapp.liftiq.ui.viewmodel.LiftIqUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private val RpeSteps = listOf(6.0, 6.5, 7.0, 7.5, 8.0, 8.5, 9.0, 9.5, 10.0)

@Composable
fun WorkoutScreen(
    uiState: LiftIqUiState,
    restTimerState: StateFlow<RestTimerState>,
    onSelectExercise: (String) -> Unit,
    onCreateCustomExercise: (CustomExerciseDraft, onCreated: (Exercise) -> Unit) -> Unit,
    onStartSession: () -> Unit,
    onStartRoutine: (String) -> Unit,
    onSaveRoutine: (String?, String, List<RoutineExercise>) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onFinishSession: () -> Unit,
    onLogSet: (weightKg: Double, reps: Int, rpe: Double) -> Unit,
    onDeleteSet: (String) -> Unit,
    onAskCoach: () -> Unit,
    onSelectDefaultRest: (Int) -> Unit,
    onStartRestTimer: (Int) -> Unit,
    onAddRestSeconds: (Int) -> Unit,
    onToggleRestPause: () -> Unit,
    onStopRestTimer: () -> Unit,
    onDiscardSession: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val exerciseLookup = remember(uiState.exercises) {
        uiState.exercises.associateBy { it.id }
    }
    var editorTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateExerciseDialog by rememberSaveable { mutableStateOf(false) }
    var dismissedOverlapKeys by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var pendingDeleteRoutine by remember { mutableStateOf<Routine?>(null) }
    var pendingDeleteSet by remember { mutableStateOf<WorkoutSet?>(null) }
    var showDiscardSessionDialog by remember { mutableStateOf(false) }

    val displayedSets = remember(uiState.activeSession?.id, uiState.sessionSets, uiState.recentSets) {
        if (uiState.activeSession != null && uiState.sessionSets.isNotEmpty()) {
            uiState.sessionSets.sortedByDescending { it.performedAtEpochMs }
        } else if (uiState.activeSession != null) {
            emptyList()
        } else {
            uiState.recentSets.sortedByDescending { it.performedAtEpochMs }.take(12)
        }
    }

    val listTitle = if (uiState.activeSession != null) {
        "Session sets (${uiState.sessionSets.size})"
    } else {
        "Recent sets"
    }

    val activeOverlap = uiState.selectedExerciseOverlap
    val overlapDismissKey = if (activeOverlap != null && uiState.selectedExercise != null) {
        "${uiState.selectedExercise.id}:${activeOverlap.pattern.name}"
    } else {
        null
    }
    val showOverlapNudge = activeOverlap != null &&
        overlapDismissKey != null &&
        overlapDismissKey !in dismissedOverlapKeys

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (uiState.activeSession == null) {
            item(key = "idle_hero") {
                IdleHeroCard(onStartSession = onStartSession)
            }

            item(key = "routines_section") {
                RoutinesSection(
                    routines = uiState.routines,
                    exerciseLookup = exerciseLookup,
                    onStartRoutine = onStartRoutine,
                    onNewRoutine = { editorTarget = "new" },
                    onEditRoutine = { routineId -> editorTarget = routineId },
                    onDeleteRoutine = { routineId ->
                        pendingDeleteRoutine = uiState.routines.firstOrNull { it.id == routineId }
                    }
                )
            }
        } else {
            item(key = "active_session_hero") {
                ActiveSessionHeroCard(
                    activeSession = uiState.activeSession,
                    activeRoutine = uiState.activeRoutine,
                    sessionSets = uiState.sessionSets,
                    onFinishSession = onFinishSession,
                    onDiscardSession = { showDiscardSessionDialog = true }
                )
            }

            uiState.activeRoutine?.let { routine ->
                item(key = "active_routine_plan") {
                    ActiveRoutinePlanCard(
                        routine = routine,
                        exerciseLookup = exerciseLookup,
                        sessionSets = uiState.sessionSets,
                        selectedExerciseId = uiState.selectedExerciseId,
                        onSelectExercise = onSelectExercise
                    )
                }
            }
        }

        item(key = "exercise_selector") {
            ExerciseSelectorDropdown(
                exercises = uiState.exercises,
                selectedExercise = uiState.selectedExercise,
                onSelectExercise = onSelectExercise,
                similarInSession = uiState.similarInSession,
                onCreateCustomExercise = { showCreateExerciseDialog = true }
            )
        }

        val selectedExercise = uiState.selectedExercise
        val selectedInstructions = selectedExercise?.instructions.orEmpty()
        if (selectedExercise != null && selectedInstructions.isNotEmpty()) {
            item(key = "exercise_how_to") {
                var howToExpanded by rememberSaveable(selectedExercise.id) { mutableStateOf(false) }
                LiftCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                    ExerciseHowTo(
                        steps = selectedInstructions,
                        expanded = howToExpanded,
                        onToggle = { howToExpanded = !howToExpanded }
                    )
                }
            }
        }

        if (showOverlapNudge) {
            item(key = "variety_nudge") {
                VarietyNudgeCard(
                    overlap = activeOverlap,
                    actionLabel = { suggestion -> "Switch to ${suggestion.name}" },
                    onPickSuggestion = { suggestion -> onSelectExercise(suggestion.id) },
                    onDismiss = {
                        dismissedOverlapKeys = dismissedOverlapKeys + overlapDismissKey
                    }
                )
            }
        }

        item(key = "recommendation_card") {
            RecommendationCard(
                recommendation = uiState.recommendation,
                coachUiState = uiState.coachUiState,
                onAskCoach = onAskCoach
            )
        }

        item(key = "quick_log_card") {
            QuickLogSetCard(
                selectedExercise = uiState.selectedExercise,
                recommendation = uiState.recommendation,
                onLogSet = onLogSet
            )
        }

        item(key = "rest_timer_strip") {
            WorkoutRestTimerSection(
                restTimerState = restTimerState,
                defaultRestSeconds = uiState.defaultRestSeconds,
                canPostPromotedNotifications = uiState.canPostPromotedNotifications,
                hasNotificationPermission = uiState.hasNotificationPermission,
                onSelectPreset = onSelectDefaultRest,
                onStartPreset = onStartRestTimer,
                onAddSeconds = onAddRestSeconds,
                onTogglePause = onToggleRestPause,
                onStop = onStopRestTimer
            )
        }

        item(key = "sets_header") {
            SectionLabel(
                text = listTitle,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (displayedSets.isEmpty()) {
            item(key = "empty_sets") {
                LiftCard {
                    Text(
                        text = if (uiState.activeSession != null) {
                            "Log your first working set above to start tracking this session."
                        } else {
                            "No sets logged yet. Tap Quick start or log a set directly."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(items = displayedSets, key = { it.id }) { workoutSet ->
                val exerciseName = exerciseLookup[workoutSet.exerciseId]?.name ?: "Exercise"
                LoggedSetRow(
                    exerciseName = exerciseName,
                    workoutSet = workoutSet,
                    onDelete = { pendingDeleteSet = workoutSet }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (editorTarget != null) {
        val editingRoutine = if (editorTarget == "new") {
            null
        } else {
            uiState.routines.firstOrNull { it.id == editorTarget }
        }
        RoutineBuilderDialog(
            initial = editingRoutine,
            exercises = uiState.exercises,
            onDismiss = { editorTarget = null },
            onSave = { name, items ->
                onSaveRoutine(editingRoutine?.id, name, items)
                editorTarget = null
            },
            onDelete = editingRoutine?.let { routine ->
                {
                    onDeleteRoutine(routine.id)
                    editorTarget = null
                }
            },
            onCreateCustomExercise = onCreateCustomExercise
        )
    }

    if (showCreateExerciseDialog) {
        AddCustomExerciseDialog(
            initialMuscleGroup = uiState.selectedExercise?.muscleGroup ?: MuscleGroup.CHEST,
            onDismiss = { showCreateExerciseDialog = false },
            onConfirm = { customDraft ->
                onCreateCustomExercise(customDraft) {}
                showCreateExerciseDialog = false
            }
        )
    }

    pendingDeleteRoutine?.let { routine ->
        AlertDialog(
            onDismissRequest = { pendingDeleteRoutine = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text("Delete routine?") },
            text = {
                Text(
                    text = "Remove \"${routine.name}\" from your routines? Logged workouts won't be affected.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRoutine(routine.id)
                        pendingDeleteRoutine = null
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.readinessColors.fatigued
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRoutine = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    pendingDeleteSet?.let { workoutSet ->
        val setExerciseName = exerciseLookup[workoutSet.exerciseId]?.name ?: "Exercise"
        AlertDialog(
            onDismissRequest = { pendingDeleteSet = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text("Delete set?") },
            text = {
                Text(
                    text = "Delete $setExerciseName (${formatWeightKg(workoutSet.weightKg)} kg × ${workoutSet.reps} reps)?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSet(workoutSet.id)
                        pendingDeleteSet = null
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.readinessColors.fatigued
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSet = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDiscardSessionDialog && uiState.activeSession != null) {
        val setCount = uiState.sessionSets.size
        AlertDialog(
            onDismissRequest = { showDiscardSessionDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text("Discard workout?") },
            text = {
                Text(
                    text = if (setCount > 0) {
                        "This will discard \"${uiState.activeSession.title}\" and delete $setCount logged ${if (setCount == 1) "set" else "sets"} without saving."
                    } else {
                        "This will discard \"${uiState.activeSession.title}\" without saving."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardSessionDialog = false
                        onDiscardSession()
                    }
                ) {
                    Text(
                        text = "Discard",
                        color = MaterialTheme.readinessColors.fatigued
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardSessionDialog = false }) {
                    Text("Keep training")
                }
            }
        )
    }
}

@Composable
private fun WorkoutRestTimerSection(
    restTimerState: StateFlow<RestTimerState>,
    defaultRestSeconds: Int,
    canPostPromotedNotifications: Boolean,
    hasNotificationPermission: Boolean,
    onSelectPreset: (Int) -> Unit,
    onStartPreset: (Int) -> Unit,
    onAddSeconds: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onStop: () -> Unit
) {
    val restTimer by restTimerState.collectAsStateWithLifecycle()
    RestTimerStrip(
        timerState = restTimer,
        defaultRestSeconds = defaultRestSeconds,
        canPostPromotedNotifications = canPostPromotedNotifications,
        hasNotificationPermission = hasNotificationPermission,
        onSelectPreset = onSelectPreset,
        onStartPreset = onStartPreset,
        onAddSeconds = onAddSeconds,
        onTogglePause = onTogglePause,
        onStop = onStop
    )
}

@Composable
private fun ElapsedTimerText(
    sessionId: String,
    startedAtEpochMs: Long,
    modifier: Modifier = Modifier
) {
    var nowMs by remember(sessionId) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sessionId) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val elapsedMs = (nowMs - startedAtEpochMs).coerceAtLeast(0L)
    Text(
        text = formatElapsedTime(elapsedMs),
        style = MaterialTheme.typography.displaySmall.copy(
            fontFeatureSettings = "tnum"
        ),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
    )
}

@Composable
private fun IdleHeroCard(onStartSession: () -> Unit) {
    LiftCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(text = "Ready to train")
            Text(
                text = "Start an on-the-fly session with live progression targets and movement variety checks.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onStartSession,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Quick start",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutinesSection(
    routines: List<Routine>,
    exerciseLookup: Map<String, Exercise>,
    onStartRoutine: (String) -> Unit,
    onNewRoutine: () -> Unit,
    onEditRoutine: (String) -> Unit,
    onDeleteRoutine: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(
            text = "Routines",
            trailing = {
                TextButton(
                    onClick = onNewRoutine,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = "New",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        )

        if (routines.isEmpty()) {
            LiftCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Build your first routine",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Save balanced workouts and get instant nudges whenever two exercises duplicate a movement plane.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onNewRoutine,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create routine")
                    }
                }
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items = routines, key = { it.id }) { routine ->
                    RoutineCard(
                        routine = routine,
                        exerciseLookup = exerciseLookup,
                        onStart = { onStartRoutine(routine.id) },
                        onEdit = { onEditRoutine(routine.id) },
                        onDelete = { onDeleteRoutine(routine.id) }
                    )
                }
                item(key = "new_routine_card") {
                    Surface(
                        onClick = onNewRoutine,
                        modifier = Modifier
                            .width(160.dp)
                            .height(176.dp),
                        shape = MaterialTheme.shapes.large,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "New routine",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutineCard(
    routine: Routine,
    exerciseLookup: Map<String, Exercise>,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val totalSets = routine.exercises.sumOf { it.targetSets }
    val patterns = remember(routine.exercises, exerciseLookup) {
        routine.exercises
            .mapNotNull { exerciseLookup[it.exerciseId]?.movementPattern }
            .distinct()
            .take(3)
    }

    LiftCard(
        modifier = Modifier.width(248.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = routine.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = "${routine.exercises.size} exercises · $totalSets sets",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Routine options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Delete",
                                    color = MaterialTheme.readinessColors.fatigued
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            if (patterns.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    patterns.forEach { pattern ->
                        MovementTag(pattern = pattern)
                    }
                }
            }

            Button(
                onClick = onStart,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Start")
            }
        }
    }
}

@Composable
private fun ActiveSessionHeroCard(
    activeSession: WorkoutSession,
    activeRoutine: Routine?,
    sessionSets: List<WorkoutSet>,
    onFinishSession: () -> Unit,
    onDiscardSession: () -> Unit
) {
    val totalVolume = remember(sessionSets) {
        sessionSets.sumOf { it.weightKg * it.reps }
    }
    val completedRoutineExercises = remember(activeRoutine, sessionSets) {
        activeRoutine?.exercises?.count { item ->
            sessionSets.count { it.exerciseId == item.exerciseId } >= item.targetSets
        } ?: 0
    }

    LiftCard(highlighted = true) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionLabel(
                text = "In session · ${activeSession.title}",
                trailing = {
                    TextButton(
                        onClick = onDiscardSession,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = "Discard",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.readinessColors.fatigued
                        )
                    }
                }
            )

            ElapsedTimerText(
                sessionId = activeSession.id,
                startedAtEpochMs = activeSession.startedAtEpochMs
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "SETS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = sessionSets.size.toString(),
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "VOLUME",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = buildAnnotatedString {
                            append(formatWeightKg(totalVolume))
                            withStyle(
                                SpanStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) {
                                append(" kg")
                            }
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (activeRoutine != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "EXERCISES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$completedRoutineExercises/${activeRoutine.exercises.size}",
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Button(
                onClick = onFinishSession,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Finish & Save",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun ActiveRoutinePlanCard(
    routine: Routine,
    exerciseLookup: Map<String, Exercise>,
    sessionSets: List<WorkoutSet>,
    selectedExerciseId: String?,
    onSelectExercise: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(text = "Plan")
        routine.exercises.forEach { item ->
            val exercise = exerciseLookup[item.exerciseId] ?: return@forEach
            val doneSets = sessionSets.count { it.exerciseId == item.exerciseId }
            val isComplete = doneSets >= item.targetSets
            val isSelected = item.exerciseId == selectedExerciseId

            LiftCard(
                onClick = { onSelectExercise(item.exerciseId) },
                highlighted = isSelected,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        MovementTag(pattern = exercise.movementPattern)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$doneSets/${item.targetSets} sets",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (isComplete) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        if (isComplete) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Completed",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendationCard(
    recommendation: ExerciseRecommendation,
    coachUiState: CoachUiState,
    onAskCoach: () -> Unit
) {
    val readinessColors = MaterialTheme.readinessColors

    LiftCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(
                text = "Next target",
                trailing = { ReadinessBadge(state = recommendation.readinessState) }
            )

            if (recommendation.suggestedWeightKg > 0.0) {
                Text(
                    text = buildAnnotatedString {
                        append(formatWeightKg(recommendation.suggestedWeightKg))
                        withStyle(
                            SpanStyle(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            append(" kg × ")
                        }
                        append(recommendation.suggestedReps.toString())
                        withStyle(
                            SpanStyle(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            append(" reps")
                        }
                    },
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Text(
                    text = "Log baseline set",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (recommendation.isJunkVolumeWarning) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = readinessColors.fatiguedContainer,
                    border = BorderStroke(1.dp, readinessColors.fatigued.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = readinessColors.fatigued,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Junk-volume alert: High weekly volume with flat/declining e1RM. Trim extra sets today.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = readinessColors.onFatiguedContainer
                        )
                    }
                }
            }

            Text(
                text = recommendation.rationale,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            OutlinedButton(
                onClick = onAskCoach,
                enabled = !coachUiState.isGenerating,
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (coachUiState.isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generating Coaching Note…")
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ask On-Device Coach (Gemini Nano)")
                }
            }

            coachUiState.latestResult?.let { result ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(
                            label = if (result.generatedOnDevice) {
                                "On-device Gemini Nano"
                            } else {
                                "Smart fallback"
                            },
                            containerColor = if (result.generatedOnDevice) {
                                readinessColors.optimalContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = if (result.generatedOnDevice) {
                                readinessColors.onOptimalContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            icon = Icons.Rounded.AutoAwesome
                        )
                        Text(
                            text = result.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        result.statusMessage?.let { statusMsg ->
                            Text(
                                text = statusMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickLogSetCard(
    selectedExercise: Exercise?,
    recommendation: ExerciseRecommendation,
    onLogSet: (weightKg: Double, reps: Int, rpe: Double) -> Unit
) {
    val recommendedWeightText = if (recommendation.suggestedWeightKg > 0.0 && recommendation.suggestedWeightKg.isFinite()) {
        formatWeightKg(recommendation.suggestedWeightKg)
    } else {
        ""
    }
    val recommendationSyncKey =
        "${selectedExercise?.id}|${recommendation.suggestedWeightKg}|${recommendation.suggestedReps}"

    var weightInput by rememberSaveable(selectedExercise?.id) {
        mutableStateOf(recommendedWeightText)
    }
    var repsInput by rememberSaveable(selectedExercise?.id) {
        mutableStateOf(recommendation.suggestedReps.toString())
    }
    var selectedRpe by rememberSaveable(selectedExercise?.id) {
        mutableDoubleStateOf(8.0)
    }
    var lastSyncedKey by rememberSaveable(selectedExercise?.id) {
        mutableStateOf(recommendationSyncKey)
    }

    LaunchedEffect(recommendationSyncKey) {
        if (recommendationSyncKey != lastSyncedKey) {
            weightInput = recommendedWeightText
            repsInput = recommendation.suggestedReps.toString()
            lastSyncedKey = recommendationSyncKey
        }
    }

    val parsedWeight = weightInput.toDoubleOrNull()
    val parsedReps = repsInput.toIntOrNull()
    val isWeightValid = weightInput.isBlank() ||
        (parsedWeight != null && parsedWeight.isFinite() && parsedWeight in 0.0..2000.0)
    val isRepsValid = repsInput.isBlank() ||
        (parsedReps != null && parsedReps in 1..1000)
    val isRpeValid = selectedRpe.isFinite() && selectedRpe in 1.0..10.0
    val canSubmit = selectedExercise != null &&
        parsedWeight != null && parsedWeight.isFinite() && parsedWeight in 0.0..2000.0 &&
        parsedReps != null && parsedReps in 1..1000 &&
        isRpeValid

    LiftCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(text = "Quick log set")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = weightInput,
                    onValueChange = { weightInput = it },
                    label = { Text("Weight (kg)") },
                    isError = !isWeightValid,
                    supportingText = if (!isWeightValid) {
                        { Text("Enter 0–2000 kg") }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = repsInput,
                    onValueChange = { repsInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Reps") },
                    isError = !isRepsValid,
                    supportingText = if (!isRepsValid) {
                        { Text("Enter 1–1000") }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "RPE ${formatOneDecimal(selectedRpe)}",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RpeSteps.forEach { rpe ->
                        FilterChip(
                            selected = selectedRpe == rpe,
                            onClick = { selectedRpe = rpe },
                            shape = CircleShape,
                            label = {
                                Text(
                                    text = formatOneDecimal(rpe),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (canSubmit) {
                        onLogSet(parsedWeight, parsedReps, selectedRpe)
                    }
                },
                enabled = canSubmit,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "Log Set & Start Rest",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun LoggedSetRow(
    exerciseName: String,
    workoutSet: WorkoutSet,
    onDelete: () -> Unit
) {
    LiftCard(
        contentPadding = PaddingValues(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${formatWeightKg(workoutSet.weightKg)} kg × ${workoutSet.reps} reps @ RPE ${formatOneDecimal(workoutSet.rpe)}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "e1RM ${formatWeightKg(workoutSet.estimatedOneRepMax)} kg · ${formatRelativeTime(workoutSet.performedAtEpochMs)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.semantics {
                    contentDescription = "Delete set of $exerciseName, ${formatWeightKg(workoutSet.weightKg)} kg for ${workoutSet.reps} reps"
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private val sampleWorkoutState = LiftIqUiState(
    exercises = StarterExercises.all,
    selectedExerciseId = "bench_press",
    selectedExercise = StarterExercises.all.first(),
    activeSession = WorkoutSession("s1", "Upper Strength", System.currentTimeMillis() - 945_000L, null),
    sessionSets = listOf(
        WorkoutSet("1", "s1", "bench_press", 80.0, 8, 8.0, System.currentTimeMillis() - 120_000L)
    ),
    recommendation = ExerciseRecommendation(
        suggestedWeightKg = 82.5,
        suggestedReps = 8,
        isJunkVolumeWarning = true,
        readinessState = ReadinessState.OPTIMAL,
        rationale = "Readiness: Optimal (7.8h sleep, RHR 54.0 bpm (-1.0 vs baseline)). Progress +2.5 kg to 82.5 kg × 8 reps."
    ),
    coachUiState = CoachUiState(
        modelStatus = CoachModelStatus.AVAILABLE,
        latestResult = CoachResult(
            text = "Your sleep and resting heart rate look strong today, so a 2.5 kg bump on Bench Press is well supported.",
            generatedOnDevice = true
        )
    ),
    hasNotificationPermission = true,
    canPostPromotedNotifications = true
)

@Preview(showBackground = true)
@Composable
private fun WorkoutScreenPreview() {
    val previewTimerState = remember {
        MutableStateFlow(
            RestTimerState(
                isRunning = true,
                isPaused = false,
                exerciseName = "Bench Press",
                totalSeconds = 90,
                remainingSeconds = 54
            )
        )
    }
    LiftIqTheme {
        Surface(color = Color.Black) {
            WorkoutScreen(
                uiState = sampleWorkoutState,
                restTimerState = previewTimerState,
                onSelectExercise = {},
                onCreateCustomExercise = { _, _ -> },
                onStartSession = {},
                onStartRoutine = {},
                onSaveRoutine = { _, _, _ -> },
                onDeleteRoutine = {},
                onFinishSession = {},
                onLogSet = { _, _, _ -> },
                onDeleteSet = {},
                onAskCoach = {},
                onSelectDefaultRest = {},
                onStartRestTimer = {},
                onAddRestSeconds = {},
                onToggleRestPause = {},
                onStopRestTimer = {},
                onDiscardSession = {}
            )
        }
    }
}
