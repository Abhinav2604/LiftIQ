package com.healthapp.liftiq.data.backup

import com.healthapp.liftiq.data.backup.BackupCodec.toEntity
import com.healthapp.liftiq.data.local.entity.ExerciseEntity
import com.healthapp.liftiq.data.local.entity.RoutineEntity
import com.healthapp.liftiq.data.local.entity.RoutineExerciseEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSessionEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSetEntity
import com.healthapp.liftiq.domain.model.RoutineSetTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

        assertFalse(encoded.contains("\n"))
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

    @Test
    fun decodeRejectsDeeplyNestedJsonWhileIgnoringBracesInsideStrings() {
        val nested = "{\"a\":".repeat(BackupCodec.MAX_JSON_DEPTH + 1) +
            "1" + "}".repeat(BackupCodec.MAX_JSON_DEPTH + 1)
        assertThrowsBackupException("This backup file is too deeply nested.") {
            BackupCodec.decode(nested)
        }

        val bracesInString = """
            {"format":"liftiq-backup","schemaVersion":1,"exercises":[{"id":"custom_1","name":"${"{[".repeat(50)}","muscleGroup":"CHEST","equipment":"Barbell"}]}
        """.trimIndent()
        val decoded = BackupCodec.decode(bracesInString)
        assertEquals(1, decoded.exercises.size)
    }

    @Test
    fun decodeRejectsOutOfRangeValuesAndTimestamps() {
        val invalidDocs = listOf(
            // Weight negative
            """{"format":"liftiq-backup","schemaVersion":1,"sets":[{"id":"s1","sessionId":"sess1","exerciseId":"bench_press","weightKg":-1.0,"reps":5,"rpe":8.0,"performedAtEpochMs":10}]}""",
            // Weight > 100,000
            """{"format":"liftiq-backup","schemaVersion":1,"sets":[{"id":"s1","sessionId":"sess1","exerciseId":"bench_press","weightKg":100000.5,"reps":5,"rpe":8.0,"performedAtEpochMs":10}]}""",
            // Reps = 0
            """{"format":"liftiq-backup","schemaVersion":1,"sets":[{"id":"s1","sessionId":"sess1","exerciseId":"bench_press","weightKg":50.0,"reps":0,"rpe":8.0,"performedAtEpochMs":10}]}""",
            // Reps > 1000
            """{"format":"liftiq-backup","schemaVersion":1,"sets":[{"id":"s1","sessionId":"sess1","exerciseId":"bench_press","weightKg":50.0,"reps":1001,"rpe":8.0,"performedAtEpochMs":10}]}""",
            // RPE < 1
            """{"format":"liftiq-backup","schemaVersion":1,"sets":[{"id":"s1","sessionId":"sess1","exerciseId":"bench_press","weightKg":50.0,"reps":5,"rpe":0.5,"performedAtEpochMs":10}]}""",
            // RPE > 10
            """{"format":"liftiq-backup","schemaVersion":1,"sets":[{"id":"s1","sessionId":"sess1","exerciseId":"bench_press","weightKg":50.0,"reps":5,"rpe":10.5,"performedAtEpochMs":10}]}""",
            // targetSets = 0
            """{"format":"liftiq-backup","schemaVersion":1,"routineExercises":[{"routineId":"r1","position":0,"exerciseId":"bench_press","targetSets":0}]}""",
            // targetSets > 50
            """{"format":"liftiq-backup","schemaVersion":1,"routineExercises":[{"routineId":"r1","position":0,"exerciseId":"bench_press","targetSets":51}]}""",
            // negative position
            """{"format":"liftiq-backup","schemaVersion":1,"routineExercises":[{"routineId":"r1","position":-1,"exerciseId":"bench_press","targetSets":3}]}""",
            // endedAt before startedAt
            """{"format":"liftiq-backup","schemaVersion":1,"sessions":[{"id":"sess1","title":"Lift","startedAtEpochMs":200,"endedAtEpochMs":100}]}""",
            // Recovery override out of bounds
            """{"format":"liftiq-backup","schemaVersion":1,"recoveryOverride":{"weightKg":19.0}}""",
            """{"format":"liftiq-backup","schemaVersion":1,"recoveryOverride":{"sleepHours":25.0}}""",
            """{"format":"liftiq-backup","schemaVersion":1,"recoveryOverride":{"rhrBpm":20.0}}""",
            """{"format":"liftiq-backup","schemaVersion":1,"recoveryOverride":{"baselineRhrBpm":250.0}}"""
        )

        invalidDocs.forEach { raw ->
            try {
                BackupCodec.decode(raw)
                fail("Expected BackupException for invalid doc: $raw")
            } catch (_: BackupException) {
                // Expected.
            }
        }
    }

    @Test
    fun decodeRejectsOversizedStringsAndRowCounts() {
        val longNameDoc = BackupDocument(
            format = BACKUP_FORMAT,
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            exercises = listOf(
                BackupExercise(
                    id = "custom_1",
                    name = "x".repeat(BackupCodec.MAX_NAME_LENGTH + 1),
                    muscleGroup = "CHEST",
                    equipment = "Barbell",
                    isCustom = true
                )
            )
        )
        assertThrowsBackupException("Exercise name is too long (max 120 characters).") {
            BackupCodec.decode(BackupCodec.encode(longNameDoc))
        }

        val longInstructionDoc = BackupDocument(
            format = BACKUP_FORMAT,
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            exercises = listOf(
                BackupExercise(
                    id = "custom_1",
                    name = "Curl",
                    muscleGroup = "BICEPS",
                    equipment = "Dumbbell",
                    isCustom = true,
                    instructions = listOf("a".repeat(BackupCodec.MAX_NOTE_LENGTH + 1))
                )
            )
        )
        assertThrowsBackupException("Exercise instruction step is too long (max 1000 characters).") {
            BackupCodec.decode(BackupCodec.encode(longInstructionDoc))
        }

        val tooManyExercisesDoc = BackupDocument(
            format = BACKUP_FORMAT,
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            exercises = (0..BackupCodec.MAX_EXERCISES).map { idx ->
                BackupExercise(
                    id = "custom_$idx",
                    name = "Ex $idx",
                    muscleGroup = "CHEST",
                    equipment = "Barbell",
                    isCustom = true
                )
            }
        )
        assertThrowsBackupException("Backup contains too many exercises (max 500).") {
            BackupCodec.decode(BackupCodec.encode(tooManyExercisesDoc))
        }
    }

    @Test
    fun roundTripPreservesRoutineExerciseRestSecondsAndSetTemplates() {
        val templates = listOf(
            RoutineSetTemplate(weightKg = null, reps = 10),
            RoutineSetTemplate(weightKg = 80.5, reps = 8),
            RoutineSetTemplate(weightKg = 0.0, reps = 12)
        )
        val snapshot = LocalDatabaseSnapshot(
            exercises = emptyList(),
            routines = listOf(
                RoutineEntity(
                    id = "routine_1",
                    name = "Upper",
                    createdAtEpochMs = 1_000L,
                    updatedAtEpochMs = 2_000L
                )
            ),
            routineExercises = listOf(
                RoutineExerciseEntity(
                    routineId = "routine_1",
                    position = 0,
                    exerciseId = "bench_press",
                    targetSets = 3,
                    restSeconds = 135,
                    setTemplatesJson = RoutineExerciseEntity.encodeSetTemplates(templates)
                )
            ),
            sessions = emptyList(),
            sets = emptyList()
        )

        val original = BackupCodec.buildDocument(
            snapshot = snapshot,
            recoveryOverride = null,
            appVersionName = "1.0",
            exportedAtEpochMs = 5_000L
        )
        val decoded = BackupCodec.decode(BackupCodec.encode(original))

        assertEquals(1, decoded.routineExercises.size)
        val decodedItem = decoded.routineExercises.single()
        assertEquals(135, decodedItem.restSeconds)
        assertEquals(
            listOf(
                BackupRoutineSetTemplate(weightKg = null, reps = 10),
                BackupRoutineSetTemplate(weightKg = 80.5, reps = 8),
                BackupRoutineSetTemplate(weightKg = 0.0, reps = 12)
            ),
            decodedItem.setTemplates
        )
        assertEquals(snapshot.routineExercises, decoded.routineExercises.map { it.toEntity() })
    }

    @Test
    fun decodeV1BackupOmittingRestSecondsAndSetTemplatesDefaultsGracefully() {
        val v1Json = """
            {
              "format": "liftiq-backup",
              "schemaVersion": 1,
              "routines": [
                {"id": "r1", "name": "Legacy Push", "createdAtEpochMs": 100, "updatedAtEpochMs": 200}
              ],
              "routineExercises": [
                {"routineId": "r1", "position": 0, "exerciseId": "bench_press", "targetSets": 4}
              ]
            }
        """.trimIndent()

        val decoded = BackupCodec.decode(v1Json)
        val item = decoded.routineExercises.single()
        assertEquals(90, item.restSeconds)
        assertNull(item.setTemplates)

        val entity = item.toEntity()
        assertEquals(90, entity.restSeconds)
        assertNull(entity.setTemplatesJson)
        assertEquals(emptyList<RoutineSetTemplate>(), RoutineExerciseEntity.decodeSetTemplates(entity.setTemplatesJson))
    }

    @Test
    fun decodeRejectsOutOfRangeRestSecondsAndInvalidSetTemplates() {
        val invalidDocs = listOf(
            // restSeconds < 15
            """{"format":"liftiq-backup","schemaVersion":1,"routineExercises":[{"routineId":"r1","position":0,"exerciseId":"bench_press","targetSets":3,"restSeconds":14}]}""",
            // restSeconds > 600
            """{"format":"liftiq-backup","schemaVersion":1,"routineExercises":[{"routineId":"r1","position":0,"exerciseId":"bench_press","targetSets":3,"restSeconds":601}]}""",
            // negative weight in setTemplates
            """{"format":"liftiq-backup","schemaVersion":1,"routineExercises":[{"routineId":"r1","position":0,"exerciseId":"bench_press","targetSets":3,"restSeconds":90,"setTemplates":[{"weightKg":-2.5,"reps":8}]}]}""",
            // 0 reps in setTemplates
            """{"format":"liftiq-backup","schemaVersion":1,"routineExercises":[{"routineId":"r1","position":0,"exerciseId":"bench_press","targetSets":3,"restSeconds":90,"setTemplates":[{"weightKg":60.0,"reps":0}]}]}"""
        )

        invalidDocs.forEach { raw ->
            try {
                BackupCodec.decode(raw)
                fail("Expected BackupException for invalid doc: $raw")
            } catch (_: BackupException) {
                // Expected.
            }
        }
    }

    @Test
    fun encodeAndDecodeSetTemplatesHandleEmptyNullWeightAndMalformedTokens() {
        assertNull(RoutineExerciseEntity.encodeSetTemplates(emptyList()))
        assertEquals(emptyList<RoutineSetTemplate>(), RoutineExerciseEntity.decodeSetTemplates(null))
        assertEquals(emptyList<RoutineSetTemplate>(), RoutineExerciseEntity.decodeSetTemplates("   "))

        val templates = listOf(
            RoutineSetTemplate(weightKg = null, reps = 12),
            RoutineSetTemplate(weightKg = 62.5, reps = 8)
        )
        val encoded = RoutineExerciseEntity.encodeSetTemplates(templates)
        assertEquals(":12|62.5:8", encoded)
        assertEquals(templates, RoutineExerciseEntity.decodeSetTemplates(encoded))

        val withMalformed = ":10|badtoken|80:abc|-5:8|80:8:9|NaN:8|Infinity:8||60.0:6"
        assertEquals(
            listOf(
                RoutineSetTemplate(weightKg = null, reps = 10),
                RoutineSetTemplate(weightKg = 60.0, reps = 6)
            ),
            RoutineExerciseEntity.decodeSetTemplates(withMalformed)
        )
    }

    @Test
    fun roundTripPreservesParentExerciseIdAndVariationLabel() {
        val snapshot = LocalDatabaseSnapshot(
            exercises = listOf(
                ExerciseEntity(
                    id = "lat_pulldown",
                    name = "Lat Pulldown",
                    muscleGroup = "BACK",
                    equipment = "Cable",
                    isCustom = false,
                    movementPattern = "VERTICAL_PULL",
                    primaryTargets = "LATS",
                    secondaryTargets = "BICEPS",
                    emphasis = "Lat width",
                    instructions = ExerciseEntity.encodeInstructions(listOf("Pull to upper chest")),
                    parentExerciseId = null,
                    variationLabel = null
                ),
                ExerciseEntity(
                    id = "custom_pulldown_1",
                    name = "Lat Pulldown (MAG Grip)",
                    muscleGroup = "BACK",
                    equipment = "Cable",
                    isCustom = true,
                    movementPattern = "VERTICAL_PULL",
                    primaryTargets = "LATS",
                    secondaryTargets = "UPPER_BACK",
                    emphasis = "Mid-back and lats",
                    instructions = ExerciseEntity.encodeInstructions(listOf("Use medium MAG attachment")),
                    parentExerciseId = "lat_pulldown",
                    variationLabel = "MAG Grip"
                )
            ),
            routines = emptyList(),
            routineExercises = emptyList(),
            sessions = emptyList(),
            sets = emptyList()
        )

        val doc = BackupCodec.buildDocument(
            snapshot = snapshot,
            recoveryOverride = null,
            appVersionName = "1.0",
            exportedAtEpochMs = 42_000L
        )
        val decoded = BackupCodec.decode(BackupCodec.encode(doc))

        assertNull(decoded.exercises[0].parentExerciseId)
        assertNull(decoded.exercises[0].variationLabel)
        assertEquals("lat_pulldown", decoded.exercises[1].parentExerciseId)
        assertEquals("MAG Grip", decoded.exercises[1].variationLabel)
        assertEquals(snapshot.exercises, decoded.exercises.map { it.toEntity() })
    }

    @Test
    fun decodeV1BackupOmittingParentExerciseIdAndVariationLabelDefaultsToNull() {
        val v1Json = """
            {
              "format": "liftiq-backup",
              "schemaVersion": 1,
              "exercises": [
                {
                  "id": "custom_legacy",
                  "name": "Legacy Curl",
                  "muscleGroup": "ARMS",
                  "equipment": "Dumbbell",
                  "isCustom": true
                }
              ]
            }
        """.trimIndent()

        val decoded = BackupCodec.decode(v1Json)
        val exercise = decoded.exercises.single()
        assertNull(exercise.parentExerciseId)
        assertNull(exercise.variationLabel)

        val entity = exercise.toEntity()
        assertNull(entity.parentExerciseId)
        assertNull(entity.variationLabel)
    }

    @Test
    fun decodeRejectsSelfParentingAndOversizedVariationFields() {
        val selfParentDoc = BackupDocument(
            format = BACKUP_FORMAT,
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            exercises = listOf(
                BackupExercise(
                    id = "custom_1",
                    name = "Self Parent",
                    muscleGroup = "CHEST",
                    equipment = "Barbell",
                    isCustom = true,
                    parentExerciseId = "custom_1",
                    variationLabel = "Loop"
                )
            )
        )
        assertThrowsBackupException("Exercise parent ID cannot reference itself.") {
            BackupCodec.decode(BackupCodec.encode(selfParentDoc))
        }

        val longParentIdDoc = BackupDocument(
            format = BACKUP_FORMAT,
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            exercises = listOf(
                BackupExercise(
                    id = "custom_2",
                    name = "Long Parent",
                    muscleGroup = "CHEST",
                    equipment = "Barbell",
                    isCustom = true,
                    parentExerciseId = "p".repeat(BackupCodec.MAX_ID_LENGTH + 1)
                )
            )
        )
        assertThrowsBackupException("Exercise parent ID is too long (max 128 characters).") {
            BackupCodec.decode(BackupCodec.encode(longParentIdDoc))
        }

        val longVariationLabelDoc = BackupDocument(
            format = BACKUP_FORMAT,
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            exercises = listOf(
                BackupExercise(
                    id = "custom_3",
                    name = "Long Label",
                    muscleGroup = "CHEST",
                    equipment = "Barbell",
                    isCustom = true,
                    parentExerciseId = "bench_press",
                    variationLabel = "v".repeat(BackupCodec.MAX_NAME_LENGTH + 1)
                )
            )
        )
        assertThrowsBackupException("Exercise variation label is too long (max 120 characters).") {
            BackupCodec.decode(BackupCodec.encode(longVariationLabelDoc))
        }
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
