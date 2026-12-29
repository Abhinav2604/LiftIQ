package com.healthapp.liftiq.data.timer

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.healthapp.liftiq.MainActivity
import com.healthapp.liftiq.R

class LiveUpdateRestTimerNotifier(
    context: Context
) : RestTimerNotifier {

    private val appContext: Context = context.applicationContext
    private val notificationManager: NotificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    @Volatile
    private var channelsCreated: Boolean = false

    init {
        ensureChannels()
    }

    override fun showOrUpdate(
        exerciseName: String,
        remainingSeconds: Int,
        totalSeconds: Int,
        isPaused: Boolean
    ) {
        showOrUpdate(
            exerciseName = exerciseName,
            remainingSeconds = remainingSeconds,
            totalSeconds = totalSeconds,
            isPaused = isPaused,
            endTimeEpochMs = 0L
        )
    }

    override fun showOrUpdate(
        exerciseName: String,
        remainingSeconds: Int,
        totalSeconds: Int,
        isPaused: Boolean,
        endTimeEpochMs: Long
    ) {
        if (!hasPostNotificationPermission()) {
            return
        }

        ensureChannels()

        val safeTotal = totalSeconds.coerceAtLeast(1)
        val safeRemaining = remainingSeconds.coerceIn(0, safeTotal)
        val elapsedSeconds = (safeTotal - safeRemaining).coerceIn(0, safeTotal)

        val displayName = exerciseName.ifBlank { "Workout" }
        val statusText = if (isPaused) {
            "${safeRemaining}s remaining (Paused)"
        } else {
            "${safeRemaining}s remaining"
        }

        val publicNotification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_rest_timer)
            .setContentTitle("LiftIQ • Rest Timer")
            .setContentText(if (isPaused) "Rest paused" else "Rest in progress")
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .build()

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_rest_timer)
            .setContentTitle("Rest Timer • $displayName")
            .setContentText(statusText)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotification)
            .setContentIntent(createTapIntent())
            .setOnlyAlertOnce(true)

        if (!isPaused && endTimeEpochMs > 0L) {
            builder
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(endTimeEpochMs)
                .setShowWhen(true)
        } else {
            builder
                .setUsesChronometer(false)
                .setShowWhen(false)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            // Guard each segment length >= 1 so ProgressStyle never crashes at 0s or 100%.
            val completedSegmentLength = elapsedSeconds.coerceAtLeast(1)
            val remainingSegmentLength = safeRemaining.coerceAtLeast(1)

            val progressStyle = NotificationCompat.ProgressStyle()
                .setProgressSegments(
                    listOf(
                        NotificationCompat.ProgressStyle.Segment(completedSegmentLength)
                            .setColor(COLOR_COMPLETED),
                        NotificationCompat.ProgressStyle.Segment(remainingSegmentLength)
                            .setColor(COLOR_REMAINING)
                    )
                )
                .setProgress(elapsedSeconds)
                .setStyledByProgress(true)

            // Strict Android 16 Live Updates compliance: no setColorized(true), no custom RemoteViews.
            builder
                .setStyle(progressStyle)
                .setRequestPromotedOngoing(true)
        } else {
            builder.setProgress(safeTotal, elapsedSeconds, false)
        }

        try {
            notificationManager.cancel(COMPLETE_NOTIFICATION_ID)
        } catch (_: Exception) {
            // Ignore cancellation failures without blocking the ongoing timer notification.
        }
        try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
            // Permission may have been revoked between check and notify.
        }
    }

    override fun notifyFinished(exerciseName: String?) {
        if (!hasPostNotificationPermission()) {
            return
        }

        ensureChannels()

        val cleanExercise = exerciseName?.trim()?.takeIf { it.isNotEmpty() }
        val privateText = if (cleanExercise != null) {
            "Time for your next set of $cleanExercise"
        } else {
            "Time for your next set"
        }

        val publicNotification = NotificationCompat.Builder(appContext, COMPLETE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_rest_timer)
            .setContentTitle("Rest Complete")
            .setContentText("Time for your next set")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .build()

        val notification = NotificationCompat.Builder(appContext, COMPLETE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_rest_timer)
            .setContentTitle("Rest Complete")
            .setContentText(privateText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotification)
            .setContentIntent(createTapIntent())
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        try {
            NotificationManagerCompat.from(appContext)
                .notify(COMPLETE_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission may have been revoked between check and notify.
        }
    }

    override fun dismiss() {
        try {
            NotificationManagerCompat.from(appContext).cancel(NOTIFICATION_ID)
        } catch (_: Exception) {
            // Ignore notification cancellation failures without swallowing JVM Errors.
        }
    }

    override fun hasPostNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    override fun canPostPromotedNotifications(): Boolean {
        if (!hasPostNotificationPermission()) {
            return false
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            try {
                notificationManager.canPostPromotedNotifications()
            } catch (_: Exception) {
                false
            }
        } else {
            false
        }
    }

    private fun createTapIntent(): PendingIntent {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            appContext,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun ensureChannels() {
        if (channelsCreated) {
            return
        }
        synchronized(this) {
            if (channelsCreated) {
                return
            }
            val ongoingChannel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live Updates countdown for rest periods between sets."
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
            val completeChannel = NotificationChannel(
                COMPLETE_CHANNEL_ID,
                COMPLETE_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Sound and vibration alerts when your rest timer finishes."
                enableVibration(true)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
            notificationManager.createNotificationChannel(ongoingChannel)
            notificationManager.createNotificationChannel(completeChannel)
            channelsCreated = true
        }
    }

    companion object {
        const val CHANNEL_ID = "rest_timer_live_updates"
        const val COMPLETE_CHANNEL_ID = "rest_timer_complete"
        private const val CHANNEL_NAME = "Rest Timer Live Updates"
        private const val COMPLETE_CHANNEL_NAME = "Rest Timer Complete"
        const val NOTIFICATION_ID = 1001
        const val COMPLETE_NOTIFICATION_ID = 1002
        private const val COLOR_COMPLETED = 0xFF22C55E.toInt()
        private const val COLOR_REMAINING = 0xFFCBD5E1.toInt()
    }
}
