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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.healthapp.liftiq.domain.catalog.StarterExercises
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.ui.components.AddCustomExerciseDialog
import com.healthapp.liftiq.ui.components.CustomExerciseDraft
import com.healthapp.liftiq.ui.components.ExerciseHowTo
import com.healthapp.liftiq.ui.components.LiftCard
import com.healthapp.liftiq.ui.components.MovementTag
import com.healthapp.liftiq.ui.components.SectionLabel
import com.healthapp.liftiq.ui.components.StatusPill
import com.healthapp.liftiq.ui.components.TargetMuscles
import com.healthapp.liftiq.ui.theme.LiftIqTheme
import com.healthapp.liftiq.ui.viewmodel.LiftIqUiState

@Composable
fun ExercisesScreen(
    uiState: LiftIqUiState,
    onSelectExerciseAndTrain: (String) -> Unit,
    onAddCustomExercise: (CustomExerciseDraft) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedMuscleFilter by rememberSaveable { mutableStateOf<MuscleGroup?>(null) }
    var selectedPatternFilter by rememberSaveable { mutableStateOf<MovementPattern?>(null) }
    var expandedHowToIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var dialogInitialName by rememberSaveable { mutableStateOf("") }
    var dialogInitialMuscle by rememberSaveable { mutableStateOf(MuscleGroup.CHEST) }

    val filteredExercises = remember(
        uiState.exercises,
        searchQuery,
        selectedMuscleFilter,
        selectedPatternFilter
    ) {
        val query = searchQuery.trim()
        uiState.exercises.filter { exercise ->
            val matchesMuscle = selectedMuscleFilter == null || exercise.muscleGroup == selectedMuscleFilter
            val matchesPattern = selectedPatternFilter == null || exercise.movementPattern == selectedPatternFilter
            val matchesQuery = query.isEmpty() ||
                exercise.name.contains(query, ignoreCase = true) ||
                exercise.equipment.contains(query, ignoreCase = true) ||
                exercise.muscleGroup.displayName.contains(query, ignoreCase = true) ||
                exercise.movementPattern.displayName.contains(query, ignoreCase = true) ||
                exercise.primaryTargets.any { it.displayName.contains(query, ignoreCase = true) } ||
                exercise.secondaryTargets.any { it.displayName.contains(query, ignoreCase = true) }
            matchesMuscle && matchesPattern && matchesQuery
        }.sortedWith(
            compareBy<Exercise> { it.movementPattern.ordinal }
                .thenBy { it.name.lowercase() }
        )
    }

    val groupedExercises = remember(filteredExercises, selectedMuscleFilter) {
        if (selectedMuscleFilter == null) {
            val byGroup = filteredExercises.groupBy { it.muscleGroup }
            MuscleGroup.entries.mapNotNull { group ->
                val list = byGroup[group]
                if (list.isNullOrEmpty()) null else group to list
            }
        } else {
            emptyList()
        }
    }
    val expandedHowToSet = remember(expandedHowToIds) { expandedHowToIds.toSet() }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search name, pattern, muscle target") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.semantics {
                                contentDescription = "Clear search"
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = null
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedMuscleFilter == null,
                    onClick = {
                        selectedMuscleFilter = null
                        selectedPatternFilter = null
                    },
                    shape = CircleShape,
                    label = { Text("All") }
                )
                MuscleGroup.entries.forEach { group ->
                    FilterChip(
                        selected = selectedMuscleFilter == group,
                        onClick = {
                            if (selectedMuscleFilter == group) {
                                selectedMuscleFilter = null
                                selectedPatternFilter = null
                            } else {
                                selectedMuscleFilter = group
                                selectedPatternFilter = null
                            }
                        },
                        shape = CircleShape,
                        label = { Text(group.displayName) }
                    )
                }
            }

            selectedMuscleFilter?.let { activeGroup ->
                val patterns = remember(activeGroup) { MovementPattern.complementsFor(activeGroup) }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedPatternFilter == null,
                        onClick = { selectedPatternFilter = null },
                        shape = CircleShape,
                        label = { Text("All patterns") }
                    )
                    patterns.forEach { pattern ->
                        FilterChip(
                            selected = selectedPatternFilter == pattern,
                            onClick = {
                                selectedPatternFilter = if (selectedPatternFilter == pattern) null else pattern
                            },
                            shape = CircleShape,
                            label = { Text(pattern.displayName) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredExercises.isEmpty()) {
                val trimmedQuery = searchQuery.trim()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No matching exercises",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Try a different filter or add a custom exercise.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = {
                                dialogInitialName = trimmedQuery
                                dialogInitialMuscle = selectedMuscleFilter ?: MuscleGroup.CHEST
                                showAddDialog = true
                            },
                            shape = CircleShape,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (trimmedQuery.isNotEmpty()) {
                                    "Create “$trimmedQuery”"
                                } else {
                                    "Create custom exercise"
                                },
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            } else {
                val toggleHowTo: (String) -> Unit = { exerciseId ->
                    expandedHowToIds = if (exerciseId in expandedHowToSet) {
                        expandedHowToIds - exerciseId
                    } else {
                        expandedHowToIds + exerciseId
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (selectedMuscleFilter == null) {
                        groupedExercises.forEach { (group, groupList) ->
                            item(key = "header_${group.name}") {
                                SectionLabel(
                                    text = "${group.displayName} (${groupList.size})",
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                )
                            }
                            items(items = groupList, key = { it.id }) { exercise ->
                                ExerciseLibraryCard(
                                    exercise = exercise,
                                    isSelected = exercise.id == uiState.selectedExerciseId,
                                    loggedCount = uiState.exerciseSetCounts[exercise.id] ?: 0,
                                    isHowToExpanded = exercise.id in expandedHowToSet,
                                    onToggleHowTo = { toggleHowTo(exercise.id) },
                                    onClick = { onSelectExerciseAndTrain(exercise.id) }
                                )
                            }
                        }
                    } else {
                        items(items = filteredExercises, key = { it.id }) { exercise ->
                            ExerciseLibraryCard(
                                exercise = exercise,
                                isSelected = exercise.id == uiState.selectedExerciseId,
                                loggedCount = uiState.exerciseSetCounts[exercise.id] ?: 0,
                                isHowToExpanded = exercise.id in expandedHowToSet,
                                onToggleHowTo = { toggleHowTo(exercise.id) },
                                onClick = { onSelectExerciseAndTrain(exercise.id) }
                            )
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                dialogInitialName = ""
                dialogInitialMuscle = selectedMuscleFilter ?: MuscleGroup.CHEST
                showAddDialog = true
            },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null
                )
            },
            text = { Text("Add Exercise") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showAddDialog) {
        AddCustomExerciseDialog(
            initialName = dialogInitialName,
            initialMuscleGroup = dialogInitialMuscle,
            onDismiss = { showAddDialog = false },
            onConfirm = { draft ->
                onAddCustomExercise(draft)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseLibraryCard(
    exercise: Exercise,
    isSelected: Boolean,
    loggedCount: Int,
    isHowToExpanded: Boolean,
    onToggleHowTo: () -> Unit,
    onClick: () -> Unit
) {
    LiftCard(
        onClick = onClick,
        highlighted = isSelected,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.semantics {
            contentDescription = "${exercise.name}, ${exercise.movementPattern.displayName}, ${exercise.muscleGroup.displayName}, ${exercise.equipment}, $loggedCount logged sets. Tap to train."
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (exercise.emphasis.isNotBlank()) {
                        Text(
                            text = exercise.emphasis,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    MovementTag(pattern = exercise.movementPattern)
                    Text(
                        text = "${exercise.muscleGroup.displayName} · ${exercise.equipment}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (exercise.isCustom) {
                        StatusPill(
                            label = "Custom",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }

                TargetMuscles(
                    primary = exercise.primaryTargets,
                    secondary = exercise.secondaryTargets
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(start = 12.dp)
            ) {
                Text(
                    text = loggedCount.toString(),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (loggedCount == 1) "set" else "sets",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (exercise.instructions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ExerciseHowTo(
                steps = exercise.instructions,
                expanded = isHowToExpanded,
                onToggle = onToggleHowTo
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ExercisesScreenPreview() {
    LiftIqTheme {
        Surface(color = Color.Black) {
            ExercisesScreen(
                uiState = LiftIqUiState(
                    exercises = StarterExercises.all,
                    selectedExerciseId = "lat_pulldown"
                ),
                onSelectExerciseAndTrain = {},
                onAddCustomExercise = {}
            )
        }
    }
}
