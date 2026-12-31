package com.healthapp.liftiq.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.healthapp.liftiq.data.ai.CoachResult
import com.healthapp.liftiq.data.timer.RestTimerState
import com.healthapp.liftiq.domain.catalog.StarterExercises
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.ExerciseRecommendation
import com.healthapp.liftiq.domain.model.ReadinessState
import com.healthapp.liftiq.domain.model.Routine
import com.healthapp.liftiq.domain.model.RoutineExercise
import com.healthapp.liftiq.domain.model.RoutineSetTemplate
import com.healthapp.liftiq.domain.model.TrainingGoal
import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.domain.model.WorkoutSession
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.domain.usecase.MovementVarietyAnalyzer
import com.healthapp.liftiq.domain.usecase.SetAnomalyDetector
import com.healthapp.liftiq.domain.usecase.SetTypoNudge
import com.healthapp.liftiq.ui.components.CustomExerciseDraft
import com.healthapp.liftiq.ui.components.ExerciseCarouselSheet
import com.healthapp.liftiq.ui.components.ExerciseDetailSheet
import com.healthapp.liftiq.ui.components.ExerciseDetailTab
import com.healthapp.liftiq.ui.components.ExerciseIconThumb
import com.healthapp.liftiq.ui.components.siblingVariationsFor
import com.healthapp.liftiq.ui.components.ExercisePickerMode
import com.healthapp.liftiq.ui.components.LiftCard
import com.healthapp.liftiq.ui.components.ReadinessBadge
import com.healthapp.liftiq.ui.components.RestTimerStrip
import com.healthapp.liftiq.ui.components.StatusPill
import com.healthapp.liftiq.ui.components.formatDurationMmSs
import com.healthapp.liftiq.ui.components.formatElapsedTime
import com.healthapp.liftiq.ui.components.formatFullVolume
import com.healthapp.liftiq.ui.components.formatOneDecimal
import com.healthapp.liftiq.ui.components.formatWeightValue
import com.healthapp.liftiq.ui.components.formatWeightWithUnit
import com.healthapp.liftiq.ui.theme.LiftIqTheme
import com.healthapp.liftiq.ui.theme.readinessColors
import com.healthapp.liftiq.ui.viewmodel.LiftIqUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToLong
import kotlin.math.abs

private const val MAX_INITIAL_PLANNED_SETS = 15
private val WorkoutRestCycleSeconds = listOf(60, 90, 120, 150, 180)
private val ActiveRpeCycle = listOf(7.0, 7.5, 8.0, 8.5, 9.0, 9.5)

private data class DraftSetInput(
    val weightText: String,
    val repsText: String,
    val rpe: Double,
    val unit: WeightUnit = WeightUnit.KG
)

private fun DraftSetInput.convertedTo(targetUnit: WeightUnit): DraftSetInput {
    if (unit == targetUnit) return this
    val parsed = weightText.toDoubleOrNull()
    val convertedText = if (parsed != null && parsed.isFinite() && parsed >= 0.0) {
        formatWeightValue(unit.toKg(parsed), targetUnit)
    } else {
        weightText
    }
    return copy(weightText = convertedText, unit = targetUnit)
}

private class ActiveExerciseDraftHolder(initialPlannedCount: Int) {
    var plannedCount by mutableIntStateOf(initialPlannedCount)
    val unloggedDrafts = mutableStateMapOf<Int, DraftSetInput>()

    fun convertDraftsTo(targetUnit: WeightUnit) {
        val entries = unloggedDrafts.entries.toList()
        for ((index, draft) in entries) {
            if (draft.unit != targetUnit) {
                unloggedDrafts[index] = draft.convertedTo(targetUnit)
            }
        }
    }
}

