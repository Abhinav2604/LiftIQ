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
        val isPaused: Boolean
    )

    private class FakeRestTimerNotifier : RestTimerNotifier {
        val updates = mutableListOf<NotificationUpdate>()
        var dismissCount = 0

        override fun showOrUpdate(
            exerciseName: String,
            remainingSeconds: Int,
            totalSeconds: Int,
            isPaused: Boolean
        ) {
            updates.add(NotificationUpdate(exerciseName, remainingSeconds, totalSeconds, isPaused))
        }

        override fun dismiss() {
            dismissCount += 1
        }

        override fun hasPostNotificationPermission(): Boolean = true
        override fun canPostPromotedNotifications(): Boolean = true
    }

    @Test
    fun start_beginsCountdownAndCallsShowOrUpdate() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        val notifier = FakeRestTimerNotifier()
        val manager = RestTimerManager(notifier = notifier, dispatcher = dispatcher, scope = scope)

        manager.start(durationSeconds = 90, exerciseName = "Barbell Squat")
        runCurrent()

        val state = manager.state.value
        assertTrue(state.isRunning)
        assertFalse(state.isPaused)
        assertEquals("Barbell Squat", state.exerciseName)
        assertEquals(90, state.totalSeconds)
        assertEquals(90, state.remainingSeconds)
        assertEquals(
            listOf(NotificationUpdate("Barbell Squat", 90, 90, false)),
            notifier.updates
        )
        assertEquals(0, notifier.dismissCount)

        manager.stop()
    }

    @Test
    fun countdownTicks_decrementRemainingSecondsAndUpdateNotifier() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        val notifier = FakeRestTimerNotifier()
        val manager = RestTimerManager(notifier = notifier, dispatcher = dispatcher, scope = scope)

        manager.start(durationSeconds = 5, exerciseName = "Bench Press")
        advanceTimeBy(3_000L)
        runCurrent()

        val state = manager.state.value
        assertTrue(state.isRunning)
        assertEquals(2, state.remainingSeconds)
        assertEquals(5, state.totalSeconds)
        assertEquals(4, notifier.updates.size) // initial + 3 ticks
        assertEquals(NotificationUpdate("Bench Press", 4, 5, false), notifier.updates[1])
        assertEquals(NotificationUpdate("Bench Press", 3, 5, false), notifier.updates[2])
        assertEquals(NotificationUpdate("Bench Press", 2, 5, false), notifier.updates[3])
        assertEquals(0, notifier.dismissCount)

        manager.stop()
    }

    @Test
    fun addSeconds_extendsBothRemainingAndTotalSeconds() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        val notifier = FakeRestTimerNotifier()
        val manager = RestTimerManager(notifier = notifier, dispatcher = dispatcher, scope = scope)

        manager.start(durationSeconds = 30, exerciseName = "Deadlift")
        runCurrent()
        manager.addSeconds(15)

        val state = manager.state.value
        assertTrue(state.isRunning)
        assertEquals(45, state.remainingSeconds)
        assertEquals(45, state.totalSeconds)
        assertEquals(
            NotificationUpdate("Deadlift", 45, 45, false),
            notifier.updates.last()
        )

        manager.stop()
    }

    @Test
    fun togglePause_stopsDecrementingWhilePausedAndResumesCleanly() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        val notifier = FakeRestTimerNotifier()
        val manager = RestTimerManager(notifier = notifier, dispatcher = dispatcher, scope = scope)

        manager.start(durationSeconds = 10, exerciseName = "Overhead Press")
        advanceTimeBy(2_000L)
        runCurrent()
        assertEquals(8, manager.state.value.remainingSeconds)

        // Pause
        manager.togglePause()
        assertTrue(manager.state.value.isPaused)
        assertTrue(manager.state.value.isRunning)
        assertEquals(NotificationUpdate("Overhead Press", 8, 10, true), notifier.updates.last())

        // Advance time while paused -> should stay at 8
        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals(8, manager.state.value.remainingSeconds)

        // Resume
        manager.togglePause()
        assertFalse(manager.state.value.isPaused)
        assertEquals(NotificationUpdate("Overhead Press", 8, 10, false), notifier.updates.last())

        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals(5, manager.state.value.remainingSeconds)
        assertFalse(manager.state.value.isPaused)

        manager.stop()
    }

    @Test
    fun completion_stopsTimerAndCallsDismiss() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        val notifier = FakeRestTimerNotifier()
        val manager = RestTimerManager(notifier = notifier, dispatcher = dispatcher, scope = scope)

        manager.start(durationSeconds = 3, exerciseName = "Pull-Up")
        advanceTimeBy(3_000L)
        runCurrent()

        val state = manager.state.value
        assertFalse(state.isRunning)
        assertFalse(state.isPaused)
        assertEquals(0, state.remainingSeconds)
        assertEquals(0, state.totalSeconds)
        assertEquals(1, notifier.dismissCount)
    }

    @Test
    fun stop_cancelsTimerAndCallsDismiss() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        val notifier = FakeRestTimerNotifier()
        val manager = RestTimerManager(notifier = notifier, dispatcher = dispatcher, scope = scope)

        manager.start(durationSeconds = 60, exerciseName = "Barbell Row")
        advanceTimeBy(2_000L)
        runCurrent()
        assertEquals(58, manager.state.value.remainingSeconds)

        manager.stop()
        assertFalse(manager.state.value.isRunning)
        assertEquals(0, manager.state.value.remainingSeconds)
        assertEquals(1, notifier.dismissCount)

        val updatesAfterStop = notifier.updates.size
        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals(updatesAfterStop, notifier.updates.size)
        assertEquals(1, notifier.dismissCount)
    }
}
