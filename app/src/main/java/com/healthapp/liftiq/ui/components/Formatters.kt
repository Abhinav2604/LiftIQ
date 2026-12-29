package com.healthapp.liftiq.ui.components

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

fun formatWeightKg(value: Double): String {
    if (!value.isFinite()) return "—"
    val tenths = (value * 10.0).roundToLong()
    return if (tenths % 10L == 0L) {
        "${tenths / 10L}"
    } else {
        val whole = tenths / 10L
        val frac = abs(tenths % 10L)
        "$whole.$frac"
    }
}

fun formatOneDecimal(value: Double): String {
    if (!value.isFinite()) return "—"
    val tenths = (value * 10.0).roundToLong()
    val whole = tenths / 10L
    val frac = abs(tenths % 10L)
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
    return shortDateFormatter.format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))
}

fun formatRelativeTime(epochMs: Long): String {
    return timeFormatter.format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))
}

fun formatBytesMb(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
