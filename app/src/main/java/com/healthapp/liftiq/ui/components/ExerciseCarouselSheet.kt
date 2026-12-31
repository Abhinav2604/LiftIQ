package com.healthapp.liftiq.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.healthapp.liftiq.domain.model.CompletedWorkout
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.ui.theme.readinessColors

enum class ExercisePickerMode { EXPLORE, PICK_FOR_WORKOUT, PICK_FOR_ROUTINE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseCarouselSheet(
    mode: ExercisePickerMode,
    exercises: List<Exercise>,
    lastSessionSetsByExercise: Map<String, List<WorkoutSet>>,
    allSets: List<WorkoutSet>,
    completedWorkouts: List<CompletedWorkout>,
    alreadyAddedIds: Set<String> = emptySet(),
    overlapWarnings: Map<String, String> = emptyMap(),
    onPickExercise: (Exercise) -> Unit,
    onStartQuickWorkoutWithExercise: ((Exercise) -> Unit)? = null,
    onCreateCustomExercise: (CustomExerciseDraft, onCreated: (Exercise) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedMuscleGroup by rememberSaveable { mutableStateOf<MuscleGroup?>(null) }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var detailExercise by remember { mutableStateOf<Exercise?>(null) }

    val queryFiltered = remember(exercises, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            exercises
        } else {
            exercises.filter { exercise ->
                exercise.name.contains(query, ignoreCase = true) ||
                    exercise.equipment.contains(query, ignoreCase = true) ||
                    exercise.muscleGroup.displayName.contains(query, ignoreCase = true) ||
                    exercise.movementPattern.displayName.contains(query, ignoreCase = true) ||
                    exercise.primaryTargets.any { it.displayName.contains(query, ignoreCase = true) } ||
                    exercise.secondaryTargets.any { it.displayName.contains(query, ignoreCase = true) }
            }
        }
    }

    val countsByMuscleGroup = remember(queryFiltered) {
        queryFiltered.groupingBy { it.muscleGroup }.eachCount()
    }

    val filteredExercises = remember(queryFiltered, selectedMuscleGroup) {
        if (selectedMuscleGroup == null) {
            queryFiltered
        } else {
            queryFiltered.filter { it.muscleGroup == selectedMuscleGroup }
        }
    }

    val quickPickExercises = remember(filteredExercises) {
        filteredExercises.take(10)
    }

    val sheetTitle = if (mode == ExercisePickerMode.EXPLORE) {
        "Explore Exercises"
    } else {
        "Add Exercise"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = sheetTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (mode == ExercisePickerMode.EXPLORE) {
                            Text(
                                text = "Tap any exercise for How-To, History & 1RM",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close exercise sheet",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search name, muscle, equipment") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "muscle_group_carousel") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "all") {
                            MuscleFilterCard(
                                label = "All",
                                count = queryFiltered.size,
                                isSelected = selectedMuscleGroup == null,
                                onClick = { selectedMuscleGroup = null }
                            )
                        }
                        items(MuscleGroup.entries, key = { it.name }) { group ->
                            MuscleFilterCard(
                                label = group.displayName,
                                count = countsByMuscleGroup[group] ?: 0,
                                isSelected = selectedMuscleGroup == group,
                                onClick = { selectedMuscleGroup = group }
                            )
                        }
                    }
                }

                if (quickPickExercises.isNotEmpty()) {
                    item(key = "quick_pick_carousel") {
                        Column(
                            modifier = Modifier.padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionLabel(
                                text = "Quick pick",
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(quickPickExercises, key = { "qp_${it.id}" }) { exercise ->
                                    QuickPickExerciseCard(
                                        exercise = exercise,
                                        lastSetSummary = formatLastSetSummary(
                                            lastSessionSetsByExercise[exercise.id]
                                        ),
                                        isAdded = exercise.id in alreadyAddedIds,
                                        onClick = {
                                            if (mode == ExercisePickerMode.EXPLORE) {
                                                detailExercise = exercise
                                            } else {
                                                onPickExercise(exercise)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "create_custom_button") {
                    OutlinedButton(
                        onClick = { showCreateDialog = true },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 2.dp)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Create custom exercise",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                item(key = "all_matching_header") {
                    SectionLabel(
                        text = "All matching (${filteredExercises.size})",
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(top = 4.dp)
                    )
                }

                if (filteredExercises.isEmpty()) {
                    item(key = "empty_matches") {
                        LiftCard(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "No matching exercises",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Try another keyword, switch muscle groups, or create a custom exercise.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredExercises, key = { it.id }) { exercise ->
                        ExerciseListRow(
                            exercise = exercise,
                            mode = mode,
                            lastSetSummary = formatLastSetSummary(
                                lastSessionSetsByExercise[exercise.id]
                            ),
                            isAdded = exercise.id in alreadyAddedIds,
                            overlapWarning = overlapWarnings[exercise.id],
                            onOpenDetail = { detailExercise = exercise },
                            onPick = { onPickExercise(exercise) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AddCustomExerciseDialog(
            initialName = searchQuery.trim(),
            initialMuscleGroup = selectedMuscleGroup ?: MuscleGroup.CHEST,
            onDismiss = { showCreateDialog = false },
            onConfirm = { draft ->
                showCreateDialog = false
                onCreateCustomExercise(draft) { created ->
                    if (mode != ExercisePickerMode.EXPLORE) {
                        onPickExercise(created)
                    } else {
                        detailExercise = created
                    }
                }
            }
        )
    }

    detailExercise?.let { selected ->
        ExerciseDetailSheet(
            exercise = selected,
            allSets = allSets,
            completedWorkouts = completedWorkouts,
            primaryActionLabel = when (mode) {
                ExercisePickerMode.EXPLORE -> if (onStartQuickWorkoutWithExercise != null) {
                    "Start Quick Workout with This Exercise"
                } else {
                    null
                }
                ExercisePickerMode.PICK_FOR_WORKOUT -> "+ Add to Workout"
                ExercisePickerMode.PICK_FOR_ROUTINE -> "+ Add to Routine"
            },
            onPrimaryAction = when (mode) {
                ExercisePickerMode.EXPLORE -> onStartQuickWorkoutWithExercise?.let { callback ->
                    {
                        detailExercise = null
                        callback(selected)
                    }
                }
                ExercisePickerMode.PICK_FOR_WORKOUT,
                ExercisePickerMode.PICK_FOR_ROUTINE -> {
                    {
                        detailExercise = null
                        onPickExercise(selected)
                    }
                }
            },
            onDismiss = { detailExercise = null }
        )
    }
}

@Composable
private fun MuscleFilterCard(
    label: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.semantics { selected = isSelected },
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = if (isSelected) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickPickExerciseCard(
    exercise: Exercise,
    lastSetSummary: String?,
    isAdded: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .width(172.dp)
            .heightIn(min = 184.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (isAdded) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ExerciseIconThumb(
                    exercise = exercise,
                    size = 72.dp,
                    cornerRadius = 16.dp,
                    modifier = Modifier.align(Alignment.Center)
                )
                if (isAdded) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Added",
                        tint = MaterialTheme.readinessColors.optimal,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                    )
                }
            }

            StatusPill(
                label = exercise.muscleGroup.displayName,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                contentColor = MaterialTheme.colorScheme.primary
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = lastSetSummary ?: exercise.movementPattern.displayName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (lastSetSummary != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseListRow(
    exercise: Exercise,
    mode: ExercisePickerMode,
    lastSetSummary: String?,
    isAdded: Boolean,
    overlapWarning: String?,
    onOpenDetail: () -> Unit,
    onPick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val amber = MaterialTheme.readinessColors.moderate
    val metadataText = remember(exercise.equipment, lastSetSummary) {
        buildList {
            if (exercise.equipment.isNotBlank()) add(exercise.equipment)
            if (lastSetSummary != null) add(lastSetSummary)
        }.joinToString(" · ")
    }

    LiftCard(
        modifier = modifier,
        onClick = onOpenDetail,
        highlighted = isAdded,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExerciseIconThumb(
                exercise = exercise,
                size = 48.dp,
                cornerRadius = 12.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isAdded && mode == ExercisePickerMode.EXPLORE) {
                        StatusPill(
                            label = "Added",
                            containerColor = MaterialTheme.readinessColors.optimalContainer,
                            contentColor = MaterialTheme.readinessColors.onOptimalContainer,
                            icon = Icons.Rounded.CheckCircle
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    MovementTag(pattern = exercise.movementPattern)
                    if (metadataText.isNotBlank()) {
                        Text(
                            text = metadataText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!overlapWarning.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = amber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = overlapWarning,
                            style = MaterialTheme.typography.bodySmall,
                            color = amber
                        )
                    }
                }
            }

            if (mode == ExercisePickerMode.EXPLORE) {
                Surface(
                    onClick = onOpenDetail,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "View ›",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            } else {
                Surface(
                    onClick = onPick,
                    shape = CircleShape,
                    color = if (isAdded) {
                        MaterialTheme.readinessColors.optimalContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    border = if (isAdded) {
                        BorderStroke(1.dp, MaterialTheme.readinessColors.optimal.copy(alpha = 0.35f))
                    } else {
                        null
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isAdded) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.readinessColors.optimal,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Added",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.readinessColors.onOptimalContainer
                            )
                        } else {
                            Text(
                                text = "+ Add",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatLastSetSummary(sets: List<WorkoutSet>?): String? {
    if (sets.isNullOrEmpty()) return null
    val bestWeighted = sets
        .filter { it.weightKg.isFinite() && it.weightKg > 0.0 && it.reps > 0 }
        .maxByOrNull { it.estimatedOneRepMax }
    if (bestWeighted != null) {
        return "Last: ${formatWeightKg(bestWeighted.weightKg)} kg × ${bestWeighted.reps}"
    }
    val latest = sets.maxByOrNull { it.performedAtEpochMs } ?: return null
    return if (latest.reps > 0) {
        "Last: ${latest.reps} reps"
    } else {
        null
    }
}
