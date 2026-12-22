package com.healthapp.liftiq.data.timer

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
    val remainingSeconds: Int = 0
)

class RestTimerManager(
    private val notifier: RestTimerNotifier,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher)
) {

    private val _state = MutableStateFlow(RestTimerState())
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    private var timerJob: Job? = null

    fun start(durationSeconds: Int, exerciseName: String) {
        timerJob?.cancel()
        val safeDuration = durationSeconds.coerceAtLeast(1)
        val newState = RestTimerState(
            isRunning = true,
            isPaused = false,
            exerciseName = exerciseName,
            totalSeconds = safeDuration,
            remainingSeconds = safeDuration
        )
        _state.value = newState
        notifier.showOrUpdate(
            exerciseName = newState.exerciseName,
            remainingSeconds = newState.remainingSeconds,
            totalSeconds = newState.totalSeconds,
            isPaused = false
        )
        startTicker()
    }

    fun addSeconds(deltaSeconds: Int = 15) {
        val current = _state.value
        if (!current.isRunning) {
            return
        }
        val newRemaining = (current.remainingSeconds + deltaSeconds).coerceAtLeast(0)
        val newTotal = maxOf(current.totalSeconds, newRemaining).coerceAtLeast(1)
        if (newRemaining == 0) {
            stop()
            return
        }
        val updated = current.copy(
            totalSeconds = newTotal,
            remainingSeconds = newRemaining
        )
        _state.value = updated
        notifier.showOrUpdate(
            exerciseName = updated.exerciseName,
            remainingSeconds = updated.remainingSeconds,
            totalSeconds = updated.totalSeconds,
            isPaused = updated.isPaused
        )
    }

    fun togglePause() {
        val current = _state.value
        if (!current.isRunning) {
            return
        }
        val updated = current.copy(isPaused = !current.isPaused)
        _state.value = updated
        if (updated.isPaused) {
            timerJob?.cancel()
            timerJob = null
        } else {
            startTicker()
        }
        notifier.showOrUpdate(
            exerciseName = updated.exerciseName,
            remainingSeconds = updated.remainingSeconds,
            totalSeconds = updated.totalSeconds,
            isPaused = updated.isPaused
        )
    }

    fun stop() {
        timerJob?.cancel()
        timerJob = null
        _state.value = RestTimerState()
        notifier.dismiss()
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = scope.launch(dispatcher) {
            while (isActive) {
                delay(1000L)
                val current = _state.value
                if (!current.isRunning || current.isPaused) {
                    break
                }
                val nextRemaining = (current.remainingSeconds - 1).coerceAtLeast(0)
                if (nextRemaining == 0) {
                    _state.value = RestTimerState()
                    notifier.dismiss()
                    break
                } else {
                    val updated = current.copy(remainingSeconds = nextRemaining)
                    _state.value = updated
                    notifier.showOrUpdate(
                        exerciseName = updated.exerciseName,
                        remainingSeconds = updated.remainingSeconds,
                        totalSeconds = updated.totalSeconds,
                        isPaused = false
                    )
                }
            }
        }
    }
}
