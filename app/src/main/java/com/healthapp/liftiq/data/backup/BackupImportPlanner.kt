package com.healthapp.liftiq.data.backup

import com.healthapp.liftiq.data.backup.BackupCodec.toEntity
import com.healthapp.liftiq.data.local.entity.ExerciseEntity
import com.healthapp.liftiq.data.local.entity.RoutineEntity
import com.healthapp.liftiq.data.local.entity.RoutineExerciseEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSessionEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSetEntity
import com.healthapp.liftiq.domain.catalog.StarterExercises

data class LocalDatabaseSnapshot(
    val exercises: List<ExerciseEntity>,
    val routines: List<RoutineEntity>,
    val routineExercises: List<RoutineExerciseEntity>,
    val sessions: List<WorkoutSessionEntity>,
    val sets: List<WorkoutSetEntity>
)

data class SessionClosure(
    val sessionId: String,
    val endedAtEpochMs: Long
)

sealed interface RecoveryOverrideAction {
    data object LeaveUnchanged : RecoveryOverrideAction
    data object Clear : RecoveryOverrideAction
    data class Apply(val override: BackupRecoveryOverride) : RecoveryOverrideAction
}

data class ImportPlan(
    val clearExistingUserData: Boolean,
    val exercisesToUpsert: List<ExerciseEntity>,
    val routinesToUpsert: List<RoutineEntity>,
    val routineIdsToClearItems: List<String>,
    val routineExercisesToUpsert: List<RoutineExerciseEntity>,
    val sessionsToUpsert: List<WorkoutSessionEntity>,
    val setsToUpsert: List<WorkoutSetEntity>,
    val sessionsToClose: List<SessionClosure>,
    val recoveryOverrideAction: RecoveryOverrideAction,
    val counts: BackupCounts,
    val skippedRows: Int
)

/**
 * Pure JVM planner that computes the exact database mutations for MERGE or REPLACE imports.
 */
object BackupImportPlanner {

