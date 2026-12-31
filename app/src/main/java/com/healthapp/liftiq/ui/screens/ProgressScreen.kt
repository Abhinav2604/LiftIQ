package com.healthapp.liftiq.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.healthapp.liftiq.domain.catalog.StarterExercises
import com.healthapp.liftiq.domain.model.CompletedWorkout
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.ExerciseRecommendation
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.ProgressTimeframe
import com.healthapp.liftiq.domain.model.ReadinessState
import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.domain.model.WorkoutSession
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.ui.components.ExerciseDetailSheet
import com.healthapp.liftiq.ui.components.ExerciseDetailTab
import com.healthapp.liftiq.ui.components.ExerciseIconThumb
import com.healthapp.liftiq.ui.components.siblingVariationsFor
import com.healthapp.liftiq.ui.components.LiftCard
import com.healthapp.liftiq.ui.components.MetricTile
import com.healthapp.liftiq.ui.components.MovementTag
import com.healthapp.liftiq.ui.components.ReadinessBadge
import com.healthapp.liftiq.ui.components.SectionLabel
import com.healthapp.liftiq.ui.components.StatusPill
import com.healthapp.liftiq.ui.components.formatCompactVolume
import com.healthapp.liftiq.ui.components.formatWeightWithUnit
import com.healthapp.liftiq.ui.theme.LiftIqTheme
import com.healthapp.liftiq.ui.theme.readinessColors
import com.healthapp.liftiq.ui.viewmodel.LiftIqUiState
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

private const val PROGRESS_DAY_MS = 86_400_000L

@Composable
fun ProgressScreen(
    uiState: LiftIqUiState,
    onStartWorkoutWithExercise: (Exercise) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val weightUnit = uiState.weightUnit
    var selectedTimeframeName by rememberSaveable { mutableStateOf(ProgressTimeframe.WEEK.name) }
    var selectedMuscleName by rememberSaveable { mutableStateOf<String?>(null) }
    var detailExercise by remember { mutableStateOf<Exercise?>(null) }

    val selectedTimeframe = remember(selectedTimeframeName) {
        ProgressTimeframe.entries.firstOrNull { it.name == selectedTimeframeName }
            ?: ProgressTimeframe.WEEK
    }
    val selectedMuscle = remember(selectedMuscleName) {
        selectedMuscleName?.let { name ->
            MuscleGroup.entries.firstOrNull { it.name == name }
        }
    }

    val exerciseById = remember(uiState.exercises) {
        uiState.exercises.associateBy { it.id }
    }
    val nowMs = remember(uiState.allSets, uiState.completedWorkouts, selectedTimeframe) {
        System.currentTimeMillis()
    }
    val cutoffMs = nowMs - selectedTimeframe.days * PROGRESS_DAY_MS

    val filteredSets = remember(uiState.allSets, cutoffMs) {
        uiState.allSets.filter { it.performedAtEpochMs >= cutoffMs }
    }
    val filteredWorkouts = remember(uiState.completedWorkouts, cutoffMs) {
        uiState.completedWorkouts.filter { workout ->
            val timestamp = workout.session.endedAtEpochMs ?: workout.session.startedAtEpochMs
            timestamp >= cutoffMs
        }
    }

    if (selectedMuscle == null) {
        ProgressOverviewContent(
            uiState = uiState,
            selectedTimeframe = selectedTimeframe,
            onSelectTimeframe = { selectedTimeframeName = it.name },
            filteredSets = filteredSets,
            filteredWorkouts = filteredWorkouts,
            exerciseById = exerciseById,
            nowMs = nowMs,
            onSelectMuscle = { selectedMuscleName = it.name },
            modifier = modifier
        )
    } else {
        BackHandler {
            selectedMuscleName = null
        }
        MuscleGroupDrillDownContent(
            muscle = selectedMuscle,
            weightUnit = weightUnit,
            selectedTimeframe = selectedTimeframe,
            onSelectTimeframe = { selectedTimeframeName = it.name },
            onBack = { selectedMuscleName = null },
            filteredSets = filteredSets,
            exerciseById = exerciseById,
            onExerciseClick = { exercise -> detailExercise = exercise },
            modifier = modifier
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
            initialTab = ExerciseDetailTab.STATS,
            siblingVariations = siblings,
            onSelectVariation = { detailExercise = it },
            primaryActionLabel = "Start Quick Workout with This Exercise",
            onPrimaryAction = {
                detailExercise = null
                onStartWorkoutWithExercise(exercise)
            },
            onDismiss = { detailExercise = null }
        )
    }
}

