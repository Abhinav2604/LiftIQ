package com.healthapp.liftiq.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.Routine
import com.healthapp.liftiq.domain.model.RoutineExercise
import com.healthapp.liftiq.domain.usecase.MovementVarietyAnalyzer
import com.healthapp.liftiq.ui.components.AddCustomExerciseDialog
import com.healthapp.liftiq.ui.components.CustomExerciseDraft
import com.healthapp.liftiq.ui.components.LiftCard
import com.healthapp.liftiq.ui.components.MovementTag
import com.healthapp.liftiq.ui.components.SectionLabel
import com.healthapp.liftiq.ui.components.StatusPill
import com.healthapp.liftiq.ui.components.TargetMuscles
import com.healthapp.liftiq.ui.components.VarietyNudgeCard
import com.healthapp.liftiq.ui.theme.readinessColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoutineBuilderDialog(
    initial: Routine?,
    exercises: List<Exercise>,
    onDismiss: () -> Unit,
    onSave: (name: String, items: List<RoutineExercise>) -> Unit,
    onDelete: (() -> Unit)? = null,
    onCreateCustomExercise: (CustomExerciseDraft, onCreated: (Exercise) -> Unit) -> Unit = { _, _ -> }
) {
    val exerciseById = remember(exercises) { exercises.associateBy { it.id } }
    val analyzer = remember { MovementVarietyAnalyzer() }

    var routineName by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    val draft = remember(initial?.id) {
        mutableStateListOf<RoutineExercise>().apply {
            if (initial != null) {
                addAll(initial.exercises)
            }
        }
    }
    var showPickerSheet by remember { mutableStateOf(false) }
    var showCreateCustomDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pickerQuery by remember { mutableStateOf("") }
    var pickerMuscle by remember { mutableStateOf<MuscleGroup?>(null) }

    val draftSnapshot = draft.toList()
    val draftExercises = remember(draftSnapshot, exerciseById) {
        draftSnapshot.mapNotNull { exerciseById[it.exerciseId] }
    }
    val patternToExerciseName = remember(draftExercises) {
        val map = mutableMapOf<MovementPattern, String>()
        for (exercise in draftExercises) {
            if (exercise.movementPattern != MovementPattern.OTHER) {
                map.putIfAbsent(exercise.movementPattern, exercise.name)
            }
        }
        map
    }
    val overlaps = remember(draftExercises, exercises) {
        analyzer.findOverlaps(draftExercises, exercises)
    }
    val overlappingIds = remember(overlaps) {
        overlaps.flatMap { it.exercises }.map { it.id }.toSet()
    }
    val coveredGroups = remember(draftExercises) {
        draftExercises.map { it.muscleGroup }.distinct()
    }
    val distinctPatternsCount = remember(draftExercises) {
        draftExercises.map { it.movementPattern }.filter { it != MovementPattern.OTHER }.distinct().size
    }

    val canSave = routineName.trim().isNotEmpty() && draft.isNotEmpty()
    val amber = MaterialTheme.readinessColors.moderate

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close routine builder",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = if (initial == null) "New routine" else "Edit routine",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onDelete != null) {
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete routine",
                                    tint = MaterialTheme.readinessColors.fatigued
                                )
                            }
                        }
                        TextButton(
                            onClick = { onSave(routineName.trim(), draft.toList()) },
                            enabled = canSave
                        ) {
                            Text(
                                text = "Save",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (canSave) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "name_field") {
                        OutlinedTextField(
                            value = routineName,
                            onValueChange = { routineName = it },
                            label = { Text("Routine Name") },
                            placeholder = { Text("e.g., Upper Pull, Push Day") },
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
                    }

                    if (draftExercises.isNotEmpty()) {
                        item(key = "balance_summary") {
                            LiftCard(contentPadding = PaddingValues(14.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionLabel(
                                        text = "Movement balance",
                                        trailing = {
                                            Text(
                                                text = "$distinctPatternsCount movement ${if (distinctPatternsCount == 1) "pattern" else "patterns"}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        coveredGroups.forEach { group ->
                                            StatusPill(
                                                label = group.displayName,
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(
                        items = overlaps,
                        key = { "overlap_${it.pattern.name}" }
                    ) { overlap ->
                        val lastToReplace = overlap.exercises.last()
                        VarietyNudgeCard(
                            overlap = overlap,
                            actionLabel = { suggestion -> "Swap ${lastToReplace.name} → ${suggestion.name}" },
                            onPickSuggestion = { replacement ->
                                val idx = draft.indexOfLast { it.exerciseId == lastToReplace.id }
                                if (idx >= 0) {
                                    val keptSets = draft[idx].targetSets
                                    draft[idx] = RoutineExercise(
                                        exerciseId = replacement.id,
                                        targetSets = keptSets
                                    )
                                }
                            }
                        )
                    }

                    item(key = "exercises_header") {
                        SectionLabel(
                            text = "Exercises (${draft.size})",
                            trailing = {
                                if (draft.isNotEmpty()) {
                                    Text(
                                        text = "${draft.sumOf { it.targetSets }} sets total",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        )
                    }

                    if (draft.isEmpty()) {
                        item(key = "empty_draft") {
                            LiftCard {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "No exercises added yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Add exercises below to build a balanced session. LiftIQ will nudge you if two lifts repeat the same movement plane.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = draft,
                            key = { _, item -> item.exerciseId }
                        ) { index, item ->
                            val exercise = exerciseById[item.exerciseId]
                            if (exercise != null) {
                                val isOverlapping = exercise.id in overlappingIds
                                LiftCard(
                                    borderColor = if (isOverlapping) amber.copy(alpha = 0.55f) else null,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                                ) {
                                                    Text(
                                                        text = "${index + 1}",
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                    )
                                                }
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        text = exercise.name,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    MovementTag(pattern = exercise.movementPattern)
                                                }
                                            }
                                            IconButton(
                                                onClick = { draft.removeAt(index) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Remove ${exercise.name}",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        if (exercise.primaryTargets.isNotEmpty()) {
                                            TargetMuscles(primary = exercise.primaryTargets)
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Sets stepper
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "SETS",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        IconButton(
                                                            onClick = {
                                                                if (item.targetSets > 1) {
                                                                    draft[index] = item.copy(targetSets = item.targetSets - 1)
                                                                }
                                                            },
                                                            enabled = item.targetSets > 1,
                                                            modifier = Modifier.size(32.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Remove,
                                                                contentDescription = "Decrease sets",
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = item.targetSets.toString(),
                                                            style = MaterialTheme.typography.titleSmall.copy(
                                                                fontFeatureSettings = "tnum"
                                                            ),
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.padding(horizontal = 6.dp)
                                                        )
                                                        IconButton(
                                                            onClick = {
                                                                if (item.targetSets < 10) {
                                                                    draft[index] = item.copy(targetSets = item.targetSets + 1)
                                                                }
                                                            },
                                                            enabled = item.targetSets < 10,
                                                            modifier = Modifier.size(32.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Add,
                                                                contentDescription = "Increase sets",
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            // Reorder buttons
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                IconButton(
                                                    onClick = {
                                                        if (index > 0) {
                                                            val moved = draft.removeAt(index)
                                                            draft.add(index - 1, moved)
                                                        }
                                                    },
                                                    enabled = index > 0,
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ArrowUpward,
                                                        contentDescription = "Move up",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        if (index < draft.lastIndex) {
                                                            val moved = draft.removeAt(index)
                                                            draft.add(index + 1, moved)
                                                        }
                                                    },
                                                    enabled = index < draft.lastIndex,
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ArrowDownward,
                                                        contentDescription = "Move down",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "add_exercises_button") {
                        OutlinedButton(
                            onClick = { showPickerSheet = true },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add exercises")
                        }
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }

            if (showPickerSheet) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

                val selectedIds = remember(draftSnapshot) {
                    draftSnapshot.map { it.exerciseId }.toSet()
                }
                val filtered = remember(exercises, pickerQuery, pickerMuscle) {
                    val q = pickerQuery.trim()
                    exercises.filter { ex ->
                        val matchesMuscle = pickerMuscle == null || ex.muscleGroup == pickerMuscle
                        val matchesQuery = q.isEmpty() ||
                            ex.name.contains(q, ignoreCase = true) ||
                            ex.equipment.contains(q, ignoreCase = true) ||
                            ex.movementPattern.displayName.contains(q, ignoreCase = true) ||
                            ex.primaryTargets.any { it.displayName.contains(q, ignoreCase = true) }
                        matchesMuscle && matchesQuery
                    }.sortedWith(
                        compareBy<Exercise> { it.muscleGroup.ordinal }
                            .thenBy { it.movementPattern.ordinal }
                            .thenBy { it.name }
                    )
                }

                ModalBottomSheet(
                    onDismissRequest = { showPickerSheet = false },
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
                                text = "Add exercises",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Button(
                                onClick = { showPickerSheet = false },
                                shape = CircleShape
                            ) {
                                Text("Done")
                            }
                        }

                        OutlinedTextField(
                            value = pickerQuery,
                            onValueChange = { pickerQuery = it },
                            placeholder = { Text("Search name, pattern, target") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = if (pickerQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { pickerQuery = "" }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = pickerMuscle == null,
                                onClick = { pickerMuscle = null },
                                shape = CircleShape,
                                label = { Text("All") }
                            )
                            MuscleGroup.entries.forEach { group ->
                                FilterChip(
                                    selected = pickerMuscle == group,
                                    onClick = { pickerMuscle = if (pickerMuscle == group) null else group },
                                    shape = CircleShape,
                                    label = { Text(group.displayName) }
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { showCreateCustomDialog = true },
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

                        if (filtered.isEmpty()) {
                            LiftCard(contentPadding = PaddingValues(16.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "No matching exercises",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Tap “Create custom exercise” above to add it and include it in this routine.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(380.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(items = filtered, key = { it.id }) { candidate ->
                                    val isAdded = candidate.id in selectedIds
                                    val existingMatchName = if (!isAdded) {
                                        patternToExerciseName[candidate.movementPattern]
                                    } else {
                                        null
                                    }

                                    LiftCard(
                                        onClick = {
                                            if (isAdded) {
                                                draft.removeAll { it.exerciseId == candidate.id }
                                            } else {
                                                draft.add(RoutineExercise(exerciseId = candidate.id, targetSets = 3))
                                            }
                                        },
                                        highlighted = isAdded,
                                        borderColor = if (!isAdded && existingMatchName != null) {
                                            amber.copy(alpha = 0.45f)
                                        } else {
                                            null
                                        },
                                        contentPadding = PaddingValues(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = candidate.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    MovementTag(pattern = candidate.movementPattern)
                                                    Text(
                                                        text = "${candidate.muscleGroup.displayName} · ${candidate.equipment}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                if (candidate.primaryTargets.isNotEmpty()) {
                                                    TargetMuscles(primary = candidate.primaryTargets)
                                                }
                                                if (existingMatchName != null) {
                                                    Text(
                                                        text = "Same movement as $existingMatchName",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = amber
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = if (isAdded) {
                                                    Icons.Rounded.CheckCircle
                                                } else {
                                                    Icons.Rounded.RadioButtonUnchecked
                                                },
                                                contentDescription = if (isAdded) "Added" else "Add",
                                                tint = if (isAdded) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showCreateCustomDialog) {
                AddCustomExerciseDialog(
                    initialName = pickerQuery.trim(),
                    initialMuscleGroup = pickerMuscle ?: MuscleGroup.CHEST,
                    onDismiss = { showCreateCustomDialog = false },
                    onConfirm = { customDraft ->
                        onCreateCustomExercise(customDraft) { created ->
                            if (draft.none { it.exerciseId == created.id }) {
                                draft.add(RoutineExercise(exerciseId = created.id, targetSets = 3))
                            }
                        }
                        showCreateCustomDialog = false
                    }
                )
            }

            if (showDeleteConfirm && onDelete != null) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    title = { Text("Delete routine?") },
                    text = {
                        Text(
                            text = "Remove \"${initial?.name ?: routineName.trim().ifBlank { "this routine" }}\" from your routines? Logged workouts won't be affected.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showDeleteConfirm = false
                                onDelete()
                            }
                        ) {
                            Text(
                                text = "Delete",
                                color = MaterialTheme.readinessColors.fatigued
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}
