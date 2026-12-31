package com.healthapp.liftiq.data.backup

import com.healthapp.liftiq.data.local.entity.ExerciseEntity
import com.healthapp.liftiq.data.local.entity.RoutineEntity
import com.healthapp.liftiq.data.local.entity.RoutineExerciseEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSessionEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSetEntity
import com.healthapp.liftiq.domain.catalog.StarterExercises
import com.healthapp.liftiq.domain.model.RoutineSetTemplate
import com.healthapp.liftiq.domain.model.WeightUnit
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Pure JVM encoder/decoder, validator, and entity mapper for LiftIQ JSON backups.
 */
object BackupCodec {

    private const val INVALID_BACKUP_MESSAGE = "This file isn't a valid LiftIQ backup"
    private const val NEWER_VERSION_MESSAGE = "This backup was made by a newer version of LiftIQ"

    const val MAX_JSON_DEPTH = 32
    const val MAX_EXERCISES = 500
    const val MAX_ROUTINES = 200
    const val MAX_ROUTINE_EXERCISES = 4_000
    const val MAX_SESSIONS = 10_000
    const val MAX_SETS = 100_000

    const val MAX_ID_LENGTH = 128
    const val MAX_NAME_LENGTH = 120
    const val MAX_NOTE_LENGTH = 1_000
    const val MAX_INSTRUCTION_STEPS = 50
    const val MAX_TARGETS_PER_LIST = 50

    const val MIN_WEIGHT_KG = 0.0
    const val MAX_WEIGHT_KG = WeightUnit.MAX_SET_WEIGHT_KG
    const val MIN_REPS = 1
    const val MAX_REPS = 1_000
    const val MIN_RPE = 1.0
    const val MAX_RPE = 10.0
    const val MIN_TARGET_SETS = 1
    const val MAX_TARGET_SETS = 50
    const val MIN_REST_SECONDS = 15
    const val MAX_REST_SECONDS = 600
    const val MAX_ROUTINE_SET_TEMPLATES = 50

    const val MIN_RECOVERY_WEIGHT_KG = 20.0
    const val MAX_RECOVERY_WEIGHT_KG = 400.0
    const val MIN_RECOVERY_SLEEP_HOURS = 0.0
    const val MAX_RECOVERY_SLEEP_HOURS = 24.0
    const val MIN_RECOVERY_RHR_BPM = 25.0
    const val MAX_RECOVERY_RHR_BPM = 220.0

    private val json: Json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun buildDocument(
        snapshot: LocalDatabaseSnapshot,
        recoveryOverride: BackupRecoveryOverride?,
        appVersionName: String?,
        exportedAtEpochMs: Long
    ): BackupDocument = BackupDocument(
        format = BACKUP_FORMAT,
        schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
        appVersionName = appVersionName,
        exportedAtEpochMs = exportedAtEpochMs,
        exercises = snapshot.exercises.map { it.toBackup() },
        routines = snapshot.routines.map { it.toBackup() },
        routineExercises = snapshot.routineExercises.map { it.toBackup() },
        sessions = snapshot.sessions.map { it.toBackup() },
        sets = snapshot.sets.map { it.toBackup() },
        recoveryOverride = recoveryOverride?.sanitized()
    )

    fun encode(document: BackupDocument): String = json.encodeToString(document)

    fun decode(rawJson: String): BackupDocument {
        validateJsonNestingDepth(rawJson, MAX_JSON_DEPTH)

        val root = try {
            json.parseToJsonElement(rawJson) as? JsonObject
                ?: throw BackupException(INVALID_BACKUP_MESSAGE)
        } catch (e: SerializationException) {
            throw BackupException(INVALID_BACKUP_MESSAGE, e)
        } catch (e: IllegalArgumentException) {
            throw BackupException(INVALID_BACKUP_MESSAGE, e)
        }

        // Validate format and schemaVersion before decoding the body so backups from newer
        // versions with changed fields still report the newer-version error.
        val formatPrimitive = root["format"] as? JsonPrimitive
        if (formatPrimitive == null || !formatPrimitive.isString || formatPrimitive.content != BACKUP_FORMAT) {
            throw BackupException(INVALID_BACKUP_MESSAGE)
        }

        val versionPrimitive = root["schemaVersion"] as? JsonPrimitive
        val schemaVersion = versionPrimitive
            ?.takeIf { !it.isString }
            ?.content
            ?.toIntOrNull()
            ?: throw BackupException(INVALID_BACKUP_MESSAGE)

        if (schemaVersion > SUPPORTED_BACKUP_SCHEMA_VERSION) {
            throw BackupException(NEWER_VERSION_MESSAGE)
        }
        if (schemaVersion < 1) {
            throw BackupException(INVALID_BACKUP_MESSAGE)
        }

        val document = try {
            json.decodeFromJsonElement<BackupDocument>(root)
        } catch (e: SerializationException) {
            throw BackupException(INVALID_BACKUP_MESSAGE, e)
        } catch (e: IllegalArgumentException) {
            throw BackupException(INVALID_BACKUP_MESSAGE, e)
        }

        validateDocument(document)
        return document
    }

