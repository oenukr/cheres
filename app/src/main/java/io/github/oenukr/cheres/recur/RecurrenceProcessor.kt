// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.recur

import kotlin.time.Instant

interface RecurrenceProcessor {
    fun hasNext(): Boolean
    fun next(): Instant?
    fun fastForward(until: Instant)
}
