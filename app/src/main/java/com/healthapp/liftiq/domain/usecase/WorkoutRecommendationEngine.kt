package com.healthapp.liftiq.domain.usecase

import com.healthapp.liftiq.domain.model.ExerciseRecommendation
import com.healthapp.liftiq.domain.model.ReadinessState
import com.healthapp.liftiq.domain.model.RecoveryMetrics
import com.healthapp.liftiq.domain.model.WorkoutSet
import kotlin.math.abs
import kotlin.math.roundToInt

class WorkoutRecommendationEngine(
    private val minTargetReps: Int = 8,
    private val maxTargetReps: Int = 10,
    private val weightIncrementKg: Double = 2.5,
    private val defaultWeeklyJunkThreshold: Int = 16,
    private val fatiguedWeeklyJunkThreshold: Int = 14,
    private val progressionRpeCeiling: Double = 8.5,
    private val moderateProgressionRpeCeiling: Double = 8.0,
    private val fatigueRpeThreshold: Double = 9.5,
    private val deloadFactor: Double = 0.95,
    private val sharpRepDropThreshold: Int = 2
) {

    fun computeReadiness(recovery: RecoveryMetrics?): ReadinessState {
        if (recovery == null) return ReadinessState.UNKNOWN

        val sleep = recovery.sleepHours
        val rhr = recovery.restingHeartRateBpm
        val baselineRhr = recovery.baselineRhrBpm

        val isFatiguedBySleep = sleep != null && sleep < 6.0
        val isFatiguedByRhr = rhr != null && baselineRhr != null && rhr >= baselineRhr + 5.0
        if (isFatiguedBySleep || isFatiguedByRhr) {
            return ReadinessState.FATIGUED
        }

        val isModerateBySleep = sleep != null && sleep < 7.0
        val isModerateByRhr = rhr != null && baselineRhr != null && rhr >= baselineRhr + 3.0
        if (isModerateBySleep || isModerateByRhr) {
            return ReadinessState.MODERATE
        }

        return if (sleep != null || rhr != null) {
            ReadinessState.OPTIMAL
        } else {
            ReadinessState.UNKNOWN
        }
    }

    fun recommend(
        history: List<WorkoutSet>,
        weeklyMuscleGroupSets: Int = 0,
        recovery: RecoveryMetrics? = null
    ): ExerciseRecommendation {
        val readiness = computeReadiness(recovery)
        val readinessNote = buildReadinessContext(readiness, recovery)

        if (history.isEmpty()) {
            val rationale = buildString {
                if (readinessNote != null) {
                    append(readinessNote)
                    append(" ")
                }
                append(
                    "No logged sets yet. Start with a comfortable working weight for " +
                        "$minTargetReps clean reps around RPE 7–8 to establish your baseline."
                )
            }
            return ExerciseRecommendation(
                suggestedWeightKg = 0.0,
                suggestedReps = minTargetReps,
                isJunkVolumeWarning = false,
                readinessState = readiness,
                rationale = rationale
            )
        }

        val sortedHistory = history.sortedBy { it.performedAtEpochMs }
        val latest = sortedHistory.last()

        // sortedHistory is ascending by performedAtEpochMs, so each group's last entry is its latest timestamp.
        val sessionsOrdered = sortedHistory
            .groupBy { it.sessionId }
            .values
            .map { sets -> sets.last().performedAtEpochMs to sets }
            .sortedBy { (latestTimestamp, _) -> latestTimestamp }
            .map { (_, sets) -> sets }

        val latestSessionBest = sessionsOrdered.last().maxBy { it.estimatedOneRepMax }
        val previousSessionBest = if (sessionsOrdered.size >= 2) {
            sessionsOrdered[sessionsOrdered.size - 2].maxBy { it.estimatedOneRepMax }
        } else {
            null
        }

        val hasSharpRepDrop = previousSessionBest != null &&
            latestSessionBest.weightKg <= previousSessionBest.weightKg &&
            (previousSessionBest.reps - latestSessionBest.reps) >= sharpRepDropThreshold

        val isE1rmFlatOrDeclining = previousSessionBest != null &&
            latestSessionBest.estimatedOneRepMax <= previousSessionBest.estimatedOneRepMax

        val effectiveWeeklyThreshold = if (readiness == ReadinessState.FATIGUED) {
            fatiguedWeeklyJunkThreshold
        } else {
            defaultWeeklyJunkThreshold
        }

        val isJunkVolumeWarning = weeklyMuscleGroupSets > effectiveWeeklyThreshold &&
            isE1rmFlatOrDeclining

        val isHighFatigue = latest.rpe >= fatigueRpeThreshold ||
            hasSharpRepDrop ||
            (readiness == ReadinessState.FATIGUED && latest.rpe >= progressionRpeCeiling)

        val suggestedWeightKg: Double
        val suggestedReps: Int
        val progressionRationale: String

        when {
            isHighFatigue -> {
                suggestedWeightKg = roundToHalfKg((latest.weightKg * deloadFactor).coerceAtLeast(0.0))
                suggestedReps = minTargetReps
                val trigger = when {
                    hasSharpRepDrop ->
                        "a sharp rep drop (${previousSessionBest.reps} → ${latestSessionBest.reps} reps at ≤ load)"
                    latest.rpe >= fatigueRpeThreshold ->
                        "very high effort (RPE ${formatOneDecimal(latest.rpe)})"
                    else ->
                        "fatigued readiness combined with high effort (RPE ${formatOneDecimal(latest.rpe)})"
                }
                progressionRationale =
                    "Deload 5% to ${formatWeight(suggestedWeightKg)} kg × $suggestedReps reps due to $trigger."
            }

            readiness == ReadinessState.FATIGUED -> {
                suggestedWeightKg = latest.weightKg
                suggestedReps = latest.reps.coerceIn(minTargetReps, maxTargetReps)
                progressionRationale =
                    "Load increases capped while fatigued. Hold ${formatWeight(suggestedWeightKg)} kg " +
                        "and aim for $suggestedReps crisp reps."
            }

            readiness == ReadinessState.MODERATE -> {
                if (latest.reps >= maxTargetReps && latest.rpe <= moderateProgressionRpeCeiling) {
                    suggestedWeightKg = latest.weightKg + weightIncrementKg
                    suggestedReps = minTargetReps
                    progressionRationale =
                        "Moderate readiness, but you hit $maxTargetReps reps at RPE ${formatOneDecimal(latest.rpe)} " +
                            "(≤ ${formatOneDecimal(moderateProgressionRpeCeiling)}). Progress +${formatWeight(weightIncrementKg)} kg " +
                            "to ${formatWeight(suggestedWeightKg)} kg × $suggestedReps reps."
                } else {
                    suggestedWeightKg = latest.weightKg
                    suggestedReps = (latest.reps + 1).coerceIn(minTargetReps, maxTargetReps)
                    progressionRationale =
                        "Moderate readiness: hold ${formatWeight(suggestedWeightKg)} kg and push for " +
                            "$suggestedReps reps (need $maxTargetReps reps at RPE ≤ ${formatOneDecimal(moderateProgressionRpeCeiling)} to add weight)."
                }
            }

            else -> {
                if (latest.reps >= maxTargetReps && latest.rpe <= progressionRpeCeiling) {
                    suggestedWeightKg = latest.weightKg + weightIncrementKg
                    suggestedReps = minTargetReps
                    progressionRationale =
                        "You topped out at ${latest.reps} reps at RPE ${formatOneDecimal(latest.rpe)}. " +
                            "Progress +${formatWeight(weightIncrementKg)} kg to ${formatWeight(suggestedWeightKg)} kg × $suggestedReps reps."
                } else {
                    suggestedWeightKg = latest.weightKg
                    suggestedReps = (latest.reps + 1).coerceIn(minTargetReps, maxTargetReps)
                    progressionRationale =
                        "Hold ${formatWeight(suggestedWeightKg)} kg and target $suggestedReps reps " +
                            "(reach $maxTargetReps reps at RPE ≤ ${formatOneDecimal(progressionRpeCeiling)} to add weight)."
                }
            }
        }

        val rationale = buildString {
            if (readinessNote != null) {
                append(readinessNote)
                append(" ")
            }
            if (isJunkVolumeWarning) {
                append(
                    "Junk-volume alert: $weeklyMuscleGroupSets weekly sets exceeds your " +
                        "$effectiveWeeklyThreshold-set threshold with flat or declining e1RM. " +
                        "Trim excess sets and prioritize recovery. "
                )
            }
            append(progressionRationale)
        }

        return ExerciseRecommendation(
            suggestedWeightKg = suggestedWeightKg,
            suggestedReps = suggestedReps,
            isJunkVolumeWarning = isJunkVolumeWarning,
            readinessState = readiness,
            rationale = rationale
        )
    }

    private fun buildReadinessContext(
        readiness: ReadinessState,
        recovery: RecoveryMetrics?
    ): String? {
        if (recovery == null || readiness == ReadinessState.UNKNOWN) return null

        val details = mutableListOf<String>()
        recovery.sleepHours?.let { details.add("${formatOneDecimal(it)}h sleep") }
        val rhr = recovery.restingHeartRateBpm
        val baseRhr = recovery.baselineRhrBpm
        if (rhr != null && baseRhr != null) {
            val delta = rhr - baseRhr
            val sign = if (delta >= 0.0) "+" else ""
            details.add("RHR ${formatOneDecimal(rhr)} bpm (${sign}${formatOneDecimal(delta)} vs baseline)")
        } else if (rhr != null) {
            details.add("RHR ${formatOneDecimal(rhr)} bpm")
        }

        val detailSuffix = if (details.isNotEmpty()) " (${details.joinToString(", ")})" else ""
        val label = when (readiness) {
            ReadinessState.OPTIMAL -> "Readiness: Optimal"
            ReadinessState.MODERATE -> "Readiness: Moderate"
            ReadinessState.FATIGUED -> "Readiness: Fatigued"
            ReadinessState.UNKNOWN -> "Readiness: Unknown"
        }
        return "$label$detailSuffix."
    }

    private fun roundToHalfKg(value: Double): Double = (value * 2.0).roundToInt() / 2.0

    private fun formatOneDecimal(value: Double): String {
        val tenths = (value * 10.0).roundToInt()
        val whole = tenths / 10
        val frac = abs(tenths % 10)
        return "$whole.$frac"
    }

    private fun formatWeight(value: Double): String {
        val rounded = (value * 10.0).roundToInt()
        return if (rounded % 10 == 0) {
            "${rounded / 10}"
        } else {
            formatOneDecimal(value)
        }
    }
}