    internal fun validateJsonNestingDepth(rawJson: String, maxDepth: Int = MAX_JSON_DEPTH) {
        var depth = 0
        var inString = false
        var escaped = false
        for (i in rawJson.indices) {
            val ch = rawJson[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '{', '[' -> {
                        depth += 1
                        if (depth > maxDepth) {
                            throw BackupException("This backup file is too deeply nested.")
                        }
                    }
                    '}', ']' -> {
                        if (depth > 0) depth -= 1
                    }
                }
            }
        }
    }

    private fun validateDocument(document: BackupDocument) {
        document.appVersionName?.let { version ->
            requireBackup(version.length <= MAX_NAME_LENGTH) {
                "Backup version name is too long (max $MAX_NAME_LENGTH characters)."
            }
        }

        requireBackup(document.exercises.size <= MAX_EXERCISES) {
            "Backup contains too many exercises (max $MAX_EXERCISES)."
        }
        requireBackup(document.routines.size <= MAX_ROUTINES) {
            "Backup contains too many routines (max $MAX_ROUTINES)."
        }
        requireBackup(document.routineExercises.size <= MAX_ROUTINE_EXERCISES) {
            "Backup contains too many routine exercises (max $MAX_ROUTINE_EXERCISES)."
        }
        requireBackup(document.sessions.size <= MAX_SESSIONS) {
            "Backup contains too many workout sessions (max $MAX_SESSIONS)."
        }
        requireBackup(document.sets.size <= MAX_SETS) {
            "Backup contains too many workout sets (max $MAX_SETS)."
        }

        document.exercises.forEach { exercise ->
            validateId(exercise.id, "Exercise ID")
            requireBackup(exercise.name.length <= MAX_NAME_LENGTH) {
                "Exercise name is too long (max $MAX_NAME_LENGTH characters)."
            }
            requireBackup(exercise.muscleGroup.length <= MAX_NAME_LENGTH) {
                "Exercise muscle group is too long (max $MAX_NAME_LENGTH characters)."
            }
            requireBackup(exercise.equipment.length <= MAX_NAME_LENGTH) {
                "Exercise equipment is too long (max $MAX_NAME_LENGTH characters)."
            }
            exercise.movementPattern?.let { pattern ->
                requireBackup(pattern.length <= MAX_NAME_LENGTH) {
                    "Exercise movement pattern is too long (max $MAX_NAME_LENGTH characters)."
                }
            }
            exercise.emphasis?.let { emphasis ->
                requireBackup(emphasis.length <= MAX_NAME_LENGTH) {
                    "Exercise emphasis is too long (max $MAX_NAME_LENGTH characters)."
                }
            }
            exercise.parentExerciseId?.let { parentId ->
                requireBackup(parentId.length <= MAX_ID_LENGTH) {
                    "Exercise parent ID is too long (max $MAX_ID_LENGTH characters)."
                }
                val normalizedParentId = parentId.trim()
                if (normalizedParentId.isNotEmpty()) {
                    requireBackup(normalizedParentId != exercise.id) {
                        "Exercise parent ID cannot reference itself."
                    }
                }
            }
            exercise.variationLabel?.let { label ->
                requireBackup(label.length <= MAX_NAME_LENGTH) {
                    "Exercise variation label is too long (max $MAX_NAME_LENGTH characters)."
                }
            }
            exercise.primaryTargets?.let { targets ->
                requireBackup(targets.size <= MAX_TARGETS_PER_LIST && targets.all { it.length <= MAX_NAME_LENGTH }) {
                    "Exercise primary targets exceed allowed limits."
                }
            }
            exercise.secondaryTargets?.let { targets ->
                requireBackup(targets.size <= MAX_TARGETS_PER_LIST && targets.all { it.length <= MAX_NAME_LENGTH }) {
                    "Exercise secondary targets exceed allowed limits."
                }
            }
            requireBackup(exercise.instructions.size <= MAX_INSTRUCTION_STEPS) {
                "Exercise instructions contain too many steps (max $MAX_INSTRUCTION_STEPS)."
            }
            var totalInstructionLength = 0
            for (step in exercise.instructions) {
                requireBackup(step.length <= MAX_NOTE_LENGTH) {
                    "Exercise instruction step is too long (max $MAX_NOTE_LENGTH characters)."
                }
                totalInstructionLength += step.length
                requireBackup(totalInstructionLength <= MAX_NOTE_LENGTH) {
                    "Exercise instructions are too long (max $MAX_NOTE_LENGTH characters)."
                }
            }
        }

        document.routines.forEach { routine ->
            validateId(routine.id, "Routine ID")
            requireBackup(routine.name.length <= MAX_NAME_LENGTH) {
                "Routine name is too long (max $MAX_NAME_LENGTH characters)."
            }
        }

        document.routineExercises.forEach { item ->
            validateId(item.routineId, "Routine exercise routine ID")
            validateId(item.exerciseId, "Routine exercise ID")
            requireBackup(item.position >= 0) {
                "Routine exercise position must be non-negative."
            }
            requireBackup(item.targetSets in MIN_TARGET_SETS..MAX_TARGET_SETS) {
                "Routine target sets must be between $MIN_TARGET_SETS and $MAX_TARGET_SETS."
            }
            requireBackup(item.restSeconds in MIN_REST_SECONDS..MAX_REST_SECONDS) {
                "Routine rest seconds must be between $MIN_REST_SECONDS and $MAX_REST_SECONDS."
            }
            item.setTemplates?.let { templates ->
                requireBackup(templates.size <= MAX_ROUTINE_SET_TEMPLATES) {
                    "Routine set templates exceed allowed limit (max $MAX_ROUTINE_SET_TEMPLATES)."
                }
                templates.forEach { template ->
                    validateOptionalRange(
                        template.weightKg,
                        MIN_WEIGHT_KG,
                        MAX_WEIGHT_KG,
                        "Routine set template weight"
                    )
                    requireBackup(template.reps in MIN_REPS..MAX_REPS) {
                        "Routine set template reps must be between $MIN_REPS and $MAX_REPS."
                    }
                }
            }
        }

        document.sessions.forEach { session ->
            validateId(session.id, "Session ID")
            requireBackup(session.title.length <= MAX_NAME_LENGTH) {
                "Session title is too long (max $MAX_NAME_LENGTH characters)."
            }
            session.routineId?.let { validateId(it, "Session routine ID") }
            val endedAt = session.endedAtEpochMs
            requireBackup(endedAt == null || endedAt >= session.startedAtEpochMs) {
                "Session end time cannot be earlier than its start time."
            }
        }

        document.sets.forEach { set ->
            validateId(set.id, "Set ID")
            validateId(set.sessionId, "Set session ID")
            validateId(set.exerciseId, "Set exercise ID")
            requireBackup(set.weightKg.isFinite() && set.weightKg in MIN_WEIGHT_KG..MAX_WEIGHT_KG) {
                "Set weight must be between $MIN_WEIGHT_KG and $MAX_WEIGHT_KG kg."
            }
            requireBackup(set.reps in MIN_REPS..MAX_REPS) {
                "Set reps must be between $MIN_REPS and $MAX_REPS."
            }
            requireBackup(set.rpe.isFinite() && set.rpe in MIN_RPE..MAX_RPE) {
                "Set RPE must be between $MIN_RPE and $MAX_RPE."
            }
        }

        document.recoveryOverride?.let { override ->
            validateOptionalRange(
                override.weightKg,
                MIN_RECOVERY_WEIGHT_KG,
                MAX_RECOVERY_WEIGHT_KG,
                "Recovery weight"
            )
            validateOptionalRange(
                override.sleepHours,
                MIN_RECOVERY_SLEEP_HOURS,
                MAX_RECOVERY_SLEEP_HOURS,
                "Recovery sleep hours"
            )
            validateOptionalRange(
                override.rhrBpm,
                MIN_RECOVERY_RHR_BPM,
                MAX_RECOVERY_RHR_BPM,
                "Recovery resting heart rate"
            )
            validateOptionalRange(
                override.baselineRhrBpm,
                MIN_RECOVERY_RHR_BPM,
                MAX_RECOVERY_RHR_BPM,
                "Recovery baseline resting heart rate"
            )
        }
    }

    private fun validateId(id: String, label: String) {
        requireBackup(id.isNotBlank() && id.length <= MAX_ID_LENGTH) {
            "$label must be non-blank and at most $MAX_ID_LENGTH characters."
        }
    }

    private fun validateOptionalRange(value: Double?, min: Double, max: Double, label: String) {
        if (value == null) return
        requireBackup(value.isFinite() && value in min..max) {
            "$label must be between $min and $max."
        }
    }

    private inline fun requireBackup(condition: Boolean, message: () -> String) {
        if (!condition) {
            throw BackupException(message())
        }
    }

    private val starterIds: Set<String> by lazy {
        StarterExercises.all.mapTo(mutableSetOf()) { it.id }
    }

    fun countsOf(document: BackupDocument): BackupCounts = BackupCounts(
        customExercises = document.exercises.count { it.id !in starterIds },
        routines = document.routines.size,
        sessions = document.sessions.size,
        sets = document.sets.size,
        includesRecoveryOverride = document.recoveryOverride != null
    )

    fun preview(rawJson: String): BackupPreview {
        val document = decode(rawJson)
        return BackupPreview(
            counts = countsOf(document),
            exportedAtEpochMs = document.exportedAtEpochMs.takeIf { it > 0L }
        )
    }

    fun suggestedFileName(
        nowEpochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val date = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        return "liftiq-backup-${DateTimeFormatter.ISO_LOCAL_DATE.format(date)}.json"
    }

    fun ExerciseEntity.toBackup(): BackupExercise = BackupExercise(
        id = id,
        name = name,
        muscleGroup = muscleGroup,
        equipment = equipment,
        isCustom = isCustom,
        movementPattern = movementPattern,
        primaryTargets = decodeTargets(primaryTargets),
        secondaryTargets = decodeTargets(secondaryTargets),
        emphasis = emphasis,
        instructions = ExerciseEntity.decodeInstructions(instructions),
        parentExerciseId = parentExerciseId?.trim()?.ifEmpty { null },
        variationLabel = variationLabel?.trim()?.ifEmpty { null }
    )

    fun BackupExercise.toEntity(): ExerciseEntity = ExerciseEntity(
        id = id,
        name = name,
        muscleGroup = muscleGroup,
        equipment = equipment,
        isCustom = isCustom,
        movementPattern = movementPattern,
        primaryTargets = encodeTargets(primaryTargets),
        secondaryTargets = encodeTargets(secondaryTargets),
        emphasis = emphasis,
        instructions = ExerciseEntity.encodeInstructions(instructions),
        parentExerciseId = parentExerciseId?.trim()?.ifEmpty { null },
        variationLabel = variationLabel?.trim()?.ifEmpty { null }
    )

    fun RoutineEntity.toBackup(): BackupRoutine = BackupRoutine(
        id = id,
        name = name,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs
    )

    fun BackupRoutine.toEntity(): RoutineEntity = RoutineEntity(
        id = id,
        name = name,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs
    )

    fun RoutineExerciseEntity.toBackup(): BackupRoutineExercise {
        val decodedTemplates = RoutineExerciseEntity.decodeSetTemplates(setTemplatesJson)
        return BackupRoutineExercise(
            routineId = routineId,
            position = position,
            exerciseId = exerciseId,
            targetSets = targetSets,
            restSeconds = restSeconds,
            setTemplates = decodedTemplates
                .takeIf { it.isNotEmpty() }
                ?.map { BackupRoutineSetTemplate(weightKg = it.weightKg, reps = it.reps) }
        )
    }

    fun BackupRoutineExercise.toEntity(): RoutineExerciseEntity = RoutineExerciseEntity(
        routineId = routineId,
        position = position,
        exerciseId = exerciseId,
        targetSets = targetSets,
        restSeconds = restSeconds,
        setTemplatesJson = setTemplates
            ?.map { RoutineSetTemplate(weightKg = it.weightKg, reps = it.reps) }
            ?.let { RoutineExerciseEntity.encodeSetTemplates(it) }
    )

    fun WorkoutSessionEntity.toBackup(): BackupSession = BackupSession(
        id = id,
        title = title,
        startedAtEpochMs = startedAtEpochMs,
        endedAtEpochMs = endedAtEpochMs,
        routineId = routineId
    )

    fun BackupSession.toEntity(): WorkoutSessionEntity = WorkoutSessionEntity(
        id = id,
        title = title,
        startedAtEpochMs = startedAtEpochMs,
        endedAtEpochMs = endedAtEpochMs,
        routineId = routineId
    )

    fun WorkoutSetEntity.toBackup(): BackupSet = BackupSet(
        id = id,
        sessionId = sessionId,
        exerciseId = exerciseId,
        weightKg = weightKg,
        reps = reps,
        rpe = rpe,
        performedAtEpochMs = performedAtEpochMs
    )

    fun BackupSet.toEntity(): WorkoutSetEntity = WorkoutSetEntity(
        id = id,
        sessionId = sessionId,
        exerciseId = exerciseId,
        weightKg = weightKg,
        reps = reps,
        rpe = rpe,
        performedAtEpochMs = performedAtEpochMs
    )

    private fun decodeTargets(raw: String?): List<String>? {
        if (raw == null) return null
        if (raw.isBlank()) return emptyList()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun encodeTargets(targets: List<String>?): String? {
        if (targets == null) return null
        return targets.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(",")
    }

    private fun BackupRecoveryOverride.sanitized(): BackupRecoveryOverride = BackupRecoveryOverride(
        weightKg = weightKg?.takeIf { it.isFinite() },
        sleepHours = sleepHours?.takeIf { it.isFinite() },
        rhrBpm = rhrBpm?.takeIf { it.isFinite() },
        baselineRhrBpm = baselineRhrBpm?.takeIf { it.isFinite() }
    )
}
