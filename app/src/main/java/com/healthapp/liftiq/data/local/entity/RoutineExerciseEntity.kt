package com.healthapp.liftiq.data.local.entity

import androidx.room.Entity
import com.healthapp.liftiq.domain.model.RoutineSetTemplate

@Entity(
    tableName = "routine_exercises",
    primaryKeys = ["routineId", "position"]
)
data class RoutineExerciseEntity(
    val routineId: String,
    val position: Int,
    val exerciseId: String,
    val targetSets: Int,
    val restSeconds: Int = 90,
    val setTemplatesJson: String? = null
) {
    companion object {
        private const val TEMPLATE_DELIMITER = "|"
        private const val FIELD_DELIMITER = ":"
        private const val MIN_REPS = 1
        private const val MAX_REPS = 1_000

        fun encodeSetTemplates(templates: List<RoutineSetTemplate>): String? {
            if (templates.isEmpty()) return null
            return templates.joinToString(TEMPLATE_DELIMITER) { template ->
                val weight = template.weightKg
                    ?.takeIf { it.isFinite() && it >= 0.0 }
                    ?.let { if (it == 0.0) "0.0" else it.toString() }
                    .orEmpty()
                val reps = template.reps.coerceIn(MIN_REPS, MAX_REPS)
                "$weight$FIELD_DELIMITER$reps"
            }
        }

        fun decodeSetTemplates(raw: String?): List<RoutineSetTemplate> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(TEMPLATE_DELIMITER).mapNotNull { token ->
                val parts = token.split(FIELD_DELIMITER)
                if (parts.size != 2) return@mapNotNull null
                val weightPart = parts[0].trim()
                val repsPart = parts[1].trim()
                val reps = repsPart.toIntOrNull()?.coerceIn(MIN_REPS, MAX_REPS)
                    ?: return@mapNotNull null
                val weightKg = if (weightPart.isEmpty()) {
                    null
                } else {
                    val parsed = weightPart.toDoubleOrNull() ?: return@mapNotNull null
                    if (!parsed.isFinite() || parsed < 0.0) return@mapNotNull null
                    if (parsed == 0.0) 0.0 else parsed
                }
                RoutineSetTemplate(weightKg = weightKg, reps = reps)
            }
        }
    }
}
