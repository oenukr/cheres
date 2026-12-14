// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.bus

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

sealed interface MainTabEvent {
    data object SwitchToMenuTab : MainTabEvent
    data object RefreshCurrentTab : MainTabEvent
}

fun interface MainTabEventListener {
    fun onEvent(event: MainTabEvent)
}

class MainTabEventBus {

    private val _events = MutableSharedFlow<MainTabEvent>(
        replay = 0,
        extraBufferCapacity = EXTRA_BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    val events: SharedFlow<MainTabEvent> = _events.asSharedFlow()

    fun emit(event: MainTabEvent) {
        _events.tryEmit(event)
    }

    fun collectIn(scope: CoroutineScope, listener: MainTabEventListener): Job =
        scope.launch {
            events.collect { event -> listener.onEvent(event) }
        }

    private companion object {
        const val EXTRA_BUFFER_CAPACITY = 64
    }
}
