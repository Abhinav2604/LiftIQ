package com.healthapp.liftiq.ui.components

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

fun formatWeightKg(value: Double): String {
    val tenths = (value * 10.0).roundToInt()
    return if (tenths % 10 == 0) {
        "${tenths / 10}"
    } else {
        val whole = tenths / 10
        val frac = abs(tenths % 10)
        "$whole.$frac"
    }
}

fun formatOneDecimal(value: Double): String {
    val tenths = (value * 10.0).roundToInt()
    val whole = tenths / 10
    val frac = abs(tenths % 10)
    return "$whole.$frac"
}

fun formatDurationMmSs(totalSeconds: Int): String {
    val clamped = totalSeconds.coerceAtLeast(0)
    val minutes = clamped / 60
    val seconds = clamped % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

fun formatElapsedTime(elapsedMillis: Long): String {
    val totalSeconds = (elapsedMillis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun formatShortDate(epochMs: Long): String {
    val formatter = SimpleDateFormat("MMM d", Locale.US)
    return formatter.format(Date(epochMs))
}

fun formatRelativeTime(epochMs: Long): String {
    val formatter = SimpleDateFormat("h:mm a", Locale.US)
    return formatter.format(Date(epochMs))
}

fun formatBytesMb(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
