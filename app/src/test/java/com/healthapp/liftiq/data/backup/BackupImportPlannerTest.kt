package com.healthapp.liftiq.data.backup

import com.healthapp.liftiq.data.local.entity.ExerciseEntity
import com.healthapp.liftiq.data.local.entity.RoutineEntity
import com.healthapp.liftiq.data.local.entity.RoutineExerciseEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSessionEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSetEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupImportPlannerTest {

    @Test
    fun starterExercisesCannotBeSpoofedAndUnknownIdsForceIsCustomTrue() {
        val existing = LocalDatabaseSnapshot(
            exercises = listOf(
                exercise(id = "bench_press", name = "Bench Press", isCustom = false),
                exercise(id = "custom_existing", name = "Old Custom", isCustom = true)
            ),
            routines = emptyList(),
            routineExercises = emptyList(),
            sessions = emptyList(),
            sets = emptyList()
        )
        val doc = BackupDocument(
            format = BACKUP_FORMAT,
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            exercises = listOf(
                backupExercise(id = "bench_press", name = "Spoofed Bench", isCustom = true),
                backupExercise(id = "future_starter", name = "Claimed Built-In", isCustom = false),
                backupExercise(id = "custom_existing", name = "Updated Custom", isCustom = true),
                backupExercise(id = "custom_new", name = "Brand New Custom", isCustom = true)
            )
        )

        val plan = BackupImportPlanner.plan(doc, existing, ImportMode.MERGE)

        assertFalse(plan.clearExistingUserData)
        assertEquals(
            setOf("future_starter", "custom_existing", "custom_new"),
            plan.exercisesToUpsert.map { it.id }.toSet()
        )
        assertTrue(plan.exercisesToUpsert.none { it.id == "bench_press" })
        assertTrue(plan.exercisesToUpsert.first { it.id == "future_starter" }.isCustom)
        assertEquals(
            "Updated Custom",
            plan.exercisesToUpsert.first { it.id == "custom_existing" }.name
        )
        assertEquals(3, plan.counts.customExercises)
    }

    @Test
    fun replaceModePreservesStarterCatalogEvenIfBackupClaimsStarterIsCustom() {
        val existing = LocalDatabaseSnapshot(
            exercises = listOf(
                exercise(id = "bench_press", name = "Bench Press", isCustom = false),
                exercise(id = "local_custom", name = "Local Custom", isCustom = true)
            ),
            routines = emptyList(),
            routineExercises = emptyList(),
            sessions = listOf(
                WorkoutSessionEntity("sess_1", "Session", 100L, 200L, null)
            ),
            sets = emptyList()
        )
        val doc = BackupDocument(
            format = BACKUP_FORMAT,
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            exercises = listOf(
                backupExercise(id = "bench_press", name = "Evil Bench", isCustom = true),
                backupExercise(id = "unknown_fake_starter", name = "Fake Built-In", isCustom = false)
            ),
            sessions = listOf(BackupSession("sess_2", "Imported", 300L, 400L, null)),
            sets = listOf(
                BackupSet("set_starter", "sess_2", "bench_press", 100.0, 5, 8.0, 310L)
            )
        )

        val plan = BackupImportPlanner.plan(doc, existing, ImportMode.REPLACE)
        assertTrue(plan.clearExistingUserData)
        assertEquals(1, plan.exercisesToUpsert.size)
        assertEquals("unknown_fake_starter", plan.exercisesToUpsert.single().id)
        assertTrue(plan.exercisesToUpsert.single().isCustom)
        assertEquals(1, plan.setsToUpsert.size)
        assertEquals(0, plan.skippedRows)
    }

    @Test
    fun orphanSetsAndRoutineItemsAreDroppedAndCountedDifferentlyInMergeVsReplace() {
        val existing = LocalDatabaseSnapshot(
            exercises = listOf(
                exercise(id = "starter_1", name = "Squat", isCustom = false),
                exercise(id = "local_custom", name = "Local Only", isCustom = true)
            ),
            routines = listOf(
                RoutineEntity("local_routine", "Local Routine", 1L, 2L)
            ),
            routineExercises = emptyList(),
            sessions = listOf(
                WorkoutSessionEntity("local_session", "Local Session", 10L, 20L, null)
            ),
            sets = emptyList()
        )
        val doc = BackupDocument(
            format = BACKUP_FORMAT,
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            exercises = emptyList(),
            routines = listOf(
                BackupRoutine("file_routine", "File Routine", 1L, 3L)
            ),
            routineExercises = listOf(
                BackupRoutineExercise("file_routine", 0, "starter_1", 3),
                BackupRoutineExercise("local_routine", 0, "local_custom", 2),
                BackupRoutineExercise("missing_routine", 0, "starter_1", 2),
                BackupRoutineExercise("file_routine", 1, "missing_exercise", 2)
            ),
            sessions = listOf(
                BackupSession("file_session", "File Session", 100L, 200L, null)
            ),
            sets = listOf(
                BackupSet("set_ok_starter", "file_session", "starter_1", 80.0, 5, 8.0, 110L),
                BackupSet("set_local_refs", "local_session", "local_custom", 20.0, 10, 7.0, 120L),
                BackupSet("set_missing_session", "no_session", "starter_1", 50.0, 5, 7.0, 130L),
                BackupSet("set_missing_ex", "file_session", "no_exercise", 50.0, 5, 7.0, 140L)
            )
        )

        val mergePlan = BackupImportPlanner.plan(doc, existing, ImportMode.MERGE)
        assertEquals(
            setOf("file_routine" to 0, "local_routine" to 0),
            mergePlan.routineExercisesToUpsert.map { it.routineId to it.position }.toSet()
        )
        assertEquals(
            setOf("set_ok_starter", "set_local_refs"),
            mergePlan.setsToUpsert.map { it.id }.toSet()
        )
        assertEquals(2, mergePlan.counts.sets)
        assertEquals(4, mergePlan.skippedRows)
        assertEquals(listOf("file_routine"), mergePlan.routineIdsToClearItems)

        val replacePlan = BackupImportPlanner.plan(doc, existing, ImportMode.REPLACE)
        assertTrue(replacePlan.clearExistingUserData)
        assertEquals(emptyList<String>(), replacePlan.routineIdsToClearItems)
        assertEquals(
            setOf("file_routine" to 0),
            replacePlan.routineExercisesToUpsert.map { it.routineId to it.position }.toSet()
        )
        assertEquals(
            setOf("set_ok_starter"),
            replacePlan.setsToUpsert.map { it.id }.toSet()
        )
        assertEquals(1, replacePlan.counts.sets)
        // In REPLACE mode local_routine/local_session/local_custom are wiped, so both local-ref rows drop too.
        assertEquals(6, replacePlan.skippedRows)
    }

    @Test
    fun multipleOpenSessionsKeepMostRecentAndCloseOthersUsingLastSetOrStartedAt() {
        val existing = LocalDatabaseSnapshot(
            exercises = listOf(exercise(id = "ex1", name = "Row", isCustom = false)),
            routines = emptyList(),
            routineExercises = emptyList(),
            sessions = listOf(
                WorkoutSessionEntity("local_open_old", "Old Local", 1_000L, null, null)
            ),
            sets = listOf(
                WorkoutSetEntity("s_local", "local_open_old", "ex1", 60.0, 8, 8.0, 1_500L)
            )
        )
        val doc = BackupDocument(
            format = BACKUP_FORMAT,
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            sessions = listOf(
                BackupSession("file_open_no_sets", "Mid File", 2_000L, null, null),
                BackupSession("file_open_newest", "Newest File", 3_000L, null, null)
            ),
            sets = listOf(
                // Extends the local open session's last performedAt past s_local.
                BackupSet("s_file_for_local", "local_open_old", "ex1", 65.0, 8, 8.5, 1_900L),
                BackupSet("s_newest", "file_open_newest", "ex1", 70.0, 6, 9.0, 3_100L)
            )
        )

        val plan = BackupImportPlanner.plan(doc, existing, ImportMode.MERGE)

        val sessionsById = plan.sessionsToUpsert.associateBy { it.id }
        assertNull(sessionsById.getValue("file_open_newest").endedAtEpochMs)
        assertEquals(2_000L, sessionsById.getValue("file_open_no_sets").endedAtEpochMs)
        assertEquals(
            listOf(SessionClosure(sessionId = "local_open_old", endedAtEpochMs = 1_900L)),
            plan.sessionsToClose
        )
    }

    @Test
    fun mergeLeavesNewerLocalOpenSessionOpenAndClosesOlderFileOpenSession() {
        val existing = LocalDatabaseSnapshot(
            exercises = listOf(exercise(id = "ex1", name = "Press", isCustom = false)),
            routines = emptyList(),
            routineExercises = emptyList(),
            sessions = listOf(
                WorkoutSessionEntity("local_newest", "Local Active", 5_000L, null, null)
            ),
            sets = emptyList()
        )
        val doc = BackupDocument(
            format = BACKUP_FORMAT,
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            sessions = listOf(
                BackupSession("file_older", "File Active", 2_000L, null, null)
            ),
            sets = listOf(
                BackupSet("set_1", "file_older", "ex1", 40.0, 10, 7.5, 2_400L)
            )
        )

        val plan = BackupImportPlanner.plan(doc, existing, ImportMode.MERGE)

        assertTrue(plan.sessionsToClose.isEmpty())
        assertEquals(2_400L, plan.sessionsToUpsert.single().endedAtEpochMs)
    }

    @Test
    fun replaceIgnoresWipedLocalOpenSessionsAndClearsRecoveryOverrideWhenAbsent() {
        val existing = LocalDatabaseSnapshot(
            exercises = emptyList(),
            routines = emptyList(),
            routineExercises = emptyList(),
            sessions = listOf(
                WorkoutSessionEntity("local_open", "Local Active", 9_000L, null, null)
            ),
            sets = emptyList()
        )
        val docWithoutOverride = BackupDocument(
            format = BACKUP_FORMAT,
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            sessions = listOf(
                BackupSession("file_open", "File Active", 1_000L, null, null)
            ),
            recoveryOverride = null
        )

        val replacePlan = BackupImportPlanner.plan(docWithoutOverride, existing, ImportMode.REPLACE)
        assertEquals(RecoveryOverrideAction.Clear, replacePlan.recoveryOverrideAction)
        assertNull(replacePlan.sessionsToUpsert.single().endedAtEpochMs)
        assertTrue(replacePlan.sessionsToClose.isEmpty())
        assertFalse(replacePlan.counts.includesRecoveryOverride)

        val mergePlan = BackupImportPlanner.plan(docWithoutOverride, existing, ImportMode.MERGE)
        assertEquals(RecoveryOverrideAction.LeaveUnchanged, mergePlan.recoveryOverrideAction)
        assertEquals(
            listOf(SessionClosure("file_open", 1_000L)).map { it.endedAtEpochMs },
            mergePlan.sessionsToUpsert.map { it.endedAtEpochMs }
        )

        val override = BackupRecoveryOverride(weightKg = 80.0, sleepHours = 8.0, rhrBpm = 55.0, baselineRhrBpm = 54.0)
        val docWithOverride = docWithoutOverride.copy(recoveryOverride = override)
        val applyMerge = BackupImportPlanner.plan(docWithOverride, existing, ImportMode.MERGE)
        val applyReplace = BackupImportPlanner.plan(docWithOverride, existing, ImportMode.REPLACE)
        assertEquals(RecoveryOverrideAction.Apply(override), applyMerge.recoveryOverrideAction)
        assertEquals(RecoveryOverrideAction.Apply(override), applyReplace.recoveryOverrideAction)
        assertTrue(applyReplace.counts.includesRecoveryOverride)
    }

    @Test
    fun routineInFileWithNoItemsStillQueuesItemClearInMergeMode() {
        val doc = BackupDocument(
            format = BACKUP_FORMAT,
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            routines = listOf(BackupRoutine("r1", "Empty Routine", 1L, 5L)),
            routineExercises = emptyList()
        )
        val existing = LocalDatabaseSnapshot(
            exercises = listOf(exercise("ex1", "Curl", false)),
            routines = listOf(RoutineEntity("r1", "Old Routine", 1L, 2L)),
            routineExercises = listOf(RoutineExerciseEntity("r1", 0, "ex1", 3)),
            sessions = emptyList(),
            sets = emptyList()
        )

        val plan = BackupImportPlanner.plan(doc, existing, ImportMode.MERGE)
        assertEquals(listOf("r1"), plan.routineIdsToClearItems)
        assertTrue(plan.routineExercisesToUpsert.isEmpty())
    }

    @Test
    fun starterVariationIdsAreProtectedAndOrphanParentExerciseIdIsCleared() {
        val existing = LocalDatabaseSnapshot(
            exercises = listOf(
                exercise(id = "lat_pulldown", name = "Lat Pulldown", isCustom = false),
                exercise(
                    id = "lat_pulldown_wide_grip",
                    name = "Lat Pulldown (Wide Grip)",
                    isCustom = false,
                    parentExerciseId = "lat_pulldown",
                    variationLabel = "Wide Grip"
                ),
                exercise(id = "local_custom_base", name = "Local Custom Base", isCustom = true)
            ),
            routines = emptyList(),
            routineExercises = emptyList(),
            sessions = emptyList(),
            sets = emptyList()
        )
        val doc = BackupDocument(
            format = BACKUP_FORMAT,
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            exercises = listOf(
                backupExercise(
                    id = "lat_pulldown_wide_grip",
                    name = "Spoofed Wide Pulldown",
                    isCustom = true,
                    parentExerciseId = "lat_pulldown",
                    variationLabel = "Spoofed"
                ),
                backupExercise(
                    id = "custom_valid_starter_child",
                    name = "Lat Pulldown (MAG)",
                    isCustom = true,
                    parentExerciseId = "lat_pulldown",
                    variationLabel = "MAG"
                ),
                backupExercise(
                    id = "custom_imported_base",
                    name = "Imported Base",
                    isCustom = true
                ),
                backupExercise(
                    id = "custom_valid_imported_child",
                    name = "Imported Base (Paused)",
                    isCustom = true,
                    parentExerciseId = "custom_imported_base",
                    variationLabel = "Paused"
                ),
                backupExercise(
                    id = "custom_local_child",
                    name = "Local Child",
                    isCustom = true,
                    parentExerciseId = "local_custom_base",
                    variationLabel = "Tempo"
                ),
                backupExercise(
                    id = "custom_orphan_child",
                    name = "Orphan Child",
                    isCustom = true,
                    parentExerciseId = "missing_parent",
                    variationLabel = "Orphan"
                )
            )
        )

        val mergePlan = BackupImportPlanner.plan(doc, existing, ImportMode.MERGE)
        val mergeById = mergePlan.exercisesToUpsert.associateBy { it.id }
        assertFalse(mergeById.containsKey("lat_pulldown_wide_grip"))
        assertEquals("lat_pulldown", mergeById.getValue("custom_valid_starter_child").parentExerciseId)
        assertEquals("MAG", mergeById.getValue("custom_valid_starter_child").variationLabel)
        assertEquals("custom_imported_base", mergeById.getValue("custom_valid_imported_child").parentExerciseId)
        assertEquals("local_custom_base", mergeById.getValue("custom_local_child").parentExerciseId)
        assertNull(mergeById.getValue("custom_orphan_child").parentExerciseId)

        // In REPLACE mode, local_custom_base is wiped, so custom_local_child also loses its orphan parentExerciseId.
        val replacePlan = BackupImportPlanner.plan(doc, existing, ImportMode.REPLACE)
        val replaceById = replacePlan.exercisesToUpsert.associateBy { it.id }
        assertFalse(replaceById.containsKey("lat_pulldown_wide_grip"))
        assertEquals("lat_pulldown", replaceById.getValue("custom_valid_starter_child").parentExerciseId)
        assertEquals("custom_imported_base", replaceById.getValue("custom_valid_imported_child").parentExerciseId)
        assertNull(replaceById.getValue("custom_local_child").parentExerciseId)
        assertNull(replaceById.getValue("custom_orphan_child").parentExerciseId)
    }

    private fun exercise(
        id: String,
        name: String,
        isCustom: Boolean,
        parentExerciseId: String? = null,
        variationLabel: String? = null
    ): ExerciseEntity =
        ExerciseEntity(
            id = id,
            name = name,
            muscleGroup = "CHEST",
            equipment = "Barbell",
            isCustom = isCustom,
            movementPattern = "HORIZONTAL_PUSH",
            primaryTargets = "MID_CHEST",
            secondaryTargets = "",
            emphasis = "",
            instructions = "",
            parentExerciseId = parentExerciseId,
            variationLabel = variationLabel
        )

    private fun backupExercise(
        id: String,
        name: String,
        isCustom: Boolean,
        parentExerciseId: String? = null,
        variationLabel: String? = null
    ): BackupExercise =
        BackupExercise(
            id = id,
            name = name,
            muscleGroup = "CHEST",
            equipment = "Barbell",
            isCustom = isCustom,
            movementPattern = "HORIZONTAL_PUSH",
            primaryTargets = listOf("MID_CHEST"),
            secondaryTargets = emptyList(),
            emphasis = "",
            instructions = emptyList(),
            parentExerciseId = parentExerciseId,
            variationLabel = variationLabel
        )
}
