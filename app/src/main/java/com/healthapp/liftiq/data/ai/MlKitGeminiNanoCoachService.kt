package com.healthapp.liftiq.data.ai

import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.ExerciseRecommendation
import com.healthapp.liftiq.domain.model.ReadinessState
import com.healthapp.liftiq.domain.model.RecoveryMetrics
import com.healthapp.liftiq.domain.model.WorkoutSet
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class MlKitGeminiNanoCoachService(
    private val modelProvider: () -> GenerativeModel = { Generation.getClient() }
) : OnDeviceCoachService {

    @Volatile
    private var client: GenerativeModel? = null

    private fun getOrCreateClient(): GenerativeModel? {
        client?.let { return it }
        return synchronized(this) {
            client ?: try {
                modelProvider().also { client = it }
            } catch (_: Throwable) {
                null
            }
        }
    }

    override suspend fun checkStatus(): CoachModelStatus {
        val model = getOrCreateClient() ?: return CoachModelStatus.UNAVAILABLE
        return try {
            when (model.checkStatus()) {
                FeatureStatus.AVAILABLE -> CoachModelStatus.AVAILABLE
                FeatureStatus.DOWNLOADABLE -> CoachModelStatus.DOWNLOADABLE
                FeatureStatus.DOWNLOADING -> CoachModelStatus.DOWNLOADING
                else -> CoachModelStatus.UNAVAILABLE
            }
        } catch (_: Throwable) {
            CoachModelStatus.UNAVAILABLE
        }
    }

    override fun downloadModel(): Flow<CoachDownloadProgress> {
        val model = getOrCreateClient()
        if (model == null) {
            return flow {
                emit(CoachDownloadProgress.Failed("On-device Gemini Nano is unavailable on this device."))
            }
        }

        return model.download()
            .map { status ->
                when (status) {
                    is DownloadStatus.DownloadStarted -> CoachDownloadProgress.Started
                    is DownloadStatus.DownloadProgress -> CoachDownloadProgress.Progress(
                        bytesDownloaded = status.totalBytesDownloaded
                    )
                    is DownloadStatus.DownloadCompleted -> CoachDownloadProgress.Completed
                    is DownloadStatus.DownloadFailed -> CoachDownloadProgress.Failed(
                        message = status.e.message ?: "Model download failed (code ${status.e.errorCode})."
                    )
                }
            }
            .catch { throwable ->
                val message = when (throwable) {
                    is GenAiException -> throwable.message ?: "GenAI error (code ${throwable.errorCode})."
                    else -> throwable.message ?: "Failed to download on-device model."
                }
                emit(CoachDownloadProgress.Failed(message))
            }
    }

    override suspend fun generateCoachingNote(
        exercise: Exercise,
        recommendation: ExerciseRecommendation,
        recentSets: List<WorkoutSet>,
        recovery: RecoveryMetrics?
    ): CoachResult {
        val fallbackText = buildFallbackNote(exercise, recommendation, recentSets, recovery)
        val status = checkStatus()
        if (status != CoachModelStatus.AVAILABLE) {
            val statusMessage = when (status) {
                CoachModelStatus.DOWNLOADABLE -> "Gemini Nano model not downloaded yet."
                CoachModelStatus.DOWNLOADING -> "Gemini Nano model is still downloading."
                CoachModelStatus.UNAVAILABLE -> "Gemini Nano is unavailable on this device."
                CoachModelStatus.AVAILABLE -> null
            }
            return CoachResult(
                text = fallbackText,
                generatedOnDevice = false,
                statusMessage = statusMessage
            )
        }

        val model = getOrCreateClient() ?: return CoachResult(
            text = fallbackText,
            generatedOnDevice = false,
            statusMessage = "Gemini Nano client could not be initialized."
        )

        return try {
            val prompt = buildGroundedPrompt(exercise, recommendation, recentSets, recovery)
            val request = generateContentRequest(TextPart(prompt)) {
                temperature = 0.2f
                maxOutputTokens = 160
            }
            val response = model.generateContent(request)
            val generatedText = response.candidates.firstOrNull()?.text?.trim()
            if (!generatedText.isNullOrBlank()) {
                CoachResult(
                    text = generatedText,
                    generatedOnDevice = true
                )
            } else {
                CoachResult(
                    text = fallbackText,
                    generatedOnDevice = false,
                    statusMessage = "Gemini Nano returned an empty response."
                )
            }
        } catch (e: GenAiException) {
            CoachResult(
                text = fallbackText,
                generatedOnDevice = false,
                statusMessage = e.message ?: "Gemini Nano error (code ${e.errorCode})."
            )
        } catch (t: Throwable) {
            CoachResult(
                text = fallbackText,
                generatedOnDevice = false,
                statusMessage = t.message ?: "Unable to run on-device coaching right now."
            )
        }
    }

    override fun close() {
        synchronized(this) {
            try {
                client?.close()
            } catch (_: Throwable) {
                // Ignore close failures during teardown.
            } finally {
                client = null
            }
        }
    }

    private fun buildGroundedPrompt(
        exercise: Exercise,
        recommendation: ExerciseRecommendation,
        recentSets: List<WorkoutSet>,
        recovery: RecoveryMetrics?
    ): String {
        val suggestedWeight = formatNumber(recommendation.suggestedWeightKg)
        val setsSummary = if (recentSets.isEmpty()) {
            "none logged yet"
        } else {
            recentSets.take(5).joinToString("; ") { set ->
                "${formatNumber(set.weightKg)} kg x ${set.reps} reps @ RPE ${formatNumber(set.rpe)}"
            }
        }

        val sleepText = recovery?.sleepHours?.let { "${formatNumber(it)} h" } ?: "unavailable"
        val rhrText = recovery?.restingHeartRateBpm?.let { "${formatNumber(it)} bpm" } ?: "unavailable"
        val baselineRhrText = recovery?.baselineRhrBpm?.let { "${formatNumber(it)} bpm" } ?: "unavailable"

        return """
            You are LiftIQ, an evidence-based strength coach running on-device.
            Write exactly 2 to 3 concise, actionable coaching sentences explaining WHY the target below makes sense.
            Do NOT contradict or change the computed suggested weight or reps.

            Exercise: ${exercise.name} (${exercise.muscleGroup.displayName}, ${exercise.equipment})
            Computed target: $suggestedWeight kg for ${recommendation.suggestedReps} reps
            Readiness state: ${recommendation.readinessState.name}
            Engine rationale: ${recommendation.rationale}
            Junk volume warning: ${if (recommendation.isJunkVolumeWarning) "YES" else "NO"}
            Recovery: sleep=$sleepText, resting HR=$rhrText, baseline RHR=$baselineRhrText
            Recent sets: $setsSummary
        """.trimIndent()
    }

    private fun buildFallbackNote(
        exercise: Exercise,
        recommendation: ExerciseRecommendation,
        recentSets: List<WorkoutSet>,
        recovery: RecoveryMetrics?
    ): String {
        val target = "${formatNumber(recommendation.suggestedWeightKg)} kg x ${recommendation.suggestedReps} reps"
        val readinessClause = when (recommendation.readinessState) {
            ReadinessState.OPTIMAL -> "Your recovery signals look strong, supporting progression on ${exercise.name}."
            ReadinessState.MODERATE -> "Your recovery looks steady, so focus on crisp technique and controlled reps on ${exercise.name}."
            ReadinessState.FATIGUED -> {
                val sleepHint = recovery?.sleepHours?.let { " with ${formatNumber(it)} h sleep" }.orEmpty()
                "Fatigue signals are elevated$sleepHint, so holding load conservatively protects performance on ${exercise.name}."
            }
            ReadinessState.UNKNOWN -> "No wearable recovery data is available yet, so this target is based on your logged lift history."
        }
        val volumeClause = if (recommendation.isJunkVolumeWarning) {
            " Recent sets show high fatigue or diminishing returns—stop once bar speed slows and keep form strict."
        } else if (recentSets.isNotEmpty()) {
            " Aim for $target with 1–2 reps in reserve and consistent tempo across your working sets."
        } else {
            " Start with $target to establish a clean working baseline with smooth reps."
        }
        return readinessClause + volumeClause
    }

    private fun formatNumber(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }
}
