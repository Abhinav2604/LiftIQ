package com.healthapp.liftiq.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SportsGymnastics
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.healthapp.liftiq.R
import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.MuscleGroup

/**
 * Explicit, R8/resource-shrinker-safe lookup for bundled transparent WebP exercise illustrations.
 * Remaining starter exercises and user-created custom exercises gracefully fall back to a
 * theme-adaptive equipment/muscle vector badge.
 */
@DrawableRes
fun exerciseArtworkRes(exerciseId: String, parentExerciseId: String? = null): Int? {
    val direct = when (exerciseId) {
    "ab_wheel_rollout" -> R.drawable.ex_ab_wheel_rollout
    "arnold_press" -> R.drawable.ex_arnold_press
    "back_extension" -> R.drawable.ex_back_extension
    "back_squat" -> R.drawable.ex_back_squat
    "band_curl" -> R.drawable.ex_band_curl
    "band_pull_apart" -> R.drawable.ex_band_pull_apart
    "barbell_curl" -> R.drawable.ex_barbell_curl
    "barbell_row" -> R.drawable.ex_barbell_row
    "barbell_shrug" -> R.drawable.ex_barbell_shrug
    "bench_press" -> R.drawable.ex_bench_press
    "bulgarian_split_squat" -> R.drawable.ex_bulgarian_split_squat
    "cable_crunch" -> R.drawable.ex_cable_crunch
    "cable_curl" -> R.drawable.ex_cable_curl
    "cable_fly" -> R.drawable.ex_cable_fly
    "cable_lateral_raise" -> R.drawable.ex_cable_lateral_raise
    "cable_woodchop" -> R.drawable.ex_cable_woodchop
    "chest_dips" -> R.drawable.ex_chest_dips
    "chest_supported_row" -> R.drawable.ex_chest_supported_row
    "close_grip_bench_press" -> R.drawable.ex_close_grip_bench_press
    "dead_bug" -> R.drawable.ex_dead_bug
    "deadlift" -> R.drawable.ex_deadlift
    "decline_bench_press" -> R.drawable.ex_decline_bench_press
    "dumbbell_bench_press" -> R.drawable.ex_dumbbell_bench_press
    "dumbbell_shoulder_press" -> R.drawable.ex_dumbbell_shoulder_press
    "face_pull" -> R.drawable.ex_face_pull
    "farmers_carry" -> R.drawable.ex_farmers_carry
    "front_squat" -> R.drawable.ex_front_squat
    "goblet_squat" -> R.drawable.ex_goblet_squat
    "hack_squat" -> R.drawable.ex_hack_squat
    "hammer_curl" -> R.drawable.ex_hammer_curl
    "hanging_leg_raise" -> R.drawable.ex_hanging_leg_raise
    "hip_thrust" -> R.drawable.ex_hip_thrust
    "incline_barbell_bench" -> R.drawable.ex_incline_barbell_bench
    "incline_dumbbell_curl" -> R.drawable.ex_incline_dumbbell_curl
    "incline_dumbbell_press" -> R.drawable.ex_incline_dumbbell_press
    "inverted_row" -> R.drawable.ex_inverted_row
    "kettlebell_swing" -> R.drawable.ex_kettlebell_swing
    "landmine_press" -> R.drawable.ex_landmine_press
    "lat_pulldown" -> R.drawable.ex_lat_pulldown
    "lateral_raise" -> R.drawable.ex_lateral_raise
    "leg_curl" -> R.drawable.ex_leg_curl
    "leg_extension" -> R.drawable.ex_leg_extension
    "leg_press" -> R.drawable.ex_leg_press
    "machine_chest_press" -> R.drawable.ex_machine_chest_press
    "machine_shoulder_press" -> R.drawable.ex_machine_shoulder_press
    "nordic_curl" -> R.drawable.ex_nordic_curl
    "overhead_press" -> R.drawable.ex_overhead_press
    "overhead_triceps_extension" -> R.drawable.ex_overhead_triceps_extension
    "pallof_press" -> R.drawable.ex_pallof_press
    "pec_deck" -> R.drawable.ex_pec_deck
    "plank" -> R.drawable.ex_plank
    "preacher_curl" -> R.drawable.ex_preacher_curl
    "pull_up" -> R.drawable.ex_pull_up
    "push_up" -> R.drawable.ex_push_up
    "rack_pull" -> R.drawable.ex_rack_pull
    "reverse_curl" -> R.drawable.ex_reverse_curl
    "reverse_pec_deck" -> R.drawable.ex_reverse_pec_deck
    "romanian_deadlift" -> R.drawable.ex_romanian_deadlift
    "russian_twist" -> R.drawable.ex_russian_twist
    "seated_cable_row" -> R.drawable.ex_seated_cable_row
    "seated_calf_raise" -> R.drawable.ex_seated_calf_raise
    "seated_leg_curl" -> R.drawable.ex_seated_leg_curl
    "side_plank" -> R.drawable.ex_side_plank
    "single_arm_dumbbell_row" -> R.drawable.ex_single_arm_dumbbell_row
    "skull_crusher" -> R.drawable.ex_skull_crusher
    "standing_calf_raise" -> R.drawable.ex_standing_calf_raise
    "step_up" -> R.drawable.ex_step_up
    "straight_arm_pulldown" -> R.drawable.ex_straight_arm_pulldown
    "sumo_deadlift" -> R.drawable.ex_sumo_deadlift
    "t_bar_row" -> R.drawable.ex_t_bar_row
    "triceps_dips" -> R.drawable.ex_triceps_dips
    "triceps_kickback" -> R.drawable.ex_triceps_kickback
    "triceps_pushdown" -> R.drawable.ex_triceps_pushdown
    "upright_row" -> R.drawable.ex_upright_row
    "walking_lunge" -> R.drawable.ex_walking_lunge
    "wrist_curl" -> R.drawable.ex_wrist_curl
    else -> null
    }
    return direct ?: parentExerciseId?.let { exerciseArtworkRes(it, null) }
}

