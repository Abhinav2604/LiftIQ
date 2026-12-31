package com.healthapp.liftiq.domain.usecase

import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.TargetMuscle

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
        val planBaseIds = uniquePlan.map { it.baseExerciseId }.toSet()
        val coveredPatterns = uniquePlan
            .map { it.movementPattern }
            .filter { it != MovementPattern.OTHER }
            .toSet()

        val grouped = uniquePlan.groupBy { it.movementPattern }

        return grouped.entries
            .mapNotNull { (pattern, groupExercises) ->
                val overlapping = groupExercises.filter { ex ->
                    groupExercises.any { other -> conflicts(ex, other) }
                }
                if (overlapping.size < 2) return@mapNotNull null

                val sharedTargets = overlapping
                    .map { it.primaryTargets.toSet() }
                    .reduceOrNull { acc, set -> acc intersect set }
                    .orEmpty()
                    .sortedBy { it.ordinal }

                val groupCounts = overlapping.groupingBy { it.muscleGroup }.eachCount()
                val maxCount = groupCounts.values.maxOrNull() ?: 0
                val tiedGroups = groupCounts.filterValues { it == maxCount }.keys
                val preferredSharedGroup = sharedTargets.firstOrNull()?.muscleGroup
                val anchorGroup = if (preferredSharedGroup != null && preferredSharedGroup in tiedGroups) {
                    preferredSharedGroup
                } else {
                    tiedGroups.minBy { it.ordinal }
                }

                val complements = MovementPattern.complementsFor(anchorGroup)
                val unusedComplements = complements.filter { it != pattern && it !in coveredPatterns }
                val suggestedPatterns = if (unusedComplements.isNotEmpty()) {
                    unusedComplements
                } else {
                    complements.filter { it != pattern }
                }

                val patternOrder = suggestedPatterns.withIndex().associate { it.value to it.index }
                val candidates = library.filter {
                    it.id !in planIds &&
                        it.baseExerciseId !in planBaseIds &&
                        it.movementPattern in patternOrder
                }
                val sameGroupCandidates = candidates.filter { it.muscleGroup == anchorGroup }
                val suggestedExercises = sameGroupCandidates.ifEmpty { candidates }
                    .sortedWith(
                        compareBy<Exercise> { it.isVariation }
                            .thenBy { patternOrder[it.movementPattern] ?: Int.MAX_VALUE }
                            .thenBy { it.name.lowercase() }
                    )
                    .distinctBy { it.baseExerciseId }
                    .take(3)

                MovementOverlap(
                    pattern = pattern,
                    exercises = overlapping,
                    suggestedPatterns = suggestedPatterns,
                    suggestedExercises = suggestedExercises,
                    message = buildMessage(
                        pattern = pattern,
                        overlapping = overlapping,
                        anchorGroup = anchorGroup,
                        sharedTargets = sharedTargets,
                        suggestedExercises = suggestedExercises
                    )
                )
            }
    }

    fun overlapFor(
        candidate: Exercise,
        plan: List<Exercise>,
        library: List<Exercise>
    ): MovementOverlap? {
        val planWithoutCandidate = plan.distinctBy { it.id }.filter { it.id != candidate.id }
        if (planWithoutCandidate.none { conflicts(candidate, it) }) {
            return null
        }
        return findOverlaps(planWithoutCandidate + candidate, library)
            .firstOrNull { overlap ->
                overlap.pattern == candidate.movementPattern &&
                    overlap.exercises.any { it.id == candidate.id }
            }
    }

    fun overlapWarningsFor(
        existing: List<Exercise>,
        candidates: List<Exercise>
    ): Map<String, String> {
        val uniqueExisting = existing.distinctBy { it.id }
        val existingIds = uniqueExisting.mapTo(HashSet()) { it.id }
        return buildMap {
            candidates.forEach { candidate ->
                if (candidate.id !in existingIds) {
                    val match = uniqueExisting.firstOrNull { conflicts(candidate, it) }
                    if (match != null) {
                        put(candidate.id, "Similar to ${match.name}")
                    }
                }
            }
        }
    }

    private fun conflicts(a: Exercise, b: Exercise): Boolean {
        if (a.id == b.id) return false
        if (a.baseExerciseId == b.baseExerciseId) return true
        if (a.movementPattern == MovementPattern.OTHER || a.movementPattern != b.movementPattern) {
            return false
        }
        if (areComplementaryPair(a, b)) return false
        if (a.primaryTargets.isNotEmpty() && b.primaryTargets.isNotEmpty()) {
            return a.primaryTargets.any { it in b.primaryTargets }
        }
        return true
    }

    private fun areComplementaryPair(a: Exercise, b: Exercise): Boolean {
        val idA = a.baseExerciseId
        val idB = b.baseExerciseId
        if ((idA in FREE_WEIGHT_SQUATS && idB in MACHINE_SQUATS) ||
            (idB in FREE_WEIGHT_SQUATS && idA in MACHINE_SQUATS)
        ) {
            return true
        }
        if ((idA in LOW_AXIAL_HINGES && idB in HEAVY_BARBELL_HINGES) ||
            (idB in LOW_AXIAL_HINGES && idA in HEAVY_BARBELL_HINGES)
        ) {
            return true
        }
        return pairKey(idA, idB) in COMPLEMENTARY_PAIRS
    }

    private fun buildMessage(
        pattern: MovementPattern,
        overlapping: List<Exercise>,
        anchorGroup: MuscleGroup,
        sharedTargets: List<TargetMuscle>,
        suggestedExercises: List<Exercise>
    ): String {
        val names = overlapping.map { it.name }
        val quantifier = if (names.size == 2) "both" else "all"
        val prefix = "${formatList(names)} are $quantifier ${pluralPattern(pattern)}"

        val sharedPart = if (sharedTargets.isNotEmpty()) {
            " — they $quantifier emphasize ${formatList(sharedTargets.map { it.displayName })}"
        } else {
            ""
        }

        val suggestionPart = if (suggestedExercises.isNotEmpty()) {
            val top = suggestedExercises.first()
            val article = indefiniteArticle(top.movementPattern.displayName)
            val topTargets = top.primaryTargets.map { it.displayName }
            val overlappingMuscles = overlapping.flatMap { it.primaryTargets }.toSet()
            val sharesTarget = top.primaryTargets.any { it in overlappingMuscles } ||
                top.secondaryTargets.any { it in overlappingMuscles }
            when {
                sharesTarget && topTargets.isNotEmpty() ->
                    ". Try $article ${top.movementPattern.displayName} like ${top.name} to train ${formatList(topTargets)} from a different angle."
                topTargets.isNotEmpty() ->
                    ". Try $article ${top.movementPattern.displayName} like ${top.name} to balance your ${anchorGroup.displayName.lowercase()} work with ${formatList(topTargets)}."
                else ->
                    ". Try $article ${top.movementPattern.displayName} like ${top.name} for more movement variety."
            }
        } else {
            ". Consider a different movement pattern for more balanced development."
        }

        return prefix + sharedPart + suggestionPart
    }

    private fun indefiniteArticle(phrase: String): String {
        val first = phrase.trimStart().firstOrNull()?.lowercaseChar()
        return if (first in VOWELS) "an" else "a"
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
        MovementPattern.DECLINE_PUSH -> "Decline / Dip pushes"
        MovementPattern.CHEST_FLY -> "Chest Flies"
        MovementPattern.VERTICAL_PUSH -> "Vertical Pushes"
        MovementPattern.SHOULDER_ABDUCTION -> "Lateral Raises"
        MovementPattern.UPRIGHT_PULL -> "Upright Pulls"
        MovementPattern.REAR_DELT_FLY -> "Rear-Delt Flies"
        MovementPattern.EXTERNAL_ROTATION_PULL -> "External Rotation pulls"
        MovementPattern.VERTICAL_PULL -> "Vertical Pulls"
        MovementPattern.HORIZONTAL_PULL -> "Horizontal Pulls"
        MovementPattern.LAT_PULLOVER -> "Lat Pullovers"
        MovementPattern.HIP_HINGE -> "Hip Hinges"
        MovementPattern.HIP_THRUST -> "Hip Thrusts"
        MovementPattern.SHRUG -> "Shrugs"
        MovementPattern.SQUAT -> "Squats"
        MovementPattern.LUNGE -> "Single-Leg movements"
        MovementPattern.KNEE_EXTENSION -> "Knee Extensions"
        MovementPattern.KNEE_FLEXION -> "Knee Flexions"
        MovementPattern.CALF_RAISE -> "Calf Raises"
        MovementPattern.ELBOW_FLEXION -> "Elbow Flexions"
        MovementPattern.ELBOW_EXTENSION -> "Elbow Extensions"
        MovementPattern.COMPOUND_TRICEPS -> "Compound Triceps presses"
        MovementPattern.WRIST_FLEXION -> "Wrist Curls"
        MovementPattern.CORE_FLEXION -> "Core Flexions"
        MovementPattern.ANTI_EXTENSION -> "Anti-Extension movements"
        MovementPattern.ANTI_LATERAL_FLEXION -> "Anti-Lateral Flexion movements"
        MovementPattern.ANTI_ROTATION -> "Anti-Rotation movements"
        MovementPattern.ROTATION -> "Rotational movements"
        MovementPattern.CARRY -> "Carries"
        MovementPattern.OTHER -> "Unclassified movements"
    }

    private companion object {
        val VOWELS = setOf('a', 'e', 'i', 'o', 'u')
        val FREE_WEIGHT_SQUATS = setOf("back_squat", "front_squat", "goblet_squat")
        val MACHINE_SQUATS = setOf("leg_press", "hack_squat")
        val LOW_AXIAL_HINGES = setOf("kettlebell_swing", "back_extension")
        val HEAVY_BARBELL_HINGES = setOf("deadlift", "romanian_deadlift", "sumo_deadlift", "rack_pull")
        val COMPLEMENTARY_PAIRS = setOf(
            pairKey("standing_calf_raise", "seated_calf_raise"),
            pairKey("overhead_triceps_extension", "triceps_pushdown"),
            pairKey("overhead_triceps_extension", "triceps_kickback"),
            pairKey("incline_dumbbell_curl", "preacher_curl"),
            pairKey("seated_leg_curl", "leg_curl"),
            pairKey("seated_leg_curl", "nordic_curl"),
            pairKey("landmine_press", "incline_dumbbell_press"),
            pairKey("landmine_press", "incline_barbell_bench")
        )

        fun pairKey(a: String, b: String): Pair<String, String> =
            if (a <= b) a to b else b to a
    }
}
