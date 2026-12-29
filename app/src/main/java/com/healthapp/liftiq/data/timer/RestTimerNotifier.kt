package com.healthapp.liftiq.data.timer

interface RestTimerNotifier {
    fun showOrUpdate(
        exerciseName: String,
        remainingSeconds: Int,
        totalSeconds: Int,
        isPaused: Boolean
    )

    fun showOrUpdate(
        exerciseName: String,
        remainingSeconds: Int,
        totalSeconds: Int,
        isPaused: Boolean,
        endTimeEpochMs: Long
    ) {
        showOrUpdate(
            exerciseName = exerciseName,
            remainingSeconds = remainingSeconds,
            totalSeconds = totalSeconds,
            isPaused = isPaused
        )
    }

    fun dismiss()
    fun notifyFinished(exerciseName: String?) {}
    fun hasPostNotificationPermission(): Boolean
    fun canPostPromotedNotifications(): Boolean
}
