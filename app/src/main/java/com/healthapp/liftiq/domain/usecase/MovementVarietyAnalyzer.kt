package com.healthapp.liftiq.domain.usecase

import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.MovementPattern

data class MovementOverlap(
    val pattern: MovementPattern,
    val exercises: List<Exercise>,
    val suggestedPatterns: List<MovementPattern>,
    val suggestedExercises: List<Exercise>,
    val message: String
)

class MovementVarietyAnalyzer {

    fun findOverlaps(plan: List<Exercise>, library: List<Exercise>): List<MovementOverlap> {
        val uniquePlan = plan.distinctBy { it.id }
        val planIds = uniquePlan.map { it.id }.toSet()
        val coveredPatterns = uniquePlan
            .map { it.movementPattern }
            .filter { it != MovementPattern.OTHER }
            .toSet()

        val grouped = uniquePlan
            .filter { it.movementPattern != MovementPattern.OTHER }
            .groupBy { it.movementPattern }

        return grouped.entries
            .filter { (_, groupExercises) -> groupExercises.size >= 2 }
            .map { (pattern, groupExercises) ->
                val anchorGroup = groupExercises.last().muscleGroup
                val complements = MovementPattern.complementsFor(anchorGroup)
                val unusedComplements = complements.filter { it != pattern && it !in coveredPatterns }
                val suggestedPatterns = if (unusedComplements.isNotEmpty()) {
                    unusedComplements
                } else {
                    complements.filter { it != pattern }
                }

                val patternOrder = suggestedPatterns.withIndex().associate { it.value to it.index }
                val suggestedExercises = library
                    .filter { it.id !in planIds && it.movementPattern in patternOrder }
                    .sortedWith(
                        compareBy<Exercise> { patternOrder[it.movementPattern] ?: Int.MAX_VALUE }
                            .thenBy { it.name.lowercase() }
                    )
                    .take(3)

                MovementOverlap(
                    pattern = pattern,
                    exercises = groupExercises,
                    suggestedPatterns = suggestedPatterns,
                    suggestedExercises = suggestedExercises,
                    message = buildMessage(pattern, groupExercises, suggestedExercises)
                )
            }
    }

    fun overlapFor(
        candidate: Exercise,
        plan: List<Exercise>,
        library: List<Exercise>
    ): MovementOverlap? {
        if (candidate.movementPattern == MovementPattern.OTHER) return null
        val planWithoutCandidate = plan.distinctBy { it.id }.filter { it.id != candidate.id }
        if (planWithoutCandidate.none { it.movementPattern == candidate.movementPattern }) {
            return null
        }
        return findOverlaps(planWithoutCandidate + candidate, library)
            .firstOrNull { it.pattern == candidate.movementPattern }
    }

    private fun buildMessage(
        pattern: MovementPattern,
        exercises: List<Exercise>,
        suggestedExercises: List<Exercise>
    ): String {
        val names = exercises.map { it.name }
        val prefix = if (names.size == 2) {
            "${names[0]} and ${names[1]} are both ${pluralPattern(pattern)}"
        } else {
            "${formatList(names)} are all ${pluralPattern(pattern)}"
        }

        val sharedTargets = exercises
            .map { it.primaryTargets }
            .reduceOrNull { acc, list -> acc.filter { it in list } }
            .orEmpty()

        val sharedPart = if (sharedTargets.isNotEmpty()) {
            " — they hit ${formatList(sharedTargets.map { it.displayName })} the same way"
        } else {
            ""
        }

        val suggestionPart = if (suggestedExercises.isNotEmpty()) {
            val top = suggestedExercises.first()
            if (top.primaryTargets.isNotEmpty()) {
                ". Try a ${top.movementPattern.displayName} like ${top.name} to train ${formatList(top.primaryTargets.map { it.displayName })} from a different plane."
            } else {
                ". Try a ${top.movementPattern.displayName} like ${top.name} from a different plane."
            }
        } else {
            ". Consider a different movement pattern for more balanced development."
        }

        return prefix + sharedPart + suggestionPart
    }

    private fun formatList(items: List<String>): String = when (items.size) {
        0 -> ""
        1 -> items[0]
        2 -> "${items[0]} and ${items[1]}"
        else -> "${items.dropLast(1).joinToString(", ")} and ${items.last()}"
    }

    private fun pluralPattern(pattern: MovementPattern): String = when (pattern) {
        MovementPattern.HORIZONTAL_PUSH -> "Horizontal Pushes"
        MovementPattern.INCLINE_PUSH -> "Incline Pushes"
        MovementPattern.CHEST_FLY -> "Chest Flies"
        MovementPattern.VERTICAL_PUSH -> "Vertical Pushes"
        MovementPattern.SHOULDER_ABDUCTION -> "Lateral Raises"
        MovementPattern.REAR_DELT_FLY -> "Rear-Delt Flies"
        MovementPattern.VERTICAL_PULL -> "Vertical Pulls"
        MovementPattern.HORIZONTAL_PULL -> "Horizontal Pulls"
        MovementPattern.HIP_HINGE -> "Hip Hinges"
        MovementPattern.HIP_THRUST -> "Hip Extensions"
        MovementPattern.SHRUG -> "Shrugs"
        MovementPattern.SQUAT -> "Squats"
        MovementPattern.LUNGE -> "Single-Leg movements"
        MovementPattern.KNEE_EXTENSION -> "Knee Extensions"
        MovementPattern.KNEE_FLEXION -> "Knee Flexions"
        MovementPattern.CALF_RAISE -> "Calf Raises"
        MovementPattern.ELBOW_FLEXION -> "Elbow Flexions"
        MovementPattern.ELBOW_EXTENSION -> "Elbow Extensions"
        MovementPattern.WRIST_FLEXION -> "Wrist Curls"
        MovementPattern.CORE_FLEXION -> "Core Flexions"
        MovementPattern.ANTI_EXTENSION -> "Anti-Extension movements"
        MovementPattern.ANTI_ROTATION -> "Anti-Rotation movements"
        MovementPattern.ROTATION -> "Rotational movements"
        MovementPattern.CARRY -> "Carries"
        MovementPattern.OTHER -> "Unclassified movements"
    }
}
