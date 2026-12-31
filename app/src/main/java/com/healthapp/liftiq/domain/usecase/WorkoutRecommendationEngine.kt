package com.healthapp.liftiq.domain.usecase

import com.healthapp.liftiq.domain.model.ExerciseRecommendation
import com.healthapp.liftiq.domain.model.ReadinessState
import com.healthapp.liftiq.domain.model.RecoveryMetrics
import com.healthapp.liftiq.domain.model.TrainingGoal
import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.domain.model.WorkoutSet
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.roundToLong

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

    fun effectiveWeeklyJunkThreshold(
        readiness: ReadinessState,
        goal: TrainingGoal = TrainingGoal.HYPERTROPHY
    ): Int {
        return if (goal == TrainingGoal.HYPERTROPHY) {
            if (readiness == ReadinessState.FATIGUED) fatiguedWeeklyJunkThreshold else defaultWeeklyJunkThreshold
        } else {
            if (readiness == ReadinessState.FATIGUED) goal.fatiguedWeeklyJunkThreshold else goal.defaultWeeklyJunkThreshold
        }
    }

    fun recommend(
        history: List<WorkoutSet>,
        weeklyMuscleGroupSets: Int = 0,
        recovery: RecoveryMetrics? = null,
        goal: TrainingGoal = TrainingGoal.HYPERTROPHY,
        weightUnit: WeightUnit = WeightUnit.KG
    ): ExerciseRecommendation {
        val targetMinReps = if (goal == TrainingGoal.HYPERTROPHY) minTargetReps else goal.minTargetReps
        val targetMaxReps = if (goal == TrainingGoal.HYPERTROPHY) maxTargetReps else goal.maxTargetReps
        val effectiveRpeCeiling = if (goal == TrainingGoal.HYPERTROPHY) {
            progressionRpeCeiling
        } else {
            goal.progressionRpeCeiling
        }
        val effectiveModerateRpeCeiling = if (goal == TrainingGoal.HYPERTROPHY) {
            moderateProgressionRpeCeiling
        } else {
            goal.moderateProgressionRpeCeiling
        }

        val readiness = computeReadiness(recovery)
        val readinessNote = buildReadinessContext(readiness, recovery)

        if (history.isEmpty()) {
            val initialReps = if (goal == TrainingGoal.MAINTAIN) 8 else targetMinReps
            val baselineMessage = if (goal == TrainingGoal.MAINTAIN) {
                "No logged sets yet. Maintenance baseline: start with a comfortable working weight for " +
                    "$initialReps clean reps around RPE 7."
            } else {
                "No logged sets yet. Start with a comfortable working weight for " +
                    "$initialReps clean reps around RPE 7–8 to establish your baseline."
            }
            val rationale = buildString {
                if (readinessNote != null) {
                    append(readinessNote)
                    append(" ")
                }
                append(baselineMessage)
            }
            return ExerciseRecommendation(
                suggestedWeightKg = 0.0,
                suggestedReps = initialReps,
                isJunkVolumeWarning = false,
                readinessState = readiness,
                rationale = rationale,
                goal = goal,
                weightUnit = weightUnit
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

        val effectiveWeeklyThreshold = effectiveWeeklyJunkThreshold(readiness, goal)

        val isJunkVolumeWarning = weeklyMuscleGroupSets > effectiveWeeklyThreshold &&
            isE1rmFlatOrDeclining

        val isHighFatigue = latest.rpe >= fatigueRpeThreshold ||
            hasSharpRepDrop ||
            (readiness == ReadinessState.FATIGUED && latest.rpe >= effectiveRpeCeiling)

        val suggestedWeightKg: Double
        val suggestedReps: Int
        val progressionRationale: String

        when {
            isHighFatigue -> {
                suggestedWeightKg = computeDeloadedWeightKg(latest.weightKg, weightUnit)
                suggestedReps = targetMinReps
                val trigger = when {
                    hasSharpRepDrop ->
                        "a sharp rep drop (${previousSessionBest.reps} → ${latestSessionBest.reps} reps at ≤ load)"
                    latest.rpe >= fatigueRpeThreshold ->
                        "very high effort (RPE ${formatOneDecimal(latest.rpe)})"
                    else ->
                        "fatigued readiness combined with high effort (RPE ${formatOneDecimal(latest.rpe)})"
                }
                progressionRationale =
                    "Deload 5% to ${formatWeightWithUnit(suggestedWeightKg, weightUnit)} × $suggestedReps reps due to $trigger."
            }

            goal == TrainingGoal.MAINTAIN -> {
                suggestedWeightKg = latest.weightKg
                suggestedReps = latest.reps.coerceIn(targetMinReps, targetMaxReps)
                val formattedLoad = formatWeightWithUnit(suggestedWeightKg, weightUnit)
                progressionRationale = if (readiness == ReadinessState.FATIGUED) {
                    "Maintain mode while fatigued: hold $formattedLoad × $suggestedReps reps around RPE 7 to protect recovery."
                } else {
                    "Maintain goal: hold $formattedLoad × $suggestedReps reps around RPE 7–8 to preserve strength with low fatigue."
                }
            }

            readiness == ReadinessState.FATIGUED -> {
                suggestedWeightKg = latest.weightKg
                suggestedReps = latest.reps.coerceIn(targetMinReps, targetMaxReps)
                progressionRationale =
                    "Load increases capped while fatigued. Hold ${formatWeightWithUnit(suggestedWeightKg, weightUnit)} " +
                        "and aim for $suggestedReps crisp reps."
            }

            readiness == ReadinessState.MODERATE -> {
                if (latest.reps >= targetMaxReps && latest.rpe <= effectiveModerateRpeCeiling) {
                    suggestedWeightKg = computeProgressedWeightKg(latest.weightKg, weightUnit)
                    suggestedReps = targetMinReps
                    val incrementLabel = formatIncrementWithUnit(weightUnit)
                    progressionRationale =
                        "Moderate readiness, but you hit $targetMaxReps reps at RPE ${formatOneDecimal(latest.rpe)} " +
                            "(≤ ${formatOneDecimal(effectiveModerateRpeCeiling)}). Progress +$incrementLabel " +
                            "to ${formatWeightWithUnit(suggestedWeightKg, weightUnit)} × $suggestedReps reps."
                } else {
                    suggestedWeightKg = latest.weightKg
                    suggestedReps = (latest.reps + 1).coerceIn(targetMinReps, targetMaxReps)
                    progressionRationale =
                        "Moderate readiness: hold ${formatWeightWithUnit(suggestedWeightKg, weightUnit)} and push for " +
                            "$suggestedReps reps (need $targetMaxReps reps at RPE ≤ ${formatOneDecimal(effectiveModerateRpeCeiling)} to add weight)."
                }
            }

            else -> {
                if (latest.reps >= targetMaxReps && latest.rpe <= effectiveRpeCeiling) {
                    suggestedWeightKg = computeProgressedWeightKg(latest.weightKg, weightUnit)
                    suggestedReps = targetMinReps
                    val incrementLabel = formatIncrementWithUnit(weightUnit)
                    progressionRationale =
                        "You topped out at ${latest.reps} reps at RPE ${formatOneDecimal(latest.rpe)}. " +
                            "Progress +$incrementLabel to ${formatWeightWithUnit(suggestedWeightKg, weightUnit)} × $suggestedReps reps."
                } else {
                    suggestedWeightKg = latest.weightKg
                    suggestedReps = (latest.reps + 1).coerceIn(targetMinReps, targetMaxReps)
                    progressionRationale =
                        "Hold ${formatWeightWithUnit(suggestedWeightKg, weightUnit)} and target $suggestedReps reps " +
                            "(reach $targetMaxReps reps at RPE ≤ ${formatOneDecimal(effectiveRpeCeiling)} to add weight)."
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
            rationale = rationale,
            goal = goal,
            weightUnit = weightUnit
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

    private fun computeDeloadedWeightKg(currentWeightKg: Double, weightUnit: WeightUnit): Double {
        val rawKg = (currentWeightKg * deloadFactor).coerceAtLeast(0.0)
        return when (weightUnit) {
            WeightUnit.KG -> roundToHalfKg(rawKg)
            WeightUnit.LBS -> weightUnit.toKg(round(weightUnit.fromKg(rawKg)).coerceAtLeast(0.0))
        }
    }

    private fun computeProgressedWeightKg(currentWeightKg: Double, weightUnit: WeightUnit): Double {
        return when (weightUnit) {
            WeightUnit.KG -> currentWeightKg + weightIncrementKg
            WeightUnit.LBS -> {
                val nextDisplayLbs = roundToTenth(
                    weightUnit.fromKg(currentWeightKg) + weightUnit.defaultProgressionIncrementDisplay
                )
                weightUnit.toKg(nextDisplayLbs)
            }
        }
    }

    private fun roundToHalfKg(value: Double): Double = (value * 2.0).roundToInt() / 2.0

    private fun roundToTenth(value: Double): Double = (value * 10.0).roundToLong() / 10.0

    private fun formatIncrementWithUnit(weightUnit: WeightUnit): String = when (weightUnit) {
        WeightUnit.KG -> "${formatWeight(weightIncrementKg)} ${weightUnit.symbol}"
        WeightUnit.LBS -> "${formatWeight(weightUnit.defaultProgressionIncrementDisplay)} ${weightUnit.symbol}"
    }

    private fun formatWeightWithUnit(weightKg: Double, weightUnit: WeightUnit): String =
        "${formatWeight(weightUnit.fromKg(weightKg))} ${weightUnit.symbol}"

    private fun formatOneDecimal(value: Double): String {
        val tenths = (value * 10.0).roundToLong()
        if (tenths == 0L) return "0.0"
        val sign = if (tenths < 0L) "-" else ""
        val absTenths = abs(tenths)
        return "$sign${absTenths / 10L}.${absTenths % 10L}"
    }

    private fun formatWeight(value: Double): String {
        val rounded = (value * 10.0).roundToLong()
        if (rounded == 0L) return "0"
        val sign = if (rounded < 0L) "-" else ""
        val absTenths = abs(rounded)
        return if (absTenths % 10L == 0L) {
            "$sign${absTenths / 10L}"
        } else {
            "$sign${absTenths / 10L}.${absTenths % 10L}"
        }
    }
}
