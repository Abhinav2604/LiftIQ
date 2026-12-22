package com.healthapp.liftiq.data.backup

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.room.withTransaction
import com.healthapp.liftiq.data.health.RecoveryRepository
import com.healthapp.liftiq.data.local.LiftIqDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class AndroidDataBackupService(
    private val context: Context,
    private val database: LiftIqDatabase,
    private val recoveryRepository: RecoveryRepository
) : DataBackupService {

    private val backupDao: BackupDao = database.backupDao()

    override suspend fun exportTo(uriString: String): BackupCounts = withContext(Dispatchers.IO) {
        val snapshot = database.withTransaction { readSnapshot() }
        val recoveryOverride = if (recoveryRepository.isManualOverrideActive.value) {
            val metrics = recoveryRepository.metrics.value
            BackupRecoveryOverride(
                weightKg = metrics.latestWeightKg,
                sleepHours = metrics.sleepHours,
                rhrBpm = metrics.restingHeartRateBpm,
                baselineRhrBpm = metrics.baselineRhrBpm
            )
        } else {
            null
        }

        val document = BackupCodec.buildDocument(
            snapshot = snapshot,
            recoveryOverride = recoveryOverride,
            appVersionName = resolveAppVersionName(),
            exportedAtEpochMs = System.currentTimeMillis()
        )
        val payload = BackupCodec.encode(document)

        writeTextToUri(uriString, payload)

        BackupCodec.countsOf(document)
    }

    override suspend fun preview(uriString: String): BackupPreview =
        withContext(Dispatchers.IO) {
            val rawJson = readTextFromUri(uriString)
            BackupCodec.preview(rawJson)
        }

    override suspend fun importFrom(uriString: String, mode: ImportMode): ImportResult =
        withContext(Dispatchers.IO) {
            val rawJson = readTextFromUri(uriString)
            val document = BackupCodec.decode(rawJson)

            val plan = database.withTransaction {
                val existing = readSnapshot()
                val importPlan = BackupImportPlanner.plan(
                    document = document,
                    existing = existing,
                    mode = mode
                )
                applyPlan(importPlan)
                importPlan
            }

            // Apply SharedPreferences change only after the Room transaction commits.
            when (val action = plan.recoveryOverrideAction) {
                RecoveryOverrideAction.LeaveUnchanged -> Unit
                RecoveryOverrideAction.Clear -> recoveryRepository.clearManualOverride()
                is RecoveryOverrideAction.Apply -> recoveryRepository.applyManualOverride(
                    weightKg = action.override.weightKg,
                    sleepHours = action.override.sleepHours,
                    rhrBpm = action.override.rhrBpm,
                    baselineRhrBpm = action.override.baselineRhrBpm
                )
            }

            ImportResult(
                counts = plan.counts,
                skippedRows = plan.skippedRows
            )
        }

    override fun suggestedFileName(nowEpochMs: Long): String =
        BackupCodec.suggestedFileName(nowEpochMs)

    private suspend fun readSnapshot(): LocalDatabaseSnapshot = LocalDatabaseSnapshot(
        exercises = backupDao.getAllExercises(),
        routines = backupDao.getAllRoutines(),
        routineExercises = backupDao.getAllRoutineExercises(),
        sessions = backupDao.getAllSessions(),
        sets = backupDao.getAllSets()
    )

    private suspend fun applyPlan(plan: ImportPlan) {
        if (plan.clearExistingUserData) {
            backupDao.deleteAllWorkoutSets()
            backupDao.deleteAllRoutineExercises()
            backupDao.deleteAllRoutines()
            backupDao.deleteAllWorkoutSessions()
            backupDao.deleteCustomExercises()
        }

        if (plan.exercisesToUpsert.isNotEmpty()) {
            backupDao.upsertExercises(plan.exercisesToUpsert)
        }
        if (plan.routinesToUpsert.isNotEmpty()) {
            backupDao.upsertRoutines(plan.routinesToUpsert)
        }
        for (routineId in plan.routineIdsToClearItems) {
            backupDao.deleteRoutineExercisesForRoutine(routineId)
        }
        if (plan.routineExercisesToUpsert.isNotEmpty()) {
            backupDao.upsertRoutineExercises(plan.routineExercisesToUpsert)
        }
        if (plan.sessionsToUpsert.isNotEmpty()) {
            backupDao.upsertSessions(plan.sessionsToUpsert)
        }
        if (plan.setsToUpsert.isNotEmpty()) {
            backupDao.upsertSets(plan.setsToUpsert)
        }
        for (closure in plan.sessionsToClose) {
            backupDao.updateSessionEndedAt(closure.sessionId, closure.endedAtEpochMs)
        }
    }

    private fun writeTextToUri(uriString: String, content: String) {
        val outputStream = try {
            val uri = Uri.parse(uriString)
            context.contentResolver.openOutputStream(uri, "wt")
                ?: throw BackupException("Couldn't open the selected file")
        } catch (e: BackupException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw BackupException("Couldn't open the selected file", e)
        }

        try {
            outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(content)
                writer.flush()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            throw BackupException("Couldn't save the backup file", e)
        }
    }

    private fun readTextFromUri(uriString: String): String {
        val inputStream = try {
            val uri = Uri.parse(uriString)
            context.contentResolver.openInputStream(uri)
                ?: throw BackupException("Couldn't open the selected file")
        } catch (e: BackupException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw BackupException("Couldn't open the selected file", e)
        }

        return try {
            inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                reader.readText()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            throw BackupException("Couldn't read the backup file", e)
        }
    }

    private fun resolveAppVersionName(): String? = runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        info.versionName
    }.getOrNull()
}
