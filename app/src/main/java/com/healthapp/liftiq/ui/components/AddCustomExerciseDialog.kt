package com.healthapp.liftiq.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.TargetMuscle

/**
 * Form payload produced by [AddCustomExerciseDialog] when creating a custom exercise.
 */
data class CustomExerciseDraft(
    val name: String,
    val muscleGroup: MuscleGroup,
    val equipment: String,
    val movementPattern: MovementPattern,
    val primaryTargets: List<TargetMuscle>,
    val instructions: List<String> = emptyList()
)

/**
 * Shared modal dialog for creating a custom exercise with optional step-by-step instructions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCustomExerciseDialog(
    onDismiss: () -> Unit,
    onConfirm: (CustomExerciseDraft) -> Unit,
    initialName: String = "",
    initialMuscleGroup: MuscleGroup = MuscleGroup.CHEST
) {
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }
    var equipment by rememberSaveable { mutableStateOf("") }
    var instructionsText by rememberSaveable { mutableStateOf("") }
    var selectedGroup by rememberSaveable(initialMuscleGroup) { mutableStateOf(initialMuscleGroup) }
    var selectedPattern by rememberSaveable(initialMuscleGroup) {
        mutableStateOf(
            MovementPattern.complementsFor(initialMuscleGroup).firstOrNull() ?: MovementPattern.OTHER
        )
    }
    var selectedTargets by remember { mutableStateOf<List<TargetMuscle>>(emptyList()) }

    val availablePatterns = remember(selectedGroup) {
        (MovementPattern.complementsFor(selectedGroup) + MovementPattern.OTHER).distinct()
    }
    val availableTargets = remember(selectedGroup) {
        TargetMuscle.entries.filter { it.muscleGroup == selectedGroup }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Add Custom Exercise") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exercise Name") },
                    placeholder = { Text("e.g., Meadow Row") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = equipment,
                    onValueChange = { equipment = it },
                    label = { Text("Equipment") },
                    placeholder = { Text("e.g., Dumbbell, Cable, Machine") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instructionsText,
                    onValueChange = { instructionsText = it },
                    label = { Text("How to do it (optional)") },
                    placeholder = { Text("One step per line…") },
                    singleLine = false,
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionLabel(text = "Muscle group")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MuscleGroup.entries.forEach { group ->
                            FilterChip(
                                selected = selectedGroup == group,
                                onClick = {
                                    if (selectedGroup != group) {
                                        selectedGroup = group
                                        selectedPattern = MovementPattern.complementsFor(group)
                                            .firstOrNull() ?: MovementPattern.OTHER
                                        selectedTargets = emptyList()
                                    }
                                },
                                shape = CircleShape,
                                label = { Text(group.displayName) }
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionLabel(text = "Movement pattern")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availablePatterns.forEach { pattern ->
                            FilterChip(
                                selected = selectedPattern == pattern,
                                onClick = { selectedPattern = pattern },
                                shape = CircleShape,
                                label = { Text(pattern.displayName) }
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionLabel(text = "Primary targets (up to 3)")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableTargets.forEach { target ->
                            val isSelected = target in selectedTargets
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedTargets = if (isSelected) {
                                        selectedTargets - target
                                    } else if (selectedTargets.size < 3) {
                                        selectedTargets + target
                                    } else {
                                        selectedTargets
                                    }
                                },
                                shape = CircleShape,
                                label = { Text(target.displayName) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val steps = instructionsText
                        .lineSequence()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toList()
                    onConfirm(
                        CustomExerciseDraft(
                            name = name.trim(),
                            muscleGroup = selectedGroup,
                            equipment = equipment.trim(),
                            movementPattern = selectedPattern,
                            primaryTargets = selectedTargets,
                            instructions = steps
                        )
                    )
                },
                enabled = name.trim().isNotEmpty(),
                shape = CircleShape
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
