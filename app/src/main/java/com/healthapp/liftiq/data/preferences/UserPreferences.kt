package com.healthapp.liftiq.data.preferences

import android.content.Context
import com.healthapp.liftiq.domain.model.TrainingGoal
import com.healthapp.liftiq.domain.model.WeightUnit

private const val UI_PREFS_NAME = "liftiq_ui_prefs"
private const val KEY_WEIGHT_UNIT = "weight_unit"
private const val KEY_TRAINING_GOAL = "training_goal"

interface WeightUnitPreferenceStore {
    fun load(): WeightUnit
    fun save(unit: WeightUnit)
}

class SharedPreferencesWeightUnitStore(context: Context) : WeightUnitPreferenceStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        UI_PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun load(): WeightUnit =
        WeightUnit.fromNameOrDefault(prefs.getString(KEY_WEIGHT_UNIT, null))

    override fun save(unit: WeightUnit) {
        prefs.edit().putString(KEY_WEIGHT_UNIT, unit.name).apply()
    }
}

class InMemoryWeightUnitPreferenceStore(
    initial: WeightUnit = WeightUnit.KG
) : WeightUnitPreferenceStore {
    private var value: WeightUnit = initial

    override fun load(): WeightUnit = value

    override fun save(unit: WeightUnit) {
        value = unit
    }
}

interface TrainingGoalPreferenceStore {
    fun load(): TrainingGoal
    fun save(goal: TrainingGoal)
}

class SharedPreferencesTrainingGoalStore(context: Context) : TrainingGoalPreferenceStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        UI_PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun load(): TrainingGoal =
        TrainingGoal.fromNameOrDefault(prefs.getString(KEY_TRAINING_GOAL, null))

    override fun save(goal: TrainingGoal) {
        prefs.edit().putString(KEY_TRAINING_GOAL, goal.name).apply()
    }
}

class InMemoryTrainingGoalPreferenceStore(
    initial: TrainingGoal = TrainingGoal.HYPERTROPHY
) : TrainingGoalPreferenceStore {
    private var value: TrainingGoal = initial

    override fun load(): TrainingGoal = value

    override fun save(goal: TrainingGoal) {
        value = goal
    }
}
