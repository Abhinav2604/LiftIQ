package com.healthapp.liftiq.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.healthapp.liftiq.domain.model.CompletedWorkout
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.Routine
import com.healthapp.liftiq.domain.model.RoutineExercise
import com.healthapp.liftiq.domain.model.RoutineSetTemplate
import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.domain.usecase.MovementVarietyAnalyzer
import com.healthapp.liftiq.ui.components.CustomExerciseDraft
import com.healthapp.liftiq.ui.components.ExerciseCarouselSheet
import com.healthapp.liftiq.ui.components.ExerciseIconThumb
import com.healthapp.liftiq.ui.components.ExercisePickerMode
import com.healthapp.liftiq.ui.components.LiftCard
import com.healthapp.liftiq.ui.components.MovementTag
import com.healthapp.liftiq.ui.components.SectionLabel
import com.healthapp.liftiq.ui.components.StatusPill
import com.healthapp.liftiq.ui.components.TargetMuscles
import com.healthapp.liftiq.ui.components.VarietyNudgeCard
import com.healthapp.liftiq.ui.components.formatWeightValue
import com.healthapp.liftiq.ui.theme.readinessColors

private const val MAX_ROUTINE_SETS = 15
private val RoutineRestCycleSeconds = listOf(60, 90, 120, 150, 180)

private data class DraftRoutineSetRow(
    val id: Long,
    val weightText: String,
    val repsText: String
)

