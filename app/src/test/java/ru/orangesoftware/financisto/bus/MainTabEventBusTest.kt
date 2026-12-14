// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.bus

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainTabEventBusTest {

    @Test
    fun emit_deliversEventsToActiveCollectorInOrder() = runTest {
        val bus = MainTabEventBus()
        val received = mutableListOf<MainTabEvent>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            bus.events.take(3).toList(received)
        }

        bus.emit(MainTabEvent.SwitchToMenuTab)
        bus.emit(MainTabEvent.RefreshCurrentTab)
        bus.emit(MainTabEvent.SwitchToMenuTab)
        job.join()

        assertEquals(
            listOf(
                MainTabEvent.SwitchToMenuTab,
                MainTabEvent.RefreshCurrentTab,
                MainTabEvent.SwitchToMenuTab,
            ),
            received,
        )
    }

    @Test
    fun collectIn_doesNotReplayPastEventsAndStopsOnCancel() {
        val bus = MainTabEventBus()
        val scope = TestScope(UnconfinedTestDispatcher())
        val received = mutableListOf<MainTabEvent>()

        // Emitted before any collector is attached — must not replay.
        bus.emit(MainTabEvent.SwitchToMenuTab)

        val job = bus.collectIn(scope) { event ->
            received.add(event)
        }
        assertTrue(received.isEmpty())

        bus.emit(MainTabEvent.RefreshCurrentTab)
        assertEquals(listOf(MainTabEvent.RefreshCurrentTab), received)

        job.cancel()
        bus.emit(MainTabEvent.SwitchToMenuTab)
        assertEquals(listOf(MainTabEvent.RefreshCurrentTab), received)
    }
}
