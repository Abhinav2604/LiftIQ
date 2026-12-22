package com.healthapp.liftiq.data.timer

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.healthapp.liftiq.R

class LiveUpdateRestTimerNotifier(
    context: Context
) : RestTimerNotifier {

    private val appContext: Context = context.applicationContext
    private val notificationManager: NotificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        ensureChannel()
    }

    override fun showOrUpdate(
        exerciseName: String,
        remainingSeconds: Int,
        totalSeconds: Int,
        isPaused: Boolean
    ) {
        if (!hasPostNotificationPermission()) {
            return
        }

        ensureChannel()

        val safeTotal = totalSeconds.coerceAtLeast(2)
        val safeRemaining = remainingSeconds.coerceIn(0, safeTotal)
        val elapsedSeconds = (safeTotal - safeRemaining).coerceIn(0, safeTotal)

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

        val displayName = exerciseName.ifBlank { "Workout" }
        val statusText = if (isPaused) {
            "${safeRemaining}s remaining (Paused)"
        } else {
            "${safeRemaining}s remaining"
        }

        // Strict Android 16 Live Updates compliance: no setColorized(true), no custom RemoteViews.
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_rest_timer)
            .setContentTitle("Rest Timer • $displayName")
            .setContentText(statusText)
            .setStyle(progressStyle)
            .setOngoing(true)
            .setRequestPromotedOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .build()

        try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission may have been revoked between check and notify.
        }
    }

    override fun dismiss() {
        try {
            NotificationManagerCompat.from(appContext).cancel(NOTIFICATION_ID)
        } catch (_: Throwable) {
            // Ignore notification cancellation failures.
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
            } catch (_: Throwable) {
                false
            }
        } else {
            false
        }
    }

    private fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Live Updates countdown for rest periods between sets."
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "rest_timer_live_updates"
        private const val CHANNEL_NAME = "Rest Timer Live Updates"
        const val NOTIFICATION_ID = 1001
        private const val COLOR_COMPLETED = 0xFF22C55E.toInt()
        private const val COLOR_REMAINING = 0xFFCBD5E1.toInt()
    }
}