    fun plan(
        document: BackupDocument,
        existing: LocalDatabaseSnapshot,
        mode: ImportMode
    ): ImportPlan {
        val clearExisting = mode == ImportMode.REPLACE

        val remainingExercises = if (clearExisting) {
            existing.exercises.filter { !it.isCustom }
        } else {
            existing.exercises
        }
        val remainingRoutines = if (clearExisting) emptyList() else existing.routines
        val remainingSessions = if (clearExisting) emptyList() else existing.sessions
        val remainingSets = if (clearExisting) emptyList() else existing.sets

        // Deduplicate file entries by primary key (last entry wins).
        val fileExercises = document.exercises
            .map { it.toEntity() }
            .associateBy { it.id }
            .values
            .toList()
        val fileRoutines = document.routines
            .map { it.toEntity() }
            .associateBy { it.id }
            .values
            .toList()
        val fileSessions = document.sessions
            .map { it.toEntity() }
            .associateBy { it.id }
            .values
            .toList()
        val fileSets = document.sets
            .map { it.toEntity() }
            .associateBy { it.id }
            .values
            .toList()

        // Never allow imported backups to overwrite built-in starter exercises (preserving isCustom = false).
        // Any imported exercise with an ID outside the starter catalog is forced to isCustom = true.
        val starterIds = StarterExercises.all.mapTo(mutableSetOf()) { it.id }
        val remainingExercisesById = remainingExercises.associateBy { it.id }
        val rawExercisesToUpsert = fileExercises.mapNotNull { fileExercise ->
            if (fileExercise.id in starterIds) {
                null
            } else {
                fileExercise.copy(isCustom = true)
            }
        }
        val knownExerciseIds = remainingExercisesById.keys + rawExercisesToUpsert.map { it.id }
        val exercisesToUpsert = rawExercisesToUpsert.map { exercise ->
            val parentId = exercise.parentExerciseId?.trim()?.ifEmpty { null }
            val resolvedParentId = if (parentId != null && parentId in knownExerciseIds && parentId != exercise.id) {
                parentId
            } else {
                null
            }
            if (resolvedParentId != exercise.parentExerciseId) {
                exercise.copy(parentExerciseId = resolvedParentId)
            } else {
                exercise
            }
        }

        val knownRoutineIds = remainingRoutines.map { it.id }.toSet() + fileRoutines.map { it.id }
        val routineIdsToClearItems = if (clearExisting) {
            emptyList()
        } else {
            fileRoutines.map { it.id }
        }

        val knownSessionIds = remainingSessions.map { it.id }.toSet() + fileSessions.map { it.id }

        var skippedRows = 0

        val validRoutineExercises = mutableListOf<RoutineExerciseEntity>()
        for (item in document.routineExercises) {
            if (item.routineId in knownRoutineIds && item.exerciseId in knownExerciseIds) {
                validRoutineExercises += item.toEntity()
            } else {
                skippedRows += 1
            }
        }
        val routineExercisesToUpsert = validRoutineExercises
            .associateBy { it.routineId to it.position }
            .values
            .toList()

        val setsToUpsert = mutableListOf<WorkoutSetEntity>()
        for (set in fileSets) {
            if (set.sessionId in knownSessionIds && set.exerciseId in knownExerciseIds) {
                setsToUpsert += set
            } else {
                skippedRows += 1
            }
        }

        // Compute post-import state of sessions and sets so at most one session remains open.
        val fileSessionsById = fileSessions.associateBy { it.id }.toMutableMap()
        val postImportSessionsById = remainingSessions.associateBy { it.id }.toMutableMap()
        postImportSessionsById.putAll(fileSessionsById)

        val postImportSetsById = remainingSets.associateBy { it.id }.toMutableMap()
        for (set in setsToUpsert) {
            postImportSetsById[set.id] = set
        }

        val openSessions = postImportSessionsById.values
            .filter { it.endedAtEpochMs == null }
            .sortedWith(
                compareByDescending<WorkoutSessionEntity> { it.startedAtEpochMs }
                    .thenByDescending { it.id }
            )

        val sessionsToClose = mutableListOf<SessionClosure>()
        if (openSessions.size > 1) {
            val lastSetTimeBySession = postImportSetsById.values
                .groupBy { it.sessionId }
                .mapValues { (_, sets) -> sets.maxOf { it.performedAtEpochMs } }

            for (staleOpenSession in openSessions.drop(1)) {
                val endedAt = lastSetTimeBySession[staleOpenSession.id]
                    ?: staleOpenSession.startedAtEpochMs
                val fileSession = fileSessionsById[staleOpenSession.id]
                if (fileSession != null) {
                    fileSessionsById[staleOpenSession.id] = fileSession.copy(endedAtEpochMs = endedAt)
                } else {
                    sessionsToClose += SessionClosure(
                        sessionId = staleOpenSession.id,
                        endedAtEpochMs = endedAt
                    )
                }
            }
        }

        val recoveryOverrideAction = when {
            document.recoveryOverride != null -> RecoveryOverrideAction.Apply(document.recoveryOverride)
            mode == ImportMode.REPLACE -> RecoveryOverrideAction.Clear
            else -> RecoveryOverrideAction.LeaveUnchanged
        }

        val counts = BackupCounts(
            customExercises = exercisesToUpsert.size,
            routines = fileRoutines.size,
            sessions = fileSessionsById.size,
            sets = setsToUpsert.size,
            includesRecoveryOverride = document.recoveryOverride != null
        )

        return ImportPlan(
            clearExistingUserData = clearExisting,
            exercisesToUpsert = exercisesToUpsert,
            routinesToUpsert = fileRoutines,
            routineIdsToClearItems = routineIdsToClearItems,
            routineExercisesToUpsert = routineExercisesToUpsert,
            sessionsToUpsert = fileSessionsById.values.toList(),
            setsToUpsert = setsToUpsert,
            sessionsToClose = sessionsToClose,
            recoveryOverrideAction = recoveryOverrideAction,
            counts = counts,
            skippedRows = skippedRows
        )
    }
}
