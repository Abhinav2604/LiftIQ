package com.healthapp.liftiq.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.healthapp.liftiq.domain.GymAttendanceCalculator
import com.healthapp.liftiq.domain.catalog.StarterExercises
import com.healthapp.liftiq.domain.model.CompletedWorkout
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.domain.model.WorkoutSession
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.ui.components.ExerciseDetailSheet
import com.healthapp.liftiq.ui.components.ExerciseDetailTab
import com.healthapp.liftiq.ui.components.siblingVariationsFor
import com.healthapp.liftiq.ui.components.GymAttendanceCalendarSheet
import com.healthapp.liftiq.ui.components.LiftCard
import com.healthapp.liftiq.ui.components.MetricTile
import com.healthapp.liftiq.ui.components.StatusPill
import com.healthapp.liftiq.ui.components.WeeklyStreakCard
import com.healthapp.liftiq.ui.components.formatCompactVolume
import com.healthapp.liftiq.ui.components.formatFullVolume
import com.healthapp.liftiq.ui.components.formatOneDecimal
import com.healthapp.liftiq.ui.components.formatWeightWithUnit
import com.healthapp.liftiq.ui.theme.LiftIqTheme
import com.healthapp.liftiq.ui.theme.readinessColors
import com.healthapp.liftiq.ui.viewmodel.LiftIqUiState
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Date
import java.util.Locale

private const val HISTORY_DAY_MS = 86_400_000L

@Composable
fun HistoryScreen(
    uiState: LiftIqUiState,
    onRepeatWorkout: (title: String, exerciseIds: List<String>) -> Unit,
    onDeleteSession: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val weightUnit = uiState.weightUnit
    val exerciseById = remember(uiState.exercises) {
        uiState.exercises.associateBy { it.id }
    }
    val dateFormatter = remember {
        SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault())
    }
    val nowMs = remember(uiState.completedWorkouts) {
        System.currentTimeMillis()
    }
    val zoneId = remember { ZoneId.systemDefault() }
    val firstDayOfWeek = remember { WeekFields.of(Locale.getDefault()).firstDayOfWeek }
    val today = remember(nowMs, zoneId) {
        Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
    }
    val attendanceSummary = remember(uiState.completedWorkouts, today, zoneId, firstDayOfWeek) {
        GymAttendanceCalculator.summarize(
            completedWorkouts = uiState.completedWorkouts,
            today = today,
            zoneId = zoneId,
            firstDayOfWeek = firstDayOfWeek
        )
    }
    val recentSummary = remember(uiState.completedWorkouts, nowMs, attendanceSummary) {
        val cutoff = nowMs - 7L * HISTORY_DAY_MS
        val lastSevenDays = uiState.completedWorkouts.filter { workout ->
            val timestamp = workout.session.endedAtEpochMs ?: workout.session.startedAtEpochMs
            timestamp >= cutoff
        }
        val volumeKg = lastSevenDays.sumOf { it.totalVolumeKg }
        HistorySummary(
            workoutsThisWeek = attendanceSummary.workoutsThisWeek,
            sevenDayVolumeKg = volumeKg,
            allTimeWorkouts = uiState.completedWorkouts.size
        )
    }

    var selectedWorkoutId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteWorkoutId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailExercise by remember { mutableStateOf<Exercise?>(null) }
    var showCalendarSheet by rememberSaveable { mutableStateOf(false) }

    val selectedWorkout = remember(uiState.completedWorkouts, selectedWorkoutId) {
        selectedWorkoutId?.let { id ->
            uiState.completedWorkouts.firstOrNull { it.session.id == id }
        }
    }
    val pendingDeleteWorkout = remember(uiState.completedWorkouts, pendingDeleteWorkoutId) {
        pendingDeleteWorkoutId?.let { id ->
            uiState.completedWorkouts.firstOrNull { it.session.id == id }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "history_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "History",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusPill(
                    label = "${uiState.completedWorkouts.size} workouts",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "history_metrics") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "This Week",
                    value = recentSummary.workoutsThisWeek.toString(),
                    icon = Icons.Rounded.CalendarMonth,
                    modifier = Modifier.weight(1f),
                    onClick = { showCalendarSheet = true },
                    clickDescription = "This week: ${attendanceSummary.workoutsThisWeek} workouts. Tap to open gym calendar"
                )
                MetricTile(
                    label = "7d Volume",
                    value = formatCompactVolume(recentSummary.sevenDayVolumeKg, weightUnit),
                    icon = Icons.Rounded.FitnessCenter,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "All Time",
                    value = recentSummary.allTimeWorkouts.toString(),
                    icon = Icons.Rounded.History,
                    accentColor = MaterialTheme.readinessColors.optimal,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "history_streak_week") {
            WeeklyStreakCard(
                summary = attendanceSummary,
                onClick = { showCalendarSheet = true }
            )
        }

        if (uiState.completedWorkouts.isEmpty()) {
            item(key = "history_empty") {
                LiftCard(
                    modifier = Modifier.padding(top = 6.dp),
                    contentPadding = PaddingValues(28.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No completed workouts yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Finish a session on the Workout tab and it will appear here with full set logs and repeat shortcuts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(
                items = uiState.completedWorkouts,
                key = { it.session.id }
            ) { workout ->
                val formattedDate = remember(workout.session.startedAtEpochMs) {
                    dateFormatter.format(Date(workout.session.startedAtEpochMs))
                }
                val groupedExercises = remember(workout.sets) {
                    workout.sets
                        .sortedBy { it.performedAtEpochMs }
                        .groupBy { it.exerciseId }
                        .entries
                        .toList()
                }
                HistoryWorkoutCard(
                    workout = workout,
                    weightUnit = weightUnit,
                    formattedDate = formattedDate,
                    groupedExercises = groupedExercises,
                    exerciseById = exerciseById,
                    onClick = { selectedWorkoutId = workout.session.id }
                )
            }
        }

        item(key = "history_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (selectedWorkout != null) {
        val formattedDate = remember(selectedWorkout.session.startedAtEpochMs) {
            dateFormatter.format(Date(selectedWorkout.session.startedAtEpochMs))
        }
        val groupedExercises = remember(selectedWorkout.sets) {
            selectedWorkout.sets
                .sortedBy { it.performedAtEpochMs }
                .groupBy { it.exerciseId }
                .entries
                .toList()
        }
        WorkoutDetailBottomSheet(
            workout = selectedWorkout,
            weightUnit = weightUnit,
            formattedDate = formattedDate,
            groupedExercises = groupedExercises,
            exerciseById = exerciseById,
            onExerciseClick = { exercise -> detailExercise = exercise },
            onRepeatWorkout = {
                val orderedIds = groupedExercises.map { it.key }
                val title = selectedWorkout.session.title
                selectedWorkoutId = null
                onRepeatWorkout(title, orderedIds)
            },
            onRequestDelete = {
                pendingDeleteWorkoutId = selectedWorkout.session.id
            },
            onDismiss = { selectedWorkoutId = null }
        )
    }

    if (pendingDeleteWorkout != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteWorkoutId = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "Delete workout?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val setLabel = if (pendingDeleteWorkout.totalSets == 1) "set" else "sets"
                Text(
                    text = "This permanently removes \"${pendingDeleteWorkout.session.title}\" and all ${pendingDeleteWorkout.totalSets} logged $setLabel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val idToDelete = pendingDeleteWorkout.session.id
                        pendingDeleteWorkoutId = null
                        selectedWorkoutId = null
                        onDeleteSession(idToDelete)
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.readinessColors.fatigued,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteWorkoutId = null }) {
                    Text("Cancel")
                }
            }
        )
    }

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

    if (showCalendarSheet) {
        GymAttendanceCalendarSheet(
            summary = attendanceSummary,
            weightUnit = weightUnit,
            onSelectWorkout = { id ->
                showCalendarSheet = false
                selectedWorkoutId = id
            },
            onDismiss = { showCalendarSheet = false }
        )
    }
}

