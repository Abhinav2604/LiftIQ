package com.healthapp.liftiq.domain.model

enum class WeightUnit(
    val symbol: String,
    val shortLabel: String,
    val displayName: String
) {
    KG(
        symbol = "kg",
        shortLabel = "KG",
        displayName = "Kilograms (kg)"
    ),
    LBS(
        symbol = "lbs",
        shortLabel = "LBS",
        displayName = "Pounds (lbs)"
    );

    fun fromKg(kg: Double): Double = when (this) {
        KG -> kg
        LBS -> kg * KG_TO_LBS
    }

    fun toKg(displayValue: Double): Double = when (this) {
        KG -> displayValue
        LBS -> displayValue / KG_TO_LBS
    }

    val maxSetWeightDisplay: Double
        get() = when (this) {
            KG -> MAX_SET_WEIGHT_KG
            LBS -> 220_000.0
        }

    val minBodyWeightDisplay: Double
        get() = when (this) {
            KG -> 20.0
            LBS -> 45.0
        }

    val maxBodyWeightDisplay: Double
        get() = when (this) {
            KG -> 400.0
            LBS -> 880.0
        }

    val defaultProgressionIncrementDisplay: Double
        get() = when (this) {
            KG -> 2.5
            LBS -> 5.0
        }

    companion object {
        const val KG_TO_LBS = 2.20462262185
        const val MAX_SET_WEIGHT_KG = 100_000.0

        fun fromNameOrDefault(name: String?): WeightUnit =
            entries.firstOrNull { it.name == name } ?: KG
    }
}
