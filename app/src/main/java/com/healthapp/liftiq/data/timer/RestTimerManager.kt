package com.healthapp.liftiq.data.timer

import android.os.SystemClock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class RestTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val exerciseName: String = "",
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val endTimeEpochMs: Long = 0L
)

class RestTimerManager(
    private val notifier: RestTimerNotifier,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher),
    private val elapsedRealtimeProvider: () -> Long = ::defaultElapsedRealtimeMs,
    private val wallClockProvider: () -> Long = { System.currentTimeMillis() }
) {

    private val _state = MutableStateFlow(RestTimerState())
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    private val lock = Any()
    private var activeRunId: Long = 0L
    private var timerJob: Job? = null
    private var endElapsedMs: Long = 0L
    private var pausedRemainingMs: Long = 0L
    private var lastNotifiedExercise: String? = null
    private var lastNotifiedRemaining: Int = -1
    private var lastNotifiedPaused: Boolean? = null

    private sealed interface NotifierAction {
        data class ShowOrUpdate(val state: RestTimerState) : NotifierAction
        data object Dismiss : NotifierAction
        data class Finished(val exerciseName: String?) : NotifierAction
    }

    private sealed interface PreDelayCheck {
        data object Stop : PreDelayCheck
        data class Complete(val action: NotifierAction.Finished) : PreDelayCheck
        data class Delay(val millis: Long) : PreDelayCheck
    }

    private sealed interface TickOutcome {
        data object Stop : TickOutcome
        data class Complete(val action: NotifierAction.Finished) : TickOutcome
        data class Continue(val action: NotifierAction.ShowOrUpdate?) : TickOutcome
    }

    fun start(durationSeconds: Int, exerciseName: String) {
        val oldJob: Job?
        val runId: Long
        val action: NotifierAction.ShowOrUpdate?
        synchronized(lock) {
            oldJob = timerJob
            timerJob = null
            runId = ++activeRunId
            val safeDuration = durationSeconds.coerceAtLeast(1)
            val durationMs = safeDuration * 1000L
            endElapsedMs = elapsedRealtimeProvider() + durationMs
            pausedRemainingMs = 0L
            val endEpochMs = wallClockProvider() + durationMs
            val newState = RestTimerState(
                isRunning = true,
                isPaused = false,
                exerciseName = exerciseName,
                totalSeconds = safeDuration,
                remainingSeconds = safeDuration,
                endTimeEpochMs = endEpochMs
            )
            _state.value = newState
            action = computeShowActionLocked(newState, force = true)
        }
        oldJob?.cancel()
        dispatchNotifier(action)
        launchTicker(runId)
    }

    fun addSeconds(deltaSeconds: Int = 15) {
        var oldJob: Job? = null
        var runIdToStart: Long? = null
        val action: NotifierAction?
        synchronized(lock) {
            val current = _state.value
            if (!current.isRunning) {
                return
            }
            val deltaMs = deltaSeconds * 1000L
            if (current.isPaused) {
                val updatedRemainingMs = (pausedRemainingMs + deltaMs).coerceAtLeast(0L)
                if (updatedRemainingMs == 0L) {
                    oldJob = timerJob
                    clearStateLocked()
                    action = NotifierAction.Dismiss
                } else {
                    pausedRemainingMs = updatedRemainingMs
                    val newRemaining = computeRemainingSecondsFromMs(updatedRemainingMs)
                    val newTotal = maxOf(current.totalSeconds, newRemaining).coerceAtLeast(1)
                    val updated = current.copy(
                        totalSeconds = newTotal,
                        remainingSeconds = newRemaining,
                        endTimeEpochMs = 0L
                    )
                    _state.value = updated
                    action = computeShowActionLocked(updated, force = true)
                }
            } else {
                val nowElapsed = elapsedRealtimeProvider()
                val updatedEndElapsed = endElapsedMs + deltaMs
                val remainingMs = updatedEndElapsed - nowElapsed
                if (remainingMs <= 0L) {
                    oldJob = timerJob
                    clearStateLocked()
                    action = NotifierAction.Dismiss
                } else {
                    oldJob = timerJob
                    timerJob = null
                    val runId = ++activeRunId
                    endElapsedMs = updatedEndElapsed
                    val newRemaining = computeRemainingSecondsFromMs(remainingMs)
                    val newTotal = maxOf(current.totalSeconds, newRemaining).coerceAtLeast(1)
                    val updated = current.copy(
                        totalSeconds = newTotal,
                        remainingSeconds = newRemaining,
                        endTimeEpochMs = wallClockProvider() + remainingMs
                    )
                    _state.value = updated
                    action = computeShowActionLocked(updated, force = true)
                    runIdToStart = runId
                }
            }
        }
        oldJob?.cancel()
        dispatchNotifier(action)
        runIdToStart?.let(::launchTicker)
    }

    fun togglePause() {
        var oldJob: Job? = null
        var runIdToStart: Long? = null
        val action: NotifierAction?
        synchronized(lock) {
            val current = _state.value
            if (!current.isRunning) {
                return
            }
            if (!current.isPaused) {
                oldJob = timerJob
                timerJob = null
                ++activeRunId
                val remainingMs = (endElapsedMs - elapsedRealtimeProvider()).coerceAtLeast(0L)
                if (remainingMs == 0L) {
                    action = completeTimerLocked(current.exerciseName)
                } else {
                    pausedRemainingMs = remainingMs
                    val updated = current.copy(
                        isPaused = true,
                        remainingSeconds = computeRemainingSecondsFromMs(remainingMs),
                        endTimeEpochMs = 0L
                    )
                    _state.value = updated
                    action = computeShowActionLocked(updated, force = true)
                }
            } else {
                val remainingMs = pausedRemainingMs
                if (remainingMs <= 0L) {
                    oldJob = timerJob
                    action = completeTimerLocked(current.exerciseName)
                } else {
                    oldJob = timerJob
                    timerJob = null
                    val runId = ++activeRunId
                    endElapsedMs = elapsedRealtimeProvider() + remainingMs
                    pausedRemainingMs = 0L
                    val updated = current.copy(
                        isPaused = false,
                        remainingSeconds = computeRemainingSecondsFromMs(remainingMs),
                        endTimeEpochMs = wallClockProvider() + remainingMs
                    )
                    _state.value = updated
                    action = computeShowActionLocked(updated, force = true)
                    runIdToStart = runId
                }
            }
        }
        oldJob?.cancel()
        dispatchNotifier(action)
        runIdToStart?.let(::launchTicker)
    }

    fun stop() {
        val oldJob: Job?
        synchronized(lock) {
            oldJob = timerJob
            clearStateLocked()
        }
        oldJob?.cancel()
        notifier.dismiss()
    }

    private fun launchTicker(runId: Long) {
        val job = scope.launch(dispatcher) {
            while (isActive) {
                val preDelay = synchronized(lock) {
                    if (runId != activeRunId) {
                        return@synchronized PreDelayCheck.Stop
                    }
                    val current = _state.value
                    if (!current.isRunning || current.isPaused) {
                        return@synchronized PreDelayCheck.Stop
                    }
                    val now = elapsedRealtimeProvider()
                    val remainingMs = endElapsedMs - now
                    if (remainingMs <= 0L) {
                        return@synchronized PreDelayCheck.Complete(
                            completeTimerLocked(current.exerciseName)
                        )
                    }
                    val delayMs = (remainingMs % 1000L)
                        .takeIf { it > 0L } ?: 1000L
                    PreDelayCheck.Delay(delayMs.coerceIn(MIN_DELAY_MS, MAX_DELAY_MS))
                }

                when (preDelay) {
                    PreDelayCheck.Stop -> break
                    is PreDelayCheck.Complete -> {
                        dispatchNotifier(preDelay.action)
                        break
                    }
                    is PreDelayCheck.Delay -> delay(preDelay.millis)
                }

                if (!isActive) {
                    break
                }

                val tickOutcome = synchronized(lock) {
                    if (runId != activeRunId) {
                        return@synchronized TickOutcome.Stop
                    }
                    val current = _state.value
                    if (!current.isRunning || current.isPaused) {
                        return@synchronized TickOutcome.Stop
                    }
                    val afterNow = elapsedRealtimeProvider()
                    val remainingAfterMs = endElapsedMs - afterNow
                    val nextRemaining = computeRemainingSecondsFromMs(remainingAfterMs)
                    if (remainingAfterMs <= 0L || nextRemaining == 0) {
                        return@synchronized TickOutcome.Complete(
                            completeTimerLocked(current.exerciseName)
                        )
                    }
                    val updated = current.copy(
                        remainingSeconds = nextRemaining,
                        endTimeEpochMs = wallClockProvider() + remainingAfterMs
                    )
                    _state.value = updated
                    TickOutcome.Continue(computeShowActionLocked(updated, force = false))
                }

                when (tickOutcome) {
                    TickOutcome.Stop -> break
                    is TickOutcome.Complete -> {
                        dispatchNotifier(tickOutcome.action)
                        break
                    }
                    is TickOutcome.Continue -> dispatchNotifier(tickOutcome.action)
                }
            }
        }
        val cancelImmediately = synchronized(lock) {
            if (activeRunId == runId) {
                timerJob = job
                false
            } else {
                true
            }
        }
        if (cancelImmediately) {
            job.cancel()
        }
    }

    private fun clearStateLocked() {
        ++activeRunId
        timerJob = null
        endElapsedMs = 0L
        pausedRemainingMs = 0L
        resetNotificationTrackingLocked()
        _state.value = RestTimerState()
    }

    private fun completeTimerLocked(exerciseName: String): NotifierAction.Finished {
        clearStateLocked()
        return NotifierAction.Finished(exerciseName.ifBlank { null })
    }

    private fun computeShowActionLocked(
        state: RestTimerState,
        force: Boolean
    ): NotifierAction.ShowOrUpdate? {
        val exerciseChanged = state.exerciseName != lastNotifiedExercise
        val pauseChanged = state.isPaused != lastNotifiedPaused
        val isBoundaryTick = state.remainingSeconds == state.totalSeconds ||
            state.remainingSeconds % NOTIFY_INTERVAL_SECONDS == 0 ||
            state.remainingSeconds <= FINAL_COUNTDOWN_SECONDS

        if (!force && !exerciseChanged && !pauseChanged) {
            if (!isBoundaryTick || state.remainingSeconds == lastNotifiedRemaining) {
                return null
            }
        }

        lastNotifiedExercise = state.exerciseName
        lastNotifiedRemaining = state.remainingSeconds
        lastNotifiedPaused = state.isPaused
        return NotifierAction.ShowOrUpdate(state)
    }

    private fun dispatchNotifier(action: NotifierAction?) {
        when (action) {
            null -> return
            is NotifierAction.ShowOrUpdate -> {
                val state = action.state
                notifier.showOrUpdate(
                    exerciseName = state.exerciseName,
                    remainingSeconds = state.remainingSeconds,
                    totalSeconds = state.totalSeconds,
                    isPaused = state.isPaused,
                    endTimeEpochMs = state.endTimeEpochMs
                )
            }
            NotifierAction.Dismiss -> notifier.dismiss()
            is NotifierAction.Finished -> {
                notifier.dismiss()
                notifier.notifyFinished(action.exerciseName)
            }
        }
    }

    private fun resetNotificationTrackingLocked() {
        lastNotifiedExercise = null
        lastNotifiedRemaining = -1
        lastNotifiedPaused = null
    }

    private fun computeRemainingSecondsFromMs(remainingMs: Long): Int =
        ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(0)

    companion object {
        private const val NOTIFY_INTERVAL_SECONDS = 5
        private const val FINAL_COUNTDOWN_SECONDS = 3
        private const val MIN_DELAY_MS = 50L
        private const val MAX_DELAY_MS = 1000L

        private fun defaultElapsedRealtimeMs(): Long {
            return try {
                SystemClock.elapsedRealtime()
            } catch (e: RuntimeException) {
                // Plain JVM unit tests without Robolectric throw a stub RuntimeException.
                if (e.message?.contains("not mocked", ignoreCase = true) == true ||
                    e.message == "Stub!"
                ) {
                    System.nanoTime() / 1_000_000L
                } else {
                    throw e
                }
            }
        }
    }
}
