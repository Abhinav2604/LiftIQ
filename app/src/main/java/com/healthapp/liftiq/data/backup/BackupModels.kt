package com.healthapp.liftiq.data.backup

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val BACKUP_FORMAT = "liftiq-backup"
const val SUPPORTED_BACKUP_SCHEMA_VERSION = 1

@Serializable
data class BackupDocument(
    @SerialName("format") val format: String = "",
    @SerialName("schemaVersion") val schemaVersion: Int = 0,
    @SerialName("appVersionName") val appVersionName: String? = null,
    @SerialName("exportedAtEpochMs") val exportedAtEpochMs: Long = 0L,
    @SerialName("exercises") val exercises: List<BackupExercise> = emptyList(),
    @SerialName("routines") val routines: List<BackupRoutine> = emptyList(),
    @SerialName("routineExercises") val routineExercises: List<BackupRoutineExercise> = emptyList(),
    @SerialName("sessions") val sessions: List<BackupSession> = emptyList(),
    @SerialName("sets") val sets: List<BackupSet> = emptyList(),
    @SerialName("recoveryOverride") val recoveryOverride: BackupRecoveryOverride? = null
)

@Serializable
data class BackupExercise(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("muscleGroup") val muscleGroup: String,
    @SerialName("equipment") val equipment: String,
    @SerialName("isCustom") val isCustom: Boolean = false,
    @SerialName("movementPattern") val movementPattern: String? = null,
    @SerialName("primaryTargets") val primaryTargets: List<String>? = null,
    @SerialName("secondaryTargets") val secondaryTargets: List<String>? = null,
    @SerialName("emphasis") val emphasis: String? = null,
    @SerialName("instructions") val instructions: List<String> = emptyList(),
    @SerialName("parentExerciseId") val parentExerciseId: String? = null,
    @SerialName("variationLabel") val variationLabel: String? = null
)

@Serializable
data class BackupRoutine(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("createdAtEpochMs") val createdAtEpochMs: Long,
    @SerialName("updatedAtEpochMs") val updatedAtEpochMs: Long
)

@Serializable
data class BackupRoutineSetTemplate(
    @SerialName("weightKg") val weightKg: Double? = null,
    @SerialName("reps") val reps: Int = 8
)

@Serializable
data class BackupRoutineExercise(
    @SerialName("routineId") val routineId: String,
    @SerialName("position") val position: Int,
    @SerialName("exerciseId") val exerciseId: String,
    @SerialName("targetSets") val targetSets: Int,
    @SerialName("restSeconds") val restSeconds: Int = 90,
    @SerialName("setTemplates") val setTemplates: List<BackupRoutineSetTemplate>? = null
)

@Serializable
data class BackupSession(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("startedAtEpochMs") val startedAtEpochMs: Long,
    @SerialName("endedAtEpochMs") val endedAtEpochMs: Long? = null,
    @SerialName("routineId") val routineId: String? = null
)

@Serializable
data class BackupSet(
    @SerialName("id") val id: String,
    @SerialName("sessionId") val sessionId: String,
    @SerialName("exerciseId") val exerciseId: String,
    @SerialName("weightKg") val weightKg: Double,
    @SerialName("reps") val reps: Int,
    @SerialName("rpe") val rpe: Double,
    @SerialName("performedAtEpochMs") val performedAtEpochMs: Long
)

@Serializable
data class BackupRecoveryOverride(
    @SerialName("weightKg") val weightKg: Double? = null,
    @SerialName("sleepHours") val sleepHours: Double? = null,
    @SerialName("rhrBpm") val rhrBpm: Double? = null,
    @SerialName("baselineRhrBpm") val baselineRhrBpm: Double? = null
)