@Composable
fun WorkoutScreen(
    uiState: LiftIqUiState,
    restTimerState: StateFlow<RestTimerState>,
    onStartEmptySession: () -> Unit,
    onStartRoutine: (String) -> Unit,
    onStartWorkoutWithExercise: (Exercise) -> Unit,
    onSaveRoutine: (String?, String, List<RoutineExercise>) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onFinishSession: () -> Unit,
    onDiscardSession: () -> Unit,
    onMinimizeActiveWorkout: () -> Unit,
    onAddExerciseToWorkout: (String) -> Unit,
    onRemoveExerciseFromWorkout: (String) -> Unit,
    onSetExerciseRestSeconds: (String, Int) -> Unit,
    onLogSetForExercise: (exerciseId: String, weightKg: Double, reps: Int, rpe: Double, restSecondsOverride: Int?) -> Unit,
    onUpdateLoggedSet: (setId: String, weightKg: Double, reps: Int, rpe: Double) -> Unit,
    onDeleteSet: (String) -> Unit,
    onAskCoachForExercise: (String) -> Unit,
    onAddRestSeconds: (Int) -> Unit,
    onToggleRestPause: () -> Unit,
    onStopRestTimer: () -> Unit,
    onStartRestTimer: (Int) -> Unit,
    onCreateCustomExercise: (CustomExerciseDraft, onCreated: (Exercise) -> Unit) -> Unit,
    onOpenHealthTab: () -> Unit,
    onSelectTrainingGoal: (TrainingGoal) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val weightUnit = uiState.weightUnit
    val exerciseLookup = remember(uiState.exercises) {
        uiState.exercises.associateBy { it.id }
    }
    var editorTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var showExploreSheet by rememberSaveable { mutableStateOf(false) }
    var showWorkoutExercisePicker by rememberSaveable { mutableStateOf(false) }
    var detailExercise by remember { mutableStateOf<Exercise?>(null) }
    var pendingDeleteRoutine by remember { mutableStateOf<Routine?>(null) }
    var showDiscardSessionDialog by remember { mutableStateOf(false) }
    var showEmptyFinishDialog by remember { mutableStateOf(false) }
    var pendingRemoveExercisePair by remember { mutableStateOf<Pair<Exercise, Int>?>(null) }

    val activeSession = uiState.activeSession

    // Hoisted per-session exercise draft holders so edits survive scrolling offscreen
    val exerciseDraftHolders = remember(activeSession?.id) {
        mutableMapOf<String, ActiveExerciseDraftHolder>()
    }

    if (activeSession == null || uiState.isActiveWorkoutMinimized) {
        WorkoutHubView(
            uiState = uiState,
            exerciseLookup = exerciseLookup,
            onStartEmptySession = onStartEmptySession,
            onStartRoutine = onStartRoutine,
            onNewRoutine = { editorTarget = "new" },
            onExplore = { showExploreSheet = true },
            onEditRoutine = { routineId -> editorTarget = routineId },
            onDeleteRoutine = { routineId ->
                pendingDeleteRoutine = uiState.routines.firstOrNull { it.id == routineId }
            },
            onOpenHealthTab = onOpenHealthTab,
            modifier = modifier
        )
    } else {
        val routineByExerciseId = remember(uiState.activeRoutine) {
            uiState.activeRoutine?.exercises?.associateBy { it.exerciseId }.orEmpty()
        }
        val sessionSetsByExercise = remember(uiState.sessionSets) {
            uiState.sessionSets
                .sortedBy { it.performedAtEpochMs }
                .groupBy { it.exerciseId }
        }
        val allSetsByExercise = remember(uiState.allSets) {
            uiState.allSets.groupBy { it.exerciseId }
        }
        val totalVolumeKg = remember(uiState.sessionSets) {
            uiState.sessionSets.sumOf { it.weightKg * it.reps }
        }

        Column(modifier = modifier.fillMaxSize()) {
            ActiveWorkoutHeaderAndRestStrip(
                activeSession = activeSession,
                totalVolumeKg = totalVolumeKg,
                totalSets = uiState.sessionSets.size,
                weightUnit = weightUnit,
                restTimerState = restTimerState,
                defaultRestSeconds = uiState.defaultRestSeconds,
                canPostPromotedNotifications = uiState.canPostPromotedNotifications,
                hasNotificationPermission = uiState.hasNotificationPermission,
                onMinimize = onMinimizeActiveWorkout,
                onFinishClick = {
                    if (uiState.sessionSets.isEmpty()) {
                        showEmptyFinishDialog = true
                    } else {
                        onFinishSession()
                    }
                },
                onStartRestTimer = onStartRestTimer,
                onAddRestSeconds = onAddRestSeconds,
                onToggleRestPause = onToggleRestPause,
                onStopRestTimer = onStopRestTimer
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (uiState.activeWorkoutExerciseIds.isEmpty()) {
                    item(key = "empty_active_workout") {
                        LiftCard(contentPadding = PaddingValues(18.dp)) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FitnessCenter,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = "Ready to add your first exercise",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Tap + Add Exercise below to log sets inline with last-session weights and live targets.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.activeWorkoutExerciseIds,
                        key = { "active_ex_$it" }
                    ) { exerciseId ->
                        val exercise = exerciseLookup[exerciseId] ?: return@items
                        val routineItem = routineByExerciseId[exerciseId]
                        val lastSessionSets = uiState.lastSessionSetsByExercise[exerciseId]
                            ?.sortedBy { it.performedAtEpochMs }
                            .orEmpty()
                        val loggedSetsForEx = sessionSetsByExercise[exerciseId].orEmpty()
                        val routineTemplates = routineItem?.resolvedSetTemplates().orEmpty()
                        val initialPlanned = maxOf(
                            routineTemplates.size,
                            lastSessionSets.size,
                            3
                        ).coerceIn(1, MAX_INITIAL_PLANNED_SETS)
                        val draftHolder = exerciseDraftHolders.getOrPut(exerciseId) {
                            ActiveExerciseDraftHolder(initialPlannedCount = initialPlanned)
                        }
                        val restSeconds = uiState.activeExerciseRestSeconds[exerciseId]
                            ?: routineItem?.restSeconds
                            ?: uiState.defaultRestSeconds

                        ActiveExerciseCard(
                            exercise = exercise,
                            routineTemplates = routineTemplates,
                            lastSessionSets = lastSessionSets,
                            loggedSets = loggedSetsForEx,
                            exerciseHistory = allSetsByExercise[exerciseId].orEmpty(),
                            draftHolder = draftHolder,
                            restSeconds = restSeconds,
                            weightUnit = weightUnit,
                            trainingGoal = uiState.trainingGoal,
                            recommendation = uiState.recommendationsByExercise[exerciseId],
                            coachResult = uiState.coachResultsByExercise[exerciseId],
                            isCoachGenerating = uiState.coachGeneratingExerciseId == exerciseId,
                            isAnyCoachGenerating = uiState.coachGeneratingExerciseId != null,
                            onSelectTrainingGoal = onSelectTrainingGoal,
                            onOpenHistory = { detailExercise = exercise },
                            onCycleRestSeconds = {
                                onSetExerciseRestSeconds(exerciseId, nextWorkoutRestSeconds(restSeconds))
                            },
                            onRemoveExercise = {
                                if (loggedSetsForEx.isEmpty()) {
                                    exerciseDraftHolders.remove(exerciseId)
                                    onRemoveExerciseFromWorkout(exerciseId)
                                } else {
                                    pendingRemoveExercisePair = exercise to loggedSetsForEx.size
                                }
                            },
                            onLogSet = { weightKg, reps, rpe ->
                                onLogSetForExercise(exerciseId, weightKg, reps, rpe, restSeconds)
                            },
                            onUpdateLoggedSet = onUpdateLoggedSet,
                            onDeleteSet = onDeleteSet,
                            onAskCoach = { onAskCoachForExercise(exerciseId) }
                        )
                    }
                }

                item(key = "add_exercise_btn") {
                    OutlinedButton(
                        onClick = { showWorkoutExercisePicker = true },
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add Exercise",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                item(key = "discard_workout_btn") {
                    OutlinedButton(
                        onClick = { showDiscardSessionDialog = true },
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.readinessColors.fatigued.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Text(
                            text = "Discard Workout",
                            color = MaterialTheme.readinessColors.fatigued,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }

    // Routine Builder Dialog
    if (editorTarget != null) {
        val editingRoutine = if (editorTarget == "new") {
            null
        } else {
            uiState.routines.firstOrNull { it.id == editorTarget }
        }
        RoutineBuilderDialog(
            initial = editingRoutine,
            exercises = uiState.exercises,
            lastSessionSetsByExercise = uiState.lastSessionSetsByExercise,
            allSets = uiState.allSets,
            completedWorkouts = uiState.completedWorkouts,
            weightUnit = weightUnit,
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

    // Explore Exercises Sheet (Idle mode)
    if (showExploreSheet) {
        ExerciseCarouselSheet(
            mode = ExercisePickerMode.EXPLORE,
            exercises = uiState.exercises,
            lastSessionSetsByExercise = uiState.lastSessionSetsByExercise,
            allSets = uiState.allSets,
            completedWorkouts = uiState.completedWorkouts,
            weightUnit = weightUnit,
            onPickExercise = { showExploreSheet = false },
            onStartQuickWorkoutWithExercise = { exercise ->
                showExploreSheet = false
                onStartWorkoutWithExercise(exercise)
            },
            onCreateCustomExercise = onCreateCustomExercise,
            onDismiss = { showExploreSheet = false }
        )
    }

    // Exercise Picker Sheet (Active workout mode)
    if (showWorkoutExercisePicker && activeSession != null) {
        val activeIds = uiState.activeWorkoutExerciseIds.toSet()
        val varietyAnalyzer = remember { MovementVarietyAnalyzer() }
        val activeExercises = remember(uiState.activeWorkoutExerciseIds, exerciseLookup) {
            uiState.activeWorkoutExerciseIds.mapNotNull { exerciseLookup[it] }
        }
        val overlapWarnings = remember(varietyAnalyzer, activeExercises, uiState.exercises) {
            varietyAnalyzer.overlapWarningsFor(
                existing = activeExercises,
                candidates = uiState.exercises
            )
        }
        ExerciseCarouselSheet(
            mode = ExercisePickerMode.PICK_FOR_WORKOUT,
            exercises = uiState.exercises,
            lastSessionSetsByExercise = uiState.lastSessionSetsByExercise,
            allSets = uiState.allSets,
            completedWorkouts = uiState.completedWorkouts,
            weightUnit = weightUnit,
            alreadyAddedIds = activeIds,
            overlapWarnings = overlapWarnings,
            onPickExercise = { exercise ->
                onAddExerciseToWorkout(exercise.id)
                showWorkoutExercisePicker = false
            },
            onCreateCustomExercise = { customDraft, onCreated ->
                onCreateCustomExercise(customDraft) { created ->
                    onAddExerciseToWorkout(created.id)
                    onCreated(created)
                }
            },
            onDismiss = { showWorkoutExercisePicker = false }
        )
    }

    // Exercise Detail Sheet (History tab)
    detailExercise?.let { exercise ->
        val siblings = remember(exercise, uiState.exercises) {
            siblingVariationsFor(exercise, uiState.exercises)
        }
        ExerciseDetailSheet(
            exercise = exercise,
            allSets = uiState.allSets,
            completedWorkouts = uiState.completedWorkouts,
            weightUnit = weightUnit,
            initialTab = ExerciseDetailTab.HISTORY,
            siblingVariations = siblings,
            onSelectVariation = { detailExercise = it },
            onDismiss = { detailExercise = null }
        )
    }

    // Delete Routine Confirmation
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

    // Finish with 0 sets Confirmation
    if (showEmptyFinishDialog && activeSession != null) {
        AlertDialog(
            onDismissRequest = { showEmptyFinishDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text("No sets logged yet") },
            text = {
                Text(
                    text = "Finish without saving by discarding this workout, or keep training to log your first set.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEmptyFinishDialog = false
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
                TextButton(onClick = { showEmptyFinishDialog = false }) {
                    Text("Keep Training")
                }
            }
        )
    }

    // Discard Active Workout Confirmation
    if (showDiscardSessionDialog && activeSession != null) {
        val setCount = uiState.sessionSets.size
        AlertDialog(
            onDismissRequest = { showDiscardSessionDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text("Discard workout?") },
            text = {
                Text(
                    text = if (setCount > 0) {
                        "This will discard \"${activeSession.title}\" and delete $setCount logged ${if (setCount == 1) "set" else "sets"} without saving."
                    } else {
                        "This will discard \"${activeSession.title}\" without saving."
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
                    Text("Keep Training")
                }
            }
        )
    }

    // Remove Exercise with Logged Sets Confirmation
    pendingRemoveExercisePair?.let { (exercise, setCount) ->
        AlertDialog(
            onDismissRequest = { pendingRemoveExercisePair = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text("Remove ${exercise.name}?") },
            text = {
                Text(
                    text = "Removing this exercise will delete $setCount logged ${if (setCount == 1) "set" else "sets"} from this workout.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRemoveExercisePair = null
                        exerciseDraftHolders.remove(exercise.id)
                        onRemoveExerciseFromWorkout(exercise.id)
                    }
                ) {
                    Text(
                        text = "Remove",
                        color = MaterialTheme.readinessColors.fatigued
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveExercisePair = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// IDLE: Hevy-inspired Workout Hub
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun WorkoutHubView(
    uiState: LiftIqUiState,
    exerciseLookup: Map<String, Exercise>,
    onStartEmptySession: () -> Unit,
    onStartRoutine: (String) -> Unit,
    onNewRoutine: () -> Unit,
    onExplore: () -> Unit,
    onEditRoutine: (String) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onOpenHealthTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var routinesExpanded by rememberSaveable { mutableStateOf(true) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top row: Workout title + clickable ReadinessBadge
        item(key = "hub_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Workout",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onOpenHealthTab)
                        .semantics { contentDescription = "Open Health tab for readiness details" }
                ) {
                    ReadinessBadge(state = uiState.recommendation.readinessState)
                }
            }
        }

        // Full-width + Start Empty Workout card
        item(key = "start_empty_card") {
            LiftCard(
                onClick = onStartEmptySession,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Start Empty Workout",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Add exercises as you train",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Routines header row
        item(key = "routines_title_row") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Routines",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Weights auto-sync",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2 equal side-by-side action cards: New Routine | Explore
        item(key = "routine_actions_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HubActionTile(
                    icon = Icons.Rounded.AddCircleOutline,
                    title = "New Routine",
                    subtitle = "Save weights & reps",
                    onClick = onNewRoutine,
                    modifier = Modifier.weight(1f)
                )
                HubActionTile(
                    icon = Icons.Rounded.Explore,
                    title = "Explore",
                    subtitle = "Browse exercises",
                    onClick = onExplore,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Collapsible My Routines (N) header
        item(key = "my_routines_header") {
            val routinesChevronRotation by animateFloatAsState(
                targetValue = if (routinesExpanded) 180f else 0f,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "RoutinesChevronRotation"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { routinesExpanded = !routinesExpanded }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "My Routines (${uiState.routines.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (routinesExpanded) "Collapse routines" else "Expand routines",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = routinesChevronRotation }
                )
            }
        }

        if (routinesExpanded) {
            if (uiState.routines.isEmpty()) {
                item(key = "empty_routines_card") {
                    LiftCard(contentPadding = PaddingValues(18.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "No routines yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Create your first routine to save per-set weights, target reps, and rest timers. Finishing a session keeps them updated automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.routines,
                    key = { "routine_${it.id}" }
                ) { routine ->
                    HubRoutineCard(
                        routine = routine,
                        exerciseLookup = exerciseLookup,
                        weightUnit = uiState.weightUnit,
                        onStart = { onStartRoutine(routine.id) },
                        onEdit = { onEditRoutine(routine.id) },
                        onDelete = { onDeleteRoutine(routine.id) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun HubActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiftCard(
        onClick = onClick,
        modifier = modifier.heightIn(min = 96.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HubRoutineCard(
    routine: Routine,
    exerciseLookup: Map<String, Exercise>,
    weightUnit: WeightUnit,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val exerciseNamesPreview = remember(routine.exercises, exerciseLookup) {
        routine.exercises
            .mapNotNull { exerciseLookup[it.exerciseId]?.name }
            .joinToString(", ")
    }
    val totalSets = remember(routine.exercises) {
        routine.exercises.sumOf { it.targetSets }
    }
    val firstSavedWeight = remember(routine.exercises) {
        routine.exercises
            .asSequence()
            .flatMap { it.setTemplates.asSequence() }
            .mapNotNull { it.weightKg }
            .firstOrNull { it.isFinite() && it > 0.0 }
    }

    LiftCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = routine.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (exerciseNamesPreview.isNotEmpty()) {
                        Text(
                            text = exerciseNamesPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Routine options for ${routine.name}",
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

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${routine.exercises.size} ${if (routine.exercises.size == 1) "exercise" else "exercises"} · $totalSets ${if (totalSets == 1) "set" else "sets"}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (firstSavedWeight != null) {
                    StatusPill(
                        label = formatWeightWithUnit(firstSavedWeight, weightUnit),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        contentColor = MaterialTheme.colorScheme.primary,
                        icon = Icons.Rounded.FitnessCenter
                    )
                }
            }

            Button(
                onClick = onStart,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Start Routine",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ACTIVE: Sticky Header + Rest Timer Strip
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ActiveWorkoutHeaderAndRestStrip(
    activeSession: WorkoutSession,
    totalVolumeKg: Double,
    totalSets: Int,
    weightUnit: WeightUnit,
    restTimerState: StateFlow<RestTimerState>,
    defaultRestSeconds: Int,
    canPostPromotedNotifications: Boolean,
    hasNotificationPermission: Boolean,
    onMinimize: () -> Unit,
    onFinishClick: () -> Unit,
    onStartRestTimer: (Int) -> Unit,
    onAddRestSeconds: (Int) -> Unit,
    onToggleRestPause: () -> Unit,
    onStopRestTimer: () -> Unit
) {
    val restTimer by restTimerState.collectAsStateWithLifecycle()
    var restStripManuallyExpanded by remember(activeSession.id) { mutableStateOf(false) }
    var userDismissedRunningStrip by remember(activeSession.id) { mutableStateOf(false) }

    LaunchedEffect(restTimer.isRunning) {
        userDismissedRunningStrip = false
    }

    val showRestStrip = restStripManuallyExpanded || (restTimer.isRunning && !userDismissedRunningStrip)

    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Row 1: Collapse chevron | Title | Rest pill | Finish button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onMinimize,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Minimize workout",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = activeSession.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    // Compact Rest Timer pill
                    val isTimerRunning = restTimer.isRunning
                    val isUrgent = isTimerRunning &&
                        !restTimer.isPaused &&
                        restTimer.remainingSeconds in 1..5
                    val timerAccent by animateColorAsState(
                        targetValue = when {
                            isTimerRunning && (restTimer.isPaused || isUrgent) ->
                                MaterialTheme.readinessColors.moderate
                            isTimerRunning -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(durationMillis = 250),
                        label = "HeaderRestPillAccent"
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (isTimerRunning) {
                            timerAccent.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isTimerRunning) {
                                timerAccent.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.Button) {
                                if (showRestStrip) {
                                    restStripManuallyExpanded = false
                                    if (restTimer.isRunning) {
                                        userDismissedRunningStrip = true
                                    }
                                } else {
                                    restStripManuallyExpanded = true
                                    userDismissedRunningStrip = false
                                }
                            }
                            .semantics {
                                contentDescription = if (isTimerRunning) {
                                    "Rest timer ${formatDurationMmSs(restTimer.remainingSeconds)}. Tap to toggle controls."
                                } else {
                                    "Toggle rest timer controls"
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = timerAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isTimerRunning) {
                                    formatDurationMmSs(restTimer.remainingSeconds)
                                } else {
                                    "Rest"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = timerAccent
                            )
                        }
                    }

                    Button(
                        onClick = onFinishClick,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .padding(end = 4.dp)
                    ) {
                        Text(
                            text = "Finish",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Row 2: Compact 3-stat strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DURATION",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LiveDurationText(
                            sessionId = activeSession.id,
                            startedAtEpochMs = activeSession.startedAtEpochMs
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "VOLUME",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AnimatedContent(
                            targetState = totalVolumeKg,
                            transitionSpec = {
                                val slideDir = if (targetState >= initialState) 1 else -1
                                (slideInVertically(
                                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                                ) { height -> slideDir * (height / 2) } +
                                    fadeIn(animationSpec = tween(durationMillis = 180)))
                                    .togetherWith(
                                        slideOutVertically(
                                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                                        ) { height -> -slideDir * (height / 2) } +
                                            fadeOut(animationSpec = tween(durationMillis = 140))
                                    )
                            },
                            label = "WorkoutVolumeCounter"
                        ) { volume ->
                            Text(
                                text = formatFullVolume(volume, weightUnit),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "SETS",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AnimatedContent(
                            targetState = totalSets,
                            transitionSpec = {
                                val slideDir = if (targetState >= initialState) 1 else -1
                                (slideInVertically(
                                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                                ) { height -> slideDir * (height / 2) } +
                                    fadeIn(animationSpec = tween(durationMillis = 180)))
                                    .togetherWith(
                                        slideOutVertically(
                                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                                        ) { height -> -slideDir * (height / 2) } +
                                            fadeOut(animationSpec = tween(durationMillis = 140))
                                    )
                            },
                            label = "WorkoutSetsCounter"
                        ) { sets ->
                            Text(
                                text = sets.toString(),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        AnimatedVisibility(
            visible = showRestStrip,
            enter = expandVertically(
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(durationMillis = 180)),
            exit = shrinkVertically(
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(durationMillis = 140))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                RestTimerStrip(
                    timerState = restTimer,
                    defaultRestSeconds = defaultRestSeconds,
                    canPostPromotedNotifications = canPostPromotedNotifications,
                    hasNotificationPermission = hasNotificationPermission,
                    onSelectPreset = {},
                    onStartPreset = onStartRestTimer,
                    onAddSeconds = onAddRestSeconds,
                    onTogglePause = onToggleRestPause,
                    onStop = onStopRestTimer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun LiveDurationText(
    sessionId: String,
    startedAtEpochMs: Long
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
        style = MaterialTheme.typography.titleSmall.copy(
            fontFeatureSettings = "tnum"
        ),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// ACTIVE: Inline Exercise Card + Set Table
// ─────────────────────────────────────────────────────────────────────────────

private data class PendingTypoSet(
    val rowIndex: Int,
    val weightKg: Double,
    val reps: Int,
    val rpe: Double,
    val nudge: SetTypoNudge
)

@Composable
private fun ActiveExerciseCard(
    exercise: Exercise,
    routineTemplates: List<RoutineSetTemplate>,
    lastSessionSets: List<WorkoutSet>,
    loggedSets: List<WorkoutSet>,
    exerciseHistory: List<WorkoutSet> = emptyList(),
    draftHolder: ActiveExerciseDraftHolder,
    restSeconds: Int,
    weightUnit: WeightUnit,
    trainingGoal: TrainingGoal,
    recommendation: ExerciseRecommendation?,
    coachResult: CoachResult?,
    isCoachGenerating: Boolean,
    isAnyCoachGenerating: Boolean,
    onSelectTrainingGoal: (TrainingGoal) -> Unit,
    onOpenHistory: () -> Unit,
    onCycleRestSeconds: () -> Unit,
    onRemoveExercise: () -> Unit,
    onLogSet: (weightKg: Double, reps: Int, rpe: Double) -> Unit,
    onUpdateLoggedSet: (setId: String, weightKg: Double, reps: Int, rpe: Double) -> Unit,
    onDeleteSet: (String) -> Unit,
    onAskCoach: () -> Unit
) {
    var showFormCues by rememberSaveable(exercise.id) { mutableStateOf(false) }
    var showTargetCard by rememberSaveable(exercise.id) { mutableStateOf(false) }
    var validationError by remember(exercise.id) { mutableStateOf<String?>(null) }
    var pendingTypoConfirm by remember(exercise.id) { mutableStateOf<PendingTypoSet?>(null) }

    LaunchedEffect(weightUnit) {
        draftHolder.convertDraftsTo(weightUnit)
    }

    val isBodyweight = exercise.equipment.equals("Bodyweight", ignoreCase = true)
    val totalRowCount = maxOf(draftHolder.plannedCount, loggedSets.size)

    fun defaultInputForRow(rowIndex: Int): DraftSetInput {
        val lastSet = lastSessionSets.getOrNull(rowIndex) ?: lastSessionSets.lastOrNull()
        val template = routineTemplates.getOrNull(rowIndex) ?: routineTemplates.lastOrNull()
        return when {
            lastSet != null -> DraftSetInput(
                weightText = formatWeightValue(lastSet.weightKg, weightUnit),
                repsText = lastSet.reps.coerceIn(1, 1000).toString(),
                rpe = lastSet.rpe.takeIf { it.isFinite() && it in 1.0..10.0 } ?: 8.0,
                unit = weightUnit
            )
            template != null -> DraftSetInput(
                weightText = template.weightKg?.takeIf { it.isFinite() && it >= 0.0 }
                    ?.let { formatWeightValue(it, weightUnit) }
                    .orEmpty(),
                repsText = template.reps.coerceIn(1, 1000).toString(),
                rpe = 8.0,
                unit = weightUnit
            )
            else -> DraftSetInput(
                weightText = "",
                repsText = "8",
                rpe = 8.0,
                unit = weightUnit
            )
        }
    }

    LiftCard(contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button, onClick = onOpenHistory)
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExerciseIconThumb(
                        exercise = exercise,
                        size = 44.dp,
                        cornerRadius = 12.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${exercise.movementPattern.displayName} · ${exercise.muscleGroup.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (exercise.instructions.isNotEmpty()) {
                        IconButton(
                            onClick = { showFormCues = !showFormCues },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = if (showFormCues) {
                                    "Hide form cues for ${exercise.name}"
                                } else {
                                    "Show form cues for ${exercise.name}"
                                },
                                tint = if (showFormCues) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onRemoveExercise,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove ${exercise.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Optional inline numbered form cues
            AnimatedVisibility(
                visible = showFormCues && exercise.instructions.isNotEmpty(),
                enter = expandVertically(
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                exit = shrinkVertically(
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(durationMillis = 140))
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        exercise.instructions.forEachIndexed { idx, step ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "${idx + 1}.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.widthIn(min = 16.dp)
                                )
                                Text(
                                    text = step,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Smart pills row: Rest chip | Adaptive Target chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onCycleRestSeconds)
                        .semantics {
                            contentDescription = "Rest ${formatCompactRest(restSeconds)}. Tap to cycle."
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Rest: ${formatCompactRest(restSeconds)}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (recommendation != null) {
                    val targetChipLabel = if (recommendation.suggestedWeightKg > 0.0 &&
                        recommendation.suggestedWeightKg.isFinite()
                    ) {
                        "Target: ${formatWeightValue(recommendation.suggestedWeightKg, weightUnit)} ${weightUnit.symbol} × ${recommendation.suggestedReps}"
                    } else {
                        "Target: Baseline"
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (showTargetCard) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = if (showTargetCard) 0.7f else 0.4f)
                        ),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { showTargetCard = !showTargetCard }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = targetChipLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Expandable Adaptive Progression & Gemini Nano card
            if (recommendation != null) {
                AnimatedVisibility(
                    visible = showTargetCard,
                    enter = expandVertically(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                    exit = shrinkVertically(
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(durationMillis = 140))
                ) {
                    AdaptiveTargetCompactCard(
                        recommendation = recommendation,
                        trainingGoal = trainingGoal,
                        coachResult = coachResult,
                        isCoachGenerating = isCoachGenerating,
                        isAnyCoachGenerating = isAnyCoachGenerating,
                        onSelectTrainingGoal = onSelectTrainingGoal,
                        onApplyToNextSet = {
                            val targetIdx = loggedSets.size
                            val current = draftHolder.unloggedDrafts[targetIdx]?.convertedTo(weightUnit)
                                ?: defaultInputForRow(targetIdx)
                            val updatedWeight = if (recommendation.suggestedWeightKg > 0.0 &&
                                recommendation.suggestedWeightKg.isFinite()
                            ) {
                                formatWeightValue(recommendation.suggestedWeightKg, weightUnit)
                            } else {
                                current.weightText
                            }
                            if (targetIdx >= draftHolder.plannedCount) {
                                draftHolder.plannedCount = targetIdx + 1
                            }
                            draftHolder.unloggedDrafts[targetIdx] = current.copy(
                                weightText = updatedWeight,
                                repsText = recommendation.suggestedReps.coerceIn(1, 1000).toString(),
                                unit = weightUnit
                            )
                            validationError = null
                        },
                        onAskCoach = onAskCoach
                    )
                }
            }

            // Inline Set Table: SET | PREVIOUS | <UNIT> | REPS | RPE | ✓
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    TableHeaderCell("SET", Modifier.width(24.dp))
                    TableHeaderCell("PREV", Modifier.width(54.dp))
                    TableHeaderCell(weightUnit.shortLabel, Modifier.weight(1f))
                    TableHeaderCell("REPS", Modifier.weight(0.8f))
                    TableHeaderCell("RPE", Modifier.width(40.dp))
                    Box(
                        modifier = Modifier.width(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Complete set",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                for (rowIndex in 0 until totalRowCount) {
                    val prevSet = lastSessionSets.getOrNull(rowIndex)
                    val prevLabel = if (prevSet != null) {
                        "${formatWeightValue(prevSet.weightKg, weightUnit)}×${prevSet.reps}"
                    } else {
                        "—"
                    }

                    val loggedSet = loggedSets.getOrNull(rowIndex)
                    val rowInput = draftHolder.unloggedDrafts[rowIndex]?.convertedTo(weightUnit)
                        ?: defaultInputForRow(rowIndex)

                    key(rowIndex) {
                        ActiveSetTableRow(
                            setNumber = rowIndex + 1,
                            previousLabel = prevLabel,
                            loggedSet = loggedSet,
                            draftInput = rowInput,
                            weightUnit = weightUnit,
                            exerciseName = exercise.name,
                            onDraftChange = { updated ->
                                draftHolder.unloggedDrafts[rowIndex] = updated.copy(unit = weightUnit)
                                validationError = null
                            },
                            onUpdateLogged = onUpdateLoggedSet,
                            onCompleteDraft = {
                                val parsedWeight = if (rowInput.weightText.isBlank()) {
                                    if (isBodyweight) 0.0 else null
                                } else {
                                    rowInput.weightText.toDoubleOrNull()
                                }
                                val parsedReps = rowInput.repsText.toIntOrNull()
                                when {
                                    parsedWeight == null || !parsedWeight.isFinite() ||
                                        parsedWeight !in 0.0..weightUnit.maxSetWeightDisplay -> {
                                        validationError = "Enter a valid weight (0–${weightUnit.maxSetWeightDisplay.roundToLong()} ${weightUnit.symbol}) for set ${rowIndex + 1}."
                                        false
                                    }
                                    parsedReps == null || parsedReps !in 1..1000 -> {
                                        validationError = "Enter valid reps (1–1000) for set ${rowIndex + 1}."
                                        false
                                    }
                                    else -> {
                                        validationError = null
                                        val weightKg = weightUnit.toKg(parsedWeight)
                                        val nudge = SetAnomalyDetector.detect(
                                            exerciseName = exercise.name,
                                            weightKg = weightKg,
                                            reps = parsedReps,
                                            history = exerciseHistory + loggedSets,
                                            weightUnit = weightUnit
                                        )
                                        if (nudge != null) {
                                            pendingTypoConfirm = PendingTypoSet(
                                                rowIndex = rowIndex,
                                                weightKg = weightKg,
                                                reps = parsedReps,
                                                rpe = rowInput.rpe,
                                                nudge = nudge
                                            )
                                            false
                                        } else {
                                            draftHolder.unloggedDrafts.remove(rowIndex)
                                            onLogSet(weightKg, parsedReps, rowInput.rpe)
                                            true
                                        }
                                    }
                                }
                            },
                            onUncheckLogged = { set ->
                                if (rowIndex == loggedSets.lastIndex) {
                                    draftHolder.unloggedDrafts[rowIndex] = DraftSetInput(
                                        weightText = formatWeightValue(set.weightKg, weightUnit),
                                        repsText = set.reps.coerceIn(1, 1000).toString(),
                                        rpe = set.rpe,
                                        unit = weightUnit
                                    )
                                }
                                onDeleteSet(set.id)
                            }
                        )
                    }
                }
            }

            validationError?.let { errorMsg ->
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.readinessColors.fatigued,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // + Add Set button
            OutlinedButton(
                onClick = {
                    val lastIdx = totalRowCount - 1
                    val copyFrom = when {
                        lastIdx < 0 -> DraftSetInput("", "8", 8.0, weightUnit)
                        lastIdx < loggedSets.size -> {
                            val s = loggedSets[lastIdx]
                            DraftSetInput(
                                weightText = formatWeightValue(s.weightKg, weightUnit),
                                repsText = s.reps.coerceIn(1, 1000).toString(),
                                rpe = s.rpe.takeIf { it.isFinite() && it in 1.0..10.0 } ?: 8.0,
                                unit = weightUnit
                            )
                        }
                        else -> draftHolder.unloggedDrafts[lastIdx]?.convertedTo(weightUnit)
                            ?: defaultInputForRow(lastIdx)
                    }
                    draftHolder.unloggedDrafts[totalRowCount] = copyFrom
                    draftHolder.plannedCount = totalRowCount + 1
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Add Set",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }

    pendingTypoConfirm?.let { pending ->
        AlertDialog(
            onDismissRequest = { pendingTypoConfirm = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text(pending.nudge.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${formatWeightWithUnit(pending.weightKg, weightUnit)} × ${pending.reps} reps",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = pending.nudge.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        draftHolder.unloggedDrafts.remove(pending.rowIndex)
                        onLogSet(pending.weightKg, pending.reps, pending.rpe)
                        pendingTypoConfirm = null
                    }
                ) {
                    Text(
                        text = "Log anyway",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTypoConfirm = null }) {
                    Text("Edit set")
                }
            }
        )
    }
}

@Composable
private fun AdaptiveTargetCompactCard(
    recommendation: ExerciseRecommendation,
    trainingGoal: TrainingGoal,
    coachResult: CoachResult?,
    isCoachGenerating: Boolean,
    isAnyCoachGenerating: Boolean,
    onSelectTrainingGoal: (TrainingGoal) -> Unit,
    onApplyToNextSet: () -> Unit,
    onAskCoach: () -> Unit
) {
    val readinessColors = MaterialTheme.readinessColors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ADAPTIVE TARGET",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ReadinessBadge(state = recommendation.readinessState)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TrainingGoal.entries.forEach { goal ->
                    val selected = goal == trainingGoal
                    Surface(
                        shape = CircleShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable(role = Role.RadioButton) { onSelectTrainingGoal(goal) }
                            .semantics {
                                contentDescription = "Training goal ${goal.displayName}${if (selected) ", selected" else ""}"
                            }
                    ) {
                        Text(
                            text = goal.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Text(
                text = recommendation.rationale,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (recommendation.isJunkVolumeWarning) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = readinessColors.fatiguedContainer,
                    border = BorderStroke(1.dp, readinessColors.fatigued.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = readinessColors.fatigued,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Junk-volume alert: High weekly volume with flat/declining e1RM.",
                            style = MaterialTheme.typography.labelSmall,
                            color = readinessColors.onFatiguedContainer
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onApplyToNextSet,
                    enabled = recommendation.suggestedWeightKg > 0.0 || recommendation.suggestedReps > 0,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                ) {
                    Text(
                        text = "Apply to next set",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onAskCoach,
                    enabled = !isAnyCoachGenerating,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                ) {
                    if (isCoachGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(13.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Thinking…",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Ask Gemini Nano",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            coachResult?.let { result ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        result.statusMessage?.let { statusMsg ->
                            Text(
                                text = statusMsg,
                                style = MaterialTheme.typography.labelSmall,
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
private fun TableHeaderCell(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.sp,
            letterSpacing = 0.5.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
private fun ActiveSetTableRow(
    setNumber: Int,
    previousLabel: String,
    loggedSet: WorkoutSet?,
    draftInput: DraftSetInput,
    weightUnit: WeightUnit,
    exerciseName: String,
    onDraftChange: (DraftSetInput) -> Unit,
    onUpdateLogged: (setId: String, weightKg: Double, reps: Int, rpe: Double) -> Unit,
    onCompleteDraft: () -> Boolean,
    onUncheckLogged: (WorkoutSet) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val completed = loggedSet != null

    if (loggedSet != null) {
        val canonicalFormattedWeight = formatWeightValue(loggedSet.weightKg, weightUnit)
        var weightText by remember(loggedSet.id, weightUnit) {
            mutableStateOf(canonicalFormattedWeight)
        }
        var repsText by remember(loggedSet.id) {
            mutableStateOf(loggedSet.reps.toString())
        }
        var rpe by remember(loggedSet.id, loggedSet.rpe) {
            mutableDoubleStateOf(loggedSet.rpe)
        }
        var editedByUser by remember(
            loggedSet.id,
            loggedSet.weightKg,
            loggedSet.reps,
            loggedSet.rpe,
            weightUnit
        ) {
            mutableStateOf(false)
        }

        LaunchedEffect(loggedSet.id, weightText, repsText, editedByUser, weightUnit) {
            if (!editedByUser) return@LaunchedEffect
            val parsedW = weightText.toDoubleOrNull()
            val parsedR = repsText.toIntOrNull()
            if (parsedW != null && parsedW.isFinite() && parsedW in 0.0..weightUnit.maxSetWeightDisplay &&
                parsedR != null && parsedR in 1..1000 &&
                rpe.isFinite() && rpe in 1.0..10.0
            ) {
                val targetWeightKg = if (weightText == canonicalFormattedWeight) {
                    loggedSet.weightKg
                } else {
                    weightUnit.toKg(parsedW)
                }
                if (abs(targetWeightKg - loggedSet.weightKg) > 0.0001 || parsedR != loggedSet.reps) {
                    delay(450L)
                    onUpdateLogged(loggedSet.id, targetWeightKg, parsedR, rpe)
                }
            }
        }

        SetTableRowLayout(
            setNumber = setNumber,
            previousLabel = previousLabel,
            weightText = weightText,
            repsText = repsText,
            rpe = rpe,
            completed = completed,
            weightUnit = weightUnit,
            exerciseName = exerciseName,
            onWeightChange = {
                weightText = filterWorkoutDecimalInput(it)
                editedByUser = true
            },
            onRepsChange = {
                repsText = it.filter { ch -> ch.isDigit() }.take(4)
                editedByUser = true
            },
            onCycleRpe = {
                val next = nextActiveRpe(rpe)
                rpe = next
                val targetWeightKg = if (editedByUser && weightText != canonicalFormattedWeight) {
                    weightText.toDoubleOrNull()
                        ?.takeIf { it.isFinite() && it in 0.0..weightUnit.maxSetWeightDisplay }
                        ?.let { weightUnit.toKg(it) }
                        ?: loggedSet.weightKg
                } else {
                    loggedSet.weightKg
                }
                val targetReps = if (editedByUser) {
                    repsText.toIntOrNull()?.takeIf { it in 1..1000 } ?: loggedSet.reps
                } else {
                    loggedSet.reps
                }
                onUpdateLogged(loggedSet.id, targetWeightKg, targetReps, next)
            },
            onToggleComplete = { onUncheckLogged(loggedSet) }
        )
    } else {
        SetTableRowLayout(
            setNumber = setNumber,
            previousLabel = previousLabel,
            weightText = draftInput.weightText,
            repsText = draftInput.repsText,
            rpe = draftInput.rpe,
            completed = completed,
            weightUnit = weightUnit,
            exerciseName = exerciseName,
            onWeightChange = {
                onDraftChange(
                    draftInput.copy(
                        weightText = filterWorkoutDecimalInput(it),
                        unit = weightUnit
                    )
                )
            },
            onRepsChange = {
                onDraftChange(
                    draftInput.copy(
                        repsText = it.filter { ch -> ch.isDigit() }.take(4),
                        unit = weightUnit
                    )
                )
            },
            onCycleRpe = {
                onDraftChange(
                    draftInput.copy(
                        rpe = nextActiveRpe(draftInput.rpe),
                        unit = weightUnit
                    )
                )
            },
            onToggleComplete = {
                if (onCompleteDraft()) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
        )
    }
}

@Composable
private fun SetTableRowLayout(
    setNumber: Int,
    previousLabel: String,
    weightText: String,
    repsText: String,
    rpe: Double,
    completed: Boolean,
    weightUnit: WeightUnit,
    exerciseName: String,
    onWeightChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onCycleRpe: () -> Unit,
    onToggleComplete: () -> Unit
) {
    var wasCompleted by remember { mutableStateOf(completed) }
    var isPopping by remember { mutableStateOf(false) }
    LaunchedEffect(completed) {
        if (completed && !wasCompleted) {
            isPopping = true
            delay(90L)
            isPopping = false
        } else if (!completed) {
            isPopping = false
        }
        wasCompleted = completed
    }

    val checkScale by animateFloatAsState(
        targetValue = if (isPopping) 1.22f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "SetCheckScale"
    )
    val rowBackground by animateColorAsState(
        targetValue = if (completed) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 200),
        label = "SetRowBackground"
    )
    val setNumberColor by animateColorAsState(
        targetValue = if (completed) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(durationMillis = 200),
        label = "SetNumberColor"
    )
    val rpeBgColor by animateColorAsState(
        targetValue = if (completed) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = tween(durationMillis = 200),
        label = "SetRpeBg"
    )
    val rpeBorderColor by animateColorAsState(
        targetValue = if (completed) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(durationMillis = 200),
        label = "SetRpeBorder"
    )
    val checkBgColor by animateColorAsState(
        targetValue = if (completed) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = tween(durationMillis = 200),
        label = "SetCheckBg"
    )
    val checkBorderColor by animateColorAsState(
        targetValue = if (completed) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(durationMillis = 200),
        label = "SetCheckBorder"
    )
    val checkIconTint by animateColorAsState(
        targetValue = if (completed) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 200),
        label = "SetCheckIconTint"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(rowBackground)
            .padding(horizontal = 2.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // SET
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(34.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$setNumber",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = setNumberColor
            )
        }

        // PREV
        Text(
            text = previousLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.width(54.dp)
        )

        // Weight
        CompactSetTextField(
            value = weightText,
            onValueChange = onWeightChange,
            placeholder = "—",
            keyboardType = KeyboardType.Decimal,
            completed = completed,
            contentDesc = "Set $setNumber weight in ${weightUnit.symbol} for $exerciseName",
            modifier = Modifier.weight(1f)
        )

        // REPS
        CompactSetTextField(
            value = repsText,
            onValueChange = onRepsChange,
            placeholder = "8",
            keyboardType = KeyboardType.Number,
            completed = completed,
            contentDesc = "Set $setNumber reps for $exerciseName",
            modifier = Modifier.weight(0.8f)
        )

        // RPE clickable chip
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(rpeBgColor)
                .border(
                    width = 1.dp,
                    color = rpeBorderColor,
                    shape = RoundedCornerShape(8.dp)
                )
                .clickable(role = Role.Button, onClick = onCycleRpe)
                .semantics {
                    contentDescription = "Set $setNumber RPE ${formatOneDecimal(rpe)}. Tap to cycle."
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = formatOneDecimal(rpe),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }

        // Complete check button
        Box(
            modifier = Modifier
                .size(36.dp)
                .graphicsLayer {
                    scaleX = checkScale
                    scaleY = checkScale
                }
                .clip(RoundedCornerShape(9.dp))
                .background(checkBgColor)
                .border(
                    width = 1.dp,
                    color = checkBorderColor,
                    shape = RoundedCornerShape(9.dp)
                )
                .clickable(role = Role.Checkbox, onClick = onToggleComplete)
                .semantics {
                    contentDescription = if (completed) {
                        "Uncheck completed set $setNumber for $exerciseName"
                    } else {
                        "Log set $setNumber for $exerciseName"
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = checkIconTint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CompactSetTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    completed: Boolean,
    contentDesc: String,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val bgColor by animateColorAsState(
        targetValue = if (completed) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = tween(durationMillis = 200),
        label = "SetCellBg"
    )
    val completedBorderColor by animateColorAsState(
        targetValue = if (completed) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(durationMillis = 200),
        label = "SetCellBorder"
    )
    val borderColor = if (focused) MaterialTheme.colorScheme.primary else completedBorderColor

    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                textAlign = TextAlign.Center
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = contentDesc },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = "tnum",
                                textAlign = TextAlign.Center
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

private fun nextWorkoutRestSeconds(current: Int): Int {
    val idx = WorkoutRestCycleSeconds.indexOf(current)
    return if (idx >= 0) WorkoutRestCycleSeconds[(idx + 1) % WorkoutRestCycleSeconds.size] else 90
}

private fun formatCompactRest(seconds: Int): String {
    val clamped = seconds.coerceAtLeast(0)
    val mins = clamped / 60
    val secs = clamped % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}

private fun nextActiveRpe(current: Double): Double {
    val idx = ActiveRpeCycle.indexOfFirst { abs(it - current) < 0.05 }
    return if (idx >= 0) ActiveRpeCycle[(idx + 1) % ActiveRpeCycle.size] else 8.0
}

private fun filterWorkoutDecimalInput(raw: String): String {
    val normalized = raw.replace(',', '.')
    val sb = StringBuilder(normalized.length)
    var seenDot = false
    for (ch in normalized) {
        when {
            ch.isDigit() -> sb.append(ch)
            ch == '.' && !seenDot -> {
                seenDot = true
                sb.append(ch)
            }
        }
    }
    return sb.toString().take(7)
}

@Preview(showBackground = true)
@Composable
private fun WorkoutScreenIdlePreview() {
    val timer = remember { MutableStateFlow(RestTimerState()) }
    LiftIqTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            WorkoutScreen(
                uiState = LiftIqUiState(
                    exercises = StarterExercises.all,
                    routines = listOf(
                        Routine(
                            id = "r1",
                            name = "Upper Strength",
                            exercises = listOf(
                                RoutineExercise(
                                    exerciseId = StarterExercises.all.first().id,
                                    targetSets = 3,
                                    restSeconds = 120,
                                    setTemplates = listOf(RoutineSetTemplate(weightKg = 80.0, reps = 8))
                                )
                            ),
                            updatedAtEpochMs = System.currentTimeMillis()
                        )
                    ),
                    recommendation = ExerciseRecommendation(
                        suggestedWeightKg = 82.5,
                        suggestedReps = 8,
                        isJunkVolumeWarning = false,
                        readinessState = ReadinessState.OPTIMAL,
                        rationale = "Optimal recovery."
                    )
                ),
                restTimerState = timer,
                onStartEmptySession = {},
                onStartRoutine = {},
                onStartWorkoutWithExercise = {},
                onSaveRoutine = { _, _, _ -> },
                onDeleteRoutine = {},
                onFinishSession = {},
                onDiscardSession = {},
                onMinimizeActiveWorkout = {},
                onAddExerciseToWorkout = {},
                onRemoveExerciseFromWorkout = {},
                onSetExerciseRestSeconds = { _, _ -> },
                onLogSetForExercise = { _, _, _, _, _ -> },
                onUpdateLoggedSet = { _, _, _, _ -> },
                onDeleteSet = {},
                onAskCoachForExercise = {},
                onAddRestSeconds = {},
                onToggleRestPause = {},
                onStopRestTimer = {},
                onStartRestTimer = {},
                onCreateCustomExercise = { _, _ -> },
                onOpenHealthTab = {}
            )
        }
    }
}
