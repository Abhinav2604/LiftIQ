package com.healthapp.liftiq.data.backup

import com.healthapp.liftiq.data.backup.BackupCodec.toEntity
import com.healthapp.liftiq.data.local.entity.ExerciseEntity
import com.healthapp.liftiq.data.local.entity.RoutineEntity
import com.healthapp.liftiq.data.local.entity.RoutineExerciseEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSessionEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSetEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class BackupCodecTest {

    @Test
    fun roundTripPreservesEveryTableNullableFieldsInstructionsAndOverride() {
        val snapshot = LocalDatabaseSnapshot(
            exercises = listOf(
                ExerciseEntity(
                    id = "bench_press",
                    name = "Bench Press",
                    muscleGroup = "CHEST",
                    equipment = "Barbell",
                    isCustom = false,
                    movementPattern = "HORIZONTAL_PUSH",
                    primaryTargets = "MID_CHEST,UPPER_CHEST",
                    secondaryTargets = "",
                    emphasis = "Mid pecs",
                    instructions = ExerciseEntity.encodeInstructions(
                        listOf("Retract shoulder blades", "Lower under control", "Press evenly")
                    )
                ),
                ExerciseEntity(
                    id = "custom_1",
                    name = "Future Fly",
                    muscleGroup = "FUTURE_GROUP",
                    equipment = "Cable",
                    isCustom = true,
                    movementPattern = "FUTURE_PATTERN",
                    primaryTargets = "FUTURE_TARGET",
                    secondaryTargets = null,
                    emphasis = null,
                    instructions = null
                )
            ),
            routines = listOf(
                RoutineEntity(
                    id = "routine_1",
                    name = "Push Day",
                    createdAtEpochMs = 1_000L,
                    updatedAtEpochMs = 2_000L
                )
            ),
            routineExercises = listOf(
                RoutineExerciseEntity(
                    routineId = "routine_1",
                    position = 0,
                    exerciseId = "bench_press",
                    targetSets = 4
                ),
                RoutineExerciseEntity(
                    routineId = "routine_1",
                    position = 1,
                    exerciseId = "custom_1",
                    targetSets = 3
                )
            ),
            sessions = listOf(
                WorkoutSessionEntity(
                    id = "session_closed",
                    title = "Morning Lift",
                    startedAtEpochMs = 10_000L,
                    endedAtEpochMs = 15_000L,
                    routineId = "routine_1"
                ),
                WorkoutSessionEntity(
                    id = "session_open",
                    title = "Active Session",
                    startedAtEpochMs = 20_000L,
                    endedAtEpochMs = null,
                    routineId = null
                )
            ),
            sets = listOf(
                WorkoutSetEntity(
                    id = "set_1",
                    sessionId = "session_closed",
                    exerciseId = "bench_press",
                    weightKg = 100.5,
                    reps = 5,
                    rpe = 8.5,
                    performedAtEpochMs = 11_000L
                ),
                WorkoutSetEntity(
                    id = "set_2",
                    sessionId = "session_open",
                    exerciseId = "custom_1",
                    weightKg = 17.5,
                    reps = 12,
                    rpe = 9.0,
                    performedAtEpochMs = 21_000L
                )
            )
        )
        val override = BackupRecoveryOverride(
            weightKg = 78.4,
            sleepHours = 7.5,
            rhrBpm = null,
            baselineRhrBpm = 56.0
        )

        val original = BackupCodec.buildDocument(
            snapshot = snapshot,
            recoveryOverride = override,
            appVersionName = "1.0",
            exportedAtEpochMs = 99_999L
        )
        val encoded = BackupCodec.encode(original)
        val decoded = BackupCodec.decode(encoded)

        assertTrue(encoded.contains("\n"))
        assertEquals(original, decoded)
        assertEquals(
            listOf("Retract shoulder blades", "Lower under control", "Press evenly"),
            decoded.exercises[0].instructions
        )
        assertEquals("FUTURE_GROUP", decoded.exercises[1].muscleGroup)
        assertEquals("FUTURE_PATTERN", decoded.exercises[1].movementPattern)
        assertEquals(listOf("FUTURE_TARGET"), decoded.exercises[1].primaryTargets)
        assertNull(decoded.exercises[1].secondaryTargets)
        assertNull(decoded.exercises[1].emphasis)
        assertEquals(emptyList<String>(), decoded.exercises[1].instructions)
        assertEquals(
            snapshot.exercises.map { it.copy(instructions = ExerciseEntity.encodeInstructions(ExerciseEntity.decodeInstructions(it.instructions))) },
            decoded.exercises.map { it.toEntity() }
        )
        assertEquals(snapshot.routines, decoded.routines.map { it.toEntity() })
        assertEquals(snapshot.routineExercises, decoded.routineExercises.map { it.toEntity() })
        assertEquals(snapshot.sessions, decoded.sessions.map { it.toEntity() })
        assertEquals(snapshot.sets, decoded.sets.map { it.toEntity() })
        assertEquals(override, decoded.recoveryOverride)
    }

    @Test
    fun roundTripWithNullOverrideAndNullableVersion() {
        val original = BackupCodec.buildDocument(
            snapshot = LocalDatabaseSnapshot(
                exercises = emptyList(),
                routines = emptyList(),
                routineExercises = emptyList(),
                sessions = emptyList(),
                sets = emptyList()
            ),
            recoveryOverride = null,
            appVersionName = null,
            exportedAtEpochMs = 1234L
        )

        val decoded = BackupCodec.decode(BackupCodec.encode(original))
        assertEquals(original, decoded)
        assertNull(decoded.appVersionName)
        assertNull(decoded.recoveryOverride)
    }

    @Test
    fun buildDocumentSanitizesNonFiniteRecoveryDoubles() {
        val doc = BackupCodec.buildDocument(
            snapshot = LocalDatabaseSnapshot(
                exercises = emptyList(),
                routines = emptyList(),
                routineExercises = emptyList(),
                sessions = emptyList(),
                sets = emptyList()
            ),
            recoveryOverride = BackupRecoveryOverride(
                weightKg = Double.NaN,
                sleepHours = Double.POSITIVE_INFINITY,
                rhrBpm = Double.NEGATIVE_INFINITY,
                baselineRhrBpm = 54.0
            ),
            appVersionName = "1.0",
            exportedAtEpochMs = 0L
        )

        val decoded = BackupCodec.decode(BackupCodec.encode(doc))
        assertEquals(
            BackupRecoveryOverride(null, null, null, 54.0),
            decoded.recoveryOverride
        )
    }

    @Test
    fun decodeIgnoresUnknownKeysAndDefaultsOmittedArrays() {
        val jsonWithExtras = """
            {
              "format": "liftiq-backup",
              "schemaVersion": 1,
              "futureTopLevelFlag": true,
              "exercises": [
                {
                  "id": "custom_x",
                  "name": "Mystery Curl",
                  "muscleGroup": "BICEPS",
                  "equipment": "Band",
                  "futureExerciseField": { "nested": 42 }
                }
              ]
            }
        """.trimIndent()

        val decoded = BackupCodec.decode(jsonWithExtras)
        assertEquals(BACKUP_FORMAT, decoded.format)
        assertEquals(1, decoded.schemaVersion)
        assertEquals(1, decoded.exercises.size)
        assertEquals("custom_x", decoded.exercises[0].id)
        assertEquals(emptyList<String>(), decoded.exercises[0].instructions)
        assertEquals(emptyList<BackupRoutine>(), decoded.routines)
        assertEquals(emptyList<BackupRoutineExercise>(), decoded.routineExercises)
        assertEquals(emptyList<BackupSession>(), decoded.sessions)
        assertEquals(emptyList<BackupSet>(), decoded.sets)
        assertNull(decoded.recoveryOverride)
    }

    @Test
    fun decodeRejectsNewerSchemaVersionEvenWithChangedBodyShape() {
        val raw = """
            {
              "format": "liftiq-backup",
              "schemaVersion": 2,
              "sets": { "unexpected": "object" }
            }
        """.trimIndent()

        assertThrowsBackupException("This backup was made by a newer version of LiftIQ") {
            BackupCodec.decode(raw)
        }
    }

    @Test
    fun decodeRejectsWrongOrMissingFormat() {
        assertThrowsBackupException("This file isn't a valid LiftIQ backup") {
            BackupCodec.decode("""{"format":"other-app","schemaVersion":1}""")
        }
        assertThrowsBackupException("This file isn't a valid LiftIQ backup") {
            BackupCodec.decode("""{"schemaVersion":1}""")
        }
        assertThrowsBackupException("This file isn't a valid LiftIQ backup") {
            BackupCodec.decode("""{"format":123,"schemaVersion":1}""")
        }
    }

    @Test
    fun decodeRejectsInvalidSchemaVersionAndGarbage() {
        val invalidInputs = listOf(
            """{"format":"liftiq-backup","schemaVersion":0}""",
            """{"format":"liftiq-backup","schemaVersion":-1}""",
            """{"format":"liftiq-backup","schemaVersion":"1"}""",
            """{"format":"liftiq-backup"}""",
            """{}""",
            """[]""",
            """"just a string"""",
            """not json at all {{{""",
            """{"format":"liftiq-backup","schemaVersion":1,"exercises":[{"id":"missing_name"}]}"""
        )

        invalidInputs.forEach { raw ->
            assertThrowsBackupException("This file isn't a valid LiftIQ backup") {
                BackupCodec.decode(raw)
            }
        }
    }

    @Test
    fun previewCountsCustomExercisesAndSurfacesExportTimestamp() {
        val raw = """
            {
              "format": "liftiq-backup",
              "schemaVersion": 1,
              "exportedAtEpochMs": 1766361600000,
              "exercises": [
                {"id": "bench_press", "name": "Bench Press", "muscleGroup": "CHEST", "equipment": "Barbell", "isCustom": false},
                {"id": "custom_1", "name": "Meadows Row", "muscleGroup": "BACK", "equipment": "Landmine", "isCustom": true},
                {"id": "custom_2", "name": "Cable Fly", "muscleGroup": "CHEST", "equipment": "Cable", "isCustom": true}
              ],
              "routines": [
                {"id": "r1", "name": "Push", "createdAtEpochMs": 1, "updatedAtEpochMs": 2}
              ],
              "sessions": [
                {"id": "s1", "title": "Lift", "startedAtEpochMs": 10},
                {"id": "s2", "title": "Lift 2", "startedAtEpochMs": 20}
              ],
              "sets": [
                {"id": "set1", "sessionId": "s1", "exerciseId": "bench_press", "weightKg": 80.0, "reps": 8, "rpe": 8.0, "performedAtEpochMs": 11}
              ],
              "recoveryOverride": {"sleepHours": 7.5}
            }
        """.trimIndent()

        val preview = BackupCodec.preview(raw)
        assertEquals(
            BackupCounts(
                customExercises = 2,
                routines = 1,
                sessions = 2,
                sets = 1,
                includesRecoveryOverride = true
            ),
            preview.counts
        )
        assertEquals(1766361600000L, preview.exportedAtEpochMs)
    }

    @Test
    fun previewTreatsMissingOrZeroTimestampAsNullAndRejectsInvalidJson() {
        val preview = BackupCodec.preview("""{"format":"liftiq-backup","schemaVersion":1}""")
        assertEquals(BackupCounts(0, 0, 0, 0, false), preview.counts)
        assertNull(preview.exportedAtEpochMs)

        assertThrowsBackupException("This file isn't a valid LiftIQ backup") {
            BackupCodec.preview("not json")
        }
    }

    @Test
    fun suggestedFileNameUsesProvidedLocalTimeZone() {
        val epochMs = Instant.parse("2026-12-22T02:00:00Z").toEpochMilli()
        assertEquals(
            "liftiq-backup-2026-12-22.json",
            BackupCodec.suggestedFileName(epochMs, ZoneId.of("UTC"))
        )
        assertEquals(
            "liftiq-backup-2026-12-21.json",
            BackupCodec.suggestedFileName(epochMs, ZoneId.of("America/Los_Angeles"))
        )
    }

    private fun assertThrowsBackupException(expectedMessage: String, block: () -> Unit) {
        try {
            block()
            fail("Expected BackupException with message: $expectedMessage")
        } catch (e: BackupException) {
            assertEquals(expectedMessage, e.message)
        }
    }
}