private data class DraftRoutineExercise(
    val exerciseId: String,
    val restSeconds: Int,
    val rows: List<DraftRoutineSetRow>
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoutineBuilderDialog(
    initial: Routine?,
    exercises: List<Exercise>,
    lastSessionSetsByExercise: Map<String, List<WorkoutSet>>,
    allSets: List<WorkoutSet>,
    completedWorkouts: List<CompletedWorkout>,
    weightUnit: WeightUnit = WeightUnit.KG,
    onDismiss: () -> Unit,
    onSave: (name: String, items: List<RoutineExercise>) -> Unit,
    onDelete: (() -> Unit)? = null,
    onCreateCustomExercise: (CustomExerciseDraft, onCreated: (Exercise) -> Unit) -> Unit = { _, _ -> }
) {
    val exerciseById = remember(exercises) { exercises.associateBy { it.id } }
    val analyzer = remember { MovementVarietyAnalyzer() }
    val rowIdCounter = remember(initial?.id) { longArrayOf(1L) }

    fun allocateRow(weightText: String, repsText: String): DraftRoutineSetRow {
        val nextId = rowIdCounter[0]++
        return DraftRoutineSetRow(id = nextId, weightText = weightText, repsText = repsText)
    }

    fun buildRowsFromLastSession(exerciseId: String, fallbackCount: Int = 3): List<DraftRoutineSetRow> {
        val lastSets = lastSessionSetsByExercise[exerciseId]
            ?.sortedBy { it.performedAtEpochMs }
            .orEmpty()
        return if (lastSets.isNotEmpty()) {
            lastSets.take(MAX_ROUTINE_SETS).map { s ->
                allocateRow(
                    weightText = formatWeightValue(s.weightKg, weightUnit),
                    repsText = s.reps.coerceIn(1, 1000).toString()
                )
            }
        } else {
            List(fallbackCount.coerceIn(1, MAX_ROUTINE_SETS)) {
                allocateRow(weightText = "", repsText = "8")
            }
        }
    }

    var routineName by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var activeUnit by remember(initial?.id) { mutableStateOf(weightUnit) }
    val draft = remember(initial?.id) {
        mutableStateListOf<DraftRoutineExercise>().apply {
            if (initial != null) {
                initial.exercises.forEach { re ->
                    val templates = re.resolvedSetTemplates()
                    val rows = templates.map { tpl ->
                        allocateRow(
                            weightText = tpl.weightKg?.takeIf { it.isFinite() && it >= 0.0 }
                                ?.let { formatWeightValue(it, weightUnit) }
                                .orEmpty(),
                            repsText = tpl.reps.coerceIn(1, 1000).toString()
                        )
                    }
                    add(
                        DraftRoutineExercise(
                            exerciseId = re.exerciseId,
                            restSeconds = re.restSeconds.coerceIn(15, 600),
                            rows = rows.ifEmpty { listOf(allocateRow(weightText = "", repsText = "8")) }
                        )
                    )
                }
            }
        }
    }
    LaunchedEffect(weightUnit) {
        if (activeUnit != weightUnit) {
            val previousUnit = activeUnit
            for (i in draft.indices) {
                val ex = draft[i]
                val convertedRows = ex.rows.map { row ->
                    val parsed = row.weightText.toDoubleOrNull()
                    if (parsed != null && parsed.isFinite() && parsed >= 0.0) {
                        val canonicalKg = previousUnit.toKg(parsed)
                        row.copy(weightText = formatWeightValue(canonicalKg, weightUnit))
                    } else {
                        row
                    }
                }
                draft[i] = ex.copy(rows = convertedRows)
            }
            activeUnit = weightUnit
        }
    }
    var showPickerSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val draftSnapshot = draft.toList()
    val draftExercises = remember(draftSnapshot, exerciseById) {
        draftSnapshot.mapNotNull { exerciseById[it.exerciseId] }
    }
    val selectedIds = remember(draftSnapshot) {
        draftSnapshot.map { it.exerciseId }.toSet()
    }
    val overlapWarnings = remember(analyzer, draftExercises, exercises) {
        analyzer.overlapWarningsFor(
            existing = draftExercises,
            candidates = exercises
        )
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

    val totalPlannedSets = draft.sumOf { it.rows.size }
    val canSave = routineName.trim().isNotEmpty() && draft.isNotEmpty()
    val amber = MaterialTheme.readinessColors.moderate

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close routine builder",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = if (initial == null) "New Routine" else "Edit Routine",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (onDelete != null) {
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete routine",
                                    tint = MaterialTheme.readinessColors.fatigued
                                )
                            }
                        }
                        Button(
                            onClick = {
                                val result = draft.map { item ->
                                    RoutineExercise(
                                        exerciseId = item.exerciseId,
                                        targetSets = item.rows.size.coerceIn(1, MAX_ROUTINE_SETS),
                                        restSeconds = item.restSeconds.coerceIn(15, 600),
                                        setTemplates = item.rows.map { row ->
                                            RoutineSetTemplate(
                                                weightKg = row.weightText
                                                    .toDoubleOrNull()
                                                    ?.takeIf { w ->
                                                        w.isFinite() && w in 0.0..weightUnit.maxSetWeightDisplay
                                                    }
                                                    ?.let { weightUnit.toKg(it) },
                                                reps = row.repsText
                                                    .toIntOrNull()
                                                    ?.coerceIn(1, 1000) ?: 8
                                            )
                                        }
                                    )
                                }
                                onSave(routineName.trim(), result)
                            },
                            enabled = canSave,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Text(
                                text = "Save",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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

                    item(key = "sync_info_callout") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Saved weights act as your starting template and auto-update whenever you finish a session.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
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
                                    val existing = draft[idx]
                                    val replacementRows = buildRowsFromLastSession(
                                        exerciseId = replacement.id,
                                        fallbackCount = existing.rows.size
                                    )
                                    draft[idx] = DraftRoutineExercise(
                                        exerciseId = replacement.id,
                                        restSeconds = existing.restSeconds,
                                        rows = replacementRows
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
                                        text = "$totalPlannedSets ${if (totalPlannedSets == 1) "set" else "sets"} total",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        )
                    }

                    if (draft.isEmpty()) {
                        item(key = "empty_draft") {
                            LiftCard(contentPadding = PaddingValues(16.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "No exercises added yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Add exercises below to save starting weights, target reps, and rest timers for each lift.",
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
                                RoutineDraftExerciseCard(
                                    index = index,
                                    totalCount = draft.size,
                                    exercise = exercise,
                                    item = item,
                                    weightUnit = weightUnit,
                                    isOverlapping = isOverlapping,
                                    overlapBorderColor = amber.copy(alpha = 0.55f),
                                    onMoveUp = {
                                        if (index > 0) {
                                            val moved = draft.removeAt(index)
                                            draft.add(index - 1, moved)
                                        }
                                    },
                                    onMoveDown = {
                                        if (index < draft.lastIndex) {
                                            val moved = draft.removeAt(index)
                                            draft.add(index + 1, moved)
                                        }
                                    },
                                    onRemoveExercise = { draft.removeAt(index) },
                                    onCycleRest = {
                                        draft[index] = item.copy(
                                            restSeconds = nextRoutineRestSeconds(item.restSeconds)
                                        )
                                    },
                                    onUpdateRow = { rowId, weightText, repsText ->
                                        val updatedRows = item.rows.map { row ->
                                            if (row.id == rowId) {
                                                row.copy(weightText = weightText, repsText = repsText)
                                            } else {
                                                row
                                            }
                                        }
                                        draft[index] = item.copy(rows = updatedRows)
                                    },
                                    onRemoveRow = { rowId ->
                                        if (item.rows.size > 1) {
                                            draft[index] = item.copy(
                                                rows = item.rows.filterNot { it.id == rowId }
                                            )
                                        }
                                    },
                                    onAddRow = {
                                        if (item.rows.size < MAX_ROUTINE_SETS) {
                                            val lastRow = item.rows.lastOrNull()
                                            val newRow = allocateRow(
                                                weightText = lastRow?.weightText.orEmpty(),
                                                repsText = lastRow?.repsText ?: "8"
                                            )
                                            draft[index] = item.copy(rows = item.rows + newRow)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    item(key = "add_exercises_button") {
                        OutlinedButton(
                            onClick = { showPickerSheet = true },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Add Exercise",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }

            if (showPickerSheet) {
                ExerciseCarouselSheet(
                    mode = ExercisePickerMode.PICK_FOR_ROUTINE,
                    exercises = exercises,
                    lastSessionSetsByExercise = lastSessionSetsByExercise,
                    allSets = allSets,
                    completedWorkouts = completedWorkouts,
                    weightUnit = weightUnit,
                    alreadyAddedIds = selectedIds,
                    overlapWarnings = overlapWarnings,
                    onPickExercise = { candidate ->
                        if (draft.none { it.exerciseId == candidate.id }) {
                            draft.add(
                                DraftRoutineExercise(
                                    exerciseId = candidate.id,
                                    restSeconds = 90,
                                    rows = buildRowsFromLastSession(candidate.id, fallbackCount = 3)
                                )
                            )
                        }
                        showPickerSheet = false
                    },
                    onCreateCustomExercise = { customDraft, onCreated ->
                        onCreateCustomExercise(customDraft) { created ->
                            if (draft.none { it.exerciseId == created.id }) {
                                draft.add(
                                    DraftRoutineExercise(
                                        exerciseId = created.id,
                                        restSeconds = 90,
                                        rows = buildRowsFromLastSession(created.id, fallbackCount = 3)
                                    )
                                )
                            }
                            onCreated(created)
                        }
                    },
                    onDismiss = { showPickerSheet = false }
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

@Composable
private fun RoutineDraftExerciseCard(
    index: Int,
    totalCount: Int,
    exercise: Exercise,
    item: DraftRoutineExercise,
    weightUnit: WeightUnit,
    isOverlapping: Boolean,
    overlapBorderColor: androidx.compose.ui.graphics.Color,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemoveExercise: () -> Unit,
    onCycleRest: () -> Unit,
    onUpdateRow: (rowId: Long, weightText: String, repsText: String) -> Unit,
    onRemoveRow: (rowId: Long) -> Unit,
    onAddRow: () -> Unit
) {
    LiftCard(
        borderColor = if (isOverlapping) overlapBorderColor else null,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Card header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    ExerciseIconThumb(
                        exercise = exercise,
                        size = 42.dp,
                        cornerRadius = 10.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        MovementTag(pattern = exercise.movementPattern)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = index > 0,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Move ${exercise.name} up",
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = index < totalCount - 1,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = "Move ${exercise.name} down",
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = onRemoveExercise,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove ${exercise.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            if (exercise.primaryTargets.isNotEmpty()) {
                TargetMuscles(primary = exercise.primaryTargets)
            }

            // Rest timer pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onCycleRest)
                        .semantics {
                            contentDescription = "Rest timer ${item.restSeconds} seconds. Tap to cycle."
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Rest: ${item.restSeconds}s",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = "${item.rows.size} ${if (item.rows.size == 1) "set" else "sets"}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Set table header: SET | SAVED <UNIT> | REPS | ✕
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "SET",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(30.dp)
                    )
                    Text(
                        text = "SAVED ${weightUnit.shortLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "REPS",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(0.85f)
                    )
                    Box(modifier = Modifier.width(32.dp))
                }

                item.rows.forEachIndexed { rowIndex, row ->
                    key(row.id) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(30.dp)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${rowIndex + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            RoutineCompactInputCell(
                                value = row.weightText,
                                onValueChange = { raw ->
                                    onUpdateRow(row.id, filterRoutineDecimalInput(raw), row.repsText)
                                },
                                placeholder = "—",
                                keyboardType = KeyboardType.Decimal,
                                contentDesc = "Set ${rowIndex + 1} saved weight in ${weightUnit.symbol} for ${exercise.name}",
                                modifier = Modifier.weight(1f)
                            )

                            RoutineCompactInputCell(
                                value = row.repsText,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(4)
                                    onUpdateRow(row.id, row.weightText, digits)
                                },
                                placeholder = "8",
                                keyboardType = KeyboardType.Number,
                                contentDesc = "Set ${rowIndex + 1} reps for ${exercise.name}",
                                modifier = Modifier.weight(0.85f)
                            )

                            IconButton(
                                onClick = { onRemoveRow(row.id) },
                                enabled = item.rows.size > 1,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove set ${rowIndex + 1}",
                                    tint = if (item.rows.size > 1) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // + Add Set button
            OutlinedButton(
                onClick = onAddRow,
                enabled = item.rows.size < MAX_ROUTINE_SETS,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (item.rows.size < MAX_ROUTINE_SETS) "Add Set" else "Max 15 sets",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun RoutineCompactInputCell(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    contentDesc: String,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = if (focused) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                textAlign = TextAlign.Center
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = contentDesc },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = "tnum",
                                textAlign = TextAlign.Center
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

private fun nextRoutineRestSeconds(current: Int): Int {
    val idx = RoutineRestCycleSeconds.indexOf(current)
    return if (idx >= 0) RoutineRestCycleSeconds[(idx + 1) % RoutineRestCycleSeconds.size] else 90
}

private fun filterRoutineDecimalInput(raw: String): String {
    val normalized = raw.replace(',', '.')
    val sb = StringBuilder(normalized.length)
    var seenDot = false
    for (ch in normalized) {
        when {
            ch.isDigit() -> sb.append(ch)
            ch == '.' && !seenDot -> {
                seenDot = true
                sb.append(ch)
            }
        }
    }
    return sb.toString().take(7)
}
