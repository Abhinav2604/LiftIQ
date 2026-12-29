package com.healthapp.liftiq.data.timer

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RestTimerManagerTest {

    private data class NotificationUpdate(
        val exerciseName: String,
        val remainingSeconds: Int,
        val totalSeconds: Int,
        val isPaused: Boolean,
        val endTimeEpochMs: Long = 0L
    )

    private class FakeRestTimerNotifier : RestTimerNotifier {
        val updates = mutableListOf<NotificationUpdate>()
        val finishedExercises = mutableListOf<String?>()
        var dismissCount = 0

        override fun showOrUpdate(
            exerciseName: String,
            remainingSeconds: Int,
            totalSeconds: Int,
            isPaused: Boolean
        ) {
            showOrUpdate(exerciseName, remainingSeconds, totalSeconds, isPaused, 0L)
        }

        override fun showOrUpdate(
            exerciseName: String,
            remainingSeconds: Int,
            totalSeconds: Int,
            isPaused: Boolean,
            endTimeEpochMs: Long
        ) {
            updates.add(
                NotificationUpdate(
                    exerciseName = exerciseName,
                    remainingSeconds = remainingSeconds,
                    totalSeconds = totalSeconds,
                    isPaused = isPaused,
                    endTimeEpochMs = endTimeEpochMs
                )
            )
        }

        override fun dismiss() {
            dismissCount += 1
        }

        override fun notifyFinished(exerciseName: String?) {
            finishedExercises.add(exerciseName)
        }

        override fun hasPostNotificationPermission(): Boolean = true
        override fun canPostPromotedNotifications(): Boolean = true
    }

    private fun createManager(
        testScope: TestScope,
        notifier: FakeRestTimerNotifier,
        clockOffsetProvider: () -> Long = { 0L }
    ): RestTimerManager {
        val dispatcher = StandardTestDispatcher(testScope.testScheduler)
        return RestTimerManager(
            notifier = notifier,
            dispatcher = dispatcher,
            scope = TestScope(dispatcher),
            elapsedRealtimeProvider = { testScope.testScheduler.currentTime + clockOffsetProvider() },
            wallClockProvider = { BASE_WALL_CLOCK_MS + testScope.testScheduler.currentTime + clockOffsetProvider() }
        )
    }

    @Test
    fun start_beginsCountdownAndCallsShowOrUpdateWithEndTime() = runTest {
        val notifier = FakeRestTimerNotifier()
        val manager = createManager(this, notifier)

        manager.start(durationSeconds = 90, exerciseName = "Barbell Squat")
        runCurrent()

        val state = manager.state.value
        assertTrue(state.isRunning)
        assertFalse(state.isPaused)
        assertEquals("Barbell Squat", state.exerciseName)
        assertEquals(90, state.totalSeconds)
        assertEquals(90, state.remainingSeconds)
        assertEquals(BASE_WALL_CLOCK_MS + 90_000L, state.endTimeEpochMs)
        assertEquals(
            listOf(
                NotificationUpdate("Barbell Squat", 90, 90, false, BASE_WALL_CLOCK_MS + 90_000L)
            ),
            notifier.updates
        )
        assertEquals(0, notifier.dismissCount)
        assertTrue(notifier.finishedExercises.isEmpty())

        manager.stop()
    }

    @Test
    fun countdownTicks_trackSecondsAccuratelyAndThrottleNotifierUpdates() = runTest {
        val notifier = FakeRestTimerNotifier()
        val manager = createManager(this, notifier)

        manager.start(durationSeconds = 12, exerciseName = "Bench Press")
        runCurrent()

        val observedRemaining = mutableListOf(manager.state.value.remainingSeconds)
        repeat(11) {
            advanceTimeBy(1_000L)
            runCurrent()
            observedRemaining.add(manager.state.value.remainingSeconds)
        }

        assertEquals(listOf(12, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1), observedRemaining)
        // Notifies on start (12), 5s boundaries (10, 5), and final 3s (3, 2, 1) only.
        assertEquals(listOf(12, 10, 5, 3, 2, 1), notifier.updates.map { it.remainingSeconds })
        assertEquals(0, notifier.dismissCount)
        assertTrue(notifier.finishedExercises.isEmpty())

        manager.stop()
    }

    @Test
    fun addSeconds_updatesDeadlineAndNotifiesImmediately() = runTest {
        val notifier = FakeRestTimerNotifier()
        val manager = createManager(this, notifier)

        manager.start(durationSeconds = 30, exerciseName = "Deadlift")
        runCurrent()

        advanceTimeBy(2_500L)
        runCurrent()
        assertEquals(28, manager.state.value.remainingSeconds)

        manager.addSeconds(15)
        runCurrent()

        val state = manager.state.value
        assertTrue(state.isRunning)
        assertEquals(43, state.remainingSeconds)
        assertEquals(43, state.totalSeconds)
        assertEquals(BASE_WALL_CLOCK_MS + 45_000L, state.endTimeEpochMs)
        assertEquals(
            NotificationUpdate("Deadlift", 43, 43, false, BASE_WALL_CLOCK_MS + 45_000L),
            notifier.updates.last()
        )

        // Sub-second boundary preserved: ticks to 42 at t=3000ms (500ms after addSeconds).
        advanceTimeBy(500L)
        runCurrent()
        assertEquals(42, manager.state.value.remainingSeconds)

        // Completes naturally at t=45000ms.
        advanceTimeBy(42_000L)
        runCurrent()
        assertFalse(manager.state.value.isRunning)
        assertEquals(1, notifier.dismissCount)
        assertEquals(listOf("Deadlift"), notifier.finishedExercises)
    }

    @Test
    fun addSeconds_reducingToZero_stopsWithoutNotifyFinished() = runTest {
        val notifier = FakeRestTimerNotifier()
        val manager = createManager(this, notifier)

        manager.start(durationSeconds = 10, exerciseName = "Calf Raise")
        runCurrent()

        manager.addSeconds(-15)
        runCurrent()

        assertFalse(manager.state.value.isRunning)
        assertEquals(0, manager.state.value.remainingSeconds)
        assertEquals(1, notifier.dismissCount)
        assertTrue(notifier.finishedExercises.isEmpty())
    }

    @Test
    fun togglePause_preservesSubSecondDeadlineAcrossPauseAndResume() = runTest {
        val notifier = FakeRestTimerNotifier()
        val manager = createManager(this, notifier)

        manager.start(durationSeconds = 10, exerciseName = "Overhead Press")
        runCurrent()
        advanceTimeBy(2_300L)
        runCurrent()
        assertEquals(8, manager.state.value.remainingSeconds)

        // Pause with 7700ms left.
        manager.togglePause()
        assertTrue(manager.state.value.isPaused)
        assertTrue(manager.state.value.isRunning)
        assertEquals(0L, manager.state.value.endTimeEpochMs)
        assertEquals(
            NotificationUpdate("Overhead Press", 8, 10, true, 0L),
            notifier.updates.last()
        )

        val updatesWhenPaused = notifier.updates.size
        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals(8, manager.state.value.remainingSeconds)
        assertEquals(updatesWhenPaused, notifier.updates.size)

        // Resume at t=7300ms -> deadline is 7300 + 7700 = 15000ms.
        manager.togglePause()
        assertFalse(manager.state.value.isPaused)
        assertEquals(BASE_WALL_CLOCK_MS + 15_000L, manager.state.value.endTimeEpochMs)
        assertEquals(
            NotificationUpdate("Overhead Press", 8, 10, false, BASE_WALL_CLOCK_MS + 15_000L),
            notifier.updates.last()
        )

        advanceTimeBy(700L)
        runCurrent()
        assertEquals(7, manager.state.value.remainingSeconds)

        advanceTimeBy(2_000L)
        runCurrent()
        assertEquals(5, manager.state.value.remainingSeconds)

        manager.stop()
    }

    @Test
    fun completion_cancelsOngoingNotificationAndCallsNotifyFinished() = runTest {
        val notifier = FakeRestTimerNotifier()
        val manager = createManager(this, notifier)

        manager.start(durationSeconds = 3, exerciseName = "Pull-Up")
        advanceTimeBy(3_000L)
        runCurrent()

        val state = manager.state.value
        assertFalse(state.isRunning)
        assertFalse(state.isPaused)
        assertEquals(0, state.remainingSeconds)
        assertEquals(0, state.totalSeconds)
        assertEquals(0L, state.endTimeEpochMs)
        assertEquals(1, notifier.dismissCount)
        assertEquals(listOf("Pull-Up"), notifier.finishedExercises)
    }

    @Test
    fun stop_cancelsTimerAndDoesNotCallNotifyFinished() = runTest {
        val notifier = FakeRestTimerNotifier()
        val manager = createManager(this, notifier)

        manager.start(durationSeconds = 60, exerciseName = "Barbell Row")
        advanceTimeBy(2_000L)
        runCurrent()
        assertEquals(58, manager.state.value.remainingSeconds)

        manager.stop()
        assertFalse(manager.state.value.isRunning)
        assertEquals(0, manager.state.value.remainingSeconds)
        assertEquals(0L, manager.state.value.endTimeEpochMs)
        assertEquals(1, notifier.dismissCount)
        assertTrue(notifier.finishedExercises.isEmpty())

        val updatesAfterStop = notifier.updates.size
        advanceTimeBy(60_000L)
        runCurrent()
        assertEquals(updatesAfterStop, notifier.updates.size)
        assertEquals(1, notifier.dismissCount)
        assertTrue(notifier.finishedExercises.isEmpty())
    }

    @Test
    fun delayedWakeup_computesRemainingFromMonotonicDeadline() = runTest {
        var clockOffsetMs = 0L
        val notifier = FakeRestTimerNotifier()
        val manager = createManager(this, notifier) { clockOffsetMs }

        manager.start(durationSeconds = 10, exerciseName = "RDL")
        runCurrent()

        // Simulate monotonic clock advancing 5s while coroutine is suspended (e.g., Doze).
        clockOffsetMs = 5_000L
        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(4, manager.state.value.remainingSeconds)

        advanceTimeBy(4_000L)
        runCurrent()
        assertFalse(manager.state.value.isRunning)
        assertEquals(1, notifier.dismissCount)
        assertEquals(listOf("RDL"), notifier.finishedExercises)
    }

    @Test
    fun startWhileRunning_switchesExerciseImmediatelyAndCancelsPreviousDeadline() = runTest {
        val notifier = FakeRestTimerNotifier()
        val manager = createManager(this, notifier)

        manager.start(durationSeconds = 3, exerciseName = "Squat")
        runCurrent()
        advanceTimeBy(1_000L)
        runCurrent()

        manager.start(durationSeconds = 10, exerciseName = "Lat Pulldown")
        runCurrent()
        assertEquals("Lat Pulldown", manager.state.value.exerciseName)
        assertEquals(10, manager.state.value.remainingSeconds)
        assertEquals(
            NotificationUpdate("Lat Pulldown", 10, 10, false, BASE_WALL_CLOCK_MS + 11_000L),
            notifier.updates.last()
        )

        // Past the old Squat deadline, timer must still be running Lat Pulldown.
        advanceTimeBy(3_000L)
        runCurrent()
        assertTrue(manager.state.value.isRunning)
        assertEquals("Lat Pulldown", manager.state.value.exerciseName)
        assertEquals(7, manager.state.value.remainingSeconds)
        assertTrue(notifier.finishedExercises.isEmpty())

        manager.stop()
    }

    companion object {
        private const val BASE_WALL_CLOCK_MS = 1_767_000_000_000L
    }
}
