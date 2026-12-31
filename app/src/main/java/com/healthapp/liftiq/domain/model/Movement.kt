package com.healthapp.liftiq.domain.model

enum class MovementPattern(val displayName: String) {
    HORIZONTAL_PUSH("Horizontal Push"),
    INCLINE_PUSH("Incline Push"),
    DECLINE_PUSH("Decline / Dip"),
    CHEST_FLY("Chest Fly"),
    VERTICAL_PUSH("Vertical Push"),
    SHOULDER_ABDUCTION("Lateral Raise"),
    UPRIGHT_PULL("Upright Pull"),
    REAR_DELT_FLY("Rear-Delt Fly"),
    EXTERNAL_ROTATION_PULL("External Rotation"),
    VERTICAL_PULL("Vertical Pull"),
    LAT_PULLOVER("Lat Pullover"),
    HORIZONTAL_PULL("Horizontal Pull"),
    HIP_HINGE("Hip Hinge"),
    HIP_THRUST("Hip Thrust"),
    SHRUG("Shrug"),
    SQUAT("Squat"),
    LUNGE("Single-Leg"),
    KNEE_EXTENSION("Knee Extension"),
    KNEE_FLEXION("Knee Flexion"),
    CALF_RAISE("Calf Raise"),
    ELBOW_FLEXION("Elbow Flexion"),
    ELBOW_EXTENSION("Elbow Extension"),
    COMPOUND_TRICEPS("Compound Triceps"),
    WRIST_FLEXION("Wrist Curl"),
    CORE_FLEXION("Core Flexion"),
    ANTI_EXTENSION("Anti-Extension"),
    ANTI_LATERAL_FLEXION("Anti-Lateral Flexion"),
    ANTI_ROTATION("Anti-Rotation"),
    ROTATION("Rotation"),
    CARRY("Carry"),
    OTHER("Unclassified");

    companion object {
        fun complementsFor(group: MuscleGroup): List<MovementPattern> = when (group) {
            MuscleGroup.CHEST -> listOf(HORIZONTAL_PUSH, INCLINE_PUSH, DECLINE_PUSH, CHEST_FLY)
            MuscleGroup.BACK -> listOf(VERTICAL_PULL, HORIZONTAL_PULL, HIP_HINGE, LAT_PULLOVER, SHRUG)
            MuscleGroup.LEGS -> listOf(SQUAT, HIP_HINGE, HIP_THRUST, LUNGE, KNEE_FLEXION, KNEE_EXTENSION, CALF_RAISE)
            MuscleGroup.SHOULDERS -> listOf(VERTICAL_PUSH, SHOULDER_ABDUCTION, REAR_DELT_FLY, EXTERNAL_ROTATION_PULL, UPRIGHT_PULL)
            MuscleGroup.ARMS -> listOf(ELBOW_FLEXION, ELBOW_EXTENSION, COMPOUND_TRICEPS, WRIST_FLEXION)
            MuscleGroup.CORE -> listOf(ANTI_EXTENSION, CORE_FLEXION, ANTI_LATERAL_FLEXION, ANTI_ROTATION, ROTATION, CARRY)
        }
    }
}

enum class TargetMuscle(val displayName: String, val muscleGroup: MuscleGroup) {
    UPPER_CHEST("Upper chest", MuscleGroup.CHEST),
    MID_CHEST("Mid chest", MuscleGroup.CHEST),
    LOWER_CHEST("Lower chest", MuscleGroup.CHEST),
    LATS("Lats", MuscleGroup.BACK),
    UPPER_BACK("Upper back & rhomboids", MuscleGroup.BACK),
    TRAPS("Traps", MuscleGroup.BACK),
    LOWER_BACK("Lower back", MuscleGroup.BACK),
    FRONT_DELTS("Front delts", MuscleGroup.SHOULDERS),
    SIDE_DELTS("Side delts", MuscleGroup.SHOULDERS),
    REAR_DELTS("Rear delts", MuscleGroup.SHOULDERS),
    QUADS("Quads", MuscleGroup.LEGS),
    HAMSTRINGS("Hamstrings", MuscleGroup.LEGS),
    GLUTES("Glutes", MuscleGroup.LEGS),
    ADDUCTORS("Adductors", MuscleGroup.LEGS),
    CALVES("Calves", MuscleGroup.LEGS),
    BICEPS("Biceps", MuscleGroup.ARMS),
    BRACHIALIS("Brachialis", MuscleGroup.ARMS),
    TRICEPS("Triceps", MuscleGroup.ARMS),
    FOREARMS("Forearms", MuscleGroup.ARMS),
    ABS("Abs", MuscleGroup.CORE),
    OBLIQUES("Obliques", MuscleGroup.CORE)
}