@Composable
private fun ProgressOverviewContent(
    uiState: LiftIqUiState,
    selectedTimeframe: ProgressTimeframe,
    onSelectTimeframe: (ProgressTimeframe) -> Unit,
    filteredSets: List<WorkoutSet>,
    filteredWorkouts: List<CompletedWorkout>,
    exerciseById: Map<String, Exercise>,
    nowMs: Long,
    onSelectMuscle: (MuscleGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    val weightUnit = uiState.weightUnit
    val threshold = uiState.effectiveWeeklyJunkThreshold
    val totalVolumeKg = remember(filteredSets) {
        filteredSets.sumOf { it.weightKg * it.reps }
    }
    val distributionBuckets = remember(filteredSets, selectedTimeframe, nowMs) {
        buildDistributionBuckets(
            sets = filteredSets,
            timeframe = selectedTimeframe,
            nowMs = nowMs
        )
    }
    val muscleSummaries = remember(filteredSets, exerciseById) {
        val groupedByMuscle = filteredSets.groupBy { exerciseById[it.exerciseId]?.muscleGroup }
        MuscleGroup.entries
            .map { muscle ->
                val sets = groupedByMuscle[muscle].orEmpty()
                val byExercise = sets.groupBy { it.exerciseId }
                val topEntry = byExercise.entries.maxWithOrNull(
                    compareBy<Map.Entry<String, List<WorkoutSet>>>(
                        { it.value.size },
                        { entry -> entry.value.sumOf { it.weightKg * it.reps } }
                    )
                )
                val topExerciseName = topEntry?.key?.let { exId ->
                    exerciseById[exId]?.name
                }
                MuscleSummaryRow(
                    muscle = muscle,
                    setCount = sets.size,
                    volumeKg = sets.sumOf { it.weightKg * it.reps },
                    distinctMoves = byExercise.size,
                    topExerciseName = topExerciseName,
                    topExerciseSetCount = topEntry?.value?.size ?: 0
                )
            }
            .sortedWith(
                compareByDescending<MuscleSummaryRow> { it.setCount }
                    .thenBy { it.muscle.ordinal }
            )
    }
    val maxMuscleSets = remember(muscleSummaries) {
        muscleSummaries.maxOfOrNull { it.setCount } ?: 0
    }
    val overLimitGroups = remember(muscleSummaries, selectedTimeframe, threshold) {
        if (selectedTimeframe != ProgressTimeframe.WEEK) {
            emptyList()
        } else {
            muscleSummaries
                .filter { it.setCount > threshold }
                .map { it.muscle }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "progress_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Progress",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusPill(
                    label = "Tap muscle to inspect",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "progress_timeframe") {
            TimeframeSegmentedSelector(
                selected = selectedTimeframe,
                onSelect = onSelectTimeframe
            )
        }

        item(key = "progress_metrics") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "Working Sets",
                    value = filteredSets.size.toString(),
                    icon = Icons.Rounded.Layers,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Workouts",
                    value = filteredWorkouts.size.toString(),
                    icon = Icons.Rounded.CalendarToday,
                    accentColor = MaterialTheme.readinessColors.optimal,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Volume",
                    value = formatCompactVolume(totalVolumeKg, weightUnit),
                    icon = Icons.Rounded.FitnessCenter,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "progress_distribution_card") {
            LiftCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionLabel(
                        text = "${selectedTimeframe.label}ly sets",
                        trailing = if (selectedTimeframe == ProgressTimeframe.WEEK) {
                            { ReadinessBadge(state = uiState.recommendation.readinessState) }
                        } else {
                            null
                        }
                    )

                    Text(
                        text = when (selectedTimeframe) {
                            ProgressTimeframe.WEEK -> {
                                if (uiState.recommendation.readinessState == ReadinessState.FATIGUED) {
                                    "Last 7 days · ${uiState.trainingGoal.shortLabel} goal · Lowered $threshold sets/wk cap while fatigued"
                                } else {
                                    "Last 7 days · ${uiState.trainingGoal.shortLabel} goal · $threshold sets/wk cap"
                                }
                            }
                            ProgressTimeframe.MONTH -> "Last 30 days · 4 weekly buckets"
                            ProgressTimeframe.QUARTER -> "Last 90 days · 3 monthly buckets"
                            ProgressTimeframe.YEAR -> "Last 365 days · 4 quarterly buckets"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    PeriodDistributionBarChart(buckets = distributionBuckets)
                }
            }
        }

        if (overLimitGroups.isNotEmpty()) {
            item(key = "progress_junk_volume_alert") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.readinessColors.fatiguedContainer,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.readinessColors.fatigued.copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.readinessColors.fatigued,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(18.dp)
                        )
                        Text(
                            text = "Above $threshold weekly sets: ${overLimitGroups.joinToString(", ") { it.displayName }}. Monitor recovery before adding more volume.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.readinessColors.onFatiguedContainer
                        )
                    }
                }
            }
        }

        item(key = "progress_muscle_section_label") {
            SectionLabel(
                text = "Sets by muscle group",
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        items(
            items = muscleSummaries,
            key = { "muscle_${it.muscle.name}" }
        ) { summary ->
            val denominator = if (selectedTimeframe == ProgressTimeframe.WEEK) {
                threshold.coerceAtLeast(1)
            } else {
                maxMuscleSets.coerceAtLeast(1)
            }
            val barFraction = (summary.setCount.toFloat() / denominator.toFloat()).coerceIn(0f, 1f)
            val barColor = when {
                summary.setCount == 0 -> MaterialTheme.colorScheme.surfaceContainerHighest
                selectedTimeframe == ProgressTimeframe.WEEK && summary.setCount > threshold ->
                    MaterialTheme.readinessColors.fatigued
                selectedTimeframe == ProgressTimeframe.WEEK && summary.setCount >= threshold - 2 ->
                    MaterialTheme.readinessColors.moderate
                else -> MaterialTheme.colorScheme.primary
            }

            LiftCard(
                onClick = { onSelectMuscle(summary.muscle) },
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = summary.muscle.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                StatusPill(
                                    label = "${summary.distinctMoves} ${if (summary.distinctMoves == 1) "move" else "moves"}",
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (summary.topExerciseName != null) {
                                    val unit = if (summary.topExerciseSetCount == 1) "set" else "sets"
                                    "${summary.topExerciseName} · ${summary.topExerciseSetCount} $unit"
                                } else {
                                    "No sets logged"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${summary.setCount} ${if (summary.setCount == 1) "set" else "sets"}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = if (summary.setCount > 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Text(
                                    text = "${formatCompactVolume(summary.volumeKg, weightUnit)} vol",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Inspect ${summary.muscle.displayName}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    HorizontalProgressTrack(
                        fraction = barFraction,
                        fillColor = barColor
                    )
                }
            }
        }

        item(key = "progress_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuscleGroupDrillDownContent(
    muscle: MuscleGroup,
    weightUnit: WeightUnit,
    selectedTimeframe: ProgressTimeframe,
    onSelectTimeframe: (ProgressTimeframe) -> Unit,
    onBack: () -> Unit,
    filteredSets: List<WorkoutSet>,
    exerciseById: Map<String, Exercise>,
    onExerciseClick: (Exercise) -> Unit,
    modifier: Modifier = Modifier
) {
    val exerciseBreakdowns = remember(filteredSets, exerciseById, muscle) {
        val muscleSets = filteredSets.filter { set ->
            exerciseById[set.exerciseId]?.muscleGroup == muscle
        }
        val totalSets = muscleSets.size
        muscleSets
            .groupBy { it.exerciseId }
            .mapNotNull { (exerciseId, sets) ->
                val exercise = exerciseById[exerciseId] ?: return@mapNotNull null
                val bestSet = sets.maxWithOrNull(
                    compareBy<WorkoutSet>(
                        { it.estimatedOneRepMax },
                        { it.weightKg },
                        { it.reps }
                    )
                ) ?: return@mapNotNull null
                val bestE1rm = sets.maxOfOrNull { it.estimatedOneRepMax } ?: 0.0
                val volumeKg = sets.sumOf { it.weightKg * it.reps }
                val shareFraction = if (totalSets > 0) {
                    sets.size.toFloat() / totalSets.toFloat()
                } else {
                    0f
                }
                ExerciseBreakdownItem(
                    exercise = exercise,
                    setCount = sets.size,
                    sessionCount = sets.map { it.sessionId }.distinct().size,
                    volumeKg = volumeKg,
                    shareFraction = shareFraction,
                    sharePercent = (shareFraction * 100f).roundToInt(),
                    bestSet = bestSet,
                    bestE1rm = bestE1rm
                )
            }
            .sortedWith(
                compareByDescending<ExerciseBreakdownItem> { it.setCount }
                    .thenByDescending { it.volumeKg }
                    .thenBy { it.exercise.name }
            )
    }
    val totalMuscleSets = remember(exerciseBreakdowns) {
        exerciseBreakdowns.sumOf { it.setCount }
    }
    val totalMuscleVolumeKg = remember(exerciseBreakdowns) {
        exerciseBreakdowns.sumOf { it.volumeKg }
    }
    val distinctPatterns = remember(exerciseBreakdowns) {
        exerciseBreakdowns
            .map { it.exercise.movementPattern }
            .filter { it != MovementPattern.OTHER }
            .distinct()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "drilldown_topbar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onBack,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to all muscles",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "All Muscles",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "${muscle.displayName} Breakdown",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        item(key = "drilldown_timeframe") {
            TimeframeSegmentedSelector(
                selected = selectedTimeframe,
                onSelect = onSelectTimeframe
            )
        }

        item(key = "drilldown_summary_card") {
            LiftCard(
                highlighted = true,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = muscle.displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(
                            label = "Last ${selectedTimeframe.days}d",
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        SummaryStat(
                            label = "Working sets",
                            value = totalMuscleSets.toString()
                        )
                        SummaryStat(
                            label = "Volume",
                            value = formatCompactVolume(totalMuscleVolumeKg, weightUnit)
                        )
                        SummaryStat(
                            label = "Exercises",
                            value = exerciseBreakdowns.size.toString()
                        )
                    }

                    if (distinctPatterns.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            distinctPatterns.forEach { pattern ->
                                MovementTag(pattern = pattern)
                            }
                        }
                    }
                }
            }
        }

        if (exerciseBreakdowns.isEmpty()) {
            item(key = "drilldown_empty") {
                LiftCard(contentPadding = PaddingValues(26.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "No ${muscle.displayName} sets logged",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Try switching to a wider timeframe to inspect earlier ${muscle.displayName.lowercase(Locale.getDefault())} sessions and 1RM trends.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (selectedTimeframe != ProgressTimeframe.YEAR) {
                            OutlinedButton(
                                onClick = { onSelectTimeframe(ProgressTimeframe.YEAR) },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "View Year",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "drilldown_exercises_label") {
                SectionLabel(text = "Exercises (${exerciseBreakdowns.size})")
            }

            items(
                items = exerciseBreakdowns,
                key = { "exercise_${it.exercise.id}" }
            ) { item ->
                LiftCard(
                    onClick = { onExerciseClick(item.exercise) },
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExerciseIconThumb(
                                exercise = item.exercise,
                                size = 40.dp,
                                cornerRadius = 10.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = item.exercise.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sessionNoun = if (item.sessionCount == 1) "session" else "sessions"
                                Text(
                                    text = "${item.exercise.movementPattern.displayName} · ${item.sessionCount} $sessionNoun",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                val setNoun = if (item.setCount == 1) "set" else "sets"
                                Text(
                                    text = "${item.setCount} $setNoun",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${item.sharePercent}% of ${muscle.displayName}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalProgressTrack(
                            fraction = item.shareFraction.coerceIn(0f, 1f),
                            fillColor = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                    text = "Best: ${formatWeightWithUnit(item.bestSet.weightKg, weightUnit)} × ${item.bestSet.reps}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (item.bestE1rm > 0.0) {
                                        "e1RM: ${formatWeightWithUnit(item.bestE1rm, weightUnit)}"
                                    } else {
                                        "e1RM: —"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = "1RM & History ›",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item(key = "drilldown_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TimeframeSegmentedSelector(
    selected: ProgressTimeframe,
    onSelect: (ProgressTimeframe) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        val entries = ProgressTimeframe.entries
        val selectedIndex = entries.indexOf(selected).coerceAtLeast(0)
        val segmentSpacing = 4.dp

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            val count = entries.size.coerceAtLeast(1)
            val segmentWidth = ((maxWidth - segmentSpacing * (count - 1)) / count).coerceAtLeast(0.dp)
            val indicatorOffset by animateDpAsState(
                targetValue = (segmentWidth + segmentSpacing) * selectedIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "timeframe_indicator_offset"
            )

            Box(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.matchParentSize()) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                            .width(segmentWidth)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(segmentSpacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    entries.forEach { timeframe ->
                        val isSelected = timeframe == selected
                        val textColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(
                                durationMillis = 180,
                                easing = FastOutSlowInEasing
                            ),
                            label = "timeframe_text_color_${timeframe.name}"
                        )
                        Surface(
                            onClick = { onSelect(timeframe) },
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .semantics {
                                    role = Role.Tab
                                    this.selected = isSelected
                                }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = timeframe.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = textColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodDistributionBarChart(
    buckets: List<DistributionBucket>,
    modifier: Modifier = Modifier
) {
    val maxCount = (buckets.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    val chartDescription = remember(buckets) {
        buckets.joinToString(", ") { "${it.label}: ${it.count} sets" }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "Set distribution bar chart. $chartDescription"
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        buckets.forEachIndexed { index, bucket ->
            key(index) {
                val targetHeightFraction = if (bucket.count == 0) {
                    0.06f
                } else {
                    (bucket.count.toFloat() / maxCount.toFloat()).coerceIn(0.10f, 1f)
                }
                val animatedHeightFraction by animateFloatAsState(
                    targetValue = targetHeightFraction,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                    label = "period_bar_height_$index"
                )
                val animatedBarColor by animateColorAsState(
                    targetValue = if (bucket.count > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
                    label = "period_bar_color_$index"
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = bucket.count.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = if (bucket.count > 0) FontWeight.Bold else FontWeight.Medium,
                        color = if (bucket.count > 0) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(108.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.58f)
                                .fillMaxHeight(animatedHeightFraction.coerceIn(0.01f, 1f))
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 8.dp,
                                        topEnd = 8.dp,
                                        bottomStart = 4.dp,
                                        bottomEnd = 4.dp
                                    )
                                )
                                .background(animatedBarColor)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun HorizontalProgressTrack(
    fraction: Float,
    fillColor: Color,
    modifier: Modifier = Modifier
) {
    val targetFraction = if (fraction > 0f) fraction.coerceIn(0.03f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "muscle_progress_fraction"
    )
    val animatedFillColor by animateColorAsState(
        targetValue = fillColor,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "muscle_progress_color"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        if (animatedFraction > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(animatedFillColor)
            )
        }
    }
}

@Composable
private fun SummaryStat(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private data class DistributionBucket(
    val label: String,
    val count: Int
)

private data class MuscleSummaryRow(
    val muscle: MuscleGroup,
    val setCount: Int,
    val volumeKg: Double,
    val distinctMoves: Int,
    val topExerciseName: String?,
    val topExerciseSetCount: Int
)

private data class ExerciseBreakdownItem(
    val exercise: Exercise,
    val setCount: Int,
    val sessionCount: Int,
    val volumeKg: Double,
    val shareFraction: Float,
    val sharePercent: Int,
    val bestSet: WorkoutSet,
    val bestE1rm: Double
)

private fun buildDistributionBuckets(
    sets: List<WorkoutSet>,
    timeframe: ProgressTimeframe,
    nowMs: Long
): List<DistributionBucket> {
    val zone = ZoneId.systemDefault()
    val locale = Locale.getDefault()
    return when (timeframe) {
        ProgressTimeframe.WEEK -> {
            val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
            val startDay = today.minusDays(6)
            val counts = IntArray(7)
            sets.forEach { set ->
                val setDate: LocalDate = Instant.ofEpochMilli(set.performedAtEpochMs)
                    .atZone(zone)
                    .toLocalDate()
                val index = ChronoUnit.DAYS.between(startDay, setDate).toInt().coerceIn(0, 6)
                counts[index]++
            }
            (0..6).map { offset ->
                val day = startDay.plusDays(offset.toLong())
                DistributionBucket(
                    label = day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                    count = counts[offset]
                )
            }
        }
        ProgressTimeframe.MONTH -> {
            val counts = IntArray(4)
            val weekMs = 7L * PROGRESS_DAY_MS
            sets.forEach { set ->
                val ageMs = (nowMs - set.performedAtEpochMs).coerceAtLeast(0L)
                val index = when {
                    ageMs < weekMs -> 3
                    ageMs < 2L * weekMs -> 2
                    ageMs < 3L * weekMs -> 1
                    else -> 0
                }
                counts[index]++
            }
            (0..3).map { index ->
                DistributionBucket(
                    label = "Wk ${index + 1}",
                    count = counts[index]
                )
            }
        }
        ProgressTimeframe.QUARTER -> {
            val currentMonth = YearMonth.from(Instant.ofEpochMilli(nowMs).atZone(zone))
            val startMonth = currentMonth.minusMonths(2)
            val counts = IntArray(3)
            sets.forEach { set ->
                val setMonth = YearMonth.from(
                    Instant.ofEpochMilli(set.performedAtEpochMs).atZone(zone)
                )
                val monthsAgo = (currentMonth.year - setMonth.year) * 12 +
                    (currentMonth.monthValue - setMonth.monthValue)
                val index = (2 - monthsAgo).coerceIn(0, 2)
                counts[index]++
            }
            (0..2).map { offset ->
                val month = startMonth.plusMonths(offset.toLong())
                DistributionBucket(
                    label = month.month.getDisplayName(TextStyle.SHORT, locale),
                    count = counts[offset]
                )
            }
        }
        ProgressTimeframe.YEAR -> {
            val counts = IntArray(4)
            val quarterSpanMs = (365L * PROGRESS_DAY_MS) / 4L
            sets.forEach { set ->
                val ageMs = (nowMs - set.performedAtEpochMs).coerceAtLeast(0L)
                val index = (3 - (ageMs / quarterSpanMs).toInt()).coerceIn(0, 3)
                counts[index]++
            }
            (0..3).map { index ->
                DistributionBucket(
                    label = "Q${index + 1}",
                    count = counts[index]
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProgressScreenPreview() {
    val now = System.currentTimeMillis()
    val sampleSets = listOf(
        WorkoutSet("1", "s1", "bench_press", 75.0, 10, 8.0, now - 5L * PROGRESS_DAY_MS),
        WorkoutSet("2", "s1", "bench_press", 80.0, 8, 8.5, now - 5L * PROGRESS_DAY_MS + 120_000L),
        WorkoutSet("3", "s2", "bench_press", 82.5, 8, 8.5, now - 2L * PROGRESS_DAY_MS),
        WorkoutSet("4", "s2", "overhead_press", 50.0, 8, 8.0, now - 2L * PROGRESS_DAY_MS + 300_000L),
        WorkoutSet("5", "s3", "barbell_row", 70.0, 10, 8.0, now - PROGRESS_DAY_MS)
    )
    LiftIqTheme {
        Surface(color = Color.Black) {
            ProgressScreen(
                uiState = LiftIqUiState(
                    exercises = StarterExercises.all,
                    allSets = sampleSets,
                    completedWorkouts = listOf(
                        CompletedWorkout(
                            session = WorkoutSession("s1", "Push A", now - 5L * PROGRESS_DAY_MS, now - 5L * PROGRESS_DAY_MS + 2_700_000L),
                            sets = sampleSets.take(2)
                        ),
                        CompletedWorkout(
                            session = WorkoutSession("s2", "Push B", now - 2L * PROGRESS_DAY_MS, now - 2L * PROGRESS_DAY_MS + 2_400_000L),
                            sets = sampleSets.subList(2, 4)
                        ),
                        CompletedWorkout(
                            session = WorkoutSession("s3", "Pull A", now - PROGRESS_DAY_MS, now - PROGRESS_DAY_MS + 2_100_000L),
                            sets = sampleSets.takeLast(1)
                        )
                    ),
                    recommendation = ExerciseRecommendation(
                        suggestedWeightKg = 82.5,
                        suggestedReps = 9,
                        isJunkVolumeWarning = false,
                        readinessState = ReadinessState.OPTIMAL,
                        rationale = ""
                    )
                )
            )
        }
    }
}