@Composable
private fun HistoryWorkoutCard(
    workout: CompletedWorkout,
    weightUnit: WeightUnit,
    formattedDate: String,
    groupedExercises: List<Map.Entry<String, List<WorkoutSet>>>,
    exerciseById: Map<String, Exercise>,
    onClick: () -> Unit
) {
    LiftCard(
        onClick = onClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = workout.session.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "Details ›",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WorkoutMetaChip(
                    icon = Icons.Rounded.Schedule,
                    text = formatWorkoutDuration(workout.durationMs)
                )
                WorkoutMetaChip(
                    icon = Icons.Rounded.FitnessCenter,
                    text = formatFullVolume(workout.totalVolumeKg, weightUnit)
                )
                val setUnit = if (workout.totalSets == 1) "set" else "sets"
                Text(
                    text = "${workout.totalSets} $setUnit",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (groupedExercises.isNotEmpty()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val previewEntries = groupedExercises.take(4)
                    previewEntries.forEach { (exerciseId, sets) ->
                        val exerciseName = exerciseById[exerciseId]?.name
                            ?: fallbackExerciseName(exerciseId)
                        val bestSet = sets.maxWithOrNull(
                            compareBy<WorkoutSet>(
                                { it.estimatedOneRepMax },
                                { it.weightKg },
                                { it.reps }
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${sets.size} × $exerciseName",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp)
                            )
                            if (bestSet != null) {
                                Text(
                                    text = "${formatWeightWithUnit(bestSet.weightKg, weightUnit)} × ${bestSet.reps}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    val remaining = groupedExercises.size - previewEntries.size
                    if (remaining > 0) {
                        val noun = if (remaining == 1) "exercise" else "exercises"
                        Text(
                            text = "+ $remaining more $noun",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text(
                    text = "No sets recorded",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutDetailBottomSheet(
    workout: CompletedWorkout,
    weightUnit: WeightUnit,
    formattedDate: String,
    groupedExercises: List<Map.Entry<String, List<WorkoutSet>>>,
    exerciseById: Map<String, Exercise>,
    onExerciseClick: (Exercise) -> Unit,
    onRepeatWorkout: () -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = workout.session.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = formatWorkoutDuration(workout.durationMs),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    icon = Icons.Rounded.Schedule
                )
                StatusPill(
                    label = formatFullVolume(workout.totalVolumeKg, weightUnit),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    icon = Icons.Rounded.FitnessCenter
                )
                StatusPill(
                    label = "${workout.totalSets} ${if (workout.totalSets == 1) "set" else "sets"}",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (groupedExercises.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "No sets were logged during this session.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = groupedExercises,
                        key = { it.key }
                    ) { (exerciseId, sets) ->
                        val exercise = exerciseById[exerciseId]
                        val exerciseName = exercise?.name ?: fallbackExerciseName(exerciseId)
                        val exerciseVolumeKg = sets.sumOf { it.weightKg * it.reps }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = { if (exercise != null) onExerciseClick(exercise) },
                                    enabled = exercise != null,
                                    color = Color.Transparent,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = exerciseName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${sets.size} ${if (sets.size == 1) "set" else "sets"} · ${formatFullVolume(exerciseVolumeKg, weightUnit)}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (exercise != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "History",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.ChevronRight,
                                                    contentDescription = "Open exercise history",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    sets.forEachIndexed { index, set ->
                                        val rpePart = if (set.rpe > 0.0) {
                                            " · RPE ${formatOneDecimal(set.rpe)}"
                                        } else {
                                            ""
                                        }
                                        Text(
                                            text = "Set ${index + 1} · ${formatWeightWithUnit(set.weightKg, weightUnit)} × ${set.reps}$rpePart",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onRepeatWorkout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = "Repeat This Workout",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            TextButton(
                onClick = onRequestDelete,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.readinessColors.fatigued
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = "Delete Workout",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun WorkoutMetaChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private data class HistorySummary(
    val workoutsThisWeek: Int,
    val sevenDayVolumeKg: Double,
    val allTimeWorkouts: Int
)

private fun formatWorkoutDuration(durationMs: Long): String {
    val totalMinutes = (durationMs.coerceAtLeast(0L) / 60_000L).toInt()
    return when {
        totalMinutes < 1 -> "< 1m"
        totalMinutes < 60 -> "${totalMinutes}m"
        else -> {
            val hours = totalMinutes / 60
            val minutes = totalMinutes % 60
            String.format(Locale.getDefault(), "%dh %02dm", hours, minutes)
        }
    }
}

private fun fallbackExerciseName(exerciseId: String): String {
    return exerciseId
        .split('_', '-')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part ->
            part.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
            }
        }
        .ifEmpty { "Exercise" }
}

@Preview(showBackground = true)
@Composable
private fun HistoryScreenPreview() {
    val now = System.currentTimeMillis()
    val day1Sets = listOf(
        WorkoutSet("1", "w1", "bench_press", 80.0, 8, 8.0, now - 3_600_000L),
        WorkoutSet("2", "w1", "bench_press", 80.0, 7, 8.5, now - 3_400_000L),
        WorkoutSet("3", "w1", "bench_press", 75.0, 9, 8.0, now - 3_200_000L),
        WorkoutSet("4", "w1", "overhead_press", 50.0, 8, 8.5, now - 2_800_000L),
        WorkoutSet("5", "w1", "overhead_press", 50.0, 7, 9.0, now - 2_600_000L)
    )
    val day2Sets = listOf(
        WorkoutSet("6", "w2", "barbell_row", 75.0, 8, 8.0, now - HISTORY_DAY_MS - 3_400_000L)
    )
    val day3Sets = listOf(
        WorkoutSet("7", "w3", "back_squat", 110.0, 5, 8.5, now - 2L * HISTORY_DAY_MS - 3_400_000L)
    )
    LiftIqTheme {
        Surface(color = Color.Black) {
            HistoryScreen(
                uiState = LiftIqUiState(
                    exercises = StarterExercises.all,
                    allSets = day1Sets + day2Sets + day3Sets,
                    completedWorkouts = listOf(
                        CompletedWorkout(
                            session = WorkoutSession(
                                id = "w1",
                                title = "Push Day A",
                                startedAtEpochMs = now - 3_800_000L,
                                endedAtEpochMs = now - 1_100_000L
                            ),
                            sets = day1Sets
                        ),
                        CompletedWorkout(
                            session = WorkoutSession(
                                id = "w2",
                                title = "Pull Day",
                                startedAtEpochMs = now - HISTORY_DAY_MS - 3_800_000L,
                                endedAtEpochMs = now - HISTORY_DAY_MS - 1_100_000L
                            ),
                            sets = day2Sets
                        ),
                        CompletedWorkout(
                            session = WorkoutSession(
                                id = "w3",
                                title = "Leg Day",
                                startedAtEpochMs = now - 2L * HISTORY_DAY_MS - 3_800_000L,
                                endedAtEpochMs = now - 2L * HISTORY_DAY_MS - 1_100_000L
                            ),
                            sets = day3Sets
                        )
                    )
                ),
                onRepeatWorkout = { _, _ -> },
                onDeleteSession = {}
            )
        }
    }
}
