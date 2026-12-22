package com.healthapp.liftiq.data.timer

interface RestTimerNotifier {
    fun showOrUpdate(
        exerciseName: String,
        remainingSeconds: Int,
        totalSeconds: Int,
        isPaused: Boolean
    )

    fun dismiss()
    fun hasPostNotificationPermission(): Boolean
    fun canPostPromotedNotifications(): Boolean
}
