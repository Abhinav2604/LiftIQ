package com.healthapp.liftiq.domain.model

enum class ProgressTimeframe(
    val label: String,
    val days: Int
) {
    WEEK("Week", 7),
    MONTH("Month", 30),
    QUARTER("Quarter", 90),
    YEAR("Year", 365)
}