private fun fallbackVectorFor(equipment: String, muscleGroup: MuscleGroup): ImageVector {
    val eq = equipment.trim().lowercase()
    return when {
        "machine" in eq -> Icons.Rounded.PrecisionManufacturing
        "cable" in eq -> Icons.Rounded.SportsGymnastics
        "bodyweight" in eq -> when (muscleGroup) {
            MuscleGroup.CORE -> Icons.Rounded.SelfImprovement
            MuscleGroup.LEGS -> Icons.AutoMirrored.Rounded.DirectionsRun
            else -> Icons.Rounded.AccessibilityNew
        }
        "band" in eq -> Icons.Rounded.AccessibilityNew
        else -> Icons.Rounded.FitnessCenter
    }
}

/**
 * Compact exercise illustration thumbnail for lists, pickers, active workout cards, and routine rows.
 * Renders the transparent WebP directly over the active palette's dark surface container, or a
 * clean theme-tinted vector fallback when artwork is unavailable.
 */
@Composable
fun ExerciseIconThumb(
    exercise: Exercise,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp
) {
    ExerciseIconThumb(
        exerciseId = exercise.id,
        exerciseName = exercise.name,
        equipment = exercise.equipment,
        muscleGroup = exercise.muscleGroup,
        modifier = modifier,
        size = size,
        cornerRadius = cornerRadius,
        parentExerciseId = exercise.parentExerciseId
    )
}

@Composable
fun ExerciseIconThumb(
    exerciseId: String,
    exerciseName: String,
    equipment: String,
    muscleGroup: MuscleGroup,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp,
    parentExerciseId: String? = null
) {
    val shape = RoundedCornerShape(cornerRadius)
    val resId = exerciseArtworkRes(exerciseId, parentExerciseId)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (resId != null) {
            Image(
                painter = painterResource(id = resId),
                contentDescription = exerciseName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
            )
        } else {
            Icon(
                imageVector = fallbackVectorFor(equipment, muscleGroup),
                contentDescription = exerciseName,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}

/**
 * Larger hero illustration banner for ExerciseDetailSheet ("How to do it" tab) and featured previews.
 */
@Composable
fun ExerciseHeroArtwork(
    exercise: Exercise,
    modifier: Modifier = Modifier,
    height: Dp = 196.dp
) {
    val shape = RoundedCornerShape(20.dp)
    val resId = exerciseArtworkRes(exercise.id, exercise.parentExerciseId)
    val surfaceTop = MaterialTheme.colorScheme.surfaceContainerHigh
    val surfaceBottom = MaterialTheme.colorScheme.surfaceContainer

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(surfaceTop, surfaceBottom)))
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shape),
        contentAlignment = Alignment.Center
    ) {
        if (resId != null) {
            Image(
                painter = painterResource(id = resId),
                contentDescription = "${exercise.name} form illustration",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(height)
                    .padding(12.dp)
            )
        } else {
            Box(
                modifier = Modifier.size(height * 0.65f),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = fallbackVectorFor(exercise.equipment, exercise.muscleGroup),
                    contentDescription = exercise.name,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(56.dp)
                )
            }
        }
    }
}
