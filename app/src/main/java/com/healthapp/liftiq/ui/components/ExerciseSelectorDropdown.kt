package com.healthapp.liftiq.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.ui.theme.readinessColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseSelectorDropdown(
    exercises: List<Exercise>,
    selectedExercise: Exercise?,
    onSelectExercise: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Exercise",
    similarInSession: Map<String, String> = emptyMap(),
    onCreateCustomExercise: (() -> Unit)? = null
) {
    var showSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedMuscleFilter by remember { mutableStateOf<MuscleGroup?>(null) }
    val amber = MaterialTheme.readinessColors.moderate
    val canOpen = exercises.isNotEmpty() || onCreateCustomExercise != null

    val supportingSummary = selectedExercise?.let { exercise ->
        val targets = exercise.primaryTargets.joinToString(", ") { it.displayName }
        if (targets.isNotEmpty()) {
            "${exercise.movementPattern.displayName} · $targets"
        } else {
            "${exercise.movementPattern.displayName} · ${exercise.equipment}"
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(
                    enabled = canOpen,
                    role = Role.DropdownList,
                    onClickLabel = "Choose exercise"
                ) {
                    searchQuery = ""
                    selectedMuscleFilter = null
                    showSheet = true
                }
        ) {
            OutlinedTextField(
                value = selectedExercise?.name ?: "No exercises available",
                onValueChange = {},
                enabled = false,
                readOnly = true,
                singleLine = true,
                label = { Text(label) },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = null
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (supportingSummary != null) {
            Text(
                text = supportingSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }

    if (showSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val filteredExercises = remember(exercises, searchQuery, selectedMuscleFilter) {
            val query = searchQuery.trim()
            exercises.filter { exercise ->
                val matchesMuscle = selectedMuscleFilter == null || exercise.muscleGroup == selectedMuscleFilter
                val matchesQuery = query.isEmpty() ||
                    exercise.name.contains(query, ignoreCase = true) ||
                    exercise.muscleGroup.displayName.contains(query, ignoreCase = true) ||
                    exercise.equipment.contains(query, ignoreCase = true) ||
                    exercise.movementPattern.displayName.contains(query, ignoreCase = true) ||
                    exercise.primaryTargets.any { it.displayName.contains(query, ignoreCase = true) }
                matchesMuscle && matchesQuery
            }
        }

        ModalBottomSheet(
            onDismissRequest = {
                showSheet = false
                searchQuery = ""
                selectedMuscleFilter = null
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = {
                            showSheet = false
                            searchQuery = ""
                            selectedMuscleFilter = null
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close exercise picker"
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
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedMuscleFilter == null,
                        onClick = { selectedMuscleFilter = null },
                        shape = CircleShape,
                        label = { Text("All") }
                    )
                    MuscleGroup.entries.forEach { group ->
                        FilterChip(
                            selected = selectedMuscleFilter == group,
                            onClick = {
                                selectedMuscleFilter = if (selectedMuscleFilter == group) null else group
                            },
                            shape = CircleShape,
                            label = { Text(group.displayName) }
                        )
                    }
                }

                if (onCreateCustomExercise != null) {
                    OutlinedButton(
                        onClick = {
                            showSheet = false
                            searchQuery = ""
                            selectedMuscleFilter = null
                            onCreateCustomExercise()
                        },
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Create custom exercise",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (filteredExercises.isEmpty()) {
                    LiftCard(contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "No matching exercises",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Try a different search or muscle filter.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items = filteredExercises, key = { it.id }) { exercise ->
                            val isSelected = exercise.id == selectedExercise?.id
                            val similarTo = similarInSession[exercise.id]
                            LiftCard(
                                onClick = {
                                    onSelectExercise(exercise.id)
                                    showSheet = false
                                    searchQuery = ""
                                    selectedMuscleFilter = null
                                },
                                highlighted = isSelected,
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = exercise.name,
                                                style = MaterialTheme.typography.bodyLarge,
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
                                        Text(
                                            text = "${exercise.movementPattern.displayName} · ${exercise.equipment}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (similarTo != null) {
                                            Text(
                                                text = "Similar to $similarTo",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = amber
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusPill(
                                        label = exercise.muscleGroup.displayName,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
