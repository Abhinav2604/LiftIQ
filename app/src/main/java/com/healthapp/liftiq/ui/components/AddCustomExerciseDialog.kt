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
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.TargetMuscle

/**
 * Form payload produced by [AddCustomExerciseDialog] when creating a custom exercise or variation.
 */
data class CustomExerciseDraft(
    val name: String,
    val muscleGroup: MuscleGroup,
    val equipment: String,
    val movementPattern: MovementPattern,
    val primaryTargets: List<TargetMuscle>,
    val emphasis: String = "",
    val instructions: List<String> = emptyList(),
    val parentExerciseId: String? = null,
    val variationLabel: String? = null
)

/**
 * Shared modal dialog for creating a custom exercise or custom variation with optional emphasis
 * and step-by-step instructions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCustomExerciseDialog(
    onDismiss: () -> Unit,
    onConfirm: (CustomExerciseDraft) -> Unit,
    initialName: String = "",
    initialMuscleGroup: MuscleGroup = MuscleGroup.CHEST,
    parentExercise: Exercise? = null
) {
    val parentKey = parentExercise?.id
    val resolvedInitialGroup = parentExercise?.muscleGroup ?: initialMuscleGroup
    val resolvedInitialPattern = parentExercise?.movementPattern
        ?: MovementPattern.complementsFor(resolvedInitialGroup).firstOrNull()
        ?: MovementPattern.OTHER

    var name by rememberSaveable(parentKey, initialName) { mutableStateOf(initialName) }
    var equipment by rememberSaveable(parentKey) { mutableStateOf(parentExercise?.equipment.orEmpty()) }
    var emphasisText by rememberSaveable(parentKey) { mutableStateOf("") }
    var instructionsText by rememberSaveable(parentKey) { mutableStateOf("") }
    var selectedGroup by rememberSaveable(parentKey, initialMuscleGroup) { mutableStateOf(resolvedInitialGroup) }
    var selectedPattern by rememberSaveable(parentKey, initialMuscleGroup) { mutableStateOf(resolvedInitialPattern) }
    var selectedTargets by remember(parentKey) {
        mutableStateOf(parentExercise?.primaryTargets?.take(3).orEmpty())
    }

    val availablePatterns = remember(selectedGroup, parentExercise) {
        val parentPattern = parentExercise?.movementPattern
            ?.takeIf { selectedGroup == parentExercise.muscleGroup }
        (MovementPattern.complementsFor(selectedGroup) + listOfNotNull(parentPattern) + MovementPattern.OTHER)
            .distinct()
    }
    val availableTargets = remember(selectedGroup) {
        TargetMuscle.entries.filter { it.muscleGroup == selectedGroup }
    }
    val trimmedName = name.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            if (parentExercise != null) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("New Variation")
                    Text(
                        text = "Variation of ${parentExercise.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text("Add Custom Exercise")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = {
                        Text(if (parentExercise != null) "Variation label" else "Exercise Name")
                    },
                    placeholder = {
                        Text(
                            if (parentExercise != null) {
                                "e.g. MAG Grip, Single-Arm, Paused"
                            } else {
                                "e.g., Meadow Row"
                            }
                        )
                    },
                    supportingText = if (parentExercise != null && trimmedName.isNotEmpty()) {
                        {
                            Text(
                                text = "Display name: ${parentExercise.name} ($trimmedName)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        null
                    },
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
                    value = emphasisText,
                    onValueChange = { emphasisText = it },
                    label = { Text("Muscle focus / emphasis (optional)") },
                    placeholder = { Text("e.g. Lower-lat bias, shoulder-friendly grip") },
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
                    val resolvedName = if (parentExercise != null) {
                        "${parentExercise.name} ($trimmedName)"
                    } else {
                        trimmedName
                    }
                    onConfirm(
                        CustomExerciseDraft(
                            name = resolvedName,
                            muscleGroup = selectedGroup,
                            equipment = equipment.trim(),
                            movementPattern = selectedPattern,
                            primaryTargets = selectedTargets,
                            emphasis = emphasisText.trim(),
                            instructions = steps,
                            parentExerciseId = parentExercise?.id,
                            variationLabel = if (parentExercise != null) trimmedName else null
                        )
                    )
                },
                enabled = trimmedName.isNotEmpty(),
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
