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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.healthapp.liftiq.domain.catalog.StarterExercises
import com.healthapp.liftiq.domain.model.ExerciseRecommendation
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.ReadinessState
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.ui.components.E1rmLineChart
import com.healthapp.liftiq.ui.components.ExerciseSelectorDropdown
import com.healthapp.liftiq.ui.components.LiftCard
import com.healthapp.liftiq.ui.components.MetricTile
import com.healthapp.liftiq.ui.components.ReadinessBadge
import com.healthapp.liftiq.ui.components.SectionLabel
import com.healthapp.liftiq.ui.components.WeeklyVolumeBarChart
import com.healthapp.liftiq.ui.components.formatWeightKg
import com.healthapp.liftiq.ui.theme.LiftIqTheme
import com.healthapp.liftiq.ui.theme.readinessColors
import com.healthapp.liftiq.ui.viewmodel.LiftIqUiState

@Composable
fun ProgressScreen(
    uiState: LiftIqUiState,
    onSelectExercise: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val history = uiState.selectedExerciseHistory
    val sortedHistory = remember(history) {
        history
            .filter { it.estimatedOneRepMax.isFinite() }
            .sortedBy { it.performedAtEpochMs }
    }
    val latestE1rm = sortedHistory.lastOrNull()?.estimatedOneRepMax
    val bestE1rm = sortedHistory.maxOfOrNull { it.estimatedOneRepMax }
    val threshold = uiState.effectiveWeeklyJunkThreshold

    val overLimitGroups = remember(uiState.weeklySetsByMuscleGroup, threshold) {
        MuscleGroup.entries.filter { (uiState.weeklySetsByMuscleGroup[it] ?: 0) > threshold }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "progress_exercise_selector") {
            ExerciseSelectorDropdown(
                exercises = uiState.exercises,
                selectedExercise = uiState.selectedExercise,
                onSelectExercise = onSelectExercise,
                label = "Progress Exercise"
            )
        }

        item(key = "e1rm_card") {
            LiftCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SectionLabel(text = "Estimated 1RM progression")
                        Text(
                            text = uiState.selectedExercise?.name?.let { "$it · Epley formula (kg)" }
                                ?: "Select an exercise to view trend",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricTile(
                            label = "Latest",
                            value = latestE1rm?.let { "${formatWeightKg(it)} kg" } ?: "—",
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Best",
                            value = bestE1rm?.let { "${formatWeightKg(it)} kg" } ?: "—",
                            icon = Icons.Rounded.EmojiEvents,
                            accentColor = MaterialTheme.readinessColors.optimal,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Sets",
                            value = history.size.toString(),
                            icon = Icons.Rounded.Repeat,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    E1rmLineChart(sets = sortedHistory)
                }
            }
        }

        item(key = "weekly_volume_card") {
            LiftCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionLabel(
                        text = "Weekly working sets",
                        trailing = { ReadinessBadge(state = uiState.recommendation.readinessState) }
                    )

                    Text(
                        text = if (uiState.recommendation.readinessState == ReadinessState.FATIGUED) {
                            "Last 7 days · Lowered $threshold-set limit while fatigued"
                        } else {
                            "Last 7 days · $threshold-set junk-volume threshold"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    WeeklyVolumeBarChart(
                        weeklySetsByMuscleGroup = uiState.weeklySetsByMuscleGroup,
                        threshold = threshold
                    )

                    if (overLimitGroups.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.readinessColors.fatiguedContainer,
                            border = BorderStroke(1.dp, MaterialTheme.readinessColors.fatigued.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "Above $threshold weekly sets: ${overLimitGroups.joinToString(", ") { it.displayName }}. Monitor recovery before adding more volume.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.readinessColors.onFatiguedContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProgressScreenPreview() {
    LiftIqTheme {
        Surface(color = Color.Black) {
            ProgressScreen(
                uiState = LiftIqUiState(
                    exercises = StarterExercises.all,
                    selectedExerciseId = "bench_press",
                    selectedExercise = StarterExercises.all.first(),
                    selectedExerciseHistory = listOf(
                        WorkoutSet("1", "s1", "bench_press", 70.0, 10, 8.0, 1_700_000_000_000L),
                        WorkoutSet("2", "s2", "bench_press", 72.5, 10, 8.0, 1_700_259_200_000L),
                        WorkoutSet("3", "s3", "bench_press", 75.0, 9, 8.5, 1_700_518_400_000L),
                        WorkoutSet("4", "s4", "bench_press", 80.0, 8, 8.5, 1_700_777_600_000L)
                    ),
                    weeklySetsByMuscleGroup = mapOf(
                        MuscleGroup.CHEST to 18,
                        MuscleGroup.BACK to 14,
                        MuscleGroup.LEGS to 10,
                        MuscleGroup.SHOULDERS to 12,
                        MuscleGroup.ARMS to 8,
                        MuscleGroup.CORE to 4
                    ),
                    recommendation = ExerciseRecommendation(
                        suggestedWeightKg = 80.0,
                        suggestedReps = 9,
                        isJunkVolumeWarning = true,
                        readinessState = ReadinessState.MODERATE,
                        rationale = ""
                    )
                ),
                onSelectExercise = {}
            )
        }
    }
}
