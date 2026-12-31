package com.healthapp.liftiq.domain.catalog

import com.healthapp.liftiq.domain.model.Exercise
import com.healthapp.liftiq.domain.model.MovementPattern
import com.healthapp.liftiq.domain.model.MuscleGroup
import com.healthapp.liftiq.domain.model.TargetMuscle

object StarterExercises {
    val all: List<Exercise> = listOf(
        // region Chest (11)
        exercise(
            id = "bench_press",
            name = "Bench Press",
            group = MuscleGroup.CHEST,
            equipment = "Barbell",
            pattern = MovementPattern.HORIZONTAL_PUSH,
            primary = listOf(TargetMuscle.MID_CHEST),
            secondary = listOf(TargetMuscle.FRONT_DELTS, TargetMuscle.TRICEPS),
            emphasis = "Overall chest mass & pressing strength",
            instructions = listOf(
                "Lie flat with feet planted, shoulder blades pinched back, and grip just outside shoulder width.",
                "Unrack over your shoulders and lower the bar under control to your mid-chest with elbows tucked slightly.",
                "Press the bar back up and slightly toward your face until your arms lock out.",
                "Keep hips on the bench and avoid bouncing the bar off your chest."
            )
        ),
        exercise(
            id = "dumbbell_bench_press",
            name = "Dumbbell Bench Press",
            group = MuscleGroup.CHEST,
            equipment = "Dumbbell",
            pattern = MovementPattern.HORIZONTAL_PUSH,
            primary = listOf(TargetMuscle.MID_CHEST),
            secondary = listOf(TargetMuscle.FRONT_DELTS, TargetMuscle.TRICEPS),
            emphasis = "Mid-chest with a deeper stretch",
            instructions = listOf(
                "Sit on a flat bench with dumbbells on your thighs, then kick them up as you lie back.",
                "Lower the weights to chest level with elbows angled around 45 degrees until you feel a chest stretch.",
                "Press straight up and slightly inward without clanking the dumbbells together at the top.",
                "Keep your shoulder blades squeezed into the bench throughout every rep."
            )
        ),
        exercise(
            id = "incline_dumbbell_press",
            name = "Incline Dumbbell Press",
            group = MuscleGroup.CHEST,
            equipment = "Dumbbell",
            pattern = MovementPattern.INCLINE_PUSH,
            primary = listOf(TargetMuscle.UPPER_CHEST),
            secondary = listOf(TargetMuscle.FRONT_DELTS, TargetMuscle.TRICEPS),
            emphasis = "Upper (clavicular) chest",
            instructions = listOf(
                "Set the bench to a 30-to-45-degree incline and plant your feet firmly on the floor.",
                "Start with dumbbells over your upper chest, then lower slowly with elbows at about 45 degrees.",
                "Press back up over your upper chest until arms are nearly locked out.",
                "Avoid setting the bench too steep or shrugging your shoulders toward your ears."
            )
        ),
        exercise(
            id = "cable_fly",
            name = "Cable Fly",
            group = MuscleGroup.CHEST,
            equipment = "Cable",
            pattern = MovementPattern.CHEST_FLY,
            primary = listOf(TargetMuscle.MID_CHEST),
            secondary = listOf(TargetMuscle.FRONT_DELTS),
            emphasis = "Chest isolation through a full stretch",
            instructions = listOf(
                "Set pulleys near chest height, hold a handle in each hand, and step forward into a split stance.",
                "With a slight bend in your elbows, bring your hands together in a wide hugging arc in front of your chest.",
                "Squeeze your pecs for a beat, then open your arms slowly until you feel a deep stretch.",
                "Lock your elbow angle in place — don't turn the fly into a press."
            )
        ),
        exercise(
            id = "incline_barbell_bench",
            name = "Incline Barbell Bench Press",
            group = MuscleGroup.CHEST,
            equipment = "Barbell",
            pattern = MovementPattern.INCLINE_PUSH,
            primary = listOf(TargetMuscle.UPPER_CHEST),
            secondary = listOf(TargetMuscle.FRONT_DELTS, TargetMuscle.TRICEPS),
            emphasis = "Upper chest mass with heavy loading",
            instructions = listOf(
                "Set the bench to roughly 30 degrees, plant your feet, and grip the bar just outside shoulder width.",
                "Unrack and lower the bar smoothly to your upper chest just below your collarbone.",
                "Drive the bar back up and slightly toward the rack while keeping upper back tight.",
                "Don't flare elbows wide or lift your hips off the seat on tough reps."
            )
        ),
        exercise(
            id = "decline_bench_press",
            name = "Decline Bench Press",
            group = MuscleGroup.CHEST,
            equipment = "Barbell",
            pattern = MovementPattern.DECLINE_PUSH,
            primary = listOf(TargetMuscle.LOWER_CHEST),
            secondary = listOf(TargetMuscle.MID_CHEST, TargetMuscle.TRICEPS, TargetMuscle.FRONT_DELTS),
            emphasis = "Lower chest pressing with reduced shoulder stress",
            instructions = listOf(
                "Lock your ankles under the decline bench pads and lie back with shoulder blades pulled together.",
                "Grip slightly wider than shoulder width and lower the bar under control to your lower chest.",
                "Press the bar back up over your lower chest to full arm extension.",
                "Keep wrists stacked directly over elbows and use a spotter when lifting heavy."
            )
        ),
        exercise(
            id = "push_up",
            name = "Push-Up",
            group = MuscleGroup.CHEST,
            equipment = "Bodyweight",
            pattern = MovementPattern.HORIZONTAL_PUSH,
            primary = listOf(TargetMuscle.MID_CHEST),
            secondary = listOf(TargetMuscle.FRONT_DELTS, TargetMuscle.TRICEPS, TargetMuscle.ABS),
            emphasis = "Foundational bodyweight chest press & core bracing",
            instructions = listOf(
                "Set hands just outside shoulder width and squeeze glutes and abs to form a straight line.",
                "Lower your chest toward the floor with elbows angled around 45 degrees from your ribs.",
                "Push the floor away until your arms lock out and upper back stays slightly rounded at the top.",
                "Don't let your hips sag or your head crane forward ahead of your chest."
            )
        ),
        exercise(
            id = "chest_dips",
            name = "Chest Dips",
            group = MuscleGroup.CHEST,
            equipment = "Bodyweight",
            pattern = MovementPattern.DECLINE_PUSH,
            primary = listOf(TargetMuscle.LOWER_CHEST),
            secondary = listOf(TargetMuscle.MID_CHEST, TargetMuscle.TRICEPS, TargetMuscle.FRONT_DELTS),
            emphasis = "Lower chest stretch under bodyweight load",
            instructions = listOf(
                "Grip parallel bars at the top with shoulders down, then lean your torso forward about 30 degrees.",
                "Bend elbows out slightly and lower steadily until shoulders dip just below elbow level.",
                "Press back up smoothly without shrugging your shoulders toward your ears.",
                "Stop higher if you feel front-shoulder pinching instead of a chest stretch."
            )
        ),
        exercise(
            id = "pec_deck",
            name = "Pec Deck Fly",
            group = MuscleGroup.CHEST,
            equipment = "Machine",
            pattern = MovementPattern.CHEST_FLY,
            primary = listOf(TargetMuscle.MID_CHEST),
            secondary = listOf(TargetMuscle.FRONT_DELTS),
            emphasis = "Stable mid-chest isolation & peak squeeze",
            instructions = listOf(
                "Adjust the seat so handles align with your mid-chest and keep your back flat on the pad.",
                "With softly bent elbows, sweep your arms together smoothly until the handles nearly meet.",
                "Hold the contraction for one second, then return under control without letting the stack slam.",
                "Keep your chest lifted and avoid rolling your shoulders forward at the finish."
            )
        ),
        exercise(
            id = "machine_chest_press",
            name = "Machine Chest Press",
            group = MuscleGroup.CHEST,
            equipment = "Machine",
            pattern = MovementPattern.HORIZONTAL_PUSH,
            primary = listOf(TargetMuscle.MID_CHEST),
            secondary = listOf(TargetMuscle.FRONT_DELTS, TargetMuscle.TRICEPS),
            emphasis = "High-stability chest pressing near failure",
            instructions = listOf(
                "Set seat height so the handles sit in line with your mid-chest and grip them firmly.",
                "Brace your back against the pad and press forward smoothly until arms are nearly extended.",
                "Lower back under control until your hands reach chest level without slamming the plates.",
                "Keep your shoulder blades pinned back instead of reaching forward with your shoulders."
            )
        ),
        exercise(
            id = "landmine_press",
            name = "Landmine Press",
            group = MuscleGroup.CHEST,
            equipment = "Barbell",
            pattern = MovementPattern.INCLINE_PUSH,
            primary = listOf(TargetMuscle.UPPER_CHEST, TargetMuscle.FRONT_DELTS),
            secondary = listOf(TargetMuscle.TRICEPS, TargetMuscle.ABS),
            emphasis = "Shoulder-friendly angled pressing with core stability",
            instructions = listOf(
                "Stand tall in a staggered stance facing the barbell end, holding it with one or both hands at your chest.",
                "Brace your abs and glutes, then press the sleeve upward and forward along its natural arc.",
                "Lower slowly back to your upper chest with elbows tucked close to your sides.",
                "Don't lean back to force the weight up — keep your ribcage stacked over your hips."
            )
        ),
        // endregion

        // region Back (13)
        exercise(
            id = "pull_up",
            name = "Pull-Up",
            group = MuscleGroup.BACK,
            equipment = "Bodyweight",
            pattern = MovementPattern.VERTICAL_PULL,
            primary = listOf(TargetMuscle.LATS),
            secondary = listOf(TargetMuscle.BICEPS, TargetMuscle.UPPER_BACK),
            emphasis = "Lat width (the V-taper)",
            instructions = listOf(
                "Hang from the bar with an overhand grip just outside shoulder width and core braced.",
                "Pull your chest toward the bar by driving your elbows down and back until your chin clears.",
                "Lower slowly all the way to a dead hang with shoulders controlled at the bottom.",
                "Avoid kicking or swinging with momentum — keep your legs still and glutes tight."
            )
        ),
        exercise(
            id = "lat_pulldown",
            name = "Lat Pulldown",
            group = MuscleGroup.BACK,
            equipment = "Cable",
            pattern = MovementPattern.VERTICAL_PULL,
            primary = listOf(TargetMuscle.LATS),
            secondary = listOf(TargetMuscle.BICEPS, TargetMuscle.UPPER_BACK),
            emphasis = "Lat width with scalable load",
            instructions = listOf(
                "Sit with thighs locked under the pad and grip the bar just outside shoulder width.",
                "Lean back slightly, then pull the bar to your upper chest by driving elbows down to your sides.",
                "Pause briefly, then control the bar back up until your arms are fully extended.",
                "Don't yank with momentum or pull behind the neck — think elbows to hips."
            )
        ),
        exercise(
            id = "barbell_row",
            name = "Barbell Row",
            group = MuscleGroup.BACK,
            equipment = "Barbell",
            pattern = MovementPattern.HORIZONTAL_PULL,
            primary = listOf(TargetMuscle.UPPER_BACK, TargetMuscle.LATS),
            secondary = listOf(TargetMuscle.REAR_DELTS, TargetMuscle.BICEPS, TargetMuscle.LOWER_BACK),
            emphasis = "Mid-back thickness, heavy loading",
            instructions = listOf(
                "Hinge at the hips with a flat back until your torso is around 45 degrees and grip just outside legs.",
                "Pull the bar toward your lower ribs while squeezing shoulder blades together at the top.",
                "Lower under control to full arm extension while holding the same torso angle.",
                "Don't stand upright or heave with your lower back to finish the rep."
            )
        ),
        exercise(
            id = "chest_supported_row",
            name = "Chest-Supported Row",
            group = MuscleGroup.BACK,
            equipment = "Dumbbell",
            pattern = MovementPattern.HORIZONTAL_PULL,
            primary = listOf(TargetMuscle.UPPER_BACK),
            secondary = listOf(TargetMuscle.REAR_DELTS, TargetMuscle.LATS, TargetMuscle.BICEPS),
            emphasis = "Mid-back & rhomboids without lower-back strain",
            instructions = listOf(
                "Lie chest-down on a 30-to-45-degree incline bench holding dumbbells hanging straight below you.",
                "Drive elbows back and slightly out, squeezing your shoulder blades together at the top.",
                "Lower slowly until your arms extend and shoulder blades protract slightly for a full stretch.",
                "Keep your sternum glued to the bench instead of lifting your torso to swing the weight."
            )
        ),
        exercise(
            id = "seated_cable_row",
            name = "Seated Cable Row",
            group = MuscleGroup.BACK,
            equipment = "Cable",
            pattern = MovementPattern.HORIZONTAL_PULL,
            primary = listOf(TargetMuscle.UPPER_BACK, TargetMuscle.LATS),
            secondary = listOf(TargetMuscle.BICEPS, TargetMuscle.REAR_DELTS),
            emphasis = "Mid-back thickness with constant tension",
            instructions = listOf(
                "Sit upright with knees slightly bent, feet braced on the platform, and grab the handle.",
                "Pull the handle to your navel while drawing elbows back and keeping your chest tall.",
                "Pause with shoulder blades squeezed, then extend arms smoothly forward with control.",
                "Avoid leaning far back or rounding your lower back as the weight pulls you forward."
            )
        ),
        exercise(
            id = "deadlift",
            name = "Deadlift",
            group = MuscleGroup.BACK,
            equipment = "Barbell",
            pattern = MovementPattern.HIP_HINGE,
            primary = listOf(TargetMuscle.GLUTES, TargetMuscle.HAMSTRINGS, TargetMuscle.LOWER_BACK),
            secondary = listOf(TargetMuscle.TRAPS, TargetMuscle.LATS, TargetMuscle.QUADS, TargetMuscle.FOREARMS),
            emphasis = "Posterior chain: erectors, glutes, hamstrings",
            instructions = listOf(
                "Stand with midfoot under the bar, hinge down to grip outside your knees, and flatten your back.",
                "Take slack out of the bar, brace your core, and push the floor away while dragging the bar up your legs.",
                "Stand tall by driving hips forward and squeezing glutes, then hinge hips back to lower cleanly.",
                "Don't yank off the floor with a rounded spine or hyperextend backwards at lockout."
            )
        ),
        exercise(
            id = "t_bar_row",
            name = "T-Bar Row",
            group = MuscleGroup.BACK,
            equipment = "Barbell",
            pattern = MovementPattern.HORIZONTAL_PULL,
            primary = listOf(TargetMuscle.UPPER_BACK, TargetMuscle.LATS),
            secondary = listOf(TargetMuscle.BICEPS, TargetMuscle.LOWER_BACK, TargetMuscle.REAR_DELTS),
            emphasis = "Heavy mid-back density with neutral grip",
            instructions = listOf(
                "Straddle the bar or landmine handle, hinge hips back with a flat spine, and brace your core.",
                "Pull the weight into your stomach by driving elbows back close to your torso.",
                "Squeeze your upper back at the top, then lower smoothly to a full shoulder stretch.",
                "Maintain a steady torso angle rather than rocking upright to heave heavier plates."
            )
        ),
        exercise(
            id = "single_arm_dumbbell_row",
            name = "Single-Arm Dumbbell Row",
            group = MuscleGroup.BACK,
            equipment = "Dumbbell",
            pattern = MovementPattern.HORIZONTAL_PULL,
            primary = listOf(TargetMuscle.LATS, TargetMuscle.UPPER_BACK),
            secondary = listOf(TargetMuscle.BICEPS, TargetMuscle.REAR_DELTS, TargetMuscle.OBLIQUES),
            emphasis = "Unilateral lat & mid-back work with anti-rotation",
            instructions = listOf(
                "Brace one hand and knee on a bench (or hand on a rack) with a flat back and dumbbell hanging down.",
                "Pull the dumbbell in an arc toward your hip pocket, keeping your elbow close to your side.",
                "Lower slowly until your shoulder blade stretches gently away from your spine.",
                "Avoid twisting your torso open to jerk the dumbbell higher at the top."
            )
        ),
        exercise(
            id = "inverted_row",
            name = "Inverted Row",
            group = MuscleGroup.BACK,
            equipment = "Bodyweight",
            pattern = MovementPattern.HORIZONTAL_PULL,
            primary = listOf(TargetMuscle.UPPER_BACK),
            secondary = listOf(TargetMuscle.LATS, TargetMuscle.BICEPS, TargetMuscle.REAR_DELTS, TargetMuscle.ABS),
            emphasis = "Bodyweight horizontal pull & scapular control",
            instructions = listOf(
                "Set a bar around waist height, hang underneath with body straight, and grip slightly outside shoulders.",
                "Keep glutes and abs tight as you pull your chest up toward the bar.",
                "Squeeze your shoulder blades together briefly, then lower with control to straight arms.",
                "Don't let your hips droop or jut your chin forward to reach the bar."
            )
        ),
        exercise(
            id = "rack_pull",
            name = "Rack Pull",
            group = MuscleGroup.BACK,
            equipment = "Barbell",
            pattern = MovementPattern.HIP_HINGE,
            primary = listOf(TargetMuscle.GLUTES, TargetMuscle.HAMSTRINGS, TargetMuscle.LOWER_BACK),
            secondary = listOf(TargetMuscle.TRAPS, TargetMuscle.UPPER_BACK, TargetMuscle.FOREARMS),
            emphasis = "Heavy upper-back & deadlift lockout overload",
            instructions = listOf(
                "Set safety pins just below or at knee height and hinge down with a neutral spine to grip the bar.",
                "Brace hard, pull your chest up, and drive hips forward until standing tall with shoulders stacked.",
                "Lower the bar under control straight back to the pins and reset tension between reps.",
                "Don't bounce the bar off the pins or lean backward past vertical at lockout."
            )
        ),
        exercise(
            id = "straight_arm_pulldown",
            name = "Straight-Arm Pulldown",
            group = MuscleGroup.BACK,
            equipment = "Cable",
            pattern = MovementPattern.LAT_PULLOVER,
            primary = listOf(TargetMuscle.LATS),
            secondary = listOf(TargetMuscle.TRICEPS, TargetMuscle.ABS),
            emphasis = "Pure lat isolation without biceps fatigue",
            instructions = listOf(
                "Stand facing a high pulley with a straight bar or rope, hinge slightly, and lock soft elbows.",
                "Sweep the handle down in an arc to your thighs by pulling strictly through your lats.",
                "Pause against your legs, then let the cable pull your arms back up to a smooth overhead stretch.",
                "Keep your elbows fixed — bending and straightening them turns this into a pushdown."
            )
        ),
        exercise(
            id = "barbell_shrug",
            name = "Barbell Shrug",
            group = MuscleGroup.BACK,
            equipment = "Barbell",
            pattern = MovementPattern.SHRUG,
            primary = listOf(TargetMuscle.TRAPS),
            secondary = listOf(TargetMuscle.FOREARMS),
            emphasis = "Upper trap thickness & yoke strength",
            instructions = listOf(
                "Hold a barbell at arm's length in front of your thighs with an overhand shoulder-width grip.",
                "Keep your arms straight and lift your shoulders straight up toward your ears.",
                "Hold the peak contraction for one full second, then lower slowly to a complete stretch.",
                "Don't roll your shoulders in circles or bend your elbows to hoist the bar."
            )
        ),
        exercise(
            id = "back_extension",
            name = "Back Extension",
            group = MuscleGroup.BACK,
            equipment = "Bodyweight",
            pattern = MovementPattern.HIP_HINGE,
            primary = listOf(TargetMuscle.GLUTES, TargetMuscle.LOWER_BACK),
            secondary = listOf(TargetMuscle.HAMSTRINGS),
            emphasis = "Spinal erector endurance & glute-hamstring hinge",
            instructions = listOf(
                "Set the hip pad just below your hip crease so you can hinge freely with ankles locked in.",
                "Lower your torso smoothly toward the floor with a neutral spine until you feel a stretch.",
                "Squeeze glutes and raise back up until your torso aligns straight with your legs.",
                "Avoid arching past a straight line at the top — focus on hip extension, not low-back crunching."
            )
        ),
        // endregion

        // region Legs (18)
        exercise(
            id = "back_squat",
            name = "Back Squat",
            group = MuscleGroup.LEGS,
            equipment = "Barbell",
            pattern = MovementPattern.SQUAT,
            primary = listOf(TargetMuscle.QUADS, TargetMuscle.GLUTES),
            secondary = listOf(TargetMuscle.LOWER_BACK, TargetMuscle.ADDUCTORS, TargetMuscle.ABS, TargetMuscle.UPPER_BACK),
            emphasis = "Quads & glutes, whole-body strength",
            instructions = listOf(
                "Rest the bar solidly across your upper back, stand about shoulder width, and take a big bracing breath.",
                "Sit down and slightly back while tracking knees in line with your toes to at least parallel.",
                "Drive smoothly through your whole foot back to standing while keeping your chest proud.",
                "Don't let your knees cave inward or your heels peel off the floor."
            )
        ),
        exercise(
            id = "leg_press",
            name = "Leg Press",
            group = MuscleGroup.LEGS,
            equipment = "Machine",
            pattern = MovementPattern.SQUAT,
            primary = listOf(TargetMuscle.QUADS),
            secondary = listOf(TargetMuscle.GLUTES),
            emphasis = "Quads with low spinal load",
            instructions = listOf(
                "Sit deeply into the seat with feet shoulder-width on the sled and unlock the safety catches.",
                "Lower the platform slowly until knees reach roughly 90 degrees or deeper without hips lifting.",
                "Press through your mid-foot back up, stopping just shy of locking out your knees.",
                "Keep your lower back pressed flat against the backrest throughout every rep."
            )
        ),
        exercise(
            id = "romanian_deadlift",
            name = "Romanian Deadlift",
            group = MuscleGroup.LEGS,
            equipment = "Barbell",
            pattern = MovementPattern.HIP_HINGE,
            primary = listOf(TargetMuscle.HAMSTRINGS, TargetMuscle.GLUTES),
            secondary = listOf(TargetMuscle.LOWER_BACK, TargetMuscle.FOREARMS),
            emphasis = "Hamstrings & glutes in the lengthened position",
            instructions = listOf(
                "Stand tall holding the bar against your thighs with soft knees and shoulders pulled back.",
                "Push your hips straight back while sliding the bar close along your legs until hamstrings tighten.",
                "Drive hips forward and squeeze glutes to return to vertical without leaning back.",
                "Stop descending once your hips stop moving back so your lower back stays flat."
            )
        ),
        exercise(
            id = "bulgarian_split_squat",
            name = "Bulgarian Split Squat",
            group = MuscleGroup.LEGS,
            equipment = "Dumbbell",
            pattern = MovementPattern.LUNGE,
            primary = listOf(TargetMuscle.QUADS, TargetMuscle.GLUTES),
            secondary = listOf(TargetMuscle.ADDUCTORS, TargetMuscle.HAMSTRINGS, TargetMuscle.ABS, TargetMuscle.OBLIQUES),
            emphasis = "Unilateral quads & glutes, fixes imbalances",
            instructions = listOf(
                "Hold dumbbells at your sides and rest the top of your back foot on a bench behind you.",
                "Lower your back knee slowly toward the floor while keeping most weight on your front foot.",
                "Push firmly through your front mid-foot to rise back up while keeping hips level.",
                "Keep your front knee tracking over your toes and avoid twisting your torso sideways."
            )
        ),
        exercise(
            id = "leg_curl",
            name = "Lying Leg Curl",
            group = MuscleGroup.LEGS,
            equipment = "Machine",
            pattern = MovementPattern.KNEE_FLEXION,
            primary = listOf(TargetMuscle.HAMSTRINGS),
            secondary = emptyList(),
            emphasis = "Hamstring isolation",
            instructions = listOf(
                "Lie flat on the pad so your knees align with the machine pivot and rest ankles behind the roller.",
                "Curl your heels smoothly toward your glutes while keeping hips pressed firmly into the bench.",
                "Squeeze hamstrings at the top, then lower slowly to nearly straight legs.",
                "Don't arch your lower back or pop your hips off the pad to lift the weight."
            )
        ),
        exercise(
            id = "leg_extension",
            name = "Leg Extension",
            group = MuscleGroup.LEGS,
            equipment = "Machine",
            pattern = MovementPattern.KNEE_EXTENSION,
            primary = listOf(TargetMuscle.QUADS),
            secondary = emptyList(),
            emphasis = "Quad isolation",
            instructions = listOf(
                "Adjust the backrest so your knees line up with the machine axis and the pad sits above your ankles.",
                "Hold the side handles, extend your legs smoothly to lockout, and squeeze your quads hard.",
                "Lower the weight slowly back down until knees are bent just past 90 degrees.",
                "Control the negative instead of kicking the stack up or bouncing at the bottom."
            )
        ),
        exercise(
            id = "standing_calf_raise",
            name = "Standing Calf Raise",
            group = MuscleGroup.LEGS,
            equipment = "Machine",
            pattern = MovementPattern.CALF_RAISE,
            primary = listOf(TargetMuscle.CALVES),
            secondary = emptyList(),
            emphasis = "Calves (gastrocnemius)",
            instructions = listOf(
                "Place shoulders under the pads with the balls of your feet on the step and knees nearly straight.",
                "Lower your heels as far as comfortable and pause for one second in the bottom stretch.",
                "Drive straight up onto the balls of your feet, squeezing calves firmly at the top.",
                "Avoid bouncing out of the bottom — slow pauses keep the tension in your calves."
            )
        ),
        exercise(
            id = "front_squat",
            name = "Front Squat",
            group = MuscleGroup.LEGS,
            equipment = "Barbell",
            pattern = MovementPattern.SQUAT,
            primary = listOf(TargetMuscle.QUADS),
            secondary = listOf(TargetMuscle.GLUTES, TargetMuscle.UPPER_BACK, TargetMuscle.ABS, TargetMuscle.ADDUCTORS),
            emphasis = "Quad-dominant upright squat with heavy core demand",
            instructions = listOf(
                "Rest the bar across your front shoulders with elbows high using a clean or crossed-arm grip.",
                "Brace your abs, keep torso upright, and squat deeply while knees travel forward over toes.",
                "Drive straight up while keeping your elbows lifted so the bar doesn't roll forward.",
                "Don't let your upper back round or elbows drop out of the bottom position."
            )
        ),
        exercise(
            id = "goblet_squat",
            name = "Goblet Squat",
            group = MuscleGroup.LEGS,
            equipment = "Kettlebell",
            pattern = MovementPattern.SQUAT,
            primary = listOf(TargetMuscle.QUADS, TargetMuscle.GLUTES),
            secondary = listOf(TargetMuscle.ABS, TargetMuscle.UPPER_BACK, TargetMuscle.ADDUCTORS),
            emphasis = "Beginner-friendly upright squat with built-in bracing",
            instructions = listOf(
                "Hold a kettlebell by the horns tight against your chest with elbows tucked and feet shoulder width.",
                "Sit straight down between your knees while keeping your chest tall and heels flat.",
                "Briefly pause at the bottom, then drive through your whole foot back to standing.",
                "Avoid letting the bell drift away from your chest or tipping your torso forward."
            )
        ),
        exercise(
            id = "hack_squat",
            name = "Hack Squat",
            group = MuscleGroup.LEGS,
            equipment = "Machine",
            pattern = MovementPattern.SQUAT,
            primary = listOf(TargetMuscle.QUADS),
            secondary = listOf(TargetMuscle.GLUTES),
            emphasis = "Locked-in quad hypertrophy with deep knee bend",
            instructions = listOf(
                "Tuck your shoulders under the pads, press your back flat, and set feet low-to-mid on the plate.",
                "Release the safeties and descend smoothly until thighs drop well below parallel.",
                "Drive through the footplate back up, stopping just short of hard knee lockout.",
                "Keep your hips and lower back glued to the pad at the bottom of the rep."
            )
        ),
        exercise(
            id = "hip_thrust",
            name = "Barbell Hip Thrust",
            group = MuscleGroup.LEGS,
            equipment = "Barbell",
            pattern = MovementPattern.HIP_THRUST,
            primary = listOf(TargetMuscle.GLUTES),
            secondary = listOf(TargetMuscle.HAMSTRINGS),
            emphasis = "Peak glute loading in the shortened position",
            instructions = listOf(
                "Rest upper back on a bench with a padded bar over your hips so shins sit vertical at the top.",
                "Tuck your chin slightly and drive through your heels until hips align straight with shoulders and knees.",
                "Squeeze your glutes hard for a full second at the top, then lower smoothly under control.",
                "Don't arch your lower back at lockout — finish with a subtle posterior pelvic tilt."
            )
        ),
        exercise(
            id = "sumo_deadlift",
            name = "Sumo Deadlift",
            group = MuscleGroup.LEGS,
            equipment = "Barbell",
            pattern = MovementPattern.HIP_HINGE,
            primary = listOf(TargetMuscle.GLUTES, TargetMuscle.QUADS, TargetMuscle.ADDUCTORS),
            secondary = listOf(TargetMuscle.HAMSTRINGS, TargetMuscle.LOWER_BACK, TargetMuscle.TRAPS, TargetMuscle.FOREARMS),
            emphasis = "Wide-stance hinge targeting glutes & inner thighs",
            instructions = listOf(
                "Set a wide stance with toes angled out, grip the bar inside your knees, and wedge hips close.",
                "Keep your chest lifted and push the floor apart with your feet as the bar tracks up your shins.",
                "Lock out knees and hips together at the top, then hinge back smoothly to lower the bar.",
                "Avoid letting your knees collapse inward or your hips shoot up ahead of your chest."
            )
        ),
        exercise(
            id = "walking_lunge",
            name = "Walking Lunge",
            group = MuscleGroup.LEGS,
            equipment = "Dumbbell",
            pattern = MovementPattern.LUNGE,
            primary = listOf(TargetMuscle.QUADS, TargetMuscle.GLUTES),
            secondary = listOf(TargetMuscle.HAMSTRINGS, TargetMuscle.ADDUCTORS),
            emphasis = "Dynamic single-leg strength & balance",
            instructions = listOf(
                "Hold dumbbells at your sides and stand tall with core braced and gaze straight ahead.",
                "Step forward smoothly and lower until your back knee lightly kisses the floor.",
                "Drive through your front mid-foot to rise and step smoothly into the next stride.",
                "Don't walk on a tightrope — keep feet hip-width apart for steady balance."
            )
        ),
        exercise(
            id = "step_up",
            name = "Dumbbell Step-Up",
            group = MuscleGroup.LEGS,
            equipment = "Dumbbell",
            pattern = MovementPattern.LUNGE,
            primary = listOf(TargetMuscle.QUADS, TargetMuscle.GLUTES),
            secondary = listOf(TargetMuscle.ADDUCTORS, TargetMuscle.HAMSTRINGS, TargetMuscle.ABS),
            emphasis = "Unilateral drive with minimal lower-back load",
            instructions = listOf(
                "Stand facing a sturdy knee-high box holding dumbbells and plant one full foot on top.",
                "Lean slightly over the working leg and drive straight through your whole foot to stand tall.",
                "Lower your trailing foot slowly back to the floor without dropping heavily onto it.",
                "Avoid pushing off hard with your back toes — let the top leg do the work."
            )
        ),
        exercise(
            id = "seated_leg_curl",
            name = "Seated Leg Curl",
            group = MuscleGroup.LEGS,
            equipment = "Machine",
            pattern = MovementPattern.KNEE_FLEXION,
            primary = listOf(TargetMuscle.HAMSTRINGS),
            secondary = emptyList(),
            emphasis = "Hamstrings trained from a hip-flexed stretch",
            instructions = listOf(
                "Set the back pad so knees align with the pivot and clamp the lap pad snugly over your thighs.",
                "Start with legs extended straight in front, feeling a light stretch behind your thighs.",
                "Curl your heels underneath the seat as far as possible, pause briefly, and return slowly.",
                "Keep your hips and thighs locked under the lap pad so your pelvis doesn't shift."
            )
        ),
        exercise(
            id = "nordic_curl",
            name = "Nordic Hamstring Curl",
            group = MuscleGroup.LEGS,
            equipment = "Bodyweight",
            pattern = MovementPattern.KNEE_FLEXION,
            primary = listOf(TargetMuscle.HAMSTRINGS),
            secondary = listOf(TargetMuscle.GLUTES, TargetMuscle.ABS),
            emphasis = "High-tension eccentric hamstring strength",
            instructions = listOf(
                "Kneel on a padded surface with ankles anchored firmly and hips extended straight above your knees.",
                "Squeeze glutes and brace abs, then lower your torso forward as slowly as possible.",
                "Catch yourself gently with your hands at the bottom and lightly push off to curl back up.",
                "Don't fold at the hips — keep a straight line from knees through shoulders."
            )
        ),
        exercise(
            id = "seated_calf_raise",
            name = "Seated Calf Raise",
            group = MuscleGroup.LEGS,
            equipment = "Machine",
            pattern = MovementPattern.CALF_RAISE,
            primary = listOf(TargetMuscle.CALVES),
            secondary = emptyList(),
            emphasis = "Calves (soleus) with bent knees",
            instructions = listOf(
                "Sit with balls of your feet on the footplate and lower the knee pad snugly onto your lower thighs.",
                "Release the lever and drop your heels slowly into a deep stretch at the bottom.",
                "Pause for a beat, then drive up high onto the balls of your feet and squeeze firmly.",
                "Avoid pulsing quickly — full slow ranges build better calf strength and stability."
            )
        ),
        exercise(
            id = "kettlebell_swing",
            name = "Kettlebell Swing",
            group = MuscleGroup.LEGS,
            equipment = "Kettlebell",
            pattern = MovementPattern.HIP_HINGE,
            primary = listOf(TargetMuscle.GLUTES, TargetMuscle.HAMSTRINGS),
            secondary = listOf(TargetMuscle.LOWER_BACK, TargetMuscle.ABS, TargetMuscle.FOREARMS),
            emphasis = "Explosive hip power & posterior conditioning",
            instructions = listOf(
                "Stand slightly behind the bell with feet wider than shoulders, hinge back, and grip firmly.",
                "Hike the bell high between your legs, then snap your hips forward to float it to chest height.",
                "Brace your abs and glutes upright at the top, then hinge as the bell swings back toward your thighs.",
                "Don't squat the bell up or lift it with your arms — power comes strictly from your hips."
            )
        ),
        // endregion

        // region Shoulders (10)
        exercise(
            id = "overhead_press",
            name = "Overhead Press",
            group = MuscleGroup.SHOULDERS,
            equipment = "Barbell",
            pattern = MovementPattern.VERTICAL_PUSH,
            primary = listOf(TargetMuscle.FRONT_DELTS),
            secondary = listOf(TargetMuscle.SIDE_DELTS, TargetMuscle.TRICEPS),
            emphasis = "Front delts & overhead strength",
            instructions = listOf(
                "Grip the bar just outside shoulder width resting on your front shoulders, elbows slightly ahead.",
                "Squeeze glutes and abs, tuck your chin back, and press straight overhead along your face.",
                "Push your head gently through once the bar clears, locking arms stacked directly over your feet.",
                "Don't lean back into an incline press — keep your ribcage pulled down."
            )
        ),
        exercise(
            id = "lateral_raise",
            name = "Lateral Raise",
            group = MuscleGroup.SHOULDERS,
            equipment = "Dumbbell",
            pattern = MovementPattern.SHOULDER_ABDUCTION,
            primary = listOf(TargetMuscle.SIDE_DELTS),
            secondary = emptyList(),
            emphasis = "Side delts for shoulder width",
            instructions = listOf(
                "Stand tall holding light dumbbells at your sides with a slight forward lean and soft elbows.",
                "Lead with your elbows to raise your arms out slightly in front of your torso to shoulder height.",
                "Pause briefly, then lower steadily while keeping tension off your traps.",
                "Don't shrug your shoulders or swing your hips to heave heavier weights upward."
            )
        ),
        exercise(
            id = "face_pull",
            name = "Face Pull",
            group = MuscleGroup.SHOULDERS,
            equipment = "Cable",
            pattern = MovementPattern.EXTERNAL_ROTATION_PULL,
            primary = listOf(TargetMuscle.REAR_DELTS),
            secondary = listOf(TargetMuscle.UPPER_BACK, TargetMuscle.TRAPS),
            emphasis = "Rear delts & shoulder health",
            instructions = listOf(
                "Set a rope at upper-chest or forehead height and hold it with thumbs pointing back behind you.",
                "Step back into a staggered stance and pull the rope toward your forehead while spreading hands wide.",
                "Finish with elbows high and wrists rotating back past your ears, then return under control.",
                "Keep your torso still instead of leaning back and pulling with your lower back."
            )
        ),
        exercise(
            id = "arnold_press",
            name = "Arnold Press",
            group = MuscleGroup.SHOULDERS,
            equipment = "Dumbbell",
            pattern = MovementPattern.VERTICAL_PUSH,
            primary = listOf(TargetMuscle.FRONT_DELTS),
            secondary = listOf(TargetMuscle.SIDE_DELTS, TargetMuscle.TRICEPS),
            emphasis = "Front & side delts through rotating range",
            instructions = listOf(
                "Sit tall on an upright bench holding dumbbells in front of your face with palms turned toward you.",
                "Press upward while smoothly rotating palms forward until arms lock overhead.",
                "Reverse the rotation on the way down back to chin height with full control.",
                "Don't rush the spin or arch your lower back off the seat pad at the top."
            )
        ),
        exercise(
            id = "dumbbell_shoulder_press",
            name = "Dumbbell Shoulder Press",
            group = MuscleGroup.SHOULDERS,
            equipment = "Dumbbell",
            pattern = MovementPattern.VERTICAL_PUSH,
            primary = listOf(TargetMuscle.FRONT_DELTS),
            secondary = listOf(TargetMuscle.SIDE_DELTS, TargetMuscle.TRICEPS),
            emphasis = "Free-weight shoulder pressing & arm balance",
            instructions = listOf(
                "Sit on a near-vertical bench and bring dumbbells to ear level with elbows angled slightly forward.",
                "Press overhead in a smooth arc until arms are nearly locked out directly above your shoulders.",
                "Lower slowly back to ear or chin level without bouncing out of the bottom.",
                "Keep ribs braced down against the pad instead of flaring your chest upward."
            )
        ),
        exercise(
            id = "cable_lateral_raise",
            name = "Cable Lateral Raise",
            group = MuscleGroup.SHOULDERS,
            equipment = "Cable",
            pattern = MovementPattern.SHOULDER_ABDUCTION,
            primary = listOf(TargetMuscle.SIDE_DELTS),
            secondary = emptyList(),
            emphasis = "Constant tension side-delt isolation",
            instructions = listOf(
                "Set a pulley near wrist or mid-thigh height and hold the handle with your far arm across your body.",
                "Keep a slight elbow bend and raise your arm out to shoulder height in a smooth arc.",
                "Lower under control back across your body without letting the stack touch down.",
                "Avoid shrugging your shoulder upward or swinging your torso away from the cable."
            )
        ),
        exercise(
            id = "reverse_pec_deck",
            name = "Reverse Pec Deck",
            group = MuscleGroup.SHOULDERS,
            equipment = "Machine",
            pattern = MovementPattern.REAR_DELT_FLY,
            primary = listOf(TargetMuscle.REAR_DELTS),
            secondary = listOf(TargetMuscle.UPPER_BACK),
            emphasis = "Locked-in rear delt isolation",
            instructions = listOf(
                "Face the chest pad with seat adjusted so handles sit at shoulder height and arms reach forward.",
                "With softly bent elbows, sweep your arms out and back until aligned with your torso.",
                "Pause for a beat in the rear-delt squeeze, then return slowly to the front.",
                "Keep shoulders pressed down away from your ears so traps don't take over."
            )
        ),
        exercise(
            id = "upright_row",
            name = "Upright Row",
            group = MuscleGroup.SHOULDERS,
            equipment = "Barbell",
            pattern = MovementPattern.UPRIGHT_PULL,
            primary = listOf(TargetMuscle.SIDE_DELTS, TargetMuscle.TRAPS),
            secondary = listOf(TargetMuscle.BICEPS),
            emphasis = "Side delts & upper traps in one pull",
            instructions = listOf(
                "Hold a barbell against your thighs with a grip slightly wider than shoulder width.",
                "Pull your elbows up and out smoothly until the bar reaches upper-chest height.",
                "Lower under control along your torso without dropping your shoulders forward.",
                "Stop at chest height if raising higher causes any pinching in your shoulders."
            )
        ),
        exercise(
            id = "band_pull_apart",
            name = "Band Pull-Apart",
            group = MuscleGroup.SHOULDERS,
            equipment = "Band",
            pattern = MovementPattern.REAR_DELT_FLY,
            primary = listOf(TargetMuscle.REAR_DELTS, TargetMuscle.UPPER_BACK),
            secondary = listOf(TargetMuscle.TRAPS),
            emphasis = "Rear delt endurance & posture warm-up",
            instructions = listOf(
                "Hold a resistance band straight out at chest height with hands about shoulder width apart.",
                "Keep elbows softly straight and pull the band apart until it taps your chest.",
                "Hold the squeeze between your shoulder blades, then return smoothly with tension.",
                "Don't arch your lower back or shrug your shoulders up as the band tightens."
            )
        ),
        exercise(
            id = "machine_shoulder_press",
            name = "Machine Shoulder Press",
            group = MuscleGroup.SHOULDERS,
            equipment = "Machine",
            pattern = MovementPattern.VERTICAL_PUSH,
            primary = listOf(TargetMuscle.FRONT_DELTS),
            secondary = listOf(TargetMuscle.SIDE_DELTS, TargetMuscle.TRICEPS),
            emphasis = "Stable overhead pressing for safe volume",
            instructions = listOf(
                "Adjust the seat so the handles sit near ear height and grip with wrists stacked over elbows.",
                "Keep your back glued to the pad and press smoothly upward until arms nearly lock out.",
                "Lower under control back to ear height without slamming the weight stack.",
                "Avoid lifting your lower back off the pad to chase extra lockout height."
            )
        ),
        // endregion

        // region Arms (14)
        exercise(
            id = "barbell_curl",
            name = "Barbell Curl",
            group = MuscleGroup.ARMS,
            equipment = "Barbell",
            pattern = MovementPattern.ELBOW_FLEXION,
            primary = listOf(TargetMuscle.BICEPS),
            secondary = listOf(TargetMuscle.BRACHIALIS, TargetMuscle.FOREARMS),
            emphasis = "Biceps mass",
            instructions = listOf(
                "Stand tall holding the bar underhand at shoulder width with elbows pinned near your ribs.",
                "Curl the bar smoothly up toward your front shoulders while keeping wrists straight.",
                "Lower slowly all the way down until your arms fully extend before starting the next rep.",
                "Don't swing your hips forward or drift your elbows far ahead to hoist heavier weight."
            )
        ),
        exercise(
            id = "hammer_curl",
            name = "Hammer Curl",
            group = MuscleGroup.ARMS,
            equipment = "Dumbbell",
            pattern = MovementPattern.ELBOW_FLEXION,
            primary = listOf(TargetMuscle.BRACHIALIS, TargetMuscle.FOREARMS),
            secondary = listOf(TargetMuscle.BICEPS),
            emphasis = "Brachialis & forearms for arm thickness",
            instructions = listOf(
                "Stand tall holding dumbbells at your sides with palms facing inward toward your thighs.",
                "Keep upper arms still and curl the weights toward your shoulders using a neutral grip.",
                "Squeeze briefly at the top, then lower slowly to full arm extension.",
                "Avoid swaying your torso or flaring your elbows out to the sides."
            )
        ),
        exercise(
            id = "triceps_pushdown",
            name = "Triceps Pushdown",
            group = MuscleGroup.ARMS,
            equipment = "Cable",
            pattern = MovementPattern.ELBOW_EXTENSION,
            primary = listOf(TargetMuscle.TRICEPS),
            secondary = emptyList(),
            emphasis = "Triceps lateral & medial heads",
            instructions = listOf(
                "Stand facing a high pulley with a bar or rope, hinge slightly, and tuck elbows to your sides.",
                "Press the handle straight down until arms fully lock out, squeezing triceps hard.",
                "Control the weight back up until forearms rise slightly past parallel without moving elbows.",
                "Don't lean your bodyweight onto the bar or let your shoulders roll forward."
            )
        ),
        exercise(
            id = "overhead_triceps_extension",
            name = "Overhead Triceps Extension",
            group = MuscleGroup.ARMS,
            equipment = "Cable",
            pattern = MovementPattern.ELBOW_EXTENSION,
            primary = listOf(TargetMuscle.TRICEPS),
            secondary = emptyList(),
            emphasis = "Triceps long head (stretched)",
            instructions = listOf(
                "Face away from a low-to-mid pulley holding the rope behind your head in a staggered stance.",
                "Keep elbows pointed forward and extend your arms forward-and-up until fully straight.",
                "Lower slowly behind your head until you feel a deep triceps stretch under control.",
                "Brace your abs tight so your lower back doesn't arch as tension rises."
            )
        ),
        exercise(
            id = "incline_dumbbell_curl",
            name = "Incline Dumbbell Curl",
            group = MuscleGroup.ARMS,
            equipment = "Dumbbell",
            pattern = MovementPattern.ELBOW_FLEXION,
            primary = listOf(TargetMuscle.BICEPS),
            secondary = listOf(TargetMuscle.BRACHIALIS, TargetMuscle.FOREARMS),
            emphasis = "Biceps long head from a deep stretch",
            instructions = listOf(
                "Set an incline bench to about 45 degrees and let arms hang straight behind your torso.",
                "Keep upper arms pointing down as you curl both dumbbells smoothly while turning palms up.",
                "Lower slowly back to a full stretched hang before beginning the next rep.",
                "Don't swing your elbows forward — let your biceps work out of the stretch."
            )
        ),
        exercise(
            id = "preacher_curl",
            name = "Preacher Curl",
            group = MuscleGroup.ARMS,
            equipment = "Barbell",
            pattern = MovementPattern.ELBOW_FLEXION,
            primary = listOf(TargetMuscle.BICEPS),
            secondary = listOf(TargetMuscle.BRACHIALIS, TargetMuscle.FOREARMS),
            emphasis = "Strict biceps isolation with zero body swing",
            instructions = listOf(
                "Grip underhand with armpits snug atop the pad and backs of your upper arms resting flat.",
                "Lower the bar under control almost to full extension while keeping shoulders settled down.",
                "Curl smoothly back up toward your chin without pulling elbows off the pad.",
                "Don't bounce abruptly at the bottom — stop gently before locking elbows under heavy load."
            )
        ),
        exercise(
            id = "cable_curl",
            name = "Cable Curl",
            group = MuscleGroup.ARMS,
            equipment = "Cable",
            pattern = MovementPattern.ELBOW_FLEXION,
            primary = listOf(TargetMuscle.BICEPS),
            secondary = listOf(TargetMuscle.BRACHIALIS, TargetMuscle.FOREARMS),
            emphasis = "Biceps with constant cable tension",
            instructions = listOf(
                "Attach a straight or EZ bar to a low pulley, step back slightly, and pin elbows to your ribs.",
                "Curl the handle smoothly toward your upper chest while squeezing your biceps hard.",
                "Control the bar back down to straight arms without letting the weight stack rest.",
                "Stand steady and resist pulling backward with your shoulders on tough reps."
            )
        ),
        exercise(
            id = "reverse_curl",
            name = "Reverse Curl",
            group = MuscleGroup.ARMS,
            equipment = "Barbell",
            pattern = MovementPattern.ELBOW_FLEXION,
            primary = listOf(TargetMuscle.FOREARMS, TargetMuscle.BRACHIALIS),
            secondary = listOf(TargetMuscle.BICEPS),
            emphasis = "Forearm extensors & brachioradialis",
            instructions = listOf(
                "Hold a light barbell with an overhand shoulder-width grip and elbows pinned at your sides.",
                "Curl upward while keeping wrists neutral and knuckles lined up with your forearms.",
                "Lower slowly back to full extension to maintain tension on your forearms.",
                "Don't cock your wrists backward or heave with your shoulders."
            )
        ),
        exercise(
            id = "band_curl",
            name = "Band Curl",
            group = MuscleGroup.ARMS,
            equipment = "Band",
            pattern = MovementPattern.ELBOW_FLEXION,
            primary = listOf(TargetMuscle.BICEPS),
            secondary = listOf(TargetMuscle.BRACHIALIS, TargetMuscle.FOREARMS),
            emphasis = "Accommodating-resistance biceps curl anywhere",
            instructions = listOf(
                "Stand on the center of a resistance band with feet hip-width apart and grip underhand.",
                "Pin elbows tight to your ribs and curl smoothly up against the rising band tension.",
                "Pause for a beat at peak squeeze, then lower slowly back to straight arms.",
                "Keep your shoulders level and avoid rocking back as the band stretches tight."
            )
        ),
        exercise(
            id = "skull_crusher",
            name = "Skull Crusher",
            group = MuscleGroup.ARMS,
            equipment = "Barbell",
            pattern = MovementPattern.ELBOW_EXTENSION,
            primary = listOf(TargetMuscle.TRICEPS),
            secondary = emptyList(),
            emphasis = "Heavy triceps extension for mass",
            instructions = listOf(
                "Lie flat on a bench holding a barbell overhead with hands shoulder-width and arms tilted slightly back.",
                "Bend only at the elbows to lower the bar smoothly past your forehead toward the bench.",
                "Extend back up cleanly while keeping your upper arms angled slightly back to hold tension.",
                "Control the descent tightly and keep upper arms locked at one angle."
            )
        ),
        exercise(
            id = "triceps_kickback",
            name = "Triceps Kickback",
            group = MuscleGroup.ARMS,
            equipment = "Dumbbell",
            pattern = MovementPattern.ELBOW_EXTENSION,
            primary = listOf(TargetMuscle.TRICEPS),
            secondary = listOf(TargetMuscle.REAR_DELTS),
            emphasis = "Peak shortened triceps squeeze with light load",
            instructions = listOf(
                "Hinge forward with a flat back and lift your upper arms parallel to the floor beside your ribs.",
                "Extend your forearms straight back until arms lock out and squeeze triceps for a beat.",
                "Return slowly to 90-degree bent elbows without dropping your upper arms.",
                "Use light weights and avoid swinging the dumbbells with shoulder momentum."
            )
        ),
        exercise(
            id = "close_grip_bench_press",
            name = "Close-Grip Bench Press",
            group = MuscleGroup.ARMS,
            equipment = "Barbell",
            pattern = MovementPattern.COMPOUND_TRICEPS,
            primary = listOf(TargetMuscle.TRICEPS),
            secondary = listOf(TargetMuscle.MID_CHEST, TargetMuscle.FRONT_DELTS),
            emphasis = "Heavy compound pressing for triceps mass",
            instructions = listOf(
                "Lie flat with shoulder blades pinched back and grip the bar roughly shoulder-width apart.",
                "Lower the bar under control to your lower chest while keeping elbows tucked close to your ribs.",
                "Drive firmly straight up through your triceps to full lockout.",
                "Don't grip so narrowly that your wrists twist painfully or collapse inward."
            )
        ),
        exercise(
            id = "triceps_dips",
            name = "Triceps Dips",
            group = MuscleGroup.ARMS,
            equipment = "Bodyweight",
            pattern = MovementPattern.COMPOUND_TRICEPS,
            primary = listOf(TargetMuscle.TRICEPS),
            secondary = listOf(TargetMuscle.LOWER_CHEST, TargetMuscle.FRONT_DELTS),
            emphasis = "Bodyweight compound lockout strength",
            instructions = listOf(
                "Support yourself atop parallel bars with arms locked, shoulders depressed, and torso upright.",
                "Keep elbows tucked straight back as you lower steadily until arms bend roughly 90 degrees.",
                "Press powerfully straight back up to full elbow extension.",
                "Don't let your shoulders creep up toward your ears or flare elbows wide."
            )
        ),
        exercise(
            id = "wrist_curl",
            name = "Wrist Curl",
            group = MuscleGroup.ARMS,
            equipment = "Dumbbell",
            pattern = MovementPattern.WRIST_FLEXION,
            primary = listOf(TargetMuscle.FOREARMS),
            secondary = emptyList(),
            emphasis = "Forearm flexor strength & grip size",
            instructions = listOf(
                "Sit holding light dumbbells palms-up with forearms resting flat on thighs or a bench edge.",
                "Let the dumbbells roll gently down toward your fingers into a smooth wrist stretch.",
                "Curl your knuckles upward strictly with your forearms and squeeze at the top.",
                "Keep your forearms anchored flat instead of lifting them to help raise the weight."
            )
        ),
        // endregion

        // region Core (10)
        exercise(
            id = "plank",
            name = "Plank",
            group = MuscleGroup.CORE,
            equipment = "Bodyweight",
            pattern = MovementPattern.ANTI_EXTENSION,
            primary = listOf(TargetMuscle.ABS),
            secondary = listOf(TargetMuscle.OBLIQUES, TargetMuscle.GLUTES),
            emphasis = "Core bracing / anti-extension",
            instructions = listOf(
                "Set forearms flat with elbows directly under shoulders and extend legs straight behind you.",
                "Squeeze glutes, quads, and abs hard to lock a straight line from head to heels.",
                "Breathe steadily through your nose while holding tension without sagging.",
                "Don't let your hips droop toward the floor or pike high in the air."
            )
        ),
        exercise(
            id = "cable_crunch",
            name = "Cable Crunch",
            group = MuscleGroup.CORE,
            equipment = "Cable",
            pattern = MovementPattern.CORE_FLEXION,
            primary = listOf(TargetMuscle.ABS),
            secondary = emptyList(),
            emphasis = "Loaded ab flexion",
            instructions = listOf(
                "Kneel facing a high pulley holding the rope handles pinned beside your forehead.",
                "Keep hips stacked over your knees and curl your ribcage smoothly toward your pelvis.",
                "Hold the deep ab squeeze for a second, then uncurl slowly back to upright.",
                "Don't sit back onto your heels — round your spine instead of hinging at the hips."
            )
        ),
        exercise(
            id = "hanging_leg_raise",
            name = "Hanging Leg Raise",
            group = MuscleGroup.CORE,
            equipment = "Bodyweight",
            pattern = MovementPattern.CORE_FLEXION,
            primary = listOf(TargetMuscle.ABS),
            secondary = listOf(TargetMuscle.OBLIQUES, TargetMuscle.FOREARMS),
            emphasis = "Hanging spinal flexion & grip",
            instructions = listOf(
                "Hang from a pull-up bar with shoulders active and legs together directly beneath you.",
                "Raise straight or slightly bent legs while curling your pelvis up toward your ribs.",
                "Lower slowly back to a dead hang without swinging forward or backward.",
                "Avoid stopping at hip flexion — tilting your pelvis upward truly engages your abs."
            )
        ),
        exercise(
            id = "ab_wheel_rollout",
            name = "Ab Wheel Rollout",
            group = MuscleGroup.CORE,
            equipment = "Bodyweight",
            pattern = MovementPattern.ANTI_EXTENSION,
            primary = listOf(TargetMuscle.ABS),
            secondary = listOf(TargetMuscle.LATS, TargetMuscle.OBLIQUES),
            emphasis = "High-tension long-lever anti-extension",
            instructions = listOf(
                "Kneel on a pad holding the wheel beneath your shoulders with glutes squeezed and ribs tucked.",
                "Roll forward smoothly while keeping your spine neutral until you reach your controllable limit.",
                "Pull back toward your knees through your abs and lats rather than shooting hips back first.",
                "Stop before your lower back arches — shorten the range until bracing feels rock solid."
            )
        ),
        exercise(
            id = "dead_bug",
            name = "Dead Bug",
            group = MuscleGroup.CORE,
            equipment = "Bodyweight",
            pattern = MovementPattern.ANTI_EXTENSION,
            primary = listOf(TargetMuscle.ABS),
            secondary = listOf(TargetMuscle.OBLIQUES),
            emphasis = "Deep core control & neutral-spine coordination",
            instructions = listOf(
                "Lie on your back with arms reaching straight up and knees bent at 90 degrees over your hips.",
                "Press your lower back firmly into the floor as you extend opposite arm and leg slowly out.",
                "Exhale and bring both limbs cleanly back to start before switching sides.",
                "Stop lowering your heel the moment your lower back starts lifting off the mat."
            )
        ),
        exercise(
            id = "pallof_press",
            name = "Pallof Press",
            group = MuscleGroup.CORE,
            equipment = "Cable",
            pattern = MovementPattern.ANTI_ROTATION,
            primary = listOf(TargetMuscle.OBLIQUES, TargetMuscle.ABS),
            secondary = emptyList(),
            emphasis = "Anti-rotation bracing for trunk stability",
            instructions = listOf(
                "Stand sideways to a chest-height pulley holding the handle tight at your sternum.",
                "Step out until tension tries to twist you, plant feet wide, and brace your glutes and abs.",
                "Press the handle straight out in front of your chest, pause briefly, and pull back in.",
                "Don't let the cable rotate your shoulders or shift your hips sideways."
            )
        ),
        exercise(
            id = "side_plank",
            name = "Side Plank",
            group = MuscleGroup.CORE,
            equipment = "Bodyweight",
            pattern = MovementPattern.ANTI_LATERAL_FLEXION,
            primary = listOf(TargetMuscle.OBLIQUES),
            secondary = listOf(TargetMuscle.ABS, TargetMuscle.GLUTES),
            emphasis = "Lateral core bracing & hip stability",
            instructions = listOf(
                "Lie on one side with your bottom elbow directly under your shoulder and legs stacked straight.",
                "Lift your hips until your body forms a crisp diagonal line from head through heels.",
                "Hold steady tension while breathing calmly, then switch sides for equal time.",
                "Don't let your hips sink toward the floor or roll your top shoulder forward."
            )
        ),
        exercise(
            id = "russian_twist",
            name = "Russian Twist",
            group = MuscleGroup.CORE,
            equipment = "Bodyweight",
            pattern = MovementPattern.ROTATION,
            primary = listOf(TargetMuscle.OBLIQUES),
            secondary = listOf(TargetMuscle.ABS),
            emphasis = "Rotational oblique endurance",
            instructions = listOf(
                "Sit tall with knees bent and feet anchored (or lightly raised), leaning back slightly.",
                "Keep your spine long and rotate your torso smoothly side to side with hands clasped or a light weight.",
                "Pause briefly on each side before twisting across to the opposite hip.",
                "Move your ribcage rather than waving only your arms left and right."
            )
        ),
        exercise(
            id = "farmers_carry",
            name = "Farmer's Carry",
            group = MuscleGroup.CORE,
            equipment = "Dumbbell",
            pattern = MovementPattern.CARRY,
            primary = listOf(TargetMuscle.ABS, TargetMuscle.FOREARMS, TargetMuscle.TRAPS),
            secondary = listOf(TargetMuscle.OBLIQUES, TargetMuscle.GLUTES, TargetMuscle.UPPER_BACK, TargetMuscle.LOWER_BACK),
            emphasis = "Loaded walking brace, grip & upper-back endurance",
            instructions = listOf(
                "Hinge down with a flat back to pick up a heavy dumbbell in each hand at your sides.",
                "Stand tall with shoulders pulled back and down, ribs braced, and eyes straight ahead.",
                "Walk with brisk, steady steps while keeping both weights still at your sides.",
                "Don't lean sideways, shrug up to your ears, or hurry with choppy feet."
            )
        ),
        exercise(
            id = "cable_woodchop",
            name = "Cable Woodchop",
            group = MuscleGroup.CORE,
            equipment = "Cable",
            pattern = MovementPattern.ROTATION,
            primary = listOf(TargetMuscle.OBLIQUES),
            secondary = listOf(TargetMuscle.ABS, TargetMuscle.LATS, TargetMuscle.GLUTES),
            emphasis = "Controlled diagonal rotation across the trunk",
            instructions = listOf(
                "Stand sideways to a high pulley with feet wider than shoulders and grip the handle with both hands.",
                "Keep arms long and pull diagonally down across your body toward your far knee.",
                "Pivot your rear foot smoothly while driving rotation through your torso, then return slowly.",
                "Don't yank strictly with your arms — rotate your shoulders and hips together."
            )
        )
        // endregion
    )

    private fun exercise(
        id: String,
        name: String,
        group: MuscleGroup,
        equipment: String,
        pattern: MovementPattern,
        primary: List<TargetMuscle>,
        secondary: List<TargetMuscle> = emptyList(),
        emphasis: String,
        instructions: List<String>
    ) = Exercise(
        id = id,
        name = name,
        muscleGroup = group,
        equipment = equipment,
        movementPattern = pattern,
        primaryTargets = primary,
        secondaryTargets = secondary,
        emphasis = emphasis,
        instructions = instructions
    )
}
