package com.healthapp.liftiq.data.backup

/**
 * Shared contract for user-initiated export / import of ALL LiftIQ user data
 * (exercises incl. custom ones + how-to steps, routines, workout sessions, sets,
 * and the manual recovery override) as a single JSON file chosen via the
 * Storage Access Framework (Drive, Files, etc.).
 *
 * Owned by the coordinator. Do not change signatures without coordinating.
 */
interface DataBackupService {

    /** Writes a full JSON backup to [uriString] (a SAF document Uri). */
    suspend fun exportTo(uriString: String): BackupCounts

    /**
     * Reads and validates a JSON backup from [uriString] without modifying local data,
     * returning its item counts and export timestamp for confirmation before importing.
     */
    suspend fun preview(uriString: String): BackupPreview

    /**
     * Reads a JSON backup from [uriString] and applies it atomically
     * (all-or-nothing). Throws [BackupException] with a user-facing message on
     * malformed / unsupported files; local data is left untouched in that case.
     */
    suspend fun importFrom(uriString: String, mode: ImportMode): ImportResult

    /** e.g. "liftiq-backup-2026-12-21.json" */
    fun suggestedFileName(nowEpochMs: Long = System.currentTimeMillis()): String
}

enum class ImportMode {
    /** Upsert by id. Nothing local is deleted; file rows win on id conflicts. */
    MERGE,

    /** Wipe local user data (sessions, sets, routines, custom exercises, recovery override), then restore the file. */
    REPLACE
}

data class BackupCounts(
    val customExercises: Int,
    val routines: Int,
    val sessions: Int,
    val sets: Int,
    val includesRecoveryOverride: Boolean
)

data class BackupPreview(
    val counts: BackupCounts,
    val exportedAtEpochMs: Long?
)

data class ImportResult(
    val counts: BackupCounts,
    /** Rows dropped because they referenced an exercise/session/routine missing from both the file and the device. */
    val skippedRows: Int
)

class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)
