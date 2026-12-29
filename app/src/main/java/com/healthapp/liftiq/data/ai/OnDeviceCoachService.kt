package com.healthapp.liftiq.data.ai

import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.ExerciseRecommendation
import com.healthapp.liftiq.domain.model.RecoveryMetrics
import com.healthapp.liftiq.domain.model.WorkoutSet
import kotlinx.coroutines.flow.Flow

enum class CoachModelStatus {
    AVAILABLE,
    DOWNLOADABLE,
    DOWNLOADING,
    UNAVAILABLE
}

sealed interface CoachDownloadProgress {
    data object Started : CoachDownloadProgress
    data class Progress(val bytesDownloaded: Long) : CoachDownloadProgress
    data object Completed : CoachDownloadProgress
    data class Failed(val message: String) : CoachDownloadProgress
}

data class CoachResult(
    val text: String,
    val generatedOnDevice: Boolean,
    val statusMessage: String? = null,
    val modelStatus: CoachModelStatus? = null
)

interface OnDeviceCoachService {
    suspend fun checkStatus(): CoachModelStatus
    fun downloadModel(): Flow<CoachDownloadProgress>
    suspend fun generateCoachingNote(
        exercise: Exercise,
        recommendation: ExerciseRecommendation,
        recentSets: List<WorkoutSet>,
        recovery: RecoveryMetrics?
    ): CoachResult
    fun close()
}
