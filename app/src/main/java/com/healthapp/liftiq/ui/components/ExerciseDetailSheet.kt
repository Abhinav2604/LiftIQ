package com.healthapp.liftiq.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.healthapp.liftiq.domain.model.CompletedWorkout
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.domain.model.WorkoutSet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExerciseDetailTab(val label: String) {
    HOW_TO("How to do it"),
    HISTORY("History"),
    STATS("1RM & Stats")
}

private data class ExerciseHistorySession(
    val sessionId: String,
    val title: String,
    val timestampMs: Long,
    val formattedDate: String,
    val bestE1rm: Double,
    val sets: List<WorkoutSet>
)

/**
 * Returns the parent exercise (if present) followed by all sibling variations sharing the same
 * [Exercise.baseExerciseId], preserving catalog order.
 */
fun siblingVariationsFor(
    exercise: Exercise,
    allExercises: List<Exercise>
): List<Exercise> {
    val baseId = exercise.baseExerciseId
    val parent = allExercises.firstOrNull { it.id == baseId }
    val variants = allExercises.filter { it.parentExerciseId == baseId }
    return buildList {
        if (parent != null) add(parent)
        variants.forEach { variant ->
            if (variant.id != parent?.id) add(variant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailSheet(
    exercise: Exercise,
    allSets: List<WorkoutSet>,
    completedWorkouts: List<CompletedWorkout>,
    weightUnit: WeightUnit = WeightUnit.KG,
    initialTab: ExerciseDetailTab = ExerciseDetailTab.HOW_TO,
    siblingVariations: List<Exercise> = emptyList(),
    onSelectVariation: ((Exercise) -> Unit)? = null,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by rememberSaveable(exercise.baseExerciseId, initialTab) {
        mutableStateOf(initialTab)
    }

    val exerciseSets = remember(exercise.id, allSets, completedWorkouts) {
        val fromAll = allSets.filter { it.exerciseId == exercise.id }
        val fromCompleted = completedWorkouts.flatMap { workout ->
            workout.sets.filter { it.exerciseId == exercise.id }
        }
        (fromAll + fromCompleted)
            .distinctBy { it.id }
            .sortedWith(compareBy<WorkoutSet> { it.performedAtEpochMs }.thenBy { it.id })
    }

    val historySessions = remember(exerciseSets, completedWorkouts) {
        val workoutsBySessionId = completedWorkouts.associateBy { it.session.id }
        val dateFormatter = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())

        exerciseSets
            .groupBy { it.sessionId }
            .map { (sessionId, sessionSets) ->
                val sortedSets = sessionSets.sortedWith(
                    compareBy<WorkoutSet> { it.performedAtEpochMs }.thenBy { it.id }
                )
                val matchedWorkout = workoutsBySessionId[sessionId]
                val title = matchedWorkout?.session?.title
                    ?.takeIf { it.isNotBlank() }
                    ?: "Workout Session"
                val timestampMs = matchedWorkout?.session?.endedAtEpochMs
                    ?: matchedWorkout?.session?.startedAtEpochMs
                    ?: sortedSets.maxOf { it.performedAtEpochMs }
                val bestE1rm = sortedSets
                    .map { it.estimatedOneRepMax }
                    .filter { it.isFinite() && it > 0.0 }
                    .maxOrNull() ?: 0.0

                ExerciseHistorySession(
                    sessionId = sessionId,
                    title = title,
                    timestampMs = timestampMs,
                    formattedDate = dateFormatter.format(Date(timestampMs)),
                    bestE1rm = bestE1rm,
                    sets = sortedSets
                )
            }
            .sortedByDescending { it.timestampMs }
    }

    val bestE1rm = remember(exerciseSets) {
        exerciseSets
            .map { it.estimatedOneRepMax }
            .filter { it.isFinite() && it > 0.0 }
            .maxOrNull() ?: 0.0
    }
    val heaviestWeight = remember(exerciseSets) {
        exerciseSets
            .map { it.weightKg }
            .filter { it.isFinite() && it > 0.0 }
            .maxOrNull() ?: 0.0
    }
    val topSet = remember(exerciseSets) {
        exerciseSets
            .filter { it.weightKg.isFinite() && it.weightKg > 0.0 && it.reps > 0 }
            .maxByOrNull { it.estimatedOneRepMax }
    }

    val subtitle = remember(exercise) {
        listOf(
            exercise.muscleGroup.displayName,
            exercise.movementPattern.displayName,
            exercise.equipment
        ).filter { it.isNotBlank() }.joinToString(" · ")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExerciseIconThumb(
                        exercise = exercise,
                        size = 44.dp,
                        cornerRadius = 12.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close exercise details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (siblingVariations.size > 1 && onSelectVariation != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel(text = "Variations (${siblingVariations.size})")
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(siblingVariations, key = { it.id }) { variant ->
                                val isSelected = variant.id == exercise.id
                                val chipLabel = if (!variant.isVariation) {
                                    "Standard"
                                } else {
                                    variant.variationLabel?.takeIf { it.isNotBlank() } ?: variant.name
                                }
                                Surface(
                                    onClick = { if (!isSelected) onSelectVariation(variant) },
                                    modifier = Modifier.semantics { selected = isSelected },
                                    shape = CircleShape,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    )
                                ) {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                ExerciseDetailTabBar(
                    selectedTab = selectedTab,
                    historyCount = historySessions.size,
                    onSelectTab = { selectedTab = it }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (selectedTab) {
                    ExerciseDetailTab.HOW_TO -> ExerciseHowToTabContent(exercise = exercise)
                    ExerciseDetailTab.HISTORY -> ExerciseHistoryTabContent(
                        exerciseName = exercise.name,
                        sessions = historySessions,
                        weightUnit = weightUnit
                    )
                    ExerciseDetailTab.STATS -> ExerciseStatsTabContent(
                        exerciseSets = exerciseSets,
                        bestE1rm = bestE1rm,
                        heaviestWeight = heaviestWeight,
                        topSet = topSet,
                        weightUnit = weightUnit
                    )
                }
            }

            if (primaryActionLabel != null && onPrimaryAction != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = onPrimaryAction,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        Text(
                            text = primaryActionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ExerciseDetailTabBar(
    selectedTab: ExerciseDetailTab,
    historyCount: Int,
    onSelectTab: (ExerciseDetailTab) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExerciseDetailTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val tabLabel = if (tab == ExerciseDetailTab.HISTORY) {
                    "${tab.label} ($historyCount)"
                } else {
                    tab.label
                }
                Surface(
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier
                        .weight(1f)
                        .semantics { selected = isSelected },
                    shape = CircleShape,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Transparent
                    }
                ) {
                    Text(
                        text = tabLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseHowToTabContent(exercise: Exercise) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ExerciseHeroArtwork(
            exercise = exercise,
            modifier = Modifier.fillMaxWidth(),
            height = 200.dp
        )

        LiftCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(text = "Target muscles")
                if (exercise.primaryTargets.isNotEmpty() || exercise.secondaryTargets.isNotEmpty()) {
                    TargetMuscles(
                        primary = exercise.primaryTargets,
                        secondary = exercise.secondaryTargets
                    )
                } else {
                    Text(
                        text = "${exercise.muscleGroup.displayName} (no specific sub-targets listed)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (exercise.emphasis.isNotBlank()) {
                    if (exercise.isVariation) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "VARIATION FOCUS",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = exercise.emphasis,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else {
                        Text(
                            text = exercise.emphasis,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        LiftCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(text = "Form cues")
                if (exercise.instructions.isEmpty()) {
                    Text(
                        text = if (exercise.isCustom) {
                            "No form cues saved for this custom exercise yet."
                        } else {
                            "No step-by-step form cues available for this exercise yet."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    exercise.instructions.forEachIndexed { index, step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "${index + 1}.",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.widthIn(min = 20.dp)
                            )
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseHistoryTabContent(
    exerciseName: String,
    sessions: List<ExerciseHistorySession>,
    weightUnit: WeightUnit = WeightUnit.KG
) {
    if (sessions.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            LiftCard(contentPadding = PaddingValues(24.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = "No history yet",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Log a set of $exerciseName to see past sessions and set history here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(sessions, key = { it.sessionId }) { session ->
            LiftCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = session.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = session.formattedDate,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (session.bestE1rm > 0.0) {
                            StatusPill(
                                label = "e1RM ${formatWeightWithUnit(session.bestE1rm, weightUnit)}",
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        session.sets.forEachIndexed { index, set ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Set ${index + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Text(
                                    text = "${formatWeightWithUnit(set.weightKg, weightUnit)} × ${set.reps}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1.4f)
                                )
                                Text(
                                    text = if (set.rpe.isFinite() && set.rpe > 0.0) {
                                        "RPE ${formatOneDecimal(set.rpe)}"
                                    } else {
                                        "—"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.9f)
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
private fun ExerciseStatsTabContent(
    exerciseSets: List<WorkoutSet>,
    bestE1rm: Double,
    heaviestWeight: Double,
    topSet: WorkoutSet?,
    weightUnit: WeightUnit = WeightUnit.KG
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricTile(
                label = "Best e1RM",
                value = if (bestE1rm > 0.0) formatWeightWithUnit(bestE1rm, weightUnit) else "—",
                icon = Icons.Rounded.EmojiEvents,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Heaviest",
                value = if (heaviestWeight > 0.0) formatWeightWithUnit(heaviestWeight, weightUnit) else "—",
                icon = Icons.Rounded.FitnessCenter,
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Total Sets",
                value = exerciseSets.size.toString(),
                icon = Icons.Rounded.FormatListNumbered,
                accentColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f)
            )
        }

        LiftCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Estimated 1RM progression",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (topSet != null) {
                        Text(
                            text = "Top set: ${formatWeightWithUnit(topSet.weightKg, weightUnit)} × ${topSet.reps}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                E1rmLineChart(
                    sets = exerciseSets,
                    weightUnit = weightUnit
                )
            }
        }
    }
}
