package com.healthapp.liftiq.data.backup

import com.healthapp.liftiq.data.local.entity.ExerciseEntity
import com.healthapp.liftiq.data.local.entity.RoutineEntity
import com.healthapp.liftiq.data.local.entity.RoutineExerciseEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSessionEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSetEntity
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

    private val json: Json = Json {
        prettyPrint = true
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

        return try {
            json.decodeFromJsonElement<BackupDocument>(root)
        } catch (e: SerializationException) {
            throw BackupException(INVALID_BACKUP_MESSAGE, e)
        } catch (e: IllegalArgumentException) {
            throw BackupException(INVALID_BACKUP_MESSAGE, e)
        }
    }

    fun countsOf(document: BackupDocument): BackupCounts = BackupCounts(
        customExercises = document.exercises.count { it.isCustom },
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
        instructions = ExerciseEntity.decodeInstructions(instructions)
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
        instructions = ExerciseEntity.encodeInstructions(instructions)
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

    fun RoutineExerciseEntity.toBackup(): BackupRoutineExercise = BackupRoutineExercise(
        routineId = routineId,
        position = position,
        exerciseId = exerciseId,
        targetSets = targetSets
    )

    fun BackupRoutineExercise.toEntity(): RoutineExerciseEntity = RoutineExerciseEntity(
        routineId = routineId,
        position = position,
        exerciseId = exerciseId,
        targetSets = targetSets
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
