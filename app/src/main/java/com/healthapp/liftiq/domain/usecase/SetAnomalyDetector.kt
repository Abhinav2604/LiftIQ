package com.healthapp.liftiq.domain.usecase

import com.healthapp.liftiq.domain.model.WeightUnit
import com.healthapp.liftiq.domain.model.WorkoutSet
import com.healthapp.liftiq.ui.components.formatDisplayNumber
import com.healthapp.liftiq.ui.components.formatFullVolume
import com.healthapp.liftiq.ui.components.formatWeightWithUnit

data class SetTypoNudge(
    val title: String,
    val message: String
)

object SetAnomalyDetector {
    const val VOLUME_SPIKE_MULTIPLIER = 3.0
    const val WEIGHT_SPIKE_MULTIPLIER = 3.0
    const val ABSOLUTE_HIGH_WEIGHT_KG = 500.0
    const val ABSOLUTE_HIGH_SET_VOLUME_KG = 15_000.0

    fun detect(
        exerciseName: String,
        weightKg: Double,
        reps: Int,
        history: List<WorkoutSet>,
        weightUnit: WeightUnit = WeightUnit.KG
    ): SetTypoNudge? {
        if (!weightKg.isFinite() || weightKg <= 0.0 || reps <= 0) return null
        val proposedVolumeKg = weightKg * reps
        if (!proposedVolumeKg.isFinite()) return null

        val weightedHistory = history.filter { it.weightKg > 0.0 && it.reps > 0 }
        val maxHistoricalVolumeKg = weightedHistory.maxOfOrNull { it.weightKg * it.reps } ?: 0.0
        val maxHistoricalWeightKg = weightedHistory.maxOfOrNull { it.weightKg } ?: 0.0

        return when {
            maxHistoricalVolumeKg > 0.0 && proposedVolumeKg >= maxHistoricalVolumeKg * VOLUME_SPIKE_MULTIPLIER -> {
                val ratio = proposedVolumeKg / maxHistoricalVolumeKg
                SetTypoNudge(
                    title = "Double-check this set?",
                    message = "This set's volume (${formatFullVolume(proposedVolumeKg, weightUnit)}) is ${formatDisplayNumber(ratio)}× your previous best single-set volume (${formatFullVolume(maxHistoricalVolumeKg, weightUnit)}) for $exerciseName."
                )
            }
            maxHistoricalWeightKg > 0.0 && weightKg >= maxHistoricalWeightKg * WEIGHT_SPIKE_MULTIPLIER -> {
                val ratio = weightKg / maxHistoricalWeightKg
                SetTypoNudge(
                    title = "Double-check this set?",
                    message = "${formatWeightWithUnit(weightKg, weightUnit)} is ${formatDisplayNumber(ratio)}× your heaviest recorded weight (${formatWeightWithUnit(maxHistoricalWeightKg, weightUnit)}) for $exerciseName."
                )
            }
            weightKg > ABSOLUTE_HIGH_WEIGHT_KG -> {
                SetTypoNudge(
                    title = "Double-check this set?",
                    message = "${formatWeightWithUnit(weightKg, weightUnit)} is unusually heavy for a single set of $exerciseName — make sure there isn't an extra digit."
                )
            }
            proposedVolumeKg > ABSOLUTE_HIGH_SET_VOLUME_KG -> {
                SetTypoNudge(
                    title = "Double-check this set?",
                    message = "This single-set volume (${formatFullVolume(proposedVolumeKg, weightUnit)}) is unusually high for $exerciseName — double-check your weight and reps."
                )
            }
            else -> null
        }
    }
}
