// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.recur

import io.github.oenukr.cheres.db.DatabaseHelper
import io.github.oenukr.cheres.utils.Logger
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.mockito.Mockito.mock

object RecurrenceTestHelper {
    @JvmStatic
    fun start() {
        stopKoin()
        startKoin {
            modules(
                module {
                    single<Logger> {
                        object : Logger {
                            override fun e(message: String?, vararg args: Any?) {}
                            override fun e(t: Throwable?, message: String?, vararg args: Any?) {}
                            override fun d(message: String?, vararg args: Any?) {}
                            override fun i(message: String?, vararg args: Any?) {}
                            override fun i(t: Throwable?, message: String?, vararg args: Any?) {}
                            override fun w(message: String?, vararg args: Any?) {}
                            override fun w(t: Throwable?, message: String?, vararg args: Any?) {}
                        }
                    }
                    single<DatabaseHelper> { mock(DatabaseHelper::class.java) }
                }
            )
        }
    }

    @JvmStatic
    fun stop() {
        stopKoin()
    }
}
