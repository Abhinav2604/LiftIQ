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
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.security.MessageDigest

class AndroidDataBackupService(
    private val context: Context,
    private val database: LiftIqDatabase,
    private val recoveryRepository: RecoveryRepository
) : DataBackupService {

    private val backupDao: BackupDao = database.backupDao()
    private val previewLock = Any()
    private var lastPreview: CachedPreview? = null

    private data class CachedPreview(
        val uriString: String,
        val sha256Hex: String,
        val document: BackupDocument
    )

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
        // Encode the complete payload before opening the output stream.
        val payloadBytes = BackupCodec.encode(document).toByteArray(Charsets.UTF_8)

        writeBytesToUri(uriString, payloadBytes)

        BackupCodec.countsOf(document)
    }

    override suspend fun preview(uriString: String): BackupPreview =
        withContext(Dispatchers.IO) {
            synchronized(previewLock) {
                if (lastPreview?.uriString == uriString) {
                    lastPreview = null
                }
            }
            val rawBytes = readBytesFromUri(uriString)
            val sha256 = sha256Hex(rawBytes)
            val rawJson = rawBytes.toString(Charsets.UTF_8)
            val document = BackupCodec.decode(rawJson)
            synchronized(previewLock) {
                lastPreview = CachedPreview(
                    uriString = uriString,
                    sha256Hex = sha256,
                    document = document
                )
            }
            BackupPreview(
                counts = BackupCodec.countsOf(document),
                exportedAtEpochMs = document.exportedAtEpochMs.takeIf { it > 0L }
            )
        }

    override suspend fun importFrom(uriString: String, mode: ImportMode): ImportResult =
        withContext(Dispatchers.IO) {
            val rawBytes = readBytesFromUri(uriString)
            val sha256 = sha256Hex(rawBytes)
            val cached = synchronized(previewLock) { lastPreview }

            val document = if (cached != null && cached.uriString == uriString) {
                if (cached.sha256Hex != sha256) {
                    synchronized(previewLock) {
                        if (lastPreview?.uriString == uriString) {
                            lastPreview = null
                        }
                    }
                    throw BackupException("The backup file changed after preview. Please select it again.")
                }
                cached.document
            } else {
                BackupCodec.decode(rawBytes.toString(Charsets.UTF_8))
            }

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

            // Apply SharedPreferences change synchronously on IO only after the Room transaction commits.
            when (val action = plan.recoveryOverrideAction) {
                RecoveryOverrideAction.LeaveUnchanged -> Unit
                RecoveryOverrideAction.Clear -> recoveryRepository.clearManualOverride(
                    commitSynchronously = true
                )
                is RecoveryOverrideAction.Apply -> recoveryRepository.applyManualOverride(
                    weightKg = action.override.weightKg,
                    sleepHours = action.override.sleepHours,
                    rhrBpm = action.override.rhrBpm,
                    baselineRhrBpm = action.override.baselineRhrBpm,
                    commitSynchronously = true
                )
            }

            synchronized(previewLock) {
                if (lastPreview?.uriString == uriString) {
                    lastPreview = null
                }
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

    private fun parseContentUri(uriString: String): Uri {
        val uri = try {
            Uri.parse(uriString)
        } catch (e: Exception) {
            throw BackupException("Couldn't open the selected file", e)
        }
        if (uri.scheme != "content") {
            throw BackupException("Only content URIs are supported for backup files.")
        }
        return uri
    }

    private fun writeBytesToUri(uriString: String, content: ByteArray) {
        val outputStream = try {
            val uri = parseContentUri(uriString)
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
            outputStream.use { stream ->
                stream.write(content)
                stream.flush()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            throw BackupException("Couldn't save the backup file", e)
        }
    }

    private fun readBytesFromUri(uriString: String): ByteArray {
        val inputStream = try {
            val uri = parseContentUri(uriString)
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
            val buffer = ByteArray(IO_BUFFER_BYTES)
            val output = ByteArrayOutputStream()
            var totalRead = 0L
            inputStream.use { stream ->
                while (true) {
                    val count = stream.read(buffer)
                    if (count == -1) break
                    totalRead += count
                    if (totalRead > MAX_BACKUP_BYTES) {
                        throw BackupException("Backup file is too large (max 10 MB).")
                    }
                    output.write(buffer, 0, count)
                }
            }
            output.toByteArray()
        } catch (e: BackupException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            throw BackupException("Couldn't read the backup file", e)
        }
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hexChars = CharArray(digest.size * 2)
        val hexAlphabet = "0123456789abcdef"
        for (i in digest.indices) {
            val v = digest[i].toInt() and 0xFF
            hexChars[i * 2] = hexAlphabet[v ushr 4]
            hexChars[i * 2 + 1] = hexAlphabet[v and 0x0F]
        }
        return String(hexChars)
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

    companion object {
        const val MAX_BACKUP_BYTES: Long = 10L * 1024L * 1024L
        private const val IO_BUFFER_BYTES: Int = 8_192
    }
}
